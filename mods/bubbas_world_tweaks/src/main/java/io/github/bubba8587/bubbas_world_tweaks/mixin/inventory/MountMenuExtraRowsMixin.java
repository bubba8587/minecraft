// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.world.inventory.AbstractMountInventoryMenu;

/** Extra inventory rows: AbstractMountInventoryMenu's shift-click ranges past the player inventory move by the extra slots. */
@Mixin(AbstractMountInventoryMenu.class)
abstract class MountMenuExtraRowsMixin {
	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 27))
	private int bubbas_world_tweaks$shift27(int original) {
		return original + ExtraRows.SLOTS;
	}
}
