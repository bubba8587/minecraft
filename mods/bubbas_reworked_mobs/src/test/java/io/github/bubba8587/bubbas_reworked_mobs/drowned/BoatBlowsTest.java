// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.drowned;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Unit tests: how many blows on the hull break a boat, by vanilla's boat damage rules (specs/drowned/mind.md). */
class BoatBlowsTest {
	@Test
	void aBoatBreaksOnTheFourthBlow() {
		assertEquals(4, DrownedTuning.boatBlows(DrownedTuning.BOAT_HIT_DAMAGE, DrownedTuning.BOAT_HIT_INTERVAL));
	}

	@Test
	void theBlowsOutpaceTheBoatMending() {
		assertTrue(DrownedTuning.BOAT_HIT_DAMAGE * 10.0F > DrownedTuning.BOAT_HIT_INTERVAL, "each blow must add more than the hull mends before the next");
		assertTrue(DrownedTuning.boatBlows(DrownedTuning.BOAT_HIT_DAMAGE, DrownedTuning.BOAT_HIT_INTERVAL) > 1, "never in one blow: the first is the warning");
	}
}
