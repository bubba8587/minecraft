// dte:A4,C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.Locale;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Totem of Clear Skies by eye (client part {@code clearskies}): lightning on the statue, then on the holder. */
public class ClearSkiesClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("clearskies")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = base.getX();
			int y = base.getY();
			int z = base.getZ();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 8, y, z - 8, x + 8, y + 5, z + 8));
			server.runCommand("fill %d %d %d %d %d %d minecraft:smooth_stone".formatted(x - 8, y - 1, z - 8, x + 8, y - 1, z + 8));
			server.runCommand("setblock %d %d %d bubbas_totems_artifacts:totem_statue[facing=south,totem=clear_skies]".formatted(x, y, z - 3));
			server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f 180 25", x + 0.5, y, z + 0.5));
			storm(context, server);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(3);
			context.takeScreenshot("clearskies-statue");
			checkClear(server, 20.0F);

			storm(context, server);
			server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOTEM_OF_CLEAR_SKIES)));
			server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f 0 -10", x + 0.5, y, z + 0.5));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(3);
			context.takeScreenshot("clearskies-held");
			checkClear(server, 15.0F);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		}
	}

	private static void storm(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("weather thunder");
		context.waitTicks(110);
	}

	private static void checkClear(TestServerContext server, float health) {
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			if (s.getWeatherData().isRaining() || p.getHealth() != health) {
				throw new AssertionError("raining " + s.getWeatherData().isRaining() + ", health " + p.getHealth() + ", expected " + health);
			}
		});
	}
}
