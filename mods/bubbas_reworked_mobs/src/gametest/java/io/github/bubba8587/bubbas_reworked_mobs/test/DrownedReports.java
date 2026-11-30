// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.shared.test.MobTrace;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.zombie.Drowned;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: drowned traces as text (`python3 tools/report.py mobs <method>`; specs/drowned.md). */
public class DrownedReports {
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
