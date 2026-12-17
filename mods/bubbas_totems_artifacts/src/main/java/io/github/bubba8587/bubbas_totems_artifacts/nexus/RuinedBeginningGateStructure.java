// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Weathered Ruined Beginning Gate in the Overworld: 5-7 intact frame blocks with pre-carved Overworld runes. */
public class RuinedBeginningGateStructure extends Structure {
	public static final MapCodec<RuinedBeginningGateStructure> CODEC = simpleCodec(RuinedBeginningGateStructure::new);

	public RuinedBeginningGateStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		ChunkPos chunk = context.chunkPos();
		int x = chunk.getMiddleBlockX();
		int z = chunk.getMiddleBlockZ();
		int y = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
		if (y <= context.chunkGenerator().getSeaLevel()) {
			return Optional.empty();
		}
		var biome = context.noiseBiomeResolver().getNoiseBiome(x >> 2, y >> 2, z >> 2);
		if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER)) {
			return Optional.empty();
		}
		BlockPos origin = new BlockPos(x - 2, y, z);
		Direction.Axis axis = context.random().nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
		long siteSeed = context.seed() ^ (chunk.pack() * 0x9E3779B97F4A7C15L);
		return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new RuinedBeginningGatePiece(origin, axis, siteSeed))));
	}

	@Override
	public StructureType<?> type() {
		return BeginningNexus.RUINED_GATE_TYPE;
	}
}
