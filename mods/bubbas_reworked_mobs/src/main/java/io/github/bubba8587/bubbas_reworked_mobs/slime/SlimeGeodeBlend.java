// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Settles a Slime Geode into its surroundings (specs/slimes.md "Terrain blending"): an earth mound and mud seeping out. */
public final class SlimeGeodeBlend {
	private SlimeGeodeBlend() {
	}

	/** Blends the geode at {@code centre}: the mound for a surface one, the mud seep for both. */
	public static void blend(WorldGenLevel level, BlockPos centre, int radius, Direction openDir, boolean surface, RandomSource random) {
		if (surface) {
			mound(level, centre, radius, openDir, random);
		}
		seep(level, centre, radius, random);
	}

	/** Share of the full rise at {@code distance} from the centre: 1 up to the shell, easing to 0 at {@code reach} beyond it. */
	static double rise(double distance, double radius, double reach) {
		return 1.0 - Mth.smoothstep((float) Math.clamp((distance - radius) / reach, 0.0, 1.0));
	}

	/** Mound top at the shell, relative to the centre, where {@code facing} is 1 straight out of the mouth and -1 behind. */
	static double shoulder(double facing, int radius) {
		double front = Mth.smoothstep((float) Math.clamp((facing - SlimeTuning.MOUND_FRONT_FROM)
				/ (SlimeTuning.MOUND_FRONT_FULL - SlimeTuning.MOUND_FRONT_FROM), 0.0, 1.0));
		return Mth.lerp(front, 0.0, -(radius / 3) - 1);
	}

	/** Chance that ground {@code beyond} blocks outside the shell turns to mud. */
	static double seepChance(double beyond) {
		return beyond <= 0.0 || beyond >= SlimeTuning.SEEP_REACH ? 0.0 : SlimeTuning.SEEP_SHARE * (1.0 - beyond / SlimeTuning.SEEP_REACH);
	}

	private static void mound(WorldGenLevel level, BlockPos centre, int radius, Direction openDir, RandomSource random) {
		double phase = random.nextDouble() * Math.PI * 2.0;
		int box = radius + SlimeTuning.MOUND_REACH;
		for (int dx = -box; dx <= box; dx++) {
			for (int dz = -box; dz <= box; dz++) {
				double distance = Math.hypot(dx, dz);
				double wave = 0.5 + 0.5 * Math.sin(3.0 * Math.atan2(dz, dx) + phase);
				double reach = SlimeTuning.MOUND_REACH * (1.0 - SlimeTuning.MOUND_RAGGEDNESS * wave);
				double rise = rise(distance, radius, reach);
				if (rise <= 0.0) {
					continue;
				}
				double facing = (dx * openDir.getStepX() + dz * openDir.getStepZ()) / Math.max(1.0, distance);
				raise(level, centre, radius, dx, dz, centre.getY() + shoulder(facing, radius), rise);
			}
		}
	}

	/** Raises one column's ground toward {@code top}, under and around the shell, with the column's own surface (or grass) on top. */
	private static void raise(WorldGenLevel level, BlockPos centre, int radius, int dx, int dz, double top, double rise) {
		int x = centre.getX() + dx;
		int z = centre.getZ() + dz;
		int from = Mth.floor(top);
		int lowest = centre.getY() - radius - SlimeTuning.MOUND_MAX_DROP;
		int ground = from;
		while (ground >= lowest && isOpen(level, new BlockPos(x, ground, z), centre, radius)) {
			ground--;
		}
		if (ground == from || ground < lowest) {
			return;
		}
		BlockPos groundPos = new BlockPos(x, ground, z);
		BlockState surface = level.getBlockState(groundPos);
		if (!isNaturalGround(surface)) {
			return;
		}
		boolean bed = !level.getFluidState(groundPos.above()).isEmpty();
		if (!surface.is(BlockTags.MUD) && (bed || surface.is(BlockTags.DIRT))) {
			surface = Blocks.GRASS_BLOCK.defaultBlockState();
		}
		boolean soil = surface.is(BlockTags.SUBSTRATE_OVERWORLD) && !surface.is(BlockTags.MUD);
		BlockState body = soil ? Blocks.DIRT.defaultBlockState() : surface;
		int target = Mth.floor(ground + (top - ground) * rise + 0.5);
		if (target <= ground) {
			return;
		}
		if (soil && !bed) {
			level.setBlock(groundPos, body, Block.UPDATE_CLIENTS);
		}
		for (int y = ground + 1; y <= target; y++) {
			BlockPos pos = new BlockPos(x, y, z);
			if (SlimeGeodeFeature.inShell(pos, centre, radius)) {
				continue;
			}
			BlockPos above = pos.above();
			boolean covered = SlimeGeodeFeature.inShell(above, centre, radius) || !level.getFluidState(above).isEmpty();
			level.setBlock(pos, y == target && !covered ? surface : body, Block.UPDATE_CLIENTS);
		}
		// Half a tall plant left standing on the new ground
		BlockPos above = new BlockPos(x, target + 1, z);
		BlockState left = level.getBlockState(above);
		if (!SlimeGeodeFeature.inShell(above, centre, radius) && !left.isAir() && !left.canSurvive(level, above)) {
			level.setBlock(above, left.getFluidState().createLegacyBlock(), Block.UPDATE_CLIENTS);
		}
	}

	private static boolean isOpen(WorldGenLevel level, BlockPos pos, BlockPos centre, int radius) {
		return SlimeGeodeFeature.inShell(pos, centre, radius)
				|| (level.getBlockState(pos).canBeReplaced() && !level.getFluidState(pos).is(FluidTags.LAVA));
	}

	private static boolean isNaturalGround(BlockState state) {
		return state.is(BlockTags.SUBSTRATE_OVERWORLD) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.SAND)
				|| state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY);
	}

	private static void seep(WorldGenLevel level, BlockPos centre, int radius, RandomSource random) {
		int box = radius + SlimeTuning.SEEP_REACH;
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-box, -box, -box), centre.offset(box, box, box))) {
			double chance = seepChance(SlimeGeodeFeature.shellDistance(pos, centre) - radius);
			if (chance <= 0.0 || random.nextDouble() >= chance) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			if (state.is(BlockTags.BASE_STONE_OVERWORLD) || (state.is(BlockTags.SUBSTRATE_OVERWORLD) && !state.is(BlockTags.MUD))) {
				level.setBlock(pos, SlimeGeodeFeature.mud(random), Block.UPDATE_CLIENTS);
			}
		}
	}
}
