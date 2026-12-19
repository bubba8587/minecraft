package io.github.bubba8587.bubbas_field_guide.client;

import java.util.List;

import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuide;
import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuideTuning;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

/** The red book on the pause menu, just left of Advancements, as the recipe book sits beside the inventory. */
public final class PauseButton {
	public static final String KEY = "gui.bubbas_field_guide.open";
	/** The recipe book button's size (vanilla's InventoryScreen). */
	public static final int WIDTH = 20;
	public static final int HEIGHT = 18;
	public static final WidgetSprites SPRITES = new WidgetSprites(BubbasFieldGuide.id("field_guide/button"),
			BubbasFieldGuide.id("field_guide/button_highlighted"));
	/** The unread-page pip drawn over the button's top-right corner. */
	public static final Identifier PIP = BubbasFieldGuide.id("field_guide/new_page");

	private PauseButton() {
	}

	static void add(PauseScreen pause) {
		List<AbstractWidget> widgets = Screens.getWidgets(pause);
		AbstractWidget advancements = widgets.stream().filter(w -> isKey(w, "gui.advancements")).findFirst().orElse(null);
		if (advancements == null) {
			return;
		}
		int x = advancements.getX() - BubbasFieldGuideTuning.BUTTON_GAP - WIDTH;
		int y = advancements.getY() + (advancements.getHeight() - HEIGHT) / 2;
		Component name = Component.translatable(KEY);
		ImageButton button = new BookButton(x, y, b -> Minecraft.getInstance().gui.setScreen(new FieldGuideScreen(pause)), name);
		button.setTooltip(Tooltip.create(name));
		widgets.add(button);
	}

	/** The book button, with the pip while a page is unread. */
	public static final class BookButton extends ImageButton {
		BookButton(int x, int y, OnPress onPress, Component name) {
			super(x, y, WIDTH, HEIGHT, SPRITES, onPress, name);
		}

		/** Whether the pip shows. */
		public boolean showsPip() {
			return NewPages.unread(Minecraft.getInstance());
		}

		@Override
		public void extractContents(GuiGraphicsExtractor graphics) {
			super.extractContents(graphics);
			if (this.showsPip()) {
				int size = BubbasFieldGuideTuning.PIP_SIZE;
				int overhang = BubbasFieldGuideTuning.PIP_OVERHANG;
				graphics.blitSprite(GuiPipeline.TEXTURED, PIP, this.getRight() - size + overhang, this.getY() - overhang, size, size);
			}
		}
	}

	private static boolean isKey(AbstractWidget widget, String key) {
		return widget.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key);
	}
}
