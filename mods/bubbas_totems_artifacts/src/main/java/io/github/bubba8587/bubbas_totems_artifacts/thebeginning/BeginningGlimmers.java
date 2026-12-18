// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import io.github.bubba8587.bubbas_world_tweaks.api.WildGlimmers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;

/** A handful of wild Glimmers kept living round the plaza (specs/totems-artifacts/the-beginning.md, "Wild Glimmers"). */
public final class BeginningGlimmers {
	private static final AABB AROUND = new AABB(BlockPos.ZERO.atY(BeginningTuning.PLAZA_Y)).inflate(BeginningTuning.GATE_DISTANCE + BeginningTuning.PLATFORM_HALF);

	private BeginningGlimmers() {
	}

	/** Each sweep: fewer than the handful near the sanctuary, one more at a random open spot over the plaza. */
	public static void tick(ServerLevel level) {
		if (level.getGameTime() % BeginningTuning.SANCTUARY_SWEEP_TICKS == 0) {
			topUp(level);
		}
	}

	public static void topUp(ServerLevel level) {
		BeginningState state = BeginningState.get(level.getServer());
		if (!state.isSanctuaryBuilt() || WildGlimmers.count(level, AROUND) >= BeginningTuning.WILD_GLIMMERS) {
			return;
		}
		RandomSource random = level.getRandom();
		int r = BeginningTuning.PLAZA_RADIUS - 1;
		BlockPos pos = new BlockPos(random.nextInt(2 * r + 1) - r, BeginningTuning.PLAZA_Y + 2 + random.nextInt(4), random.nextInt(2 * r + 1) - r);
		if (level.isPositionEntityTicking(pos) && level.getBlockState(pos).isAir()) {
			WildGlimmers.spawn(level, pos);
		}
	}
}
