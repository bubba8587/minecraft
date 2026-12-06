// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.shared.test.MobTrace;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.zombie.Drowned;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: drowned traces as text (`python3 tools/report.py mobs <method>`; specs/drowned/README.md). */
public class DrownedReports {
	/** A player under water in the pit, then out on the bank: the hunt, and what the drowned does when they climb out. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_hunt_trace", structure = DrownedGameTest.FIELD, maxTicks = 320)
	public void swimmerHunt(GameTestHelper helper) {
		Drowned drowned = DrownedGameTest.drowned(helper, 16.5, 1.0, 5.5);
		ServerPlayer player = DrownedGameTest.swimmer(helper, 13.5, 6.0, 10.5);
		boolean[] done = {false};
		helper.onEachTick(() -> {
			if (!done[0]) {
				player.doTick();
			}
		});
		MobTrace trace = MobTrace.start(helper, "drowned-swimmer-hunt",
				"Drowned on the pit floor (16.5 1 5.5); a survival player floats under water in the pit (13.5 6 10.5), then is put on the bank at tick 40, back in the water at tick 160.",
				drowned, player, 10);
		trace.at(1, "player floats under water in the pit", () -> {
		});
		trace.at(40, "player climbs out onto the bank", () -> {
			net.minecraft.world.phys.Vec3 land = helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 9.0, 8.5));
			player.stopRiding();
			player.snapTo(land.x, land.y, land.z, 90.0F, 0.0F);
			player.setOnGround(true);
		});
		trace.at(160, "player jumps back into the pit", () -> {
			net.minecraft.world.phys.Vec3 water = helper.absoluteVec(new net.minecraft.world.phys.Vec3(13.5, 6.0, 10.5));
			player.snapTo(water.x, water.y, water.z, 90.0F, 0.0F);
			player.setOnGround(false);
		});
		helper.runAtTickTime(300, () -> {
			trace.write();
			done[0] = true;
			DrownedGameTest.mind(drowned).release(drowned, false);
			drowned.discard();
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/** A player sits in a boat over the pit: the hunt, the blows on the hull, the break and the grab. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_boat_trace", structure = DrownedGameTest.FIELD, maxTicks = 320)
	public void boatHunt(GameTestHelper helper) {
		Drowned drowned = DrownedGameTest.drowned(helper, 16.5, 1.0, 5.5);
		ServerPlayer player = DrownedGameTest.swimmer(helper, 14.5, 8.5, 8.5);
		var boat = helper.spawn(net.minecraft.world.entity.EntityTypes.OAK_BOAT, new net.minecraft.world.phys.Vec3(14.5, 8.5, 8.5));
		player.startRiding(boat, true, false);
		boolean[] done = {false};
		MobTrace trace = MobTrace.start(helper, "drowned-boat-hunt",
				"Drowned on the pit floor (16.5 1 5.5); a survival player sits in an oak boat on the water over the pit (14.5 8.5 8.5) and doesn't move.",
				drowned, player, 10);
		float[] hull = {0.0F};
		boolean[] broke = {false};
		helper.onEachTick(() -> {
			if (done[0]) {
				return;
			}
			player.doTick();
			if (boat.getDamage() > hull[0]) {
				trace.note("blow on the hull: boat damage " + boat.getDamage() + " (breaks above 40)");
			}
			hull[0] = boat.getDamage();
			if (!broke[0] && boat.isRemoved()) {
				broke[0] = true;
				trace.note("the boat breaks");
			}
		});
		helper.runAtTickTime(300, () -> {
			trace.write();
			done[0] = true;
			DrownedGameTest.mind(drowned).release(drowned, false);
			drowned.discard();
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/** A player stands still on the bank while every lurk spot is behind a wall: what the drowned in the pit does. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_unreach_trace", structure = DrownedGameTest.FIELD, maxTicks = 420)
	public void unreachableSpot(GameTestHelper helper) {
		ServerPlayer[] player = new ServerPlayer[1];
		Drowned drowned = DrownedGameTest.walledOff(helper, player);
		MobTrace trace = MobTrace.start(helper, "drowned-unreachable-spot",
				"Drowned in the pit (x 16.5); every 2-deep lurk spot is in the shallows behind a wall at x 12; a survival player stands still on the bank (x 2.5), back to the water.",
				drowned, player[0], 10);
		trace.at(1, "player stands still on the bank", () -> {
		});
		helper.runAtTickTime(400, () -> {
			trace.write();
			drowned.discard();
			TestPlayers.remove(helper, player[0]);
			helper.succeed();
		});
	}
}
