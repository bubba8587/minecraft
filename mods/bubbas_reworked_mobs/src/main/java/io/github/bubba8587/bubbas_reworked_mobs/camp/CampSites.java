// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jspecify.annotations.Nullable;

/**
 * A level's camps and pillager outposts: arming, rosters, resets, quieting (specs/monster-camps/banners-and-resets.md).
 */
public final class CampSites {
	public static final AttachmentType<List<CampSite>> SAVED = AttachmentRegistry.createPersistent(BubbasReworkedMobs.id("camp_sites"),
			CampSite.CODEC.listOf());

	private static final class Sites {
		final Map<Long, CampSite> byId = new LinkedHashMap<>();
		long lastDay = Long.MIN_VALUE;
	}

	private static final Map<ServerLevel, Sites> LEVELS = new WeakHashMap<>();

	private CampSites() {
	}

	private static Sites sites(ServerLevel level) {
		return LEVELS.computeIfAbsent(level, l -> {
			Sites sites = new Sites();
			List<CampSite> saved = l.getAttached(SAVED);
			if (saved != null) {
				for (CampSite site : saved) {
					sites.byId.put(site.id, site);
				}
			}
			return sites;
		});
	}

	/** Marks the level's camps changed (saved with it). */
	static void save(ServerLevel level) {
		level.setAttached(SAVED, List.copyOf(sites(level).byId.values()));
	}

	/** Drops the in-memory camps so the next lookup reads them back from the saved attachment (tests: a reload). */
	public static void reloadFromSaved(ServerLevel level) {
		LEVELS.remove(level);
	}

	/** Every registered camp and outpost of the level. */
	public static List<CampSite> all(ServerLevel level) {
		return List.copyOf(sites(level).byId.values());
	}

	public static @Nullable CampSite get(ServerLevel level, long id) {
		return sites(level).byId.get(id);
	}

	/** Registers a camp built by hand (the command, tests) from its piece. */
	public static CampSite register(ServerLevel level, CampPiece piece) {
		long id = ChunkPos.containing(piece.centre()).pack();
		CampSite site = CampSite.camp(id, piece, piece.towerSpots(), piece.groundSpots());
		sites(level).byId.put(id, site);
		save(level);
		return site;
	}

	/** Registers a pillager outpost's box and watchtower by hand (tests); normally outposts are found from their structure. */
	public static CampSite registerOutpost(ServerLevel level, BoundingBox box, @Nullable BoundingBox tower) {
		long id = ChunkPos.containing(box.getCenter()).pack() ^ 0x7905L;
		CampSite site = CampSite.outpost(id, box, tower);
		sites(level).byId.put(id, site);
		save(level);
		return site;
	}

	/** Forgets the camps and outposts whose centre lies in {@code box} (tests: a finished test's area). */
	public static void forgetIn(ServerLevel level, BoundingBox box) {
		if (sites(level).byId.values().removeIf(site -> box.isInside(site.centre))) {
			save(level);
		}
	}

	// --- ticking ----------------------------------------------------------------------------------

	public static void tick(ServerLevel level) {
		if (level.getGameTime() % CampTuning.CHECK_TICKS != 0) {
			return;
		}
		List<ServerPlayer> players = level.players().stream().filter(EntitySelector.NO_SPECTATORS).toList();
		List<ServerPlayer> fighters = players.stream().filter(EntitySelector.NO_CREATIVE_OR_SPECTATOR).toList();
		boolean changed = false;
		boolean awake = CampHaunting.awakened(level.getServer());
		for (ServerPlayer player : players) {
			changed |= discover(level, player.chunkPosition());
		}
		Sites sites = sites(level);
		for (CampSite site : sites.byId.values()) {
			if (nearest(players, site.centre) <= CampTuning.AWAY_RANGE) {
				if (site.isOutpost() && site.tower == null) {
					site.tower = towerOf(level, site.id);
				}
				changed |= refresh(level, site);
				if (!site.tidied && tidy(level, site)) {
					changed = true;
				}
				if (awake && !site.haunted && (!site.isOutpost() || site.tidied)) {
					changed |= CampHaunting.haunt(level, site);
				}
				if (site.haunted && site.spawned) {
					CampHaunting.ambient(level, site);
				}
			}
			if (site.armed && !site.quieted() && !site.spawned && nearest(fighters, site.centre) <= CampTuning.TRIGGER_RANGE
					&& level.getChunkSource().getChunkNow(site.centre.getX() >> 4, site.centre.getZ() >> 4) != null) {
				if (site.isOutpost()) {
					if (site.tower == null) {
						site.tower = towerOf(level, site.id);
					}
					if (!CampRoster.outpostLoaded(level, site)) {
						continue; // its watchtower's chunks first
					}
				}
				List<net.minecraft.world.entity.Mob> spawned = CampRoster.spawn(level, site);
				if (site.haunted) {
					spawned.forEach(mob -> CampHaunting.appear(level, mob));
				}
				changed = true;
			}
		}
		// Once a day: cleared camps with a banner standing may reset while nobody is near.
		long day = Math.floorDiv(level.getOverworldClockTime(), 24000L);
		if (sites.lastDay == Long.MIN_VALUE) {
			sites.lastDay = day;
		} else if (day != sites.lastDay) {
			sites.lastDay = day;
			for (CampSite site : sites.byId.values()) {
				if (nearest(players, site.centre) > CampTuning.AWAY_RANGE && tryReset(level, site, false)) {
					changed = true;
				}
			}
		}
		if (changed) {
			save(level);
		}
	}

	/** Runs the daily reset check now, whoever is near; {@code sure} skips the chance. Returns how many camps reset. */
	public static int resetCheck(ServerLevel level, boolean sure) {
		int reset = 0;
		for (CampSite site : sites(level).byId.values()) {
			if (tryReset(level, site, sure)) {
				reset++;
			}
		}
		save(level);
		return reset;
	}

	/** The reset check for one camp now ({@code sure} skips the chance); true if it reset. */
	public static boolean resetCheck(ServerLevel level, CampSite site, boolean sure) {
		boolean reset = tryReset(level, site, sure);
		save(level);
		return reset;
	}

	/** A cleared, armed, unquiet camp resets (by chance unless {@code sure}, or always when re-armed); true if it did. */
	private static boolean tryReset(ServerLevel level, CampSite site, boolean sure) {
		if (!site.spawned || !site.members.isEmpty() || !site.armed || site.quieted()
				|| !(sure || site.rearmed || level.getRandom().nextFloat() < CampTuning.RESET_CHANCE)) {
			return false;
		}
		site.spawned = false;
		site.rearmed = false;
		return true;
	}

	/** Turns a camp haunted now, whether or not the world has reached Finality (the command, tests); false if its box isn't loaded. */
	public static boolean haunt(ServerLevel level, CampSite site) {
		boolean done = CampHaunting.haunt(level, site);
		save(level);
		return done;
	}

	/** Re-reads a camp's banners and fire now; returns whether its banners stand, null when its box isn't loaded. */
	public static @Nullable Boolean recheck(ServerLevel level, CampSite site) {
		refresh(level, site);
		save(level);
		return CampBanners.standsIn(level, site.box, site.kind, site.haunted || CampHaunting.awakened(level.getServer()));
	}

	/** Re-reads whether a camp's banners stand and a fire burns in it; true if either changed. */
	private static boolean refresh(ServerLevel level, CampSite site) {
		boolean changed = false;
		boolean awake = CampHaunting.awakened(level.getServer());
		List<net.minecraft.world.level.block.entity.BannerBlockEntity> banners = io.github.bubba8587.bubbas_reworked_mobs.world.LoadedBlockEntities.in(level,
				net.minecraft.world.level.block.entity.BannerBlockEntity.class, site.box);
		Boolean stands = banners == null ? null : banners.stream().anyMatch(banner -> CampHaunting.isKey(banner, site, awake));
		if (banners != null) {
			changed |= CampHaunting.remember(site, banners, awake);
		}
		if (stands != null && stands != site.armed) {
			if (stands && site.spawned && site.members.isEmpty()) {
				site.rearmed = true; // a banner put back in a cleared camp
			}
			if (stands && !site.armed) {
				io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.awardIn(level,
						net.minecraft.world.phys.AABB.of(site.box).inflate(CampTuning.ADVANCEMENT_MARGIN), "camp_rearmed");
			}
			if (!stands && site.armed && (!site.isOutpost() || site.tidied)) {
				CampCleared.play(level, site);
				net.minecraft.world.phys.AABB area = net.minecraft.world.phys.AABB.of(site.box).inflate(CampTuning.ADVANCEMENT_MARGIN);
				io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.awardIn(level, area, "camp_cleared");
				if (site.haunted) {
					CampHaunting.notifyCleared(level, area);
				}
			}
			site.armed = stands;
			changed = true;
		}
		if (!site.isOutpost()) {
			Boolean fire = CampBanners.litFireIn(level, site.box);
			if (fire != null && fire != site.quiet) {
				if (fire && site.armed && !site.haunted) {
					io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.awardIn(level,
							net.minecraft.world.phys.AABB.of(site.box).inflate(CampTuning.ADVANCEMENT_MARGIN), "camp_quieted");
				}
				site.quiet = fire;
				changed = true;
			}
		}
		return changed;
	}

	/**
	 * First-visit tidy of a mini dungeon (once, when every chunk of its rooms and tunnels is loaded): fluids and
	 * light-giving blocks in its air become air. A pillager outpost's: a banner if it has none. True if it ran.
	 */
	public static boolean tidy(ServerLevel level, CampSite site) {
		if (site.isOutpost()) {
			return CampRoster.bannerOutpost(level, site);
		}
		List<BoundingBox> boxes = new ArrayList<>();
		for (CampSite.Floor floor : site.floors) {
			boxes.add(floor.room());
			boxes.addAll(floor.tunnel());
		}
		for (BoundingBox box : boxes) {
			for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
				for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
					if (level.getChunkSource().getChunkNow(cx, cz) == null) {
						return false;
					}
				}
			}
		}
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (BoundingBox box : boxes) {
			for (int x = box.minX(); x <= box.maxX(); x++) {
				for (int y = box.minY(); y <= box.maxY(); y++) {
					for (int z = box.minZ(); z <= box.maxZ(); z++) {
						var state = level.getBlockState(at.set(x, y, z));
						if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
								&& state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) {
							level.setBlock(at, state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, false), 3);
						} else if (!state.getFluidState().isEmpty() || state.getLightEmission() > 0) {
							level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
						}
					}
				}
			}
		}
		site.tidied = true;
		return true;
	}

	private static double nearest(List<ServerPlayer> players, BlockPos centre) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer player : players) {
			double dx = player.getX() - (centre.getX() + 0.5);
			double dz = player.getZ() - (centre.getZ() + 0.5);
			best = Math.min(best, Math.sqrt(dx * dx + dz * dz));
		}
		return best;
	}

	/** Registers camps and outposts referenced by the loaded chunks round {@code around}; returns whether any were new. */
	private static boolean discover(ServerLevel level, ChunkPos around) {
		var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		Structure camp = structures.getValue(Camps.CAMP_KEY);
		Structure nether = structures.getValue(Camps.OUTPOST_KEY);
		Structure outpost = structures.getValue(BuiltinStructures.PILLAGER_OUTPOST);
		Sites sites = sites(level);
		boolean found = false;
		int r = CampTuning.DISCOVER_CHUNKS;
		for (int cx = around.x() - r; cx <= around.x() + r; cx++) {
			for (int cz = around.z() - r; cz <= around.z() + r; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				if (nether != null) {
					found |= register(level, sites, nether, chunk.getReferencesForStructure(nether), false);
				}
				if (camp != null) {
					found |= register(level, sites, camp, chunk.getReferencesForStructure(camp), false);
				}
				if (outpost != null) {
					found |= register(level, sites, outpost, chunk.getReferencesForStructure(outpost), true);
				}
			}
		}
		return found;
	}

	private static boolean register(ServerLevel level, Sites sites, Structure structure, LongSet references, boolean isOutpost) {
		boolean found = false;
		for (long ref : references) {
			if (sites.byId.containsKey(ref)) {
				continue;
			}
			ChunkAccess startChunk = level.getChunk(ChunkPos.getX(ref), ChunkPos.getZ(ref), ChunkStatus.STRUCTURE_STARTS, false);
			if (startChunk == null) {
				continue;
			}
			StructureStart start = startChunk.getStartForStructure(structure);
			if (start == null) {
				continue;
			}
			if (isOutpost) {
				sites.byId.put(ref, CampSite.outpost(ref, start.getBoundingBox(), tallest(start)));
				found = true;
			} else if (!start.getPieces().isEmpty() && start.getPieces().getFirst() instanceof CampPiece piece) {
				sites.byId.put(ref, CampSite.camp(ref, piece, piece.towerSpots(), piece.groundSpots()));
				found = true;
			}
		}
		return found;
	}

	/** A pillager outpost's watchtower: the tallest piece of its start (vanilla's is 21 high, the rest of the outpost low). */
	private static @Nullable BoundingBox tallest(StructureStart start) {
		BoundingBox best = null;
		for (var piece : start.getPieces()) {
			BoundingBox box = piece.getBoundingBox();
			if (best == null || box.getYSpan() > best.getYSpan()) {
				best = box;
			}
		}
		return best;
	}

	/** An outpost saved before its watchtower was kept: read it again from its start chunk, or null. */
	private static @Nullable BoundingBox towerOf(ServerLevel level, long id) {
		Structure outpost = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(BuiltinStructures.PILLAGER_OUTPOST);
		ChunkAccess chunk = outpost == null ? null : level.getChunk(ChunkPos.getX(id), ChunkPos.getZ(id), ChunkStatus.STRUCTURE_STARTS, false);
		StructureStart start = chunk == null ? null : chunk.getStartForStructure(outpost);
		return start == null ? null : tallest(start);
	}

	// --- the outpost's boss -----------------------------------------------------------------------

	/** An outpost's boss on a roster spawn: the living one, loaded; or none, and whether a new one may be made. */
	public record BossLookup(io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.@Nullable BossPiglin alive, boolean free) {
	}

	/**
	 * Its boss, by the UUID it remembers, loaded anywhere; a remembered boss not loaded is still out there (no new one)
	 * unless {@link io.github.bubba8587.bubbas_reworked_mobs.world.Absence#surelyGone}. With none remembered (older saves), a boss
	 * of this outpost near it.
	 */
	public static BossLookup boss(ServerLevel level, CampSite site) {
		CampSite.Boss known = site.boss;
		if (known != null) {
			if (level.getEntity(known.id()) instanceof io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglin boss && boss.isAlive()) {
				return new BossLookup(boss, false);
			}
			if (!io.github.bubba8587.bubbas_reworked_mobs.world.Absence.surelyGone(level, known.id(), known.at())) {
				return new BossLookup(null, false);
			}
			site.boss = null;
			save(level);
		}
		List<io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglin> near = io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglin.of(level, site);
		if (!near.isEmpty()) {
			seen(level, site, near.getFirst());
			return new BossLookup(near.getFirst(), false);
		}
		return new BossLookup(null, true);
	}

	/** A boss of the outpost is loaded: remembered (adopted when none is), his last spot kept to the chunk. */
	public static void seen(ServerLevel level, CampSite site, Entity boss) {
		CampSite.Boss known = site.boss;
		if (known == null || known.id().equals(boss.getUUID()) && ChunkPos.pack(known.at()) != ChunkPos.pack(boss.blockPosition())) {
			site.boss = new CampSite.Boss(boss.getUUID(), boss.blockPosition());
			save(level);
		}
	}

	/** A boss of the outpost stopped being loaded: forgotten if destroyed (killed, escaped, converted), else his last spot kept. */
	public static void bossLeft(ServerLevel level, CampSite site, Entity boss, boolean destroyed) {
		CampSite.Boss known = site.boss;
		if (known == null || !known.id().equals(boss.getUUID())) {
			return;
		}
		site.boss = destroyed ? null : new CampSite.Boss(boss.getUUID(), boss.blockPosition());
		if (destroyed) {
			site.bossSlain = true;
		}
		save(level);
	}

	// --- the roster's deaths ----------------------------------------------------------------------

	/** A camp mob left the world for good: off its camp's roster. */
	public static void removed(ServerLevel level, Entity entity) {
		CampSite site = siteOf(level, entity);
		if (site != null && site.members.remove(entity.getUUID())) {
			save(level);
		}
	}

	/** A camp mob converted (zombie to drowned, skeleton to stray): the new mob takes its place on the roster and its home (vanilla copies the tags). */
	public static void converted(ServerLevel level, net.minecraft.world.entity.Mob from, net.minecraft.world.entity.Mob to) {
		if (from.hasHome() && !to.hasHome()) {
			to.setHomeTo(from.getHomePosition(), from.getHomeRadius());
		}
		if (CampHaunting.isHaunted(from)) {
			CampHaunting.mark(to);
		}
		CampSite site = siteOf(level, from);
		if (site != null) {
			site.members.remove(from.getUUID());
			if (!site.members.contains(to.getUUID())) {
				site.members.add(to.getUUID());
			}
			save(level);
		}
	}

	/** The camp a member belongs to (its camp tag), or null. */
	static @Nullable CampSite siteOf(ServerLevel level, Entity entity) {
		for (String tag : entity.entityTags()) {
			if (tag.startsWith(CampTuning.CAMP_TAG + ":")) {
				try {
					return sites(level).byId.get(Long.parseLong(tag.substring(CampTuning.CAMP_TAG.length() + 1)));
				} catch (NumberFormatException ignored) {
					// not ours
				}
			}
		}
		return null;
	}
}
