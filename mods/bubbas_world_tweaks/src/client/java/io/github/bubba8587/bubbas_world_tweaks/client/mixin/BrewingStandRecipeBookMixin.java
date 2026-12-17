// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.client.mixin;

import io.github.bubba8587.bubbas_world_tweaks.client.brewing.BrewingBookClient;
import io.github.bubba8587.bubbas_world_tweaks.client.brewing.BrewingBookPanel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.input.CharacterEvent;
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
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Brewing Stand screen: the recipe book toggle and panel, laid out and drawn as vanilla's AbstractRecipeBookScreen does. */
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
		BrewingBookPanel panel = new BrewingBookPanel((BrewingStandScreen) (Object) this, this.font);
		if (this.bwt$bookPanel != null) {
			// Search kept across a resize.
			panel.searchBox().setValue(this.bwt$bookPanel.searchBox().getValue());
		}
		this.bwt$bookPanel = panel;
		BrewingBookClient.setPanel(panel);
		this.bwt$bookButton = new ImageButton(0, 0, 20, 18, RecipeBookComponent.RECIPE_BUTTON_SPRITES, button -> {
			BrewingBookClient.toggleOpen();
			this.bwt$layout();
			panel.tick();
		});
		this.addRenderableWidget(this.bwt$bookButton);
		this.bwt$layout();
		panel.tick();
	}

	/** Vanilla's recipe book layout: beside the stand on a wide screen, over it on a narrow one. */
	@Unique
	private void bwt$layout() {
		boolean open = BrewingBookClient.isOpen();
		boolean narrow = this.width < BrewingBookPanel.NARROW_WIDTH;
		this.leftPos = open && !narrow ? 177 + (this.width - this.imageWidth - 200) / 2 : (this.width - this.imageWidth) / 2;
		this.updateScreenPositions();
		if (this.bwt$bookButton != null) {
			this.bwt$bookButton.setPosition(this.leftPos + 135, this.topPos + 35);
		}
		if (this.bwt$bookPanel != null) {
			int bookX = (this.width - BrewingBookPanel.WIDTH) / 2 - (narrow ? 0 : 86);
			this.bwt$bookPanel.layout(bookX, (this.height - BrewingBookPanel.HEIGHT) / 2, narrow);
		}
	}

	@ModifyVariable(method = "extractBackground", at = @At("STORE"), ordinal = 0)
	private int bwt$useLeftPos(int original) {
		return this.leftPos;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		BrewingBookPanel panel = this.bwt$bookPanel;
		if (panel == null || !BrewingBookClient.isOpen()) {
			super.extractRenderState(graphics);
			return;
		}
		if (!panel.isOverlay()) {
			this.extractContents(graphics);
			panel.renderGhost(graphics, this.leftPos, this.topPos);
		}
		graphics.nextStratum();
		panel.render(graphics, graphics.mouseX(), graphics.mouseY());
		graphics.nextStratum();
		this.extractCarriedItem(graphics);
		panel.renderTooltip(graphics, graphics.mouseX(), graphics.mouseY());
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (this.bwt$bookPanel != null) {
			this.bwt$bookPanel.tick();
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		BrewingBookPanel panel = this.bwt$bookPanel;
		if (panel != null && panel.mouseClicked(event, doubleClick)) {
			if (!BrewingBookClient.isOpen()) {
				this.bwt$layout();
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY) {
		return super.hasClickedOutside(mouseX, mouseY) && (this.bwt$bookPanel == null || !this.bwt$bookPanel.isMouseOver(mouseX, mouseY));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.bwt$bookPanel != null && this.bwt$bookPanel.keyPressed(event)) {
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.bwt$bookPanel != null && this.bwt$bookPanel.charTyped(event)) {
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public void removed() {
		super.removed();
		if (this.bwt$bookPanel != null) {
			this.bwt$bookPanel.onClosed();
			BrewingBookClient.clearPanel(this.bwt$bookPanel);
		}
	}
}
