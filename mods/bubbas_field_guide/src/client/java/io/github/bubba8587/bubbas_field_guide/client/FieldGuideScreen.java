package io.github.bubba8587.bubbas_field_guide.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuideTuning;
import io.github.bubba8587.bubbas_field_guide.book.PageIndex;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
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
	/** Vanilla's recipe book page arrow size. */
	private static final int ARROW_W = 12;
	private static final int ARROW_H = 17;
	/** Space (GUI pixels) between the arrows and the page numbers between them. */
	private static final int ARROW_SPREAD = 34;
	private static final int LABEL_COLOUR = 0xFFE0E0E0;
	private static @Nullable PageIndex index;
	/** The left page of the spread last read, kept while the game runs. */
	private static int lastLeft = -1;

	private final @Nullable Screen parent;
	private final PageIndex book;
	private final List<Integer> spreads;
	private final Set<Identifier> loaded = new HashSet<>();
	private int at;
	private Layout layout = new Layout(1.0F, 0, 0, 0, 0, 1);
	private @Nullable ImageButton back;
	private @Nullable ImageButton forward;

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

	/** Where the spread goes, in screen pixels: {@code scale} art pixels to one screen pixel, whole numbers when it fits. */
	record Layout(float scale, int pageW, int pageH, int left, int top, int guiScale) {
		static Layout of(int screenW, int screenH, int guiScale, int artW, int artH) {
			int availW = screenW - 2 * BubbasFieldGuideTuning.SIDE_MARGIN * guiScale;
			int availH = screenH - (BubbasFieldGuideTuning.HEADER + BubbasFieldGuideTuning.FOOTER) * guiScale;
			float fit = Math.min(availW / (2.0F * artW), availH / (float) artH);
			float scale = fit >= 1.0F ? (float) Math.floor(fit) : Math.max(fit, BubbasFieldGuideTuning.MIN_SCALE);
			int w = Math.round(artW * scale);
			int h = Math.round(artH * scale);
			int top = BubbasFieldGuideTuning.HEADER * guiScale + Math.max(0, (availH - h) / 2);
			return new Layout(scale, w, h, (screenW - 2 * w) / 2, top, guiScale);
		}

		/** The spread's bottom edge in GUI pixels. */
		int bottomGui() {
			return Math.ceilDiv(this.top + this.pageH, this.guiScale);
		}
	}

	/** Left page number of the spread shown. */
	public int left() {
		return this.spreads.get(this.at);
	}

	@Override
	protected void init() {
		var window = this.minecraft.getWindow();
		this.layout = Layout.of(window.getWidth(), window.getHeight(), Math.max(1, window.getGuiScale()), this.book.pageWidth(),
				this.book.pageHeight());
		int y = this.layout.bottomGui() + (BubbasFieldGuideTuning.FOOTER - ARROW_H) / 2;
		int cx = this.width / 2;
		this.back = this.addRenderableWidget(new ImageButton(cx - ARROW_SPREAD - ARROW_W, y, ARROW_W, ARROW_H, BACKWARD, b -> this.turn(-1),
				Component.translatable("gui.bubbas_field_guide.back")));
		this.forward = this.addRenderableWidget(new ImageButton(cx + ARROW_SPREAD, y, ARROW_W, ARROW_H, FORWARD, b -> this.turn(1),
				Component.translatable("gui.bubbas_field_guide.forward")));
		this.updateArrows();
	}

	private void updateArrows() {
		if (this.back != null && this.forward != null) {
			this.back.setVisible(this.at > 0);
			this.forward.setVisible(this.at < this.spreads.size() - 1);
		}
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
		graphics.pose().pushMatrix();
		graphics.pose().scale(1.0F / this.layout.guiScale(), 1.0F / this.layout.guiScale());
		this.page(graphics, left, this.layout.left(), done);
		this.page(graphics, left + 1, this.layout.left() + this.layout.pageW(), done);
		graphics.pose().popMatrix();
		String label = left + "  \u2013  " + (left + 1);
		int y = this.layout.bottomGui() + (BubbasFieldGuideTuning.FOOTER - this.font.lineHeight) / 2 + 1;
		graphics.text(this.font, label, (this.width - this.font.width(label)) / 2, y, LABEL_COLOUR, true);
		super.extractRenderState(graphics);
	}

	/** One page at screen pixel x: its art if unlocked, else blank paper and its number. */
	private void page(GuiGraphicsExtractor graphics, int number, int x, Predicate<Identifier> done) {
		PageIndex.Page page = this.book.pages().get(number);
		int y = this.layout.top();
		int w = this.layout.pageW();
		int h = this.layout.pageH();
		if (page != null && page.unlock().unlocked(done)) {
			this.load(page.texture());
			graphics.blit(GuiPipeline.TEXTURED, page.texture(), x, y, 0.0F, 0.0F, w, h, this.book.pageWidth(), this.book.pageHeight(),
					this.book.pageWidth(), this.book.pageHeight());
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
