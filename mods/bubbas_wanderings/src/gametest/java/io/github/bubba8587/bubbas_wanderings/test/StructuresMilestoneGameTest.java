// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Milestone: each structure kind builds whole (bodies in StructureSitesGameTest). */
public class StructuresMilestoneGameTest {
	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 40)
	public void lookThroughPlaced(GameTestHelper helper) {
		new StructureSitesGameTest().lookThroughPlaced(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 200)
	public void wishingWellBuilt(GameTestHelper helper) {
		new StructureSitesGameTest().wishingWellBuilt(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 40)
	public void flagpoleBuilt(GameTestHelper helper) {
		new StructureSitesGameTest().flagpoleBuilt(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 40)
	public void glideRingBuilt(GameTestHelper helper) {
		new StructureSitesGameTest().glideRingBuilt(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void siteBuildLeavesNoPendingBlockEntities(GameTestHelper helper) {
		new StructureSitesGameTest().siteBuildLeavesNoPendingBlockEntities(helper);
	}
}
