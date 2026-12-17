// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Core suite (test-lite, specs/quality.md "Test suites"): one smoke test per main mechanic, bodies in the milestone
 * classes. Objectives: specs/world-tweaks/tests.md.
 */
public class BubbasWorldTweaksCoreGameTest {
	/** Lava: an erupting lava geyser lifts a player above it and speeds them up. */
	@GameTest(maxTicks = 600)
	public void hookFloatsAndCatchesInLava(GameTestHelper helper) {
		LavaFishingGameTest.fish(helper, Blocks.LAVA, LavaFishingGameTest.lavaItems());
	}

	@GameTest
	public void lavaGeyserLiftsAndBoosts(GameTestHelper helper) {
		new LavaGameTest().lavaGeyserLiftsAndBoosts(helper);
	}

	/** Biome bands: savanna, jungle and frozen shares on target; the live world uses the banded table. */
	@GameTest(maxTicks = 1)
	public void biomeSharesHitTheOwnersTargets(GameTestHelper helper) {
		new BiomeBandsGameTest().biomeSharesHitTheOwnersTargets(helper);
	}

	/** Advancements: every one loads. */
	@GameTest
	public void everyAdvancementLoads(GameTestHelper helper) {
		new AdvancementGameTest().everyAdvancementLoads(helper);
	}

	/** Stone generators: lava meeting water over bedrock makes cobbled deepslate. */
	@GameTest
	public void bedrockGeneratorMakesCobbledDeepslate(GameTestHelper helper) {
		helper.assertBlockPresent(Blocks.COBBLED_DEEPSLATE, StoneGeneratorGameTest.meet(helper, Blocks.BEDROCK, Blocks.WATER, false));
		helper.succeed();
	}

	/** Parasitic: a bite takes health and mends its item in proportion. */
	@GameTest
	public void parasiticBiteTradesHealthForDurability(GameTestHelper helper) {
		ParasiticGameTest.biteTradesHealthForDurability(helper);
	}

	/** Deep-sea fortress: vanilla fortress pieces placed with the swap are a flooded stone-brick fortress with a barrel and a guardian spawner. */
	@GameTest(structure = DeepseaTestPieces.ROOM)
	public void deepseaSwapBuildsASeaRoom(GameTestHelper helper) {
		DeepseaFortressGameTest.swapBuildsASeaRoom(helper);
	}

	/** Amethyst Golem: note blocks heard while recording are sung back in order and pitch, on a beat. */
	@GameTest(maxTicks = 60)
	public void amethystGolemRecordsAndSings(GameTestHelper helper) {
		AmethystGolemGameTest.recordsAndPlaysBack(helper);
	}

	/** Scuttler Golem: a full barrel is carried underground to the drop-off with its contents, and the golem comes home. */
	@GameTest(maxTicks = 600)
	public void scuttlerCarriesFullBarrel(GameTestHelper helper) {
		ScuttlerGolemGameTest.carriesFullBarrel(helper);
	}

	/** Stoker Golem: raw iron and coal from a chest are smelted and the ingot ends in a chest. */
	@GameTest(maxTicks = 1500)
	public void stokerSmeltsIronChestToChest(GameTestHelper helper) {
		StokerGolemGameTest.smeltsIronChestToChest(helper);
	}

	/** Soulfire Lava: regular lava meeting a Soulfire Lava source forms Crying Obsidian. */
	@GameTest
	public void soulfireLavaMakesCryingObsidian(GameTestHelper helper) {
		new SoulfireLavaGameTest().regularLavaMeetsSoulfireSourceMakesCryingObsidian(helper);
	}

	/** Our golems sit in every vanilla tag a golem does (fall damage immune); the Glimmer has no vanilla kin. */
	@GameTest
	public void ourMobsShareTheirKinsVanillaTags(GameTestHelper helper) {
		java.util.Map<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<?>> kin = java.util.Map.of(
				io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolems.AMETHYST_GOLEM, net.minecraft.world.entity.EntityTypes.IRON_GOLEM,
				io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolems.STOKER_GOLEM, net.minecraft.world.entity.EntityTypes.IRON_GOLEM,
				io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems.SCUTTLER_GOLEM, net.minecraft.world.entity.EntityTypes.IRON_GOLEM,
				io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems.TETHER_GOLEM, net.minecraft.world.entity.EntityTypes.IRON_GOLEM);
		io.github.bubba8587.shared.test.VanillaTagParity.check(helper, "bubbas_world_tweaks", kin,
				java.util.Set.of(io.github.bubba8587.bubbas_world_tweaks.glimmer.Glimmers.GLIMMER), java.util.Map.of());
		helper.succeed();
	}

	/** Inventory rows: 54 main slots, equipment in place, extra rows filled by pickups and shift-click, and saved. */
	@GameTest
	public void inventoryHasExtraRows(GameTestHelper helper) {
		InventoryRowsGameTest.slotsAndEquipment(helper);
	}

	@GameTest
	public void itemsReachExtraRows(GameTestHelper helper) {
		InventoryRowsGameTest.itemsReachExtraRows(helper);
	}

	@GameTest
	public void extraRowsSave(GameTestHelper helper) {
		InventoryRowsGameTest.extraRowsSave(helper);
	}

	/** Brewing Stand recipe book: a click on a brewable recipe moves its reagent and a bottle into the open stand. */
	@GameTest
	public void brewingBookFillsAStand(GameTestHelper helper) {
		BrewingBookGameTest.fillsAStand(helper);
	}
}
