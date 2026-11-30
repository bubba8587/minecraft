// dte:A2
package io.github.bubba8587.shared.test.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test-only: a mob's goals and target goals (failure context, goal checks). */
@Mixin(Mob.class)
public interface MobAccessor {
	@Accessor("goalSelector")
	GoalSelector sharedTest$goals();

	@Accessor("targetSelector")
	GoalSelector sharedTest$targets();
}
