// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Cinematic stills of The Beginning (client part {@code beginningcinema}, only when named): no GUI or hand, spectator,
 * 1920x1080 at FOV 70, the same cameras before Finality (every plinth filled, the altar waiting) and after it under
 * the galaxy, plus Finality Island. Run under {@code xvfb-run -s "-screen 0 1920x1080x24"}.
 */
@SuppressWarnings("UnstableApiUsage")
public class BeginningCinemaClientGameTest implements FabricClientGameTest {
	private static final int Y = BeginningTuning.PLAZA_Y;
	private static final int FZ = BeginningTuning.FINALITY_ISLAND_Z;
	private static final int FY = BeginningTuning.FINALITY_ISLAND_Y;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.named("beginningcinema")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			context.runOnClient(mc -> {
				mc.options.cloudStatus().set(CloudStatus.FANCY);
				mc.options.renderDistance().set(12);
				mc.options.broadcastOptions();
			});
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule advance_time true");
			server.runOnServer(s -> {
				ServerLevel beginning = BeginningSanctuary.level(s);
				BeginningSanctuary.ensureReady(beginning);
				for (var dim : new Identifier[] {BeginningTuning.OVERWORLD_ID, BeginningTuning.NETHER_ID, BeginningTuning.END_ID}) {
					BeginningSanctuary.onDimensionLinked(s, dim, new BlockPos(0, 70, 0));
				}
				for (var plinth : BeginningSanctuaryBuilder.PLINTHS) {
					beginning.setBlock(plinth.statuePos(), plinth.type() == TotemType.SIFTING ? BeginningSanctuaryBuilder.siftingStatue()
							: TotemStatueBlock.stateFor(plinth.type()), Block.UPDATE_ALL);
					BeginningSanctuary.onStatuePlaced(beginning, plinth.statuePos(), plinth.type());
				}
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.teleport(new TeleportTransition(beginning, new Vec3(0.5, Y + 3.0, 14.5), Vec3.ZERO, 180.0F, 0.0F,
						TeleportTransition.DO_NOTHING));
				player.setGameMode(GameType.SPECTATOR);
			});
			context.waitFor(mc -> mc.level != null && BeginningTuning.isBeginning(mc.level), 200);
			// The isles fit well inside render distance 12; a square chunk wait never completes on a round view
			context.waitTicks(160);
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
				mc.options.fov().set(70);
			});
			context.getInput().resizeWindow(1920, 1080);
			context.waitTicks(20);
			shots(context, server, "before");

			// Finality: the Totem of the Beginning on the Heart Altar
			server.runOnServer(s -> {
				ServerLevel beginning = BeginningSanctuary.level(s);
				beginning.setBlock(BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemStatueBlock.stateFor(TotemType.BEGINNING), Block.UPDATE_ALL);
				BeginningSanctuary.onStatuePlaced(beginning, BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemType.BEGINNING);
			});
			context.waitTicks(BeginningTuning.SKY_FADE_TICKS + 160);
			shots(context, server, "after");
			// Finality Island: up its bridge, the sanctum close, and from beyond it back over the isles
			shot(context, server, 24.5, FY + 3.0, FZ + 26.5, 135.0F, 6.0F, "beginningcinema-after-finality-bridge");
			shot(context, server, 1.5, FY + 5.0, FZ + 11.5, 176.0F, 20.0F, "beginningcinema-after-finality-sanctum");
			shot(context, server, -9.5, FY + 9.0, FZ - 14.5, -10.0F, 14.0F, "beginningcinema-after-finality-lookback");
			shot(context, server, 30.5, FY - 9.0, FZ + 12.5, 116.0F, -9.0F, "beginningcinema-after-finality-below");

			context.getInput().resizeWindow(854, 480);
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	private static void shots(ClientGameTestContext context, TestServerContext server, String sky) {
		String p = "beginningcinema-" + sky + "-";
		// The whole sanctuary from high off the south-east
		shot(context, server, 32.5, Y + 13.0, 38.5, 138.0F, 13.0F, p + "establishing");
		// Low over the east bridge, the plaza and its ring of statues ahead
		shot(context, server, 17.5, Y + 2.2, 2.5, 84.0F, 4.0F, p + "east-bridge");
		// The upside-down cairn hanging over the clouds, from the side and below deck
		shot(context, server, 27.5, Y - 14.0, 14.5, 118.0F, -14.0F, p + "cairn");
		// Down the north bridge to the Overworld gate
		shot(context, server, 0.5, Y + 2.0, -13.5, 180.0F, 2.0F, p + "north-bridge");
		// The Heart Altar between its plinths
		shot(context, server, 5.5, Y + 2.4, 6.5, 142.0F, 14.0F, p + "altar");
		// From the west, out past the End island, toward the galaxy's core in the east
		shot(context, server, -62.5, Y + 12.0, 14.5, 258.0F, 4.0F, p + "from-west");
		// Under the clouds, looking up at the isles
		shot(context, server, -12.5, Y - 30.0, 34.5, 200.0F, -34.0F, p + "from-below");
		// Straight down over the plaza
		shot(context, server, 0.5, Y + 44.0, 0.5, 180.0F, 90.0F, p + "overhead");
	}

	private static void shot(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch,
			String name) {
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().connection.teleport(x, y, z, yaw, pitch));
		context.waitTicks(25);
		context.takeScreenshot(name);
	}
}
