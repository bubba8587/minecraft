// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import java.util.Arrays;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BeginningPatternsTest {
	@Test
	void patternsAreDeterministicAndDistinctAcrossDimensions() {
		long seed = 20261217L;
		int[] ow = BeginningPatterns.pattern(seed, DimensionSlot.OVERWORLD);
		int[] ow2 = BeginningPatterns.pattern(seed, DimensionSlot.OVERWORLD);
		int[] nether = BeginningPatterns.pattern(seed, DimensionSlot.NETHER);
		int[] end = BeginningPatterns.pattern(seed, DimensionSlot.END);
		int[] sift = BeginningPatterns.pattern(seed, DimensionSlot.SIFT);

		assertEquals(14, ow.length);
		assertTrue(Arrays.equals(ow, ow2));
		assertFalse(Arrays.equals(ow, nether));
		assertFalse(Arrays.equals(ow, end));
		assertFalse(Arrays.equals(nether, end));
		assertFalse(Arrays.equals(end, sift));
		for (int r : ow) {
			assertTrue(r >= 0 && r < ChiselTuning.RUNES);
		}
	}

	@Test
	void matchesForwardAndMirroredAndRejectsMismatch() {
		int[] pattern = BeginningPatterns.pattern(42L, DimensionSlot.OVERWORLD);
		assertTrue(BeginningPatterns.matches(pattern.clone(), pattern));

		// Horizontally mirrored (u -> 3 - u).
		int[] mirrorOrder = { 3, 2, 1, 0, 7, 8, 9, 4, 5, 6, 13, 12, 11, 10 };
		int[] mirrored = new int[14];
		for (int i = 0; i < 14; i++) {
			mirrored[i] = pattern[mirrorOrder[i]];
		}
		assertTrue(BeginningPatterns.matches(mirrored, pattern));

		int[] wrong = pattern.clone();
		wrong[0] = (wrong[0] + 1) % ChiselTuning.RUNES;
		assertFalse(BeginningPatterns.matches(wrong, pattern));
	}

	@Test
	void ruinedMaskKeepsFiveToSevenSlots() {
		for (long s = 0; s < 50; s++) {
			boolean[] mask = BeginningPatterns.ruinedMask(s * 918273L);
			int count = 0;
			for (boolean b : mask) {
				if (b) {
					count++;
				}
			}
			assertTrue(count >= BeginningTuning.RUINED_MIN_RUNES && count <= BeginningTuning.RUINED_MAX_RUNES,
					"count=" + count);
		}
	}
}
