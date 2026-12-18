// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Builds a half-crumbled 5x5 weathered gate frame with 5-7 of its 14 rune stones surviving, their exact
 * seeded Overworld Chisel runes intact, and its plain keystones standing or fallen (specs/totems-artifacts/the-beginning.md).
 */
public class WeatheredGatePiece extends StructurePiece {
	private final BlockPos origin;
	private final Direction.Axis axis;
	private final long pieceSeed;

	public WeatheredGatePiece(BlockPos origin, Direction.Axis axis, long pieceSeed) {
		super(TheBeginning.WEATHERED_GATE_PIECE, 0, box(origin, axis));
		this.origin = origin.immutable();
		this.axis = axis;
		this.pieceSeed = pieceSeed;
	}

	public WeatheredGatePiece(CompoundTag tag) {
		super(TheBeginning.WEATHERED_GATE_PIECE, tag);
		this.origin = new BlockPos(tag.getIntOr("ox", 0), tag.getIntOr("oy", 64), tag.getIntOr("oz", 0));
		this.axis = "z".equals(tag.getStringOr("axis", "x")) ? Direction.Axis.Z : Direction.Axis.X;
		this.pieceSeed = tag.getLongOr("seed", 0L);
	}

	private static BoundingBox box(BlockPos origin, Direction.Axis axis) {
		int maxX = origin.getX() + (axis == Direction.Axis.X ? 6 : 2);
		int maxZ = origin.getZ() + (axis == Direction.Axis.Z ? 6 : 2);
		return new BoundingBox(origin.getX() - 2, origin.getY() - 2, origin.getZ() - 2, maxX, origin.getY() + 6, maxZ);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putInt("ox", origin.getX());
		tag.putInt("oy", origin.getY());
		tag.putInt("oz", origin.getZ());
		tag.putString("axis", axis == Direction.Axis.Z ? "z" : "x");
		tag.putLong("seed", pieceSeed);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
			RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
		RandomSource rng = RandomSource.create(pieceSeed);
		long worldSeed = level.getSeed();
		int[] pattern = BeginningPatterns.pattern(worldSeed, BeginningTuning.OVERWORLD_ID);

		// Contiguous band of rune stones plus 1-2 scattered ones, so the ruin looks naturally crumbled
		int keepCount = BeginningTuning.WEATHERED_GATE_MIN_RUNES
				+ rng.nextInt(BeginningTuning.WEATHERED_GATE_MAX_RUNES - BeginningTuning.WEATHERED_GATE_MIN_RUNES + 1);
		int start = rng.nextInt(BeginningPatterns.RUNES);
		boolean[] keep = new boolean[BeginningPatterns.RUNES];
		int band = Math.max(3, keepCount - 2);
		for (int i = 0; i < band; i++) {
			keep[(start + i) % BeginningPatterns.RUNES] = true;
		}
		int placed = band;
		while (placed < keepCount) {
			int idx = rng.nextInt(BeginningPatterns.RUNES);
			if (!keep[idx]) {
				keep[idx] = true;
				placed++;
			}
		}

		// Mossy foundation pad beneath the frame
		for (int u = -1; u <= BeginningPatterns.WIDTH; u++) {
			for (int s = -1; s <= 1; s++) {
				BlockPos base = axis == Direction.Axis.X
						? origin.offset(u, -1, s)
						: origin.offset(s, -1, u);
				if (!chunkBox.isInside(base)) {
					continue;
				}
				if (u >= 0 && u < BeginningPatterns.WIDTH && s == 0) {
					level.setBlock(base, rng.nextBoolean() ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
					// Support column down to solid ground
					for (int dy = 1; dy <= 4; dy++) {
						BlockPos under = base.below(dy);
						if (!level.getBlockState(under).isAir() && level.getBlockState(under).getFluidState().isEmpty()) {
							break;
						}
						level.setBlock(under, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				} else if (rng.nextFloat() < 0.45F) {
					BlockState rubble = switch (rng.nextInt(3)) {
						case 0 -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
						case 1 -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
						default -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
					};
					level.setBlock(base, rubble, Block.UPDATE_CLIENTS);
				}
			}
		}

		// Clear interior air and place the 5-7 surviving rune stones with their intact Overworld Chisel runes
		for (BlockPos ip : BeginningPatterns.interiorPositions(origin, axis)) {
			if (chunkBox.isInside(ip)) {
				level.setBlock(ip, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		List<BlockPos> frame = BeginningPatterns.framePositions(origin, axis);
		Direction[] faces = BeginningPatterns.facesFor(axis);
		for (int i = 0; i < BeginningPatterns.RUNES; i++) {
			BlockPos fp = frame.get(i);
			if (!chunkBox.isInside(fp)) {
				continue;
			}
			if (keep[i]) {
				BlockState stone = switch (rng.nextInt(3)) {
					case 0 -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
					case 1 -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
					default -> Blocks.STONE_BRICKS.defaultBlockState();
				};
				level.setBlock(fp, stone, Block.UPDATE_CLIENTS);
				ChunkAccess chunk = level.getChunk(fp);
				for (Direction face : faces) {
					Runes.set(chunk, fp, face, pattern[i]);
				}
			} else {
				level.setBlock(fp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}

		// Plain keystones: each standing (uncarved) or fallen
		for (BlockPos kp : BeginningPatterns.keystonePositions(origin, axis)) {
			if (chunkBox.isInside(kp)) {
				level.setBlock(kp, rng.nextBoolean() ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState(),
						Block.UPDATE_CLIENTS);
			}
		}
	}
}
