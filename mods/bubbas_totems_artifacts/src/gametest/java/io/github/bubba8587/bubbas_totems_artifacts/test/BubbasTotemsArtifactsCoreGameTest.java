// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Core suite (test-lite, specs/quality.md "Test suites"): the smoke tests that run on every build and push, one per
 * main mechanic. Each runs a test whose body lives with its siblings in a milestone class (no {@code @GameTest} of its
 * own there, so the full suite runs it once). Everything else is milestone, registered only with -PmilestoneTests.
 * Objectives: specs/totems-artifacts/tests.md, "Milestone test objectives".
 */
public class BubbasTotemsArtifactsCoreGameTest {
	/** Advancements: every one loads. */
	@GameTest
	public void everyAdvancementLoads(GameTestHelper helper) {
		new AdvancementGameTest().everyAdvancementLoads(helper);
	}

	/** Beginning loop advancements: reparented Space Before, weathered gate, Echoes, and haunted camp clear. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void beginningLoopAdvancementTriggers(GameTestHelper helper) {
		new AdvancementGameTest().beginningLoopAdvancementTriggers(helper);
	}

	/** Echoes: one spawns as its carrier, in their armour, with the Echo Sword, ghostly. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void echoMirrorsItsCarrier(GameTestHelper helper) {
		new EchoGameTest().echoMirrorsItsCarrier(helper);
	}

	/** Echo Sword: a player's hit echoes through armour and pulls toward them. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 80)
	public void echoStrikeFollowsThroughArmourAndPulls(GameTestHelper helper) {
		new EchoSwordGameTest().echoStrikeFollowsThroughArmourAndPulls(helper);
	}

	/** Echo Armor: a full set echoes a third back as true damage and pushes the wearer clear. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void fullSetEchoesAThirdAndPushesTheWearerAway(GameTestHelper helper) {
		new EchoArmorGameTest().fullSetEchoesAThirdAndPushesTheWearerAway(helper);
	}

	@GameTest
	public void sneakPlacesStatueAndBreakingGivesTotemBack(GameTestHelper helper) {
		new TotemStatueGameTest().sneakPlacesStatueAndBreakingGivesTotemBack(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void linkedStatuesWardTheirLoop(GameTestHelper helper) {
		new TotemStatueGameTest().linkedStatuesWardTheirLoop(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void chiselCyclesRunesAndBreakingClearsThem(GameTestHelper helper) {
		new ChiselGameTest().chiselCyclesRunesAndBreakingClearsThem(helper);
	}

	@GameTest(structure = TestSupport.NS + ":crypt_field", maxTicks = 60)
	public void runePanelOpensVaults(GameTestHelper helper) {
		new RelicMapsGameTest().runePanelOpensVaults(helper);
	}

	@GameTest(environment = "bubbas_totems_artifacts-test:talisman", structure = TestSupport.LANE, maxTicks = 40)
	public void sensesUndeadMobs(GameTestHelper helper) {
		new GraveTalismanGameTest().sensesUndeadMobs(helper);
	}

	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = TestSupport.FIELD, maxTicks = 60)
	public void heldTotemPulsesAndScaresMonsters(GameTestHelper helper) {
		new WardingGameTest().heldTotemPulsesAndScaresMonsters(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void keepingKeepsEverythingOnce(GameTestHelper helper) {
		new TotemsGameTest().keepingKeepsEverythingOnce(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 100)
	public void gatheringPullsNearbyItems(GameTestHelper helper) {
		new TotemsGameTest().gatheringPullsNearbyItems(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void fortificationStopsBlockDamage(GameTestHelper helper) {
		new TotemsGameTest().fortificationStopsBlockDamage(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void growthSpeedsUpCrops(GameTestHelper helper) {
		new TotemsGameTest().growthSpeedsUpCrops(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void seekingFindsAndRemembers(GameTestHelper helper) {
		new TotemsGameTest().seekingFindsAndRemembers(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void endLandingRules(GameTestHelper helper) {
		new BeginningEndGameTest().endLandingRules(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void herdingPastureKeepsLivestockIn(GameTestHelper helper) {
		new NewTotemsGameTest().herdingPastureKeepsLivestockIn(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 300)
	public void herdingWhistleCallsItsBoundMount(GameTestHelper helper) {
		new NewTotemsGameTest().herdingWhistleCallsItsBoundMount(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void clearSkiesKeepsRainOff(GameTestHelper helper) {
		new NewTotemsGameTest().clearSkiesKeepsRainOff(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void clearSkiesEndsStorms(GameTestHelper helper) {
		new NewTotemsGameTest().clearSkiesEndsStorms(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void northWindGustsGlidersOnly(GameTestHelper helper) {
		new NorthWindGameTest().usedWhileGlidingBoosts(helper);
	}

	@GameTest
	public void relicShredsCombineOnlySameNameAndSize(GameTestHelper helper) {
		new RelicMapsGameTest().shredsCombineOnlySameNameAndSize(helper);
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void fourteenRuneGateIgnitesAndCollapses(GameTestHelper helper) {
		new TheBeginningGameTest().fourteenRuneGateIgnitesAndCollapses(helper);
	}
}
