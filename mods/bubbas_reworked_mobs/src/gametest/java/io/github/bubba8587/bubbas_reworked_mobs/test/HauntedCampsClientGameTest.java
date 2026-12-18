// dte:C1,C6,B22
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampCommand;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Haunted camps by eye (specs/monster-camps/haunted.md; client part {@code hauntedcamps}): a normal and a haunted
 * skeleton camp side by side from above (haunted-camps-above), the haunted one close with its ghostly roster by a lit
 * fire (haunted-camp-close), a white banner up close (haunted-banner), and the roster at night (haunted-camp-night).
 */
@SuppressWarnings("UnstableApiUsage")
public class HauntedCampsClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("hauntedcamps")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder().adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 2000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			BlockPos normalAt = base.offset(0, 0, 0);
			BlockPos hauntedAt = base.offset(30, 0, 0);
			tp(context, server, base.getX() + 15.5, base.getY() + 30, base.getZ() - 20.5, 0, 50);
			sp.getConnection().waitForChunksRender();
			CampPiece normal = server.computeOnServer(s -> CampCommand.build(s.overworld(), normalAt, CampKind.SKELETON, CampTuning.Size.MEDIUM, 301L));
			CampPiece haunted = server.computeOnServer(s -> CampCommand.build(s.overworld(), hauntedAt, CampKind.SKELETON, CampTuning.Size.MEDIUM, 301L));
			BlockPos hc = haunted.centre();
			BlockPos banner = server.computeOnServer(s -> {
				var level = s.overworld();
				for (CampSite site : CampSites.all(level)) {
					if (site.centre().equals(hc)) {
						CampSites.recheck(level, site);
						CampSites.haunt(level, site);
						level.setBlock(hc.offset(-3, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true), 3);
						return site.keys().stream().filter(k -> k.state().getBlock() instanceof net.minecraft.world.level.block.BannerBlock).map(CampSite.Key::pos)
								.findFirst().orElse(hc);
					}
				}
				return hc;
			});
			BlockPos nc = normal.centre();
			tp(context, server, (nc.getX() + hc.getX()) / 2.0 + 0.5, nc.getY() + 7, nc.getZ() - 20.5, 0, 14);
			sp.getConnection().waitForChunksRender();
			context.takeScreenshot("haunted-camps-above");
			tp(context, server, banner.getX() + 3.5, banner.getY() + 1.0, banner.getZ() + 0.5, 90, 0);
			context.takeScreenshot("haunted-banner");
			tp(context, server, banner.getX() + 0.5, banner.getY() + 1.0, banner.getZ() - 2.5, 0, 0);
			context.takeScreenshot("haunted-banner-front");
			// A survival player (unseen, unhurt) near the haunted camp brings its roster out, ghostly, though its fire burns.
			server.runCommand("time set 13000");
			server.runCommand("gamemode survival @p");
			server.runCommand("effect give @p minecraft:invisibility infinite 0 true");
			server.runCommand("effect give @p minecraft:resistance infinite 4 true");
			tp(context, server, hc.getX() + 8.5, hc.getY() + 2.5, hc.getZ() - 8.5, 45, 12);
			context.waitTicks(80);
			context.takeScreenshot("haunted-camp-close");
			server.runCommand("time set midnight");
			tp(context, server, hc.getX() + 8.5, hc.getY() + 2.5, hc.getZ() - 8.5, 45, 12);
			context.waitTicks(40);
			context.takeScreenshot("haunted-camp-night");
		}
	}

	private static void tp(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		context.waitTicks(15);
	}
}
