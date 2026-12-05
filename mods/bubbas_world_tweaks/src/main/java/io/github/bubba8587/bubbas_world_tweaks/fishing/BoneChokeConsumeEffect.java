// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.fishing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;

/** Eating something that is all bones: it hurts on the way down. */
public record BoneChokeConsumeEffect(float damage) implements ConsumeEffect {
	public static final ResourceKey<DamageType> CHOKED = ResourceKey.create(Registries.DAMAGE_TYPE, BubbasWorldTweaks.id("bonefish"));
	public static final MapCodec<BoneChokeConsumeEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.FLOAT.fieldOf("damage").forGetter(BoneChokeConsumeEffect::damage)
	).apply(i, BoneChokeConsumeEffect::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, BoneChokeConsumeEffect> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, BoneChokeConsumeEffect::damage, BoneChokeConsumeEffect::new);
	public static final ConsumeEffect.Type<BoneChokeConsumeEffect> TYPE = new ConsumeEffect.Type<>(CODEC, STREAM_CODEC);

	@Override
	public ConsumeEffect.Type<BoneChokeConsumeEffect> getType() {
		return TYPE;
	}

	@Override
	public boolean apply(Level level, ItemStack stack, LivingEntity user) {
		if (!(level instanceof ServerLevel server)) {
			return false;
		}
		user.hurtServer(server, server.damageSources().source(CHOKED), damage);
		return true;
	}
}
