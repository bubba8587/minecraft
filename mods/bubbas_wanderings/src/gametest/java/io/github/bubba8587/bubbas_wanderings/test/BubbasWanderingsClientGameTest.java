// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.Locale;

import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.SitePlacer;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Client part "sites": each kind of site built by its worldgen code on a little island, one screenshot each. */
@SuppressWarnings("UnstableApiUsage")
public class BubbasWanderingsClientGameTest implements FabricClientGameTest {
	private static final int Y = 200;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("sites")) {
			return;
		}
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			shoot(context, sp, server, base.offset(0, 0, 40), Site.Kind.LONE_BLOCK, true, "sites-lone");
			shoot(context, sp, server, base.offset(30, 0, 40), Site.Kind.DIG, false, "sites-dig");
			shoot(context, sp, server, base.offset(60, 0, 40), Site.Kind.CAMPFIRE, true, "sites-campfire");
		}
	}

	/** An island of grass with an optional 3 by 3 hill, the site placed by SitePlacer on its middle column, and a shot. */
	private static void shoot(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, BlockPos at, Site.Kind kind, boolean hill, String shot) {
		BlockPos c = new BlockPos(at.getX(), Y, at.getZ());
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos.betweenClosed(c.offset(-6, -3, -6), c.offset(6, -1, 6)).forEach(p -> level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState()));
			BlockPos.betweenClosed(c.offset(-6, 0, -6), c.offset(6, 0, 6)).forEach(p -> level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState()));
			if (hill) {
				BlockPos.betweenClosed(c.offset(-1, 1, -1), c.offset(1, 2, 1)).forEach(p -> level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState()));
				BlockPos.betweenClosed(c.offset(-1, 3, -1), c.offset(1, 3, 1)).forEach(p -> level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState()));
			}
			for (int dx = -5; dx <= 5; dx += 3) {
				level.setBlockAndUpdate(c.offset(dx, 1, 5), Blocks.SHORT_GRASS.defaultBlockState());
			}
			Site site = SitePlacer.surface(level, RandomSource.create(7), kind, c.getX(), c.getZ());
			if (site == null) {
				throw new AssertionError("no " + kind + " site on the island");
			}
		});
		int top = Y + (hill ? 4 : 1);
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", c.getX() + 0.5, top + 3.5, c.getZ() - 6.5, 0.0, 28.0));
		context.waitTicks(20);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot(shot);
	}
}
