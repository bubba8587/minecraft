// dte:C6,C8,B22
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

/**
 * Built-out Scuttler Golem rune station showcase (client part {@code scuttler_station}):
 * wide 3/4 view (unassigned glowing sculk runes vs. linked dimmed runes), low angle showing ceiling runes & glyphs
 * above ground barrels, active sinking traversal with sculk runes lit again, and high cutaway overview.
 */
@SuppressWarnings("UnstableApiUsage")
public class ScuttlerStationClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("scuttler_station")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set 6000");

			BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition()).offset(0, 0, 14);
			BlockPos patch1 = origin;
			BlockPos patch2 = origin.offset(24, 0, 0);

			// Build a stone-brick / deepslate workshop room around patch1 (and a partner room at patch2).
			server.runOnServer(s -> buildRoom(s.overworld(), patch1, patch2));
			context.waitFor(mc -> mc.level.getBlockState(patch1).is(Blocks.SCULK), 200);
			server.runOnServer(s -> {
				var player = s.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
			});

			// 1) Setup state: patch 1 carved, Scuttler standing beside it, NO partner patch yet -> sculk runes GLOW!
			tp(server, patch1.getX() + 0.5, patch1.getY() + 1.1, patch1.getZ() + 4.6, 180, 22);
			context.waitTicks(20);
			context.takeScreenshot("scuttler-station-1-setup-glow");

			// 2) Low angle looking up at the back-row barrels & ceiling runes: freshly carve one to show confirmation glow + downward glyphs.
			BlockPos demoCeil = patch1.offset(0, 4, -3);
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				RuneCarvings.carve(level, demoCeil, Direction.DOWN, 4);
				RuneCarvings.CARVED.invoker().carved(level, null, demoCeil, Direction.DOWN);
			});
			tp(server, patch1.getX() + 2.2, patch1.getY() + 1.15, patch1.getZ() + 1.2, 148, -22);
			context.waitTicks(16);
			context.takeScreenshot("scuttler-station-2-ceiling-runes");

			// 3) Carve matching partner patch 2 (rotated corners) + matching ceiling rune -> both patches smoothly DIM!
			server.runOnServer(s -> linkPartner(s.overworld(), patch2));
			tp(server, patch1.getX() + 0.5, patch1.getY() + 1.1, patch1.getZ() + 4.6, 180, 22);
			context.waitTicks(30);
			context.takeScreenshot("scuttler-station-3-ready-dim");

			// 4) Fill one barrel so the Scuttler lifts it and sinks into the 2x2 patch -> sculk runes GLOW during traversal!
			BlockPos fullBarrel = patch1.offset(0, 1, -3);
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				if (level.getBlockEntity(fullBarrel) instanceof BarrelBlockEntity barrel) {
					for (int i = 0; i < barrel.getContainerSize(); i++) {
						barrel.setItem(i, new ItemStack(i == 0 ? Items.DIAMOND : Items.COBBLESTONE, 64));
					}
				}
			});
			tp(server, patch1.getX() + 4.0, patch1.getY() + 2.3, patch1.getZ() + 4.3, 138, 24);
			for (int i = 0; i < 260; i++) {
				boolean sinking = server.computeOnServer(s -> s.overworld()
						.getEntities(ScuttlerGolems.SCUTTLER_GOLEM, e -> true).stream()
						.anyMatch(g -> g.phase() == ScuttlerGolem.State.SINKING && g.sunk(0.0F) > 0.15F));
				if (sinking) {
					break;
				}
				context.waitTick();
			}
			server.runOnServer(s -> s.tickRateManager().setFrozen(true));
			context.waitTicks(4);
			context.takeScreenshot("scuttler-station-4-active-sinking");
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));

			// 5) High cutaway overview from above-front showing the whole room layout (open ceiling above camera).
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				// Clear the front roof strip above the camera so the overview sees cleanly inside.
				for (int dx = -4; dx <= 5; dx++) {
					for (int dz = 2; dz <= 6; dz++) {
						level.setBlock(patch1.offset(dx, 4, dz), Blocks.AIR.defaultBlockState(), 3);
					}
				}
			});
			tp(server, patch1.getX() - 4.2, patch1.getY() + 5.2, patch1.getZ() + 5.8, -142, 34);
			context.waitTicks(15);
			context.takeScreenshot("scuttler-station-5-overview");
		}
	}

	private static void buildRoom(ServerLevel level, BlockPos p1, BlockPos p2) {
		// Floor & room around patch1: 11x11 interior, 4 blocks tall (ceiling at y+4, so 3 blocks above barrels at y+1).
		for (int dx = -5; dx <= 6; dx++) {
			for (int dz = -5; dz <= 6; dz++) {
				boolean edge = dx == -5 || dx == 6 || dz == -5 || dz == 6;
				level.setBlock(p1.offset(dx, 0, dz), ((dx + dz) & 1) == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState(), 3);
				for (int dy = 1; dy <= 3; dy++) {
					boolean wall = (dx == -5 || dx == 6 || dz == -5);
					level.setBlock(p1.offset(dx, dy, dz), wall ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
				}
				// Ceiling: stone bricks with oak planks beams along the barrel rows.
				boolean beam = dz == -3 || dx == -3 || dx == 4;
				level.setBlock(p1.offset(dx, 4, dz), beam ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState(), 3);
				if (edge && dz != 6) {
					level.setBlock(p1.offset(dx, 5, dz), Blocks.AIR.defaultBlockState(), 3);
				}
			}
		}
		// Warm lanterns in the four corners of the room.
		for (BlockPos l : new BlockPos[] {
				p1.offset(-4, 3, -4), p1.offset(5, 3, -4), p1.offset(-4, 3, 4), p1.offset(5, 3, 4)
		}) {
			level.setBlock(l, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 3);
		}
		// 2x2 sculk patch flush in the center of the floor.
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				level.setBlock(p1.offset(dx, 0, dz), Blocks.SCULK.defaultBlockState(), 3);
			}
		}
		// Carve 4-rune patch address on patch 1 (all 4 sculk blocks carved; glows immediately!).
		carve(level, p1.offset(0, 0, 0), Direction.UP, 0);
		carve(level, p1.offset(1, 0, 0), Direction.UP, 10);
		carve(level, p1.offset(0, 0, 1), Direction.UP, 17);
		carve(level, p1.offset(1, 0, 1), Direction.UP, 23);

		// 6 barrels sitting on the floor around the room (back wall, left wall, right wall) + 1 empty drop-off spot.
		BlockPos[] barrelSpots = {
				p1.offset(-2, 1, -3), p1.offset(0, 1, -3), p1.offset(2, 1, -3),
				p1.offset(-3, 1, -1), p1.offset(-3, 1, 1),
				p1.offset(4, 1, -1)
		};
		int[] barrelRunes = {1, 4, 8, 12, 15, 19};
		for (int i = 0; i < barrelSpots.length; i++) {
			level.setBlock(barrelSpots[i], Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), 3);
			carve(level, barrelSpots[i].above(3), Direction.DOWN, barrelRunes[i]);
		}
		// Empty drop-off spot on right wall under rune 22.
		carve(level, p1.offset(4, 4, 1), Direction.DOWN, 22);

		// Spawn a Scuttler Golem beside patch 1.
		ScuttlerGolem golem = ScuttlerGolems.SCUTTLER_GOLEM.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
		golem.snapTo(p1.getX() + 2.4, p1.getY() + 1.0, p1.getZ() + 0.5, 120.0F, 0.0F);
		level.addFreshEntity(golem);
		golem.assignHomePatch(level, p1);

		// Prepare partner pad at p2 (unlinked until shot 3).
		for (int dx = -4; dx <= 5; dx++) {
			for (int dz = -4; dz <= 5; dz++) {
				level.setBlock(p2.offset(dx, 0, dz), Blocks.STONE.defaultBlockState(), 3);
				for (int dy = 1; dy <= 3; dy++) {
					level.setBlock(p2.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
				}
			}
		}
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				level.setBlock(p2.offset(dx, 0, dz), Blocks.SCULK.defaultBlockState(), 3);
			}
		}
		level.setBlock(p2.offset(0, 4, -3), Blocks.STONE.defaultBlockState(), 3);
	}

	private static void linkPartner(ServerLevel level, BlockPos p2) {
		// Same 4-rune multiset {0, 10, 17, 23} in rotated corners!
		carve(level, p2.offset(1, 0, 1), Direction.UP, 17);
		carve(level, p2.offset(0, 0, 1), Direction.UP, 0);
		carve(level, p2.offset(1, 0, 0), Direction.UP, 10);
		carve(level, p2.offset(0, 0, 0), Direction.UP, 23);
		carve(level, p2.offset(0, 4, -3), Direction.DOWN, 4);
	}

	private static void carve(ServerLevel level, BlockPos pos, Direction face, int rune) {
		RuneCarvings.carve(level, pos, face, rune);
		RuneCarvings.CARVED.invoker().carved(level, null, pos, face);
	}

	private static void tp(TestServerContext server, double x, double y, double z, float yaw, float pitch) {
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
	}
}
