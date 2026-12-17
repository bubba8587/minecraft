// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Unit tests for Slime merge progression and weighted geode slime counts. */
class SlimeLogicTest {
	@Test
	void mergeChainUpgradesToLargestSlime() {
		assertEquals(2, SlimeMind.nextMergeSize(1));
		assertEquals(4, SlimeMind.nextMergeSize(2));
		assertEquals(SlimeTuning.LARGEST_SIZE, SlimeMind.nextMergeSize(4));
		assertEquals(-1, SlimeMind.nextMergeSize(SlimeTuning.LARGEST_SIZE));
		assertEquals(-1, SlimeMind.nextMergeSize(3));
	}

	@Test
	void moundEasesFromShellToNothing() {
		assertEquals(1.0, SlimeGeodeBlend.rise(5.0, 8.0, 8.0), "full rise under and at the shell");
		assertEquals(0.5, SlimeGeodeBlend.rise(12.0, 8.0, 8.0), 1e-6);
		assertEquals(0.0, SlimeGeodeBlend.rise(16.0, 8.0, 8.0));
		// Tallest rise (6 blocks at radius 9) climbs at most 1.5 blocks per block on the narrowest side
		for (double d = 9.0; d < 22.0; d++) {
			double reach = SlimeTuning.MOUND_REACH * (1.0 - SlimeTuning.MOUND_RAGGEDNESS);
			assertTrue(6.0 * (SlimeGeodeBlend.rise(d, 9.0, reach) - SlimeGeodeBlend.rise(d + 1.0, 9.0, reach)) <= 1.5, "walkable slope at " + d);
		}
	}

	@Test
	void moundLeavesTheMouthOpen() {
		for (int radius = SlimeTuning.GEODE_MIN_RADIUS; radius <= SlimeTuning.GEODE_MAX_RADIUS; radius++) {
			assertEquals(0.0, SlimeGeodeBlend.shoulder(-1.0, radius), "up to the widest point behind");
			assertEquals(-(radius / 3) - 1, SlimeGeodeBlend.shoulder(1.0, radius), "level with the mouth's sill in front");
		}
	}

	@Test
	void mudSeepThinsOut() {
		assertEquals(0.0, SlimeGeodeBlend.seepChance(0.0), "the shell itself is left alone");
		assertTrue(SlimeGeodeBlend.seepChance(0.5) > SlimeGeodeBlend.seepChance(3.0));
		assertEquals(0.0, SlimeGeodeBlend.seepChance(SlimeTuning.SEEP_REACH));
	}

	@Test
	void weightedSlimeCountMatchesInverseCap() {
		assertEquals(8, SlimeTuning.MAX_WEIGHTED_SLIMES);
		assertEquals(8, SlimeTuning.MAX_WEIGHTED_SLIMES / SlimeGeodes.slimeWeight(1), "max 8 Small");
		assertEquals(4, SlimeTuning.MAX_WEIGHTED_SLIMES / SlimeGeodes.slimeWeight(2), "max 4 Medium");
		assertEquals(2, SlimeTuning.MAX_WEIGHTED_SLIMES / SlimeGeodes.slimeWeight(4), "max 2 Large");
		assertEquals(1, SlimeTuning.MAX_WEIGHTED_SLIMES / SlimeGeodes.slimeWeight(SlimeTuning.LARGEST_SIZE), "max 1 Largest");
	}
}
