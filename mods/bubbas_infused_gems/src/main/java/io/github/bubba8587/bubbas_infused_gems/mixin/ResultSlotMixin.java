// dte:C4
package io.github.bubba8587.bubbas_infused_gems.mixin;

import io.github.bubba8587.bubbas_infused_gems.station.Sockets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crafting grid: gems in consumed gear that the result doesn't carry go back to the player. */
@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
	@Shadow
	@Final
	private CraftingContainer craftSlots;

	@Inject(method = "onTake", at = @At("HEAD"))
	private void bubbas$returnGems(Player player, ItemStack carried, CallbackInfo ci) {
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}
		CraftingInput input = this.craftSlots.asCraftInput();
		level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
				.ifPresent(recipe -> Sockets.give(player, Sockets.leftOver(input.items(), recipe.value().assemble(input))));
	}
}
