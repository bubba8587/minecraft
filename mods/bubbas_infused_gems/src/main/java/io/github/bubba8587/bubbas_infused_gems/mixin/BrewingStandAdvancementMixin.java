// dte:A3
package io.github.bubba8587.bubbas_infused_gems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.bubba8587.bubbas_infused_gems.advancement.GemAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A finished brew: inverted gems and Nether Star Infused Gems for the advancements. */
@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandAdvancementMixin {
	@WrapOperation(method = "doBrew", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/crafting/BrewingRecipe;assemble(Lnet/minecraft/world/item/crafting/BrewingInput;)Lnet/minecraft/world/item/ItemStack;"))
	private static ItemStack bubbas$brewed(BrewingRecipe recipe, BrewingInput input, Operation<ItemStack> original,
			@Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
		ItemStack result = original.call(recipe, input);
		GemAdvancements.brewed(level, pos, recipe, input, result);
		return result;
	}
}
