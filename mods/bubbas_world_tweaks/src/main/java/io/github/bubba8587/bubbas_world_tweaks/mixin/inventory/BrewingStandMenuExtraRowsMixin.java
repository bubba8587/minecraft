// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.world.inventory.BrewingStandMenu;

/** Extra inventory rows: BrewingStandMenu's shift-click ranges past the player inventory move by the extra slots. */
@Mixin(BrewingStandMenu.class)
abstract class BrewingStandMenuExtraRowsMixin {
	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 32))
	private int bubbas_world_tweaks$shift32(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = 41))
	private int bubbas_world_tweaks$shift41(int original) {
		return original + ExtraRows.SLOTS;
	}
}
