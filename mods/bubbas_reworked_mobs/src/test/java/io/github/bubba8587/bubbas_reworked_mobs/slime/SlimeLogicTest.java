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
	void weightedSlimeCountMatchesMergeEquivalents() {
		assertEquals(1, SlimeGeodes.slimeWeight(1));
		assertEquals(2, SlimeGeodes.slimeWeight(2));
		assertEquals(4, SlimeGeodes.slimeWeight(4));
		assertEquals(8, SlimeGeodes.slimeWeight(SlimeTuning.LARGEST_SIZE));
	}
}
