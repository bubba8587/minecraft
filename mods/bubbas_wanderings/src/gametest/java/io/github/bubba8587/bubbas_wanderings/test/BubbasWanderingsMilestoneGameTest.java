// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Milestone suite (specs/quality.md "Test suites"): worldgen of the water, bench and pattern sites; bodies in SitesGameTest. */
public class BubbasWanderingsMilestoneGameTest {
	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20, skyAccess = true)
	public void surfacePlacesWaterKinds(GameTestHelper helper) {
		new SitesGameTest().surfacePlacesWaterKinds(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20, skyAccess = true)
	public void surfacePlacesBenchAndPattern(GameTestHelper helper) {
		new SitesGameTest().surfacePlacesBenchAndPattern(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void everyBiomeConsidered(GameTestHelper helper) {
		new BiomeCoverageGameTest().everyBiomeConsidered(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void woodAndFlowersFollowTheBiome(GameTestHelper helper) {
		new BiomeCoverageGameTest().woodAndFlowersFollowTheBiome(helper);
	}
}
