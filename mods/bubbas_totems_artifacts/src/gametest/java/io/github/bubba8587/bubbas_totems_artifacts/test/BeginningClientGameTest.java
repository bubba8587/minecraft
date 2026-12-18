// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Client visual check for The Beginning dimension (client part {@code beginning}):
 * plaza + Heart Altar + plinths + clouds below, lit Overworld 14-rune white gate,
 * and Finality Island with the Totem of Unending statue and item.
 */
@SuppressWarnings("UnstableApiUsage")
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

			// Build The Beginning, link Overworld + reveal Nether, and teleport player into the plaza
			server.runOnServer(s -> {
				ServerLevel beginning = BeginningSanctuary.level(s);
				BeginningSanctuary.ensureReady(beginning);
				BeginningSanctuary.onDimensionLinked(s, BeginningTuning.OVERWORLD_ID, new BlockPos(0, 70, 0));
				BeginningSanctuary.onDimensionVisited(s, BeginningTuning.NETHER_ID);
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleport(new TeleportTransition(beginning, new Vec3(0.5, BeginningTuning.PLAZA_Y + 6.0, 14.5),
						Vec3.ZERO, 180.0F, 18.0F, TeleportTransition.DO_NOTHING));
			});
			context.waitFor(mc -> mc.level != null && BeginningTuning.isBeginning(mc.level), 200);
			sp.getConnection().waitForChunksRender();
			context.waitTicks(20);
			context.takeScreenshot("beginning-plaza");

			// Looking south past the altar: the Sifting statue and the quadrant dissolving into the void
			server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().connection.teleport(
					0.5, BeginningTuning.PLAZA_Y + 3.0, 4.5, 0.0F, 14.0F));
			context.waitTicks(15);
			context.takeScreenshot("beginning-south");

			// The Sifting statue close up, from the void side
			server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().connection.teleport(
					-2.5, BeginningTuning.PLAZA_Y + 1.0, 10.4, 180.0F, 12.0F));
			context.waitTicks(10);
			context.takeScreenshot("beginning-sifting-statue");

			// From above: the 12-plinth ring
			server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().connection.teleport(
					0.5, BeginningTuning.PLAZA_Y + 26.0, 0.5, 180.0F, 90.0F));
			context.waitTicks(15);
			context.takeScreenshot("beginning-ring-top");

			// Move in front of the lit Overworld 14-rune white gate
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.teleportTo(0.5, BeginningTuning.PLAZA_Y + 2.2, -BeginningTuning.GATE_DISTANCE + 7.5);
				player.setYRot(180.0F);
				player.setXRot(4.0F);
				player.connection.teleport(0.5, BeginningTuning.PLAZA_Y + 2.2, -BeginningTuning.GATE_DISTANCE + 7.5, 180.0F, 4.0F);
			});
			context.waitTicks(15);
			context.takeScreenshot("beginning-overworld-gate");

			// Close up: the gate's runes glow near-white, the two keystones stay plain
			server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().connection.teleport(
					0.5, BeginningTuning.PLAZA_Y + 2.6, -BeginningTuning.GATE_DISTANCE + 3.5, 180.0F, 4.0F));
			context.waitTicks(10);
			context.takeScreenshot("beginning-overworld-gate-near");

			// Complete all 11 plinths + link Nether & End + trigger Finality, then view Finality Island & Totem of Unending
			server.runOnServer(s -> {
				ServerLevel beginning = BeginningSanctuary.level(s);
				BeginningSanctuary.onDimensionLinked(s, BeginningTuning.NETHER_ID, new BlockPos(0, 70, 0));
				BeginningSanctuary.onDimensionLinked(s, BeginningTuning.END_ID, new BlockPos(0, 70, 0));
				for (var plinth : BeginningSanctuaryBuilder.PLINTHS) {
					beginning.setBlock(plinth.statuePos(), TotemStatueBlock.stateFor(plinth.type()), Block.UPDATE_ALL);
					BeginningSanctuary.onStatuePlaced(beginning, plinth.statuePos(), plinth.type());
				}
				beginning.setBlock(BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemStatueBlock.stateFor(TotemType.BEGINNING), Block.UPDATE_ALL);
				BeginningSanctuary.onStatuePlaced(beginning, BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemType.BEGINNING);

				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOTEM_OF_UNENDING));
				player.connection.teleport(3.5, BeginningTuning.FINALITY_ISLAND_Y + 2.5, BeginningTuning.FINALITY_ISLAND_Z + 5.5, 148.0F, 14.0F);
			});
			context.waitTicks(20);
			context.takeScreenshot("beginning-finality");
		}
	}
}
