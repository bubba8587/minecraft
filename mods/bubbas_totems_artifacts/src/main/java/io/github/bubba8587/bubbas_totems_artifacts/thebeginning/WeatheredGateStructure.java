// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.Optional;
import java.util.OptionalInt;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Weathered Ruined Gate: a ruined 5x5 gate on a worn base, rare, on land above sea level (specs/totems-artifacts/the-beginning.md). */
public class WeatheredGateStructure extends Structure {
	public static final MapCodec<WeatheredGateStructure> CODEC = simpleCodec(WeatheredGateStructure::new);

	public WeatheredGateStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		ChunkPos chunk = context.chunkPos();
		OptionalInt ground = groundY(context.chunkGenerator(), context.randomState(), context.heightAccessor(), chunk);
		if (ground.isEmpty()) {
			return Optional.empty();
		}
		Direction front = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
		Direction.Axis axis = BeginningPatterns.axisFacing(front);
		int x = chunk.getMiddleBlockX();
		int z = chunk.getMiddleBlockZ();
		BlockPos origin = new BlockPos(x - (axis == Direction.Axis.X ? 2 : 0), ground.getAsInt() + 2, z - (axis == Direction.Axis.Z ? 2 : 0));
		long pieceSeed = context.random().nextLong();
		return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(
				new WeatheredGatePiece(origin, front, pieceSeed, WeatheredGateShares.half(chunk)))));
	}

	/** The ground a gate stands on at a chunk's middle: dry land, or sea level over shallow water or a hollow; empty where deeper. */
	public static OptionalInt groundY(ChunkGenerator generator, RandomState randomState, LevelHeightAccessor height, ChunkPos chunk) {
		int x = chunk.getMiddleBlockX();
		int z = chunk.getMiddleBlockZ();
		int floor = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, randomState);
		int sea = generator.getSeaLevel();
		if (floor >= sea) {
			int surface = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, height, randomState);
			return surface == floor ? OptionalInt.of(floor) : OptionalInt.empty();
		}
		return sea - floor <= BeginningTuning.WEATHERED_GATE_MAX_RAISE ? OptionalInt.of(sea) : OptionalInt.empty();
	}

	@Override
	public StructureType<?> type() {
		return TheBeginning.WEATHERED_GATE_TYPE;
	}
}
