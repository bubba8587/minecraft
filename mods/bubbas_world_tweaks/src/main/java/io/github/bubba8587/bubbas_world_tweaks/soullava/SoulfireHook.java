// dte:C8,C1
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import java.lang.reflect.Method;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import org.jspecify.annotations.Nullable;

/** Soft runtime bridge to Bubba's Reworked Mobs Soulfire, Soulguard, and Soulfire Blaze (no compile dependency). */
public final class SoulfireHook {
	private static final boolean MOBS_LOADED = FabricLoader.getInstance().isModLoaded("bubbas_reworked_mobs");
	private static final Identifier PHASING_ID = Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "phasing");
	private static final Identifier SOULFIRE_BLAZE_ID = Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "soulfire_blaze");
	private static @Nullable Method igniteForTicks;
	private static @Nullable Method hasSoulguard;
	private static @Nullable Method hurtBySoulLava;
	private static boolean resolved;

	private SoulfireHook() {
	}

	private static void resolve() {
		if (resolved || !MOBS_LOADED) {
			resolved = true;
			return;
		}
		resolved = true;
		try {
			Class<?> sb = Class.forName("io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulBurning");
			igniteForTicks = sb.getMethod("igniteForTicks", Entity.class, int.class);
			hasSoulguard = sb.getMethod("hasSoulguard", Entity.class);
			hurtBySoulLava = sb.getMethod("hurtBySoulLava", Entity.class);
		} catch (ReflectiveOperationException e) {
			BubbasWorldTweaks.LOGGER.warn("Could not bind Reworked Mobs SoulBurning hooks", e);
		}
	}

	public static boolean mobsLoaded() {
		return MOBS_LOADED;
	}

	/** Soulfire Lava's contact damage: Reworked Mobs' soul damage, or vanilla lava's without it. */
	public static void lavaHurt(Entity entity) {
		resolve();
		if (hurtBySoulLava != null) {
			try {
				hurtBySoulLava.invoke(null, entity);
				return;
			} catch (ReflectiveOperationException ignored) {
			}
		}
		entity.lavaHurt();
	}

	/** Applies Soulfire burning (or normal fire when Reworked Mobs is absent). */
	public static void igniteSoulfire(ServerLevel level, Entity entity, int ticks) {
		resolve();
		if (igniteForTicks != null) {
			try {
				igniteForTicks.invoke(null, entity, ticks);
				return;
			} catch (ReflectiveOperationException ignored) {
			}
		}
		if (!entity.fireImmune()) {
			entity.igniteForTicks(ticks);
		}
	}

	/** Starts Reworked Mobs' Phasing for the given ticks, as the Eye of the Soul does; false without Reworked Mobs. */
	public static boolean startPhasing(LivingEntity entity, int ticks) {
		return BuiltInRegistries.MOB_EFFECT.get(PHASING_ID)
				.map(effect -> entity.addEffect(new MobEffectInstance(effect, ticks, 0, false, false, true))).orElse(false);
	}

	/** Whether this entity has Soulguard (the enchantment, from Reworked Mobs). */
	public static boolean hasSoulguard(LivingEntity entity) {
		resolve();
		if (hasSoulguard != null) {
			try {
				return Boolean.TRUE.equals(hasSoulguard.invoke(null, entity));
			} catch (ReflectiveOperationException ignored) {
			}
		}
		return false;
	}

	/** Converts a regular Blaze touching Soulfire Lava into a Soulfire Blaze when Reworked Mobs is loaded. */
	public static void tryTransformBlaze(ServerLevel level, Entity entity) {
		if (!MOBS_LOADED || entity.getClass() != Blaze.class || !entity.isAlive()) {
			return;
		}
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(SOULFIRE_BLAZE_ID)) {
			return;
		}
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(SOULFIRE_BLAZE_ID);
		if (type == null) {
			return;
		}
		Entity created = type.create(level, EntitySpawnReason.CONVERSION);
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
