// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.TotemOfUnendingItem;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A dropped Totem of Unending (or a box or bundle holding one) that anything would destroy, or that is about to despawn: the totem goes back to its pedestal. */
@Mixin(ItemEntity.class)
abstract class ItemEntityUnendingHomeMixin {
	@Shadow
	private int age;

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void bta$unendingGoesHome(CallbackInfo ci) {
		ItemEntity self = (ItemEntity) (Object) this;
		// A display-only copy (vanilla's /give makes one, never picked up) isn't the totem
		if (this.age < TotemOfUnendingItem.DROPPED_LIFETIME - 1 || self.level().isClientSide()
				|| ((ItemEntityAccessor) self).bta$pickupDelay() == Short.MAX_VALUE) {
			return;
		}
		if (TotemOfUnendingItem.returnHome(self)) {
			ci.cancel();
		}
	}

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void bta$unendingIsNeverDestroyed(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float damage,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
		ItemEntity self = (ItemEntity) (Object) this;
		// Only damage that would really destroy it: vanilla's own refusals first
		if (!(self.getItem().is(ModItems.TOTEM_OF_UNENDING) || TotemOfUnendingItem.holdsInside(self.getItem())) || self.isRemoved() || self.isInvulnerable()
				&& !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.isCreativePlayer()
				|| !level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING) && source.getEntity() instanceof net.minecraft.world.entity.Mob) {
			return;
		}
		if (TotemOfUnendingItem.returnHome(self)) {
			cir.setReturnValue(false);
		}
	}
}
