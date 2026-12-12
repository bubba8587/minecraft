// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.mixin.inventory;

import io.github.bubba8587.bubbas_world_tweaks.client.inventory.ExtraRowsDraw;
import io.github.bubba8587.bubbas_world_tweaks.client.inventory.ExtraRowsScreen;
import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extra inventory rows: screens showing the player inventory grow by the extra rows; the label stays above the rows. */
@Mixin(AbstractContainerScreen.class)
abstract class ContainerScreenExtraRowsMixin implements ExtraRowsScreen {
	@Shadow @Final @Mutable protected int imageHeight;
	@Shadow @Final protected int imageWidth;
	@Shadow protected int inventoryLabelY;
	@Shadow protected int leftPos;
	@Shadow protected int topPos;
	@Unique private int bubbas_world_tweaks$rowsTop = -1;
	@Unique private int bubbas_world_tweaks$vanillaHeight;
	@Unique private boolean bubbas_world_tweaks$labelMoved;

	@Inject(method = "<init>(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/network/chat/Component;II)V", at = @At("RETURN"))
	private void bubbas_world_tweaks$grow(AbstractContainerMenu menu, Inventory inventory, Component title, int width, int height, CallbackInfo ci) {
		int rowY = ExtraRowsDraw.firstRowY(menu);
		if (rowY >= 0 && !((Object) this instanceof CreativeModeInventoryScreen)) {
			this.bubbas_world_tweaks$rowsTop = rowY - 1;
			this.bubbas_world_tweaks$vanillaHeight = height;
			this.imageHeight = height + ExtraRows.PIXELS;
			this.inventoryLabelY += ExtraRows.PIXELS;
		}
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void bubbas_world_tweaks$label(CallbackInfo ci) {
		if (this.bubbas_world_tweaks$rowsTop >= 0 && !this.bubbas_world_tweaks$labelMoved && !((Object) this instanceof CreativeModeInventoryScreen)) {
			this.bubbas_world_tweaks$labelMoved = true;
			this.inventoryLabelY -= ExtraRows.PIXELS;
		}
	}

	@ModifyConstant(method = "checkHotbarSwap", constant = @Constant(intValue = 40))
	private int bubbas_world_tweaks$offhandSwap(int original) {
		return original + ExtraRows.SLOTS;
	}

	@Override
	public int bubbas_world_tweaks$rowsTop() {
		return this.bubbas_world_tweaks$rowsTop;
	}

	@Override
	public int bubbas_world_tweaks$vanillaHeight() {
		return this.bubbas_world_tweaks$vanillaHeight;
	}

	@Override
	public int bubbas_world_tweaks$left() {
		return this.leftPos;
	}

	@Override
	public int bubbas_world_tweaks$top() {
		return this.topPos;
	}

	@Override
	public int bubbas_world_tweaks$width() {
		return this.imageWidth;
	}

	@Override
	public void bubbas_world_tweaks$setExtraRows(int rowsTop, int vanillaHeight) {
		this.bubbas_world_tweaks$rowsTop = rowsTop;
		this.bubbas_world_tweaks$vanillaHeight = vanillaHeight;
		this.imageHeight = vanillaHeight + (rowsTop >= 0 ? ExtraRows.PIXELS : 0);
	}
}
