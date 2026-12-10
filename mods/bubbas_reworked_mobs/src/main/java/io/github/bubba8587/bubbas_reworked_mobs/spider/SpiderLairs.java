// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.spider;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger;
import io.github.bubba8587.bubbas_reworked_mobs.world.Absence;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A level's giant spider lairs (specs/spiders/lairs.md): woken when a player comes near (webs strung, the giant out),
 * a new giant while everyone's away if a web still stands, cleared for good when every web is down.
 */
public final class SpiderLairs {
	/** Entity tag on a lair's giant; with ":<id>" its lair. */
	public static final String LAIR_TAG = BubbasReworkedMobs.MOD_ID + ".lair";

	/** One lair: where, its trees, and how it stands. */
	public static final class Lair {
		static final Codec<Lair> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("id").forGetter(l -> l.id),
				Codec.LONG.fieldOf("seed").forGetter(l -> l.seed),
				BlockPos.CODEC.fieldOf("centre").forGetter(l -> l.centre),
				BlockPos.CODEC.listOf().fieldOf("trees").forGetter(l -> l.trees),
				Codec.INT.fieldOf("entrance").forGetter(l -> l.entrance),
				Codec.BOOL.optionalFieldOf("woken", false).forGetter(l -> l.woken),
				SpiderTerritories.WebSpot.CODEC.listOf().optionalFieldOf("webs", List.of()).forGetter(l -> List.copyOf(l.webs)),
				UUIDUtil.CODEC.optionalFieldOf("giant").forGetter(l -> Optional.ofNullable(l.giant)),
				Codec.BOOL.optionalFieldOf("due", false).forGetter(l -> l.due),
				Codec.BOOL.optionalFieldOf("cleared", false).forGetter(l -> l.cleared)).apply(i, Lair::new));

		public final long id;
		final long seed;
		public final BlockPos centre;
		/** Each tree's north-west trunk column at its footing. */
		final List<BlockPos> trees;
		final int entrance;
		boolean woken;
		final List<SpiderTerritories.WebSpot> webs;
		@Nullable UUID giant;
		/** A new giant comes out the next time someone is near. */
		boolean due;
		boolean cleared;

		Lair(long id, long seed, BlockPos centre, List<BlockPos> trees, int entrance, boolean woken, List<SpiderTerritories.WebSpot> webs,
				Optional<UUID> giant, boolean due, boolean cleared) {
			this.id = id;
			this.seed = seed;
			this.centre = centre;
			this.trees = List.copyOf(trees);
			this.entrance = entrance;
			this.woken = woken;
			this.webs = new ArrayList<>(webs);
			this.giant = giant.orElse(null);
			this.due = due;
			this.cleared = cleared;
		}

		static Lair of(long id, LairPiece piece) {
			List<BlockPos> trees = piece.trees().stream().map(t -> new BlockPos(t.x(), t.y(), t.z())).toList();
			return new Lair(id, piece.seed(), piece.centre(), trees, piece.entrance(), false, List.of(), Optional.empty(), false, false);
		}

		public boolean woken() {
			return woken;
		}

		public boolean cleared() {
			return cleared;
		}

		public @Nullable UUID giant() {
			return giant;
		}

		public List<SpiderTerritories.WebSpot> webs() {
			return List.copyOf(webs);
		}

		/** The giant's territory square: the lair's chunk and every one round it (3x3 chunks, centred on the lair). */
		int minChunkX() {
			return SectionPos.blockToSectionCoord(centre.getX()) - 1;
		}

		int minChunkZ() {
			return SectionPos.blockToSectionCoord(centre.getZ()) - 1;
		}

		/** Everything the lair stands in: the chunks round its centre's. */
		public AABB area() {
			int r = SpiderTuning.LAIR_REACH;
			return new AABB(centre.getX() - r, centre.getY() - 8, centre.getZ() - r, centre.getX() + r + 1, centre.getY() + SpiderTuning.LAIR_ROOF + 16,
					centre.getZ() + r + 1);
		}
	}

	public static final AttachmentType<List<Lair>> SAVED = AttachmentRegistry.createPersistent(BubbasReworkedMobs.id("spider_lairs"), Lair.CODEC.listOf());

	private static final class Lairs {
		final Map<Long, Lair> byId = new LinkedHashMap<>();
		long lastDay = Long.MIN_VALUE;
	}

	private static final Map<ServerLevel, Lairs> LEVELS = new WeakHashMap<>();

	private SpiderLairs() {
	}

	private static Lairs lairs(ServerLevel level) {
		return LEVELS.computeIfAbsent(level, l -> {
			Lairs lairs = new Lairs();
			List<Lair> saved = l.getAttached(SAVED);
			if (saved != null) {
				for (Lair lair : saved) {
					lairs.byId.put(lair.id, lair);
				}
			}
			return lairs;
		});
	}

	static void save(ServerLevel level) {
		level.setAttached(SAVED, List.copyOf(lairs(level).byId.values()));
	}

	public static List<Lair> all(ServerLevel level) {
		return List.copyOf(lairs(level).byId.values());
	}

	public static @Nullable Lair get(ServerLevel level, long id) {
		return lairs(level).byId.get(id);
	}

	/** Registers a lair built by hand (the command, tests). */
	public static Lair register(ServerLevel level, LairPiece piece) {
		long id = ChunkPos.containing(piece.centre()).pack();
		Lair lair = Lair.of(id, piece);
		lairs(level).byId.put(id, lair);
		save(level);
		return lair;
	}

	/** Forgets the lairs whose centre lies in {@code box} (tests). */
	public static void forgetIn(ServerLevel level, BoundingBox box) {
		if (lairs(level).byId.values().removeIf(l -> box.isInside(l.centre))) {
			save(level);
		}
	}

	/** Drops the in-memory lairs so the next lookup reads them back (tests: a reload). */
	public static void reloadFromSaved(ServerLevel level) {
		LEVELS.remove(level);
	}

	// --- ticking --------------------------------------------------------------------------------------

	public static void tick(ServerLevel level) {
		if (level.getGameTime() % SpiderTuning.LAIR_CHECK_TICKS != 0) {
			return;
		}
		List<ServerPlayer> players = level.players().stream().filter(EntitySelector.NO_SPECTATORS).toList();
		List<ServerPlayer> fighters = players.stream().filter(EntitySelector.NO_CREATIVE_OR_SPECTATOR).toList();
		boolean changed = false;
		for (ServerPlayer player : players) {
			changed |= discover(level, player.chunkPosition());
		}
		Lairs lairs = lairs(level);
		for (Lair lair : lairs.byId.values()) {
			if (lair.cleared || !loaded(level, lair)) {
				continue;
			}
			if (nearest(players, lair.centre) <= SpiderTuning.LAIR_AWAY_RANGE) {
				changed |= refresh(level, lair);
			}
			if (!lair.cleared && nearest(fighters, lair.centre) <= SpiderTuning.LAIR_TRIGGER_RANGE) {
				changed |= wake(level, lair);
			}
		}
		long day = Math.floorDiv(level.getOverworldClockTime(), 24000L);
		if (lairs.lastDay == Long.MIN_VALUE) {
			lairs.lastDay = day;
		} else if (day != lairs.lastDay) {
			lairs.lastDay = day;
			for (Lair lair : lairs.byId.values()) {
				if (nearest(players, lair.centre) > SpiderTuning.LAIR_AWAY_RANGE && tryReset(level, lair, false)) {
					changed = true;
				}
			}
		}
		if (changed) {
			save(level);
		}
	}

	/** Every chunk the lair stands in is loaded with its entities. */
	private static boolean loaded(ServerLevel level, Lair lair) {
		return ChunkPos.rangeClosed(ChunkPos.containing(lair.centre), 1).allMatch(c -> level.areEntitiesLoaded(c.pack()));
	}

	/**
	 * Wakes a lair someone came near: the first time its webs are strung and cocoons hung; whenever it has no giant
	 * and one is due (the first time, or a refill), the giant comes out. True if anything changed.
	 */
	public static boolean wake(ServerLevel level, Lair lair) {
		boolean changed = false;
		if (!lair.woken) {
			dress(level, lair);
			lair.woken = true;
			lair.due = true;
			changed = true;
		}
		if (lair.due && lair.giant == null && !lair.cleared) {
			changed |= spawnGiant(level, lair);
		}
		return changed;
	}

	/** Strings the lair's webs, crowded in the middle: the home web high over the glade, more close round it, one in every gap between trees. */
	private static void dress(ServerLevel level, Lair lair) {
		RandomSource random = RandomSource.create(lair.seed ^ 0x51DE4L);
		int roof = lair.centre.getY() + SpiderTuning.LAIR_ROOF;
		double cx = lair.centre.getX() + 0.5;
		double cz = lair.centre.getZ() + 0.5;
		List<SpunWeb> webs = new ArrayList<>();
		for (int i = 0; i <= SpiderTuning.LAIR_GLADE_WEBS; i++) {
			Vec3 hub;
			if (i == 0) {
				hub = new Vec3(cx, roof - 6.5, cz);
			} else {
				double a = random.nextDouble() * Math.PI * 2.0;
				hub = new Vec3(cx + Math.cos(a) * SpiderTuning.LAIR_GLADE_WEB_RING, roof - 9.5 + random.nextInt(4), cz + Math.sin(a) * SpiderTuning.LAIR_GLADE_WEB_RING);
			}
			SpunWeb web = SpunWeb.spin(level, hub, lair.seed + i, SpiderTuning.NEST_WEB_RAYS, 0.4, SpiderTuning.NEST_WEB_REACH, List.of(),
					SpiderTuning.NEST_WEB_STRANDS, 0.05F, SpiderTuning.TREE_WEB_TIE_OFFS);
			if (web != null) {
				webs.add(web);
			}
		}
		for (int i = 0; i < lair.trees.size(); i++) {
			BlockPos a = lair.trees.get(i);
			BlockPos b = lair.trees.get((i + 1) % lair.trees.size());
			int y = roof - 9 + random.nextInt(6);
			Vec3 ca = new Vec3(a.getX() + 1.0, y + 0.5, a.getZ() + 1.0);
			Vec3 cb = new Vec3(b.getX() + 1.0, y + 0.5, b.getZ() + 1.0);
			Vec3 along = cb.subtract(ca).normalize();
			List<Vec3> extra = new ArrayList<>();
			for (int k = -2; k <= 3; k++) {
				extra.add(ca.add(along.scale(1.05)).add(0, k * 1.1 + random.nextDouble() * 0.4, 0));
				extra.add(cb.subtract(along.scale(1.05)).add(0, k * 1.1 + random.nextDouble() * 0.4, 0));
			}
			SpunWeb web = SpunWeb.spin(level, ca.lerp(cb, 0.5), lair.seed + 100 + i, SpiderTuning.TREE_WEB_RAYS, 0.2, SpiderTuning.TREE_WEB_REACH, extra,
					SpiderTuning.TREE_WEB_STRANDS, 0.0F, SpiderTuning.TREE_WEB_TIE_OFFS);
			if (web != null) {
				webs.add(web);
			}
		}
		lair.webs.clear();
		for (SpunWeb web : webs) {
			lair.webs.add(new SpiderTerritories.WebSpot(web.getUUID(), BlockPos.containing(web.position())));
		}
		cocoons(level, lair, random, roof);
	}

	/** Cocooned prey hanging from the web roof over the glade. */
	private static void cocoons(ServerLevel level, Lair lair, RandomSource random, int roof) {
		List<EntityType<? extends Mob>> prey = List.of(EntityTypes.PIG, EntityTypes.SHEEP, EntityTypes.CHICKEN);
		for (int i = 0; i < SpiderTuning.LAIR_COCOONS; i++) {
			double a = random.nextDouble() * Math.PI * 2.0;
			double r = 2.5 + random.nextDouble() * 4.0;
			int x = (int) Math.floor(lair.centre.getX() + 0.5 + Math.cos(a) * r);
			int z = (int) Math.floor(lair.centre.getZ() + 0.5 + Math.sin(a) * r);
			int top = roof + 2;
			while (top > lair.centre.getY() + 4 && level.getBlockState(new BlockPos(x, top, z)).isAir()) {
				top--;
			}
			while (top > lair.centre.getY() + 4 && !level.getBlockState(new BlockPos(x, top, z)).isAir()) {
				top--;
			}
			BlockState above = level.getBlockState(new BlockPos(x, top + 1, z));
			if (!above.is(Blocks.COBWEB) && !above.is(BlockTags.LEAVES) && !above.is(BlockTags.LOGS)) {
				continue;
			}
			Mob victim = prey.get(random.nextInt(prey.size())).create(level, EntitySpawnReason.STRUCTURE);
			if (victim == null) {
				continue;
			}
			victim.snapTo(x + 0.5, top - 2.5, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
			victim.setPersistenceRequired();
			level.addFreshEntity(victim);
			if (SilkCocoon.wrap(level, victim, new Vec3(x + 0.5, top + 1.0, z + 0.5)) == null) {
				victim.discard();
			}
		}
	}

	/** The lair's giant comes out in the glade and takes the lair as its territory. True if it did. */
	private static boolean spawnGiant(ServerLevel level, Lair lair) {
		GiantSpider giant = Spiders.GIANT_SPIDER.create(level, EntitySpawnReason.STRUCTURE);
		if (giant == null) {
			return false;
		}
		int x = lair.centre.getX();
		int z = lair.centre.getZ();
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		while (y > lair.centre.getY() - 4 && !level.getBlockState(new BlockPos(x, y - 1, z)).isSolid()) {
			y--;
		}
		giant.snapTo(x + 0.5, Math.min(y, lair.centre.getY() + 1), z + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
		giant.finalizeSpawn(level, level.getCurrentDifficultyAt(lair.centre), EntitySpawnReason.STRUCTURE, null);
		giant.setPersistenceRequired();
		giant.addTag(LAIR_TAG);
		giant.addTag(LAIR_TAG + ":" + lair.id);
		if (!level.addFreshEntity(giant)) {
			return false;
		}
		liveWebs(level, lair);
		SpiderTerritories.claimSquare(level, giant.getUUID(), lair.minChunkX(), lair.minChunkZ(), 3, lair.webs);
		if (!lair.webs.isEmpty() && level.getEntity(lair.webs.getFirst().id()) instanceof SpunWeb home) {
			giant.rememberWeb(home);
		}
		lair.giant = giant.getUUID();
		lair.due = false;
		return true;
	}

	/** The lair's giant was removed for good (killed, /kill). */
	public static void giantGone(ServerLevel level, Entity giant) {
		for (Lair lair : lairs(level).byId.values()) {
			if (giant.getUUID().equals(lair.giant)) {
				lair.giant = null;
				save(level);
			}
		}
	}

	/** Re-reads the lair's webs: its giant's new ones join, torn ones go; the last one down clears it. True if changed. */
	private static boolean refresh(ServerLevel level, Lair lair) {
		boolean changed = false;
		if (lair.giant != null) {
			SpiderTerritories.Territory t = SpiderTerritories.of(level, lair.giant);
			if (t != null) {
				for (SpiderTerritories.WebSpot spot : t.webs()) {
					if (lair.webs.stream().noneMatch(s -> s.id().equals(spot.id()))
							&& level.getEntity(spot.id()) instanceof SpunWeb web && !web.isRemoved()) {
						lair.webs.add(spot);
						changed = true;
					}
				}
			} else if (Absence.surelyGone(level, lair.giant, lair.centre)) {
				lair.giant = null;
				changed = true;
			}
		}
		if (!lair.woken) {
			return changed;
		}
		int before = lair.webs.size();
		liveWebs(level, lair);
		changed |= lair.webs.size() != before;
		if (lair.webs.isEmpty()) {
			lair.cleared = true;
			lair.due = false;
			cleared(level, lair);
			changed = true;
		}
		return changed;
	}

	/** Drops the lair's webs that are gone (all its chunks are loaded when this runs); returns the standing ones. */
	private static List<SpunWeb> liveWebs(ServerLevel level, Lair lair) {
		List<SpunWeb> out = new ArrayList<>();
		lair.webs.removeIf(spot -> {
			if (level.getEntity(spot.id()) instanceof SpunWeb web && !web.isRemoved()) {
				out.add(web);
				return false;
			}
			return !level.areEntitiesLoaded(ChunkPos.pack(spot.hub())) ? false : true;
		});
		return out;
	}

	/** A lair with no giant and a web standing gets one while everyone is away (by chance unless {@code sure}). */
	private static boolean tryReset(ServerLevel level, Lair lair, boolean sure) {
		if (!lair.woken || lair.cleared || lair.giant != null || lair.due || lair.webs.isEmpty()
				|| !(sure || level.getRandom().nextFloat() < SpiderTuning.LAIR_RESET_CHANCE)) {
			return false;
		}
		lair.due = true;
		return true;
	}

	/** Runs the daily refill check for one lair now ({@code sure} skips the chance); true if a giant is now due. */
	public static boolean resetCheck(ServerLevel level, Lair lair, boolean sure) {
		boolean due = tryReset(level, lair, sure);
		save(level);
		return due;
	}

	/** Re-reads a lair's webs now (tests, the command). */
	public static void recheck(ServerLevel level, Lair lair) {
		refresh(level, lair);
		save(level);
	}

	/** The cue when a lair's last web comes down: a shriek, the silk bursting into drifting ash, and the advancement. */
	private static void cleared(ServerLevel level, Lair lair) {
		int x = lair.centre.getX();
		int z = lair.centre.getZ();
		Vec3 at = new Vec3(x + 0.5, lair.centre.getY() + 2.0, z + 0.5);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.SPIDER_DEATH, SoundSource.HOSTILE, 3.0F, 0.5F);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.VAULT_DEACTIVATE, SoundSource.HOSTILE, 3.0F, 0.7F);
		BlockParticleOption silk = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState());
		level.sendParticles(silk, true, true, at.x, at.y + 3.0, at.z, 400, SpiderTuning.LAIR_GLADE * 0.6, 4.0, SpiderTuning.LAIR_GLADE * 0.6, 0.15);
		level.sendParticles(ParticleTypes.WHITE_ASH, true, true, at.x, at.y + 4.0, at.z, 600, SpiderTuning.LAIR_GLADE, 5.0, SpiderTuning.LAIR_GLADE, 0.02);
		RandomSource random = level.getRandom();
		for (int i = 0; i < 48; i++) {
			double a = Math.PI * 2.0 * i / 48;
			level.sendParticles(ParticleTypes.POOF, true, true, at.x + Math.cos(a) * 3.0, at.y - 1.0, at.z + Math.sin(a) * 3.0, 0,
					Math.cos(a) * 0.3, 0.05 + random.nextDouble() * 0.05, Math.sin(a) * 0.3, 1.0);
		}
		EventTrigger.awardIn(level, lair.area().inflate(SpiderTuning.LAIR_ADVANCEMENT_MARGIN), "lair_cleared");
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

	/** Registers lairs referenced by the loaded chunks round {@code around}; true if any were new. */
	private static boolean discover(ServerLevel level, ChunkPos around) {
		Structure lairStructure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Spiders.LAIR_KEY);
		if (lairStructure == null) {
			return false;
		}
		Lairs lairs = lairs(level);
		boolean found = false;
		int r = 4;
		for (int cx = around.x() - r; cx <= around.x() + r; cx++) {
			for (int cz = around.z() - r; cz <= around.z() + r; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				LongSet refs = chunk.getReferencesForStructure(lairStructure);
				for (long ref : refs) {
					if (lairs.byId.containsKey(ref)) {
						continue;
					}
					ChunkAccess startChunk = level.getChunk(ChunkPos.getX(ref), ChunkPos.getZ(ref), ChunkStatus.STRUCTURE_STARTS, false);
					StructureStart start = startChunk == null ? null : startChunk.getStartForStructure(lairStructure);
					if (start != null && !start.getPieces().isEmpty() && start.getPieces().getFirst() instanceof LairPiece piece) {
						lairs.byId.put(ref, Lair.of(ref, piece));
						found = true;
					}
				}
			}
		}
		return found;
	}

	/** Whether {@code entity} is a lair's giant. */
	public static boolean isLairGiant(LivingEntity entity) {
		return entity.entityTags().contains(LAIR_TAG);
	}
}
