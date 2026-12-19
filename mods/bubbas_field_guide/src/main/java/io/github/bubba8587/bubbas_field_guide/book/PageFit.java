package io.github.bubba8587.bubbas_field_guide.book;

import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuideTuning;

/**
 * Where the spread goes, in screen pixels (specs/field-guide-mod.md "Size"): {@code scale} screen pixels per art pixel,
 * {@code crisp} when that is a whole number, and the room under it for the arrows ({@code footerGui}, GUI pixels).
 */
public record PageFit(float scale, boolean crisp, int pageW, int pageH, int left, int top, int guiScale, int footerGui) {
	/** Fits two pages of {@code artW x artH} side by side in a screen of {@code screenW x screenH} at this GUI scale. */
	public static PageFit of(int screenW, int screenH, int guiScale, int artW, int artH) {
		int header = BubbasFieldGuideTuning.HEADER * guiScale;
		int footer = BubbasFieldGuideTuning.FOOTER * guiScale;
		int tightFooter = BubbasFieldGuideTuning.TIGHT_FOOTER * guiScale;
		float byWidth = (screenW - 2 * (BubbasFieldGuideTuning.SIDE_MARGIN + BubbasFieldGuideTuning.BOOKMARK_ROOM) * guiScale) / (2.0F * artW);
		float loose = Math.min(byWidth, (screenH - header - footer) / (float) artH);
		float tight = Math.min(byWidth, (screenH - tightFooter) / (float) artH);
		int whole = (int) Math.floor(tight);
		boolean crisp = whole >= 1 && whole >= BubbasFieldGuideTuning.CRISP_SHARE * loose;
		float scale = crisp ? whole : Math.max(loose, BubbasFieldGuideTuning.MIN_SCALE);
		int w = Math.round(artW * scale);
		int h = Math.round(artH * scale);
		int spare = screenH - h;
		int top;
		if (spare >= header + footer) {
			top = header + (spare - header - footer) / 2;
		} else {
			// Short of full room: the header gives way first, in step with the footer, down to the tight footer.
			int over = BubbasFieldGuideTuning.HEADER + BubbasFieldGuideTuning.FOOTER - BubbasFieldGuideTuning.TIGHT_FOOTER;
			top = Math.max(0, (spare - tightFooter) * BubbasFieldGuideTuning.HEADER / over);
		}
		int bottomGui = Math.ceilDiv(top + h, guiScale);
		int footerGui = Math.clamp(screenH / guiScale - bottomGui, 0, BubbasFieldGuideTuning.FOOTER);
		return new PageFit(scale, crisp, w, h, (screenW - 2 * w) / 2, top, guiScale, footerGui);
	}

	/** The spread's bottom edge in GUI pixels. */
	public int bottomGui() {
		return Math.ceilDiv(this.top + this.pageH, this.guiScale);
	}

	/** Which page this screen point is on: 0 left, 1 right, -1 neither. */
	public int side(double sx, double sy) {
		if (sy < this.top || sy >= this.top + this.pageH || sx < this.left || sx >= this.left + 2 * this.pageW) {
			return -1;
		}
		return sx < this.left + this.pageW ? 0 : 1;
	}

	/** A screen point as page-art pixels on that side's page: {x, y}. */
	public double[] art(double sx, double sy, int side) {
		return new double[] {(sx - this.left - side * this.pageW) / this.scale, (sy - this.top) / this.scale};
	}

	/** A page-art x on that side's page, in screen pixels. */
	public int screenX(double ax, int side) {
		return this.left + side * this.pageW + Math.round((float) (ax * this.scale));
	}

	/** A page-art y, in screen pixels. */
	public int screenY(double ay) {
		return this.top + Math.round((float) (ay * this.scale));
	}

	/** Share of the screen's width the spread covers. */
	public float widthShare(int screenW) {
		return 2.0F * this.pageW / screenW;
	}
}
