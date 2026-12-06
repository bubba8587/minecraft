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
	void runesGlowCloseAndAreInkFar() {
		assertEquals(ChiselTuning.GLOW, ChiselTuning.glow(0), 1e-6);
		assertEquals(ChiselTuning.GLOW, ChiselTuning.glow(ChiselTuning.GLOW_RANGE), 1e-6);
		assertEquals(0.0F, ChiselTuning.glow(ChiselTuning.FADE_RANGE), 1e-6, "no glow far off");
		assertEquals(ChiselTuning.INK_FAR, ChiselTuning.ink(ChiselTuning.DRAW_RANGE), 1e-6, "far runes stay faint ink");
		assertEquals(ChiselTuning.INK_NEAR, ChiselTuning.ink(0), 1e-6);
		float glow = 2.0F;
		float ink = -1.0F;
		for (double d = 0; d <= ChiselTuning.FADE_RANGE; d += 0.5) {
			assertTrue(ChiselTuning.glow(d) <= glow, "the glow never brightens going away, at " + d);
			assertTrue(ChiselTuning.ink(d) >= ink, "the ink never fades going away, at " + d);
			glow = ChiselTuning.glow(d);
			ink = ChiselTuning.ink(d);
		}
	}
}
