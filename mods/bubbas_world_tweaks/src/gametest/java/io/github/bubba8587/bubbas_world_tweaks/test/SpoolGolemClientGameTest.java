// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolPath;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Spool Golem visual screenshots: close-up above Lodestone (16x & 32x) and cave guideline path (client test "spool"). */
@SuppressWarnings("UnstableApiUsage")
public class SpoolGolemClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("spool")) {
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
			server.runCommand("time set 18000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");

			// Build an atmospheric deepslate cave corridor with an L-bend and a few glow lichen / torches
			server.runCommand("fill %d %d %d %d %d %d minecraft:deepslate".formatted(x - 6, y - 1, z - 6, x + 16, y + 6, z + 18));
			// Main tunnel along +Z, then turning +X
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 2, y, z - 2, x + 3, y + 4, z + 12));
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 1, y, z + 8, x + 12, y + 4, z + 13));
			// Subtle cave detail: cobble/stone floor patches and dim torches on the far walls
			server.runCommand("fill %d %d %d %d %d %d minecraft:cobbled_deepslate".formatted(x - 2, y - 1, z - 2, x + 3, y - 1, z + 12));
			server.runCommand("setblock %d %d %d minecraft:soul_lantern".formatted(x - 2, y + 3, z + 2));
			server.runCommand("setblock %d %d %d minecraft:soul_lantern".formatted(x + 3, y + 3, z + 11));
			server.runCommand("setblock %d %d %d minecraft:soul_lantern".formatted(x + 11, y + 3, z + 10));

			// Build the Spool Golem on a Lodestone at (x, y, z + 1)
			BlockPos lodestone = new BlockPos(x, y, z + 1);
			server.runCommand("setblock %d %d %d minecraft:lodestone".formatted(lodestone.getX(), lodestone.getY(), lodestone.getZ()));
			server.runCommand("setblock %d %d %d minecraft:carved_pumpkin".formatted(lodestone.getX(), lodestone.getY() + 1, lodestone.getZ()));
			context.waitTicks(8);

			// Close-up shots (16x and 32x) hovering above the Lodestone
			BubbasWorldTweaksClientGameTest.hud(context, false);
			server.runOnServer(s -> {
				List<? extends SpoolGolem> list = s.overworld().getEntities(SpoolGolems.SPOOL_GOLEM, e -> true);
				if (!list.isEmpty()) {
					SpoolGolem g = list.getFirst();
					g.setFollowing(true);
					g.setPos(lodestone.getX() + 0.5, lodestone.getY() + 1.35, lodestone.getZ() + 0.5);
					g.setYRot(180.0F);
				}
			});
			context.runOnClient(mc -> {
				mc.player.snapTo(lodestone.getX() + 1.5, lodestone.getY() + 1.75, lodestone.getZ() - 1.3, 35.0F, 12.0F);
			});
			context.waitTicks(12);
			context.takeScreenshot("spool-closeup-16x");

			BubbasWorldTweaksClientGameTest.setPack(context, true);
			context.waitTicks(12);
			context.takeScreenshot("spool-closeup-32x");
			BubbasWorldTweaksClientGameTest.setPack(context, false);

			// Move the Spool Golem down the cave corridor and around the bend, laying a tidy End Rod guideline
			server.runOnServer(s -> {
				List<? extends SpoolGolem> list = s.overworld().getEntities(SpoolGolems.SPOOL_GOLEM, e -> true);
				if (!list.isEmpty()) {
					SpoolGolem g = list.getFirst();
					g.setFollowing(false);
					SpoolPath path = g.spoolPath();
					path.anchor(lodestone);
					Vec3 p0 = SpoolPath.anchorPoint(lodestone);
					path.record(s.overworld(), p0.add(0.4, 0.2, 3.0));
					path.record(s.overworld(), p0.add(0.8, 0.4, 6.0));
					path.record(s.overworld(), p0.add(1.2, 0.5, 9.0));
					path.record(s.overworld(), p0.add(4.5, 0.7, 9.5));
					path.record(s.overworld(), p0.add(8.0, 0.8, 9.5));
					g.setPos(p0.x + 8.5, p0.y + 0.8, p0.z + 9.5);
					// Fire a crisp sonar pulse + normal ticks so the whole chain sparkles clearly
					path.emitParticles(s.overworld(), g.centerPos(), s.overworld().getGameTime(), true);
				}
			});
			context.runOnClient(mc -> {
				mc.player.snapTo(lodestone.getX() - 0.8, lodestone.getY() + 2.1, lodestone.getZ() - 1.4, -18.0F, 14.0F);
			});
			context.waitTicks(10);
			server.runOnServer(s -> {
				List<? extends SpoolGolem> list = s.overworld().getEntities(SpoolGolems.SPOOL_GOLEM, e -> true);
				if (!list.isEmpty()) {
					SpoolGolem g = list.getFirst();
					g.spoolPath().emitParticles(s.overworld(), g.centerPos(), s.overworld().getGameTime(), true);
				}
			});
			context.waitTicks(2);
			context.takeScreenshot("spool-cave-path");

			// Second angle from further in the tunnel looking back along the guideline toward the Lodestone
			context.runOnClient(mc -> {
				mc.player.snapTo(lodestone.getX() + 9.5, lodestone.getY() + 2.4, lodestone.getZ() + 11.2, 128.0F, 14.0F);
			});
			server.runOnServer(s -> {
				List<? extends SpoolGolem> list = s.overworld().getEntities(SpoolGolems.SPOOL_GOLEM, e -> true);
				if (!list.isEmpty()) {
					SpoolGolem g = list.getFirst();
					g.spoolPath().emitParticles(s.overworld(), g.centerPos(), s.overworld().getGameTime(), true);
				}
			});
			context.waitTicks(3);
			context.takeScreenshot("spool-cave-return");
			BubbasWorldTweaksClientGameTest.hud(context, true);
		}
	}
}
