// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A large glide-through stone ring on a cliff rim or canyon edge, and rarely an aerial course of floating rings along
 * a sky path (specs/wanderings/README.md).
 */
public class GlideArchStructure extends Structure {
	public static final MapCodec<GlideArchStructure> CODEC = simpleCodec(GlideArchStructure::new);

	public GlideArchStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		ChunkPos chunk = context.chunkPos();
		Plans.Terrain t = ModStructures.terrain(context);
		int sea = context.chunkGenerator().getSeaLevel();
		var random = context.random();
		int x = chunk.getBlockX(4 + random.nextInt(8));
		int z = chunk.getBlockZ(4 + random.nextInt(8));
		int y = t.surface(x, z);
		if (y <= sea + 2 || t.floor(x, z) < y) {
			return Optional.empty();
		}
		Direction facing = null;
		int startDir = random.nextInt(4);
		for (int i = 0; i < 4; i++) {
			Direction d = Direction.from2DDataValue((startDir + i) % 4);
			int ahead = t.surface(x + d.getStepX() * 14, z + d.getStepZ() * 14);
			if (y - ahead >= WanderingsTuning.GLIDE_MIN_DROP) {
				facing = d;
				break;
			}
		}
		if (facing == null) {
			return Optional.empty();
		}
		BlockPos startCenter = new BlockPos(x, y + 3, z);
		int style = ModStructures.stone(ModStructures.biome(context, x, y, z));
		long seed = random.nextLong();
		Direction dir = facing;
		boolean course = random.nextFloat() < WanderingsTuning.GLIDE_COURSE_CHANCE;
		if (!course) {
			return Optional.of(new GenerationStub(startCenter, b -> b.addPiece(
					new GlideRingPiece(startCenter, startCenter, dir, style, false, seed, List.of()))));
		}
		int count = WanderingsTuning.GLIDE_COURSE_MIN_RINGS
				+ random.nextInt(WanderingsTuning.GLIDE_COURSE_MAX_RINGS - WanderingsTuning.GLIDE_COURSE_MIN_RINGS + 1);
		List<BlockPos> rings = new ArrayList<>();
		rings.add(startCenter);
		Direction side = dir.getClockWise();
		BlockPos cur = startCenter;
		int maxChunkDist = WanderingsTuning.GLIDE_COURSE_SEARCH_CHUNKS;
		for (int i = 1; i < count; i++) {
			int step = WanderingsTuning.GLIDE_COURSE_STEP_MIN
					+ random.nextInt(WanderingsTuning.GLIDE_COURSE_STEP_MAX - WanderingsTuning.GLIDE_COURSE_STEP_MIN + 1);
			int drift = random.nextInt(2 * WanderingsTuning.GLIDE_COURSE_DRIFT + 1) - WanderingsTuning.GLIDE_COURSE_DRIFT;
			int drop = WanderingsTuning.GLIDE_COURSE_DROP_MIN
					+ random.nextInt(WanderingsTuning.GLIDE_COURSE_DROP_MAX - WanderingsTuning.GLIDE_COURSE_DROP_MIN + 1);
			BlockPos next = cur.relative(dir, step).relative(side, drift).below(drop);
			if (Math.abs((next.getX() >> 4) - chunk.x()) > maxChunkDist || Math.abs((next.getZ() >> 4) - chunk.z()) > maxChunkDist) {
				break;
			}
			int ground = Math.max(t.surface(next.getX(), next.getZ()), Math.max(
					t.surface(next.getX() + side.getStepX() * 3, next.getZ() + side.getStepZ() * 3),
					t.surface(next.getX() - side.getStepX() * 3, next.getZ() - side.getStepZ() * 3)));
			if (next.getY() - 3 - ground < WanderingsTuning.GLIDE_COURSE_CLEARANCE) {
				next = next.atY(ground + 3 + WanderingsTuning.GLIDE_COURSE_CLEARANCE);
			}
			rings.add(next);
			cur = next;
		}
		if (rings.size() < WanderingsTuning.GLIDE_COURSE_MIN_RINGS) {
			return Optional.of(new GenerationStub(startCenter, b -> b.addPiece(
					new GlideRingPiece(startCenter, startCenter, dir, style, false, seed, List.of()))));
		}
		List<BlockPos> finalRings = List.copyOf(rings);
		return Optional.of(new GenerationStub(startCenter, b -> {
			for (int i = 0; i < rings.size(); i++) {
				b.addPiece(new GlideRingPiece(rings.get(i), startCenter, dir, style, i > 0, seed + i * 31L, finalRings));
			}
		}));
	}

	@Override
	public StructureType<?> type() {
		return ModStructures.GLIDE_ARCH;
	}
}
