// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.fishing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;

/** Drops min to max experience at the eater. */
public record ExperienceConsumeEffect(int min, int max) implements ConsumeEffect {
	public static final MapCodec<ExperienceConsumeEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.INT.fieldOf("min").forGetter(ExperienceConsumeEffect::min),
			Codec.INT.fieldOf("max").forGetter(ExperienceConsumeEffect::max)
	).apply(i, ExperienceConsumeEffect::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, ExperienceConsumeEffect> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ExperienceConsumeEffect::min,
			ByteBufCodecs.VAR_INT, ExperienceConsumeEffect::max,
			ExperienceConsumeEffect::new);
	public static final ConsumeEffect.Type<ExperienceConsumeEffect> TYPE = new ConsumeEffect.Type<>(CODEC, STREAM_CODEC);

	@Override
	public ConsumeEffect.Type<ExperienceConsumeEffect> getType() {
		return TYPE;
	}

	@Override
	public boolean apply(Level level, ItemStack stack, LivingEntity user) {
		if (!(level instanceof ServerLevel server)) {
			return false;
		}
		ExperienceOrb.award(server, user.position(), min + server.getRandom().nextInt(max - min + 1));
		return true;
	}
}
