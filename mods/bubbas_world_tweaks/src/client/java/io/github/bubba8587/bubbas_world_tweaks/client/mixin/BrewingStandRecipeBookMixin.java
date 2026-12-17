// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.client.mixin;

import io.github.bubba8587.bubbas_world_tweaks.client.brewing.BrewingBookClient;
import io.github.bubba8587.bubbas_world_tweaks.client.brewing.BrewingBookPanel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BrewingStandMenu;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds a vanilla-style recipe book toggle button and side panel to BrewingStandScreen. */
@Mixin(BrewingStandScreen.class)
abstract class BrewingStandRecipeBookMixin extends AbstractContainerScreen<BrewingStandMenu> {
	@Unique
	private @Nullable BrewingBookPanel bwt$bookPanel;
	@Unique
	private @Nullable ImageButton bwt$bookButton;

	protected BrewingStandRecipeBookMixin(BrewingStandMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void bwt$initBrewingBook(CallbackInfo ci) {
		this.bwt$updateLayout();
		BrewingStandScreen self = (BrewingStandScreen) (Object) this;
		this.bwt$bookPanel = new BrewingBookPanel(self, this.font, this.leftPos - BrewingBookPanel.WIDTH - 4, this.topPos);
		this.bwt$bookPanel.reposition(this.leftPos - BrewingBookPanel.WIDTH - 4, this.topPos);
		this.addRenderableWidget(this.bwt$bookPanel.searchBox());
		this.bwt$bookButton = new ImageButton(this.leftPos + 135, this.topPos + 35, 20, 18,
				RecipeBookComponent.RECIPE_BUTTON_SPRITES, button -> {
			BrewingBookClient.toggleOpen();
			this.bwt$updateLayout();
			if (this.bwt$bookButton != null) {
				this.bwt$bookButton.setPosition(this.leftPos + 135, this.topPos + 35);
			}
			if (this.bwt$bookPanel != null) {
				this.bwt$bookPanel.reposition(this.leftPos - BrewingBookPanel.WIDTH - 4, this.topPos);
			}
		});
		this.addRenderableWidget(this.bwt$bookButton);
	}

	@Unique
	private void bwt$updateLayout() {
		int centered = (this.width - this.imageWidth) / 2;
		this.leftPos = (BrewingBookClient.isOpen() && this.width >= 379) ? centered + 77 : centered;
		this.updateScreenPositions();
	}

	@org.spongepowered.asm.mixin.injection.ModifyVariable(method = "extractBackground", at = @At("STORE"), ordinal = 0)
	private int bwt$useLeftPos(int original) {
		return this.leftPos;
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void bwt$renderBrewingBook(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (this.bwt$bookPanel != null) {
			this.bwt$bookPanel.render(graphics, graphics.mouseX(), graphics.mouseY());
			this.bwt$bookPanel.renderGhost(graphics, this.leftPos, this.topPos);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		if (this.bwt$bookPanel != null) {
			this.bwt$bookPanel.renderTooltip(graphics, graphics.mouseX(), graphics.mouseY());
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.bwt$bookPanel != null && this.bwt$bookPanel.mouseClicked(event)) {
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.bwt$bookPanel != null && this.bwt$bookPanel.keyPressed(event)) {
			return true;
		}
		return super.keyPressed(event);
	}
}
