// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Chiselled runes (client part {@code runes}): a wall of mixed blocks, 24 of the runes on its face, a rune on top, on a
 * slab, on a grass block and on a dark block. Screenshots runes-near (carved), runes-mid, runes-far (faded), runes-lit (left half powered), runes-night (still powered), runes-top.
 */
@SuppressWarnings("UnstableApiUsage")
public class RunesClientGameTest implements FabricClientGameTest {
	/** Wall width: two rows of it show 24 of the 26 runes. */
	private static final int WIDE = 12;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("runes")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set 6000");
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition()).offset(0, 0, 6);
			server.runOnServer(s -> build(s.overworld(), base));
			context.waitFor(mc -> mc.level.getBlockState(base.offset(0, 1, 0)).is(Blocks.STONE_BRICKS), 200);
			context.runOnClient(mc -> mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHISEL)));
			server.runOnServer(s -> {
				var player = s.getPlayerList().getPlayers().getFirst();
				player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHISEL));
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
			});
			shot(context, server, base, 4, "runes-near");
			shot(context, server, base, 14, "runes-mid");
			shot(context, server, base, 30, "runes-far");
			server.runOnServer(s -> power(s.overworld(), base));
			shot(context, server, base, 4, "runes-lit");
			server.runCommand("time set 18000");
			shot(context, server, base, 6, "runes-night");
			server.runCommand("time set 6000");
			server.runCommand("tp @p %d.5 %d %d.5 180 70".formatted(base.getX() + 5, base.getY() + 6, base.getZ() + 3));
			context.waitTicks(10);
			context.takeScreenshot("runes-top");
		}
	}

	/** From in front of the wall's middle, back this far, at eye level with its middle row. */
	private static void shot(ClientGameTestContext context, TestServerContext server, BlockPos base, int back, String name) {
		server.runCommand("tp @p %d.5 %d %d.5 180 0".formatted(base.getX() + 5, base.getY() + 1, base.getZ() + back + 1));
		context.waitTicks(10);
		context.takeScreenshot(name);
	}

	/** Redstone blocks behind the left half of the wall, lighting its runes. */
	private static void power(ServerLevel level, BlockPos base) {
		for (int x = 0; x < WIDE / 2; x++) {
			for (int y = 0; y < 3; y++) {
				level.setBlock(base.offset(x, y, -1), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	/** A wall 12 wide and 3 high facing south: runes on its two lower rows, plus top, slab, grass (tinted) and dark-block runes. */
	private static void build(ServerLevel level, BlockPos base) {
		BlockState[] mats = { Blocks.STONE_BRICKS.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
				Blocks.SANDSTONE.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), Blocks.CALCITE.defaultBlockState(),
				Blocks.POLISHED_BLACKSTONE.defaultBlockState() };
		for (int x = 0; x < WIDE; x++) {
			for (int y = 0; y < 3; y++) {
				level.setBlock(base.offset(x, y, 0), mats[(x / 2) % mats.length], Block.UPDATE_ALL);
			}
			Runes.set(level, base.offset(x, 1, 0), Direction.SOUTH, x);
			Runes.set(level, base.offset(x, 0, 0), Direction.SOUTH, x + WIDE);
			Runes.set(level, base.offset(x, 2, 0), Direction.UP, (x * 2 + 1) % ChiselTuning.RUNES);
		}
		BlockPos slab = base.offset(4, 0, 2);
		level.setBlock(slab, Blocks.STONE_SLAB.defaultBlockState(), Block.UPDATE_ALL);
		Runes.set(level, slab, Direction.UP, 2);
		Runes.set(level, slab, Direction.SOUTH, 4);
		BlockPos grass = base.offset(6, 0, 2);
		level.setBlock(grass, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		Runes.set(level, grass, Direction.UP, 0);
		Runes.set(level, grass, Direction.SOUTH, 12);
	}
}
