// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes;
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
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.storage.TagValueOutput;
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
		int[] address = TestScuttlerRunes.uniqueAddress();
		floor(helper);
		helper.setBlock(PICKUP, Blocks.BARREL);
		helper.setBlock(PICKUP_CEILING, Blocks.STONE);
		helper.setBlock(DROPOFF_CEILING, Blocks.STONE);
		if (pickupPatch) {
			patch(helper, PICKUP_PATCH, Blocks.SCULK);
			TestScuttlerRunes.carvePatch(level, helper.absolutePos(PICKUP_PATCH), address);
		}
		if (dropoffPatch) {
			patch(helper, DROPOFF_PATCH, Blocks.SCULK);
			TestScuttlerRunes.carvePatch(level, helper.absolutePos(DROPOFF_PATCH), address);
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

	/** The network's view of the route's patches and the golem's home, for a failure message. */
	static String patchState(GameTestHelper helper, ScuttlerGolem golem, BlockPos... patches) {
		ServerLevel level = helper.getLevel();
		ScuttlerNetwork net = ScuttlerNetwork.get(level);
		BlockPos home = golem.homePatch();
		StringBuilder out = new StringBuilder("golem at " + helper.relativeVec(golem.position()) + ", home " + (home == null ? "none"
				: helper.relativePos(home).toShortString() + " (a patch " + ScuttlerStations.isPatch(level, home) + ")"));
		for (BlockPos rel : patches) {
			BlockPos abs = helper.absolutePos(rel);
			ScuttlerNetwork.PatchEntry e = net.patch(abs);
			out.append(" | patch ").append(rel.toShortString()).append(": carved ").append(ScuttlerStations.patchAddress(level, abs))
					.append(", network ").append(e == null ? "none" : e.address + " held by " + e.scuttler.map(u -> u.equals(golem.getUUID()) ? "this golem" : u.toString()).orElse("nobody"))
					.append(", claimable ").append(net.canClaim(level, abs, golem.getUUID()));
		}
		out.append(" | nearest carved patch ").append(java.util.Optional.ofNullable(ScuttlerStations.findNearestPatch(level, golem.blockPosition(),
				io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning.SCUTTLER_STATION_RADIUS, true, c -> false)).map(c -> helper.relativePos(c).toShortString()).orElse("none"));
		return out.toString();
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

	/** Sculk patch requires all 4 runes carved; glows while partial/unlinked, dims once a 4-rune partner and a Scuttler exist, glows again if unstaffed. */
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

		// 3) Carve the 4th matching rune on patch 2 (rotated order): both patches link and dim (one Scuttler staffs the pair).
		TestScuttlerRunes.carve(level, helper.absolutePos(p2.offset(1, 0, 1)), Direction.UP, 7);
		helper.assertFalse(TestScuttlerRunes.isLit(helper.absolutePos(p1), Direction.UP), "patch 1 should dim once assigned and linked");
		helper.assertFalse(TestScuttlerRunes.isLit(helper.absolutePos(p2), Direction.UP), "patch 2 should dim once linked to a staffed patch");

		// 4) Remove Scuttler: both patches glow again.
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

		// Pair p1 and p2 on [20, 21, 22, 25].
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(p1), 20, 21, 22, 25);
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(p2), 20, 21, 22, 25);
		List<Integer> taken = List.of(20, 21, 22, 25);
		ScuttlerNetwork net = ScuttlerNetwork.get(level);
		helper.assertTrue(net.patch(helper.absolutePos(p1)) != null && net.patch(helper.absolutePos(p1)).address.equals(taken), "p1 should register");
		helper.assertTrue(net.patch(helper.absolutePos(p2)) != null && net.patch(helper.absolutePos(p2)).address.equals(taken), "p2 should register");

		// Carve p3 and p4 with the same taken address: neither registers immediately.
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(p3), 20, 21, 22, 25);
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(p4), 20, 21, 22, 25);
		helper.assertTrue(net.patch(helper.absolutePos(p3)) == null, "p3 should not register under a taken pair address");
		helper.assertTrue(net.patch(helper.absolutePos(p4)) == null, "p4 should not register under a taken pair address");

		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> {
					// Edit p4 within the grace window -> cancels conflict and registers its own address [21, 22, 24, 25].
					TestScuttlerRunes.carve(level, helper.absolutePos(p4), Direction.UP, 24);
					helper.assertTrue(net.patch(helper.absolutePos(p4)) != null
							&& net.patch(helper.absolutePos(p4)).address.equals(List.of(21, 22, 24, 25)),
							"p4 should cancel conflict and register once edited");
				})
				.thenIdle(WorldTweaksTuning.SCUTTLER_CONFLICT_DELAY_TICKS)
				.thenExecute(() -> {
					// p3 was left on the taken address -> overwritten with a fresh unused 4-rune address and lit.
					List<Integer> reassigned = ScuttlerStations.patchAddress(level, helper.absolutePos(p3));
					helper.assertTrue(reassigned.size() == 4, "p3 should have 4 runes after reassignment");
					helper.assertFalse(reassigned.equals(taken), "p3 should no longer have the taken address");
					helper.assertFalse(reassigned.equals(List.of(21, 22, 24, 25)), "p3 should not collide with p4's address");
					helper.assertTrue(net.patch(helper.absolutePos(p3)) != null
							&& net.patch(helper.absolutePos(p3)).address.equals(reassigned),
							"p3 should register under its reassigned address");
					helper.assertTrue(TestScuttlerRunes.isLit(helper.absolutePos(p3), Direction.UP), "reassigned p3 should glow");
					// Original pair and edited p4 remain intact.
					helper.assertTrue(net.patch(helper.absolutePos(p1)).address.equals(taken), "p1 should remain intact");
					helper.assertTrue(net.patch(helper.absolutePos(p2)).address.equals(taken), "p2 should remain intact");
					helper.assertTrue(net.patch(helper.absolutePos(p4)).address.equals(List.of(21, 22, 24, 25)), "p4 should remain intact");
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
		ScuttlerGolem golem = route(helper, false, false);
		// The partner patch past the homeless golem's adoption reach from anywhere in its pen (a closer one it takes as home)
		BlockPos farDropoff = new BlockPos(16, 0, 16);
		patch(helper, farDropoff, Blocks.SCULK);
		int[] address = TestScuttlerRunes.uniqueAddress();
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(farDropoff), address);
		for (int z = 0; z < 20; z++) {
			helper.setBlock(new BlockPos(9, 1, z), Blocks.STONE);
			helper.setBlock(new BlockPos(9, 2, z), Blocks.STONE);
		}
		// pen round the pickup and its patch
		for (int i = 0; i < 9; i++) {
			for (int y = 1; y <= 2; y++) {
				helper.setBlock(new BlockPos(0, y, i), Blocks.STONE);
				helper.setBlock(new BlockPos(i, y, 0), Blocks.STONE);
				helper.setBlock(new BlockPos(i, y, 9), Blocks.STONE);
			}
		}
		helper.startSequence()
				.thenIdle(80)
				.thenExecute(() -> {
					helper.assertFalse(golem.isCarrying(), "lifted a barrel it has no patch to take through");
					helper.assertBlockPresent(Blocks.BARREL, PICKUP);
					patch(helper, PICKUP_PATCH, Blocks.SCULK);
					TestScuttlerRunes.carvePatch(level, helper.absolutePos(PICKUP_PATCH), address);
				})
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in once the patch was there: " + patchState(helper, golem, PICKUP_PATCH, farDropoff)))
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

	static void carveAddress(GameTestHelper helper, BlockPos corner, int nw, int ne, int sw, int se) {
		TestScuttlerRunes.carvePatch(helper.getLevel(), helper.absolutePos(corner), nw, ne, sw, se);
	}

	static boolean onPatch(GameTestHelper helper, ScuttlerGolem g, BlockPos corner) {
		BlockPos feet = g.blockPosition();
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				if (feet.equals(helper.absolutePos(corner.offset(dx, 1, dz)))) {
					return true;
				}
			}
		}
		return false;
	}

	/** The destination patch is broken while it travels with a barrel: it comes up on another clear patch by it, delivers, and goes home through that one. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 1500)
	public void surfacesOnANearbyPatchWhenTheDestinationBreaks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = route(helper, true, true);
		BlockPos spare = new BlockPos(13, 0, 12);
		patch(helper, spare, Blocks.SCULK);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in"))
				.thenExecute(() -> {
					patch(helper, DROPOFF_PATCH, Blocks.STONE);
					ScuttlerTransit.get(level).arriveNow(level, golem.getUUID());
				})
				.thenWaitUntil(() -> {
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null && onPatch(helper, g, spare), "did not come up on the spare patch");
				})
				.thenWaitUntil(() -> helper.assertBlockPresent(Blocks.BARREL, DROPOFF_SPOT))
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never went home through the spare patch"))
				.thenExecute(() -> ScuttlerTransit.get(level).forget(golem.getUUID()))
				.thenSucceed();
	}

	/** The destination patch is broken and none is by it: past the time limit it comes up beside the dead patch, not stuck underground with the barrel. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 900)
	public void strandedUnderABrokenPatchComesUpBesideIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = route(helper, true, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in"))
				.thenExecute(() -> {
					patch(helper, DROPOFF_PATCH, Blocks.STONE);
					ScuttlerTransit.get(level).arriveNow(level, golem.getUUID());
				})
				.thenIdle(30)
				.thenExecute(() -> {
					helper.assertTrue(inTransit(helper, golem), "came up with no patch before its time limit");
					ScuttlerTransit.get(level).strandNow(level, golem.getUUID());
				})
				.thenWaitUntil(() -> {
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null && !inTransit(helper, golem), "still underground past its time limit");
					helper.assertTrue(g.distanceToSqr(helper.absoluteVec(Vec3.atCenterOf(DROPOFF_PATCH.offset(1, 1, 1)))) <= 25.0, "came up far from its dead patch");
				})
				.thenWaitUntil(() -> {
					helper.assertBlockPresent(Blocks.BARREL, DROPOFF_SPOT);
					BarrelBlockEntity barrel = helper.getBlockEntity(DROPOFF_SPOT, BarrelBlockEntity.class);
					helper.assertTrue(barrel.getItem(0).is(Items.DIAMOND) && barrel.getItem(0).getCount() == 64, "diamonds lost");
				})
				.thenSucceed();
	}

	/** An empty golem whose home's chunks aren't loaded digs in through a patch by it and heads home, instead of idling there forever. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 600)
	public void anEmptyGolemAwayFromAnUnloadedHomeSinksHome(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		floor(helper);
		patch(helper, PICKUP_PATCH, Blocks.SCULK);
		ScuttlerGolem golem = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, PICKUP_PATCH.offset(3, 1, 0));
		BlockPos farHome = helper.absolutePos(PICKUP_PATCH).offset(20000, 0, 0);
		helper.assertFalse(level.isLoaded(farHome), "the far home should be unloaded");
		golem.assignHomePatch(level, farHome);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "idled away from its unloaded home"))
				.thenExecute(() -> ScuttlerTransit.get(level).forget(golem.getUUID()))
				.thenSucceed();
	}

	/** Strict pairs with a Scuttler standing on the third patch: its checks don't keep restarting the grace window, so the patch still gets a new address. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 300)
	public void aConflictResolvesWithAGolemOnIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		floor(helper);
		BlockPos p1 = new BlockPos(2, 0, 2);
		BlockPos p2 = new BlockPos(8, 0, 2);
		BlockPos p3 = new BlockPos(14, 0, 14);
		for (BlockPos p : new BlockPos[] {p1, p2, p3}) {
			patch(helper, p, Blocks.SCULK);
			carveAddress(helper, p, 19, 21, 23, 25);
		}
		ScuttlerGolem golem = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, p3.above());
		ScuttlerNetwork net = ScuttlerNetwork.get(level);
		helper.startSequence()
				.thenIdle(WorldTweaksTuning.SCUTTLER_CONFLICT_DELAY_TICKS + 40)
				.thenExecute(() -> {
					List<Integer> now = ScuttlerStations.patchAddress(level, helper.absolutePos(p3));
					helper.assertFalse(now.equals(List.of(19, 21, 23, 25)), "the third patch kept the taken address with a golem on it");
					helper.assertTrue(net.patch(helper.absolutePos(p3)) != null, "the reassigned patch should register");
					helper.assertTrue(helper.absolutePos(p3).equals(golem.homePatch()), "the golem on it should adopt it");
				})
				.thenSucceed();
	}

	/** A conflict that clears itself in the grace window (one of the pair is broken): the waiting patch registers on its own address. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 200)
	public void aConflictThatClearsItselfRegisters(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		floor(helper);
		BlockPos p1 = new BlockPos(8, 0, 1);
		BlockPos p2 = new BlockPos(1, 0, 1);
		BlockPos p3 = new BlockPos(15, 0, 15);
		List<Integer> address = List.of(18, 21, 23, 25);
		for (BlockPos p : new BlockPos[] {p1, p2, p3}) {
			patch(helper, p, Blocks.SCULK);
			carveAddress(helper, p, 18, 21, 23, 25);
		}
		ScuttlerNetwork net = ScuttlerNetwork.get(level);
		helper.assertTrue(net.patch(helper.absolutePos(p3)) == null, "the third patch should wait");
		patch(helper, p2, Blocks.STONE);
		ScuttlerRunes.onCleared(level, helper.absolutePos(p2));
		helper.startSequence()
				.thenIdle(WorldTweaksTuning.SCUTTLER_CONFLICT_DELAY_TICKS + 5)
				.thenExecute(() -> {
					helper.assertTrue(net.patch(helper.absolutePos(p3)) != null && net.patch(helper.absolutePos(p3)).address.equals(address),
							"the waiting patch should register on its own address once the pair broke");
					helper.assertTrue(ScuttlerStations.patchAddress(level, helper.absolutePos(p3)).equals(address), "its runes should be untouched");
				})
				.thenSucceed();
	}

	/** Nine ceiling runes round one patch: the farthest is past the 8 spots, so it doesn't flash as served. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 40)
	public void aCeilingRunePastTheEightSpotsStaysDim(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		floor(helper);
		BlockPos p = new BlockPos(8, 0, 8);
		patch(helper, p, Blocks.SCULK);
		carveAddress(helper, p, 17, 21, 23, 25);
		BlockPos[] spots = {
				new BlockPos(6, 1, 8), new BlockPos(8, 1, 6), new BlockPos(11, 1, 9), new BlockPos(9, 1, 11),
				new BlockPos(5, 1, 9), new BlockPos(9, 1, 5), new BlockPos(12, 1, 12), new BlockPos(3, 1, 8),
				new BlockPos(4, 1, 4)
		};
		for (int i = 0; i < spots.length; i++) {
			BlockPos ceiling = spots[i].above(3);
			helper.setBlock(ceiling, Blocks.STONE);
			TestScuttlerRunes.carve(level, helper.absolutePos(ceiling), Direction.DOWN, i);
		}
		helper.assertTrue(ScuttlerStations.barrelStations(level, helper.absolutePos(p)).size() == WorldTweaksTuning.SCUTTLER_MAX_BARRELS, "8 spots served");
		helper.assertTrue(TestScuttlerRunes.isLit(helper.absolutePos(spots[0].above(3)), Direction.DOWN), "a served ceiling rune should flash");
		helper.assertFalse(TestScuttlerRunes.isLit(helper.absolutePos(spots[8].above(3)), Direction.DOWN), "the 9th ceiling rune is not served and should stay dim");
		helper.succeed();
	}

	/** A 3x2 carved area holds two overlapping 2x2 corners: only one registers. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 20)
	public void overlappingCornersRegisterOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		floor(helper);
		for (int x = 2; x <= 4; x++) {
			for (int z = 2; z <= 3; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.SCULK);
				TestScuttlerRunes.carve(level, helper.absolutePos(new BlockPos(x, 0, z)), Direction.UP, 24);
			}
		}
		ScuttlerNetwork net = ScuttlerNetwork.get(level);
		boolean west = net.patch(helper.absolutePos(new BlockPos(2, 0, 2))) != null;
		boolean east = net.patch(helper.absolutePos(new BlockPos(3, 0, 2))) != null;
		helper.assertTrue(west ^ east, "exactly one of the overlapping corners should register (west " + west + ", east " + east + ")");
		helper.succeed();
	}

	/** A second Scuttler beside a patch another one tends stays homeless instead of taking it over. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 100)
	public void aSecondGolemLeavesATendedPatchAlone(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		floor(helper);
		BlockPos p = new BlockPos(8, 0, 8);
		patch(helper, p, Blocks.SCULK);
		carveAddress(helper, p, 16, 21, 23, 25);
		ScuttlerGolem first = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, p.offset(-1, 1, 0));
		first.assignHomePatch(level, helper.absolutePos(p));
		ScuttlerGolem second = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, p.offset(2, 1, 0));
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					helper.assertTrue(helper.absolutePos(p).equals(first.homePatch()), "the first golem lost its patch");
					helper.assertTrue(second.homePatch() == null, "the second golem took a tended patch");
					helper.assertTrue(first.getUUID().equals(ScuttlerNetwork.get(level).patch(helper.absolutePos(p)).scuttler.orElse(null)), "the network holder changed");
				})
				.thenSucceed();
	}

	/** A ceiling rune left lit with no reason (as after a restart, when glow timers are gone) goes out at the next glow check. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 300)
	public void aStaleCeilingGlowGoesOut(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		floor(helper);
		BlockPos p = new BlockPos(8, 0, 8);
		patch(helper, p, Blocks.SCULK);
		carveAddress(helper, p, 15, 21, 23, 25);
		BlockPos ceiling = new BlockPos(6, 4, 8);
		helper.setBlock(ceiling, Blocks.STONE);
		TestScuttlerRunes.carve(level, helper.absolutePos(ceiling), Direction.DOWN, 3);
		helper.startSequence()
				.thenIdle(WorldTweaksTuning.SCUTTLER_CARVE_GLOW_TICKS + 2)
				.thenExecute(() -> {
					helper.assertFalse(TestScuttlerRunes.isLit(helper.absolutePos(ceiling), Direction.DOWN), "the carve flash should have ended");
					TestScuttlerRunes.setLit(helper.absolutePos(ceiling), Direction.DOWN, true);
				})
				.thenIdle(WorldTweaksTuning.SCUTTLER_GLOW_SWEEP_TICKS + 2)
				.thenExecute(() -> helper.assertFalse(TestScuttlerRunes.isLit(helper.absolutePos(ceiling), Direction.DOWN), "a stale ceiling glow stayed lit"))
				.thenSucceed();
	}

	/** Unloaded and loaded again while digging in: its patch glows again for the rest of the dig. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 1200)
	public void reloadedWhileDiggingInKeepsThePatchLit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = route(helper, true, true);
		BlockPos home = helper.absolutePos(PICKUP_PATCH);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.phase() == ScuttlerGolem.State.SINKING, "never started digging in"))
				.thenExecute(() -> {
					helper.assertTrue(TestScuttlerRunes.isLit(home, Direction.UP), "the patch should glow while it digs in");
					TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
					helper.assertTrue(golem.save(output), "golem did not save");
					golem.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
					helper.assertFalse(TestScuttlerRunes.isLit(home, Direction.UP), "unloaded, the patch should go dim");
					Entity copy = EntityType.loadEntityRecursive(output.buildResult(), level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true), e -> e);
					helper.assertTrue(copy instanceof ScuttlerGolem, "golem did not load");
					level.addFreshEntity(copy);
				})
				.thenIdle(2)
				.thenExecute(() -> {
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null && g.phase() == ScuttlerGolem.State.SINKING, "reloaded golem is not digging in");
					helper.assertTrue(TestScuttlerRunes.isLit(home, Direction.UP), "reloaded mid-dig, the patch should glow again");
				})
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "reloaded golem never went underground"))
				.thenExecute(() -> ScuttlerTransit.get(level).forget(golem.getUUID()))
				.thenSucceed();
	}

	/** One Scuttler staffs a pair both ways: after delivering, a ready barrel at the far patch rides home with it and is set down under its matching rune there. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 2000)
	public void bringsAReadyBarrelHomeOnTheReturnTrip(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = route(helper, true, true);
		BlockPos farBarrel = new BlockPos(14, 1, 11);
		BlockPos homeSpot = new BlockPos(3, 1, 6);
		helper.setBlock(farBarrel.above(3), Blocks.STONE);
		helper.setBlock(homeSpot.above(3), Blocks.STONE);
		TestScuttlerRunes.carve(level, helper.absolutePos(farBarrel.above(3)), Direction.DOWN, 1);
		TestScuttlerRunes.carve(level, helper.absolutePos(homeSpot.above(3)), Direction.DOWN, 1);
		helper.setBlock(farBarrel, Blocks.BARREL);
		BarrelBlockEntity far = helper.getBlockEntity(farBarrel, BarrelBlockEntity.class);
		for (int i = 0; i < far.getContainerSize(); i++) {
			far.setItem(i, new ItemStack(i == 0 ? Items.EMERALD : Items.COBBLESTONE, 64));
		}
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in at home"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> helper.assertBlockPresent(Blocks.BARREL, DROPOFF_SPOT))
				.thenWaitUntil(() -> {
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null && g.isCarrying(), "did not lift the far barrel for the trip home");
				})
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in at the far patch"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					helper.assertBlockPresent(Blocks.BARREL, homeSpot);
					BarrelBlockEntity home = helper.getBlockEntity(homeSpot, BarrelBlockEntity.class);
					helper.assertTrue(home.getItem(0).is(Items.EMERALD) && home.getItem(0).getCount() == 64, "emeralds lost on the way home");
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null && !g.isCarrying(), "still carrying at home");
				})
				.thenSucceed();
	}
}
