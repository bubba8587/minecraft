// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.world.inventory.EnchantmentMenu;

/** Extra inventory rows: EnchantmentMenu's shift-click ranges past the player inventory move by the extra slots. */
@Mixin(EnchantmentMenu.class)
abstract class EnchantmentMenuExtraRowsMixin {
	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 38))
	private int bubbas_world_tweaks$shift38(int original) {
		return original + ExtraRows.SLOTS;
	}
}
