// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolPath;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Spool Golem visual screenshots: bright eye-level close-ups (16x & 32x), dark glow close-up, and cave path (client test "spool"). */
@SuppressWarnings("UnstableApiUsage")
public class SpoolGolemClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("spool")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = origin.getX();
			int y = origin.getY() + 18;
			int z = origin.getZ();

			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 6000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");

			// Bright open platform for crisp eye-level portrait shots of the mob itself
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 6, y, z - 6, x + 6, y + 8, z + 6));
			server.runCommand("fill %d %d %d %d %d %d minecraft:polished_deepslate".formatted(x - 4, y - 1, z - 4, x + 4, y - 1, z + 4));

			BlockPos lodestone = new BlockPos(x, y, z);
			server.runCommand("setblock %d %d %d minecraft:lodestone".formatted(x, y, z));
			server.runCommand("setblock %d %d %d minecraft:carved_pumpkin".formatted(x, y + 1, z));
			context.waitTicks(6);

			server.runOnServer(s -> {
				List<? extends SpoolGolem> list = s.overworld().getEntities(SpoolGolems.SPOOL_GOLEM, e -> true);
				if (!list.isEmpty()) {
					SpoolGolem g = list.getFirst();
					g.setFollowing(true);
					g.setPos(x + 0.5, y + 1.25, z + 0.5);
				}
			});

			// Wait for initial summon particles to clear so the mob itself is completely unobstructed
			context.waitTicks(35);
			BubbasWorldTweaksClientGameTest.hud(context, false);

			// Eye-level close-up (centered directly on the hovering cube at y + 1.53)
			double cy = y + 1.53;
			aimAt(context, x + 0.5, cy, z + 0.5, x + 0.5, cy + 0.05, z - 1.35);
			context.waitTicks(4);
			context.takeScreenshot("spool-front-16x");

			aimAt(context, x + 0.5, cy, z + 0.5, x + 1.55, cy + 0.35, z - 1.15);
			context.waitTicks(4);
			context.takeScreenshot("spool-angle-16x");

			// Same 3/4 angle with the 32x pack
			BubbasWorldTweaksClientGameTest.setPack(context, true);
			context.waitTicks(10);
			context.takeScreenshot("spool-angle-32x");
			BubbasWorldTweaksClientGameTest.setPack(context, false);

			// Night glow close-up so the emissive cyan compass core & bands pop
			server.runCommand("time set 18000");
			context.waitTicks(8);
			aimAt(context, x + 0.5, cy, z + 0.5, x + 1.45, cy + 0.25, z - 1.15);
			context.waitTicks(4);
			context.takeScreenshot("spool-glow-night");

			BubbasWorldTweaksClientGameTest.hud(context, true);
		}
	}

	/** Places the spectator camera eye at (px, py, pz) looking straight at (tx, ty, tz). */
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
