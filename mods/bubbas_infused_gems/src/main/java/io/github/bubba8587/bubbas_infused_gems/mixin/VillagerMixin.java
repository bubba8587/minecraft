// dte:C4
package io.github.bubba8587.bubbas_infused_gems.mixin;

import io.github.bubba8587.bubbas_infused_gems.effect.WornEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hero of the Village gem. */
@Mixin(Villager.class)
public abstract class VillagerMixin {
	@ModifyVariable(method = "updateSpecialPrices", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
	private double bubbas$gemHero(double heroModifier, Player player) {
		return Math.max(heroModifier, WornEffects.heroModifier(player, 0.0));
	}

	@Inject(method = "updateSpecialPrices", at = @At("TAIL"))
	private void bubbas$gemHeroCut(Player player, CallbackInfo ci) {
		if (player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
			return;
		}
		double gem = WornEffects.heroModifier(player, 0.0);
		if (gem > 0.0) {
			for (MerchantOffer offer : ((Villager) (Object) this).getOffers()) {
				int cut = (int) Math.floor(gem * offer.getBaseCostA().getCount());
				if (cut > 0) {
					offer.addToSpecialPriceDiff(-cut);
				}
			}
		}
	}
}
