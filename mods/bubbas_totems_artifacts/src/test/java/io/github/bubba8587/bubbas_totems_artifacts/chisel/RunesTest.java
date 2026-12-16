// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Unit tests: the chisel's rune cycle and how runes fade with distance. */
class RunesTest {
	@Test
	void clicksCycleThroughEveryRuneThenBlank() {
		int rune = -1;
		for (int k = 0; k < ChiselTuning.RUNES; k++) {
			rune = Runes.next(rune, false);
			assertEquals(k, rune);
		}
		assertEquals(-1, Runes.next(rune, false), "past the last, blank");
		assertEquals(ChiselTuning.RUNES - 1, Runes.next(-1, true), "sneaking goes back, blank to the last");
		assertEquals(-1, Runes.next(0, true));
	}

	@Test
	void aPickedRuneCarvesInOneClickAndBlanksOnTheNext() {
		assertEquals(7, Runes.click(-1, 7, false), "blank to the picked rune");
		assertEquals(7, Runes.click(3, 7, true), "any other rune to the picked one, sneaking or not");
		assertEquals(-1, Runes.click(7, 7, false), "the picked rune again blanks it");
		assertEquals(Runes.next(3, false), Runes.click(3, ChiselPick.CYCLE, false), "no pick: cycles");
		assertEquals(Runes.next(3, true), Runes.click(3, ChiselPick.CYCLE, true));
		assertEquals(Runes.next(Runes.BLANK, false), Runes.click(Runes.BLANK, ChiselPick.CYCLE, false), "no pick on a blank face: the first rune");
	}

	@Test
	void noneClearsAnyRuneAndLeavesBlankBlank() {
		for (int rune = Runes.BLANK; rune < ChiselTuning.RUNES; rune++) {
			assertEquals(Runes.BLANK, Runes.click(rune, ChiselPick.NONE, false), "None on rune " + rune);
			assertEquals(Runes.BLANK, Runes.click(rune, ChiselPick.NONE, true), "None sneaking on rune " + rune);
		}
	}

	@Test
	void theLipSitsBelowAndRightOfTheStroke() {
		// A 1 x 2 vertical stroke.
		boolean[][] lip = RuneGroove.lip(new boolean[][] { { true, true } });
		assertTrue(!lip[0][0] && !lip[0][1], "never on the cut itself");
		assertTrue(lip[0][2], "below the stroke");
		assertTrue(lip[1][0] && lip[1][1] && lip[1][2], "right of it and the corner");
	}

	@Test
	void haloSurroundsCutPixelsWithSofterCorners() {
		boolean[][] dot = new boolean[][] { { true } };
		assertEquals(0.0, RuneGroove.haloOpacity(dot, 0, 0), 1e-6, "never on the cut itself");
		assertEquals(ChiselTuning.LIT_HALO_OPACITY, RuneGroove.haloOpacity(dot, 1, 0), 1e-6, "right");
		assertEquals(ChiselTuning.LIT_HALO_OPACITY, RuneGroove.haloOpacity(dot, -1, 0), 1e-6, "left");
		assertEquals(ChiselTuning.LIT_HALO_OPACITY, RuneGroove.haloOpacity(dot, 0, 1), 1e-6, "below");
		assertEquals(ChiselTuning.LIT_HALO_OPACITY, RuneGroove.haloOpacity(dot, 0, -1), 1e-6, "above");
		assertEquals(ChiselTuning.LIT_HALO_CORNER_OPACITY, RuneGroove.haloOpacity(dot, 1, 1), 1e-6, "diagonal corner");
		assertEquals(ChiselTuning.LIT_HALO_CORNER_OPACITY, RuneGroove.haloOpacity(dot, -1, -1), 1e-6, "top-left corner");
		assertEquals(0.0, RuneGroove.haloOpacity(dot, 2, 0), 1e-6, "two pixels away");
	}

	@Test
	void runesFadeOnlyNearTheDrawRange() {
		assertEquals(1.0F, ChiselTuning.strength(ChiselTuning.FADE_START), 1e-6);
		assertEquals(0.0F, ChiselTuning.strength(ChiselTuning.DRAW_RANGE), 1e-6);
		float last = 2.0F;
		for (double d = 0; d <= ChiselTuning.DRAW_RANGE; d += 0.5) {
			assertTrue(ChiselTuning.strength(d) <= last, "never stronger going away, at " + d);
			last = ChiselTuning.strength(d);
		}
	}
}
