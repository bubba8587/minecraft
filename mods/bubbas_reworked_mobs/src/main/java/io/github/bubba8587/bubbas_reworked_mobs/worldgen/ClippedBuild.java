// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * A code-built piece's blocks placed only inside the chunk being generated (specs/monster-camps/commands-and-code.md).
 */
public class ClippedBuild {
	/** Block writes, as worldgen makes them: no neighbour shape updates (a ladder or portal waiting on the next chunk stays). */
	public static final int FLAGS = io.github.bubba8587.bubbas_reworked_mobs.shared.world.CommandBuilds.PIECE_FLAGS;

	protected final WorldGenLevel level;
	protected final BoundingBox chunk;

	public ClippedBuild(WorldGenLevel level, BoundingBox chunk) {
		this.level = level;
		this.chunk = chunk;
	}

	public WorldGenLevel level() {
		return level;
	}

	public boolean inside(int x, int y, int z) {
		return chunk.isInside(x, y, z);
	}

	/** Whether any column within {@code reach} of this one (a square) is in this chunk. */
	public boolean within(int x, int z, int reach) {
		return x + reach >= chunk.minX() && x - reach <= chunk.maxX() && z + reach >= chunk.minZ() && z - reach <= chunk.maxZ();
	}

	/** The ground of this column, or MIN_VALUE outside this chunk or under water. */
	public int ground(int x, int z) {
		if (x < chunk.minX() || x > chunk.maxX() || z < chunk.minZ() || z > chunk.maxZ()) {
			return Integer.MIN_VALUE;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z);
		while (pos.getY() > level.getMinY() && cover(level.getBlockState(pos))) {
			pos.move(0, -1, 0);
		}
		return level.getFluidState(pos).isEmpty() ? pos.getY() : Integer.MIN_VALUE;
	}

	/** Clearing scans this far up a column at most (the tallest trees); past this much open air it takes only logs and leaves. */
	private static final int CLEAR_SCAN = 48;
	private static final int CLEAR_OPEN = 8;

	/** Trees and plants standing on the ground (cleared out of a yard), and air. */
	public static boolean cover(BlockState state) {
		return state.isAir() || state.is(net.minecraft.tags.BlockTags.LOGS) || state.is(net.minecraft.tags.BlockTags.LEAVES)
				|| state.is(net.minecraft.tags.BlockTags.REPLACEABLE) || state.is(Blocks.VINE) || state.is(Blocks.BEE_NEST)
				|| state.is(Blocks.MUSHROOM_STEM) || state.is(Blocks.BROWN_MUSHROOM_BLOCK) || state.is(Blocks.RED_MUSHROOM_BLOCK)
				|| state.is(net.minecraft.tags.BlockTags.FLOWERS) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.PUMPKIN);
	}

	/** Clears trees and plants from this column (specs/monster-camps/commands-and-code.md "Clearing trees"). */
	public void clearCover(int x, int z) {
		if (!chunk.isInside(x, chunk.minY(), z)) {
			clearCanopy(x, z);
			return;
		}
		int g = ground(x, z);
		if (g == Integer.MIN_VALUE) {
			return;
		}
		// up from the ground until clear sky: no heightmap, since a finished chunk's worldgen heightmaps are stale
		// past an open gap only tree parts go: a branch overhanging from a neighbouring trunk
		int open = 0;
		for (int y = g + 1; y <= g + CLEAR_SCAN && y < level.getMaxY(); y++) {
			BlockState state = level.getBlockState(new BlockPos(x, y, z));
			if (state.isAir()) {
				open++;
				continue;
			}
			boolean tree = state.is(net.minecraft.tags.BlockTags.LOGS) || state.is(net.minecraft.tags.BlockTags.LEAVES);
			if (open < CLEAR_OPEN) {
				open = 0;
			}
			if (inside(x, y, z) && (open < CLEAR_OPEN ? cover(state) : tree && !placed.contains(new BlockPos(x, y, z)))) {
				put(x, y, z, Blocks.AIR.defaultBlockState());
			}
		}
	}

	private final java.util.Set<BlockPos> fences = new java.util.HashSet<>();
	private final java.util.Set<BlockPos> plants = new java.util.HashSet<>();
	private final java.util.Set<BlockPos> placed = new java.util.HashSet<>();

	/** A neighbouring chunk's column: its leaves and vines over the ground go, where this chunk may write. */
	private void clearCanopy(int x, int z) {
		if (!inReach(x, z)) {
			return;
		}
		int top = Math.max(level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top - 1, z);
		if (!level.ensureCanWrite(pos)) {
			return;
		}
		for (; pos.getY() > level.getMinY(); pos.move(0, -1, 0)) {
			BlockState state = level.getBlockState(pos);
			boolean leaf = state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock && !state.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT);
			if (leaf || state.is(Blocks.VINE)) {
				BlockPos at = pos.immutable();
				level.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS);
				wakeLeaves(at);
			} else if (!cover(state)) {
				return; // the ground, or the piece's own blocks
			}
		}
	}

	/** Worldgen's write reach: this chunk and the ring of chunks round it, the most a piece may read or write. */
	public boolean inReach(int x, int z) {
		return Math.abs((x >> 4) - (chunk.minX() >> 4)) <= 1 && Math.abs((z >> 4) - (chunk.minZ() >> 4)) <= 1;
	}

	/** Wakes the leaves beside a replaced tree block so they decay as vanilla's do. */
	private void wakeLeaves(BlockPos pos) {
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
			BlockPos n = pos.relative(d);
			if (!inReach(n.getX(), n.getZ())) {
				continue;
			}
			BlockState leaf = level.getBlockState(n);
			if (leaf.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock && !leaf.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT)
					&& level.ensureCanWrite(n)) {
				level.scheduleTick(n, leaf.getBlock(), 1);
			}
		}
	}

	public void put(int x, int y, int z, BlockState state) {
		if (inside(x, y, z)) {
			BlockPos pos = new BlockPos(x, y, z);
			BlockState was = level.getBlockState(pos);
			level.setBlock(pos, state, FLAGS);
			if (!state.isAir()) {
				placed.add(pos);
			}
			if (was != state && (was.is(net.minecraft.tags.BlockTags.LOGS) || was.is(net.minecraft.tags.BlockTags.LEAVES))) {
				wakeLeaves(pos);
			}
			if (state.getBlock() instanceof net.minecraft.world.level.block.FenceBlock) {
				fences.add(pos);
			} else {
				fences.remove(pos);
			}
			if (needsGround(state)) {
				plants.add(pos);
			}
		}
	}

	/** Plants, carpets and snow layers: they need the block under them. */
	private static boolean needsGround(BlockState state) {
		return state.getBlock() instanceof net.minecraft.world.level.block.VegetationBlock || state.getBlock() instanceof net.minecraft.world.level.block.SnowLayerBlock
				|| state.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock;
	}

	/** No block on any of its six sides. */
	public boolean touchesNothing(BlockPos pos) {
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
			if (!level.getBlockState(pos.relative(d)).isAir()) {
				return false;
			}
		}
		return true;
	}

	/** Fence and plant pass after a piece is built (specs/monster-camps/layout.md "Fence tidy"). */
	public void tidyFences(BoundingBox piece) {
		for (BlockPos pos : plants) {
			BlockState state = level.getBlockState(pos);
			if (needsGround(state) && !state.canSurvive(level, pos)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
			}
		}
		plants.clear();
		boolean removed = true;
		while (removed) {
			removed = false;
			for (java.util.Iterator<BlockPos> it = fences.iterator(); it.hasNext();) {
				BlockPos pos = it.next();
				BlockState state = level.getBlockState(pos);
				if (!(state.getBlock() instanceof net.minecraft.world.level.block.FenceBlock fence)) {
					it.remove();
					continue;
				}
				boolean joined = false;
				for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
					BlockPos n = pos.relative(d);
					joined |= joins(fence, n, d) || !inside(n.getX(), n.getY(), n.getZ()) && state.getValue(propertyOf(d));
				}
				if (!joined && touchesNothing(pos)) {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
					it.remove();
					removed = true;
				}
			}
		}
		for (BlockPos pos : fences) {
			level.setBlock(pos, joined(pos, level.getBlockState(pos)), FLAGS);
		}
		fences.clear();
		int y0 = Math.max(piece.minY(), level.getMinY());
		int y1 = Math.min(piece.maxY(), level.getMaxY());
		for (int x = chunk.minX() - 1; x <= chunk.maxX() + 1; x++) {
			for (int z = chunk.minZ() - 1; z <= chunk.maxZ() + 1; z++) {
				boolean ring = x < chunk.minX() || x > chunk.maxX() || z < chunk.minZ() || z > chunk.maxZ();
				boolean corner = (x < chunk.minX() || x > chunk.maxX()) && (z < chunk.minZ() || z > chunk.maxZ());
				if (!ring || corner || x < piece.minX() || x > piece.maxX() || z < piece.minZ() || z > piece.maxZ()) {
					continue;
				}
				for (int y = y0; y <= y1; y++) {
					BlockPos pos = new BlockPos(x, y, z);
					BlockState state = level.getBlockState(pos);
					if (state.getBlock() instanceof net.minecraft.world.level.block.FenceBlock) {
						BlockState fixed = joined(pos, state);
						if (!anySide(fixed) && touchesNothing(pos)) {
							fixed = Blocks.AIR.defaultBlockState();
							rejoinAround(pos);
						}
						if (fixed != state) {
							level.setBlock(pos, fixed, FLAGS);
						}
					}
				}
			}
		}
	}

	private static boolean anySide(BlockState fence) {
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
			if (fence.getValue(propertyOf(d))) {
				return true;
			}
		}
		return false;
	}

	/** Neighbour fences inside the chunk re-joined after a ring fence went. */
	private void rejoinAround(BlockPos pos) {
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
			BlockPos n = pos.relative(d);
			BlockState ns = level.getBlockState(n);
			if (inside(n.getX(), n.getY(), n.getZ()) && ns.getBlock() instanceof net.minecraft.world.level.block.FenceBlock) {
				level.setBlock(n, ns.setValue(propertyOf(d.getOpposite()), false), FLAGS);
			}
		}
	}

	/** A fence state with its sides set from its real neighbours. */
	/** A fence drawn after the tidy, joined to its real neighbours: here, or in a chunk next door built earlier. */
	public void rejoinFence(BlockPos at) {
		if (inside(at.getX(), at.getY(), at.getZ())) {
			put(at.getX(), at.getY(), at.getZ(), joined(at, level.getBlockState(at)));
		} else if (inReach(at.getX(), at.getZ()) && level.ensureCanWrite(at)) {
			BlockState there = level.getBlockState(at);
			if (there.getBlock() instanceof net.minecraft.world.level.block.FenceBlock) {
				BlockState fixed = joined(at, there);
				if (fixed != there) {
					level.setBlock(at, fixed, FLAGS);
				}
			}
		}
	}

	public BlockState joined(BlockPos pos, BlockState state) {
		net.minecraft.world.level.block.FenceBlock fence = (net.minecraft.world.level.block.FenceBlock) state.getBlock();
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
			state = state.setValue(propertyOf(d), joins(fence, pos.relative(d), d));
		}
		return state;
	}

	private boolean joins(net.minecraft.world.level.block.FenceBlock fence, BlockPos n, net.minecraft.core.Direction d) {
		BlockState ns = level.getBlockState(n);
		return fence.connectsTo(ns, ns.isFaceSturdy(level, n, d.getOpposite()), d.getOpposite());
	}

	public static net.minecraft.world.level.block.state.properties.BooleanProperty propertyOf(net.minecraft.core.Direction d) {
		return net.minecraft.world.level.block.CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(d);
	}

	public void putIfAir(int x, int y, int z, BlockState state) {
		if (inside(x, y, z) && level.getBlockState(new BlockPos(x, y, z)).isAir()) {
			put(x, y, z, state);
		}
	}

	public void clearAbove(int x, int y, int z, int height) {
		for (int dy = 1; dy <= height; dy++) {
			if (inside(x, y + dy, z) && !level.getBlockState(new BlockPos(x, y + dy, z)).isAir()) {
				put(x, y + dy, z, Blocks.AIR.defaultBlockState());
			}
		}
	}

	/**
	 * Builds a whole piece now, chunk by chunk, as worldgen would (commands, tests), each chunk's pending block entities made
	 * real first (specs/monster-camps/commands-and-code.md).
	 */
	public static void buildNow(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.levelgen.structure.StructurePiece piece, BlockPos pivot) {
		io.github.bubba8587.bubbas_reworked_mobs.shared.world.CommandBuilds.buildNow(level, piece, pivot);
	}
}
