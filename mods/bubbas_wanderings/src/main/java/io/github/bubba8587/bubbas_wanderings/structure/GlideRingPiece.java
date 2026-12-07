// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.util.RandomSource;

/** A large circular 7x7 stone ring (grounded or floating) for glide-through arches and aerial ring courses. */
public class GlideRingPiece extends StructurePiece {
	private static final List<List<Block>> FULL = List.of(
			List.of(Blocks.STONE, Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.ANDESITE),
			List.of(Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.CHISELED_SANDSTONE),
			List.of(Blocks.RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE, Blocks.CHISELED_RED_SANDSTONE));
	private static final List<List<Block>> STAIRS = List.of(
			List.of(Blocks.STONE_STAIRS, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.ANDESITE_STAIRS),
			List.of(Blocks.SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_STAIRS),
			List.of(Blocks.RED_SANDSTONE_STAIRS, Blocks.SMOOTH_RED_SANDSTONE_STAIRS));
	private static final List<List<Block>> SLABS = List.of(
			List.of(Blocks.STONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.COBBLESTONE_SLAB, Blocks.ANDESITE_SLAB),
			List.of(Blocks.SANDSTONE_SLAB, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.CUT_SANDSTONE_SLAB),
			List.of(Blocks.RED_SANDSTONE_SLAB, Blocks.SMOOTH_RED_SANDSTONE_SLAB, Blocks.CUT_RED_SANDSTONE_SLAB));

	private final BlockPos center;
	private final BlockPos courseStart;
	private final Direction facing;
	private final int style;
	private final boolean floating;
	private final long seed;
	private final List<BlockPos> allRings;

	public GlideRingPiece(BlockPos center, BlockPos courseStart, Direction facing, int style, boolean floating, long seed, List<BlockPos> allRings) {
		super(ModStructures.GLIDE_RING_PIECE, 0, new BoundingBox(center.getX() - 4, center.getY() - 8, center.getZ() - 4,
				center.getX() + 4, center.getY() + 5, center.getZ() + 4));
		this.center = center.immutable();
		this.courseStart = courseStart.immutable();
		this.facing = facing;
		this.style = style;
		this.floating = floating;
		this.seed = seed;
		this.allRings = allRings.stream().map(BlockPos::immutable).toList();
	}

	public GlideRingPiece(CompoundTag tag) {
		super(ModStructures.GLIDE_RING_PIECE, tag);
		this.center = BlockPos.of(tag.getLongOr("Center", 0L));
		this.courseStart = BlockPos.of(tag.getLongOr("CourseStart", 0L));
		this.facing = Direction.from2DDataValue(tag.getIntOr("Facing", 0));
		this.style = tag.getIntOr("Style", 0);
		this.floating = tag.getBooleanOr("Floating", false);
		this.seed = tag.getLongOr("Seed", 0L);
		long[] raw = tag.getLongArray("Rings").orElse(new long[0]);
		List<BlockPos> rings = new ArrayList<>(raw.length);
		for (long v : raw) {
			rings.add(BlockPos.of(v));
		}
		this.allRings = List.copyOf(rings);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putLong("Center", center.asLong());
		tag.putLong("CourseStart", courseStart.asLong());
		tag.putInt("Facing", facing.get2DDataValue());
		tag.putInt("Style", style);
		tag.putBoolean("Floating", floating);
		tag.putLong("Seed", seed);
		long[] raw = new long[allRings.size()];
		for (int i = 0; i < allRings.size(); i++) {
			raw[i] = allRings.get(i).asLong();
		}
		tag.putLongArray("Rings", raw);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB,
			ChunkPos chunkPos, BlockPos referencePos) {
		Direction side = facing.getClockWise();
		int s = Math.min(Math.max(0, style), FULL.size() - 1);
		// Build a 7x7 octagonal ring (radius 3) centered on center, clearing the 5x5 inner opening
		for (int u = -3; u <= 3; u++) {
			for (int v = -3; v <= 3; v++) {
				int au = Math.abs(u);
				int av = Math.abs(v);
				BlockPos p = center.relative(side, u).above(v);
				if (!chunkBB.isInside(p)) {
					continue;
				}
				if (au == 3 && av == 3) {
					continue;
				}
				if (au == 3 || av == 3) {
					BlockState state = pick(FULL.get(s), p, 1).defaultBlockState();
					if (av == 3 && au == 2) {
						state = pick(SLABS.get(s), p, 2).defaultBlockState().setValue(SlabBlock.TYPE, v > 0 ? SlabType.BOTTOM : SlabType.TOP);
					}
					level.setBlock(p, state, Block.UPDATE_CLIENTS);
					if (!floating && v == -3 && au <= 2) {
						fillDown(level, chunkBB, p.below(), s);
					}
				} else if (au == 2 && av == 2) {
					Direction in = u < 0 ? side : side.getOpposite();
					Half half = v > 0 ? Half.TOP : Half.BOTTOM;
					BlockState st = pick(STAIRS.get(s), p, 3).defaultBlockState().setValue(StairBlock.FACING, in).setValue(StairBlock.HALF, half);
					level.setBlock(p, st, Block.UPDATE_CLIENTS);
				} else {
					level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		if (chunkBB.isInside(center)) {
			Sites.add(level.getChunk(center), new Site(Site.Kind.GLIDE_ARCH, courseStart, center, facing, allRings));
		}
	}

	private void fillDown(WorldGenLevel level, BoundingBox chunkBB, BlockPos start, int s) {
		for (int n = 0; n < 6; n++) {
			BlockPos p = start.below(n);
			if (!chunkBB.isInside(p)) {
				return;
			}
			BlockState here = level.getBlockState(p);
			if (here.isSolidRender() && here.getFluidState().isEmpty()) {
				return;
			}
			level.setBlock(p, pick(FULL.get(s), p, 4).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	private <T> T pick(List<T> list, BlockPos p, int salt) {
		long h = RandomSupport.mixStafford13(seed ^ p.asLong() * 0x9E3779B97F4A7C15L ^ (long) salt * 0xBF58476D1CE4E5B9L);
		float r = (h >>> 40) / (float) (1L << 24);
		return list.get(Math.min(list.size() - 1, (int) (r * list.size())));
	}
}
