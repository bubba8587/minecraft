// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Extra inventory rows: a longer item list, with armor, offhand, body and saddle indices moved past it. */
@Mixin(Inventory.class)
abstract class InventoryExtraRowsMixin {
	@ModifyConstant(method = "<init>", constant = @Constant(intValue = 36))
	private int bubbas_world_tweaks$size(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "<clinit>", constant = {@Constant(intValue = 36), @Constant(intValue = 40), @Constant(intValue = 41), @Constant(intValue = 42)}, require = 7)
	private static int bubbas_world_tweaks$equipmentIndices(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "getSlotWithRemainingSpace", constant = @Constant(intValue = 40))
	private int bubbas_world_tweaks$offhand(int original) {
		return original + ExtraRows.SLOTS;
	}
}
