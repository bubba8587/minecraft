package io.github.bubba8587.bubbas_field_guide.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuideTuning;
import io.github.bubba8587.bubbas_field_guide.book.Bookmarks;
import io.github.bubba8587.bubbas_field_guide.book.History;
import io.github.bubba8587.bubbas_field_guide.book.Hotspots;
import io.github.bubba8587.bubbas_field_guide.book.PageFit;
import io.github.bubba8587.bubbas_field_guide.book.PageIndex;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProviderMipped2d;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/** The book open on a spread: left and right page side by side, page arrows under it (specs/field-guide-mod.md "The book screen"). */
public class FieldGuideScreen extends Screen {
	private static final WidgetSprites FORWARD = new WidgetSprites(Identifier.withDefaultNamespace("recipe_book/page_forward"),
			Identifier.withDefaultNamespace("recipe_book/page_forward_highlighted"));
	private static final WidgetSprites BACKWARD = new WidgetSprites(Identifier.withDefaultNamespace("recipe_book/page_backward"),
			Identifier.withDefaultNamespace("recipe_book/page_backward_highlighted"));
	private static final WidgetSprites RETURN = new WidgetSprites(sprite("return"), sprite("return_highlighted"));
	private static final Identifier BOOKMARK = sprite("bookmark");
	private static final Identifier BOOKMARK_HIGHLIGHTED = sprite("bookmark_highlighted");
	private static final Identifier BOOKMARK_SELECTED = sprite("bookmark_selected");
	private static final Identifier BOOKMARK_LOCKED = sprite("bookmark_locked");
	private static final int BOOKMARK_INK = 0xFF3A2E26;
	private static final int BOOKMARK_SELECTED_INK = 0xFFFFF3E0;
	private static final int BOOKMARK_LOCKED_INK = 0xFF5E584E;
	/** Vanilla's recipe book page arrow size. */
	private static final int ARROW_W = 12;
	private static final int ARROW_H = 17;
	/** Space (GUI pixels) between the arrows and the page numbers between them. */
	private static final int ARROW_SPREAD = 34;
	private static final int LABEL_COLOR = 0xFFE0E0E0;
	private static @Nullable PageIndex index;
	private static @Nullable Hotspots hotspots;
	/** The left page of the spread last read, kept while the game runs. */
	private static int lastLeft = -1;

	private final @Nullable Screen parent;
	private final PageIndex book;
	private final List<Integer> spreads;
	private final Set<Identifier> loaded = new HashSet<>();
	private int at;
	private PageFit layout = PageFit.of(1, 1, 1, 1, 1);
	private @Nullable ImageButton back;
	private @Nullable ImageButton forward;
	private @Nullable ImageButton returnButton;
	/** Spreads jumped away from while this book is open: closing it forgets them. */
	private final History history = new History();

	/** Opens at the spread last read; closing returns to {@code parent}, or to the game when it is null. */
	public FieldGuideScreen(@Nullable Screen parent) {
		super(Component.translatable("gui.bubbas_field_guide.title"));
		this.parent = parent;
		this.book = index();
		this.spreads = this.book.spreads();
		this.at = Math.max(0, this.spreads.indexOf(lastLeft));
	}

	/** The book's pages, read once. */
	public static PageIndex index() {
		if (index == null) {
			index = PageIndex.load();
		}
		return index;
	}

	/** The page tabs, arrow boxes and contents lines the art draws, read once. */
	public static Hotspots hotspots() {
		if (hotspots == null) {
			hotspots = Hotspots.load();
		}
		return hotspots;
	}

	private static Identifier sprite(String name) {
		return Identifier.fromNamespaceAndPath("bubbas_field_guide", "field_guide/" + name);
	}

	/** Where the spread is drawn at the current window size. */
	public PageFit fit() {
		return this.layout;
	}

	/** Left page number of the spread shown. */
	public int left() {
		return this.spreads.get(this.at);
	}

	@Override
	protected void init() {
		var window = this.minecraft.getWindow();
		this.layout = PageFit.of(window.getWidth(), window.getHeight(), Math.max(1, window.getGuiScale()), this.book.pageWidth(),
				this.book.pageHeight());
		NewPages.markSeen(this.minecraft);
		int y = this.layout.bottomGui() + (this.layout.footerGui() - ARROW_H) / 2;
		int cx = this.width / 2;
		this.back = this.addRenderableWidget(new ImageButton(cx - ARROW_SPREAD - ARROW_W, y, ARROW_W, ARROW_H, BACKWARD, b -> this.turn(-1),
				Component.translatable("gui.bubbas_field_guide.back")));
		this.forward = this.addRenderableWidget(new ImageButton(cx + ARROW_SPREAD, y, ARROW_W, ARROW_H, FORWARD, b -> this.turn(1),
				Component.translatable("gui.bubbas_field_guide.forward")));
		int size = BubbasFieldGuideTuning.RETURN_SIZE;
		this.returnButton = this.addRenderableWidget(new ImageButton(cx - ARROW_SPREAD - ARROW_W - BubbasFieldGuideTuning.RETURN_GAP - size,
				y + (ARROW_H - size) / 2, size, size, RETURN, b -> this.goBack(), Component.translatable("gui.bubbas_field_guide.return")));
		this.updateArrows();
	}

	private void updateArrows() {
		if (this.back != null && this.forward != null && this.returnButton != null) {
			this.back.setVisible(this.at > 0);
			this.forward.setVisible(this.at < this.spreads.size() - 1);
			int to = this.history.peek();
			this.returnButton.setVisible(to >= 0);
			this.returnButton.setTooltip(to < 0 ? null
					: Tooltip.create(Component.translatable("gui.bubbas_field_guide.return_to", to, to + 1)));
		}
	}

	/** The spreads jumped away from, for the back button. */
	public History history() {
		return this.history;
	}

	/** Turns {@code by} spreads, if there are any that way. */
	public void turn(int by) {
		int next = Math.clamp(this.at + by, 0, this.spreads.size() - 1);
		if (next != this.at) {
			this.at = next;
			lastLeft = this.left();
			this.updateArrows();
			this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN));
		}
	}

	/** Opens the book at the spread holding this page. */
	public void open(int page) {
		int i = this.spreads.indexOf(page - Math.floorMod(page, 2));
		if (i >= 0) {
			this.at = i;
			lastLeft = this.left();
			this.updateArrows();
		}
	}

	/** Follows a tab, bookmark or key to the spread holding this page, remembering this spread for the back button. */
	public boolean jump(int page) {
		int i = this.spreads.indexOf(page - Math.floorMod(page, 2));
		if (i < 0 || i == this.at) {
			return false;
		}
		this.history.push(this.left());
		this.at = i;
		lastLeft = this.left();
		this.updateArrows();
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN));
		return true;
	}

	/** Back to the spread last jumped away from. */
	public boolean goBack() {
		int to = this.history.pop();
		int i = to < 0 ? -1 : this.spreads.indexOf(to);
		if (i < 0) {
			this.updateArrows();
			return false;
		}
		this.at = i;
		lastLeft = this.left();
		this.updateArrows();
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN));
		return true;
	}

	/** The last spread with a page this player has. */
	private int lastOpenSpread(Predicate<Identifier> done) {
		List<Integer> open = this.book.unlocked(done);
		return open.isEmpty() ? this.spreads.getFirst() : open.getLast();
	}

	/** A page tab under the mouse and the side of the spread it's on. */
	public record Hover(Hotspots.Spot spot, int side) {
	}

	/** The page tab under the mouse (GUI coordinates) on a page the player has, leading off this spread, or null. */
	public @Nullable Hover spotAt(double gx, double gy) {
		int gui = this.layout.guiScale();
		double sx = gx * gui;
		double sy = gy * gui;
		int side = this.layout.side(sx, sy);
		if (side < 0) {
			return null;
		}
		int page = this.left() + side;
		PageIndex.Page p = this.book.pages().get(page);
		if (p == null || !p.unlock().unlocked(ClientUnlocks.done(this.minecraft))) {
			return null;
		}
		double[] art = this.layout.art(sx, sy, side);
		Hotspots.Spot spot = hotspots().at(page, art[0], art[1], BubbasFieldGuideTuning.HOTSPOT_PAD);
		if (spot == null) {
			return null;
		}
		int target = spot.to() - Math.floorMod(spot.to(), 2);
		return target != this.left() && this.spreads.contains(target) ? new Hover(spot, side) : null;
	}

	/** Where the chapter bookmarks are at this window size. */
	public Bookmarks bookmarks() {
		return Bookmarks.of(this.layout, this.book.chapters().size());
	}

	/** The bookmark under the mouse (GUI coordinates) whose chapter has a page this player has, or -1. */
	public int bookmarkAt(double gx, double gy) {
		int i = this.bookmarks().at(gx, gy);
		if (i < 0 || this.book.chapters().get(i).firstOpen(this.book, ClientUnlocks.done(this.minecraft)) < 0) {
			return -1;
		}
		return i;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isMouse4()) {
			return this.goBack();
		}
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		if (!event.isLeftMouse()) {
			return false;
		}
		Hover hover = this.spotAt(event.x(), event.y());
		if (hover != null) {
			return this.jump(hover.spot().to());
		}
		int mark = this.bookmarkAt(event.x(), event.y());
		if (mark >= 0) {
			return this.jump(this.book.chapters().get(mark).firstOpen(this.book, ClientUnlocks.done(this.minecraft)));
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_D || key == InputConstants.KEY_PAGEDOWN) {
			this.turn(1);
			return true;
		}
		if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_A || key == InputConstants.KEY_PAGEUP) {
			this.turn(-1);
			return true;
		}
		if (key == InputConstants.KEY_BACKSPACE) {
			this.goBack();
			return true;
		}
		if (key == InputConstants.KEY_HOME) {
			this.jump(this.spreads.getFirst());
			return true;
		}
		if (key == InputConstants.KEY_END) {
			this.jump(this.lastOpenSpread(ClientUnlocks.done(this.minecraft)));
			return true;
		}
		if (OpenKey.KEY.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (scrollY != 0.0) {
			this.turn(scrollY > 0.0 ? -1 : 1);
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		Predicate<Identifier> done = ClientUnlocks.done(this.minecraft);
		int left = this.left();
		this.bookmarksExtract(graphics, done);
		graphics.pose().pushMatrix();
		graphics.pose().scale(1.0F / this.layout.guiScale(), 1.0F / this.layout.guiScale());
		this.page(graphics, left, this.layout.left(), done);
		this.page(graphics, left + 1, this.layout.left() + this.layout.pageW(), done);
		Hover hover = this.spotAt(this.mouseGuiX(), this.mouseGuiY());
		if (hover != null) {
			this.highlight(graphics, hover);
		}
		graphics.pose().popMatrix();
		if (hover != null) {
			graphics.requestCursor(CursorTypes.POINTING_HAND);
			if (!hover.spot().kind().equals("contents")) {
				graphics.setTooltipForNextFrame(Component.translatable("gui.bubbas_field_guide.go_to", hover.spot().to()), graphics.mouseX(),
						graphics.mouseY());
			}
		}
		String label = left + "  \u2013  " + (left + 1);
		int y = this.layout.bottomGui() + (this.layout.footerGui() - this.font.lineHeight) / 2 + 1;
		graphics.text(this.font, label, (this.width - this.font.width(label)) / 2, y, LABEL_COLOR, true);
		super.extractRenderState(graphics);
	}

	/** The mouse in GUI pixels, unrounded, for hit tests on the art. */
	private double mouseGuiX() {
		return this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
	}

	private double mouseGuiY() {
		return this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());
	}

	/** A hovered page tab, tinted and outlined, in screen pixels. */
	private void highlight(GuiGraphicsExtractor graphics, Hover hover) {
		Hotspots.Spot spot = hover.spot();
		int side = hover.side();
		int x0 = this.layout.screenX(spot.x(), side);
		int y0 = this.layout.screenY(spot.y());
		int x1 = this.layout.screenX(spot.x() + spot.w(), side);
		int y1 = this.layout.screenY(spot.y() + spot.h());
		graphics.fill(x0, y0, x1, y1, BubbasFieldGuideTuning.HOTSPOT_TINT);
		graphics.outline(x0, y0, x1 - x0, y1 - y0, BubbasFieldGuideTuning.HOTSPOT_OUTLINE);
	}

	/** The chapter bookmarks down the right page's edge, drawn under it: the chapter you're in steps out, a chapter with nothing open is dim. */
	private void bookmarksExtract(GuiGraphicsExtractor graphics, Predicate<Identifier> done) {
		Bookmarks marks = this.bookmarks();
		int hovered = this.bookmarkAt(this.mouseGuiX(), this.mouseGuiY());
		List<PageIndex.Chapter> chapters = this.book.chapters();
		for (int i = 0; i < chapters.size(); i++) {
			PageIndex.Chapter chapter = chapters.get(i);
			boolean open = chapter.firstOpen(this.book, done) >= 0;
			boolean here = chapter.holds(this.left());
			Identifier sprite = !open ? BOOKMARK_LOCKED : i == hovered ? BOOKMARK_HIGHLIGHTED : here ? BOOKMARK_SELECTED : BOOKMARK;
			int ink = !open ? BOOKMARK_LOCKED_INK : here && i != hovered ? BOOKMARK_SELECTED_INK : BOOKMARK_INK;
			int x = marks.x() + (here ? BubbasFieldGuideTuning.BOOKMARK_SELECTED_OUT : 0);
			int y = marks.y(i);
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, Bookmarks.W, Bookmarks.H);
			int textX = x + Bookmarks.TUCK + (Bookmarks.W - Bookmarks.TUCK - this.font.width(chapter.tab())) / 2;
			graphics.text(this.font, chapter.tab(), textX, y + (Bookmarks.H - this.font.lineHeight) / 2 + 1, ink, false);
		}
		if (hovered >= 0) {
			graphics.requestCursor(CursorTypes.POINTING_HAND);
			graphics.setTooltipForNextFrame(Component.literal(chapters.get(hovered).name()), graphics.mouseX(), graphics.mouseY());
		}
	}

	/** One page at screen pixel x: its art if unlocked, else blank paper and its number. */
	private void page(GuiGraphicsExtractor graphics, int number, int x, Predicate<Identifier> done) {
		PageIndex.Page page = this.book.pages().get(number);
		int y = this.layout.top();
		int w = this.layout.pageW();
		int h = this.layout.pageH();
		if (page != null && page.unlock().unlocked(done)) {
			this.load(page.texture());
			GpuTextureView view = this.minecraft.getTextureManager().getTexture(page.texture()).textureView();
			FilterMode grow = this.layout.crisp() ? FilterMode.NEAREST : FilterMode.LINEAR;
			GpuSampler sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
					FilterMode.LINEAR, grow, true);
			graphics.blit(view, sampler, x, y, x + w, y + h, 0.0F, 1.0F, 0.0F, 1.0F);
			return;
		}
		graphics.fill(x, y, x + w, y + h, this.book.lockedPaper());
		String text = Integer.toString(number);
		float size = h * BubbasFieldGuideTuning.LOCKED_NUMBER_HEIGHT / this.font.lineHeight;
		graphics.pose().pushMatrix();
		graphics.pose().translate(x + w / 2.0F, y + h - h * BubbasFieldGuideTuning.LOCKED_NUMBER_FROM_BOTTOM);
		graphics.pose().scale(size, size);
		graphics.text(this.font, text, -this.font.width(text) / 2, -this.font.lineHeight / 2, this.book.lockedInk(), false);
		graphics.pose().popMatrix();
	}

	/** Page art loads when first shown, mipmapped so it shrinks without shimmer, and is let go when the book closes. */
	private void load(Identifier texture) {
		if (this.loaded.add(texture)) {
			this.minecraft.getTextureManager().registerProvider(texture, new TextureProviderMipped2d(BubbasFieldGuideTuning.PAGE_MIP_LEVELS));
		}
	}

	@Override
	public void removed() {
		NewPages.markSeen(this.minecraft);
		TextureManager textures = this.minecraft.getTextureManager();
		this.loaded.forEach(textures::release);
		this.loaded.clear();
		super.removed();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}
}
