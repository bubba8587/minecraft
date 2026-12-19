package io.github.bubba8587.bubbas_field_guide.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The spread's size on common screens at vanilla's Auto GUI scale (specs/field-guide-mod.md "Size"). */
class PageFitTest {
	private static final int ART_W = 1024;
	private static final int ART_H = 1312;

	/** Vanilla's Auto GUI scale (Window.calculateScale with max 0): the largest that keeps 320 x 240 GUI pixels. */
	static int auto(int w, int h) {
		int scale = 1;
		while (scale < w && scale < h && w / (scale + 1) >= 320 && h / (scale + 1) >= 240) {
			scale++;
		}
		return scale;
	}

	private static PageFit fit(int w, int h, int guiScale) {
		return PageFit.of(w, h, guiScale, ART_W, ART_H);
	}

	@Test
	void autoScalesMatchVanilla() {
		assertEquals(3, auto(1280, 720));
		assertEquals(4, auto(1920, 1080));
		assertEquals(6, auto(2560, 1440));
		assertEquals(9, auto(3840, 2160));
	}

	@Test
	void smallScreensShrinkSmoothly() {
		PageFit p720 = fit(1280, 720, 3);
		assertFalse(p720.crisp());
		assertEquals(618.0F / 1312, p720.scale(), 1e-4);
		PageFit p1080 = fit(1920, 1080, 4);
		assertFalse(p1080.crisp());
		assertEquals(944.0F / 1312, p1080.scale(), 1e-4);
	}

	@Test
	void at1440pPagesAreOneToOneAtEveryGuiScale() {
		for (int gui = 1; gui <= 6; gui++) {
			PageFit p = fit(2560, 1440, gui);
			assertTrue(p.crisp(), "GUI scale " + gui);
			assertEquals(1.0F, p.scale(), "GUI scale " + gui);
			assertEquals(ART_H, p.pageH());
			assertTrue(p.top() >= 0 && p.top() + p.pageH() <= 1440, "GUI scale " + gui + ": the spread is on screen");
			assertTrue(p.footerGui() >= 17 + 2, "GUI scale " + gui + ": room for the arrows, " + p.footerGui());
		}
	}

	@Test
	void fourKFitsSmoothlyInsteadOfAHalfEmptyScreen() {
		PageFit p = fit(3840, 2160, 9);
		assertFalse(p.crisp());
		assertEquals(1854.0F / 1312, p.scale(), 1e-4);
		assertTrue(p.widthShare(3840) > 0.75F, "covers " + p.widthShare(3840));
	}

	@Test
	void bigScreensUseAWholeMultipleWhenItIsClose() {
		PageFit p5k = fit(5120, 2880, auto(5120, 2880));
		assertTrue(p5k.crisp());
		assertEquals(2.0F, p5k.scale());
		PageFit p8k = fit(7680, 4320, auto(7680, 4320));
		assertTrue(p8k.crisp());
		assertEquals(3.0F, p8k.scale());
	}

	@Test
	void theSpreadStaysCenteredAndOnScreen() {
		int[][] screens = {{1280, 720}, {1920, 1080}, {2560, 1440}, {3440, 1440}, {3840, 2160}, {1024, 768}, {800, 600}, {5120, 2880}};
		for (int[] s : screens) {
			int gui = auto(s[0], s[1]);
			PageFit p = fit(s[0], s[1], gui);
			String at = s[0] + "x" + s[1];
			assertTrue(p.left() >= 0 && p.left() + 2 * p.pageW() <= s[0], at + ": inside the width");
			assertTrue(Math.abs(s[0] - 2 * p.pageW() - 2 * p.left()) <= 1, at + ": centered");
			assertTrue(p.top() >= 0 && p.bottomGui() + p.footerGui() <= s[1] / gui, at + ": spread and arrows on screen");
			assertTrue(p.footerGui() >= 17, at + ": arrows fit, " + p.footerGui());
		}
	}
}
