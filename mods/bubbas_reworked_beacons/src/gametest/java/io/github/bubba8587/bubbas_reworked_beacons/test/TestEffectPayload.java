// dte:C5
package io.github.bubba8587.bubbas_reworked_beacons.test;

import java.util.List;
import java.util.Map;

import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconContext;
import io.github.bubba8587.bubbas_reworked_beacons.api.BeaconPayload;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Test payments that give a vanilla effect whichever mods are installed (Infused Gems turns the standalone ones off). */
public class TestEffectPayload implements BeaconPayload {
	public static final Item SPEED = Items.RABBIT_FOOT;
	public static final Item HASTE = Items.SUGAR;
	private static final Map<Item, Holder<MobEffect>> EFFECTS = Map.of(SPEED, MobEffects.SPEED, HASTE, MobEffects.HASTE);

	@Override
	public boolean accepts(ItemStack stack) {
		return EFFECTS.containsKey(stack.getItem());
	}

	@Override
	public List<Component> describe(ItemStack stack, BeaconContext context) {
		return List.of(Component.literal("Test effect payload"));
	}

	@Override
	public void apply(ServerLevel level, ItemStack stack, BeaconContext context) {
		Holder<MobEffect> effect = EFFECTS.get(stack.getItem());
		for (LivingEntity e : context.livingEntities()) {
			e.addEffect(new MobEffectInstance(effect, context.effectDurationTicks(), 0, true, true));
		}
	}
}
