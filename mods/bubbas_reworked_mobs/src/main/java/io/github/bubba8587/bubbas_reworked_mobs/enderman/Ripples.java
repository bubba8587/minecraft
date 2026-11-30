// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.enderman;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The ripple of a used Totem of the Beginning (Bubba's Totems & Artifacts, through api/Endermen): the ground round a
 * point goes back, ring by ring outward, to how it generated (the endermen's target world, {@link TargetWorld}).
 *
 * <p>It works on columns, each in one go: blocks of a terrain family standing where the generated
 * ground had air (piles, pillars, a creeper's spoil) are taken away top down, then from the bottom up air where
 * generated ground was is filled with that ground (holes, craters, strip mines), and the top layer gets its own
 * material back (sand where grass was). The same rules as the endermen's (specs/endermen/README.md, E1), minus their small
 * chance of taking unnatural blocks, plus the depth of a whole cylinder.
 *
 * <p>It never harms a build: it only ever changes air and terrain-family blocks (dirt, stone, sand...), never a block
 * entity, an unnatural block (planks, glass, torches...) or anything else natural (logs, ores, flowers...); a whole
 * column is skipped when it, or any column within {@link EndermanTuning#RIPPLE_PROTECT_RADIUS}, holds a
 * {@link #protective protective} block anywhere in the cylinder's height, so a house in a dug-out pit (its roof,
 * floor, door) keeps the air in and round it; no block is put where an entity stands; water and lava are never put
 * back or filled over. Structures and wards are skipped (the target world has no opinion there).
 *
 * <p>A pulse ({@link #pulse}) is the same ripple with odds: each change happens only with a chance (ore far less),
 * never on a block that can't be broken or that the player may
 * not touch; ore only ever comes back into air. See specs/endermen/README.md and specs/totems-artifacts/README.md.
 *
 * <p>Cost: one pass over the cylinder (each block read once or twice). It works chunk by chunk, nearest first, asking
 * for at most {@link EndermanTuning#RIPPLE_WAVE_CHUNKS} chunks' generated terrain at a time, and all ripples in a level
 * together look at about {@link EndermanTuning#RIPPLE_BLOCKS_PER_TICK} blocks a tick; a big ripple's ring falls
 * behind its pace rather than skipping ground. A chunk whose generated terrain is still being worked out when the
 * ring reaches it waits (up to {@link EndermanTuning#RIPPLE_PENDING_TICKS}). One ripple per centre at a time.
 */
public final class Ripples {
	/** Family blocks that terrain generation never makes on its own: built with, or trodden into paths. */
	private static final Set<Block> PLACED_LOOKING = Set.of(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLED_DEEPSLATE,
			Blocks.SMOOTH_STONE, Blocks.DIRT_PATH);
	/** Natural features that hollow out stone the target world can't reproduce: a geode's shell keeps its middle. */
	private static final Set<Block> HOLLOW_FEATURES = Set.of(Blocks.AMETHYST_BLOCK, Blocks.BUDDING_AMETHYST, Blocks.SMOOTH_BASALT,
			Blocks.AMETHYST_CLUSTER, Blocks.LARGE_AMETHYST_BUD, Blocks.MEDIUM_AMETHYST_BUD, Blocks.SMALL_AMETHYST_BUD);

	private static final Map<ServerLevel, List<Ripple>> ACTIVE = new WeakHashMap<>();
	/** Per level: the last few finished ripples' progress, by centre (tests and the report). */
	private static final Map<ServerLevel, Map<BlockPos, Progress>> FINISHED = new WeakHashMap<>();
	/** Per level: where the next tick's budget starts in the ripple list, so none starves. */
	private static final Map<ServerLevel, int[]> TURN = new WeakHashMap<>();
	/** Per level: game time of the last revert sound. */
	private static final Map<ServerLevel, long[]> LAST_SOUND = new WeakHashMap<>();

	private Ripples() {
	}

	/** Whether a ripple can run here at all: the overworld, with a generator the target world can reproduce. */
	public static boolean supported(ServerLevel level) {
		return level.dimension() == Level.OVERWORLD && TerrainOracle.supports(level);
	}

	/**
	 * Starts a ripple at {@code centre}: a cylinder of {@code radius} (also up and down), one block further out every
	 * {@code ticksPerBlock} ticks. False when the level can't have one ({@link #supported}).
	 */
	public static boolean start(ServerLevel level, BlockPos centre, int radius, int ticksPerBlock) {
		if (!supported(level)) {
			return false;
		}
		add(level, centre, radius, ticksPerBlock, null);
		return true;
	}

	private static void add(ServerLevel level, BlockPos centre, int radius, int ticksPerBlock, @org.jspecify.annotations.Nullable Odds odds) {
		if (running(level, centre)) {
			return;
		}
		ACTIVE.computeIfAbsent(level, l -> new ArrayList<>()).add(new Ripple(level, centre.immutable(), radius, Math.max(1, ticksPerBlock), null, odds));
	}

	/**
	 * How far a ripple got: chunks in reach, chunks finished (worked, or not loaded), chunks skipped because their
	 * generated terrain never came, columns worked, the most blocks it looked at and time it took in one tick, its time in all, and ticks so far.
	 */
	public record Progress(int chunks, int chunksDone, int chunksSkipped, int columnsDone, int maxBlocksInATick, long maxNanosInATick, long nanos, long ticks) {
	}

	/** The running ripple at {@code centre}'s progress, else the last finished one's there; null when neither. */
	public static @org.jspecify.annotations.Nullable Progress progress(ServerLevel level, BlockPos centre) {
		List<Ripple> list = ACTIVE.get(level);
		if (list != null) {
			for (Ripple ripple : list) {
				if (ripple.centre.equals(centre)) {
					return ripple.progress(level);
				}
			}
		}
		Map<BlockPos, Progress> finished = FINISHED.get(level);
		return finished == null ? null : finished.get(centre);
	}

	/** A pulse's odds: per-block chance, ore chance, and the player (null: no protection check). */
	public record Odds(float chance, float oreChance, @org.jspecify.annotations.Nullable Player player) {
	}

	/** Starts a pulse: a ripple where each change only happens with {@code odds}. False when unsupported here. */
	public static boolean pulse(ServerLevel level, BlockPos centre, int radius, int ticksPerBlock, Odds odds) {
		if (!supported(level)) {
			return false;
		}
		add(level, centre, radius, ticksPerBlock, odds);
		return true;
	}

	/** The revert effect on one block: a puff, and a soft low sound at most every few ticks per level. */
	public static void revertEffect(ServerLevel level, BlockPos pos) {
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.03);
		level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 1, 0.2, 0.05, 0.2, 0.01);
		long[] last = LAST_SOUND.computeIfAbsent(level, l -> new long[] { Long.MIN_VALUE / 2 });
		long now = level.getGameTime();
		if (now - last[0] >= EndermanTuning.REVERT_SOUND_GAP_TICKS) {
			last[0] = now;
			level.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 0.35F, 0.5F + level.getRandom().nextFloat() * 0.1F);
		}
	}

	/**
	 * What a ripple at {@code centre} would change, changing nothing (tests: on an untouched world it should be close to
	 * nothing). Blocks until the generated terrain in reach is worked out. Returns "would change" positions with what
	 * each would become.
	 */
	public static Map<BlockPos, BlockState> dryRun(ServerLevel level, BlockPos centre, int radius) {
		for (int cx = (centre.getX() - radius) >> 4; cx <= (centre.getX() + radius) >> 4; cx++) {
			for (int cz = (centre.getZ() - radius) >> 4; cz <= (centre.getZ() + radius) >> 4; cz++) {
				if (level.hasChunk(cx, cz)) {
					TerrainOracle.getNow(level, cx, cz);
				}
			}
		}
		Map<BlockPos, BlockState> changes = new java.util.LinkedHashMap<>();
		Ripple ripple = new Ripple(level, centre.immutable(), radius, 1, changes, null);
		for (ChunkWork work : ripple.chunks) {
			for (int i = 0; i < work.columns.length; i += 2) {
				ripple.column(level, work.columns[i], work.columns[i + 1]);
			}
		}
		return changes;
	}

	/** Whether a ripple or pulse centred on {@code centre} is still running (tests: other tests' ripples share the level). */
	public static boolean running(ServerLevel level, BlockPos centre) {
		List<Ripple> list = ACTIVE.get(level);
		return list != null && list.stream().anyMatch(ripple -> ripple.centre.equals(centre));
	}

	/** Forgets every running ripple (the server stopped). */
	static void clearAll() {
		ACTIVE.clear();
		LAST_SOUND.clear();
		FINISHED.clear();
		TURN.clear();
	}

	static void tick(ServerLevel level) {
		List<Ripple> list = ACTIVE.get(level);
		if (list == null || list.isEmpty()) {
			return;
		}
		int[] turn = TURN.computeIfAbsent(level, l -> new int[1]);
		int size = list.size();
		int first = Math.floorMod(turn[0]++, size);
		int budget = EndermanTuning.RIPPLE_BLOCKS_PER_TICK;
		boolean[] done = new boolean[size];
		for (int i = 0; i < size; i++) {
			Ripple ripple = list.get((first + i) % size);
			budget = Math.max(0, ripple.tick(level, budget));
			done[(first + i) % size] = ripple.finished();
		}
		for (int i = size - 1; i >= 0; i--) {
			if (done[i]) {
				Ripple ripple = list.remove(i);
				Map<BlockPos, Progress> finished = FINISHED.computeIfAbsent(level, l -> new java.util.LinkedHashMap<>() {
					@Override
					protected boolean removeEldestEntry(Map.Entry<BlockPos, Progress> eldest) {
						return size() > 16;
					}
				});
				finished.put(ripple.centre, ripple.progress(level));
			}
		}
	}

	/** One chunk of a ripple: its columns inside the radius (dx, dz pairs, nearest first) and how far it has got. */
	private static final class ChunkWork {
		final int chunkX;
		final int chunkZ;
		final int[] columns;
		final int nearestSqr;
		int next;
		long waitingSince = -1;

		ChunkWork(int chunkX, int chunkZ, int[] columns) {
			this.chunkX = chunkX;
			this.chunkZ = chunkZ;
			this.columns = columns;
			this.nearestSqr = columns[0] * columns[0] + columns[1] * columns[1];
		}
	}

	/** Blocks that keep a ripple off their column and the columns round it: anything built, placed or hollowing. */
	public static boolean protective(BlockState state) {
		if (state.isAir()) {
			return false;
		}
		if (state.hasBlockEntity() || PLACED_LOOKING.contains(state.getBlock()) || HOLLOW_FEATURES.contains(state.getBlock())
				|| state.getFluidState().is(FluidTags.LAVA)) {
			return true;
		}
		return !TerrainKinds.isNatural(state);
	}

	private static final class Ripple {
		private final BlockPos centre;
		private final int ticksPerBlock;
		private final int lo;
		private final int hi;
		private final long started;
		/** Chunks with columns inside the radius, nearest first. */
		private final List<ChunkWork> chunks = new ArrayList<>();
		/** Chunks asked for and not finished (at most a wave). */
		private final List<ChunkWork> open = new ArrayList<>();
		private int nextChunk;
		private int chunksDone;
		private int chunksSkipped;
		private int columnsDone;
		private int blocksThisTick;
		private int maxBlocksInATick;
		private long maxNanosInATick;
		private long nanos;
		private long lastTick;
		/** Per column (packed x/z): holds a protective block somewhere between lo and hi. */
		private final Long2BooleanOpenHashMap protectiveColumn = new Long2BooleanOpenHashMap();
		private int particlesThisTick;
		/** A dry run: changes are recorded here instead of made. */
		private final @org.jspecify.annotations.Nullable Map<BlockPos, BlockState> dry;
		/** A pulse's odds; null for a full ripple. */
		private final @org.jspecify.annotations.Nullable Odds odds;

		Ripple(ServerLevel level, BlockPos centre, int radius, int ticksPerBlock, @org.jspecify.annotations.Nullable Map<BlockPos, BlockState> dry,
				@org.jspecify.annotations.Nullable Odds odds) {
			this.centre = centre;
			this.odds = odds;
			this.dry = dry;
			this.ticksPerBlock = ticksPerBlock;
			this.lo = Math.max(level.getMinY(), centre.getY() - radius);
			this.hi = Math.min(level.getMaxY(), centre.getY() + radius);
			this.started = level.getGameTime();
			this.lastTick = started;
			Map<Long, List<int[]>> byChunk = new java.util.HashMap<>();
			for (BlockPos o : BlockPos.betweenClosed(-radius, 0, -radius, radius, 0, radius)) {
				if (o.getX() * o.getX() + o.getZ() * o.getZ() <= radius * radius) {
					long key = net.minecraft.world.level.ChunkPos.pack((centre.getX() + o.getX()) >> 4, (centre.getZ() + o.getZ()) >> 4);
					byChunk.computeIfAbsent(key, k -> new ArrayList<>()).add(new int[] { o.getX(), o.getZ() });
				}
			}
			for (Map.Entry<Long, List<int[]>> entry : byChunk.entrySet()) {
				List<int[]> offsets = entry.getValue();
				offsets.sort(Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
				int[] packed = new int[offsets.size() * 2];
				for (int i = 0; i < offsets.size(); i++) {
					packed[i * 2] = offsets.get(i)[0];
					packed[i * 2 + 1] = offsets.get(i)[1];
				}
				long key = entry.getKey();
				chunks.add(new ChunkWork(net.minecraft.world.level.ChunkPos.getX(key), net.minecraft.world.level.ChunkPos.getZ(key), packed));
			}
			chunks.sort(Comparator.comparingInt((ChunkWork w) -> w.nearestSqr).thenComparingInt(w -> w.chunkX).thenComparingInt(w -> w.chunkZ));
		}

		boolean finished() {
			return nextChunk >= chunks.size() && open.isEmpty();
		}

		Progress progress(ServerLevel level) {
			return new Progress(chunks.size(), chunksDone, chunksSkipped, columnsDone, maxBlocksInATick, maxNanosInATick, nanos, lastTick - started);
		}

		/** One tick with {@code budget} blocks to look at; returns what's left of it. */
		int tick(ServerLevel level, int budget) {
			long now = level.getGameTime();
			long tickStarted = System.nanoTime();
			lastTick = now;
			particlesThisTick = 0;
			blocksThisTick = 0;
			double reach = (now - started + 1) / (double) ticksPerBlock;
			double reachSqr = reach * reach;
			// the next wave: ask for generated terrain ahead of the ring, never more chunks than the wave
			while (open.size() < EndermanTuning.RIPPLE_WAVE_CHUNKS && nextChunk < chunks.size()) {
				ChunkWork work = chunks.get(nextChunk++);
				if (level.hasChunk(work.chunkX, work.chunkZ)) {
					TargetWorld.surface(level, (work.chunkX << 4) | 8, (work.chunkZ << 4) | 8);
				}
				open.add(work);
			}
			for (java.util.Iterator<ChunkWork> it = open.iterator(); it.hasNext() && blocksThisTick < budget;) {
				ChunkWork work = it.next();
				if (work.nearestSqr > reachSqr) {
					break;
				}
				while (work.next < work.columns.length && blocksThisTick < budget) {
					int dx = work.columns[work.next];
					int dz = work.columns[work.next + 1];
					if (dx * dx + dz * dz > reachSqr) {
						break;
					}
					if (!column(level, dx, dz)) {
						if (work.waitingSince < 0) {
							work.waitingSince = now;
						} else if (now - work.waitingSince >= EndermanTuning.RIPPLE_PENDING_TICKS) {
							chunksSkipped++;
							work.next = work.columns.length;
							work.waitingSince = Long.MIN_VALUE;
						}
						break;
					}
					work.next += 2;
					work.waitingSince = -1;
					columnsDone++;
				}
				if (work.next >= work.columns.length) {
					if (work.waitingSince != Long.MIN_VALUE) {
						chunksDone++;
					}
					it.remove();
				}
			}
			maxBlocksInATick = Math.max(maxBlocksInATick, blocksThisTick);
			long took = System.nanoTime() - tickStarted;
			maxNanosInATick = Math.max(maxNanosInATick, took);
			nanos += took;
			return budget - blocksThisTick;
		}

		/** Restores one column; false when its generated terrain isn't worked out yet (try again later). */
		private boolean column(ServerLevel level, int dx, int dz) {
			int x = centre.getX() + dx;
			int z = centre.getZ() + dz;
			if (!level.hasChunk(x >> 4, z >> 4)) {
				return true; // not loaded: nothing to restore there now
			}
			int surface = TargetWorld.surface(level, x, z);
			if (surface == Integer.MIN_VALUE) {
				return false;
			}
			int r = EndermanTuning.RIPPLE_PROTECT_RADIUS;
			for (BlockPos near : BlockPos.betweenClosed(x - r, 0, z - r, x + r, 0, z + r)) {
				if (protectiveColumn(level, near.getX(), near.getZ())) {
					return true;
				}
			}
			List<Entity> standing = level.getEntities((Entity) null, new AABB(x, lo, z, x + 1, hi + 1, z + 1),
					EntitySelector.NO_SPECTATORS.and(e -> !(e instanceof ItemEntity) && !(e instanceof ExperienceOrb)));
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			// Ground where there was none, top down (so nothing above falls into the gap first).
			for (int y = hi; y > Math.max(lo - 1, surface); y--) {
				blocksThisTick++;
				pos.set(x, y, z);
				BlockState real = level.getBlockState(pos);
				if (real.isAir() || TerrainKinds.family(real) == null) {
					continue;
				}
				BlockState target = TargetWorld.target(level, pos);
				if (target != null && target.isAir()) {
					if (!allowed(level, pos, real, target)) {
						break;
					}
					set(level, pos, target);
				}
			}
			// Missing ground and wrong top layers, bottom up (each filled block is the floor of the next).
			for (int y = lo; y <= Math.min(hi, surface); y++) {
				blocksThisTick++;
				pos.set(x, y, z);
				BlockState target = TargetWorld.target(level, pos);
				if (target == null || target.isAir() || !target.getFluidState().isEmpty()) {
					continue;
				}
				boolean ore = odds != null && target.is(ConventionalBlockTags.ORES);
				if (TerrainKinds.family(target) == null && !ore) {
					continue;
				}
				BlockState real = level.getBlockState(pos);
				if (real.isAir()) {
					if (blocked(standing, pos) || target.getBlock() instanceof FallingBlock && !holdsUp(level, pos.below())
							|| !allowed(level, pos, real, target)) {
						continue;
					}
					set(level, pos, target);
				} else if (!ore && TerrainKinds.family(real) != null && TerrainKinds.family(real) != TerrainKinds.family(target)
						&& y >= surface - 1 && !EndermanWork.nearWater(level, pos) && allowed(level, pos, real, target)) {
					set(level, pos, target);
				}
			}
			return true;
		}

		/** A pulse's checks and roll for one change (always true for a full ripple). */
		private boolean allowed(ServerLevel level, BlockPos pos, BlockState real, BlockState target) {
			if (odds == null) {
				return true;
			}
			if (!real.isAir() && real.getDestroySpeed(level, pos) < 0) {
				return false;
			}
			Player player = odds.player();
			if (player != null && !level.mayInteract(player, pos)) {
				return false;
			}
			float chance = target.is(ConventionalBlockTags.ORES) ? odds.oreChance() : odds.chance();
			if (level.getRandom().nextFloat() >= chance) {
				return false;
			}
			return true;
		}

		private boolean protectiveColumn(ServerLevel level, int x, int z) {
			long key = BlockPos.asLong(x, 0, z);
			if (protectiveColumn.containsKey(key)) {
				return protectiveColumn.get(key);
			}
			boolean found = false;
			if (level.hasChunk(x >> 4, z >> 4)) {
				BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
				for (int y = lo; y <= hi && !found; y++) {
					blocksThisTick++;
					found = protective(level.getBlockState(pos.set(x, y, z)));
				}
			}
			protectiveColumn.put(key, found);
			return found;
		}

		private void set(ServerLevel level, BlockPos pos, BlockState state) {
			if (dry != null) {
				dry.put(pos.immutable(), state);
				return;
			}
			BlockState old = level.getBlockState(pos);
			if (!level.setBlock(pos, state, Block.UPDATE_ALL)) {
				return;
			}
			if (odds != null) {
				revertEffect(level, pos);
				return;
			}
			if (particlesThisTick < EndermanTuning.RIPPLE_PARTICLES_PER_TICK && level.getBlockState(pos.above()).isAir()) {
				particlesThisTick++;
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 2, 0.3, 0.05, 0.3, 0.02);
				if (particlesThisTick % 12 == 1) {
					BlockState sounding = state.isAir() ? old : state;
					level.playSound(null, pos, sounding.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.6F, 0.8F);
				}
			}
		}
	}

	private static boolean blocked(List<Entity> standing, BlockPos pos) {
		if (standing.isEmpty()) {
			return false;
		}
		AABB cell = new AABB(pos);
		for (Entity entity : standing) {
			if (entity.isAlive() && entity.getBoundingBox().intersects(cell)) {
				return true;
			}
		}
		return false;
	}

	private static boolean holdsUp(ServerLevel level, BlockPos below) {
		BlockState state = level.getBlockState(below);
		return !state.isAir() && state.getFluidState().isEmpty() && !state.is(BlockTags.REPLACEABLE);
	}
}
