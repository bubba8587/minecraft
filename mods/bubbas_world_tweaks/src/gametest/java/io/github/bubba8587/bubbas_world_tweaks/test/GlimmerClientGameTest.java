// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.glimmer.GlimmerEntity;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.Glimmers;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;

/** Visual client test ("glimmer") showing pale moving Glimmer vs vivid stage-3 lit Glimmer in a dark stone cave. */
@SuppressWarnings("UnstableApiUsage")
public class GlimmerClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("glimmer")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = origin.getX();
			int y = origin.getY() + 12;
			int z = origin.getZ();

			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 18000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");

			// Enclosed dark deepslate cave room (11x7x11)
			server.runCommand("fill %d %d %d %d %d %d minecraft:deepslate_bricks".formatted(x - 5, y, z - 5, x + 5, y + 6, z + 5));
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 4, y + 1, z - 4, x + 4, y + 5, z + 4));

			// Left Glimmer: parked -> ramps to Stage 3 vivid golden yellow + light 15; Right Glimmer: moving pale yellow-white
			server.runOnServer(s -> {
				var level = s.overworld();
				GlimmerEntity lit = Glimmers.GLIMMER.create(level, EntitySpawnReason.COMMAND);
				if (lit != null) {
					lit.snapTo(x - 1.5, y + 2.5, z + 1.5, 180.0F, 0.0F);
					lit.setState(GlimmerEntity.State.PARKED);
					level.addFreshEntity(lit);
				}
				GlimmerEntity moving = Glimmers.GLIMMER.create(level, EntitySpawnReason.COMMAND);
				if (moving != null) {
					moving.snapTo(x + 1.5, y + 2.5, z + 1.5, 180.0F, 0.0F);
					moving.setState(GlimmerEntity.State.FOLLOWING);
					moving.setNoAi(true);
					level.addFreshEntity(moving);
				}
			});

			BubbasWorldTweaksClientGameTest.hud(context, false);
			// Wait ~55 ticks so the parked Glimmer ramps through stages 1 -> 2 -> 3 (light 5 -> 10 -> 15)
			context.waitTicks(55);

			aimAt(context, x, y + 2.7, z + 1.5, x, y + 3.0, z - 3.2);
			context.waitTicks(4);
			context.takeScreenshot("glimmer-cave-comparison");

			BubbasWorldTweaksClientGameTest.hud(context, true);
		}
	}

	private static void aimAt(ClientGameTestContext context, double tx, double ty, double tz, double px, double py, double pz) {
		double dx = tx - px;
		double dy = ty - py;
		double dz = tz - pz;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Math.atan2(-dx, dz) * (180.0 / Math.PI));
		float pitch = (float) (-Math.atan2(dy, horiz) * (180.0 / Math.PI));
		context.runOnClient(mc -> mc.player.snapTo(px, py - 1.62, pz, yaw, pitch));
	}
}
