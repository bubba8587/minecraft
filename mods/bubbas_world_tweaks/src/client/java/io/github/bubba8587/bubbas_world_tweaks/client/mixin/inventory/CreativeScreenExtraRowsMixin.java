// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.client.inventory.ExtraRowsScreen;
import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extra inventory rows: the creative Inventory tab grows downward by the extra rows; item tabs stay vanilla. */
@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeScreenExtraRowsMixin {
	/** Vanilla creative image height and the top of its first inventory slot frame. */
	@Unique private static final int HEIGHT = 136;
	@Unique private static final int ROWS_TOP = 53;

	@Shadow private @Nullable TabNavigationBar tabBarBottom;

	@Inject(method = "init", at = @At("HEAD"))
	private void bubbas_world_tweaks$reset(CallbackInfo ci) {
		((ExtraRowsScreen) this).bubbas_world_tweaks$setExtraRows(-1, HEIGHT);
	}

	@Inject(method = "showTab", at = @At("HEAD"))
	private void bubbas_world_tweaks$resize(CreativeModeTab tab, CallbackInfo ci) {
		ExtraRowsScreen s = (ExtraRowsScreen) this;
		s.bubbas_world_tweaks$setExtraRows(tab.getType() == CreativeModeTab.Type.INVENTORY ? ROWS_TOP : -1, HEIGHT);
		if (this.tabBarBottom != null) {
			int height = HEIGHT + (s.bubbas_world_tweaks$rowsTop() >= 0 ? ExtraRows.PIXELS : 0);
			this.tabBarBottom.setY(s.bubbas_world_tweaks$top() + height - 4);
			this.tabBarBottom.arrangeElements(s.bubbas_world_tweaks$width());
		}
	}

	@ModifyConstant(method = "showTab", constant = {@Constant(intValue = 36), @Constant(intValue = 45)}, require = 2)
	private int bubbas_world_tweaks$slotIndices(int original) {
		return original + ExtraRows.SLOTS;
	}

	@ModifyConstant(method = "showTab", constant = @Constant(intValue = 112), require = 2)
	private int bubbas_world_tweaks$hotbarY(int original) {
		return original + ExtraRows.PIXELS;
	}

	@ModifyConstant(method = "handleHotbarLoadOrSave", constant = @Constant(intValue = 36))
	private static int bubbas_world_tweaks$hotbarLoad(int original) {
		return original + ExtraRows.SLOTS;
	}
}
