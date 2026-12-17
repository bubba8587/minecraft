// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Core suite (test-lite, specs/quality.md "Test suites"): the smoke tests that run on every build and push, one per
 * main mechanic (each system in specs/STATUS.md). Each one runs a test whose body
 * lives with its siblings in a milestone class (the method there has no {@code @GameTest} of its own, so the full
 * suite runs it once); the annotation (environment, structure, ticks) is the one it had there. Everything else in this
 * source set is the milestone suite, registered only with -PmilestoneTests. Objectives: the "Milestone test objectives"
 * of specs/undead/README.md, creepers/README.md, endermen/README.md, drowned/README.md, mob-factory/README.md, graveyards.md, spiders/README.md and
 * monster-camps/README.md, wither-captain.md, soulfire.md, slimes.md.
 */
public class ReworkedMobsCoreGameTest {
	// Test isolation: registries that outlive a finished test's area
	static {
		TestCleanup.onAreaWipe(CampSites::forgetIn);
	}

	// --- sleepers and waking (specs/undead/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:hearing_walk", maxTicks = 100)
	public void walkingNearbyWakesSleeper(GameTestHelper helper) {
		new BubbasReworkedMobsGameTest().walkingNearbyWakesSleeper(helper);
	}

	// --- creepers (specs/creepers/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_speed", structure = CreeperGameTest.FIELD, maxTicks = 140)
	public void creeperSprintingNearbyStartlesWalkingDoesNot(GameTestHelper helper) {
		new CreeperGameTest().sprintingNearbyStartlesWalkingDoesNot(helper);
	}

	// --- endermen and cairns (specs/endermen/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_build", structure = EndermanGameTest.FIELD, maxTicks = 400)
	public void endermanBuilderDeliversCairnBlock(GameTestHelper helper) {
		new EndermanGameTest().builderEndermanDeliversCairnBlock(helper);
	}

	// --- graveyards (specs/graveyards.md) ---

	@GameTest(structure = EndermanGameTest.FIELD, maxTicks = 20)
	public void graveyardStonesWithoutNamesAndSleepers(GameTestHelper helper) {
		new GravesGameTest().yardHasStonesWithoutNamesAndSleepers(helper);
	}

	// --- drowned (specs/drowned/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_grab", structure = DrownedGameTest.FIELD, maxTicks = 300)
	public void drownedGrabsAndDragsToDeepWater(GameTestHelper helper) {
		new DrownedGameTest().grabsAndDragsToDeepWater(helper);
	}

	// --- Ancient Fabricators (specs/mob-factory/README.md) ---

	@GameTest(maxTicks = MobFactoryGameTest.SETTLE + MobFactoryGameTest.COUNT + 150)
	public void fabricatorSendsItUpAndItWakesReworked(GameTestHelper helper) {
		new MobFactoryGameTest().teleporterSendsItUpAndItWakesReworked(helper);
	}

	// --- spiders (specs/spiders/README.md) ---

	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 300)
	public void spiderSleeperDropsLatchesAndReelsUp(GameTestHelper helper) {
		new SpiderGameTest().sleeperDropsLatchesAndReelsUp(helper);
	}

	@GameTest(structure = SpiderLairGameTest.FIELD, skyAccess = true, maxTicks = 20)
	public void spiderLairWakesWithWebsAndItsGiant(GameTestHelper helper) {
		new SpiderLairGameTest().lairWakesWithWebsAndItsGiant(helper);
	}

	// --- monster camps (specs/monster-camps/README.md) ---

	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 80)
	public void campRosterAppearsWithALeader(GameTestHelper helper) {
		new CampsGameTest().rosterAppearsWithALeader(helper);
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

	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 60)
	public void outpostThroneHasASeatedBoss(GameTestHelper helper) {
		new BossPiglinGameTest().mediumOutpostHasASeatedBoss(helper);
	}

	// --- advancements (specs/advancements.md) ---

	@GameTest
	public void everyAdvancementLoads(GameTestHelper helper) {
		new AdvancementGameTest().everyAdvancementLoads(helper);
	}

	/** A watchtower lookout answers a hit with its bow from its post (the bow range patch runs here). */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 200)
	public void campLookoutFiresBackFromItsPost(GameTestHelper helper) {
		new CampMindsGameTest().watchtowerLookoutHoldsItsPostWhenShot(helper);
	}

	// --- vanilla tag parity (specs/quality.md "Vanilla tag parity") ---

	/** Our mob types sit in every vanilla tag their vanilla kin does: the Captain is undead, nest spiders arthropods, Soulfire Blazes hurt by frost. */
	@GameTest
	public void ourMobsShareTheirKinsVanillaTags(GameTestHelper helper) {
		java.util.Map<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<?>> kin = new java.util.HashMap<>();
		for (io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant v : io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant.values()) {
			kin.put(io.github.bubba8587.bubbas_reworked_mobs.registry.ModEntities.woken(v), net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
					.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(v.wokenId().substring("woken_".length()))));
		}
		kin.put(io.github.bubba8587.bubbas_reworked_mobs.captain.Captains.WITHER_CAPTAIN, net.minecraft.world.entity.EntityTypes.WITHER_SKELETON);
		kin.put(io.github.bubba8587.bubbas_reworked_mobs.captain.Captains.SOULFIRE_BLAZE, net.minecraft.world.entity.EntityTypes.BLAZE);
		kin.put(io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders.NEST_SPIDER, net.minecraft.world.entity.EntityTypes.SPIDER);
		kin.put(io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders.GIANT_SPIDER, net.minecraft.world.entity.EntityTypes.SPIDER);
		kin.put(io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglins.BOSS_PIGLIN, net.minecraft.world.entity.EntityTypes.PIGLIN_BRUTE);
		kin.put(io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglins.ZOMBIFIED_BOSS_PIGLIN, net.minecraft.world.entity.EntityTypes.ZOMBIFIED_PIGLIN);
		io.github.bubba8587.shared.test.VanillaTagParity.check(helper, "bubbas_reworked_mobs", kin, java.util.Set.of(), java.util.Map.of());
		helper.succeed();
	}

	// --- slimes (specs/slimes.md) ---

	@GameTest(structure = "bubbas_reworked_mobs-test:camp_field", maxTicks = 120)
	public void sameSizeSlimesMergeUpToLargestSlime(GameTestHelper helper) {
		new SlimeGeodeGameTest().sameSizeSlimesMergeUpToLargestSlime(helper);
	}
}
