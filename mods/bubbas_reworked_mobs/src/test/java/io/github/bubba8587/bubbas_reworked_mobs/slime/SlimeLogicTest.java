// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
	void weightedSlimeCountMatchesInverseCap() {
		assertEquals(8, SlimeTuning.MAX_WEIGHTED_SLIMES);
		assertEquals(8, SlimeTuning.MAX_WEIGHTED_SLIMES / SlimeGeodes.slimeWeight(1), "max 8 Small");
		assertEquals(4, SlimeTuning.MAX_WEIGHTED_SLIMES / SlimeGeodes.slimeWeight(2), "max 4 Medium");
		assertEquals(2, SlimeTuning.MAX_WEIGHTED_SLIMES / SlimeGeodes.slimeWeight(4), "max 2 Large");
		assertEquals(1, SlimeTuning.MAX_WEIGHTED_SLIMES / SlimeGeodes.slimeWeight(SlimeTuning.LARGEST_SIZE), "max 1 Largest");
	}
}
