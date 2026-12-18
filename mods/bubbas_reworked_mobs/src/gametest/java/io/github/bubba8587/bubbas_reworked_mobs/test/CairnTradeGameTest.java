// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.display.DisplayPlacement;
import io.github.bubba8587.bubbas_reworked_mobs.display.HandPlacing;
import io.github.bubba8587.bubbas_reworked_mobs.display.LootDisplayBlockEntity;
import io.github.bubba8587.bubbas_reworked_mobs.display.LootDisplays;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnSite;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnSites;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnTrades;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Trading at cairns and laying items on the ground. */
public class CairnTradeGameTest {
	/** An item on a cairn's trade pad is taken, and an answer is laid there; the answer isn't taken again. */
	@GameTest(structure = EndermanGameTest.FIELD, maxTicks = 20)
	public void tradePadTakesAndAnswers(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = EndermanGameTest.site(helper, new BlockPos(16, 1, 8), 1234L);
		site.buildAll(level);
		BlockPos spot = site.tradeSpot();
		helper.assertTrue(spot != null, "the cairn has no trade pad");
		helper.assertTrue(level.getBlockState(spot.below()).is(Blocks.PURPUR_BLOCK), "pad centre is " + level.getBlockState(spot.below()));
		helper.assertTrue(site.at(spot) == null, "the item spot is a design block");
		LootDisplays.place(level, spot, DisplayPlacement.GROUND, Direction.NORTH, new ItemStack(Items.ROTTEN_FLESH));
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.STARING, "no enderman came to stare" + ": " + tradeState(helper, site, spot));
		java.util.List<Enderman> takers = level.getEntitiesOfClass(Enderman.class, new AABB(spot).inflate(4.0),
				e -> e.entityTags().contains(CairnTrades.TAKER_TAG));
		helper.assertTrue(takers.size() == 1, takers.size() + " staring endermen");
		Enderman taker = takers.getFirst();
		net.minecraft.world.phys.Vec3 toItem = new net.minecraft.world.phys.Vec3(spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5)
				.subtract(taker.getEyePosition()).normalize();
		helper.assertTrue(taker.getViewVector(1.0F).dot(toItem) > 0.98, "the enderman isn't looking at the item: view " + taker.getViewVector(1.0F)
				+ ", to the item " + toItem);
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.STARING, "taken before the stare was over");
		helper.assertTrue(LootDisplays.hasItemAt(level, spot), "the item went while it stared");
		CairnTrades.hurryStare(level, site);
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.TAKEN, "the item wasn't taken");
		helper.assertFalse(LootDisplays.hasItemAt(level, spot), "the item still lies there");
		helper.assertFalse(taker.isAlive(), "the staring enderman stayed");
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.NONE, "answered before its time");
		CairnTrades.hurry(level, site);
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.ANSWERED, "no answer");
		helper.assertTrue(LootDisplays.hasItemAt(level, spot), "the answer isn't on the pad");
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.NONE, "the answer was taken back");
		LootDisplays.takeForMob(level, spot);
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.NONE, "an empty pad did something");
		EndermanGameTest.removeBuilt(level, site);
		helper.succeed();
	}

	/** On Peaceful no enderman can come: the offer is taken at once and the answer laid without a courier (no spawn-and-vanish loop). */
	@GameTest(environment = "bubbas_reworked_mobs-test:peaceful", structure = EndermanGameTest.FIELD, maxTicks = 20)
	public void onPeacefulTheTradeRunsWithoutEndermen(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = EndermanGameTest.site(helper, new BlockPos(16, 1, 8), 1234L);
		site.buildAll(level);
		BlockPos spot = site.tradeSpot();
		AABB around = new AABB(spot).inflate(8.0);
		LootDisplays.place(level, spot, DisplayPlacement.GROUND, Direction.NORTH, new ItemStack(Items.ROTTEN_FLESH));
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.TAKEN, "the offer wasn't taken at once");
		helper.assertTrue(level.getEntitiesOfClass(Enderman.class, around).isEmpty(), "an enderman came on Peaceful");
		CairnTrades.hurry(level, site);
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.ANSWERED, "no answer");
		helper.assertTrue(LootDisplays.hasItemAt(level, spot), "the answer isn't on the pad");
		helper.assertTrue(level.getEntitiesOfClass(Enderman.class, around).isEmpty(), "a courier came on Peaceful");
		EndermanGameTest.removeBuilt(level, site);
		helper.succeed();
	}

	/**
	 * Hitting the enderman staring at an offer breaks the trade off: it turns on the player (E4), the item stays on the
	 * pad, and a later check takes nothing.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_trade_hit", structure = EndermanGameTest.FIELD, maxTicks = 100)
	public void hittingTheStaringEndermanCallsTheTradeOff(GameTestHelper helper) {
		EndermanGameTest.keepLoaded(helper, 24, () -> staredAtThenHit(helper));
	}

	/** The trade as it stands, for a failure message: its step, the pad's offer, the endermen near the cairn. */
	static String tradeState(GameTestHelper helper, CairnSite site, BlockPos spot) {
		ServerLevel level = helper.getLevel();
		return "step " + CairnTrades.step(level, site) + ", offer on pad " + LootDisplays.hasItemAt(level, spot) + ", endermen near: "
				+ level.getEntitiesOfClass(Enderman.class, new AABB(site.origin()).inflate(24.0), e -> true).stream()
						.map(e -> io.github.bubba8587.shared.test.Explain.entity(helper, e) + (e.entityTags().contains(CairnTrades.TAKER_TAG) ? " (taker)" : "")).toList();
	}

	private static void staredAtThenHit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = EndermanGameTest.site(helper, new BlockPos(16, 1, 8), 1234L);
		site.buildAll(level);
		BlockPos spot = site.tradeSpot();
		LootDisplays.place(level, spot, DisplayPlacement.GROUND, Direction.NORTH, new ItemStack(Items.ROTTEN_FLESH));
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.STARING, "no enderman came to stare" + ": " + tradeState(helper, site, spot));
		Enderman taker = level.getEntitiesOfClass(Enderman.class, new AABB(spot).inflate(4.0), e -> e.entityTags().contains(CairnTrades.TAKER_TAG)).getFirst();
		net.minecraft.server.level.ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 4.5);
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		taker.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(taker.tickCount > 0, "the enderman never ticked, at " + taker.blockPosition() + ", entity ticking "
					+ level.isPositionEntityTicking(taker.blockPosition()));
			io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanMind mind = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanMind.of(taker);
			helper.assertTrue(!mind.is(io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanMind.State.TRADE),
					"still staring after a hit: " + io.github.bubba8587.shared.test.MobTrace.minds(taker));
			helper.assertTrue(taker.getTarget() == player, "a hit enderman should turn on its attacker, target " + taker.getTarget());
			CairnTrades.hurryStare(level, site);
			helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.NONE, "the trade went ahead" + ": " + tradeState(helper, site, spot));
			helper.assertTrue(LootDisplays.hasItemAt(level, spot), "the offer should stay on the pad" + ": " + tradeState(helper, site, spot));
			helper.assertFalse(taker.entityTags().contains(CairnTrades.TAKER_TAG), "the hit enderman should be an ordinary caretaker now" + ": " + tradeState(helper, site, spot));
			helper.succeed();
		});
	}

	/** A ward over the cairn mid-stare ends the stare at once: the enderman is a caretaker again and the item stays. */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_trade_hit", structure = EndermanGameTest.FIELD, maxTicks = 40)
	public void aWardEndsTheStare(GameTestHelper helper) {
		EndermanGameTest.keepLoaded(helper, 24, () -> wardedMidStare(helper));
	}

	private static void wardedMidStare(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = EndermanGameTest.site(helper, new BlockPos(16, 1, 8), 1234L);
		site.buildAll(level);
		BlockPos spot = site.tradeSpot();
		LootDisplays.place(level, spot, DisplayPlacement.GROUND, Direction.NORTH, new ItemStack(Items.ROTTEN_FLESH));
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.STARING, "no enderman came to stare" + ": " + tradeState(helper, site, spot));
		Enderman taker = level.getEntitiesOfClass(Enderman.class, new AABB(spot).inflate(4.0), e -> e.entityTags().contains(CairnTrades.TAKER_TAG)).getFirst();
		Object ward = new Object();
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanWards.remove(level, ward));
		helper.runAfterDelay(5, () -> io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanWards.put(level, ward, new AABB(site.origin()).inflate(20.0), 400));
		helper.runAfterDelay(8, () -> {
			helper.assertTrue(taker.tickCount > 0, "the enderman never ticked, at " + taker.blockPosition() + ", entity ticking "
					+ level.isPositionEntityTicking(taker.blockPosition()));
			io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanMind mind = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanMind.of(taker);
			helper.assertTrue(!mind.is(io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanMind.State.TRADE),
					"still staring into a ward: " + io.github.bubba8587.shared.test.MobTrace.minds(taker));
			helper.assertTrue(!taker.isNoAi() && taker.isAlive(), "the enderman should be free to walk" + ": " + tradeState(helper, site, spot));
			helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.NONE, "a warded pad trades" + ": " + tradeState(helper, site, spot));
			helper.assertFalse(taker.entityTags().contains(CairnTrades.TAKER_TAG), "the enderman should be an ordinary caretaker now" + ": " + tradeState(helper, site, spot));
			helper.assertTrue(LootDisplays.hasItemAt(level, spot), "the offer should stay on the pad" + ": " + tradeState(helper, site, spot));
			io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanWards.remove(level, ward);
			helper.assertTrue(CairnTrades.step(level, site) != CairnTrades.Step.NONE, "once the ward is gone the offer should trade again" + ": " + tradeState(helper, site, spot));
			helper.succeed();
		});
	}

	/** An answer due while something lies on the pad is laid beside it; what lies on the pad is a new offer. */
	@GameTest(structure = EndermanGameTest.FIELD, maxTicks = 20)
	public void answerForATakenPadLiesBesideIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = EndermanGameTest.site(helper, new BlockPos(16, 1, 8), 1234L);
		site.buildAll(level);
		BlockPos spot = site.tradeSpot();
		LootDisplays.place(level, spot, DisplayPlacement.GROUND, Direction.NORTH, new ItemStack(Items.ROTTEN_FLESH));
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.STARING, "no enderman came to stare" + ": " + tradeState(helper, site, spot));
		CairnTrades.hurryStare(level, site);
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.TAKEN, "the item wasn't taken");
		LootDisplays.place(level, spot, DisplayPlacement.GROUND, Direction.NORTH, new ItemStack(Items.BONE));
		CairnTrades.hurry(level, site);
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.ANSWERED, "no answer");
		helper.assertTrue(LootDisplays.hasItemAt(level, spot), "the second offer should still lie on the pad");
		int beside = 0;
		for (BlockPos at : BlockPos.betweenClosed(spot.offset(-2, -1, -2), spot.offset(2, 1, 2))) {
			if (!at.equals(spot) && LootDisplays.hasItemAt(level, at)) {
				beside++;
			}
		}
		int dropped = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(spot).inflate(2.0)).size();
		helper.assertTrue(beside == 1 || dropped > 0, "the answer should lie beside the pad: " + beside + " beside, " + dropped + " dropped");
		helper.assertTrue(CairnTrades.step(level, site) == CairnTrades.Step.STARING, "the second offer should be a new trade");
		helper.succeed();
	}

	/** Different cairns put their trade pads in different places around them, including nearby seeds; every form gets one. */
	@GameTest(maxTicks = 5)
	public void tradePadsSitInDifferentPlaces(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		java.util.Set<BlockPos> offsets = new java.util.HashSet<>();
		java.util.Set<io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnDesign.Form> forms = java.util.EnumSet.noneOf(
				io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnDesign.Form.class);
		java.util.Set<io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnDesign.Form> padded = java.util.EnumSet.noneOf(
				io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnDesign.Form.class);
		BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
		int seeds = 0;
		for (long seed : new long[] {11L, 22L, 33L, 44L, 1234L, 2026L, 7L, 8L, 9L, 10L}) {
			CairnSite site = CairnSites.addSite(level, origin, seed);
			var form = io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnDesign.formOf(seed);
			forms.add(form);
			if (site.tradeSpot() != null) {
				offsets.add(site.tradeSpot().subtract(origin));
				padded.add(form);
				seeds++;
			}
			CairnSites.removeSite(level, site);
		}
		helper.assertTrue(offsets.size() >= seeds - 1, "only " + offsets.size() + " pad places for " + seeds + " cairns: " + offsets);
		for (long i = 100; i < 2000 && padded.size() < 7; i++) {
			long seed = net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(i);
			var form =io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnDesign.formOf(seed);
			if (padded.contains(form)) {
				continue;
			}
			CairnSite site = CairnSites.addSite(level, origin, seed);
			forms.add(form);
			if (site.tradeSpot() != null) {
				padded.add(form);
			}
			CairnSites.removeSite(level, site);
		}
		helper.assertTrue(padded.size() == 7, "forms with a pad: " + padded);
		helper.succeed();
	}

	/** Every answer holds at least one real item, of many kinds; the rare discs and sniffer eggs can turn up. */
	@GameTest(maxTicks = 5)
	public void tradeTableAlwaysAnswers(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Enderman by = EntityTypes.ENDERMAN.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
		java.util.Set<net.minecraft.world.item.Item> seen = new java.util.HashSet<>();
		java.util.Set<net.minecraft.world.item.Item> rareDiscs = java.util.Set.of(Items.MUSIC_DISC_PIGSTEP, Items.MUSIC_DISC_OTHERSIDE, Items.MUSIC_DISC_RELIC,
				Items.MUSIC_DISC_CREATOR, Items.MUSIC_DISC_CREATOR_MUSIC_BOX, Items.MUSIC_DISC_PRECIPICE);
		int rolls = 2000;
		int discs = 0;
		int eggs = 0;
		for (int i = 0; i < rolls; i++) {
			java.util.List<ItemStack> rolled = CairnTrades.roll(level, by);
			helper.assertFalse(rolled.isEmpty() || rolled.stream().anyMatch(ItemStack::isEmpty), "an empty answer: " + rolled);
			ItemStack answer = rolled.getFirst();
			seen.add(answer.getItem());
			discs += rareDiscs.contains(answer.getItem()) ? 1 : 0;
			eggs += answer.is(Items.SNIFFER_EGG) ? 1 : 0;
		}
		helper.assertTrue(seen.size() > 15, "only " + seen.size() + " kinds of answer in " + rolls + " rolls");
		helper.assertTrue(discs > 0 && eggs > 0, discs + " rare discs and " + eggs + " sniffer eggs in " + rolls);
		helper.succeed();
	}

	/** A trade table another mod adds a pool to hands over every stack: the first is laid on the pad, the rest drop there. */
	@GameTest(structure = EndermanGameTest.FIELD, maxTicks = 5)
	public void extendedTradeTableHandsOverEveryStack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = EndermanGameTest.site(helper, new BlockPos(16, 1, 8), 1234L);
		site.buildAll(level);
		BlockPos spot = site.tradeSpot();
		helper.assertTrue(spot != null, "the cairn has no trade pad");
		Enderman by = EntityTypes.ENDERMAN.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
		java.util.List<ItemStack> rolled = CairnTrades.roll(level, by, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
				net.minecraft.resources.Identifier.fromNamespaceAndPath("bubbas_reworked_mobs-test", "cairn_trade_extended")));
		helper.assertTrue(rolled.size() == 2 && rolled.get(0).is(Items.EMERALD) && rolled.get(1).is(Items.PAPER), "the table rolled " + rolled);
		CairnTrades.handOver(level, site, spot, spot, null, rolled);
		helper.assertTrue(level.getBlockEntity(spot) instanceof LootDisplayBlockEntity d && d.getItem().is(Items.EMERALD), "the emerald isn't laid on the pad");
		java.util.List<net.minecraft.world.entity.item.ItemEntity> dropped = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
				new AABB(spot).inflate(2.0));
		helper.assertTrue(dropped.size() == 1 && dropped.getFirst().getItem().is(Items.PAPER), "dropped on the pad: " + dropped.stream().map(e -> e.getItem()).toList());
		dropped.forEach(e -> e.discard());
		LootDisplays.takeForMob(level, spot);
		EndermanGameTest.removeBuilt(level, site);
		helper.succeed();
	}

	/** A held item is laid on the ground as a display, one at a time, only over a floor. */
	@GameTest(structure = EndermanGameTest.FIELD, maxTicks = 5)
	public void heldItemLaysOnTheGround(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(4, 1, 4));
		ItemStack held = new ItemStack(Items.APPLE, 3);
		BlockPos onFloor = helper.absolutePos(new BlockPos(5, 1, 4));
		helper.assertTrue(HandPlacing.lay(level, zombie, onFloor, held), "nothing laid on the floor");
		helper.assertTrue(held.getCount() == 2, "the stack holds " + held.getCount());
		helper.assertTrue(level.getBlockEntity(onFloor) instanceof LootDisplayBlockEntity d && d.getItem().is(Items.APPLE) && d.getItem().getCount() == 1,
				"the display doesn't hold one apple");
		helper.assertFalse(HandPlacing.lay(level, zombie, onFloor, held), "laid on top of a display");
		helper.assertFalse(HandPlacing.lay(level, zombie, helper.absolutePos(new BlockPos(5, 6, 4)), held), "laid in mid-air");
		LootDisplays.takeForMob(level, onFloor);
		zombie.discard();
		helper.succeed();
	}
}
