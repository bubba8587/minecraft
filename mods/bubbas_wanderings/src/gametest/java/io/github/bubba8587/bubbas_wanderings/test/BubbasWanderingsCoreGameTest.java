// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Core suite (test-lite, specs/quality.md "Test suites"): one smoke test per main mechanic, bodies in SitesGameTest.
 * Objectives: specs/wanderings/README.md, "Milestone test objectives".
 */
public class BubbasWanderingsCoreGameTest {
	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void loneBlockPaysOnce(GameTestHelper helper) {
		new SitesGameTest().loneBlockPaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void digCentrePaysOnce(GameTestHelper helper) {
		new SitesGameTest().digCentrePaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void campfirePaysOnceWhenLit(GameTestHelper helper) {
		new SitesGameTest().campfirePaysOnceWhenLit(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20, skyAccess = true)
	public void surfacePlacesOnHilltops(GameTestHelper helper) {
		new SitesGameTest().surfacePlacesOnHilltops(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20, skyAccess = true)
	public void surfacePlacesDigOnFlatGround(GameTestHelper helper) {
		new SitesGameTest().surfacePlacesDigOnFlatGround(helper);
	}
}
