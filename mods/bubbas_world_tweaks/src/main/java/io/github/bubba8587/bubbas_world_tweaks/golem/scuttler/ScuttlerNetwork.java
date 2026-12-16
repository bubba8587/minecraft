// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/** Per-dimension registry of rune-addressed 2x2 sculk patches, unloaded-chunk routing, and patch/ceiling rune glow state. */
public class ScuttlerNetwork extends SavedData {
	/** One registered 2x2 sculk patch (keyed by its NW corner). */
	public static final class PatchEntry {
		static final Codec<PatchEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("corner").forGetter(e -> e.corner),
				Codec.INT.listOf().fieldOf("address").forGetter(e -> e.address),
				UUIDUtil.CODEC.optionalFieldOf("scuttler").forGetter(e -> e.scuttler),
				Codec.INT.listOf().optionalFieldOf("barrels", List.of()).forGetter(e -> e.barrelRunes)
		).apply(i, PatchEntry::new));

		public final BlockPos corner;
		public List<Integer> address;
		public Optional<UUID> scuttler;
		public List<Integer> barrelRunes;

		PatchEntry(BlockPos corner, List<Integer> address, Optional<UUID> scuttler, List<Integer> barrelRunes) {
			this.corner = corner.immutable();
			this.address = List.copyOf(address);
			this.scuttler = scuttler;
			this.barrelRunes = List.copyOf(barrelRunes);
		}
	}

	/** A resolved destination patch (and its barrel spot when the destination chunk is loaded). */
	public record Destination(BlockPos patchCorner, @Nullable BlockPos ceiling, @Nullable BlockPos spot) {
	}

	private record TimedGlow(ResourceKey<Level> dimension, BlockPos pos, Direction face, long expiresAt) {
	}

	public static final Codec<ScuttlerNetwork> CODEC = PatchEntry.CODEC.listOf()
			.xmap(ScuttlerNetwork::new, data -> List.copyOf(data.patches.values()))
			.fieldOf("patches").codec();
	public static final SavedDataType<ScuttlerNetwork> TYPE = new SavedDataType<>(BubbasWorldTweaks.id("scuttler_network"),
			ScuttlerNetwork::new, CODEC, null);

	private static final List<TimedGlow> TEMP_GLOWS = new ArrayList<>();
	private static final Map<ResourceKey<Level>, Map<BlockPos, Set<UUID>>> ACTIVE_PATCHES = new HashMap<>();
	private static final Map<ResourceKey<Level>, Map<BlockPos, Set<UUID>>> ACTIVE_CEILINGS = new HashMap<>();

	private final Map<BlockPos, PatchEntry> patches = new LinkedHashMap<>();

	public ScuttlerNetwork() {
	}

	private ScuttlerNetwork(List<PatchEntry> entries) {
		for (PatchEntry e : entries) {
			this.patches.put(e.corner, e);
		}
	}

	public static ScuttlerNetwork get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	/** Drops transient glow timers and active traversal sets on server stop. */
	public static void clearTransient() {
		TEMP_GLOWS.clear();
		ACTIVE_PATCHES.clear();
		ACTIVE_CEILINGS.clear();
	}

	/** Expires temporary confirmation glows on freshly carved ceiling runes. */
	public static void tick(ServerLevel level) {
		if (TEMP_GLOWS.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		ResourceKey<Level> dim = level.dimension();
		Iterator<TimedGlow> it = TEMP_GLOWS.iterator();
		while (it.hasNext()) {
			TimedGlow g = it.next();
			if (g.dimension().equals(dim) && g.expiresAt() <= now) {
				it.remove();
				if (level.isLoaded(g.pos()) && !isCeilingActive(level, g.pos())) {
					Map<BlockPos, @Nullable BlockPos> one = new HashMap<>();
					one.put(g.pos(), null);
					ScuttlerRunes.lightAll(level, g.face(), false, one, false);
				}
			}
		}
	}

	// --- Rune carve & clear hooks ---

	/** Called when a Chisel changes any rune in the world. */
	public static void onCarved(ServerLevel level, @Nullable Player player, BlockPos pos, Direction face) {
		if (face == Direction.UP && level.getBlockState(pos).is(Blocks.SCULK)) {
			get(level).syncSculkBlock(level, pos);
		} else if (face == Direction.DOWN) {
			get(level).handleCeilingCarve(level, pos);
		}
	}

	/** Called when a block with runes is broken or replaced. */
	public static void onCleared(ServerLevel level, BlockPos pos) {
		ScuttlerNetwork net = get(level);
		// Re-check any registered patch that contained pos or is within station range of pos.
		List<BlockPos> affected = new ArrayList<>();
		int ceilingSpan = WorldTweaksTuning.SCUTTLER_STATION_RADIUS + WorldTweaksTuning.SCUTTLER_CEILING_MAX + 2;
		for (BlockPos corner : net.patches.keySet()) {
			if (contains(corner, pos)) {
				affected.add(corner);
			} else if (Math.abs(pos.getX() - corner.getX()) <= ceilingSpan
					&& Math.abs(pos.getZ() - corner.getZ()) <= ceilingSpan
					&& Math.abs(pos.getY() - corner.getY()) <= ceilingSpan) {
				affected.add(corner);
			}
		}
		for (BlockPos corner : affected) {
			net.syncPatch(level, corner);
		}
	}

	private void handleCeilingCarve(ServerLevel level, BlockPos ceilingPos) {
		int rune = ScuttlerRunes.at(level, ceilingPos, Direction.DOWN);
		BlockPos spot = rune >= 0 ? ScuttlerStations.barrelSpotUnder(level, ceilingPos) : null;
		BlockPos nearPatch = spot != null
				? ScuttlerStations.findNearestPatch(level, spot, WorldTweaksTuning.SCUTTLER_STATION_RADIUS, false, p -> false)
				: null;
		if (nearPatch != null && spot != null && ScuttlerStations.inStationRange(nearPatch, spot)) {
			this.refreshBarrels(level, nearPatch);
			// Brief confirmation glow with enchanting glyphs dropping to the barrel spot + sculk click.
			Map<BlockPos, @Nullable BlockPos> one = new HashMap<>();
			one.put(ceilingPos.immutable(), spot);
			ScuttlerRunes.lightAll(level, Direction.DOWN, true, one, false);
			TEMP_GLOWS.removeIf(g -> g.dimension().equals(level.dimension()) && g.pos().equals(ceilingPos) && g.face() == Direction.DOWN);
			TEMP_GLOWS.add(new TimedGlow(level.dimension(), ceilingPos.immutable(), Direction.DOWN,
					level.getGameTime() + WorldTweaksTuning.SCUTTLER_CARVE_GLOW_TICKS));
			level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, spot.getX() + 0.5, spot.getY() + 0.15, spot.getZ() + 0.5, 8, 0.2, 0.05, 0.2, 0.01);
			level.playSound(null, ceilingPos.getX() + 0.5, ceilingPos.getY() + 0.5, ceilingPos.getZ() + 0.5,
					SoundEvents.SCULK_CLICKING, SoundSource.BLOCKS, 0.8F, 1.2F);
			return;
		}
		// Rune cleared or moved out of range: refresh any nearby registered patch's cached barrel list.
		int span = WorldTweaksTuning.SCUTTLER_STATION_RADIUS + WorldTweaksTuning.SCUTTLER_CEILING_MAX + 2;
		for (BlockPos corner : List.copyOf(this.patches.keySet())) {
			if (Math.abs(ceilingPos.getX() - corner.getX()) <= span && Math.abs(ceilingPos.getZ() - corner.getZ()) <= span) {
				this.refreshBarrels(level, corner);
			}
		}
	}

	/** Re-syncs the 2x2 sculk patch containing {@code sculkPos} (and removes stale overlapping entries). */
	public void syncSculkBlock(ServerLevel level, BlockPos sculkPos) {
		Set<List<Integer>> addressesToRefresh = new HashSet<>();
		for (BlockPos existing : List.copyOf(this.patches.keySet())) {
			if (contains(existing, sculkPos)) {
				PatchEntry e = this.patches.get(existing);
				if (e != null) {
					addressesToRefresh.add(e.address);
				}
				this.syncPatch(level, existing);
			}
		}
		BlockPos corner = ScuttlerStations.findPatchContaining(level, sculkPos);
		if (corner != null) {
			this.syncPatch(level, corner);
			PatchEntry now = this.patches.get(corner);
			if (now != null) {
				addressesToRefresh.add(now.address);
			}
		}
		for (List<Integer> addr : addressesToRefresh) {
			this.refreshAddressGlow(level, addr);
		}
	}

	/** Re-validates a patch at {@code corner}, updating its address, cached barrels, and glow state. */
	public void syncPatch(ServerLevel level, BlockPos corner) {
		if (!level.isLoaded(corner)) {
			return;
		}
		PatchEntry old = this.patches.get(corner);
		List<Integer> oldAddr = old != null ? old.address : List.of();
		if (!ScuttlerStations.hasSculkBase(level, corner)) {
			if (old != null) {
				this.patches.remove(corner);
				this.setDirty();
				this.refreshAddressGlow(level, oldAddr);
			}
			return;
		}
		List<Integer> address = ScuttlerStations.patchAddress(level, corner);
		if (address.isEmpty()) {
			if (old != null) {
				this.patches.remove(corner);
				this.setDirty();
				this.refreshAddressGlow(level, oldAddr);
			}
			this.refreshPatchGlow(level, corner);
			return;
		}
		List<Integer> barrels = distinctBarrelRunes(level, corner);
		if (old == null) {
			this.patches.put(corner.immutable(), new PatchEntry(corner.immutable(), address, Optional.empty(), barrels));
		} else {
			old.address = address;
			old.barrelRunes = barrels;
		}
		this.setDirty();
		if (!oldAddr.isEmpty() && !oldAddr.equals(address)) {
			this.refreshAddressGlow(level, oldAddr);
		}
		this.refreshAddressGlow(level, address);
	}

	/** Refreshes the cached barrel rune list for a registered patch. */
	public void refreshBarrels(ServerLevel level, BlockPos corner) {
		if (!level.isLoaded(corner)) {
			return;
		}
		PatchEntry entry = this.patches.get(corner);
		if (entry == null) {
			this.syncPatch(level, corner);
			return;
		}
		List<Integer> barrels = distinctBarrelRunes(level, corner);
		if (!entry.barrelRunes.equals(barrels)) {
			entry.barrelRunes = barrels;
			this.setDirty();
		}
	}

	private static List<Integer> distinctBarrelRunes(Level level, BlockPos corner) {
		return ScuttlerStations.barrelStations(level, corner).stream()
				.map(ScuttlerStations.BarrelStation::rune)
				.distinct()
				.sorted()
				.toList();
	}

	// --- Scuttler assignment & traversal glow ---

	/** Assigns a Scuttler to its home patch (creating/syncing the entry if carved) and updates patch glow. */
	public void assignScuttler(ServerLevel level, BlockPos corner, UUID scuttlerId) {
		this.syncPatch(level, corner);
		PatchEntry entry = this.patches.get(corner);
		if (entry == null) {
			return;
		}
		if (entry.scuttler.isEmpty() || !entry.scuttler.get().equals(scuttlerId)) {
			entry.scuttler = Optional.of(scuttlerId);
			this.setDirty();
			this.refreshAddressGlow(level, entry.address);
		}
	}

	/** Unassigns a Scuttler from its home patch (on death, lead away, or reassignment) and updates patch glow. */
	public void unassignScuttler(ServerLevel level, @Nullable BlockPos corner, UUID scuttlerId) {
		if (corner == null) {
			return;
		}
		PatchEntry entry = this.patches.get(corner);
		if (entry != null && entry.scuttler.isPresent() && entry.scuttler.get().equals(scuttlerId)) {
			entry.scuttler = Optional.empty();
			this.setDirty();
			this.refreshAddressGlow(level, entry.address);
		}
	}

	/** Marks a Scuttler as actively traversing (sinking/surfacing) a patch, lighting its runes while active. */
	public static void setPatchTraversing(ServerLevel level, @Nullable BlockPos corner, UUID scuttlerId, boolean active) {
		if (corner == null) {
			return;
		}
		BlockPos key = corner.immutable();
		Map<BlockPos, Set<UUID>> byPatch = ACTIVE_PATCHES.computeIfAbsent(level.dimension(), k -> new HashMap<>());
		if (active) {
			byPatch.computeIfAbsent(key, k -> new HashSet<>()).add(scuttlerId);
		} else {
			Set<UUID> set = byPatch.get(key);
			if (set != null) {
				set.remove(scuttlerId);
				if (set.isEmpty()) {
					byPatch.remove(key);
				}
			}
		}
		get(level).refreshPatchGlow(level, key);
	}

	/** Marks a ceiling rune as actively being picked up from or delivered to, lighting it toward the barrel spot. */
	public static void setCeilingActive(ServerLevel level, @Nullable BlockPos ceiling, @Nullable BlockPos spot, UUID scuttlerId, boolean active) {
		if (ceiling == null) {
			return;
		}
		BlockPos key = ceiling.immutable();
		Map<BlockPos, Set<UUID>> byCeiling = ACTIVE_CEILINGS.computeIfAbsent(level.dimension(), k -> new HashMap<>());
		if (active) {
			byCeiling.computeIfAbsent(key, k -> new HashSet<>()).add(scuttlerId);
		} else {
			Set<UUID> set = byCeiling.get(key);
			if (set != null) {
				set.remove(scuttlerId);
				if (set.isEmpty()) {
					byCeiling.remove(key);
				}
			}
		}
		if (level.isLoaded(key)) {
			boolean lit = isCeilingActive(level, key);
			Map<BlockPos, @Nullable BlockPos> one = new HashMap<>();
			one.put(key, lit ? spot : null);
			ScuttlerRunes.lightAll(level, Direction.DOWN, lit, one, false);
		}
	}

	private static boolean isPatchTraversing(ServerLevel level, BlockPos corner) {
		Map<BlockPos, Set<UUID>> byPatch = ACTIVE_PATCHES.get(level.dimension());
		return byPatch != null && !byPatch.getOrDefault(corner, Set.of()).isEmpty();
	}

	private static boolean isCeilingActive(ServerLevel level, BlockPos ceiling) {
		Map<BlockPos, Set<UUID>> byCeiling = ACTIVE_CEILINGS.get(level.dimension());
		return byCeiling != null && !byCeiling.getOrDefault(ceiling, Set.of()).isEmpty();
	}

	/** Whether a patch is fully set up: has at least one partner with the same address, and at least one of them has a Scuttler. */
	public boolean isSystemReady(BlockPos corner) {
		PatchEntry entry = this.patches.get(corner);
		if (entry == null || entry.address.isEmpty()) {
			return false;
		}
		boolean hasPartner = false;
		boolean staffed = entry.scuttler.isPresent();
		for (PatchEntry other : this.patches.values()) {
			if (!other.corner.equals(corner) && other.address.equals(entry.address)) {
				hasPartner = true;
				if (other.scuttler.isPresent()) {
					staffed = true;
				}
			}
		}
		return hasPartner && staffed;
	}

	/** Refreshes glow for every loaded patch sharing {@code address}. */
	private void refreshAddressGlow(ServerLevel level, List<Integer> address) {
		if (address.isEmpty()) {
			return;
		}
		for (PatchEntry e : this.patches.values()) {
			if (e.address.equals(address)) {
				this.refreshPatchGlow(level, e.corner);
			}
		}
	}

	/**
	 * Updates the top sculk runes of {@code corner}: glowing while unassigned/unlinked OR while a Scuttler is
	 * actively traversing it; dim once assigned and linked while idle.
	 */
	public void refreshPatchGlow(ServerLevel level, BlockPos corner) {
		if (!level.isLoaded(corner)) {
			return;
		}
		boolean shouldLit = isPatchTraversing(level, corner) || !this.isSystemReady(corner);
		Map<BlockPos, @Nullable BlockPos> carved = new LinkedHashMap<>();
		for (BlockPos p : ScuttlerStations.patchBlocks(corner)) {
			if (ScuttlerRunes.at(level, p, Direction.UP) >= 0) {
				carved.put(p, null);
			}
		}
		if (!carved.isEmpty()) {
			ScuttlerRunes.lightAll(level, Direction.UP, shouldLit, carved, false);
		}
	}

	// --- Routing lookup ---

	/**
	 * Finds the nearest partner patch with the same address that can receive a barrel with {@code barrelRune}
	 * (live-verified empty when loaded, or recorded as having {@code barrelRune} when unloaded).
	 */
	public @Nullable Destination findDestination(ServerLevel level, BlockPos fromPatch, int barrelRune) {
		this.syncPatch(level, fromPatch);
		PatchEntry from = this.patches.get(fromPatch);
		if (from == null || from.address.isEmpty()) {
			return null;
		}
		List<PatchEntry> partners = new ArrayList<>();
		for (PatchEntry e : this.patches.values()) {
			if (!e.corner.equals(fromPatch) && e.address.equals(from.address)) {
				partners.add(e);
			}
		}
		partners.sort(Comparator.comparingDouble(e -> e.corner.distSqr(fromPatch)));
		int scanRadius = WorldTweaksTuning.SCUTTLER_STATION_RADIUS + 2;
		for (PatchEntry partner : partners) {
			if (ScuttlerGolem.areaLoaded(level, partner.corner, scanRadius)) {
				if (!ScuttlerStations.isPatch(level, partner.corner)
						|| !ScuttlerStations.patchAddress(level, partner.corner).equals(from.address)) {
					this.syncPatch(level, partner.corner);
					continue;
				}
				this.refreshBarrels(level, partner.corner);
				for (ScuttlerStations.BarrelStation s : ScuttlerStations.barrelStations(level, partner.corner)) {
					if (s.rune() == barrelRune && ScuttlerStations.isEmptySpot(level, s.spot())) {
						return new Destination(partner.corner, s.ceiling(), s.spot());
					}
				}
			} else if (partner.barrelRunes.contains(barrelRune)) {
				return new Destination(partner.corner, null, null);
			}
		}
		return null;
	}

	public @Nullable PatchEntry patch(BlockPos corner) {
		return this.patches.get(corner);
	}

	/** Clears all registered patches (tests). */
	public void clearAllPatches() {
		this.patches.clear();
		this.setDirty();
	}

	private static boolean contains(BlockPos corner, BlockPos pos) {
		return pos.getY() == corner.getY()
				&& pos.getX() >= corner.getX() && pos.getX() <= corner.getX() + 1
				&& pos.getZ() >= corner.getZ() && pos.getZ() <= corner.getZ() + 1;
	}
}
