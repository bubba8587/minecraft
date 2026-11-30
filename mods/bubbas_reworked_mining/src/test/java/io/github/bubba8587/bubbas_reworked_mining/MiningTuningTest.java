// dte:C7
package io.github.bubba8587.bubbas_reworked_mining;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Unit tests: the tuning tables' shape, with no server. */
class MiningTuningTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void efficiencyRisesEveryLevelAndKeepsItsLastStepPastV() {
		for (int level = 1; level <= 7; level++) {
			assertTrue(MiningTuning.efficiency(level) > MiningTuning.efficiency(level - 1), "Efficiency " + level + " not stronger than " + (level - 1));
		}
		float step = MiningTuning.EFFICIENCY_MULTIPLIER[5] - MiningTuning.EFFICIENCY_MULTIPLIER[4];
		assertEquals(MiningTuning.EFFICIENCY_MULTIPLIER[5] + 2 * step, MiningTuning.efficiency(7), 1e-6);
		assertEquals(1.0F, MiningTuning.efficiency(0), "no Efficiency is x1");
	}

	@Test
	void sharesRunFromThePlateauDownToVanilla() {
		assertEquals(1.0F, MiningTuning.HAND_SHARE);
		assertTrue(MiningTuning.WOOD.share() >= MiningTuning.IRON.share() && MiningTuning.IRON.share() >= MiningTuning.DIAMOND.share());
		assertEquals(0.0F, MiningTuning.DIAMOND.share());
		assertTrue(MiningTuning.SOFT_PLATEAU < MiningTuning.STONE_PLATEAU && MiningTuning.STONE_PLATEAU < MiningTuning.DEEPSLATE_PLATEAU);
	}
}
