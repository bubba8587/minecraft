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
		return WornEffects.heroModifier(player, 0.0) > heroModifier ? 0.0 : heroModifier;
	}

	@Inject(method = "updateSpecialPrices", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/npc/villager/Villager;getTradingPlayer()Lnet/minecraft/world/entity/player/Player;"))
	private void bubbas$gemHeroCut(Player player, CallbackInfo ci) {
		MobEffectInstance hotv = player.getEffect(MobEffects.HERO_OF_THE_VILLAGE);
		double vanilla = hotv == null ? 0.0 : (double) (0.3F + 0.0625F * (float) hotv.getAmplifier());
		double gem = WornEffects.heroModifier(player, 0.0);
		if (gem > vanilla) {
			for (MerchantOffer offer : ((Villager) (Object) this).getOffers()) {
				int cut = (int) Math.floor(gem * offer.getBaseCostA().getCount());
				if (hotv != null) {
					cut = Math.max(cut, 1);
				}
				if (cut > 0) {
					offer.addToSpecialPriceDiff(-cut);
				}
			}
		}
	}
}
