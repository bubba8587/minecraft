// dte:C4
package io.github.bubba8587.bubbas_infused_gems.mixin;

import io.github.bubba8587.bubbas_infused_gems.station.Sockets;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Anvil: an item used up on another gives its gems back, as the grindstone does. */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
	@Shadow
	private int repairItemCountCost;
	@Shadow
	private boolean onlyRenaming;

	protected AnvilMenuMixin(@Nullable MenuType<?> type, int containerId, net.minecraft.world.entity.player.Inventory inventory,
			ContainerLevelAccess access, ItemCombinerMenuSlotDefinition slots) {
		super(type, containerId, inventory, access, slots);
	}

	@Inject(method = "onTake", at = @At("HEAD"))
	private void bubbas$returnGems(Player player, ItemStack carried, CallbackInfo ci) {
		if (!player.level().isClientSide() && this.repairItemCountCost == 0 && !this.onlyRenaming) {
			Sockets.give(player, Sockets.gemItems(this.inputSlots.getItem(1)));
		}
	}
}
