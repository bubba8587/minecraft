package io.github.bubba8587.bubbas_field_guide.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuideTuning;
import org.junit.jupiter.api.Test;

/** Page tabs, bookmarks and history (specs/field-guide-mod.md "Navigation"). */
class NavigationTest {
	private static final int ART_W = 1024;
	private static final int ART_H = 1312;
	private static final int[][] SCREENS = {{1280, 720}, {1920, 1080}, {2560, 1440}, {3440, 1440}, {3840, 2160}, {5120, 2880}, {7680, 4320},
			{1024, 768}, {800, 600}, {1366, 768}};
	private static final Hotspots SPOTS = Hotspots.load();
	private static final PageIndex BOOK = PageIndex.load();

	private static PageFit fit(int[] s) {
		return PageFit.of(s[0], s[1], PageFitTest.auto(s[0], s[1]), ART_W, ART_H);
	}

	@Test
	void everyTabIsHitAtItsCenterOnEitherPageAtEveryScale() {
		for (int[] s : SCREENS) {
			PageFit p = fit(s);
			for (var page : SPOTS.pages().entrySet()) {
				int side = Math.floorMod(page.getKey(), 2);
				for (Hotspots.Spot spot : page.getValue()) {
					double sx = p.screenX(spot.x() + spot.w() / 2.0, side);
					double sy = p.screenY(spot.y() + spot.h() / 2.0);
					String at = s[0] + "x" + s[1] + " p." + page.getKey() + " tab to " + spot.to();
					assertEquals(side, p.side(sx, sy), at + ": lands on its page");
					double[] art = p.art(sx, sy, side);
					Hotspots.Spot hit = SPOTS.at(page.getKey(), art[0], art[1], BubbasFieldGuideTuning.HOTSPOT_PAD);
					assertTrue(hit != null && hit.to() == spot.to(), at + ": hit " + hit);
				}
			}
		}
	}

	@Test
	void artAndScreenPixelsRoundTrip() {
		for (int[] s : SCREENS) {
			PageFit p = fit(s);
			for (int side = 0; side < 2; side++) {
				double[] art = p.art(p.screenX(300, side), p.screenY(700), side);
				assertEquals(300, art[0], 1.0 / p.scale() + 1e-6, s[0] + "x" + s[1]);
				assertEquals(700, art[1], 1.0 / p.scale() + 1e-6, s[0] + "x" + s[1]);
			}
			assertEquals(-1, p.side(p.left() - 1, p.top() + 10));
			assertEquals(-1, p.side(p.left() + 10, p.top() + p.pageH()));
		}
	}

	@Test
	void theClickBoxGrowsOnlyByThePad() {
		Hotspots.Spot spot = new Hotspots.Spot(100, 200, 40, 20, 18, "tab");
		Hotspots one = new Hotspots(java.util.Map.of(8, java.util.List.of(spot)));
		assertSame(spot, one.at(8, 100, 200, 0));
		assertNull(one.at(8, 99, 200, 0));
		assertSame(spot, one.at(8, 95, 195, 6));
		assertNull(one.at(8, 93, 200, 6));
		assertNull(one.at(8, 146, 200, 6));
		assertNull(one.at(9, 110, 210, 6), "another page's tabs");
	}

	@Test
	void bookmarksFitBesideTheSpreadAtEveryScale() {
		int chapters = BOOK.chapters().size();
		for (int[] s : SCREENS) {
			int gui = PageFitTest.auto(s[0], s[1]);
			PageFit p = fit(s);
			Bookmarks marks = Bookmarks.of(p, chapters);
			String at = s[0] + "x" + s[1];
			int spreadRight = Math.ceilDiv(p.left() + 2 * p.pageW(), gui);
			assertTrue(marks.x() + Bookmarks.TUCK >= spreadRight - 1, at + ": the tabs start at the page edge");
			assertTrue(marks.x() + Bookmarks.TUCK <= spreadRight + 1, at + ": the tabs touch the page edge");
			assertTrue(marks.right() <= s[0] / gui, at + ": on screen, " + marks.right() + " of " + s[0] / gui);
			assertTrue(marks.y(0) >= Math.ceilDiv(p.top(), gui), at + ": below the page top");
			assertTrue(marks.bottom() <= p.bottomGui(), at + ": above the page bottom and the arrows under it");
			assertTrue(marks.pitch() >= Bookmarks.H, at + ": tabs don't overlap, pitch " + marks.pitch());
		}
	}

	@Test
	void aBookmarkIsHitOnlyWhereItShows() {
		PageFit p = fit(new int[] {2560, 1440});
		Bookmarks marks = Bookmarks.of(p, 9);
		int y = marks.y(4) + Bookmarks.H / 2;
		assertEquals(4, marks.at(marks.x() + Bookmarks.TUCK + 1, y));
		assertEquals(-1, marks.at(marks.x() + 1, y), "the tucked part is under the page");
		assertEquals(-1, marks.at(marks.right() + 1, y));
		assertEquals(-1, marks.at(marks.x() + 10, marks.bottom() + 1));
	}

	@Test
	void bookmarkRoomKeepsThePageSizes() {
		assertEquals(1.0F, fit(new int[] {2560, 1440}).scale(), "1440p stays pixel for pixel");
		assertEquals(2.0F, fit(new int[] {5120, 2880}).scale());
		assertEquals(3.0F, fit(new int[] {7680, 4320}).scale());
	}

	@Test
	void historyGoesBackNewestFirstAndForgetsTheOldest() {
		History h = new History();
		assertEquals(-1, h.pop());
		h.push(2);
		h.push(12);
		h.push(12);
		assertEquals(2, h.size(), "the same spread twice is one step");
		assertEquals(12, h.peek());
		assertEquals(12, h.pop());
		assertEquals(2, h.pop());
		assertTrue(h.isEmpty());
		for (int i = 0; i < BubbasFieldGuideTuning.HISTORY_LIMIT + 5; i++) {
			h.push(2 * i);
		}
		assertEquals(BubbasFieldGuideTuning.HISTORY_LIMIT, h.size());
		assertEquals(2 * (BubbasFieldGuideTuning.HISTORY_LIMIT + 4), h.pop());
		h.clear();
		assertFalse(h.size() > 0);
	}
}
