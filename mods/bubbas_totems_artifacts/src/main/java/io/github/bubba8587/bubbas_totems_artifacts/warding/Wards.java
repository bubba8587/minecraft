// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.warding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_totems_artifacts.compat.SleeperHook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Active ward areas. */
public final class Wards {
	/** One active ward. */
	public record Ward(WardShape area, boolean keepsSleepersAsleep, boolean stopsProjectiles, long expiresAt) {
	}

	/** Mobs no ward holds, pushes, scares or keeps from spawning (Echoes). */
	public static final TagKey<EntityType<?>> IGNORE = TagKey.create(Registries.ENTITY_TYPE,
			io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts.id("ignores_wards"));

	private static final Map<ServerLevel, Map<Object, Ward>> WARDS = new WeakHashMap<>();

	private Wards() {
	}

	public static void initialize() {
		ServerTickEvents.END_LEVEL_TICK.register(Wards::tick);
	}

	/** Sets or refreshes the ward of source. */
	public static void put(ServerLevel level, Object source, AABB area, boolean keepsSleepersAsleep, int lifetimeTicks) {
		put(level, source, WardShape.box(area), keepsSleepersAsleep, false, lifetimeTicks);
	}

	/** Sets or refreshes the ward of source over any shape (Reworked Mobs hooks get its bounding box). */
	public static void put(ServerLevel level, Object source, WardShape shape, boolean keepsSleepersAsleep, boolean stopsProjectiles, int lifetimeTicks) {
		WARDS.computeIfAbsent(level, l -> new HashMap<>())
				.put(source, new Ward(shape, keepsSleepersAsleep, stopsProjectiles, level.getGameTime() + Math.max(1, lifetimeTicks)));
		AABB area = shape.bounds();
		SleeperHook.get().keepEndermenOut(level, source, area, lifetimeTicks);
		if (keepsSleepersAsleep) {
			SleeperHook.get().keepAsleep(level, source, area, lifetimeTicks);
		} else {
			SleeperHook.get().release(level, source);
		}
	}

	public static void remove(ServerLevel level, Object source) {
		Map<Object, Ward> wards = WARDS.get(level);
		if (wards != null) {
			wards.remove(source);
		}
		SleeperHook.get().release(level, source);
		SleeperHook.get().releaseEndermen(level, source);
	}

	/** Ends every ward whose source key matches. */
	public static void removeIf(ServerLevel level, java.util.function.Predicate<Object> key) {
		Map<Object, Ward> wards = WARDS.get(level);
		if (wards == null) {
			return;
		}
		for (Object source : List.copyOf(wards.keySet())) {
			if (key.test(source)) {
				remove(level, source);
			}
		}
	}

	/** Active wards that stop monster projectiles (closed statue loops). */
	public static List<Ward> projectileStoppers(ServerLevel level) {
		Map<Object, Ward> wards = WARDS.get(level);
		if (wards == null || wards.isEmpty()) {
			return List.of();
		}
		List<Ward> out = new ArrayList<>();
		for (Ward ward : wards.values()) {
			if (ward.stopsProjectiles) {
				out.add(ward);
			}
		}
		return out;
	}

	private static @Nullable Map<Object, Ward> wardsIn(Level level) {
		if (WARDS.isEmpty() || !(level instanceof ServerLevel server)) {
			return null;
		}
		Map<Object, Ward> wards = WARDS.get(server);
		return wards == null || wards.isEmpty() ? null : wards;
	}

	/** Whether the point is inside any active ward. */
	public static boolean isWarded(Level level, double x, double y, double z) {
		Map<Object, Ward> wards = wardsIn(level);
		if (wards == null) {
			return false;
		}
		for (Ward ward : wards.values()) {
			if (ward.area.contains(x, y, z)) {
				return true;
			}
		}
		return false;
	}

	/** Whether a ward stops this natural monster spawn. */
	public static boolean blocksNaturalSpawn(Level level, EntityType<?> type, BlockPos pos) {
		return type.getCategory() == MobCategory.MONSTER && !type.builtInRegistryHolder().is(IGNORE) && isWarded(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
	}

	/** Whether a ward blocks this path node for a kept-out mob. */
	public static boolean blocksEntry(Mob mob, int x, int y, int z) {
		Map<Object, Ward> wards = wardsIn(mob.level());
		if (wards == null || !WardBarrier.keptOut(mob)) {
			return false;
		}
		for (Ward ward : wards.values()) {
			if (ward.area.contains(x + 0.5, y + 0.5, z + 0.5) && !ward.area.contains(mob.position())) {
				return true;
			}
		}
		return false;
	}

	/** Called at the end of every mob's tick. */
	public static void afterMobTick(Mob mob) {
		Map<Object, Ward> wards = wardsIn(mob.level());
		if (wards == null || !WardBarrier.keptOut(mob)) {
			return;
		}
		Vec3 pos = mob.position();
		for (Ward ward : wards.values()) {
			AABB a = ward.area.bounds();
			if (pos.x >= a.minX - 3.0 && pos.x < a.maxX + 3.0
					&& pos.y >= a.minY - 3.0 && pos.y < a.maxY + 3.0
					&& pos.z >= a.minZ - 3.0 && pos.z < a.maxZ + 3.0) {
				WardBarrier.afterMove(mob, ward.area, mob.level().getGameTime());
			}
		}
	}

	private static void tick(ServerLevel level) {
		Map<Object, Ward> wards = WARDS.get(level);
		if (wards == null || wards.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		wards.values().removeIf(ward -> ward.expiresAt <= now);
		if (now % WardingTuning.WARD_SWEEP_TICKS != 0 || wards.isEmpty()) {
			return;
		}
		List<Ward> active = List.copyOf(wards.values());
		for (Ward ward : active) {
			for (PathfinderMob mob : level.getEntitiesOfClass(PathfinderMob.class, ward.area.bounds(), m -> EntitySelector.ENTITY_STILL_ALIVE.test(m) && m instanceof Enemy && WardBarrier.keptOut(m)
					&& WardFleeGoal.isGoalDriven(m) && ward.area.contains(m.position()))) {
				WardFleeGoal.of(mob).leave(ward.area, now + WardingTuning.WARD_SWEEP_TICKS * 2L);
			}
		}
	}
}
