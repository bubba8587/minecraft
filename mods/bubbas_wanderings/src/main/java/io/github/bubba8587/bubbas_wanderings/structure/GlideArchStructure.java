// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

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
 * a sky path (specs/wanderings/structures.md).
 */
public class GlideArchStructure extends Structure implements Landmarks.Planned {
	public static final MapCodec<GlideArchStructure> CODEC = simpleCodec(GlideArchStructure::new);

	public GlideArchStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		return Landmarks.spaced(context, Landmarks.Kind.GLIDE_ARCH, plan(context));
	}

	@Override
	public Optional<GenerationStub> plan(GenerationContext context) {
		ChunkPos chunk = context.chunkPos();
		Plans.Terrain t = ModStructures.terrain(context);
		var random = context.random();
		long seed = random.nextLong();
		GlideCourse.Course course = GlideCourse.planCourse(t, random, chunk);
		if (course != null) {
			List<BlockPos> rings = course.rings();
			BlockPos launch = rings.getFirst();
			double fx = rings.get(1).getX() - launch.getX();
			double fz = rings.get(1).getZ() - launch.getZ();
			double fl = Math.hypot(fx, fz);
			int slid = (int) Math.round(Math.hypot(launch.getX() - course.firstSpot().getX(), launch.getZ() - course.firstSpot().getZ()));
			boolean ramp = !GlideCourse.runway(t, launch.getX(), launch.getY() - 3, launch.getZ(), fx / fl, fz / fl);
			int style = ModStructures.stone(ModStructures.biome(context, launch.getX(), launch.getY(), launch.getZ()));
			return Optional.of(new GenerationStub(launch, b -> {
				for (int i = 0; i < rings.size(); i++) {
					GlideRingPiece piece = new GlideRingPiece(rings.get(i), launch, GlideCourse.axis(rings, i), style, i > 0, seed + i * 31L, rings);
					b.addPiece(i == 0 ? piece.placed(slid, ramp) : piece);
				}
			}));
		}
		int sea = context.chunkGenerator().getSeaLevel();
		int x = chunk.getBlockX(4 + random.nextInt(8));
		int z = chunk.getBlockZ(4 + random.nextInt(8));
		if (t.rough(x, z) + WanderingsTuning.ROUGH_SLACK <= sea + 2) {
			return Optional.empty();
		}
		int y = t.surface(x, z);
		if (y <= sea + 2 || t.floor(x, z) < y) {
			return Optional.empty();
		}
		int startDir = random.nextInt(4);
		for (int i = 0; i < 4; i++) {
			Direction d = Direction.from2DDataValue((startDir + i) % 4);
			int ahead = t.surface(x + d.getStepX() * 14, z + d.getStepZ() * 14);
			if (y - ahead >= WanderingsTuning.GLIDE_MIN_DROP) {
				BlockPos firstSpot = new BlockPos(x, y + 3, z);
				BlockPos center = GlideCourse.slide(t, firstSpot, d.getStepX(), d.getStepZ(),
						(sx, sy, sz) -> sy > sea + 2 && t.floor(sx, sz) >= sy
								&& sy - t.surface(sx + d.getStepX() * 14, sz + d.getStepZ() * 14) >= WanderingsTuning.GLIDE_MIN_DROP);
				int style = ModStructures.stone(ModStructures.biome(context, center.getX(), center.getY() - 3, center.getZ()));
				int octant = GlideCourse.octant(d.getStepX(), d.getStepZ());
				int slid = (int) Math.round(Math.hypot(center.getX() - x, center.getZ() - z));
				boolean ramp = !GlideCourse.runway(t, center.getX(), center.getY() - 3, center.getZ(), d.getStepX(), d.getStepZ());
				return Optional.of(new GenerationStub(center, b -> b.addPiece(new GlideRingPiece(center, center, octant, style, false, seed, List.of()).placed(slid, ramp))));
			}
		}
		return Optional.empty();
	}

	@Override
	public StructureType<?> type() {
		return ModStructures.GLIDE_ARCH;
	}
}
