// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.world.inventory.CartographyTableMenu;

/** Extra inventory rows: CartographyTableMenu's shift-click ranges past the player inventory move by the extra slots. */
@Mixin(CartographyTableMenu.class)
abstract class CartographyTableMenuExtraRowsMixin {
	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 30))
	private int bubbas_world_tweaks$shift30(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 39))
	private int bubbas_world_tweaks$shift39(int original) {
		return original + ExtraRows.SLOTS;
	}
}
