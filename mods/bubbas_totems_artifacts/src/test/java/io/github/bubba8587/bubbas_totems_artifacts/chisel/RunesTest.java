// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Unit tests: the chisel's rune cycle and the rune's shade, carved and lit. */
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
	void carvedRunesDarkenAndLitOnesBrighten() {
		assertTrue(ChiselTuning.shade(0, 1) < 0.5F, "a carved rune darkens its block");
		assertTrue(ChiselTuning.shade(1, 1) > 0.5F, "a lit rune brightens it");
		assertEquals(0.0F, ChiselTuning.glow(0, 1), 1e-6, "no added light unless lit");
		assertEquals(0.5F, ChiselTuning.shade(1, ChiselTuning.strength(ChiselTuning.DRAW_RANGE)), 1e-6, "gone by the draw range");
		assertEquals(1.0F, ChiselTuning.strength(ChiselTuning.FADE_START), 1e-6);
		float last = 2.0F;
		for (double d = 0; d <= ChiselTuning.DRAW_RANGE; d += 0.5) {
			assertTrue(ChiselTuning.strength(d) <= last, "never stronger going away, at " + d);
			last = ChiselTuning.strength(d);
		}
	}
}
