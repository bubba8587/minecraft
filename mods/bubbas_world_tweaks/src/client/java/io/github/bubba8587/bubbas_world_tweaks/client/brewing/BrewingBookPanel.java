// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.client.brewing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Vanilla-styled Brewing Stand recipe book panel: tabs, search, brewable filter, pagination, click-to-fill, and ghost preview. */
public final class BrewingBookPanel {
	public static final int WIDTH = 147;
	public static final int HEIGHT = 166;
	private static final int COLS = 5;
	private static final int ROWS = 4;
	private static final int PER_PAGE = COLS * ROWS;

	private static final Identifier BOOK_TEXTURE = Identifier.withDefaultNamespace("textures/gui/recipe_book.png");
	private static final Identifier TAB_SPRITE = Identifier.withDefaultNamespace("recipe_book/tab");
	private static final Identifier TAB_SELECTED_SPRITE = Identifier.withDefaultNamespace("recipe_book/tab_selected");
	private static final Identifier SLOT_CRAFTABLE = Identifier.withDefaultNamespace("recipe_book/slot_craftable");
	private static final Identifier SLOT_UNCRAFTABLE = Identifier.withDefaultNamespace("recipe_book/slot_uncraftable");
	private static final Identifier FILTER_ENABLED = Identifier.withDefaultNamespace("recipe_book/filter_enabled");
	private static final Identifier FILTER_ENABLED_HL = Identifier.withDefaultNamespace("recipe_book/filter_enabled_highlighted");
	private static final Identifier FILTER_DISABLED = Identifier.withDefaultNamespace("recipe_book/filter_disabled");
	private static final Identifier FILTER_DISABLED_HL = Identifier.withDefaultNamespace("recipe_book/filter_disabled_highlighted");
	private static final Identifier PAGE_BACK = Identifier.withDefaultNamespace("recipe_book/page_backward");
	private static final Identifier PAGE_BACK_HL = Identifier.withDefaultNamespace("recipe_book/page_backward_highlighted");
	private static final Identifier PAGE_FWD = Identifier.withDefaultNamespace("recipe_book/page_forward");
	private static final Identifier PAGE_FWD_HL = Identifier.withDefaultNamespace("recipe_book/page_forward_highlighted");

	private static final ItemStack[] TAB_ICONS = {
			new ItemStack(Items.COMPASS),
			new ItemStack(Items.POTION),
			new ItemStack(Items.BLAZE_POWDER)
	};
	private static final Component[] TAB_NAMES = {
			Component.literal("All Brewing"),
			Component.literal("Potions"),
			Component.literal("Gems & Modded")
	};

	private final BrewingStandScreen screen;
	private final Minecraft mc;
	private final EditBox searchBox;
	private int x;
	private int y;
	private int page;
	private List<BrewingBook.Entry> filtered = List.of();
	private BrewingBook.@Nullable Entry selected;
	private BrewingBook.@Nullable Entry hovered;
	private @Nullable List<Component> hoveredTooltip;

	public BrewingBookPanel(BrewingStandScreen screen, Font font, int x, int y) {
		this.screen = screen;
		this.mc = Minecraft.getInstance();
		this.x = x;
		this.y = y;
		this.searchBox = new EditBox(font, x + 25, y + 13, 81, 12, Component.translatable("itemGroup.search"));
		this.searchBox.setMaxLength(40);
		this.searchBox.setBordered(false);
		this.searchBox.setTextColor(0xFFFFFFFF);
		this.searchBox.setHint(Component.translatable("gui.recipebook.search_hint").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY));
		this.searchBox.setResponder(text -> {
			this.page = 0;
			this.refresh();
		});
		this.refresh();
	}

	public EditBox searchBox() {
		return this.searchBox;
	}

	public void reposition(int x, int y) {
		this.x = x;
		this.y = y;
		this.searchBox.setPosition(x + 25, y + 13);
		this.searchBox.setVisible(BrewingBookClient.isOpen());
		if (!BrewingBookClient.isOpen()) {
			this.searchBox.setFocused(false);
		}
	}

	public void refresh() {
		String query = this.searchBox.getValue().trim().toLowerCase(Locale.ROOT);
		BrewingBookClient.Tab tab = BrewingBookClient.tab();
		boolean onlyBrewable = BrewingBookClient.isBrewableOnly();
		List<BrewingBook.Entry> next = new ArrayList<>();
		for (BrewingBook.Entry e : BrewingBookClient.entries()) {
			if (tab == BrewingBookClient.Tab.POTIONS && e.modded()) {
				continue;
			}
			if (tab == BrewingBookClient.Tab.MODDED && !e.modded()) {
				continue;
			}
			if (onlyBrewable && !this.canBrew(e)) {
				continue;
			}
			if (!query.isEmpty() && !matchesQuery(e, query)) {
				continue;
			}
			next.add(e);
		}
		this.filtered = next;
		int maxPage = Math.max(0, (this.filtered.size() - 1) / PER_PAGE);
		if (this.page > maxPage) {
			this.page = maxPage;
		}
	}

	private static boolean matchesQuery(BrewingBook.Entry e, String query) {
		return e.output().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
				|| e.input().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
				|| e.reagent().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query);
	}

	private boolean canBrew(BrewingBook.Entry e) {
		return this.hasStack(e.input()) && this.hasStack(e.reagent());
	}

	private boolean hasStack(ItemStack sample) {
		if (this.mc.player == null) {
			return false;
		}
		Inventory inv = this.mc.player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (matchesSample(inv.getItem(i), sample)) {
				return true;
			}
		}
		BrewingStandMenu menu = this.screen.getMenu();
		for (int i = 0; i < 4; i++) {
			if (matchesSample(menu.getSlot(i).getItem(), sample)) {
				return true;
			}
		}
		return false;
	}

	private static boolean matchesSample(ItemStack candidate, ItemStack sample) {
		if (candidate.isEmpty() || !candidate.is(sample.getItem())) {
			return false;
		}
		if (sample.has(net.minecraft.core.component.DataComponents.POTION_CONTENTS)) {
			return ItemStack.isSameItemSameComponents(candidate, sample);
		}
		return true;
	}

	public void render(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		this.hovered = null;
		this.hoveredTooltip = null;
		if (!BrewingBookClient.isOpen()) {
			return;
		}
		this.refresh();
		Font font = this.mc.font;

		// Left-edge tabs (All, Potions, Gems & Modded).
		BrewingBookClient.Tab[] tabs = BrewingBookClient.Tab.values();
		for (int i = 0; i < tabs.length; i++) {
			boolean active = tabs[i] == BrewingBookClient.tab();
			int tx = this.x - 30 + (active ? -2 : 0);
			int ty = this.y + 3 + i * 27;
			g.blitSprite(GuiPipeline.TEXTURED, active ? TAB_SELECTED_SPRITE : TAB_SPRITE, tx, ty, 35, 27);
			g.item(TAB_ICONS[i], tx + 9, ty + 5);
			if (inRect(mouseX, mouseY, tx, ty, 35, 27)) {
				this.hoveredTooltip = List.of(TAB_NAMES[i]);
			}
		}

		// Main vanilla recipe book background (147 x 166).
		g.blit(GuiPipeline.TEXTURED, BOOK_TEXTURE, this.x, this.y, 1.0F, 1.0F, WIDTH, HEIGHT, 256, 256);

		// Brewable-only filter button.
		int fx = this.x + 110;
		int fy = this.y + 12;
		boolean fHover = inRect(mouseX, mouseY, fx, fy, 26, 16);
		boolean fOn = BrewingBookClient.isBrewableOnly();
		Identifier fSprite = fOn ? (fHover ? FILTER_ENABLED_HL : FILTER_ENABLED) : (fHover ? FILTER_DISABLED_HL : FILTER_DISABLED);
		g.blitSprite(GuiPipeline.TEXTURED, fSprite, fx, fy, 26, 16);
		if (fHover) {
			this.hoveredTooltip = List.of(Component.literal(fOn ? "Showing Brewable" : "Showing All"));
		}

		// 5x4 recipe grid.
		int start = this.page * PER_PAGE;
		int end = Math.min(this.filtered.size(), start + PER_PAGE);
		for (int idx = start; idx < end; idx++) {
			int rel = idx - start;
			int col = rel % COLS;
			int row = rel / COLS;
			int sx = this.x + 11 + col * 25;
			int sy = this.y + 31 + row * 25;
			BrewingBook.Entry entry = this.filtered.get(idx);
			boolean brewable = this.canBrew(entry);
			g.blitSprite(GuiPipeline.TEXTURED, brewable ? SLOT_CRAFTABLE : SLOT_UNCRAFTABLE, sx, sy, 25, 25);
			g.item(entry.output(), sx + 4, sy + 4);
			if (inRect(mouseX, mouseY, sx, sy, 25, 25)) {
				this.hovered = entry;
				List<Component> lines = new ArrayList<>();
				lines.add(entry.output().getHoverName());
				lines.add(Component.literal(entry.input().getHoverName().getString() + " + " + entry.reagent().getHoverName().getString())
						.withStyle(ChatFormatting.GRAY));
				lines.add(Component.literal(brewable ? "Click to fill (Shift for 3)" : "Click to preview")
						.withStyle(brewable ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
				this.hoveredTooltip = lines;
			}
		}

		// Pagination bar.
		int totalPages = Math.max(1, (this.filtered.size() + PER_PAGE - 1) / PER_PAGE);
		if (totalPages > 1) {
			String label = (this.page + 1) + "/" + totalPages;
			int lw = font.width(label);
			g.text(font, label, this.x + 73 - lw / 2, this.y + 141, 0xFFFFFFFF, true);
			if (this.page > 0) {
				boolean bHover = inRect(mouseX, mouseY, this.x + 38, this.y + 137, 12, 17);
				g.blitSprite(GuiPipeline.TEXTURED, bHover ? PAGE_BACK_HL : PAGE_BACK, this.x + 38, this.y + 137, 12, 17);
			}
			if (this.page < totalPages - 1) {
				boolean nHover = inRect(mouseX, mouseY, this.x + 93, this.y + 137, 12, 17);
				g.blitSprite(GuiPipeline.TEXTURED, nHover ? PAGE_FWD_HL : PAGE_FWD, this.x + 93, this.y + 137, 12, 17);
			}
		}
	}

	/** Draws a soft ghost preview of the selected recipe's reagent and input in empty Brewing Stand slots. */
	public void renderGhost(GuiGraphicsExtractor g, int leftPos, int topPos) {
		if (!BrewingBookClient.isOpen() || this.selected == null) {
			return;
		}
		BrewingStandMenu menu = this.screen.getMenu();
		// Reagent slot (index 3) is at (79, 17).
		if (menu.getSlot(3).getItem().isEmpty()) {
			int rx = leftPos + 79;
			int ry = topPos + 17;
			g.fill(rx, ry, rx + 16, ry + 16, this.hasStack(this.selected.reagent()) ? 0x4433CC55 : 0x44CC3333);
			g.item(this.selected.reagent(), rx, ry);
		}
		// Bottle slot 0 is at (56, 51).
		if (menu.getSlot(0).getItem().isEmpty()) {
			int bx = leftPos + 56;
			int by = topPos + 51;
			g.fill(bx, by, bx + 16, by + 16, this.hasStack(this.selected.input()) ? 0x4433CC55 : 0x44CC3333);
			g.item(this.selected.input(), bx, by);
		}
	}

	public void renderTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		if (BrewingBookClient.isOpen() && this.hoveredTooltip != null && !this.hoveredTooltip.isEmpty()) {
			g.setComponentTooltipForNextFrame(this.mc.font, this.hoveredTooltip, mouseX, mouseY);
		}
	}

	public boolean mouseClicked(MouseButtonEvent event) {
		if (!BrewingBookClient.isOpen() || !event.isLeftMouse()) {
			return false;
		}
		double mx = event.x();
		double my = event.y();

		// Tabs.
		BrewingBookClient.Tab[] tabs = BrewingBookClient.Tab.values();
		for (int i = 0; i < tabs.length; i++) {
			int tx = this.x - 30;
			int ty = this.y + 3 + i * 27;
			if (inRect(mx, my, tx, ty, 35, 27)) {
				BrewingBookClient.setTab(tabs[i]);
				this.page = 0;
				this.refresh();
				return true;
			}
		}

		// Filter button.
		if (inRect(mx, my, this.x + 110, this.y + 12, 26, 16)) {
			BrewingBookClient.toggleBrewableOnly();
			this.page = 0;
			this.refresh();
			return true;
		}

		// Pagination arrows.
		int totalPages = Math.max(1, (this.filtered.size() + PER_PAGE - 1) / PER_PAGE);
		if (this.page > 0 && inRect(mx, my, this.x + 38, this.y + 137, 12, 17)) {
			this.page--;
			return true;
		}
		if (this.page < totalPages - 1 && inRect(mx, my, this.x + 93, this.y + 137, 12, 17)) {
			this.page++;
			return true;
		}

		// Recipe grid click -> preview + request server auto-fill.
		int start = this.page * PER_PAGE;
		int end = Math.min(this.filtered.size(), start + PER_PAGE);
		for (int idx = start; idx < end; idx++) {
			int rel = idx - start;
			int col = rel % COLS;
			int row = rel / COLS;
			int sx = this.x + 11 + col * 25;
			int sy = this.y + 31 + row * 25;
			if (inRect(mx, my, sx, sy, 25, 25)) {
				BrewingBook.Entry entry = this.filtered.get(idx);
				this.selected = entry;
				boolean shift = event.hasShiftDown();
				ClientPlayNetworking.send(new BrewingBook.FillPayload(entry.recipeId(), shift));
				return true;
			}
		}

		return inRect(mx, my, this.x, this.y, WIDTH, HEIGHT);
	}

	public boolean keyPressed(KeyEvent event) {
		if (BrewingBookClient.isOpen() && this.searchBox.isFocused()) {
			if (event.isEscape()) {
				this.searchBox.setFocused(false);
				return true;
			}
			this.searchBox.keyPressed(event);
			return true;
		}
		return false;
	}

	private static boolean inRect(double mx, double my, int rx, int ry, int rw, int rh) {
		return mx >= rx && mx < rx + rw && my >= ry && my < ry + rh;
	}
}
