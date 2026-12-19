// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A hopper can't push into a shulker box what its own slots refuse (an item that can't fit inside container items). */
@Mixin(ShulkerBoxBlockEntity.class)
abstract class ShulkerBoxContainerItemsMixin {
	@Inject(method = "canPlaceItemThroughFace", at = @At("RETURN"), cancellable = true)
	private void bta$sameRuleAsItsSlots(int slot, ItemStack stack, @Nullable Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && !stack.getItem().canFitInsideContainerItems()) {
			cir.setReturnValue(false);
		}
	}
}
