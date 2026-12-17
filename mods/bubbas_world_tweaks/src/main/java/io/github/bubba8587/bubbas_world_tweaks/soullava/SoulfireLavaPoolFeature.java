// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import com.mojang.serialization.MapCodec;
import io.github.bubba8587.bubbas_world_tweaks.shared.world.StructurePieces;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Small glowing Soulfire Lava pool in Soul Sand Valleys with a Soul Sand floor. */
public record SoulfireLavaPoolFeature() implements Feature {
	public static final MapCodec<SoulfireLavaPoolFeature> CODEC = MapCodec.unit(SoulfireLavaPoolFeature::new);

	@Override
	public MapCodec<SoulfireLavaPoolFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		if (origin.getY() < 32 || origin.getY() > 110) {
			return false;
		}
		BlockPos.MutableBlockPos pos = origin.mutable();
		while (pos.getY() > 32 && level.isEmptyBlock(pos)) {
			pos.move(0, -1, 0);
		}
		BlockState ground = level.getBlockState(pos);
		if (!isValleyGround(ground) || !level.isEmptyBlock(pos.above())) {
			return false;
		}
		int radius = 2 + random.nextInt(3);
		BlockPos center = pos.immutable();
		for (int dx = -radius - 1; dx <= radius + 1; dx++) {
			for (int dz = -radius - 1; dz <= radius + 1; dz++) {
				int d2 = dx * dx + dz * dz;
				if (d2 <= (radius + 1) * (radius + 1) && d2 >= (radius - 1) * (radius - 1)) {
					if (!level.getBlockState(center.offset(dx, 0, dz)).isSolidRender()) {
						return false;
					}
				}
			}
		}
		if (StructurePieces.touch(level, new BoundingBox(center.getX() - radius, center.getY() - 2, center.getZ() - radius,
				center.getX() + radius, center.getY() + 2, center.getZ() + radius))) {
			return false;
		}
		BlockState lava = SoulfireLava.BLOCK.defaultBlockState();
		BlockState floor = Blocks.SOUL_SAND.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				double dist = Math.sqrt(dx * dx + dz * dz) + (random.nextDouble() - 0.5) * 0.7;
				if (dist > radius) {
					continue;
				}
				BlockPos p = center.offset(dx, 0, dz);
				boolean openCore = radius >= 4 && Math.abs(dx) <= 2 && Math.abs(dz) <= 2;
				int depth = dist < radius - 1.2 || openCore ? 2 : 1;
				for (int dy = 0; dy < depth; dy++) {
					level.setBlock(p.below(dy), lava, 2);
				}
				level.setBlock(p.below(depth), floor, 2);
				for (int dy = 1; dy <= 2; dy++) {
					BlockPos above = p.above(dy);
					if (!level.getBlockState(above).is(Blocks.BEDROCK)) {
						level.setBlock(above, air, 2);
					}
				}
			}
		}
		return true;
	}

	private static boolean isValleyGround(BlockState state) {
		return state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL) || state.is(Blocks.BASALT) || state.is(Blocks.NETHERRACK);
	}
}
