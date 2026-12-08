package io.github.bubba8587.bubbas_reworked_mobs.test;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;

/** Layout walk checks: can a mob walk from one spot of a built structure to another (specs/monster-camps/tests.md). */
final class Walks {
	/** The walker's follow range: its path search budget (specs/monster-camps/tests.md, "Walk checks"). */
	static final double BUDGET = 64.0;

	private Walks() {
	}

	/** Whether a grown zombie (scaled) at {@code from} plans a full path to {@code to}; null when it does, else what went wrong. */
	static @Nullable String zombie(ServerLevel level, BlockPos from, BlockPos to, double scale, int accuracy) {
		Zombie walker = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		walker.setBaby(false);
		walker.getAttribute(Attributes.SCALE).setBaseValue(scale);
		walker.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(BUDGET);
		walker.refreshDimensions();
		walker.snapTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(walker);
		walker.setOnGround(true); // vanilla plans no path for a mob in the air
		var path = walker.getNavigation().createPath(to, accuracy);
		walker.discard();
		if (path != null && path.canReach()) {
			return null;
		}
		return path == null ? "no path" : "ends at " + path.getEndNode().asBlockPos().subtract(from).toShortString() + " of " + to.subtract(from).toShortString();
	}
}
