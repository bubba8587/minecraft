// dte:C1,B17,B15
package io.github.bubba8587.bubbas_reworked_mobs.soulfire;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.BaseFireBlock;

/** Soulfire burning and Soulguard (specs/soulfire.md): the per-entity state and its rules. */
public final class SoulBurning {
	private SoulBurning() {
	}

	static void initialize() {
		// Soulguard: no Soulfire damage of any kind
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register(
				(entity, source, amount) -> !(source.is(Soulfire.BYPASSES_TOTEMS) && hasSoulguard(entity)));
	}

	// --- state ---

	public static boolean isSoulBurning(Entity entity) {
		return Boolean.TRUE.equals(entity.getAttached(Soulfire.SOUL_BURNING));
	}

	private static void mark(Entity entity) {
		if (!isSoulBurning(entity)) {
			entity.setAttached(Soulfire.SOUL_BURNING, true);
		}
	}

	/** Back to normal burning (or none). */
	public static void clear(Entity entity) {
		if (entity.hasAttached(Soulfire.SOUL_BURNING)) {
			entity.removeAttached(Soulfire.SOUL_BURNING);
		}
	}

	// --- Soulguard ---

	/** The Soulguard enchantment on something worn. */
	public static boolean hasSoulguard(Entity entity) {
		if (!(entity instanceof LivingEntity living)) {
			return false;
		}
		return living.registryAccess().lookup(net.minecraft.core.registries.Registries.ENCHANTMENT)
				.flatMap(r -> r.get(Soulfire.SOULGUARD_ENCHANTMENT))
				.map(h -> EnchantmentHelper.getEnchantmentLevel(h, living) > 0).orElse(false);
	}

	public static boolean isUndead(Entity entity) {
		return entity.is(EntityTypeTags.UNDEAD);
	}

	// --- sources ---

	/** Soul fire / a lit soul campfire touching: vanilla's fire ignite (BaseFireBlock.fireIgnite), as Soulfire. */
	public static void contactIgnite(Entity entity) {
		if (hasSoulguard(entity)) {
			entity.clearFire();
			clear(entity);
			if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
				io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(player, "soulguard_blocked");
			}
			return;
		}
		soulIgnite(entity, () -> BaseFireBlock.fireIgnite(entity));
	}

	/** Sets an entity alight with Soulfire for this many seconds (Soulfire charges). */
	public static void igniteForSeconds(Entity entity, float seconds) {
		if (hasSoulguard(entity)) {
			return;
		}
		soulIgnite(entity, () -> entity.igniteForSeconds(seconds));
	}

	/** Sets an entity alight with Soulfire for at least this many ticks (Phasing). */
	public static void igniteForTicks(Entity entity, int ticks) {
		if (hasSoulguard(entity)) {
			return;
		}
		soulIgnite(entity, () -> entity.igniteForTicks(ticks));
	}

	private static void soulIgnite(Entity entity, Runnable ignite) {
		ignite.run();
		if (!entity.level().isClientSide() && entity.getRemainingFireTicks() > 0) {
			mark(entity);
		}
	}

	// --- damage ---

	/** Contact damage from soul fire or a lit soul campfire; none with Soulguard. */
	public static void hurtByContact(Entity entity, boolean campfire, float vanillaAmount) {
		if (hasSoulguard(entity) || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		float fire = campfire ? SoulfireTuning.UNDEAD_CAMPFIRE_CONTACT_DAMAGE : SoulfireTuning.UNDEAD_FIRE_CONTACT_DAMAGE;
		var fireSource = entity.damageSources().source(campfire ? Soulfire.SOUL_CAMPFIRE : Soulfire.SOUL_FIRE);
		if (isUndead(entity)) {
			entity.hurtServer(level, fireSource, fire);
		} else if (fireResistant(entity)) {
			var searSource = entity.damageSources().source(Soulfire.SOUL_SEAR);
			entity.hurtServer(level, searSource, mitigatedSear(level, entity, vanillaAmount - fire, fireSource, searSource));
		} else {
			entity.hurtServer(level, fireSource, vanillaAmount);
		}
	}

	/** Contact damage from Soulfire Lava, in place of vanilla's lava damage; none with Soulguard or fire immunity. */
	public static void hurtBySoulLava(Entity entity) {
		if (entity.fireImmune() || hasSoulguard(entity) || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		float lava = SoulfireTuning.LAVA_CONTACT_DAMAGE;
		var lavaSource = entity.damageSources().source(Soulfire.SOUL_LAVA);
		boolean hurt;
		if (isUndead(entity)) {
			hurt = entity.hurtServer(level, lavaSource, lava);
		} else if (fireResistant(entity)) {
			var searSource = entity.damageSources().source(Soulfire.SOUL_SEAR);
			hurt = entity.hurtServer(level, searSource, mitigatedSear(level, entity, lava * (SoulfireTuning.SOUL_BONUS - 1.0F), lavaSource, searSource));
		} else {
			hurt = entity.hurtServer(level, lavaSource, lava * SoulfireTuning.SOUL_BONUS);
		}
		if (hurt && !entity.isSilent()) {
			level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GENERIC_BURN, entity.getSoundSource(), 0.4F,
					2.0F + entity.getRandom().nextFloat() * 0.4F);
		}
	}

	/** A Soulfire Charge's hit, split into fire and soul parts as contact damage is; the source that hurt, or null. */
	public static @org.jspecify.annotations.Nullable DamageSource hurtByCharge(ServerLevel level, Entity target, net.minecraft.world.entity.projectile.hurtingprojectile.Fireball charge,
			@org.jspecify.annotations.Nullable Entity owner, float fireAmount, float soulAmount) {
		DamageSource source;
		float amount;
		DamageSource chargeSource = target.damageSources().source(Soulfire.SOUL_CHARGE, charge, owner);
		if (isUndead(target) || hasSoulguard(target)) {
			source = target.damageSources().fireball(charge, owner);
			amount = fireAmount;
		} else if (fireResistant(target)) {
			source = target.damageSources().source(Soulfire.SOUL_SEAR, charge, owner);
			amount = mitigatedSear(level, target, soulAmount, chargeSource, source);
		} else {
			source = chargeSource;
			amount = fireAmount + soulAmount;
		}
		return target.hurtServer(level, source, amount) ? source : null;
	}

	/** The soul part under Fire Resistance, reduced by the armour and fire protection the fire source would meet. */
	private static float mitigatedSear(ServerLevel level, Entity entity, float raw, DamageSource fireSource, DamageSource searSource) {
		if (!(entity instanceof LivingEntity living)) {
			return raw;
		}
		float reduced = raw;
		if (!fireSource.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
			reduced = net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(living, raw, fireSource,
					(float) living.getArmorValue(), (float) living.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS));
		}
		float fireProt = EnchantmentHelper.getDamageProtection(level, living, fireSource);
		float searProt = EnchantmentHelper.getDamageProtection(level, living, searSource);
		if (fireProt > searProt) {
			float fireKeep = 1.0F - Math.min(20.0F, fireProt) / 25.0F;
			float searKeep = 1.0F - Math.min(20.0F, searProt) / 25.0F;
			if (searKeep > 0.0F) {
				reduced *= fireKeep / searKeep;
			}
		}
		return reduced;
	}

	/** The once-a-second burn while soul-burning: normal burn damage, plus the soul bonus against the living. */
	public static boolean hurtByBurn(ServerLevel level, Entity entity) {
		var burnSource = entity.damageSources().source(Soulfire.SOUL_BURN);
		if (!isUndead(entity) && fireResistant(entity)) {
			var searSource = entity.damageSources().source(Soulfire.SOUL_SEAR);
			return entity.hurtServer(level, searSource,
					mitigatedSear(level, entity, SoulfireTuning.BURN_DAMAGE * (SoulfireTuning.SOUL_BONUS - 1.0F), burnSource, searSource));
		}
		float amount = SoulfireTuning.BURN_DAMAGE * (isUndead(entity) ? 1.0F : SoulfireTuning.SOUL_BONUS);
		return entity.hurtServer(level, burnSource, amount);
	}

	/** Fire Resistance blocks the fire part of Soulfire; the soul part gets through. */
	private static boolean fireResistant(Entity entity) {
		return entity instanceof net.minecraft.world.entity.LivingEntity living && living.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE);
	}

	/** Each server tick, after the fire timer: ends the state when the fire is out, puts it out under Soulguard, sounds. */
	public static void tick(ServerLevel level, Entity entity) {
		if (!isSoulBurning(entity)) {
			return;
		}
		if (entity.getRemainingFireTicks() <= 0 || entity.fireImmune()) {
			clear(entity);
			return;
		}
		if (hasSoulguard(entity)) {
			entity.clearFire();
			clear(entity);
			return;
		}
		if (entity.tickCount % SoulfireTuning.SOUND_INTERVAL == 0 && entity.getRandom().nextInt(SoulfireTuning.SOUND_ONE_IN) == 0 && !entity.isSilent()) {
			SoundEvent sound = switch (entity.getRandom().nextInt(3)) {
				case 0 -> SoundEvents.SOUL_ESCAPE.value();
				case 1 -> SoundEvents.SOUL_SAND.stepSound().orElseThrow().value();
				default -> SoundEvents.SOUL_SOIL.hitSound().orElseThrow().value();
			};
			level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, entity.getSoundSource(), 0.6F,
					0.8F + entity.getRandom().nextFloat() * 0.4F);
		}
	}
}
