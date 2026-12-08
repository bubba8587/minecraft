// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.warding.WardLinks;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Warding statue links by eye (client part {@code wardlinks}): four statues in a 30-block square, one right-clicked, in
 * each particle style, from above and from above and behind the statue (wardlinks-<style>-above, -angle).
 */
@SuppressWarnings("UnstableApiUsage")
public class WardLinksClientGameTest implements FabricClientGameTest {
	private static final int HALF = 15;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("wardlinks")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 6000");
			int r = HALF + 25;
			for (int x = -r; x <= r; x += 16) {
				int x2 = Math.min(r, x + 15);
				server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(base.getX() + x, base.getY(), base.getZ() - r, base.getX() + x2, base.getY() + 8, base.getZ() + r));
				server.runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(base.getX() + x, base.getY() - 1, base.getZ() - r, base.getX() + x2, base.getY() - 1, base.getZ() + r));
			}
			context.runOnClient(mc -> mc.player.getAbilities().flying = true);
			BlockPos clicked = base.offset(-HALF, 0, HALF);
			// A stepped hill west of the clicked statue (rising 1 every 3 blocks to 5 high), and a 2-deep dip to its south.
			for (int step = 1; step <= 5; step++) {
				int x1 = clicked.getX() - 10 - step * 3;
				server.runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(x1 - 20 + step * 3, clicked.getY(), clicked.getZ() - 8, x1, clicked.getY() + step - 1, clicked.getZ() + 8));
			}
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(clicked.getX() - 6, clicked.getY() - 2, clicked.getZ() + 14, clicked.getX() + 6, clicked.getY() - 1, clicked.getZ() + 24));
			for (int[] c : new int[][] { { -HALF, HALF }, { HALF, HALF }, { HALF, -HALF }, { -HALF, -HALF } }) {
				BlockPos s = base.offset(c[0], 0, c[1]);
				server.runCommand("setblock %d %d %d bubbas_totems_artifacts:totem_statue[facing=north]".formatted(s.getX(), s.getY(), s.getZ()));
			}
			context.waitFor(mc -> mc.level.getBlockState(clicked).is(ModBlocks.TOTEM_STATUE));
			context.waitTicks(30);
			for (WardLinks.Style style : WardLinks.Style.values()) {
				String name = style.name().toLowerCase(java.util.Locale.ROOT);
				// From high over the clicked corner, looking down: links and every spoke.
				server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %d %.2f 0 90", clicked.getX() + 0.5, clicked.getY() + 34, clicked.getZ() + 0.5));
				context.waitTicks(10);
				show(server, style, clicked);
				context.waitTicks(6);
				context.takeScreenshot("wardlinks-" + name + "-above");
				// From a little above and inside the square, looking out past the statue at the outward spokes.
				server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %d %.2f 45 28", clicked.getX() + 6 + 0.5, clicked.getY() + 9, clicked.getZ() - 6 + 0.5));
				context.waitTicks(12);
				context.takeScreenshot("wardlinks-" + name + "-angle");
				context.waitTicks(140);
			}
		}
	}

	private static void show(TestServerContext server, WardLinks.Style style, BlockPos statue) {
		server.runOnServer(s -> {
			WardLinks.style = style;
			WardLinks.show(s.getPlayerList().getPlayers().getFirst(), statue);
		});
	}
}
