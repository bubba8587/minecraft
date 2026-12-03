// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.soulfire;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

/** Enchantment effect {@code bubbas_reworked_mobs:soul_ignite}: vanilla's ignite, as Soulfire (Soulflame, Soulfire Aspect). */
public record SoulIgnite(LevelBasedValue duration) implements EnchantmentEntityEffect {
	public static final MapCodec<SoulIgnite> CODEC = RecordCodecBuilder.mapCodec(
			i -> i.group(LevelBasedValue.CODEC.fieldOf("duration").forGetter(SoulIgnite::duration)).apply(i, SoulIgnite::new));

	@Override
	public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position) {
		SoulBurning.igniteForSeconds(entity, this.duration.calculate(enchantmentLevel));
	}

	@Override
	public MapCodec<SoulIgnite> codec() {
		return CODEC;
	}
}
