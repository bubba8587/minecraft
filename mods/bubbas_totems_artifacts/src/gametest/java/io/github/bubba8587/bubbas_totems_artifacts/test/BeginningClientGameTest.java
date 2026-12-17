// dte:A4,C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.Locale;

import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningSanctuary;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningState;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningTuning;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.DimensionSlot;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Visual verification of The Beginning dimension (client part {@code beginning}). */
public class BeginningClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("beginning")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamemode spectator @p");

			// Build sanctuary, link all available dimensions, place all 11 outer statues + Beginning statue to trigger Finality.
			server.runOnServer(s -> {
				ServerLevel beginning = s.getLevel(BeginningTuning.THE_BEGINNING);
				if (beginning == null) {
					throw new AssertionError("The Beginning dimension not loaded in singleplayer");
				}
				BeginningSanctuary.ensureReady(beginning);
				for (DimensionSlot slot : DimensionSlot.values()) {
					if (slot.isAvailable(s)) {
						BeginningState.setLink(s, slot, new BlockPos(0, 70, 0), Direction.Axis.X);
					}
				}
				BeginningSanctuary.syncGates(beginning);
				BlockPos[] ring = {
						new BlockPos(2, BeginningTuning.SANCTUARY_Y + 2, -6), new BlockPos(5, BeginningTuning.SANCTUARY_Y + 2, -5),
						new BlockPos(6, BeginningTuning.SANCTUARY_Y + 2, -2), new BlockPos(6, BeginningTuning.SANCTUARY_Y + 2, 2),
						new BlockPos(5, BeginningTuning.SANCTUARY_Y + 2, 5), new BlockPos(2, BeginningTuning.SANCTUARY_Y + 2, 6),
						new BlockPos(-2, BeginningTuning.SANCTUARY_Y + 2, 6), new BlockPos(-5, BeginningTuning.SANCTUARY_Y + 2, 5),
						new BlockPos(-6, BeginningTuning.SANCTUARY_Y + 2, 2), new BlockPos(-6, BeginningTuning.SANCTUARY_Y + 2, -2),
						new BlockPos(-5, BeginningTuning.SANCTUARY_Y + 2, -5)
				};
				for (int i = 0; i < BeginningSanctuary.RING_TOTEMS.size(); i++) {
					beginning.setBlock(ring[i], TotemStatueBlock.stateFor(BeginningSanctuary.RING_TOTEMS.get(i)), 3);
				}
				beginning.setBlock(BeginningSanctuary.HEART_ALTAR_STATUE, TotemStatueBlock.stateFor(TotemType.BEGINNING), 3);
				BeginningSanctuary.onStatuePlaced(beginning, BeginningSanctuary.HEART_ALTAR_STATUE, TotemType.BEGINNING, null);

				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.teleport(new TeleportTransition(beginning, new Vec3(24.0, 102.0, 24.0), Vec3.ZERO, 135.0F, 35.0F, TeleportTransition.DO_NOTHING));
			});
			context.waitTicks(20);
			sp.getConnection().waitForChunksRender();
			context.waitTicks(10);
			context.takeScreenshot("beginning-overview");

			// Shot 2: eye-level on Overworld bridge facing the 14-rune pure-white Overworld Gate.
			server.runOnServer(s -> {
				ServerLevel beginning = s.getLevel(BeginningTuning.THE_BEGINNING);
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.teleport(new TeleportTransition(beginning, new Vec3(0.0, 82.0, -11.0), Vec3.ZERO, 180.0F, 4.0F, TeleportTransition.DO_NOTHING));
			});
			context.waitTicks(15);
			context.takeScreenshot("beginning-gate");

			// Shot 3: eye-level looking across the Totem Sanctuary & Heart Altar.
			server.runOnServer(s -> {
				ServerLevel beginning = s.getLevel(BeginningTuning.THE_BEGINNING);
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.teleport(new TeleportTransition(beginning, new Vec3(0.5, 83.2, 8.5), Vec3.ZERO, 180.0F, 12.0F, TeleportTransition.DO_NOTHING));
			});
			context.waitTicks(15);
			context.takeScreenshot("beginning-sanctum");

			// Shot 4: looking up the 5th ascending bridge behind the Overworld Gate toward Finality Island & Totem of Unending.
			server.runOnServer(s -> {
				ServerLevel beginning = s.getLevel(BeginningTuning.THE_BEGINNING);
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.teleport(new TeleportTransition(beginning, new Vec3(9.0, 88.0, -21.0), Vec3.ZERO, 152.0F, -10.0F, TeleportTransition.DO_NOTHING));
			});
			context.waitTicks(15);
			context.takeScreenshot("beginning-finality");
		}
	}
}
