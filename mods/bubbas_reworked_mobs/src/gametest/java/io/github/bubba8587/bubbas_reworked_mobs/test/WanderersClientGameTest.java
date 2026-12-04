// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.wanderer.Wanderers;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;

/** Visual client test ("wanderers") lining up vanilla Trader + Explorer, Apothecary, and Drover side by side. */
@SuppressWarnings("UnstableApiUsage")
public class WanderersClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("wanderers")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = origin.getX();
			int y = origin.getY() + 10;
			int z = origin.getZ();

			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 6000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");

			// Clean wooden Trader Post boardwalk platform
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 6, y, z - 6, x + 6, y + 8, z + 6));
			server.runCommand("fill %d %d %d %d %d %d minecraft:spruce_planks".formatted(x - 4, y - 1, z - 2, x + 4, y - 1, z + 3));
			server.runCommand("fill %d %d %d %d %d %d minecraft:oak_fence".formatted(x - 4, y, z + 3, x + 4, y, z + 3));
			server.runCommand("setblock %d %d %d minecraft:lantern".formatted(x - 4, y + 1, z + 3));
			server.runCommand("setblock %d %d %d minecraft:lantern".formatted(x + 4, y + 1, z + 3));

			server.runOnServer(s -> {
				var level = s.overworld();
				placeNpc(EntityTypes.WANDERING_TRADER.create(level, EntitySpawnReason.COMMAND), level, x - 3.0, y, z + 1.0);
				placeNpc(Wanderers.WANDERING_EXPLORER.create(level, EntitySpawnReason.COMMAND), level, x - 1.0, y, z + 1.0);
				placeNpc(Wanderers.WANDERING_APOTHECARY.create(level, EntitySpawnReason.COMMAND), level, x + 1.0, y, z + 1.0);
				placeNpc(Wanderers.WANDERING_DROVER.create(level, EntitySpawnReason.COMMAND), level, x + 3.0, y, z + 1.0);
			});

			aimAt(context, x, y + 1.15, z + 1.0, x, y + 1.65, z - 4.4);
			context.waitTicks(10);
			context.takeScreenshot("wanderers-lineup");
		}
	}

	private static void placeNpc(WanderingTrader npc, net.minecraft.server.level.ServerLevel level, double x, double y, double z) {
		if (npc == null) {
			return;
		}
		npc.snapTo(x + 0.5, y, z + 0.5, 180.0F, 0.0F);
		npc.setYHeadRot(180.0F);
		npc.setYBodyRot(180.0F);
		npc.setNoAi(true);
		level.addFreshEntity(npc);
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
