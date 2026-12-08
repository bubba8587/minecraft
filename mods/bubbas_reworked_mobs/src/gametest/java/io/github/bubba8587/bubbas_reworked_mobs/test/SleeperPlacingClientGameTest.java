// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.registry.ModItems;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperItem;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Sleepers placed through the real item-use path (specs/undead/robbing-and-mining.md "Sleeper items"; client part {@code sleeperplace}):
 * against a wall side (sitting, back to the wall), on a floor (lying on its back) and under a ceiling (face down, staying put).
 */
@SuppressWarnings("UnstableApiUsage")
public class SleeperPlacingClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("sleeperplace")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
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
			server.runCommand("time set 6000");
			server.runCommand("weather clear");
			server.runCommand("gamerule show_advancement_messages false");
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 10, y, z - 10, x + 10, y + 6, z + 10));
			server.runCommand("fill %d %d %d %d %d %d minecraft:smooth_stone".formatted(x - 10, y - 1, z - 10, x + 10, y - 1, z + 10));
			// Statues, so the placer's noise wakes none of them; a wall to the west, a ceiling slab to the east, open floor between
			BlockPos wall = new BlockPos(x - 3, y, z - 4);
			BlockPos floor = new BlockPos(x, y - 1, z - 4);
			BlockPos ceiling = new BlockPos(x + 3, y + 2, z - 4);
			server.runCommand("fill %d %d %d %d %d %d minecraft:stone_bricks".formatted(wall.getX(), y, wall.getZ() - 1, wall.getX(), y + 2, wall.getZ() + 1));
			server.runCommand("fill %d %d %d %d %d %d minecraft:stone_bricks".formatted(x + 2, y + 2, z - 5, x + 4, y + 2, z - 3));
			server.runCommand("fill %d %d %d %d %d %d minecraft:stone_bricks".formatted(x + 4, y, z - 5, x + 4, y + 1, z - 5));
			tp(context, server, x + 0.5, y, z + 1.5, 180, 0);
			server.runOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				use(p, SleeperItem.form(ModItems.sleeper(UndeadVariant.SKELETON), true), wall, Direction.EAST);
				use(p, SleeperItem.form(ModItems.sleeper(UndeadVariant.ZOMBIE), true), floor, Direction.UP);
				use(p, SleeperItem.form(ModItems.sleeper(UndeadVariant.STRAY), true), ceiling, Direction.DOWN);
			});
			server.runCommand("gamemode spectator @p");
			context.waitTicks(120); // the advancement toast fades

			tp(context, server, x + 0.5, y + 2.5, z + 2.5, 180, 25);
			context.takeScreenshot("sleeperplace-front");
			tp(context, server, x - 0.5, y + 1.6, z - 1.5, 150, 20);
			context.takeScreenshot("sleeperplace-wall");
			tp(context, server, x + 1.5, y + 0.0, z - 1.5, -135, 0);
			context.takeScreenshot("sleeperplace-ceiling");
		}
	}

	private static void use(ServerPlayer player, ItemStack stack, BlockPos against, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, player.level(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(against).relative(face, 0.5), face, against, false));
	}

	private static void tp(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		context.waitTicks(4);
	}
}
