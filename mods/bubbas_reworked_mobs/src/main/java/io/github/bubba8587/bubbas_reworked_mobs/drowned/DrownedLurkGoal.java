// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.drowned;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.zombie.Drowned;

/** Holds movement, look and jump while the {@link DrownedMind} steers; stops when the mind is IDLE. */
public final class DrownedLurkGoal extends Goal {
	private final Drowned drowned;

	public DrownedLurkGoal(Drowned drowned) {
		this.drowned = drowned;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return !((DrownedAccess) drowned).brm$isVanilla() && DrownedAccess.mind(drowned).steering();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}
}
