// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.sense;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanWards;
import io.github.bubba8587.bubbas_reworked_mobs.mixin.MobGoalsAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Being warded off, for a mind that steers its mob itself (specs/mob-behavior.md, "Warded"). */
public final class Warded {
	private Warded() {
	}

	/** A memory store: a brain holding the avoid target, with no sensors or behaviours (goals still move the mob). */
	@SuppressWarnings("deprecation")
	public static <E extends LivingEntity> Brain.Provider<E> memoryStore() {
		return Brain.provider(List.of(MemoryModuleType.AVOID_TARGET), List.of(), body -> List.of());
	}

	/** Counts down the memory store's memories (vanilla ticks only brains with behaviours). */
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void tickMemories(ServerLevel level, Mob mob) {
		((Brain) mob.getBrain()).tick(level, mob);
	}

	/** What it keeps away from: the avoid target in its brain while alive and in its level; else null. */
	public static @Nullable LivingEntity from(Mob mob) {
		Brain<?> brain = mob.getBrain();
		if (!brain.hasMemoryValue(MemoryModuleType.AVOID_TARGET)) {
			return null;
		}
		LivingEntity avoid = brain.getMemory(MemoryModuleType.AVOID_TARGET).orElse(null);
		return avoid != null && avoid.isAlive() && avoid.level() == mob.level() ? avoid : null;
	}

	/** A running goal that outranks {@code priority} and holds the mob's legs (a ward's flee or walk-out goal); else null. */
	public static @Nullable Goal mover(Mob mob, int priority) {
		for (WrappedGoal wrapped : ((MobGoalsAccessor) mob).brm$goalSelector().getAvailableGoals()) {
			if (wrapped.isRunning() && wrapped.getPriority() < priority && wrapped.getFlags().contains(Goal.Flag.MOVE)) {
				return wrapped.getGoal();
			}
		}
		return null;
	}

	/** Whether {@code pos} is inside a ward (every Totem of Warding ward reaches this mod through api/Endermen.keepOut). */
	public static boolean inWard(Level level, BlockPos pos) {
		return EndermanWards.isWarded(level, pos);
	}

	/** Why it is warded off (an avoid target, or an outside goal moving it), or null when it isn't. */
	public static @Nullable String why(Mob mob, int priority) {
		LivingEntity avoid = from(mob);
		if (avoid != null) {
			return "warded off by " + avoid.getName().getString();
		}
		Goal goal = mover(mob, priority);
		return goal != null ? "moved by " + goal.getClass().getSimpleName() : null;
	}
}
