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
import net.minecraft.world.level.levelgen.structure.BoundingBox;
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

	private record PendingConflict(ResourceKey<Level> dimension, BlockPos corner, long resolveAt) {
	}

	/** Curated 2x2 rune patterns (NW, NE, SW, SE) used when reassigning a conflicting third patch. */
	private static final int[][] SUGGESTED_PATTERNS = {
			{ 1, 2, 2, 1 }, { 3, 5, 5, 3 }, { 4, 7, 7, 4 }, { 6, 9, 9, 6 },
			{ 8, 11, 11, 8 }, { 10, 13, 13, 10 }, { 12, 15, 15, 12 }, { 2, 14, 14, 2 },
			{ 1, 4, 7, 10 }, { 2, 5, 8, 11 }, { 3, 6, 9, 12 }, { 4, 8, 12, 15 },
			{ 0, 5, 10, 15 }, { 1, 6, 11, 14 }, { 2, 7, 9, 13 }, { 3, 4, 11, 15 },
			{ 5, 5, 12, 12 }, { 6, 6, 13, 13 }, { 7, 7, 14, 14 }, { 8, 8, 15, 15 },
			{ 1, 1, 9, 9 }, { 2, 2, 10, 10 }, { 3, 3, 11, 11 }, { 4, 4, 13, 13 },
			{ 0, 3, 6, 14 }, { 0, 7, 11, 13 }, { 1, 3, 12, 14 }, { 2, 6, 10, 15 },
			{ 5, 8, 9, 14 }, { 6, 7, 10, 12 }, { 4, 9, 13, 15 }, { 1, 8, 12, 13 }
	};

	public static final Codec<ScuttlerNetwork> CODEC = PatchEntry.CODEC.listOf()
			.xmap(ScuttlerNetwork::new, data -> List.copyOf(data.patches.values()))
			.fieldOf("patches").codec();
	public static final SavedDataType<ScuttlerNetwork> TYPE = new SavedDataType<>(BubbasWorldTweaks.id("scuttler_network"),
			ScuttlerNetwork::new, CODEC, null);

	private static final List<TimedGlow> TEMP_GLOWS = new ArrayList<>();
	private static final List<PendingConflict> PENDING_CONFLICTS = new ArrayList<>();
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

	/** Drops transient glow timers, pending conflict reassignments, and active traversal sets on server stop. */
	public static void clearTransient() {
		TEMP_GLOWS.clear();
		PENDING_CONFLICTS.clear();
		ACTIVE_PATCHES.clear();
		ACTIVE_CEILINGS.clear();
	}

	/** Expires carve glows, resolves due address conflicts, and every so often re-checks rune glows against the network. */
	public static void tick(ServerLevel level) {
		long now = level.getGameTime();
		ResourceKey<Level> dim = level.dimension();
		if (!TEMP_GLOWS.isEmpty()) {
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
		if (!PENDING_CONFLICTS.isEmpty()) {
			List<BlockPos> due = new ArrayList<>();
			Iterator<PendingConflict> it = PENDING_CONFLICTS.iterator();
			while (it.hasNext()) {
				PendingConflict c = it.next();
				if (c.dimension().equals(dim) && c.resolveAt() <= now) {
					it.remove();
					due.add(c.corner());
				}
			}
			if (!due.isEmpty()) {
				ScuttlerNetwork net = get(level);
				for (BlockPos corner : due) {
					net.resolveConflict(level, corner);
				}
			}
		}
		if (now % WorldTweaksTuning.SCUTTLER_GLOW_SWEEP_TICKS == 0) {
			get(level).sweepGlows(level);
		}
	}

	/** Puts every loaded registered patch's runes, and its stations' ceiling runes, in the glow the network says they have. */
	private void sweepGlows(ServerLevel level) {
		int scan = stationScan();
		for (PatchEntry e : List.copyOf(this.patches.values())) {
			if (!ScuttlerStations.stationsLoaded(level, e.corner)) {
				continue;
			}
			this.refreshPatchGlow(level, e.corner);
			Map<BlockPos, @Nullable BlockPos> stray = new HashMap<>();
			for (ScuttlerRunes.Face f : ScuttlerRunes.near(level, e.corner, scan)) {
				if (f.face() == Direction.DOWN && f.lit() && !isCeilingActive(level, f.pos()) && !hasTempGlow(level, f.pos())
						&& isStationCeiling(level, e.corner, f.pos())) {
					stray.put(f.pos(), null);
				}
			}
			ScuttlerRunes.lightAll(level, Direction.DOWN, false, stray, false);
		}
	}

	private static boolean isStationCeiling(ServerLevel level, BlockPos corner, BlockPos ceiling) {
		BlockPos spot = ScuttlerStations.barrelSpotUnder(level, ceiling);
		return spot != null && ScuttlerStations.inStationRange(corner, spot);
	}

	private static boolean hasTempGlow(ServerLevel level, BlockPos pos) {
		for (TimedGlow g : TEMP_GLOWS) {
			if (g.dimension().equals(level.dimension()) && g.pos().equals(pos)) {
				return true;
			}
		}
		return false;
	}

	private static int stationScan() {
		return WorldTweaksTuning.SCUTTLER_STATION_RADIUS + WorldTweaksTuning.SCUTTLER_CEILING_MAX + WorldTweaksTuning.SCUTTLER_PATCH_HEIGHT + 1;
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
		if (spot != null) {
			BlockPos served = this.servingPatch(level, ceilingPos, spot);
			if (served != null) {
				this.refreshBarrels(level, served);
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
			if (ScuttlerStations.findNearestPatch(level, spot, WorldTweaksTuning.SCUTTLER_STATION_RADIUS, false, p -> false) != null) {
				this.notServed(level, ceilingPos);
			}
		}
		int span = WorldTweaksTuning.SCUTTLER_STATION_RADIUS + WorldTweaksTuning.SCUTTLER_CEILING_MAX + 2;
		for (BlockPos corner : List.copyOf(this.patches.keySet())) {
			if (Math.abs(ceilingPos.getX() - corner.getX()) <= span && Math.abs(ceilingPos.getZ() - corner.getZ()) <= span) {
				this.refreshBarrels(level, corner);
			}
		}
	}

	/** A carved 2x2 patch whose stations (at most 8) include this ceiling rune, registered ones first; null if none serves it. */
	private @Nullable BlockPos servingPatch(ServerLevel level, BlockPos ceilingPos, BlockPos spot) {
		List<BlockPos> candidates = new ArrayList<>();
		for (BlockPos corner : this.patches.keySet()) {
			if (ScuttlerStations.inStationRange(corner, spot)) {
				candidates.add(corner);
			}
		}
		BlockPos nearest = ScuttlerStations.findNearestPatch(level, spot, WorldTweaksTuning.SCUTTLER_STATION_RADIUS, true, p -> false);
		if (nearest != null && !candidates.contains(nearest)) {
			candidates.add(nearest);
		}
		for (BlockPos corner : candidates) {
			if (!ScuttlerStations.stationsLoaded(level, corner)) {
				continue;
			}
			for (ScuttlerStations.BarrelStation s : ScuttlerStations.barrelStations(level, corner)) {
				if (s.ceiling().equals(ceilingPos)) {
					return corner;
				}
			}
		}
		return null;
	}

	/** A ceiling rune by a patch that won't serve it (past the 8 spots, or out of range): stays dim, with a puff of smoke. */
	private void notServed(ServerLevel level, BlockPos ceilingPos) {
		TEMP_GLOWS.removeIf(g -> g.dimension().equals(level.dimension()) && g.pos().equals(ceilingPos) && g.face() == Direction.DOWN);
		if (!isCeilingActive(level, ceilingPos)) {
			Map<BlockPos, @Nullable BlockPos> one = new HashMap<>();
			one.put(ceilingPos.immutable(), null);
			ScuttlerRunes.lightAll(level, Direction.DOWN, false, one, false);
		}
		level.sendParticles(ParticleTypes.SMOKE, ceilingPos.getX() + 0.5, ceilingPos.getY() - 0.1, ceilingPos.getZ() + 0.5, 8, 0.2, 0.05, 0.2, 0.01);
		level.playSound(null, ceilingPos.getX() + 0.5, ceilingPos.getY() + 0.5, ceilingPos.getZ() + 0.5,
				SoundEvents.SCULK_CLICKING_STOP, SoundSource.BLOCKS, 0.8F, 0.7F);
	}

	/** Re-syncs the 2x2 sculk patch containing {@code sculkPos} after a carve (restarting any conflict grace window there). */
	public void syncSculkBlock(ServerLevel level, BlockPos sculkPos) {
		Set<List<Integer>> addressesToRefresh = new HashSet<>();
		for (BlockPos off : new BlockPos[] {BlockPos.ZERO, new BlockPos(-1, 0, 0), new BlockPos(0, 0, -1), new BlockPos(-1, 0, -1)}) {
			cancelConflict(level.dimension(), sculkPos.offset(off));
		}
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
		if (!ScuttlerStations.patchLoaded(level, corner)) {
			return;
		}
		PatchEntry old = this.patches.get(corner);
		List<Integer> oldAddr = old != null ? old.address : List.of();
		if (!ScuttlerStations.hasSculkBase(level, corner)) {
			cancelConflict(level.dimension(), corner);
			this.drop(level, corner, oldAddr);
			return;
		}
		BlockPos overlap = this.registeredOverlap(corner);
		if (overlap != null) {
			cancelConflict(level.dimension(), corner);
			this.drop(level, corner, oldAddr);
			this.refreshPatchGlow(level, overlap);
			return;
		}
		List<Integer> address = ScuttlerStations.patchAddress(level, corner);
		if (address.isEmpty()) {
			cancelConflict(level.dimension(), corner);
			this.drop(level, corner, oldAddr);
			this.refreshPatchGlow(level, corner);
			return;
		}
		if (this.countOthersWithAddress(corner, address) >= WorldTweaksTuning.SCUTTLER_MAX_PATCHES_PER_ADDRESS) {
			this.drop(level, corner, oldAddr);
			this.refreshPatchGlow(level, corner);
			if (!isConflictPending(level.dimension(), corner)) {
				PENDING_CONFLICTS.add(new PendingConflict(level.dimension(), corner.immutable(),
						level.getGameTime() + WorldTweaksTuning.SCUTTLER_CONFLICT_DELAY_TICKS));
			}
			return;
		}
		cancelConflict(level.dimension(), corner);
		List<Integer> barrels = ScuttlerStations.stationsLoaded(level, corner) ? distinctBarrelRunes(level, corner)
				: old != null ? old.barrelRunes : List.of();
		if (old == null) {
			this.patches.put(corner.immutable(), new PatchEntry(corner.immutable(), address, Optional.empty(), barrels));
			this.setDirty();
		} else if (!old.address.equals(address) || !old.barrelRunes.equals(barrels)) {
			old.address = address;
			old.barrelRunes = barrels;
			this.setDirty();
		}
		if (!oldAddr.isEmpty() && !oldAddr.equals(address)) {
			this.refreshAddressGlow(level, oldAddr);
		}
		this.refreshAddressGlow(level, address);
	}

	private void drop(ServerLevel level, BlockPos corner, List<Integer> oldAddr) {
		if (this.patches.remove(corner) != null) {
			this.setDirty();
			this.refreshAddressGlow(level, oldAddr);
		}
	}

	/** Another registered patch sharing a block with this one, or null. */
	private @Nullable BlockPos registeredOverlap(BlockPos corner) {
		for (BlockPos other : this.patches.keySet()) {
			if (!other.equals(corner) && ScuttlerStations.overlaps(other, corner)) {
				return other;
			}
		}
		return null;
	}

	private int countOthersWithAddress(BlockPos corner, List<Integer> address) {
		int count = 0;
		for (PatchEntry other : this.patches.values()) {
			if (!other.corner.equals(corner) && other.address.equals(address)) {
				count++;
			}
		}
		return count;
	}

	private Set<List<Integer>> usedAddresses() {
		Set<List<Integer>> used = new HashSet<>();
		for (PatchEntry e : this.patches.values()) {
			if (!e.address.isEmpty()) {
				used.add(e.address);
			}
		}
		return used;
	}

	private static boolean isConflictPending(ResourceKey<Level> dim, BlockPos corner) {
		for (PendingConflict c : PENDING_CONFLICTS) {
			if (c.dimension().equals(dim) && c.corner().equals(corner)) {
				return true;
			}
		}
		return false;
	}

	private static void cancelConflict(ResourceKey<Level> dim, BlockPos corner) {
		PENDING_CONFLICTS.removeIf(c -> c.dimension().equals(dim) && c.corner().equals(corner));
	}

	private void resolveConflict(ServerLevel level, BlockPos corner) {
		if (!ScuttlerStations.patchLoaded(level, corner) || !ScuttlerStations.hasSculkBase(level, corner)) {
			return;
		}
		List<Integer> address = ScuttlerStations.patchAddress(level, corner);
		if (address.isEmpty() || this.registeredOverlap(corner) != null
				|| this.countOthersWithAddress(corner, address) < WorldTweaksTuning.SCUTTLER_MAX_PATCHES_PER_ADDRESS) {
			this.syncPatch(level, corner);
			return;
		}
		int[] pattern = pickUnusedPattern(this.usedAddresses(), ScuttlerRunes.runeCount());
		if (pattern == null) {
			return;
		}
		List<BlockPos> blocks = ScuttlerStations.patchBlocks(corner);
		for (int i = 0; i < blocks.size(); i++) {
			BlockPos p = blocks.get(i);
			ScuttlerRunes.set(level, p, Direction.UP, pattern[i]);
			level.sendParticles(ParticleTypes.SCULK_SOUL, p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.03);
			level.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, 4, 0.2, 0.08, 0.2, 0.02);
			level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, 3, 0.2, 0.08, 0.2, 0.02);
		}
		level.playSound(null, corner.getX() + 1.0, corner.getY() + 1.0, corner.getZ() + 1.0,
				SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 0.6F, 1.25F);
		this.syncPatch(level, corner);
	}

	/** First unused 2x2 rune pattern (NW, NE, SW, SE) of runes 0 to {@code runeCount} - 1: the curated list, then every 4-rune combo. */
	public static int @Nullable [] pickUnusedPattern(Set<List<Integer>> usedAddresses, int runeCount) {
		for (int[] pattern : SUGGESTED_PATTERNS) {
			List<Integer> sorted = List.of(pattern[0], pattern[1], pattern[2], pattern[3]).stream().sorted().toList();
			if (sorted.getLast() < runeCount && !usedAddresses.contains(sorted)) {
				return pattern.clone();
			}
		}
		int n = runeCount;
		int total = n * n * n * n;
		for (int code = 0; code < total; code++) {
			int d = code % n;
			int c = (code / n) % n;
			int b = (code / (n * n)) % n;
			int a = code / (n * n * n);
			if (a > b || b > c || c > d) {
				continue;
			}
			if (!usedAddresses.contains(List.of(a, b, c, d))) {
				return new int[] { a, b, c, d };
			}
		}
		return null;
	}

	/** Refreshes the cached barrel rune list for a registered patch. */
	public void refreshBarrels(ServerLevel level, BlockPos corner) {
		if (!ScuttlerStations.stationsLoaded(level, corner)) {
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

	/** Whether this Scuttler may take the patch: nobody holds it, it does, or its holder is gone (not loaded, not underground). */
	public boolean canClaim(ServerLevel level, BlockPos corner, UUID scuttlerId) {
		PatchEntry entry = this.patches.get(corner);
		if (entry == null || entry.scuttler.isEmpty() || entry.scuttler.get().equals(scuttlerId)) {
			return true;
		}
		UUID holder = entry.scuttler.get();
		boolean present = level.getEntity(holder) instanceof ScuttlerGolem g && g.isAlive() && corner.equals(g.homePatch())
				|| ScuttlerTransit.get(level).find(holder) != null;
		return !present;
	}

	/** Assigns a Scuttler to its home patch (creating/syncing the entry if carved); false if another Scuttler holds it. */
	public boolean assignScuttler(ServerLevel level, BlockPos corner, UUID scuttlerId) {
		this.syncPatch(level, corner);
		if (!this.canClaim(level, corner, scuttlerId)) {
			return false;
		}
		PatchEntry entry = this.patches.get(corner);
		if (entry != null && (entry.scuttler.isEmpty() || !entry.scuttler.get().equals(scuttlerId))) {
			entry.scuttler = Optional.of(scuttlerId);
			this.setDirty();
			this.refreshAddressGlow(level, entry.address);
		}
		return true;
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

	/** Whether a patch is fully set up: a partner with the same address exists and one of the pair has a Scuttler (it carries both ways). */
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
				staffed |= other.scuttler.isPresent();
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

	/** Lights a patch's top runes while it isn't set up or a Scuttler is digging through it; dims them otherwise. */
	public void refreshPatchGlow(ServerLevel level, BlockPos corner) {
		if (!ScuttlerStations.patchLoaded(level, corner)) {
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

	/** Forgets every patch, pending conflict, glow timer and traveller inside {@code box} (tests clean up with it). */
	public static void forgetIn(ServerLevel level, BoundingBox box) {
		ResourceKey<Level> dim = level.dimension();
		ScuttlerNetwork net = get(level);
		if (net.patches.keySet().removeIf(box::isInside)) {
			net.setDirty();
		}
		PENDING_CONFLICTS.removeIf(c -> c.dimension().equals(dim) && box.isInside(c.corner()));
		TEMP_GLOWS.removeIf(g -> g.dimension().equals(dim) && box.isInside(g.pos()));
		for (Map<BlockPos, Set<UUID>> byPos : List.of(ACTIVE_PATCHES.getOrDefault(dim, new HashMap<>()), ACTIVE_CEILINGS.getOrDefault(dim, new HashMap<>()))) {
			byPos.keySet().removeIf(box::isInside);
		}
		ScuttlerTransit.get(level).forgetIn(box);
	}

	private static boolean contains(BlockPos corner, BlockPos pos) {
		return pos.getY() == corner.getY()
				&& pos.getX() >= corner.getX() && pos.getX() <= corner.getX() + 1
				&& pos.getZ() >= corner.getZ() && pos.getZ() <= corner.getZ() + 1;
	}
}
