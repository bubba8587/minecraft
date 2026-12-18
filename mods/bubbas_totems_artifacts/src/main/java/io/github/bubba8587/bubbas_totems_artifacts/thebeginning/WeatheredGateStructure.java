// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Rare Overworld surface structure: a half-crumbled 5x5 stone gate frame, centred in its chunk, with 5-7 intact rune stones
 * bearing their seeded Overworld Chisel runes (specs/totems-artifacts/the-beginning.md).
 */
public class WeatheredGateStructure extends Structure {
	public static final MapCodec<WeatheredGateStructure> CODEC = simpleCodec(WeatheredGateStructure::new);

	public WeatheredGateStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		ChunkPos chunk = context.chunkPos();
		int x = chunk.getMiddleBlockX();
		int z = chunk.getMiddleBlockZ();
		int surfaceY = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
				context.heightAccessor(), context.randomState());
		int oceanFloorY = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
				context.heightAccessor(), context.randomState());
		// Dry land only (skip oceans, rivers, and lakes)
		if (surfaceY > oceanFloorY + 1 || surfaceY < context.chunkGenerator().getSeaLevel()) {
			return Optional.empty();
		}
		NoiseColumn col = context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
		BlockState top = col.getBlock(surfaceY);
		if (top == null || !top.getFluidState().isEmpty()) {
			return Optional.empty();
		}

		Direction.Axis axis = context.random().nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
		BlockPos origin = new BlockPos(x - (axis == Direction.Axis.X ? 2 : 0), surfaceY + 1, z - (axis == Direction.Axis.Z ? 2 : 0));
		long pieceSeed = context.random().nextLong();
		return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new WeatheredGatePiece(origin, axis, pieceSeed))));
	}

	@Override
	public StructureType<?> type() {
		return TheBeginning.WEATHERED_GATE_TYPE;
	}
}
