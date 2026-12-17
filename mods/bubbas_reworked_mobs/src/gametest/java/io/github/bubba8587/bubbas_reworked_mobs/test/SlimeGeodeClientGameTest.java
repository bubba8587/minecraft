// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeAccess;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeGeodeFeature;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeGeodes;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeTuning;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.GameType;

/** Visual showcase of a half-open Slime Geode, Budding Slime, and a size-8 Largest Slime ({@code -PclientTests=slime_geode}). */
@SuppressWarnings("UnstableApiUsage")
public class SlimeGeodeClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("slime_geode")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			TestServerContext server = sp.getServer();
			BlockPos centre = new BlockPos(0, -52, 0);

			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "time set noon");
				SlimeGeodeFeature.buildGeode(level, centre, 8, Direction.SOUTH, level.getRandom());
				// Spawn a mix of slimes inside the cavity plus a huge size-8 Largest Slime just outside the mouth.
				Slime small = EntityTypes.SLIME.create(level, EntitySpawnReason.STRUCTURE);
				if (small != null) {
					small.setSize(1, true);
					small.setPos(centre.getX() - 2.0, centre.getY() - 3.0, centre.getZ() + 1.0);
					small.setNoAi(true);
					level.addFreshEntity(small);
				}
				Slime med = EntityTypes.SLIME.create(level, EntitySpawnReason.STRUCTURE);
				if (med != null) {
					med.setSize(2, true);
					med.setPos(centre.getX() + 1.5, centre.getY() - 3.0, centre.getZ() + 0.5);
					med.setNoAi(true);
					level.addFreshEntity(med);
				}
				Slime largest = EntityTypes.SLIME.create(level, EntitySpawnReason.STRUCTURE);
				if (largest != null) {
					largest.setSize(SlimeTuning.LARGEST_SIZE, true);
					((SlimeAccess) largest).brm$slimeMind().setAbsorbedCount(largest, 2);
					largest.setPos(centre.getX() + 0.5, centre.getY() - 4.0, centre.getZ() + 10.5);
					largest.setNoAi(true);
					largest.setYRot(180.0F);
					largest.setYBodyRot(180.0F);
					largest.setYHeadRot(180.0F);
					level.addFreshEntity(largest);
				}
			});

			// Shot 1: Half-open exterior showing Mud, Honey, Slime, and Budding Slime layers + Largest Slime in foreground.
			placeCamera(sp, context, centre.getX() + 10.5, centre.getY() + 1.5, centre.getZ() + 21.0,
					centre.getX() + 0.5, centre.getY() - 1.0, centre.getZ() + 3.0);
			context.takeScreenshot("slime-geode-1-exterior");

			// Shot 2: Looking straight into the half-open cavity at the Slime & Budding Slime walls and slimes inside.
			placeCamera(sp, context, centre.getX() - 2.5, centre.getY() - 1.5, centre.getZ() + 10.5,
					centre.getX() + 0.5, centre.getY() - 1.5, centre.getZ() - 2.0);
			context.takeScreenshot("slime-geode-2-cavity");

			// Shot 3: High 3/4 overview showing the full geode shell layers and scale of the Largest Slime.
			placeCamera(sp, context, centre.getX() - 13.0, centre.getY() + 11.0, centre.getZ() + 20.0,
					centre.getX() + 0.5, centre.getY() - 2.0, centre.getZ() + 3.0);
			context.takeScreenshot("slime-geode-3-overview");
		}
	}

	private static void placeCamera(TestSingleplayerContext sp, ClientGameTestContext context,
			double x, double y, double z, double tx, double ty, double tz) {
		double dx = tx - x;
		double dy = ty - (y + 1.62);
		double dz = tz - z;
		double horiz = Math.hypot(dx, dz);
		float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
		float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
		sp.getServer().runOnServer(s -> {
			var player = s.getPlayerList().getPlayers().getFirst();
			player.setGameMode(GameType.SPECTATOR);
			player.teleportTo(s.overworld(), x, y, z, java.util.Set.of(), yaw, pitch, false);
		});
		context.waitTicks(15);
	}
}
