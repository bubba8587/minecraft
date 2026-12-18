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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Client visual check of The Beginning's sky (client part {@code beginningsky}): the white void before Finality,
 * the fade, and the galaxy after it, each looking up and at the horizon.
 */
@SuppressWarnings("UnstableApiUsage")
public class BeginningSkyClientGameTest implements FabricClientGameTest {
	private static final String PACK_32X = "bubbas_totems_artifacts:bubbas_totems_artifacts_32x";

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("beginningsky")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			context.runOnClient(mc -> mc.options.cloudStatus().set(CloudStatus.FANCY));
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			// Test worlds hold time still; the fade runs on the sky's clock, which only ticks while time advances
			server.runCommand("gamerule advance_time true");
			server.runOnServer(s -> {
				ServerLevel beginning = BeginningSanctuary.level(s);
				BeginningSanctuary.ensureReady(beginning);
				BeginningSanctuary.onDimensionLinked(s, BeginningTuning.OVERWORLD_ID, new BlockPos(0, 70, 0));
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleport(new TeleportTransition(beginning, new Vec3(0.5, BeginningTuning.PLAZA_Y + 3.0, 14.5),
						Vec3.ZERO, 180.0F, 0.0F, TeleportTransition.DO_NOTHING));
			});
			context.waitFor(mc -> mc.level != null && BeginningTuning.isBeginning(mc.level), 200);
			sp.getConnection().waitForChunksRender();
			context.waitTicks(20);
			shots(context, server, "white");

			// Finality: every plinth filled, every dimension linked, the Totem of the Beginning on the altar
			server.runOnServer(s -> {
				ServerLevel beginning = BeginningSanctuary.level(s);
				BeginningSanctuary.onDimensionLinked(s, BeginningTuning.NETHER_ID, new BlockPos(0, 70, 0));
				BeginningSanctuary.onDimensionLinked(s, BeginningTuning.END_ID, new BlockPos(0, 70, 0));
				for (var plinth : BeginningSanctuaryBuilder.PLINTHS) {
					beginning.setBlock(plinth.statuePos(), plinth.type() == TotemType.SIFTING ? BeginningSanctuaryBuilder.siftingStatue()
							: TotemStatueBlock.stateFor(plinth.type()), Block.UPDATE_ALL);
					BeginningSanctuary.onStatuePlaced(beginning, plinth.statuePos(), plinth.type());
				}
				beginning.setBlock(BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemStatueBlock.stateFor(TotemType.BEGINNING), Block.UPDATE_ALL);
				BeginningSanctuary.onStatuePlaced(beginning, BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemType.BEGINNING);
				s.getPlayerList().getPlayers().getFirst().connection.teleport(0.5, BeginningTuning.PLAZA_Y + 3.0, 14.5, 180.0F, -35.0F);
			});
			context.waitTicks(BeginningTuning.SKY_FADE_TICKS * 3 / 5);
			context.takeScreenshot("beginningsky-fade");
			context.waitTicks(BeginningTuning.SKY_FADE_TICKS + 60);
			shots(context, server, "galaxy");
			setPack(context, true);
			shot(context, server, 0.5, BeginningTuning.PLAZA_Y + 3.0, 14.5, 180.0F, 4.0F, "beginningsky-galaxy-horizon-32x");
			shot(context, server, -6.5, BeginningTuning.PLAZA_Y + 3.0, 8.5, 225.0F, -25.0F, "beginningsky-galaxy-northeast-32x");
			setPack(context, false);
		}
	}

	private static void shots(ClientGameTestContext context, TestServerContext server, String sky) {
		// The plaza and the north bridge to the horizon
		shot(context, server, 0.5, BeginningTuning.PLAZA_Y + 3.0, 14.5, 180.0F, 4.0F, "beginningsky-" + sky + "-horizon");
		// Looking up over the altar
		shot(context, server, 0.5, BeginningTuning.PLAZA_Y + 2.0, 10.5, 200.0F, -70.0F, "beginningsky-" + sky + "-up");
		// The isles from off the south-west, the clouds below
		shot(context, server, -26.5, BeginningTuning.PLAZA_Y + 9.0, 30.5, 220.0F, 14.0F, "beginningsky-" + sky + "-isles");
		// Towards the north-east, the way the galaxy's core stands
		shot(context, server, -6.5, BeginningTuning.PLAZA_Y + 3.0, 8.5, 225.0F, -25.0F, "beginningsky-" + sky + "-northeast");
		// The core's silhouette: the plaza island from the side, from the End island, and its south edge
		shot(context, server, 19.5, BeginningTuning.PLAZA_Y - 8.0, 16.5, 130.0F, -10.0F, "beginningsky-" + sky + "-side");
		shot(context, server, -33.5, BeginningTuning.PLAZA_Y + 3.0, 0.5, 270.0F, 6.0F, "beginningsky-" + sky + "-from-end");
		shot(context, server, 14.5, BeginningTuning.PLAZA_Y + 2.0, 22.5, 150.0F, 12.0F, "beginningsky-" + sky + "-south-edge");
	}

	private static void setPack(ClientGameTestContext context, boolean on) {
		boolean changed = context.computeOnClient(mc -> {
			PackRepository repo = mc.getResourcePackRepository();
			if (repo.getSelectedIds().contains(PACK_32X) == on) {
				return false;
			}
			if (on) {
				repo.addPack(PACK_32X);
			} else {
				repo.removePack(PACK_32X);
			}
			mc.options.updateResourcePacks(repo);
			return true;
		});
		if (changed) {
			context.waitTicks(2);
			context.waitFor(mc -> mc.gui.overlay() == null, 1200);
			context.waitTicks(5);
		}
	}

	private static void shot(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch,
			String name) {
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().connection.teleport(x, y, z, yaw, pitch));
		context.waitTicks(15);
		context.takeScreenshot(name);
	}
}
