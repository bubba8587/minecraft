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

/** A dropped Totem of Unending that anything would destroy (lava, fire, cactus, an explosion), or that is about to despawn, goes back to its pedestal instead. */
@Mixin(ItemEntity.class)
abstract class ItemEntityUnendingHomeMixin {
	@Shadow
	private int age;

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void bta$unendingGoesHome(CallbackInfo ci) {
		ItemEntity self = (ItemEntity) (Object) this;
		if (self.level().isClientSide() || !self.getItem().is(ModItems.TOTEM_OF_UNENDING)) {
			return;
		}
		if (this.age >= TotemOfUnendingItem.DROPPED_LIFETIME - 1 && TotemOfUnendingItem.returnHome(self)) {
			ci.cancel();
		}
	}

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void bta$unendingIsNeverDestroyed(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float damage,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
		ItemEntity self = (ItemEntity) (Object) this;
		if (self.getItem().is(ModItems.TOTEM_OF_UNENDING) && TotemOfUnendingItem.returnHome(self)) {
			cir.setReturnValue(false);
		}
	}
}
