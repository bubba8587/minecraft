// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherPath;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.phys.Vec3;

/**
 * Tether Golem open-air 2-Lodestone gondola test (client test "tether"):
 * two open platforms separated by a 90-degree corner and 5 blocks of height, with each Lodestone
 * suspended 7 blocks above its platform so vanilla lead physics carries a leashed pig cleanly over open air.
 */
@SuppressWarnings("UnstableApiUsage")
public class TetherGolemClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("tether")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = origin.getX();
			int y = origin.getY() + 18;
			int z = origin.getZ();

			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 6000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");

			// Clear an open sky arena
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 6, y - 2, z - 6, x + 16, y + 18, z + 16));

			// Lower open platform A at y (5x5), with Lodestone A suspended 7 blocks above (nothing below it)
			server.runCommand("fill %d %d %d %d %d %d minecraft:polished_deepslate".formatted(x - 2, y - 1, z - 2, x + 2, y - 1, z + 2));
			BlockPos lodeA = new BlockPos(x, y + 7, z);
			server.runCommand("setblock %d %d %d minecraft:lodestone".formatted(lodeA.getX(), lodeA.getY(), lodeA.getZ()));

			// 90-degree corner marker pillar offset inside the bend
			server.runCommand("fill %d %d %d %d %d %d minecraft:chiseled_tuff_bricks".formatted(x + 4, y - 1, z + 3, x + 5, y + 12, z + 4));
			server.runCommand("setblock %d %d %d minecraft:sea_lantern".formatted(x + 4, y + 13, z + 3));

			// Upper open platform B at y + 5 (5x5), with Lodestone B suspended 7 blocks above at y + 12
			int bx = x + 9;
			int by = y + 5;
			int bz = z + 9;
			server.runCommand("fill %d %d %d %d %d %d minecraft:polished_deepslate".formatted(bx - 2, by - 1, bz - 2, bx + 2, by - 1, bz + 2));
			BlockPos lodeB = new BlockPos(bx, by + 7, bz);
			server.runCommand("setblock %d %d %d minecraft:lodestone".formatted(lodeB.getX(), lodeB.getY(), lodeB.getZ()));

			// Build Tether Golem on suspended Lodestone A
			server.runCommand("setblock %d %d %d minecraft:carved_pumpkin".formatted(lodeA.getX(), lodeA.getY() + 1, lodeA.getZ()));
			context.waitTicks(6);

			Vec3 aPt = TetherPath.anchorPoint(lodeA);
			Vec3 cornerPt = new Vec3(x + 0.5, y + 10.5, bz + 0.5);
			Vec3 bPt = TetherPath.anchorPoint(lodeB);
			Vec3 platformBCenter = new Vec3(bx + 0.5, by + 0.5, bz + 0.5);

			server.runOnServer(s -> {
				List<? extends TetherGolem> list = s.overworld().getEntities(TetherGolems.TETHER_GOLEM, e -> true);
				if (list.isEmpty()) {
					throw new AssertionError("expected built Tether Golem");
				}
				TetherGolem g = list.getFirst();
				// Record the L-shaped climbing leg [B -> corner -> A] so parked at A (index 1) it shuttles A -> B
				g.setBasePos(lodeB);
				g.tetherPath().addNode(new Vec3(x + 5.0, by + 7.5, bz + 0.5));
				g.tetherPath().addNode(cornerPt);
				g.tetherPath().addNode(new Vec3(x + 0.5, y + 9.2, z + 4.5));
				g.addStation(lodeA);
				g.setPos(aPt.x, aPt.y - 0.1, aPt.z);

				Pig pig = EntityTypes.PIG.create(s.overworld(), EntitySpawnReason.COMMAND);
				if (pig != null) {
					pig.snapTo(x + 0.5, y, z + 0.5, 0.0F, 0.0F);
					s.overworld().addFreshEntity(pig);
					pig.setLeashedTo(g, true);
				}
			});

			BubbasWorldTweaksClientGameTest.hud(context, false);

			// 1. OVERVIEW: zoomed-out shot from the outer corner showing both open platforms, both suspended Lodestones, the 90-deg corner, and the End Rod line
			aimAt(context, x + 4.5, y + 6.5, z + 4.5, x - 9.5, y + 13.5, z + 15.5);
			context.waitTicks(12);
			pulseLeg(server);
			context.waitTicks(2);
			context.takeScreenshot("tether-course-overview");

			// 2. BEGINNING: Tether Golem hovering above Lodestone A with the pig leashed below on Platform A right at launch
			aimAt(context, x + 0.5, y + 4.0, z + 0.5, x - 7.0, y + 5.5, z - 7.0);
			context.waitTicks(46);
			pulseLeg(server);
			context.waitTicks(2);
			context.takeScreenshot("tether-transit-start");

			// 3. MIDDLE: Tether Golem & dangling leashed pig sailing over open air around the 90-degree corner
			aimAt(context, x + 2.5, y + 7.5, bz - 0.5, x - 9.0, y + 10.0, z + 1.0);
			for (int i = 0; i < 100; i++) {
				context.waitTicks(2);
				boolean nearCorner = server.computeOnServer(s -> {
					List<? extends TetherGolem> list = s.overworld().getEntities(TetherGolems.TETHER_GOLEM, e -> true);
					return !list.isEmpty() && list.getFirst().getZ() >= bz - 1.5;
				});
				if (nearCorner) {
					break;
				}
			}
			pulseLeg(server);
			context.waitTicks(2);
			context.takeScreenshot("tether-transit-middle");

			// 4. END: wait until Tether Golem arrives at Upper Lodestone B and the pig settles onto Upper Platform B
			for (int i = 0; i < 150; i++) {
				context.waitTicks(2);
				boolean arrived = server.computeOnServer(s -> {
					List<? extends TetherGolem> list = s.overworld().getEntities(TetherGolems.TETHER_GOLEM, e -> true);
					if (list.isEmpty()) {
						return false;
					}
					TetherGolem g = list.getFirst();
					return g.stationIndex() == 0 && !g.isReeling() && g.reelPauseTicks() == 0;
				});
				if (arrived) {
					break;
				}
			}
			// Let the dangling pig swing over and settle cleanly onto Upper Platform B
			context.waitTicks(25);
			server.runOnServer(s -> {
				List<? extends TetherGolem> golems = s.overworld().getEntities(TetherGolems.TETHER_GOLEM, e -> true);
				List<? extends Pig> pigs = s.overworld().getEntities(EntityTypes.PIG, e -> true);
				if (golems.isEmpty() || pigs.isEmpty()) {
					throw new AssertionError("missing golem or pig at end");
				}
				double gd = golems.getFirst().centerPos().distanceTo(bPt);
				double pd = pigs.getFirst().position().distanceTo(platformBCenter);
				if (gd > 0.25) {
					throw new AssertionError("Tether Golem did not center over Upper Lodestone B: dist=" + gd);
				}
				if (pd > 4.5) {
					throw new AssertionError("Leashed pig did not land on Upper Platform B: dist=" + pd + " pig=" + pigs.getFirst().position());
				}
			});
			aimAt(context, bx + 0.5, by + 3.8, bz + 0.5, bx + 7.0, by + 6.2, bz + 7.0);
			pulseLeg(server, true);
			context.waitTicks(2);
			context.takeScreenshot("tether-transit-end");

			// 5. CENTERED CLOSE-UP: Tether Golem sitting dead-center above Upper Lodestone B
			aimAt(context, bx + 0.5, by + 7.4, bz + 0.5, bx + 2.6, by + 8.6, bz + 2.6);
			context.waitTicks(4);
			context.takeScreenshot("tether-centered-b");

			// 6. BLOCKED TRAIL: cap Lower Lodestone A (next station) with cobblestone; trail turns red-orange
			server.runCommand("setblock %d %d %d minecraft:cobblestone".formatted(lodeA.getX(), lodeA.getY() + 1, lodeA.getZ()));
			aimAt(context, x + 4.5, y + 7.5, z + 4.5, x - 9.5, y + 13.5, z + 15.5);
			context.waitTicks(12);
			pulseLeg(server, false);
			context.waitTicks(2);
			context.takeScreenshot("tether-blocked-trail");

			BubbasWorldTweaksClientGameTest.hud(context, true);
		}
	}

	private static void pulseLeg(TestServerContext server) {
		pulseLeg(server, true);
	}

	private static void pulseLeg(TestServerContext server, boolean valid) {
		server.runOnServer(s -> {
			List<? extends TetherGolem> list = s.overworld().getEntities(TetherGolems.TETHER_GOLEM, e -> true);
			if (!list.isEmpty()) {
				TetherGolem g = list.getFirst();
				for (TetherPath leg : g.legs()) {
					leg.emitParticles(s.overworld(), g.centerPos(), s.overworld().getGameTime(), true, valid);
				}
			}
		});
	}

	/** Places the spectator camera eye at (px, py, pz) looking straight at (tx, ty, tz). */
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
