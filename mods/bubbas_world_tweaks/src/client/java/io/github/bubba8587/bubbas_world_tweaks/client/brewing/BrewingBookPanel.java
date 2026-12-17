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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import org.jspecify.annotations.Nullable;

/** The Brewing Stand's recipe book: tabs, search, brewable filter, pages, click to fill, and vanilla's ghost slots. */
public final class BrewingBookPanel {
	public static final int WIDTH = 147;
	public static final int HEIGHT = 166;
	/** Vanilla's recipe book: below this screen width the book covers the screen instead of sitting beside it. */
	public static final int NARROW_WIDTH = 379;
	private static final int COLS = 5;
	private static final int ROWS = 4;
	private static final int PER_PAGE = COLS * ROWS;
	private static final int TAB_W = 35;
	private static final int TAB_H = 27;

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
	private static final String LANG = "gui.bubbas_world_tweaks.brewing_book.";
	private static final Component[] TAB_NAMES = {
			Component.translatable(LANG + "tab.all"),
			Component.translatable(LANG + "tab.potions"),
			Component.translatable(LANG + "tab.modded")
	};

	private final BrewingStandScreen screen;
	private final Minecraft mc;
	private final EditBox searchBox;
	private final BrewingGhost ghost = new BrewingGhost();
	private int x;
	private int y;
	private boolean narrow;
	private int page;
	private List<BrewingBook.Entry> filtered = List.of();
	private List<Boolean> brewable = List.of();
	private @Nullable List<Component> hoveredTooltip;
	private int seenVersion = -1;
	private List<ItemStack> seenInventory = List.of();
	private List<ItemStack> seenStand = List.of();

	public BrewingBookPanel(BrewingStandScreen screen, Font font) {
		this.screen = screen;
		this.mc = Minecraft.getInstance();
		this.searchBox = new EditBox(font, 0, 0, 81, 12, Component.translatable("itemGroup.search"));
		this.searchBox.setMaxLength(50);
		this.searchBox.setBordered(false);
		this.searchBox.setTextColor(0xFFFFFFFF);
		this.searchBox.setHint(Component.translatable("gui.recipebook.search_hint").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
		this.searchBox.setResponder(text -> {
			this.page = 0;
			this.refresh();
		});
	}

	/** Places the book; narrow: it covers the stand, as vanilla's does on a narrow screen. */
	public void layout(int x, int y, boolean narrow) {
		this.x = x;
		this.y = y;
		this.narrow = narrow;
		this.searchBox.setPosition(x + 25, y + 13);
		this.searchBox.setVisible(BrewingBookClient.isOpen());
		if (!BrewingBookClient.isOpen()) {
			this.onClosed();
		}
	}

	public boolean isOverlay() {
		return this.narrow && BrewingBookClient.isOpen();
	}

	public void onClosed() {
		this.searchBox.setFocused(false);
		this.ghost.clear();
	}

	/** Re-reads the catalog, the inventory and the stand when any of them changed. */
	public void tick() {
		if (!BrewingBookClient.isOpen() || this.mc.player == null) {
			return;
		}
		BrewingStandMenu menu = this.screen.getMenu();
		List<ItemStack> stand = new ArrayList<>(BrewingBook.REAGENT_SLOT + 1);
		for (int i = 0; i <= BrewingBook.REAGENT_SLOT; i++) {
			stand.add(menu.getSlot(i).getItem());
		}
		List<ItemStack> inv = this.mc.player.getInventory().getNonEquipmentItems();
		boolean standChanged = !sameStacks(stand, this.seenStand);
		if (standChanged) {
			this.ghost.clear();
		}
		if (standChanged || !sameStacks(inv, this.seenInventory) || BrewingBookClient.version() != this.seenVersion) {
			this.seenStand = copies(stand);
			this.seenInventory = copies(inv);
			this.seenVersion = BrewingBookClient.version();
			this.refresh();
		}
	}

	private static List<ItemStack> copies(List<ItemStack> stacks) {
		List<ItemStack> out = new ArrayList<>(stacks.size());
		for (ItemStack stack : stacks) {
			out.add(stack.copy());
		}
		return out;
	}

	private static boolean sameStacks(List<ItemStack> a, List<ItemStack> b) {
		if (a.size() != b.size()) {
			return false;
		}
		for (int i = 0; i < a.size(); i++) {
			if (!ItemStack.matches(a.get(i), b.get(i))) {
				return false;
			}
		}
		return true;
	}

	public void refresh() {
		String query = this.searchBox.getValue().trim().toLowerCase(Locale.ROOT);
		BrewingBookClient.Tab tab = BrewingBookClient.tab();
		boolean onlyBrewable = BrewingBookClient.isBrewableOnly();
		List<BrewingBook.Entry> next = new ArrayList<>();
		List<Boolean> nextBrewable = new ArrayList<>();
		for (BrewingBook.Entry e : this.listed()) {
			if (tab == BrewingBookClient.Tab.POTIONS && e.modded() || tab == BrewingBookClient.Tab.MODDED && !e.modded()) {
				continue;
			}
			if (!query.isEmpty() && !matchesQuery(e, query)) {
				continue;
			}
			boolean can = this.canBrew(e);
			if (onlyBrewable && !can) {
				continue;
			}
			next.add(e);
			nextBrewable.add(can);
		}
		this.filtered = next;
		this.brewable = nextBrewable;
		this.page = Math.min(this.page, Math.max(0, (this.filtered.size() - 1) / PER_PAGE));
	}

	private List<BrewingBook.Entry> listed() {
		if (this.mc.player == null || this.mc.level == null) {
			return List.of();
		}
		List<ItemStack> inv = this.mc.player.getInventory().getNonEquipmentItems();
		return BrewingBookClient.entries().stream()
				.flatMap(e -> BrewingBook.shownFor(e, this.mc.level, inv, this.screen.getMenu()).stream()).toList();
	}

	private static boolean matchesQuery(BrewingBook.Entry e, String query) {
		return e.output().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
				|| e.input().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
				|| e.reagent().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query);
	}

	/** The server's own fill plan, asked of this client's copy of the inventory and stand. */
	private boolean canBrew(BrewingBook.Entry e) {
		if (this.mc.player == null || this.mc.level == null) {
			return false;
		}
		return BrewingBook.plan(e.recipe(), BrewingBook.bottleFor(e), this.mc.level, this.mc.player.getInventory().getNonEquipmentItems(), this.screen.getMenu(), 1) != null;
	}

	public void render(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		this.hoveredTooltip = null;
		if (!BrewingBookClient.isOpen()) {
			return;
		}
		Font font = this.mc.font;

		BrewingBookClient.Tab[] tabs = BrewingBookClient.Tab.values();
		for (int i = 0; i < tabs.length; i++) {
			boolean active = tabs[i] == BrewingBookClient.tab();
			int tx = this.tabX(active);
			int ty = this.tabY(i);
			g.blitSprite(GuiPipeline.TEXTURED, active ? TAB_SELECTED_SPRITE : TAB_SPRITE, tx, ty, TAB_W, TAB_H);
			g.item(TAB_ICONS[i], tx + 9, ty + 5);
			if (inRect(mouseX, mouseY, tx, ty, TAB_W, TAB_H)) {
				this.hoveredTooltip = List.of(TAB_NAMES[i]);
			}
		}

		g.blit(GuiPipeline.TEXTURED, BOOK_TEXTURE, this.x, this.y, 1.0F, 1.0F, WIDTH, HEIGHT, 256, 256);
		this.searchBox.extractRenderState(g);

		int fx = this.x + 110;
		int fy = this.y + 12;
		boolean fHover = inRect(mouseX, mouseY, fx, fy, 26, 16);
		boolean fOn = BrewingBookClient.isBrewableOnly();
		Identifier fSprite = fOn ? (fHover ? FILTER_ENABLED_HL : FILTER_ENABLED) : (fHover ? FILTER_DISABLED_HL : FILTER_DISABLED);
		g.blitSprite(GuiPipeline.TEXTURED, fSprite, fx, fy, 26, 16);
		if (fHover) {
			this.hoveredTooltip = List.of(fOn ? Component.translatable(LANG + "filter.brewable") : Component.translatable("gui.recipebook.toggleRecipes.all"));
		}

		int start = this.page * PER_PAGE;
		int end = Math.min(this.filtered.size(), start + PER_PAGE);
		for (int idx = start; idx < end; idx++) {
			int sx = this.cellX(idx - start);
			int sy = this.cellY(idx - start);
			BrewingBook.Entry entry = this.filtered.get(idx);
			boolean can = this.brewable.get(idx);
			g.blitSprite(GuiPipeline.TEXTURED, can ? SLOT_CRAFTABLE : SLOT_UNCRAFTABLE, sx, sy, 25, 25);
			g.item(entry.output(), sx + 4, sy + 4);
			g.itemDecorations(font, entry.output(), sx + 4, sy + 4);
			if (inRect(mouseX, mouseY, sx, sy, 25, 25)) {
				List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(this.mc, entry.output()));
				lines.add(Component.translatable(LANG + "recipe", entry.input().getHoverName(), entry.reagent().getHoverName())
						.withStyle(ChatFormatting.GRAY));
				lines.add(Component.translatable(LANG + (can ? "fill" : "preview"))
						.withStyle(can ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
				this.hoveredTooltip = lines;
			}
		}

		int totalPages = this.totalPages();
		if (totalPages > 1) {
			String label = (this.page + 1) + "/" + totalPages;
			g.text(font, label, this.x + 73 - font.width(label) / 2, this.y + 141, 0xFFFFFFFF, true);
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

	/** Vanilla's ghost slots over the stand: red-tinted item, white wash. */
	public void renderGhost(GuiGraphicsExtractor g, int leftPos, int topPos) {
		if (BrewingBookClient.isOpen() && this.ghost.isShown()) {
			this.ghost.extractRenderState(g, leftPos, topPos, this.mc, false);
		}
	}

	public void renderTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		if (BrewingBookClient.isOpen() && this.hoveredTooltip != null && !this.hoveredTooltip.isEmpty()) {
			g.setComponentTooltipForNextFrame(this.mc.font, this.hoveredTooltip, mouseX, mouseY);
		}
	}

	/** The book and its tabs. */
	public boolean isMouseOver(double mx, double my) {
		if (!BrewingBookClient.isOpen()) {
			return false;
		}
		return inRect(mx, my, this.x, this.y, WIDTH, HEIGHT)
				|| inRect(mx, my, this.tabX(true), this.tabY(0), TAB_W + 2, TAB_H * BrewingBookClient.Tab.values().length);
	}

	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!BrewingBookClient.isOpen()) {
			return false;
		}
		double mx = event.x();
		double my = event.y();
		if (this.searchBox.mouseClicked(event, doubleClick)) {
			this.searchBox.setFocused(true);
			return true;
		}
		this.searchBox.setFocused(false);
		if (!event.isLeftMouse()) {
			return this.isMouseOver(mx, my);
		}

		BrewingBookClient.Tab[] tabs = BrewingBookClient.Tab.values();
		for (int i = 0; i < tabs.length; i++) {
			if (inRect(mx, my, this.tabX(tabs[i] == BrewingBookClient.tab()), this.tabY(i), TAB_W, TAB_H)) {
				BrewingBookClient.setTab(tabs[i]);
				this.page = 0;
				this.refresh();
				return true;
			}
		}

		if (inRect(mx, my, this.x + 110, this.y + 12, 26, 16)) {
			BrewingBookClient.toggleBrewableOnly();
			this.page = 0;
			this.refresh();
			return true;
		}

		int totalPages = this.totalPages();
		if (this.page > 0 && inRect(mx, my, this.x + 38, this.y + 137, 12, 17)) {
			this.page--;
			return true;
		}
		if (this.page < totalPages - 1 && inRect(mx, my, this.x + 93, this.y + 137, 12, 17)) {
			this.page++;
			return true;
		}

		int start = this.page * PER_PAGE;
		int end = Math.min(this.filtered.size(), start + PER_PAGE);
		for (int idx = start; idx < end; idx++) {
			if (inRect(mx, my, this.cellX(idx - start), this.cellY(idx - start), 25, 25)) {
				this.select(idx, event.hasShiftDown());
				return true;
			}
		}

		if (this.isOverlay() && !this.isMouseOver(mx, my)) {
			// Narrow screen: a click beside the book closes it.
			BrewingBookClient.setOpen(false);
			this.onClosed();
			return true;
		}
		return this.isMouseOver(mx, my);
	}

	/** Brewable: the server fills the stand. Otherwise only a ghost shows what goes where; nothing is sent. */
	private void select(int idx, boolean all) {
		BrewingBook.Entry entry = this.filtered.get(idx);
		if (this.brewable.get(idx)) {
			this.ghost.clear();
			ClientPlayNetworking.send(new BrewingBook.FillPayload(entry.recipeId(), BrewingBook.bottleFor(entry), all));
		} else if (this.mc.level != null) {
			this.ghost.show(entry, this.screen.getMenu(), SlotDisplayContext.fromLevel(this.mc.level));
		}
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

	public boolean charTyped(CharacterEvent event) {
		return BrewingBookClient.isOpen() && this.searchBox.isFocused() && this.searchBox.charTyped(event);
	}

	private int totalPages() {
		return Math.max(1, (this.filtered.size() + PER_PAGE - 1) / PER_PAGE);
	}

	/** The selected tab sticks out 2 px further, as vanilla's does; drawn and clicked in the same place. */
	private int tabX(boolean active) {
		return this.x - 30 - (active ? 2 : 0);
	}

	private int tabY(int i) {
		return this.y + 3 + i * TAB_H;
	}

	private int cellX(int rel) {
		return this.x + 11 + rel % COLS * 25;
	}

	private int cellY(int rel) {
		return this.y + 31 + rel / COLS * 25;
	}

	private static boolean inRect(double mx, double my, int rx, int ry, int rw, int rh) {
		return mx >= rx && mx < rx + rw && my >= ry && my < ry + rh;
	}

	// Test hooks (BrewingBookClientGameTest).
	public EditBox searchBox() {
		return this.searchBox;
	}

	public List<BrewingBook.Entry> shown() {
		return this.filtered;
	}

	public boolean ghostShown() {
		return this.ghost.isShown();
	}

	public int bookX() {
		return this.x;
	}

	public int bookY() {
		return this.y;
	}

	/** Screen position of a shown entry's cell centre on the current page, or null. */
	public int @Nullable [] cellCentre(int idx) {
		int rel = idx - this.page * PER_PAGE;
		if (rel < 0 || rel >= PER_PAGE || idx >= this.filtered.size()) {
			return null;
		}
		return new int[] {this.cellX(rel) + 12, this.cellY(rel) + 12};
	}

	public boolean brewable(int idx) {
		return this.brewable.get(idx);
	}
}
