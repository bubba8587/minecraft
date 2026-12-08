// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.trade.WanderiteTrades;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wanderite trades: a wandering trader's first offers get its Wanderite trade set on top, whoever filled the rest. */
@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {
	@Shadow
	protected @Nullable MerchantOffers offers;

	@Shadow
	protected abstract void addOffersFromTradeSet(ServerLevel level, MerchantOffers offers, ResourceKey<TradeSet> resourceKey);

	@Inject(method = "getOffers", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/npc/villager/AbstractVillager;updateTrades(Lnet/minecraft/server/level/ServerLevel;)V", shift = At.Shift.AFTER))
	private void bubbas$wanderiteTrades(CallbackInfoReturnable<MerchantOffers> cir) {
		Entity self = (Entity) (Object) this;
		if (self instanceof WanderingTrader && this.offers != null && self.level() instanceof ServerLevel level) {
			this.addOffersFromTradeSet(level, this.offers, WanderiteTrades.setFor(self.getType()));
		}
	}
}
