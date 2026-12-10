// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.shared.test.MobTrace;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: golem traces as text (`python3 tools/report.py tweaks <method>`; specs/mob-behavior.md "Tracing"). */
public class WorldTweaksReports {
	/**
	 * Scuttler: it has lifted the barrel when the player covers the drop-off's patch and breaks the pickup's sculk. It can't set off,
	 * waits, can't put the barrel back, and sets it down beside itself.
	 */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 1600)
	public void scuttlerSculkBroken(GameTestHelper helper) {
		ScuttlerGolem golem = ScuttlerRouteGameTest.route(helper, true, true);
		MobTrace trace = MobTrace.start(helper, "scuttler_sculk_broken",
				"Scuttler lifts a full barrel; at tick 40 the player covers the drop-off's patch and breaks the pickup's sculk.", golem, null, 20)
				.at(40, "player covers the drop-off patch and breaks the pickup's sculk", () -> {
					ScuttlerRouteGameTest.patch(helper, ScuttlerRouteGameTest.DROPOFF_PATCH.above(), Blocks.STONE);
					helper.setBlock(ScuttlerRouteGameTest.PICKUP.below(), Blocks.STONE);
				});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying(), "did not take the barrel"))
				.thenWaitUntil(() -> helper.assertTrue(!golem.isCarrying() && golem.phase() == ScuttlerGolem.State.IDLE, "still has the barrel"))
				.thenIdle(40)
				.thenExecute(trace::write)
				.thenSucceed();
	}
}
