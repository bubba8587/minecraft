// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.site.Woods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** A wishing well on dry, even ground inside one chunk (specs/wanderings/structures.md). */
public class WishingWellStructure extends Structure implements Landmarks.Planned {
	public static final MapCodec<WishingWellStructure> CODEC = simpleCodec(WishingWellStructure::new);

	public WishingWellStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		return Landmarks.spaced(context, Landmarks.Kind.WISHING_WELL, plan(context));
	}

	@Override
	public Optional<GenerationStub> plan(GenerationContext context) {
		ChunkPos chunk = context.chunkPos();
		var random = context.random();
		int x0 = chunk.getMinBlockX() + 2 + random.nextInt(9);
		int z0 = chunk.getMinBlockZ() + 2 + random.nextInt(9);
		Direction beam = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
		long seed = random.nextLong();
		Plans.Terrain t = ModStructures.terrain(context);
		if (t.rough(x0 + 1, z0 + 1) + WanderingsTuning.ROUGH_SLACK <= context.chunkGenerator().getSeaLevel()) {
			return Optional.empty();
		}
		int y0 = t.surface(x0 + 1, z0 + 1);
		for (int i = 0; i < 4; i++) {
			for (int k = 0; k < 4; k++) {
				int s = t.surface(x0 + i, z0 + k);
				if (t.floor(x0 + i, z0 + k) != s || Math.abs(s - y0) > WanderingsTuning.WELL_GROUND_STEP) {
					return Optional.empty();
				}
			}
		}
		if (y0 <= context.chunkGenerator().getSeaLevel() || y0 - WanderingsTuning.WELL_DEPTH - 4 <= context.heightAccessor().getMinY()) {
			return Optional.empty();
		}
		BlockPos origin = new BlockPos(x0, y0, z0);
		var biome = ModStructures.biome(context, x0 + 1, y0, z0 + 1);
		int wood = Woods.index(biome, biome.value().coldEnoughToSnow(new BlockPos(x0 + 1, y0, z0 + 1), context.chunkGenerator().getSeaLevel()));
		return Optional.of(new GenerationStub(origin.offset(1, 0, 1),
				b -> b.addPiece(new SitePiece(SitePiece.Part.WELL, origin, origin, beam, wood, seed))));
	}

	@Override
	public StructureType<?> type() {
		return ModStructures.WISHING_WELL;
	}
}
