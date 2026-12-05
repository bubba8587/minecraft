// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.soulfire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Unit tests: Phasing blindness scales its fades to the effect's length (specs/soulfire.md). */
class PhasingBlindnessTest {
	@Test
	void everyLengthIsFullyBlindForMostOfItsTime() {
		for (int total : new int[] {20, 60, 200, 1200, 12000}) {
			int blind = 0;
			for (int t = 0; t <= total; t++) {
				if (SoulfireTuning.phasingBlindness(total, t, false) >= 1.0F) {
					blind++;
				}
			}
			assertTrue(blind >= total * 0.79, total + " ticks of Phasing were fully blind for only " + blind);
			assertEquals(0.0F, SoulfireTuning.phasingBlindness(total, total, false), 1.0e-4F, "sight is back as it ends");
		}
	}

	@Test
	void fadesAreCappedAndRenewedPhasingSkipsTheFadeIn() {
		assertEquals(1.0F, SoulfireTuning.phasingBlindness(60, 3, false), 1.0e-4F, "a Ghost Puffer is blind by tick 3");
		assertEquals(1.0F, SoulfireTuning.phasingBlindness(200, 10, false), 1.0e-4F, "an Eye of the Soul is blind by tick 10");
		assertEquals(1.0F, SoulfireTuning.phasingBlindness(12000, 10, false), 1.0e-4F, "a long Phasing still fades in within 10 ticks");
		assertEquals(1.0F, SoulfireTuning.phasingBlindness(12000, 12000 - 40, false), 1.0e-4F, "and fades out only over its last 40");
		assertEquals(1.0F, SoulfireTuning.phasingBlindness(200, 0, true), 1.0e-4F, "renewed while running, there is no flash of sight");
	}
}
