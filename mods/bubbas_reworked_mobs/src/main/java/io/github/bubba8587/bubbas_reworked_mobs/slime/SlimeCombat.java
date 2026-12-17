// dte:C1,B17,B18
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Slime damage rules (specs/slimes.md): invulnerable to plain weapons/fists; vulnerable to water, fire, magic, and enchanted weapons. */
public final class SlimeCombat {
	private SlimeCombat() {
	}

	/** Whether this damage source can hurt a Slime (Magma Cubes are separate and unaffected). */
	public static boolean isVulnerableTo(DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| source.is(DamageTypeTags.IS_FIRE)
				|| source.is(DamageTypes.DROWN)
				|| source.is(DamageTypeTags.WITCH_RESISTANT_TO)
				|| source.is(DamageTypes.MAGIC)
				|| source.is(DamageTypes.INDIRECT_MAGIC)
				|| source.is(DamageTypes.THORNS)
				|| source.is(DamageTypes.DRAGON_BREATH)
				|| source.is(DamageTypes.SONIC_BOOM)) {
			return true;
		}
		Entity direct = source.getDirectEntity();
		if (direct instanceof LivingEntity attacker) {
			return isEnchantedOrGemmed(attacker.getMainHandItem());
		}
		if (direct instanceof AbstractArrow arrow) {
			if (arrow.isOnFire()) {
				return true;
			}
			ItemStack weapon = arrow.getWeaponItem();
			if (weapon != null && isEnchantedOrGemmed(weapon)) {
				return true;
			}
			if (arrow instanceof ThrownTrident trident && isEnchantedOrGemmed(trident.getPickupItemStackOrigin())) {
				return true;
			}
			return false;
		}
		// Environmental non-weapon damage (e.g. suffocation/cramming/cactus/fall/lightning/explosion): allow lightning & magic only.
		return source.is(DamageTypes.LIGHTNING_BOLT);
	}

	private static boolean isEnchantedOrGemmed(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		if (stack.isEnchanted()) {
			return true;
		}
		// Any Infused Gem component attached to the weapon counts as magical.
		for (var type : stack.getComponents().keySet()) {
			if (type.toString().contains("bubbas_effect_gems")) {
				return true;
			}
		}
		return false;
	}

	/** Squishy bounce feedback when a plain weapon or fist fails to hurt a Slime. */
	public static void playBounce(ServerLevel level, Slime slime, DamageSource source) {
		level.playSound(null, slime.getX(), slime.getY(), slime.getZ(),
				SoundEvents.SLIME_JUMP, SoundSource.HOSTILE, 0.9F, 1.15F + level.getRandom().nextFloat() * 0.2F);
		level.sendParticles(ParticleTypes.ITEM_SLIME, slime.getX(), slime.getY(0.5), slime.getZ(),
				8, slime.getBbWidth() * 0.35, slime.getBbHeight() * 0.25, slime.getBbWidth() * 0.35, 0.08);
		Entity attacker = source.getEntity();
		if (attacker != null) {
			Vec3 push = slime.position().subtract(attacker.position());
			double horiz = Math.hypot(push.x, push.z);
			if (horiz > 1e-4) {
				slime.push(push.x / horiz * 0.22, 0.12, push.z / horiz * 0.22);
			}
		}
	}

	/** Dissolves a Slime slowly while standing in water (1 HP/s). */
	public static void tickWater(ServerLevel level, Slime slime) {
		if (!slime.isAlive() || !slime.isInWater()) {
			return;
		}
		if ((slime.tickCount % SlimeTuning.WATER_DISSOLVE_TICKS) == 0) {
			slime.hurtServer(level, level.damageSources().drown(), SlimeTuning.WATER_DISSOLVE_DAMAGE);
			level.sendParticles(ParticleTypes.SPLASH, slime.getX(), slime.getY(0.5), slime.getZ(),
					10, slime.getBbWidth() * 0.4, slime.getBbHeight() * 0.3, slime.getBbWidth() * 0.4, 0.05);
		}
	}

	/** Burst water damage when a Splash or Lingering Water Bottle hits near Slimes. */
	public static void splashWater(ServerLevel level, Vec3 impact, @org.jspecify.annotations.Nullable Entity owner, Entity potion) {
		AABB box = AABB.ofSize(impact, 8.0, 4.0, 8.0);
		for (Slime slime : level.getEntitiesOfClass(Slime.class, box, Entity::isAlive)) {
			if (slime.distanceToSqr(impact) <= 16.0) {
				slime.hurtServer(level, level.damageSources().drown(), SlimeTuning.SPLASH_WATER_DAMAGE);
				level.sendParticles(ParticleTypes.SPLASH, slime.getX(), slime.getY(0.5), slime.getZ(),
						14, slime.getBbWidth() * 0.4, slime.getBbHeight() * 0.3, slime.getBbWidth() * 0.4, 0.08);
			}
		}
	}
}
