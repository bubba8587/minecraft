// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Extra inventory rows: Fabric's transfer API offers into the extra slots and finds the moved offhand. */
@Mixin(targets = "net.fabricmc.fabric.impl.transfer.item.PlayerInventoryStorageImpl")
abstract class FabricPlayerStorageExtraRowsMixin {
	@ModifyConstant(method = "offer", constant = @Constant(intValue = 36))
	private int bubbas_world_tweaks$size(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "getHandSlot", constant = @Constant(intValue = 40))
	private int bubbas_world_tweaks$offhand(int original) {
		return original + ExtraRows.SLOTS;
	}
}
