// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.world.inventory.LoomMenu;

/** Extra inventory rows: LoomMenu's shift-click ranges past the player inventory move by the extra slots. */
@Mixin(LoomMenu.class)
abstract class LoomMenuExtraRowsMixin {
	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 31))
	private int bubbas_world_tweaks$shift31(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 40))
	private int bubbas_world_tweaks$shift40(int original) {
		return original + ExtraRows.SLOTS;
	}
}
