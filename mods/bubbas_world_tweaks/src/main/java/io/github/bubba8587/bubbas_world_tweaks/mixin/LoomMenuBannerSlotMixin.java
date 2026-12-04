// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Allows Wool and Vines into the Loom's top-left input slot to weave Rope and Swinging Vines. */
@Mixin(targets = "net.minecraft.world.inventory.LoomMenu$3")
abstract class LoomMenuBannerSlotMixin {
	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$allowRopeMaterials(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (stack.is(ItemTags.WOOL) || stack.is(Items.VINE)) {
			cir.setReturnValue(true);
		}
	}
}
