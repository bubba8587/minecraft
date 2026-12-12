// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Extra inventory rows: a book held in the offhand saves to the moved offhand slot. */
@Mixin(BookEditScreen.class)
abstract class BookEditScreenExtraRowsMixin {
	@ModifyConstant(method = "saveChanges", constant = @Constant(intValue = 40))
	private int bubbas_world_tweaks$offhand(int original) {
		return original + ExtraRows.SLOTS;
	}
}
