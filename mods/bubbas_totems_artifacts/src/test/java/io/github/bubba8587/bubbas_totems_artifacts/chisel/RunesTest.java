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
		float carved = 2 * ChiselTuning.shade(0);
		float lit = 2 * ChiselTuning.shade(1);
		assertTrue(carved < 1.0F && carved > 0.6F, "a carved rune is its texel darkened slightly: " + carved);
		assertTrue(lit > 1.0F, "a lit rune's texel is brightened: " + lit);
		assertEquals(0.0F, ChiselTuning.glow(0), 1e-6, "no added light unless lit");
		assertTrue(ChiselTuning.glow(1) > 0.0F);
	}
}
