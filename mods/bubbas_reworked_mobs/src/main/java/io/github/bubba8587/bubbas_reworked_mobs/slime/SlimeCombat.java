// dte:C1,B17,B18
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import java.util.Optional;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Slime damage rules (specs/slimes.md): hits and shots need fire, magic, water, an enchantment, a gem or a magic weapon; the world hurts as in vanilla. */
public final class SlimeCombat {
	/** Infused Gems' socketed_gems component, set only while a weapon holds a gem (read by id: no compile cycle). */
	private static final Supplier<Optional<DataComponentType<?>>> SOCKETED_GEMS = Suppliers.memoize(() ->
			BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(Identifier.fromNamespaceAndPath("bubbas_infused_gems", "socketed_gems")));

	private SlimeCombat() {
	}

	/** Whether this damage source can hurt a Slime (Magma Cubes are separate and unaffected). */
	public static boolean isVulnerableTo(DamageSource source) {
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			return true;
		}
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
		if (direct instanceof Projectile && !(direct instanceof AbstractArrow)) {
			return direct.isOnFire();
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
		// Everything that is not a hit or a shot
		return true;
	}

	private static boolean isEnchantedOrGemmed(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		if (stack.isEnchanted() || stack.is(io.github.bubba8587.bubbas_reworked_mobs.registry.ModTags.HURTS_SLIMES)) {
			return true;
		}
		return SOCKETED_GEMS.get().map(stack::has).orElse(false);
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
				slime.push(push.x / horiz * SlimeTuning.BOUNCE_PUSH, SlimeTuning.BOUNCE_LIFT, push.z / horiz * SlimeTuning.BOUNCE_PUSH);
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
	public static void splashWater(ServerLevel level, Vec3 impact, @Nullable Entity owner, Entity potion) {
		double r = SlimeTuning.SPLASH_WATER_RADIUS;
		AABB box = AABB.ofSize(impact, r * 2.0, r, r * 2.0);
		DamageSource water = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
				.getOrThrow(DamageTypes.DROWN), potion, owner);
		for (Slime slime : level.getEntitiesOfClass(Slime.class, box, Entity::isAlive)) {
			if (slime.distanceToSqr(impact) <= r * r) {
				slime.hurtServer(level, water, SlimeTuning.SPLASH_WATER_DAMAGE);
				level.sendParticles(ParticleTypes.SPLASH, slime.getX(), slime.getY(0.5), slime.getZ(),
						14, slime.getBbWidth() * 0.4, slime.getBbHeight() * 0.3, slime.getBbWidth() * 0.4, 0.08);
			}
		}
	}
}
