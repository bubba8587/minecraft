// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.fishing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireHook;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;

/** Sets the eater burning, with Soulfire when soul (Reworked Mobs; plain fire without it). */
public record IgniteConsumeEffect(float seconds, boolean soul) implements ConsumeEffect {
	public static final MapCodec<IgniteConsumeEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.FLOAT.fieldOf("seconds").forGetter(IgniteConsumeEffect::seconds),
			Codec.BOOL.optionalFieldOf("soul", false).forGetter(IgniteConsumeEffect::soul)
	).apply(i, IgniteConsumeEffect::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, IgniteConsumeEffect> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, IgniteConsumeEffect::seconds,
			ByteBufCodecs.BOOL, IgniteConsumeEffect::soul,
			IgniteConsumeEffect::new);
	public static final ConsumeEffect.Type<IgniteConsumeEffect> TYPE = new ConsumeEffect.Type<>(CODEC, STREAM_CODEC);

	@Override
	public ConsumeEffect.Type<IgniteConsumeEffect> getType() {
		return TYPE;
	}

	@Override
	public boolean apply(Level level, ItemStack stack, LivingEntity user) {
		if (!(level instanceof ServerLevel server) || user.fireImmune()) {
			return false;
		}
		if (soul) {
			SoulfireHook.igniteSoulfire(server, user, Math.round(seconds * 20.0F));
		} else {
			user.igniteForSeconds(seconds);
		}
		return true;
	}
}
