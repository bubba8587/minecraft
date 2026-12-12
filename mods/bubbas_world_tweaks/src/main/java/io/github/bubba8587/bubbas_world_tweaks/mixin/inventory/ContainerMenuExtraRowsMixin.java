// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Extra inventory rows: every menu that shows the player inventory adds the extra rows, and the offhand swap key finds the moved offhand. */
@Mixin(AbstractContainerMenu.class)
abstract class ContainerMenuExtraRowsMixin {
	@ModifyConstant(method = "addInventoryExtendedSlots", constant = @Constant(intValue = 3))
	private int bubbas_world_tweaks$rows(int original) {
		return original + ExtraRows.ROWS;
	}

	@ModifyConstant(method = "addStandardInventorySlots", constant = @Constant(intValue = 58))
	private int bubbas_world_tweaks$hotbarTop(int original) {
		return original + ExtraRows.PIXELS;
	}

	@ModifyConstant(method = "doClick", constant = @Constant(intValue = 40))
	private int bubbas_world_tweaks$offhandSwap(int original) {
		return original + ExtraRows.SLOTS;
	}
}
