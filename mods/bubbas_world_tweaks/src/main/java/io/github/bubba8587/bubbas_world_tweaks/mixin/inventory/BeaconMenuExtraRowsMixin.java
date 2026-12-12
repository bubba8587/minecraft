// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.world.inventory.BeaconMenu;

/** Extra inventory rows: BeaconMenu's shift-click ranges past the player inventory move by the extra slots. */
@Mixin(BeaconMenu.class)
abstract class BeaconMenuExtraRowsMixin {
	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 28))
	private int bubbas_world_tweaks$shift28(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 37))
	private int bubbas_world_tweaks$shift37(int original) {
		return original + ExtraRows.SLOTS;
	}
}
