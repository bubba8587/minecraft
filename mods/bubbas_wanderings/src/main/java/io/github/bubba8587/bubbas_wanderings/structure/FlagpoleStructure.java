// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * A flagpole on the highest ground around, high up; half of them also look down to a pumpkin in the valley through a small
 * stone frame beside the pole (specs/wanderings/structures.md).
 */
public class FlagpoleStructure extends Structure implements Landmarks.Planned {
	public static final MapCodec<FlagpoleStructure> CODEC = simpleCodec(FlagpoleStructure::new);

	public FlagpoleStructure(StructureSettings settings) {
		super(settings);
	}

	/** A summit is claimed only from its own placement cell, so tries from two cells never pole the same peak. */
	private static boolean sameCell(GenerationContext context, ChunkPos start, ChunkPos summit) {
		var set = context.registryAccess().get(ModStructures.FLAGPOLES_SET).map(net.minecraft.core.Holder::value).orElse(null);
		if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) {
			return true;
		}
		int n = spread.spacing();
		return Math.floorDiv(start.x(), n) == Math.floorDiv(summit.x(), n) && Math.floorDiv(start.z(), n) == Math.floorDiv(summit.z(), n);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		return Landmarks.spaced(context, Landmarks.Kind.FLAGPOLE, plan(context));
	}

	@Override
	public Optional<GenerationStub> plan(GenerationContext context) {
		ChunkPos chunk = context.chunkPos();
		Plans.Terrain t = ModStructures.terrain(context);
		BlockPos summit = Plans.summit(t, chunk.getMinBlockX(), chunk.getMinBlockZ(), WanderingsTuning.FLAGPOLE_MIN_Y, WanderingsTuning.FLAGPOLE_SUMMIT_RADIUS);
		if (summit == null || !sameCell(context, chunk, ChunkPos.containing(summit))) {
			return Optional.empty();
		}
		var random = context.random();
		long seed = random.nextLong();
		Plans.Look view = random.nextFloat() < WanderingsTuning.FLAGPOLE_VIEW_CHANCE
				? Plans.fromPeak(t, random, summit, context.chunkGenerator().getSeaLevel(), chunk.x(), chunk.z()) : null;
		Direction lantern = view != null ? view.facing().getOpposite() : Direction.Plane.HORIZONTAL.getRandomDirection(random);
		BlockPos lanternCol = summit.relative(lantern, 2);
		BlockPos lanternPos = lanternCol.atY(t.surface(lanternCol.getX(), lanternCol.getZ()));
		int style = ModStructures.stone(ModStructures.biome(context, summit.getX(), summit.getY(), summit.getZ()));
		return Optional.of(new GenerationStub(summit, b -> {
			b.addPiece(new SitePiece(SitePiece.Part.FLAGPOLE, summit, lanternPos, lantern, style, seed));
			if (view != null) {
				LookThroughStructure.addPieces(b, context, view, seed);
			}
		}));
	}

	@Override
	public StructureType<?> type() {
		return ModStructures.FLAGPOLE;
	}
}
