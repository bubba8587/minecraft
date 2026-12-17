// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Places a half-crumbled 4x5 stone gate with 5-7 intact Overworld pattern runes carved on both faces. */
public class RuinedBeginningGatePiece extends StructurePiece {
	private final BlockPos origin;
	private final Direction.Axis axis;
	private final long siteSeed;

	public RuinedBeginningGatePiece(BlockPos origin, Direction.Axis axis, long siteSeed) {
		super(BeginningNexus.RUINED_GATE_PIECE, 0, makeBox(origin, axis));
		this.origin = origin;
		this.axis = axis;
		this.siteSeed = siteSeed;
	}

	public RuinedBeginningGatePiece(CompoundTag tag) {
		super(BeginningNexus.RUINED_GATE_PIECE, tag);
		this.origin = new BlockPos(tag.getIntOr("ox", 0), tag.getIntOr("oy", 64), tag.getIntOr("oz", 0));
		this.axis = tag.getBooleanOr("ax", true) ? Direction.Axis.X : Direction.Axis.Z;
		this.siteSeed = tag.getLongOr("sd", 0L);
	}

	private static BoundingBox makeBox(BlockPos origin, Direction.Axis axis) {
		int maxX = origin.getX() + (axis == Direction.Axis.X ? 5 : 2);
		int maxZ = origin.getZ() + (axis == Direction.Axis.Z ? 5 : 2);
		return new BoundingBox(origin.getX() - 2, origin.getY() - 2, origin.getZ() - 2, maxX, origin.getY() + 6, maxZ);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putInt("ox", origin.getX());
		tag.putInt("oy", origin.getY());
		tag.putInt("oz", origin.getZ());
		tag.putBoolean("ax", axis == Direction.Axis.X);
		tag.putLong("sd", siteSeed);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
			BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
		BeginningGates.Frame frame = new BeginningGates.Frame(origin, axis);
		int[] pattern = BeginningPatterns.pattern(level.getSeed(), DimensionSlot.OVERWORLD);
		boolean[] mask = BeginningPatterns.ruinedMask(siteSeed);
		Direction front = frame.frontFace();
		Direction back = frame.backFace();

		// Small mossy plinth beneath the ruined frame so it sits naturally on slopes.
		for (int u = -1; u <= 4; u++) {
			for (int s = -1; s <= 1; s++) {
				BlockPos floor = axis == Direction.Axis.X
						? new BlockPos(origin.getX() + u, origin.getY() - 1, origin.getZ() + s)
						: new BlockPos(origin.getX() + s, origin.getY() - 1, origin.getZ() + u);
				if (box.isInside(floor) && random.nextFloat() < 0.7F) {
					BlockState b = random.nextBoolean() ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.POLISHED_TUFF.defaultBlockState();
					level.setBlock(floor, b, 2);
				}
			}
		}

		for (int i = 0; i < BeginningPatterns.FRAME_COUNT; i++) {
			if (!mask[i]) {
				continue;
			}
			int[] uv = BeginningPatterns.SLOTS[i];
			BlockPos pos = frame.at(uv[0], uv[1]);
			if (!box.isInside(pos)) {
				continue;
			}
			BlockState stone = (i % 3 == 0) ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
					: ((i % 2 == 0) ? Blocks.POLISHED_TUFF.defaultBlockState() : Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
			level.setBlock(pos, stone, 2);
			ChunkAccess chunk = level.getChunk(pos);
			Runes.set(chunk, pos, front, pattern[i]);
			Runes.set(chunk, pos, back, pattern[i]);
		}
	}
}
