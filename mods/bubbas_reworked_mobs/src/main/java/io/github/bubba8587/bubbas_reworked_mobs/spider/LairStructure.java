// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.spider;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** A giant spider's lair (specs/spiders/lairs.md): placed where its 2x2 chunks are dry, fairly level and all its biome. */
public class LairStructure extends Structure {
	public static final MapCodec<LairStructure> CODEC = simpleCodec(LairStructure::new);

	public LairStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		long seed = context.random().nextLong();
		ChunkPos chunk = context.chunkPos();
		int cx = chunk.getMiddleBlockX();
		int cz = chunk.getMiddleBlockZ();
		var generator = context.chunkGenerator();
		var heights = context.heightAccessor();
		var state = context.randomState();
		int r = 12;
		int[][] at = { { cx, cz }, { cx - r, cz - r }, { cx + r, cz - r }, { cx - r, cz + r }, { cx + r, cz + r } };
		int low = Integer.MAX_VALUE;
		int high = Integer.MIN_VALUE;
		int centreY = 0;
		for (int i = 0; i < at.length; i++) {
			int surface = generator.getFirstOccupiedHeight(at[i][0], at[i][1], Heightmap.Types.WORLD_SURFACE_WG, heights, state);
			int floor = generator.getFirstOccupiedHeight(at[i][0], at[i][1], Heightmap.Types.OCEAN_FLOOR_WG, heights, state);
			if (floor != surface || !context.validBiome().test(context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(at[i][0]),
					QuartPos.fromBlock(surface), QuartPos.fromBlock(at[i][1])))) {
				return Optional.empty();
			}
			low = Math.min(low, surface);
			high = Math.max(high, surface);
			if (i == 0) {
				centreY = surface - 1;
			}
		}
		if (high - low > SpiderTuning.LAIR_MAX_SLOPE || centreY < generator.getSeaLevel()) {
			return Optional.empty();
		}
		BlockPos centre = new BlockPos(cx, centreY, cz);
		Holder<Biome> biome = context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(cx), QuartPos.fromBlock(centreY), QuartPos.fromBlock(cz));
		LairPiece.Wood wood = biome.is(BiomeTags.IS_JUNGLE) ? LairPiece.Wood.JUNGLE
				: biome.is(net.minecraft.world.level.biome.Biomes.OLD_GROWTH_PINE_TAIGA) ? LairPiece.Wood.PINE : LairPiece.Wood.SPRUCE;
		List<LairPiece.Tree> trees = LairPiece.plan(seed, centre,
				(x, z) -> generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heights, state) - 1);
		int entrance = (int) Math.floorMod(seed >>> 7, trees.size());
		List<LairPiece.Tree> extras = LairPiece.extras(seed, centre,
				(x, z) -> generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heights, state) - 1);
		LairPiece piece = new LairPiece(seed, centre, wood, trees, extras, entrance);
		return Optional.of(new GenerationStub(centre, builder -> builder.addPiece(piece)));
	}

	@Override
	public StructureType<?> type() {
		return Spiders.LAIR;
	}
}
