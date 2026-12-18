// dte:C6,B19,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

/** Echo Armor: a share of each hit armor answers (its damage before armor) echoes back at the attacker as true damage, and the wearer is pushed clear. */
public final class EchoArmor {
	/** The true damage echoed back (bypasses armor, like vanilla's sonic_boom). */
	public static final ResourceKey<DamageType> ECHO_RETURN = ResourceKey.create(Registries.DAMAGE_TYPE, BubbasTotemsArtifacts.id("echo_return"));
	/** Every Echo Armor piece: what a wearer's pieces are counted from. */
	public static final TagKey<Item> ECHO_ARMOR = TagKey.create(Registries.ITEM, BubbasTotemsArtifacts.id("echo_armor"));
	/** Repairs Echo Armor in an anvil: echo shards. */
	public static final TagKey<Item> REPAIRS_ECHO_ARMOR = TagKey.create(Registries.ITEM, BubbasTotemsArtifacts.id("repairs_echo_armor"));
	public static final ResourceKey<EquipmentAsset> ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, BubbasTotemsArtifacts.id("echo"));
	public static final ArmorMaterial MATERIAL = new ArmorMaterial(EchoArmorTuning.DURABILITY,
			java.util.Map.of(ArmorType.BOOTS, EchoArmorTuning.DEFENSE_BOOTS, ArmorType.LEGGINGS, EchoArmorTuning.DEFENSE_LEGGINGS,
					ArmorType.CHESTPLATE, EchoArmorTuning.DEFENSE_CHESTPLATE, ArmorType.HELMET, EchoArmorTuning.DEFENSE_HELMET,
					ArmorType.BODY, EchoArmorTuning.DEFENSE_BODY),
			EchoArmorTuning.ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_DIAMOND, EchoArmorTuning.TOUGHNESS, EchoArmorTuning.KNOCKBACK_RESISTANCE,
			REPAIRS_ECHO_ARMOR, ASSET);
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private EchoArmor() {
	}

	public static void initialize() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((wearer, source, base, taken, blocked) -> echoBack(wearer, source, base, blocked));
	}

	// --- the world ---

	/** Echo Armor pieces worn in the four armor slots. */
	public static int pieces(LivingEntity wearer) {
		int n = 0;
		for (EquipmentSlot slot : SLOTS) {
			if (wearer.getItemBySlot(slot).is(ECHO_ARMOR)) {
				n++;
			}
		}
		return n;
	}

	/**
	 * Echo Armor answers what armor answers: a hit with an attacker that armor reduces. The echo it sends back bypasses
	 * armor, so it never sets off another echo (two wearers can't bounce a hit between them).
	 */
	public static boolean answers(LivingEntity wearer, DamageSource source) {
		return !source.is(DamageTypeTags.BYPASSES_ARMOR) && source.getEntity() instanceof LivingEntity attacker && attacker != wearer;
	}

	/** The wearer's knockback, vanilla's 0.4 plus the set's share (mixin on {@code dealDefaultKnockback}). */
	public static double knockback(LivingEntity wearer, DamageSource source, double power) {
		return answers(wearer, source) ? power + EchoReturn.extraKnockback(pieces(wearer)) : power;
	}

	static void echoBack(LivingEntity wearer, DamageSource source, float base, boolean blocked) {
		if (blocked || base <= 0.0F || !answers(wearer, source) || !(wearer.level() instanceof ServerLevel level)) {
			return;
		}
		int pieces = pieces(wearer);
		LivingEntity attacker = (LivingEntity) source.getEntity();
		if (pieces == 0 || !attacker.isAlive()) {
			return;
		}
		float amount = EchoReturn.returned(base, pieces, wearer instanceof Player);
		DamageSource echo = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(ECHO_RETURN), wearer);
		io.github.bubba8587.bubbas_totems_artifacts.mixin.LivingEntityAccessor cooldown = (io.github.bubba8587.bubbas_totems_artifacts.mixin.LivingEntityAccessor) attacker;
		int cooldownTime = attacker.damageCooldownTime;
		float lastHurt = cooldown.bta$lastHurt();
		boolean hurt = attacker.hurtServer(level, echo, amount);
		attacker.damageCooldownTime = cooldownTime;
		cooldown.bta$setLastHurt(lastHurt);
		if (hurt) {
			beat(level, wearer, attacker, pieces);
		}
	}

	/** A sculk click on the wearer, a sculk charge on the attacker, and pops along the line between. */
	private static void beat(ServerLevel level, LivingEntity wearer, LivingEntity attacker, int pieces) {
		float volume = 0.4F + 0.15F * pieces;
		level.playSound(null, wearer.getX(), wearer.getY(), wearer.getZ(), SoundEvents.SCULK_CLICKING, wearer.getSoundSource(), volume, 1.2F);
		level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.SCULK_BLOCK_CHARGE, wearer.getSoundSource(), volume, 0.8F);
		Vec3 from = wearer.position().add(0.0, wearer.getBbHeight() * 0.6, 0.0);
		Vec3 to = attacker.position().add(0.0, attacker.getBbHeight() * 0.6, 0.0);
		int steps = 2 + pieces;
		for (int i = 0; i <= steps; i++) {
			Vec3 at = from.lerp(to, i / (double) steps);
			level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.0);
		}
		level.sendParticles(ParticleTypes.SCULK_SOUL, to.x, to.y, to.z, pieces, 0.2, 0.3, 0.2, 0.02);
	}
}
