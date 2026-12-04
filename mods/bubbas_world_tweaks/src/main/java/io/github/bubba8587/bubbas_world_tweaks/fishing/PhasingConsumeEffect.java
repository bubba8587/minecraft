// dte:C8,C1
package io.github.bubba8587.bubbas_world_tweaks.fishing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireHook;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;

/** Starts Reworked Mobs' Phasing on the eater (nothing without Reworked Mobs). */
public record PhasingConsumeEffect(int ticks) implements ConsumeEffect {
	public static final MapCodec<PhasingConsumeEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.INT.fieldOf("ticks").forGetter(PhasingConsumeEffect::ticks)
	).apply(i, PhasingConsumeEffect::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, PhasingConsumeEffect> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PhasingConsumeEffect::ticks, PhasingConsumeEffect::new);
	public static final ConsumeEffect.Type<PhasingConsumeEffect> TYPE = new ConsumeEffect.Type<>(CODEC, STREAM_CODEC);

	@Override
	public ConsumeEffect.Type<PhasingConsumeEffect> getType() {
		return TYPE;
	}

	@Override
	public boolean apply(Level level, ItemStack stack, LivingEntity user) {
		return !level.isClientSide() && SoulfireHook.startPhasing(user, ticks);
	}
}
