// dte:A2
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.shared.test.PlayerInput;
import io.github.bubba8587.shared.test.PlayerInput.Keys;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Test players moved by held keys go vanilla's speeds (specs/quality.md, "Test setups"). Milestone. */
public class PlayerInputGameTest {
	/** Blocks a second on flat ground: the Minecraft wiki's walking, sneaking and sprinting speeds. */
	private static final double WALK = 4.317;
	private static final double SNEAK = 1.295;
	private static final double SPRINT = 5.612;

	/** Walking, sneaking, sprinting and walking while drawing a bow, each in its own lane, held for 5 s; speed over the last 2. */
	@GameTest(structure = "bubbas_reworked_mobs-test:camp_field", maxTicks = 140)
	public void heldKeysMovePlayersAtVanillaSpeeds(GameTestHelper helper) {
		ServerPlayer[] players = new ServerPlayer[4];
		Keys[] keys = {Keys.WALK, Keys.SNEAK, Keys.SPRINT, Keys.WALK};
		for (int i = 0; i < players.length; i++) {
			players[i] = TestPlayers.survival(helper);
			Vec3 at = helper.absoluteVec(new Vec3(6.5 + i * 10, 8.0, 3.5));
			players[i].snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
			players[i].setYHeadRot(0.0F);
		}
		players[3].setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
		players[3].startUsingItem(InteractionHand.MAIN_HAND);
		double[] from = new double[players.length];
		int[] tick = {0};
		helper.onEachTick(() -> {
			tick[0]++;
			for (int i = 0; i < players.length; i++) {
				PlayerInput.tick(players[i], keys[i]);
				if (tick[0] == 60) {
					from[i] = players[i].getZ();
				}
			}
			if (tick[0] == 100) {
				double[] speed = new double[players.length];
				for (int i = 0; i < players.length; i++) {
					speed[i] = (players[i].getZ() - from[i]) / 2.0;
				}
				String all = String.format(java.util.Locale.ROOT, "walk %.3f, sneak %.3f, sprint %.3f, walk drawing a bow %.3f blocks a second",
						speed[0], speed[1], speed[2], speed[3]);
				System.out.println("[player-input] " + all);
				helper.assertTrue(Math.abs(speed[0] - WALK) < 0.05, "walking should be " + WALK + ": " + all);
				helper.assertTrue(Math.abs(speed[1] - SNEAK) < 0.05, "sneaking should be " + SNEAK + ": " + all);
				helper.assertTrue(Math.abs(speed[2] - SPRINT) < 0.06, "sprinting should be " + SPRINT + ": " + all);
				helper.assertTrue(speed[3] > 0.5 && speed[3] < 1.2, "walking drawing a bow should be about 0.2 of a walk: " + all);
				for (ServerPlayer p : players) {
					TestPlayers.remove(helper, p);
				}
				helper.succeed();
			}
		});
	}
}
