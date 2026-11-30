// dte:C4
package io.github.bubba8587.bubbas_infused_gems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_infused_gems.station.Sockets;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.CrafterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Crafter: gems in consumed gear that the result doesn't carry come out with the remaining items. */
@Mixin(CrafterBlock.class)
public abstract class CrafterBlockMixin {
	@WrapOperation(method = "dispenseFrom", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/crafting/CraftingRecipe;getRemainingItems(Lnet/minecraft/world/item/crafting/CraftingInput;)Lnet/minecraft/core/NonNullList;"))
	private NonNullList<ItemStack> bubbas$gemsComeOut(CraftingRecipe recipe, CraftingInput input, Operation<NonNullList<ItemStack>> original) {
		NonNullList<ItemStack> remaining = original.call(recipe, input);
		var gems = Sockets.leftOver(input.items(), recipe.assemble(input));
		if (gems.isEmpty()) {
			return remaining;
		}
		NonNullList<ItemStack> out = NonNullList.create();
		out.addAll(remaining);
		out.addAll(gems);
		return out;
	}
}
