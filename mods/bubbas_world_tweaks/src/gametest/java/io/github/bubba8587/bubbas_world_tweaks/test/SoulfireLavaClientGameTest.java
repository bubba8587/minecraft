// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;

/** Soulfire Lava pool, cauldron, dripstone, and soul lava bubbles by eye, at 16x and 32x. */
@SuppressWarnings("UnstableApiUsage")
public class SoulfireLavaClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("soullava")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = base.getX();
			int y = base.getY() + 10;
			int z = base.getZ();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 14000");
			server.runCommand("gamemode spectator @p");
			server.runCommand("tp @p %d %d %d".formatted(x, y + 6, z));
			context.waitTicks(5);

			// Soul Sand basin filled with Soulfire Lava + side-by-side cauldrons + dripstone
			server.runCommand("fill %d %d %d %d %d %d minecraft:soul_soil".formatted(x - 5, y - 2, z - 5, x + 7, y, z + 5));
			server.runCommand("fill %d %d %d %d %d %d minecraft:soul_sand".formatted(x - 3, y - 2, z - 3, x + 3, y - 2, z + 3));
			server.runCommand("fill %d %d %d %d %d %d bubbas_world_tweaks:soulfire_lava".formatted(x - 3, y - 1, z - 3, x + 3, y, z + 3));
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 5, y + 1, z - 5, x + 7, y + 18, z + 5));
			server.runCommand("setblock %d %d %d bubbas_world_tweaks:soulfire_lava_cauldron".formatted(x + 5, y + 1, z));
			server.runCommand("setblock %d %d %d minecraft:lava_cauldron".formatted(x + 6, y + 1, z));
			// Dripstone rig over the Lava Cauldron: walled Soulfire Lava source on blackstone
			server.runCommand("fill %d %d %d %d %d %d minecraft:blackstone".formatted(x + 5, y + 5, z - 1, x + 7, y + 6, z + 1));
			server.runCommand("setblock %d %d %d bubbas_world_tweaks:soulfire_lava".formatted(x + 6, y + 6, z));
			server.runCommand("setblock %d %d %d minecraft:pointed_dripstone[vertical_direction=down,thickness=tip]".formatted(x + 6, y + 4, z));
			context.waitTicks(20);

			for (boolean x32 : new boolean[] {false, true}) {
				BubbasWorldTweaksClientGameTest.setPack(context, x32);
				String sfx = x32 ? "-32x" : "";
				BubbasWorldTweaksClientGameTest.hud(context, false);

				context.waitTicks(40);

				context.runOnClient(mc -> mc.player.snapTo(x + 1.5, y + 5.0, z - 8.5, 0.0F, 22.0F));
				context.waitTicks(4);
				context.takeScreenshot("soulfire-lava-pool" + sfx);

				context.runOnClient(mc -> mc.player.snapTo(x + 0.5, y + 0.4, z - 4.2, 0.0F, 22.0F));
				context.waitTicks(4);
				context.takeScreenshot("soulfire-lava-bubbles-close" + sfx);

				context.runOnClient(mc -> mc.player.snapTo(x + 6.0, y + 1.5, z - 4.0, 0.0F, 0.0F));
				context.waitTicks(4);
				context.takeScreenshot("soulfire-lava-cauldron" + sfx);

				// Bucket in hand, standing at the pool edge
				server.runCommand("gamemode creative @p");
				server.runCommand("item replace entity @p weapon.mainhand with bubbas_world_tweaks:soulfire_lava_bucket");
				context.runOnClient(mc -> mc.player.snapTo(x + 0.5, y + 1.0, z - 4.5, 0.0F, 25.0F));
				BubbasWorldTweaksClientGameTest.hud(context, true);
				context.waitTicks(10);
				context.takeScreenshot("soulfire-lava-bucket" + sfx);
				// Under the surface: soul-coloured lava fog, spectator (long) and creative (thick)
				if (!x32) {
					server.runCommand("item replace entity @p weapon.mainhand with minecraft:air");
					BubbasWorldTweaksClientGameTest.hud(context, false);
					context.runOnClient(mc -> mc.player.snapTo(x + 0.5, y - 1.0, z + 0.5, 0.0F, 10.0F));
					context.waitTicks(10);
					context.takeScreenshot("soulfire-lava-under");
					server.runCommand("gamemode spectator @p");
					context.runOnClient(mc -> mc.player.snapTo(x + 0.5, y - 1.0, z + 0.5, 0.0F, 10.0F));
					context.waitTicks(10);
					context.takeScreenshot("soulfire-lava-under-spectator");
				}
				server.runCommand("gamemode spectator @p");
			}
			BubbasWorldTweaksClientGameTest.setPack(context, false);
		}
	}
}
