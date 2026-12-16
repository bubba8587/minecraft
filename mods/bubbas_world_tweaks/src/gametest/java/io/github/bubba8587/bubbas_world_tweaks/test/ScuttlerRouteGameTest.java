// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerNetwork;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerTransit;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Scuttler Golem rune-addressed stations, AI walking, ceiling bounds, glow lifecycle, and blocked drop-offs. */
public class ScuttlerRouteGameTest {
	/** Ground-level barrel spots (y 1 on stone floor y 0), their 2x2 sculk patches (y 0), and ceiling blocks (y 4 = 3 above barrel). */
	static final BlockPos PICKUP = new BlockPos(3, 1, 3);
	static final BlockPos DROPOFF = new BlockPos(15, 0, 15);
	static final BlockPos DROPOFF_SPOT = DROPOFF.above();
	static final BlockPos PICKUP_CEILING = PICKUP.above(3);
	static final BlockPos DROPOFF_CEILING = DROPOFF_SPOT.above(3);
	static final BlockPos PICKUP_PATCH = new BlockPos(6, 0, 6);
	static final BlockPos DROPOFF_PATCH = new BlockPos(11, 0, 11);

	private static int nextPatchRune = 4;

	static void floor(GameTestHelper helper) {
		for (int x = 0; x < 20; x++) {
			for (int z = 0; z < 20; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
	}

	static void patch(GameTestHelper helper, BlockPos corner, Block block) {
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				helper.setBlock(corner.offset(dx, 0, dz), block);
			}
		}
	}

	/** Floor, a full pickup barrel under ceiling rune 0, matching empty drop-off under ceiling rune 0, carved patches if asked, and a golem. */
	static ScuttlerGolem route(GameTestHelper helper, boolean pickupPatch, boolean dropoffPatch) {
		ServerLevel level = helper.getLevel();
		TestScuttlerRunes.clearArea(helper.absolutePos(BlockPos.ZERO), 20);
		int patchRune = (nextPatchRune++ % 20) + 4;
		floor(helper);
		helper.setBlock(PICKUP, Blocks.BARREL);
		helper.setBlock(PICKUP_CEILING, Blocks.STONE);
		helper.setBlock(DROPOFF_CEILING, Blocks.STONE);
		if (pickupPatch) {
			patch(helper, PICKUP_PATCH, Blocks.SCULK);
			TestScuttlerRunes.carvePatch(level, helper.absolutePos(PICKUP_PATCH), patchRune);
		}
		if (dropoffPatch) {
			patch(helper, DROPOFF_PATCH, Blocks.SCULK);
			TestScuttlerRunes.carvePatch(level, helper.absolutePos(DROPOFF_PATCH), patchRune);
		}
		TestScuttlerRunes.carve(level, helper.absolutePos(PICKUP_CEILING), Direction.DOWN, 0);
		TestScuttlerRunes.carve(level, helper.absolutePos(DROPOFF_CEILING), Direction.DOWN, 0);

		BarrelBlockEntity barrel = helper.getBlockEntity(PICKUP, BarrelBlockEntity.class);
		for (int i = 0; i < barrel.getContainerSize(); i++) {
			barrel.setItem(i, new ItemStack(i == 0 ? Items.DIAMOND : Items.COBBLESTONE, 64));
		}
		ScuttlerGolem golem = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, PICKUP.east());
		if (pickupPatch) {
			golem.assignHomePatch(level, helper.absolutePos(PICKUP_PATCH));
		}
		return golem;
	}

	static boolean inTransit(GameTestHelper helper, ScuttlerGolem golem) {
		return ScuttlerTransit.get(helper.getLevel()).find(golem.getUUID()) != null;
	}

	static ScuttlerGolem live(GameTestHelper helper, ScuttlerGolem golem) {
		return helper.getLevel().getEntity(golem.getUUID()) instanceof ScuttlerGolem g ? g : null;
	}

	/** Patches at 5-block station range at both ends: walks to barrel, lifts, digs in, comes up, walks to drop-off, and home again. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 1500)
	public void walksToFarPatchesBothWays(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = route(helper, true, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in at the pickup patch"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null, "did not surface");
					BlockPos feet = g.blockPosition();
					boolean onPatch = false;
					for (int dx = 0; dx <= 1; dx++) {
						for (int dz = 0; dz <= 1; dz++) {
							onPatch |= feet.equals(helper.absolutePos(DROPOFF_PATCH.offset(dx, 1, dz)));
						}
					}
					helper.assertTrue(onPatch, "surfaced off the drop-off patch at " + feet + ", patch at " + helper.absolutePos(DROPOFF_PATCH));
				})
				.thenWaitUntil(() -> helper.assertBlockPresent(Blocks.BARREL, DROPOFF_SPOT))
				.thenExecute(() -> {
					BarrelBlockEntity barrel = helper.getBlockEntity(DROPOFF_SPOT, BarrelBlockEntity.class);
					helper.assertTrue(barrel.getItem(0).is(Items.DIAMOND) && barrel.getItem(0).getCount() == 64, "diamonds lost");
				})
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in at the drop-off patch"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null && g.phase() == ScuttlerGolem.State.IDLE && !g.isCarrying(), "not home and idle");
					helper.assertTrue(g.distanceToSqr(helper.absoluteVec(Vec3.atCenterOf(PICKUP_PATCH.above()))) <= 16.0, "idle away from home patch");
				})
				.thenSucceed();
	}

	/** Ceiling height (2-5 above floor barrel spot) and 5-block horizontal radius are enforced strictly. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 40)
	public void ceilingHeightAndRadiusBounds(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		TestScuttlerRunes.clearArea(helper.absolutePos(BlockPos.ZERO), 20);
		floor(helper);
		BlockPos p = new BlockPos(8, 0, 8);
		patch(helper, p, Blocks.SCULK);
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(p), 2);

		// Valid: height 2 (barrel y=1, ceiling y=3) at dist 2; height 5 (ceiling y=6) at dist 5.
		BlockPos cMin = new BlockPos(6, 3, 8);
		BlockPos cMax = new BlockPos(3, 6, 8);
		// Invalid: height 1 (ceiling y=2 touching barrel), height 6 (ceiling y=7), dist 6 (x=2, min patch x=8 -> dx=6).
		BlockPos cTooLow = new BlockPos(6, 2, 10);
		BlockPos cTooHigh = new BlockPos(6, 7, 6);
		BlockPos cTooFar = new BlockPos(2, 4, 8);
		for (BlockPos c : new BlockPos[] {cMin, cMax, cTooLow, cTooHigh, cTooFar}) {
			helper.setBlock(c, Blocks.STONE);
			TestScuttlerRunes.carve(level, helper.absolutePos(c), Direction.DOWN, 5);
		}

		List<ScuttlerStations.BarrelStation> stations = ScuttlerStations.barrelStations(level, helper.absolutePos(p));
		helper.assertTrue(stations.size() == 2, "expected 2 valid stations, got " + stations.size() + ": " + stations);
		helper.assertTrue(stations.stream().anyMatch(s -> s.ceiling().equals(helper.absolutePos(cMin)) && s.spot().equals(helper.absolutePos(new BlockPos(6, 1, 8)))),
				"height 2 station missing");
		helper.assertTrue(stations.stream().anyMatch(s -> s.ceiling().equals(helper.absolutePos(cMax)) && s.spot().equals(helper.absolutePos(new BlockPos(3, 1, 8)))),
				"height 5 / radius 5 station missing");
		helper.succeed();
	}

	/** Sculk patch requires all 4 runes carved; glows while partial/unlinked, dims once 4-rune partner & Scuttler exist, glows again if unstaffed. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 80)
	public void sculkRunesGlowUntilAssignedAndLinked(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		TestScuttlerRunes.clearArea(helper.absolutePos(BlockPos.ZERO), 20);
		floor(helper);
		BlockPos p1 = new BlockPos(3, 0, 3);
		BlockPos p2 = new BlockPos(12, 0, 12);
		patch(helper, p1, Blocks.SCULK);
		patch(helper, p2, Blocks.SCULK);

		// 1) Carve only 3 runes on patch 1: glows on dark sculk, not a complete address yet.
		TestScuttlerRunes.carve(level, helper.absolutePos(p1), Direction.UP, 7);
		TestScuttlerRunes.carve(level, helper.absolutePos(p1.offset(1, 0, 0)), Direction.UP, 9);
		TestScuttlerRunes.carve(level, helper.absolutePos(p1.offset(0, 0, 1)), Direction.UP, 11);
		helper.assertTrue(TestScuttlerRunes.isLit(helper.absolutePos(p1), Direction.UP), "partially carved sculk rune should glow");
		helper.assertTrue(ScuttlerStations.patchAddress(level, helper.absolutePos(p1)).isEmpty(), "3 runes should not form a complete patch address");

		// Carve the 4th rune on patch 1 and assign Scuttler (still no partner -> stays glowing).
		TestScuttlerRunes.carve(level, helper.absolutePos(p1.offset(1, 0, 1)), Direction.UP, 13);
		ScuttlerGolem golem = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, p1.above());
		golem.setNoAi(true);
		golem.assignHomePatch(level, helper.absolutePos(p1));
		helper.assertTrue(TestScuttlerRunes.isLit(helper.absolutePos(p1), Direction.UP), "unlinked 4-rune patch should stay glowing");

		// 2) Carve only 3 of the 4 matching runes on patch 2: still incomplete, both patches stay glowing!
		TestScuttlerRunes.carve(level, helper.absolutePos(p2), Direction.UP, 13);
		TestScuttlerRunes.carve(level, helper.absolutePos(p2.offset(1, 0, 0)), Direction.UP, 11);
		TestScuttlerRunes.carve(level, helper.absolutePos(p2.offset(0, 0, 1)), Direction.UP, 9);
		helper.assertTrue(TestScuttlerRunes.isLit(helper.absolutePos(p1), Direction.UP), "patch 1 should stay glowing until partner has all 4 runes");
		helper.assertTrue(TestScuttlerRunes.isLit(helper.absolutePos(p2), Direction.UP), "incomplete partner patch should glow");

		// 3) Carve the 4th matching rune on patch 2 (rotated order): both patches link and dim!
		TestScuttlerRunes.carve(level, helper.absolutePos(p2.offset(1, 0, 1)), Direction.UP, 7);
		helper.assertFalse(TestScuttlerRunes.isLit(helper.absolutePos(p1), Direction.UP), "patch 1 should dim once assigned and linked");
		helper.assertFalse(TestScuttlerRunes.isLit(helper.absolutePos(p2), Direction.UP), "patch 2 should dim once linked to a staffed patch");

		// 4) Remove Scuttler: both patches glow again!
		golem.discard();
		helper.assertTrue(TestScuttlerRunes.isLit(helper.absolutePos(p1), Direction.UP), "patch 1 should glow again when unstaffed");
		helper.assertTrue(TestScuttlerRunes.isLit(helper.absolutePos(p2), Direction.UP), "patch 2 should glow again when unstaffed");
		helper.succeed();
	}

	/** Strict 1-to-1 pairs: a 3rd patch carving a taken address is overwritten with an unused pattern after the grace delay unless edited away first. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 120)
	public void thirdPatchWithTakenAddressIsReassigned(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		TestScuttlerRunes.clearArea(helper.absolutePos(BlockPos.ZERO), 20);
		floor(helper);
		BlockPos p1 = new BlockPos(2, 0, 2);
		BlockPos p2 = new BlockPos(8, 0, 2);
		BlockPos p3 = new BlockPos(14, 0, 2);
		BlockPos p4 = new BlockPos(2, 0, 10);
		patch(helper, p1, Blocks.SCULK);
		patch(helper, p2, Blocks.SCULK);
		patch(helper, p3, Blocks.SCULK);
		patch(helper, p4, Blocks.SCULK);

		// Pair p1 and p2 on [4, 4, 4, 4].
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(p1), 4);
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(p2), 4);
		List<Integer> taken = List.of(4, 4, 4, 4);
		ScuttlerNetwork net = ScuttlerNetwork.get(level);
		helper.assertTrue(net.patch(helper.absolutePos(p1)) != null && net.patch(helper.absolutePos(p1)).address.equals(taken), "p1 should register");
		helper.assertTrue(net.patch(helper.absolutePos(p2)) != null && net.patch(helper.absolutePos(p2)).address.equals(taken), "p2 should register");

		// Carve p3 and p4 with the same taken address: neither registers immediately.
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(p3), 4);
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(p4), 4);
		helper.assertTrue(net.patch(helper.absolutePos(p3)) == null, "p3 should not register under a taken pair address");
		helper.assertTrue(net.patch(helper.absolutePos(p4)) == null, "p4 should not register under a taken pair address");

		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> {
					// Edit p4 within the grace window -> cancels conflict and registers its own address [4, 4, 4, 5].
					TestScuttlerRunes.carve(level, helper.absolutePos(p4), Direction.UP, 5);
					helper.assertTrue(net.patch(helper.absolutePos(p4)) != null
							&& net.patch(helper.absolutePos(p4)).address.equals(List.of(4, 4, 4, 5)),
							"p4 should cancel conflict and register once edited");
				})
				.thenIdle(WorldTweaksTuning.SCUTTLER_CONFLICT_DELAY_TICKS)
				.thenExecute(() -> {
					// p3 was left on the taken address -> overwritten with a fresh unused 4-rune address and lit.
					List<Integer> reassigned = ScuttlerStations.patchAddress(level, helper.absolutePos(p3));
					helper.assertTrue(reassigned.size() == 4, "p3 should have 4 runes after reassignment");
					helper.assertFalse(reassigned.equals(taken), "p3 should no longer have the taken address");
					helper.assertFalse(reassigned.equals(List.of(4, 4, 4, 5)), "p3 should not collide with p4's address");
					helper.assertTrue(net.patch(helper.absolutePos(p3)) != null
							&& net.patch(helper.absolutePos(p3)).address.equals(reassigned),
							"p3 should register under its reassigned address");
					helper.assertTrue(TestScuttlerRunes.isLit(helper.absolutePos(p3), Direction.UP), "reassigned p3 should glow");
					// Original pair and edited p4 remain intact.
					helper.assertTrue(net.patch(helper.absolutePos(p1)).address.equals(taken), "p1 should remain intact");
					helper.assertTrue(net.patch(helper.absolutePos(p2)).address.equals(taken), "p2 should remain intact");
					helper.assertTrue(net.patch(helper.absolutePos(p4)).address.equals(List.of(4, 4, 4, 5)), "p4 should remain intact");
				})
				.thenSucceed();
	}

	/** The drop-off stays blocked: it waits a while, brings the barrel back and sets it on the pickup, and won't lift it again until the drop-off is clear. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 2400)
	public void bringsTheBarrelBackFromABlockedDropoff(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = route(helper, true, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying(), "did not take the barrel"))
				.thenExecute(() -> helper.setBlock(DROPOFF_SPOT, Blocks.BARREL))
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null && g.phase() == ScuttlerGolem.State.WAITING && g.isCarrying(), "not waiting at the blocked drop-off");
				})
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never headed back with the barrel"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					helper.assertBlockPresent(Blocks.BARREL, PICKUP);
					BarrelBlockEntity barrel = helper.getBlockEntity(PICKUP, BarrelBlockEntity.class);
					helper.assertTrue(barrel.getItem(0).is(Items.DIAMOND) && barrel.getItem(0).getCount() == 64, "diamonds lost on the way back");
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null && !g.isCarrying() && !g.isReturning(), "still carrying after putting it back");
				})
				.thenIdle(60)
				.thenExecute(() -> {
					helper.assertBlockPresent(Blocks.BARREL, PICKUP);
					helper.setBlock(DROPOFF_SPOT, Blocks.AIR);
				})
				.thenWaitUntil(() -> helper.assertTrue(live(helper, golem) != null && live(helper, golem).isCarrying(), "did not take it again once the drop-off cleared"))
				.thenSucceed();
	}

	/** No carved patch by the pickup: it leaves the full barrel where it is; a carved patch placed later and it lifts it and digs in. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 600)
	public void waitsForAPatch(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = route(helper, false, true);
		for (int z = 0; z < 20; z++) {
			helper.setBlock(new BlockPos(9, 1, z), Blocks.STONE);
			helper.setBlock(new BlockPos(9, 2, z), Blocks.STONE);
		}
		int partnerRune = ScuttlerNetwork.get(level).patch(helper.absolutePos(DROPOFF_PATCH)).address.getFirst();
		helper.startSequence()
				.thenIdle(80)
				.thenExecute(() -> {
					helper.assertFalse(golem.isCarrying(), "lifted a barrel it has no patch to take through");
					helper.assertBlockPresent(Blocks.BARREL, PICKUP);
					patch(helper, PICKUP_PATCH, Blocks.SCULK);
					TestScuttlerRunes.carvePatch(level, helper.absolutePos(PICKUP_PATCH), partnerRune);
				})
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in once the patch was there"))
				.thenExecute(() -> ScuttlerTransit.get(helper.getLevel()).forget(golem.getUUID()))
				.thenSucceed();
	}

	/** The arrival patch is covered when it is due: it stays underground, and comes up once the patch is clear. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 900)
	public void staysUnderUntilThePatchIsClear(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = route(helper, true, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in"))
				.thenExecute(() -> {
					patch(helper, DROPOFF_PATCH.above(), Blocks.STONE);
					ScuttlerTransit.get(level).arriveNow(level, golem.getUUID());
				})
				.thenIdle(60)
				.thenExecute(() -> {
					helper.assertTrue(inTransit(helper, golem), "came up through a covered patch");
					patch(helper, DROPOFF_PATCH.above(), Blocks.AIR);
				})
				.thenWaitUntil(() -> helper.assertTrue(live(helper, golem) != null, "never came up once the patch was clear"))
				.thenExecute(() -> {
					ScuttlerGolem g = live(helper, golem);
					g.discard();
				})
				.thenSucceed();
	}

	@GameTest(maxTicks = 20)
	public void aDeliveredBarrelIsNotReadyAgainUntilItChanges(GameTestHelper helper) {
		BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
		ServerLevel level = helper.getLevel();
		level.setBlock(pos, Blocks.BARREL.defaultBlockState(), 3);
		BarrelBlockEntity barrel = (BarrelBlockEntity) level.getBlockEntity(pos);
		for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
			barrel.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		}
		helper.assertTrue(ScuttlerStations.isReady(level, pos), "a full barrel should be ready");
		ScuttlerStations.markDelivered(level, pos, barrel, true);
		helper.assertTrue(!ScuttlerStations.isReady(level, pos), "a barrel just delivered should not be ready to go again");
		level.setBlock(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
		helper.assertTrue(ScuttlerStations.isReady(level, pos), "power coming on should send a delivered barrel");
		ScuttlerStations.markDelivered(level, pos, barrel, true);
		helper.assertTrue(!ScuttlerStations.isReady(level, pos), "delivered while powered, it should wait");
		level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 3);
		helper.assertTrue(!ScuttlerStations.isReady(level, pos), "power going off should not send it");
		level.setBlock(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
		helper.assertTrue(ScuttlerStations.isReady(level, pos), "power coming back on should send it");
		ScuttlerStations.markDelivered(level, pos, barrel, true);
		barrel.setItem(0, new ItemStack(Items.DIRT, 64));
		helper.assertTrue(ScuttlerStations.isReady(level, pos), "changing contents should send a delivered barrel");
		helper.succeed();
	}
}
