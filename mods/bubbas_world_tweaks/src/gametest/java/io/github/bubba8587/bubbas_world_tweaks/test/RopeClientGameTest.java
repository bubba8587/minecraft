// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.rope.RopeAnchorEntity;
import io.github.bubba8587.bubbas_world_tweaks.rope.Ropes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.TripWireHookBlock;

/** Visual client test ("rope") capturing hanging and sagging-span Ropes & Swinging Vines. */
@SuppressWarnings("UnstableApiUsage")
public class RopeClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("rope")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = origin.getX();
			int y = origin.getY() + 14;
			int z = origin.getZ();

			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 6000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");

			// Clear arena and build a stone bridge / cliff + jungle canopy showcase
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 6, y - 2, z - 6, x + 16, y + 14, z + 16));
			// Left stone tower + Tripwire Hook A (hanging rope) & Hook B (spanned rope left)
			server.runCommand("fill %d %d %d %d %d %d minecraft:stone_bricks".formatted(x, y, z, x + 1, y + 10, z + 1));
			// Right stone tower + Tripwire Hook C (spanned rope right)
			server.runCommand("fill %d %d %d %d %d %d minecraft:stone_bricks".formatted(x + 10, y, z, x + 11, y + 10, z + 1));

			// Jungle tree canopy pair in the background (z + 6) for Swinging Vines
			server.runCommand("fill %d %d %d %d %d %d minecraft:jungle_log".formatted(x, y, z + 6, x, y + 9, z + 6));
			server.runCommand("fill %d %d %d %d %d %d minecraft:jungle_leaves[persistent=true]".formatted(x - 1, y + 9, z + 5, x + 2, y + 11, z + 7));
			server.runCommand("fill %d %d %d %d %d %d minecraft:jungle_log".formatted(x + 10, y, z + 6, x + 10, y + 10, z + 6));
			server.runCommand("fill %d %d %d %d %d %d minecraft:jungle_leaves[persistent=true]".formatted(x + 8, y + 10, z + 5, x + 11, y + 12, z + 7));

			BlockPos hookHang = new BlockPos(x + 2, y + 9, z);
			BlockPos hookSpanA = new BlockPos(x + 2, y + 9, z + 1);
			BlockPos hookSpanB = new BlockPos(x + 9, y + 9, z + 1);
			BlockPos leafHang = new BlockPos(x + 2, y + 9, z + 5);
			BlockPos leafSpanA = new BlockPos(x + 2, y + 9, z + 6);
			BlockPos leafSpanB = new BlockPos(x + 8, y + 10, z + 6);

			server.runOnServer(s -> {
				var level = s.overworld();
				level.setBlockAndUpdate(hookHang, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.EAST));
				level.setBlockAndUpdate(hookSpanA, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.EAST));
				level.setBlockAndUpdate(hookSpanB, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.WEST));
				level.setBlockAndUpdate(leafHang, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));

				// 1. Hanging Rope (8 blocks)
				RopeAnchorEntity rHang = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
				if (rHang != null) {
					rHang.configure(hookHang, false, 8, 0, false);
					level.addFreshEntity(rHang);
					rHang.deployHanging();
				}
				// 2. Sagging Rope Span between Hook A & Hook B
				RopeAnchorEntity rSpan = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
				if (rSpan != null) {
					rSpan.configureSpan(hookSpanA, hookSpanB, false, 0, false);
					level.addFreshEntity(rSpan);
				}
				// 3. Hanging Swinging Vine from Jungle Leaves
				RopeAnchorEntity vHang = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
				if (vHang != null) {
					vHang.configure(leafHang, true, 7, 0, false);
					level.addFreshEntity(vHang);
					vHang.deployHanging();
				}
				// 4. Natural Sagging Swinging Vine Span between Jungle canopies
				RopeAnchorEntity vSpan = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.CHUNK_GENERATION);
				if (vSpan != null) {
					vSpan.configureSpan(leafSpanA, leafSpanB, true, 50, true);
					level.addFreshEntity(vSpan);
				}
			});

			BubbasWorldTweaksClientGameTest.hud(context, false);
			context.waitTicks(12);

			// Shot 1: Overview of both hanging & sagging-span Ropes (front) and Swinging Vines (canopy behind)
			aimAt(context, x + 5.5, y + 6.0, z + 3.0, x + 5.5, y + 8.5, z - 10.5);
			context.waitTicks(6);
			context.takeScreenshot("rope-and-vine-showcase");

			// Shot 2: Close-up of Tripwire Hook + hanging knotted Rope + 3D braided catenary Rope span
			aimAt(context, x + 3.0, y + 6.5, z + 0.8, x + 5.5, y + 8.0, z - 4.2);
			context.waitTicks(4);
			context.takeScreenshot("rope-hook-closeup");

			// Shot 3: Close-up of Swinging Vine (3D hanging leafy vine + draped catenary canopy vine)
			aimAt(context, x + 4.5, y + 7.5, z + 5.8, x + 4.5, y + 7.8, z + 1.4);
			context.waitTicks(4);
			context.takeScreenshot("rope-vine-closeup");

			// Shots 5 and 6: a rope and a vine swaying back next to hanging ones
			BlockPos hookStill = new BlockPos(x + 1, y + 9, z - 1);
			BlockPos hookSway = new BlockPos(x, y + 9, z - 1);
			BlockPos leafSway = new BlockPos(x + 4, y + 9, z + 5);
			server.runOnServer(s -> {
				var level = s.overworld();
				level.setBlockAndUpdate(hookStill, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.NORTH));
				level.setBlockAndUpdate(hookSway, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.NORTH));
				level.setBlockAndUpdate(leafSway, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				RopeAnchorEntity still = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
				still.configure(hookStill, false, 6, 0, false);
				level.addFreshEntity(still);
				still.deployHanging();
				RopeAnchorEntity sway = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
				sway.configure(hookSway, false, 6, 0, false);
				level.addFreshEntity(sway);
				sway.settleFrom(new net.minecraft.world.phys.Vec3(-2.0, -5.6, 0.0));
				RopeAnchorEntity vineSway = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
				vineSway.configure(leafSway, true, 7, 0, false);
				level.addFreshEntity(vineSway);
				vineSway.settleFrom(new net.minecraft.world.phys.Vec3(2.0, -6.6, 0.0));
			});
			aimAt(context, x + 0.5, y + 6.0, z - 0.5, x + 0.5, y + 6.5, z - 6.5);
			context.waitTicks(3);
			context.takeScreenshot("rope-swaying-beside-hanging");
			aimAt(context, x + 3.5, y + 6.0, z + 5.5, x + 3.5, y + 6.5, z + 1.9);
			context.waitTicks(1);
			context.takeScreenshot("vine-swaying-beside-hanging");

			// Shot 4: Wool in the Loom shows 2 Rope in the result slot
			BlockPos loom = new BlockPos(x + 4, y + 3, z + 1);
			server.runOnServer(s -> {
				var level = s.overworld();
				level.setBlockAndUpdate(loom, Blocks.LOOM.defaultBlockState());
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.openMenu(new SimpleMenuProvider(
						(id, inventory, p) -> new LoomMenu(id, inventory, ContainerLevelAccess.create(level, loom)),
						Component.translatable("container.loom")));
				player.containerMenu.getSlot(0).set(new ItemStack(Items.WOOL.pick(DyeColor.WHITE), 4));
			});
			context.waitTicks(10);
			boolean ropeShown = context.computeOnClient(mc -> mc.player.containerMenu.getSlot(3).getItem().is(Ropes.ROPE));
			if (!ropeShown) {
				throw new AssertionError("Loom with Wool should show Rope in its result slot");
			}
			BubbasWorldTweaksClientGameTest.hud(context, true);
			context.takeScreenshot("rope-loom-weave");
			context.runOnClient(mc -> mc.player.closeContainer());
			context.waitTicks(2);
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
