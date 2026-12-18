// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.warding;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_totems_artifacts.compat.SleeperHook;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Totem of Warding, held in either hand. */
public class TotemOfWardingItem extends io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem {
	/** Next pulse for non-player holders (mobs have no item cooldowns). */
	private static final Map<Entity, Long> MOB_NEXT_PULSE = new WeakHashMap<>();

	public TotemOfWardingItem(Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND || !(owner instanceof LivingEntity holder) || !holder.isAlive()
				|| holder.isSpectator()) {
			return;
		}
		if (holder instanceof Player player) {
			if (player.getCooldowns().isOnCooldown(stack)) {
				return;
			}
			player.getCooldowns().addCooldown(stack, WardingTuning.PULSE_INTERVAL_TICKS);
		} else {
			long now = level.getGameTime();
			Long next = MOB_NEXT_PULSE.get(holder);
			if (next != null && now < next) {
				return;
			}
			MOB_NEXT_PULSE.put(holder, now + WardingTuning.PULSE_INTERVAL_TICKS);
		}
		pulse(level, holder);
	}

	/** One pulse around holder. */
	public static void pulse(ServerLevel level, LivingEntity holder) {
		Vec3 centre = holder.position();
		double r = WardingTuning.PULSE_RADIUS;
		for (Mob mob : level.getEntitiesOfClass(Mob.class, holder.getBoundingBox().inflate(r),
				EntitySelector.withinDistance(holder.getX(), holder.getY(), holder.getZ(), r).and(EntitySelector.ENTITY_STILL_ALIVE).and(m -> m != holder && m instanceof Enemy && WardBarrier.keptOut(m)))) {
			scare(mob, holder);
		}
		SleeperHook.get().calm(level, centre, r, WardingTuning.PULSE_CALM_POINTS);
		// A ring of soul fire flying outward low around the holder
		int count = 40;
		double y = centre.y + 0.3;
		for (int i = 0; i < count; i++) {
			double angle = Math.PI * 2 * i / count;
			double dx = Math.cos(angle);
			double dz = Math.sin(angle);
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, centre.x + dx * 1.2, y, centre.z + dz * 1.2, 0, dx, 0.0, dz, 0.22);
		}
		level.sendParticles(ParticleTypes.SOUL, centre.x, centre.y + holder.getBbHeight() * 0.5, centre.z, 6, 0.6, 0.4, 0.6, 0.02);
		level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.6F);
	}

	/** Sends mob away from holder through what moves it: vanilla's retreat for a brain, the flee goal for goals. */
	public static void scare(Mob mob, LivingEntity holder) {
		Brain<?> brain = mob.getBrain();
		if (WardFleeGoal.isBrainDriven(mob)) {
			if (!brain.checkMemory(MemoryModuleType.AVOID_TARGET, MemoryStatus.REGISTERED) && !brain.checkMemory(MemoryModuleType.PACIFIED, MemoryStatus.REGISTERED)) {
				return;
			}
			// vanilla's retreat (PiglinAi, HoglinAi setAvoidTarget; BecomePassiveIfMemoryPresent)
			brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
			brain.setMemoryWithExpiry(MemoryModuleType.PACIFIED, Boolean.TRUE, WardingTuning.FLEE_TICKS);
		} else if (mob instanceof PathfinderMob pathfinder && WardFleeGoal.isGoalDriven(pathfinder)) {
			WardFleeGoal.of(pathfinder).scare(holder, mob.level().getGameTime() + WardingTuning.FLEE_TICKS);
		}
		brain.setMemoryWithExpiry(MemoryModuleType.AVOID_TARGET, holder, WardingTuning.FLEE_TICKS);
	}
}
