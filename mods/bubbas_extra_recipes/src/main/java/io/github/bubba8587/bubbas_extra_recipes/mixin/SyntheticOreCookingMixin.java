// dte:C3
package io.github.bubba8587.bubbas_extra_recipes.mixin;

import io.github.bubba8587.bubbas_extra_recipes.blockstate.SyntheticOre;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Synthetic Diamond Ore must be placed and mined, never re-smelted for a guaranteed diamond. */
@Mixin(SingleItemRecipe.class)
abstract class SyntheticOreCookingMixin {
	@Inject(method = "matches(Lnet/minecraft/world/item/crafting/SingleRecipeInput;Lnet/minecraft/world/level/Level;)Z", at = @At("HEAD"), cancellable = true)
	private void bubbas$rejectSyntheticCooking(SingleRecipeInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof AbstractCookingRecipe && SyntheticOre.isSyntheticItem(input.item())) {
			cir.setReturnValue(false);
		}
	}
}
