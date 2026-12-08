// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/** A look-through: a stone arch framing a far carved pumpkin, started at the pumpkin (specs/wanderings/structures.md). */
public class LookThroughStructure extends Structure implements Landmarks.Planned {
	public static final MapCodec<LookThroughStructure> CODEC = simpleCodec(LookThroughStructure::new);

	public LookThroughStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		return Landmarks.spaced(context, Landmarks.Kind.LOOK_THROUGH, plan(context));
	}

	@Override
	public Optional<GenerationStub> plan(GenerationContext context) {
		ChunkPos chunk = context.chunkPos();
		var random = context.random();
		long seed = random.nextLong();
		Plans.Look look = Plans.look(ModStructures.terrain(context), random, chunk.x(), chunk.z(),
				context.chunkGenerator().getSeaLevel());
		if (look == null) {
			return Optional.empty();
		}
		return Optional.of(new GenerationStub(look.pumpkin(), b -> addPieces(b, context, look, seed)));
	}

	/** The arch (or a peak's small frame) and its pumpkin, in the arch's biome's stone. */
	static void addPieces(StructurePiecesBuilder builder, GenerationContext context, Plans.Look look, long seed) {
		BlockPos a = look.arch();
		int stone = ModStructures.stone(ModStructures.biome(context, a.getX(), a.getY(), a.getZ()));
		builder.addPiece(new SitePiece(look.big() ? SitePiece.Part.ARCH : SitePiece.Part.SMALL_ARCH, a, look.pumpkin(), look.facing(), stone, seed));
		BlockPos p = look.pumpkin();
		builder.addPiece(new SitePiece(SitePiece.Part.PUMPKIN, p, p.atY(look.pumpkinFloor()), look.facing().getOpposite(),
				stone, seed ^ 0x5EA5L));
	}

	@Override
	public StructureType<?> type() {
		return ModStructures.LOOK_THROUGH;
	}
}
