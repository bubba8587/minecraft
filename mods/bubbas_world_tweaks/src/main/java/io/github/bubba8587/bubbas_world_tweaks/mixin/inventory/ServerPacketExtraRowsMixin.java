// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Extra inventory rows: creative slot packets reach the extra and moved slots; book edits find the moved offhand. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerPacketExtraRowsMixin {
	@ModifyConstant(method = "handleSetCreativeModeSlot", constant = @Constant(intValue = 45))
	private int bubbas_world_tweaks$creativeSlots(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "handleEditBook", constant = @Constant(intValue = 40))
	private int bubbas_world_tweaks$bookOffhand(int original) {
		return original + ExtraRows.SLOTS;
	}
}
