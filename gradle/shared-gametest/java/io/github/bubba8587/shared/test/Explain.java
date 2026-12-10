// dte:A2
package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** One line about an entity for a failure message (specs/quality.md, "A failure says why"): where, state, mind, what it stands in. */
public final class Explain {
	private static final List<MemoryModuleType<?>> MEMORIES = List.of(MemoryModuleType.ATTACK_TARGET, MemoryModuleType.AVOID_TARGET,
			MemoryModuleType.WALK_TARGET, MemoryModuleType.HURT_BY, MemoryModuleType.ANGRY_AT);

	private Explain() {
	}

	/** The entity as the test sees it, positions relative to the test's corner. */
	public static String entity(GameTestHelper helper, Entity e) {
		if (e == null) {
			return "(none)";
		}
		StringBuilder out = new StringBuilder(e.getType().toShortString());
		Vec3 rel = helper.relativeVec(e.position());
		out.append(String.format(Locale.ROOT, " at (%.1f,%.1f,%.1f)", rel.x, rel.y, rel.z));
		if (e.isRemoved()) {
			out.append(" REMOVED ").append(e.getRemovalReason());
		}
		out.append(" age ").append(e.tickCount).append(e.onGround() ? " on ground" : " in air");
		if (e.isInWater()) {
			out.append(" in water");
		}
		if (e.getRemainingFireTicks() > 0 || e.isOnFire()) {
			out.append(" fire ").append(e.getRemainingFireTicks());
		}
		if (e.getVehicle() != null) {
			out.append(" riding ").append(e.getVehicle().getType().toShortString());
		}
		if (!e.getPassengers().isEmpty()) {
			out.append(" carrying ").append(e.getPassengers().stream().map(p -> p.getType().toShortString()).toList());
		}
		BlockPos feet = e.blockPosition();
		out.append(" feet ").append(block(e, feet)).append(" over ").append(block(e, feet.below()));
		out.append(" light ").append(e.level().getBrightness(LightLayer.SKY, feet)).append('/').append(e.level().getBrightness(LightLayer.BLOCK, feet));
		if (e instanceof LivingEntity l) {
			out.append(String.format(Locale.ROOT, " hp %.1f/%.1f", l.getHealth(), l.getMaxHealth()));
			if (l.hurtTime > 0) {
				out.append(" hurt ").append(l.hurtTime);
			}
		}
		if (e instanceof Mob m) {
			out.append(mob(helper, m));
		}
		return out.toString();
	}

	private static String block(Entity e, BlockPos pos) {
		return BuiltInRegistries.BLOCK.getKey(e.level().getBlockState(pos).getBlock()).getPath();
	}

	private static String mob(GameTestHelper helper, Mob m) {
		StringBuilder out = new StringBuilder();
		if (m.getTarget() != null) {
			out.append(" target ").append(m.getTarget().getType().toShortString());
		}
		if (m.isNoAi()) {
			out.append(" NO AI");
		}
		Path path = m.getNavigation().getPath();
		if (path == null || m.getNavigation().isDone()) {
			out.append(" nav idle");
		} else {
			Vec3 end = helper.relativeVec(Vec3.atBottomCenterOf(path.getTarget()));
			out.append(String.format(Locale.ROOT, " path to (%.0f,%.0f,%.0f) node %d/%d%s", end.x, end.y, end.z, path.getNextNodeIndex(), path.getNodeCount(),
					path.canReach() ? "" : " (can't reach)"));
		}
		List<String> goals = ((io.github.bubba8587.shared.test.mixin.MobAccessor) m).sharedTest$goals().getAvailableGoals().stream()
				.filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList();
		if (!goals.isEmpty()) {
			out.append(" goals ").append(goals);
		}
		var brain = m.getBrain();
		if (!brain.getActiveActivities().isEmpty()) {
			out.append(" activities ").append(brain.getActiveActivities());
			List<String> memories = new ArrayList<>();
			for (MemoryModuleType<?> type : MEMORIES) {
				if (brain.hasMemoryValue(type)) {
					memories.add(BuiltInRegistries.MEMORY_MODULE_TYPE.getKey(type).getPath() + "=" + brain.getMemory(type).map(Explain::value).orElse("?"));
				}
			}
			if (!memories.isEmpty()) {
				out.append(" memories ").append(memories);
			}
		}
		String minds = MobTrace.minds(m);
		if (!minds.startsWith("(")) {
			out.append(" minds [").append(minds.replace("\n", "; ")).append(']');
		}
		return out.toString();
	}

	private static String value(Object v) {
		return v instanceof Entity e ? e.getType().toShortString() : String.valueOf(v);
	}
}
