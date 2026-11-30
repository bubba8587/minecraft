// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Core suite (test-lite, specs/quality.md "Test suites"): the smoke tests that run on every build and push, one per
 * main mechanic, plus the api/Sleepers contract Bubba's Totems & Artifacts relies on. Each one runs a test whose body
 * lives with its siblings in a milestone class (the method there has no {@code @GameTest} of its own, so the full
 * suite runs it once); the annotation (environment, structure, ticks) is the one it had there. Everything else in this
 * source set is the milestone suite, registered only with -PmilestoneTests. Objectives: the "Milestone test objectives"
 * of specs/undead/README.md, creepers/README.md, endermen/README.md, drowned.md, mob-factory/README.md, graveyards.md, spiders/README.md and
 * monster-camps/README.md, wither-captain.md, soulfire.md.
 */
public class ReworkedMobsCoreGameTest {
	// --- sleepers and waking (specs/undead/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:hearing_walk", maxTicks = 100)
	public void walkingNearbyWakesSleeper(GameTestHelper helper) {
		new BubbasReworkedMobsGameTest().walkingNearbyWakesSleeper(helper);
	}

	/** The API contract another mod relies on (Totem of Warding, Grave Talisman). */
	@GameTest(environment = "bubbas_reworked_mobs-test:warding_bell", structure = "bubbas_reworked_mobs-test:hearing_field", maxTicks = 20)
	public void apiCalmsSensesAndKeepsSleepersAsleep(GameTestHelper helper) {
		new SleeperCalmGameTest().apiCalmsSensesAndKeepsSleepersAsleep(helper);
	}

	// --- loot on display (specs/undead/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:grab_loot", maxTicks = 40)
	public void wakePrefersAWeaponOverACloserOtherItem(GameTestHelper helper) {
		new GrabLootGameTest().wakePrefersAWeaponOverACloserOtherItem(helper);
	}

	// --- undead variants (specs/undead/README.md) ---

	@GameTest(maxTicks = 40)
	public void huskBurstsOutOfSandAndBlinds(GameTestHelper helper) {
		new UndeadVariantsGameTest().huskBurstsOutOfSandAndBlinds(helper);
	}

	// --- creepers (specs/creepers/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_speed", structure = CreeperGameTest.FIELD, maxTicks = 140)
	public void creeperSprintingNearbyStartlesWalkingDoesNot(GameTestHelper helper) {
		new CreeperGameTest().sprintingNearbyStartlesWalkingDoesNot(helper);
	}

	@GameTest(maxTicks = 20, skyAccess = true)
	public void biomeCreepersKeepTheirSkins(GameTestHelper helper) {
		new BiomeCreeperGameTest().birchAndDesertCreepersKeepTheirSkins(helper);
	}

	// --- endermen and cairns (specs/endermen/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_build", structure = EndermanGameTest.FIELD, maxTicks = 400)
	public void endermanBuilderDeliversCairnBlock(GameTestHelper helper) {
		new EndermanGameTest().builderEndermanDeliversCairnBlock(helper);
	}

	@GameTest(structure = EndermanGameTest.FIELD, maxTicks = 20)
	public void cairnTradePadTakesAndAnswers(GameTestHelper helper) {
		new CairnTradeGameTest().tradePadTakesAndAnswers(helper);
	}

	// --- graveyards (specs/graveyards.md) ---

	@GameTest(structure = EndermanGameTest.FIELD, maxTicks = 20)
	public void graveyardStonesWithoutNamesAndSleepers(GameTestHelper helper) {
		new GravesGameTest().yardHasStonesWithoutNamesAndSleepers(helper);
	}

	// --- drowned (specs/drowned.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_grab", structure = DrownedGameTest.FIELD, maxTicks = 300)
	public void drownedGrabsAndDragsToDeepWater(GameTestHelper helper) {
		new DrownedGameTest().grabsAndDragsToDeepWater(helper);
	}

	// --- Ancient Fabricators (specs/mob-factory/README.md); body in MobFactoryGameTest ---

	@GameTest(maxTicks = MobFactoryGameTest.SETTLE + MobFactoryGameTest.COUNT + 150)
	public void fabricatorSendsItUpAndItWakesReworked(GameTestHelper helper) {
		new MobFactoryGameTest().teleporterSendsItUpAndItWakesReworked(helper);
	}

	// --- spiders (specs/spiders/README.md) ---

	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 300)
	public void spiderSleeperDropsLatchesAndReelsUp(GameTestHelper helper) {
		new SpiderGameTest().sleeperDropsLatchesAndReelsUp(helper);
	}

	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM)
	public void spunWebHitsOnlyTheStrands(GameTestHelper helper) {
		new GiantSpiderGameTest().webHitsOnlyTheStrands(helper);
	}

	/** Its own environment: test environments run as separate batches, so no neighbouring test's giant is in its 2x2 chunks. */
	@GameTest(environment = "bubbas_reworked_mobs-test:spider_territory_claim", structure = SpiderGameTest.ROOM)
	public void giantClaimsATerritoryOthersCantWebIn(GameTestHelper helper) {
		new SpiderTerritoryGameTest().claimsATerritoryOthersCantWebIn(helper);
	}

	// --- monster camps (specs/monster-camps/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, maxTicks = 80)
	public void campRosterAppearsWithALeader(GameTestHelper helper) {
		new CampsGameTest().rosterAppearsWithALeader(helper);
	}

	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, maxTicks = 5)
	public void campPatrolSpawnsWithABannerLeader(GameTestHelper helper) {
		new CampPatrolsGameTest().patrolSpawnsFromAnArmedCamp(helper);
	}

	@GameTest(structure = CampsGameTest.FIELD, maxTicks = 60)
	public void traderArrivesAtAPostWithLlamasPenned(GameTestHelper helper) {
		new TraderPostGameTest().traderArrivesWithLlamasPenned(helper);
	}

	// --- Soulfire (specs/soulfire.md) ---

	@GameTest(maxTicks = 60)
	public void soulCampfireSetsSoulBurning(GameTestHelper helper) {
		new SoulfireGameTest().soulCampfireSetsSoulBurning(helper);
	}

	// --- the Wither Captain (specs/wither-captain.md) ---

	@GameTest(maxTicks = 120)
	public void captainSummonsWhenItFightsAPlayer(GameTestHelper helper) {
		new CaptainGameTest().summonsWhenItFightsAPlayer(helper);
	}

	// --- the Boss Piglin (specs/boss-piglin.md) ---

	@GameTest(structure = CampsGameTest.FIELD, maxTicks = 60)
	public void outpostThroneHasASeatedBoss(GameTestHelper helper) {
		new BossPiglinGameTest().mediumOutpostHasASeatedBoss(helper);
	}
}
