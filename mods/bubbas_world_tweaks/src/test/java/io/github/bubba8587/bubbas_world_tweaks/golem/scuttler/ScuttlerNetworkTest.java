// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import org.junit.jupiter.api.Test;

/** Unit tests for ScuttlerNetwork's unused 2x2 pattern picker. */
class ScuttlerNetworkTest {
	@Test
	void picksFirstUnusedCuratedPatternAndFallsBackPastCuratedList() {
		Set<List<Integer>> used = new HashSet<>();
		int[] first = ScuttlerNetwork.pickUnusedPattern(used);
		assertNotNull(first);
		assertEquals(4, first.length);

		// Claim 40 consecutive picked patterns (past the curated list) and verify every pick is distinct and valid.
		for (int i = 0; i < 40; i++) {
			int[] pick = ScuttlerNetwork.pickUnusedPattern(used);
			assertNotNull(pick, "should still find an unused pattern at step " + i);
			List<Integer> sorted = List.of(pick[0], pick[1], pick[2], pick[3]).stream().sorted().toList();
			for (int r : sorted) {
				assertTrue(r >= 0 && r < WorldTweaksTuning.SCUTTLER_RUNE_COUNT, "rune out of range: " + r);
			}
			assertFalse(used.contains(sorted), "picked an already-used address at step " + i + ": " + sorted);
			used.add(sorted);
		}
	}
}
