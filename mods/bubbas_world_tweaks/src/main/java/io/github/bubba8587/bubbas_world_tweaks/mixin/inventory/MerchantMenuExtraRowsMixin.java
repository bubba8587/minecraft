// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.world.inventory.MerchantMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Extra inventory rows: trading's shift-click and auto-fill ranges cover the extra slots. */
@Mixin(MerchantMenu.class)
abstract class MerchantMenuExtraRowsMixin {
	@ModifyConstant(method = "quickMoveStack", constant = {@Constant(intValue = 30), @Constant(intValue = 39)}, require = 2)
	private int bubbas_world_tweaks$quickMove(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = {"tryMoveItems", "moveFromInventoryToPaymentSlot"}, constant = @Constant(intValue = 39), require = 2)
	private int bubbas_world_tweaks$fill(int original) {
		return original + ExtraRows.SLOTS;
	}
}
