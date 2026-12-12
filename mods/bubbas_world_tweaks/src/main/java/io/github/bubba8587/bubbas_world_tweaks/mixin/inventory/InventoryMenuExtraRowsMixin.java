// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Extra inventory rows: the player menu's hotbar, offhand and armor slot numbers move past the extra slots. */
@Mixin(InventoryMenu.class)
abstract class InventoryMenuExtraRowsMixin {
	@ModifyConstant(method = {"isHotbarSlot", "quickMoveStack"}, constant = {@Constant(intValue = 36), @Constant(intValue = 45), @Constant(intValue = 46)}, require = 3)
	private static int bubbas_world_tweaks$menuSlots(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "<init>", constant = {@Constant(intValue = 39), @Constant(intValue = 40)}, require = 2)
	private int bubbas_world_tweaks$equipmentIndices(int original) {
		return original + ExtraRows.SLOTS;
	}
}
