package io.github.bubba8587.bubbas_field_guide.book;

import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuideTuning;

/**
 * Where the chapter bookmarks sit, in GUI pixels: a column of tabs down the right page's outer edge, each tucked
 * {@code TUCK} under the page (specs/field-guide-mod.md "Navigation").
 */
public record Bookmarks(int x, int top, int pitch, int count) {
	public static final int W = BubbasFieldGuideTuning.BOOKMARK_W;
	public static final int H = BubbasFieldGuideTuning.BOOKMARK_H;
	public static final int TUCK = BubbasFieldGuideTuning.BOOKMARK_TUCK;

	/** The column for {@code count} chapters beside this spread. */
	public static Bookmarks of(PageFit fit, int count) {
		int gui = fit.guiScale();
		int x = (fit.left() + 2 * fit.pageW()) / gui - TUCK;
		int pageTop = Math.ceilDiv(fit.top(), gui);
		int pageH = (fit.top() + fit.pageH()) / gui - pageTop;
		int room = pageH - 2 * BubbasFieldGuideTuning.BOOKMARK_INSET - H;
		int pitch = count <= 1 ? 0 : Math.max(1, Math.min(BubbasFieldGuideTuning.BOOKMARK_PITCH, room / (count - 1)));
		return new Bookmarks(x, pageTop + BubbasFieldGuideTuning.BOOKMARK_INSET, pitch, count);
	}

	/** The top of the {@code i}th tab. */
	public int y(int i) {
		return this.top + i * this.pitch;
	}

	/** The tab under this GUI point (only the part out from under the page), or -1. */
	public int at(double gx, double gy) {
		if (gx < this.x + TUCK || gx >= this.x + W + BubbasFieldGuideTuning.BOOKMARK_SELECTED_OUT) {
			return -1;
		}
		for (int i = this.count - 1; i >= 0; i--) {
			if (gy >= this.y(i) && gy < this.y(i) + H) {
				return i;
			}
		}
		return -1;
	}

	/** The right edge of the column, a selected tab included. */
	public int right() {
		return this.x + W + BubbasFieldGuideTuning.BOOKMARK_SELECTED_OUT;
	}

	/** The bottom of the last tab. */
	public int bottom() {
		return this.y(this.count - 1) + H;
	}
}
