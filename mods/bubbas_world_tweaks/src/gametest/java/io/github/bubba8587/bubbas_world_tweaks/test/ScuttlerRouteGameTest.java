// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerTransit;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Scuttler Golem routes with its AI on: walking to sculk patches and stations, and what it does when a patch or route is wrong. */
public class ScuttlerRouteGameTest {
	/** Pickup barrel on its sculk, the drop-off sculk, and their patches (north-west corners), test-relative; floor at y 0. */
	static final BlockPos PICKUP = new BlockPos(3, 1, 3);
	static final BlockPos DROPOFF = new BlockPos(15, 0, 15);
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

	/** Floor, a full pickup barrel on sculk, a bare sculk drop-off, the patches if asked, and a golem beside the pickup with the route. */
	static ScuttlerGolem route(GameTestHelper helper, boolean pickupPatch, boolean dropoffPatch) {
		floor(helper);
		helper.setBlock(PICKUP.below(), Blocks.SCULK);
		helper.setBlock(PICKUP, Blocks.BARREL);
		helper.setBlock(DROPOFF, Blocks.SCULK);
		if (pickupPatch) {
			patch(helper, PICKUP_PATCH, Blocks.SCULK);
		}
		if (dropoffPatch) {
			patch(helper, DROPOFF_PATCH, Blocks.SCULK);
		}
		BarrelBlockEntity barrel = helper.getBlockEntity(PICKUP, BarrelBlockEntity.class);
		for (int i = 0; i < barrel.getContainerSize(); i++) {
			barrel.setItem(i, new ItemStack(i == 0 ? Items.DIAMOND : Items.COBBLESTONE, 64));
		}
		ScuttlerGolem golem = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, PICKUP.east());
		helper.assertTrue(golem.setRoute(helper.absolutePos(PICKUP), helper.absolutePos(DROPOFF)), "route refused");
		return golem;
	}

	static boolean inTransit(GameTestHelper helper, ScuttlerGolem golem) {
		return ScuttlerTransit.get(helper.getLevel()).find(golem.getUUID()) != null;
	}

	static ScuttlerGolem live(GameTestHelper helper, ScuttlerGolem golem) {
		return helper.getLevel().getEntity(golem.getUUID()) instanceof ScuttlerGolem g ? g : null;
	}

	/** Patches at the far corner of the search box at both ends: it walks onto each, digs in, comes up, walks to the station, and home again. */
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
				.thenWaitUntil(() -> helper.assertBlockPresent(Blocks.BARREL, DROPOFF.above()))
				.thenExecute(() -> {
					BarrelBlockEntity barrel = helper.getBlockEntity(DROPOFF.above(), BarrelBlockEntity.class);
					helper.assertTrue(barrel.getItem(0).is(Items.DIAMOND) && barrel.getItem(0).getCount() == 64, "diamonds lost");
				})
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never dug in at the drop-off patch"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					ScuttlerGolem g = live(helper, golem);
					helper.assertTrue(g != null && g.phase() == ScuttlerGolem.State.IDLE && !g.isCarrying(), "not home and idle");
					helper.assertTrue(g.distanceToSqr(helper.absoluteVec(Vec3.atCenterOf(PICKUP))) <= 6.25, "idle away from the pickup");
				})
				.thenSucceed();
	}

	/** Carrying a barrel, a new route is refused and the old one kept. */
	@GameTest(structure = DeepseaTestPieces.YARD)
	public void noNewRouteWhileCarrying(GameTestHelper helper) {
		ScuttlerGolem golem = route(helper, true, true);
		golem.setNoAi(true);
		golem.setCarried(new ItemStack(Items.BARREL));
		BlockPos before = golem.dropoff();
		helper.assertFalse(golem.setRoute(helper.absolutePos(PICKUP), helper.absolutePos(DROPOFF.north())), "took a new route while carrying");
		helper.assertTrue(before.equals(golem.dropoff()), "drop-off changed while carrying");
		golem.setCarried(ItemStack.EMPTY);
		helper.assertTrue(golem.setRoute(helper.absolutePos(PICKUP), helper.absolutePos(DROPOFF.north())), "refused a route when empty");
		helper.succeed();
	}

	private static InteractionResult click(GameTestHelper helper, Player player, BlockPos rel) {
		BlockPos pos = helper.absolutePos(rel);
		return ScuttlerStations.onUseBlock(player, helper.getLevel(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	/** Route setup never holds up a player's clicks: any wrong click ends it, and other blocks and held items pass straight through. */
	@GameTest(structure = DeepseaTestPieces.YARD)
	public void wrongClicksEndTheSetup(GameTestHelper helper) {
		ScuttlerGolem golem = route(helper, false, true);
		golem.setNoAi(true);
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(new BlockPos(18, 1, 2), Blocks.SCULK);

		ScuttlerStations.startLink(level, player, golem);
		helper.assertTrue(ScuttlerStations.isLinking(player), "setup did not start");
		helper.assertTrue(click(helper, player, new BlockPos(1, 0, 1)) == InteractionResult.PASS, "a stone click was used up");
		helper.assertFalse(ScuttlerStations.isLinking(player), "a stone click kept the setup going");

		ScuttlerStations.startLink(level, player, golem);
		helper.assertTrue(click(helper, player, PICKUP) == InteractionResult.SUCCESS, "the pickup click passed through");
		helper.assertFalse(ScuttlerStations.isLinking(player), "a pickup with no patch kept the setup going");
		helper.assertTrue(click(helper, player, PICKUP) == InteractionResult.PASS, "a barrel click after a failed setup was used up");

		ScuttlerStations.startLink(level, player, golem);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SCULK));
		helper.assertTrue(click(helper, player, new BlockPos(18, 1, 2)) == InteractionResult.PASS, "placing sculk was blocked");
		helper.assertFalse(ScuttlerStations.isLinking(player), "a click with an item in hand kept the setup going");
		helper.succeed();
	}

	/** The drop-off stays blocked: it waits a while, brings the barrel back and sets it on the pickup, and won't lift it again until the drop-off is clear. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 2400)
	public void bringsTheBarrelBackFromABlockedDropoff(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = route(helper, true, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying(), "did not take the barrel"))
				.thenExecute(() -> helper.setBlock(DROPOFF.above(), Blocks.BARREL))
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
					helper.setBlock(DROPOFF.above(), Blocks.AIR);
				})
				.thenWaitUntil(() -> helper.assertTrue(live(helper, golem) != null && live(helper, golem).isCarrying(), "did not take it again once the drop-off cleared"))
				.thenSucceed();
	}

	/** No patch by the pickup: it leaves the full barrel where it is; a patch placed later and it lifts it and digs in. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 600)
	public void waitsForAPatch(GameTestHelper helper) {
		ScuttlerGolem golem = route(helper, false, true);
		helper.startSequence()
				.thenIdle(80)
				.thenExecute(() -> {
					helper.assertFalse(golem.isCarrying(), "lifted a barrel it has no patch to take through");
					helper.assertBlockPresent(Blocks.BARREL, PICKUP);
					patch(helper, PICKUP_PATCH, Blocks.SCULK);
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
		net.minecraft.core.BlockPos pos = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
		net.minecraft.server.level.ServerLevel level = helper.getLevel();
		level.setBlock(pos, net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
		net.minecraft.world.level.block.entity.BarrelBlockEntity barrel = (net.minecraft.world.level.block.entity.BarrelBlockEntity) level.getBlockEntity(pos);
		for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
			barrel.setItem(slot, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
		}
		helper.assertTrue(io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.isReady(level, pos), "a full barrel should be ready");
		io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.markDelivered(level, pos, barrel, true);
		helper.assertTrue(!io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.isReady(level, pos), "a barrel just delivered should not be ready to go again");
		level.setBlock(pos.above(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
		helper.assertTrue(io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.isReady(level, pos), "power coming on should send a delivered barrel");
		io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.markDelivered(level, pos, barrel, true);
		helper.assertTrue(!io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.isReady(level, pos), "delivered while powered, it should wait");
		level.setBlock(pos.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
		helper.assertTrue(!io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.isReady(level, pos), "power going off should not send it");
		level.setBlock(pos.above(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
		helper.assertTrue(io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.isReady(level, pos), "power coming back on should send it");
		level.setBlock(pos.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
		io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.markDelivered(level, pos, barrel, true);
		barrel.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 64));
		helper.assertTrue(io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.isReady(level, pos), "once its contents change it should be ready again");
		io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.markDelivered(level, pos, barrel, true);
		io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.markDelivered(level, pos, barrel, false);
		helper.assertTrue(io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerStations.isReady(level, pos), "a barrel put back should be ready");
		helper.succeed();
	}
}
