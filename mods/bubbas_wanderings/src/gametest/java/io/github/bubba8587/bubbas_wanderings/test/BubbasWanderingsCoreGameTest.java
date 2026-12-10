// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import io.github.bubba8587.bubbas_wanderings.site.Site;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Core suite (test-lite, specs/quality.md "Test suites"): one smoke test per main mechanic, bodies in SitesGameTest.
 * Objectives: specs/wanderings/tests.md.
 */
public class BubbasWanderingsCoreGameTest {
	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void loneBlockPaysOnce(GameTestHelper helper) {
		new SitesGameTest().loneBlockPaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void sitesOnOneBlockAllPayAndAreForgotten(GameTestHelper helper) {
		new SitesGameTest().sitesOnOneBlockAllPayAndAreForgotten(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void benchAcrossAChunkBorderPays(GameTestHelper helper) {
		new SitesGameTest().benchAcrossAChunkBorderPays(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void solvedSiteSurvivesAChunkSaveAndLoad(GameTestHelper helper) {
		new SitesGameTest().solvedSiteSurvivesAChunkSaveAndLoad(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void solvesCountTowardTheChecklist(GameTestHelper helper) {
		new SitesGameTest().solvesCountTowardTheChecklist(helper);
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

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void mushroomRingPaysOnceWhenStoodIn(GameTestHelper helper) {
		new SitesGameTest().ringPaysOnceWhenStoodIn(helper, Site.Kind.MUSHROOM_RING, Blocks.RED_MUSHROOM);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void flowerRingPaysOnceWhenStoodIn(GameTestHelper helper) {
		new SitesGameTest().ringPaysOnceWhenStoodIn(helper, Site.Kind.FLOWER_RING, Blocks.CORNFLOWER);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void standingStonePaysOnce(GameTestHelper helper) {
		new SitesGameTest().standingStonePaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void trilithonPaysOnce(GameTestHelper helper) {
		new SitesGameTest().trilithonPaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void twinBouldersPayOnce(GameTestHelper helper) {
		new SitesGameTest().twinBouldersPayOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20, skyAccess = true)
	public void surfacePlacesStonesAndRings(GameTestHelper helper) {
		new SitesGameTest().surfacePlacesStonesAndRings(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void wanderiteBlockLikeEmerald(GameTestHelper helper) {
		new SitesGameTest().wanderiteBlockLikeEmerald(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void vanillaTraderShowsThreeWanderiteTrades(GameTestHelper helper) {
		new TradesGameTest().vanillaTraderShowsThreeWanderiteTrades(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void lilyDivePaysOnce(GameTestHelper helper) {
		new SitesGameTest().lilyDivePaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void steppingStonesPayOnce(GameTestHelper helper) {
		new SitesGameTest().steppingStonesPayOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void flowerPotsPayOnce(GameTestHelper helper) {
		new SitesGameTest().flowerPotsPayOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void patternPaysOnce(GameTestHelper helper) {
		new SitesGameTest().patternPaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void campfireInCaveRoom(GameTestHelper helper) {
		new SitesGameTest().campfireInCaveRoom(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 80)
	public void runePatternPaysOnce(GameTestHelper helper) {
		new SitesGameTest().runePatternPaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 120)
	public void wishingWellPaysOnce(GameTestHelper helper) {
		new StructureSitesGameTest().wishingWellPaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void flagpolePaysOnce(GameTestHelper helper) {
		new StructureSitesGameTest().flagpolePaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void lookThroughPaysOnce(GameTestHelper helper) {
		new StructureSitesGameTest().lookThroughPaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void offeringPedestalsPayOnce(GameTestHelper helper) {
		new SitesGameTest().offeringPedestalsPayOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 80)
	public void runeMonolithPaysOnce(GameTestHelper helper) {
		new SitesGameTest().runeMonolithPaysOnce(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void hangingBellPaysOnPlayer(GameTestHelper helper) {
		new SitesGameTest().hangingBellPaysOnPlayer(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void glideArchAndCoursePayOnce(GameTestHelper helper) {
		new StructureSitesGameTest().glideArchAndCoursePayOnce(helper);
	}

	/** Our wanderers sit in every vanilla tag the wandering trader does. */
	@GameTest
	public void ourMobsShareTheirKinsVanillaTags(GameTestHelper helper) {
		java.util.Map<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<?>> kin = java.util.Map.of(
				io.github.bubba8587.bubbas_wanderings.wanderer.Wanderers.WANDERING_EXPLORER, net.minecraft.world.entity.EntityTypes.WANDERING_TRADER,
				io.github.bubba8587.bubbas_wanderings.wanderer.Wanderers.WANDERING_APOTHECARY, net.minecraft.world.entity.EntityTypes.WANDERING_TRADER,
				io.github.bubba8587.bubbas_wanderings.wanderer.Wanderers.WANDERING_DROVER, net.minecraft.world.entity.EntityTypes.WANDERING_TRADER);
		io.github.bubba8587.shared.test.VanillaTagParity.check(helper, "bubbas_wanderings", kin, java.util.Set.of(), java.util.Map.of());
		helper.succeed();
	}
}
