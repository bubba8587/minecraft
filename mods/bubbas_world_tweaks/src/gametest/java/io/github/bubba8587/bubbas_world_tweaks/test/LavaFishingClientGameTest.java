// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.lang.reflect.Field;

import io.github.bubba8587.bubbas_world_tweaks.fishing.LavaFishing;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.block.Blocks;

/**
 * Lava fishing by eye (specs/world-tweaks/lava-fishing.md; client part {@code lavafishing}). A 7x7 lava pool and a Soulfire
 * Lava pool; for each: lava-fishing-bob (the bobber floating), lava-fishing-lure (the flame trail coming in), lava-fishing-bite
 * (the plunge), soul- for Soulfire Lava; lava-fish-icons and -32x (hotbar: the six lava fish and a vanilla cod).
 */
@SuppressWarnings("UnstableApiUsage")
public class LavaFishingClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("lavafishing")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = base.getX();
			int y = base.getY() + 12;
			int z = base.getZ();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("tp @p %d %d %d".formatted(x, y + 4, z - 6));
			context.waitTicks(5);
			server.runCommand("fill %d %d %d %d %d %d minecraft:blackstone".formatted(x - 5, y - 3, z - 8, x + 5, y, z + 5));
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 5, y + 1, z - 8, x + 5, y + 8, z + 5));
			for (String lava : new String[] {"minecraft:lava", "bubbas_world_tweaks:soulfire_lava"}) {
				String prefix = lava.startsWith("minecraft") ? "lava-fishing" : "soul-lava-fishing";
				server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 3, y - 1, z - 3, x + 3, y, z + 3));
				server.runCommand("fill %d %d %d %d %d %d %s".formatted(x - 3, y - 1, z - 3, x + 3, y, z + 3, lava));
				context.waitTicks(10);
				server.runCommand("gamemode survival @p");
				server.runCommand("effect give @p minecraft:resistance infinite 4 true");
				var fluid = (lava.startsWith("minecraft") ? Blocks.LAVA : SoulfireLava.BLOCK).defaultBlockState().getFluidState();
				server.runCommand("item replace entity @p weapon.mainhand with minecraft:fishing_rod[enchantments={\"%s\":1}]"
						.formatted(LavaFishing.needs(fluid).identifier()));
				server.runCommand("tp @p %.1f %d %.1f 0 35".formatted(x + 0.5, y + 1, z - 4.5));
				context.waitTicks(10);
				server.runOnServer(s -> {
					var player = s.getPlayerList().getPlayers().getFirst();
					FishingHook hook = new FishingHook(player, s.overworld(), 0, 0);
					hook.snapTo(x + 0.5, y + 1.3, z + 0.5, 0.0F, 0.0F);
					hook.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
					s.overworld().addFreshEntity(hook);
					set(hook, "timeUntilLured", 100000);
				});
				context.waitTicks(40);
				context.takeScreenshot(prefix + "-bob");
				server.runOnServer(s -> {
					FishingHook hook = s.getPlayerList().getPlayers().getFirst().fishing;
					set(hook, "timeUntilLured", 0);
					set(hook, "timeUntilHooked", 70);
				});
				context.waitTicks(25);
				context.takeScreenshot(prefix + "-lure");
				context.waitTicks(46);
				context.takeScreenshot(prefix + "-bite");
				server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().fishing.discard());
				server.runCommand("gamemode creative @p");
				context.waitTicks(5);
			}
			String[] fish = {"magma_cod", "ember_salmon", "blaze_puffer", "bonefish", "soul_salmon", "ghost_puffer"};
			for (int i = 0; i < fish.length; i++) {
				server.runCommand("item replace entity @p hotbar.%d with bubbas_world_tweaks:%s".formatted(i, fish[i]));
			}
			server.runCommand("item replace entity @p hotbar.6 with minecraft:cod");
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
			server.runCommand("gamemode survival @p");
			for (boolean x32 : new boolean[] {false, true}) {
				BubbasWorldTweaksClientGameTest.setPack(context, x32);
				context.waitTicks(5);
				context.takeScreenshot("lava-fish-icons" + (x32 ? "-32x" : ""));
			}
			BubbasWorldTweaksClientGameTest.setPack(context, false);
		}
	}

	private static void set(FishingHook hook, String name, int value) {
		try {
			Field field = FishingHook.class.getDeclaredField(name);
			field.setAccessible(true);
			field.setInt(hook, value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
