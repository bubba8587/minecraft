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
 * Places a code-built structure piece's blocks only inside the chunk being generated, and reads the ground the same way
 * in every chunk (crypt yards, monster camps). A piece decides everything from its own seed; each chunk it spans builds
 * its own part.
 */
public class ClippedBuild {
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

	/**
	 * The ground of this column: the top block that isn't a tree, a plant or air, or MIN_VALUE when the column isn't
	 * in this chunk or the ground is under water. Read the same way in every chunk (the yard is built after trees,
	 * which it clears).
	 */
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

	/** Clearing scans this far up a column at most (the tallest trees), and stops after this much open air. */
	private static final int CLEAR_SCAN = 48;
	private static final int CLEAR_OPEN = 8;

	/** Trees and plants standing on the ground (cleared out of a yard), and air. */
	public static boolean cover(BlockState state) {
		return state.isAir() || state.is(net.minecraft.tags.BlockTags.LOGS) || state.is(net.minecraft.tags.BlockTags.LEAVES)
				|| state.is(net.minecraft.tags.BlockTags.REPLACEABLE) || state.is(Blocks.VINE) || state.is(Blocks.BEE_NEST)
				|| state.is(Blocks.MUSHROOM_STEM) || state.is(Blocks.BROWN_MUSHROOM_BLOCK) || state.is(Blocks.RED_MUSHROOM_BLOCK)
				|| state.is(net.minecraft.tags.BlockTags.FLOWERS) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.PUMPKIN);
	}

	/**
	 * Clears trees and plants from the ground to the top of this column (a tree is never cut off at a height). A column in
	 * a neighbouring chunk (one this chunk's features may still grow into) loses its leaves and vines only: a chunk
	 * decorated after its neighbour was built grows canopy over it, and the last of them to be built takes it off again.
	 * Logs there are left alone (they may be the piece's own posts).
	 */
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
		int open = 0;
		for (int y = g + 1; y <= g + CLEAR_SCAN && y < level.getMaxY() && open < CLEAR_OPEN; y++) {
			BlockState state = level.getBlockState(new BlockPos(x, y, z));
			if (state.isAir()) {
				open++;
				continue;
			}
			open = 0;
			if (inside(x, y, z) && cover(state)) {
				put(x, y, z, Blocks.AIR.defaultBlockState());
			}
		}
	}

	private final java.util.Set<BlockPos> fences = new java.util.HashSet<>();

	/** A neighbouring chunk's column: its leaves and vines over the ground go, where this chunk may write. */
	private void clearCanopy(int x, int z) {
		int cx = x >> 4;
		int cz = z >> 4;
		if (Math.abs(cx - (chunk.minX() >> 4)) > 1 || Math.abs(cz - (chunk.minZ() >> 4)) > 1) {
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
				level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				wakeLeaves(at);
			} else if (!cover(state)) {
				return; // the ground, or the piece's own blocks
			}
		}
	}

	/**
	 * A tree block was replaced: the leaves beside it re-check how far they are from a log (vanilla's leaf tick, which
	 * then passes the change on), so a canopy whose trunk went decays as vanilla's do. Worldgen block changes send no
	 * neighbour updates, so without this those leaves would float for ever.
	 */
	private void wakeLeaves(BlockPos pos) {
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
			BlockPos n = pos.relative(d);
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
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
			if (was != state && (was.is(net.minecraft.tags.BlockTags.LOGS) || was.is(net.minecraft.tags.BlockTags.LEAVES))) {
				wakeLeaves(pos);
			}
			if (state.getBlock() instanceof net.minecraft.world.level.block.FenceBlock) {
				fences.add(pos);
			} else {
				fences.remove(pos);
			}
		}
	}

	/**
	 * Fence pass after a piece is built: orphans (no side joined and no block touching them at all) are taken out, then every
	 * fence's sides are set from its neighbours, and fences just over the chunk edge (built by an earlier chunk) get their
	 * side toward this chunk set too.
	 */
	/** No block on any of its six sides. */
	public boolean touchesNothing(BlockPos pos) {
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
			if (!level.getBlockState(pos.relative(d)).isAir()) {
				return false;
			}
		}
		return true;
	}

	public void tidyFences(BoundingBox piece) {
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
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
					it.remove();
					removed = true;
				}
			}
		}
		for (BlockPos pos : fences) {
			level.setBlock(pos, joined(pos, level.getBlockState(pos)), Block.UPDATE_CLIENTS);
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
						if (!anySide(fixed) && level.getBlockState(pos.above()).isAir()
								&& !(level.getBlockState(pos.below()).getBlock() instanceof net.minecraft.world.level.block.FenceBlock)) {
							fixed = Blocks.AIR.defaultBlockState();
							rejoinAround(pos);
						}
						if (fixed != state) {
							level.setBlock(pos, fixed, Block.UPDATE_CLIENTS);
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
				level.setBlock(n, ns.setValue(propertyOf(d.getOpposite()), false), Block.UPDATE_CLIENTS);
			}
		}
	}

	/** A fence state with its sides set from its real neighbours. */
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

	/** Builds a whole piece now, chunk by chunk, as worldgen would (commands, tests). */
	public static void buildNow(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.levelgen.structure.StructurePiece piece, BlockPos pivot) {
		BoundingBox box = piece.getBoundingBox();
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(cx, cz);
				BoundingBox chunkBox = new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY(),
						chunk.getMaxBlockZ());
				piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), chunkBox, chunk, pivot);
			}
		}
	}
}
