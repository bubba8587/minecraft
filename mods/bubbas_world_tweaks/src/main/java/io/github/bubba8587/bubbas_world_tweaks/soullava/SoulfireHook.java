// dte:C8,C1
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import io.github.bubba8587.bubbas_reworked_mobs.captain.Captains;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulBurning;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.phasing.Phasing;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;

/** World Tweaks' link to Bubba's Reworked Mobs: Soulfire, Soulguard, Phasing and the Soulfire Blaze. */
public final class SoulfireHook {
	private SoulfireHook() {
	}

	/** Soulfire Lava's contact damage: Reworked Mobs' soul damage. */
	public static void lavaHurt(Entity entity) {
		SoulBurning.hurtBySoulLava(entity);
	}

	/** Applies Soulfire burning. */
	public static void igniteSoulfire(ServerLevel level, Entity entity, int ticks) {
		SoulBurning.igniteForTicks(entity, ticks);
	}

	/** Starts Reworked Mobs' Phasing for the given ticks, as the Eye of the Soul does. */
	public static boolean startPhasing(LivingEntity entity, int ticks) {
		return entity.addEffect(new MobEffectInstance(Phasing.PHASING, ticks, 0, false, false, true));
	}

	/** Whether this entity has Soulguard (the enchantment, from Reworked Mobs). */
	public static boolean hasSoulguard(LivingEntity entity) {
		return SoulBurning.hasSoulguard(entity);
	}

	/** Converts a regular Blaze touching Soulfire Lava into a Soulfire Blaze. */
	public static void tryTransformBlaze(ServerLevel level, Entity entity) {
		if (entity.getClass() != Blaze.class || !entity.isAlive()) {
			return;
		}
		Entity created = Captains.SOULFIRE_BLAZE.create(level, EntitySpawnReason.CONVERSION);
		if (created == null) {
			return;
		}
		created.snapTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
		if (entity.hasCustomName()) {
			created.setCustomName(entity.getCustomName());
			created.setCustomNameVisible(entity.isCustomNameVisible());
		}
		if (entity instanceof Blaze oldBlaze && created instanceof Blaze newBlaze && oldBlaze.isPersistenceRequired()) {
			newBlaze.setPersistenceRequired();
		}
		level.addFreshEntity(created);
		entity.discard();
		level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, created.getX(), created.getY() + 1.0, created.getZ(), 24, 0.4, 0.6, 0.4, 0.05);
		level.sendParticles(ParticleTypes.SOUL, created.getX(), created.getY() + 1.0, created.getZ(), 10, 0.3, 0.5, 0.3, 0.04);
		level.playSound(null, created.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.0F, 0.9F);
	}
}
