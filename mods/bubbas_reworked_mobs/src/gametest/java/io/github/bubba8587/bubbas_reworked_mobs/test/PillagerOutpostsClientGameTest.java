// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Pillager outposts as camps, in a real world (seed 20261116; specs/monster-camps/banners-and-resets.md; client part
 * {@code pillageroutposts}): the nearest natural outpost's roster appears for a survival player, its captain and
 * lookouts are counted, and it is shot from the side (pillager-outpost-side), from above the tower (-above) and on
 * its top floor (-top); then its banners are broken and the cleared cue is shot (-cleared).
 */
@SuppressWarnings("UnstableApiUsage")
public class PillagerOutpostsClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("pillageroutposts")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> {
					s.setWorldType(new WorldCreationUiState.WorldTypeEntry(
							s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
					s.setSeed("20261116");
					s.setGenerateStructures(true);
					s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
				})
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode spectator @p");
			BlockPos found = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				var outpost = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.PILLAGER_OUTPOST);
				var pair = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(outpost), BlockPos.ZERO, 100, false);
				return pair == null ? null : pair.getFirst();
			});
			if (found == null) {
				throw new AssertionError("no natural pillager outpost found");
			}
			server.runCommand("gamemode creative @p"); // spectators don't find camps
			tp(context, server, found.getX() + 0.5, 140, found.getZ() + 0.5, 0, 90);
			sp.getConnection().waitForChunksRender();
			context.waitTicks(60);
			CampSite site = server.computeOnServer(s -> nearest(s.overworld(), found));
			if (site == null || site.tower() == null) {
				throw new AssertionError("outpost at " + found.toShortString() + " not registered with its tower: " + site);
			}
			var tower = site.tower();
			BlockPos t = tower.getCenter();
			// A survival player near: the roster appears.
			server.runCommand("gamemode survival @p");
			server.runCommand("effect give @p minecraft:resistance infinite 4 true");
			server.runCommand("effect give @p minecraft:invisibility infinite 0 true");
			int ground = server.computeOnServer(s -> s.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					t.getX() + 22, t.getZ()));
			tp(context, server, t.getX() + 22.5, Math.max(ground + 3, tower.minY() + 4), t.getZ() + 0.5, 90, 20);
			context.waitTicks(60);
			String report = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				int total = 0;
				int captains = 0;
				int up = 0;
				for (var id : site.members()) {
					if (level.getEntity(id) instanceof Mob mob) {
						total++;
						if (mob instanceof net.minecraft.world.entity.raid.Raider r && r.isCaptain()) {
							captains++;
						}
						if (tower.isInside(mob.blockPosition()) && mob.getBlockY() > tower.minY() + 8) {
							up++;
						}
					}
				}
				long pillagers = level.getEntitiesOfClass(net.minecraft.world.entity.monster.illager.Pillager.class,
						net.minecraft.world.phys.AABB.of(site.box()).inflate(32)).size();
				return "roster " + total + " (want " + (CampTuning.OUTPOST_ROSTER + 1) + "), captains " + captains + ", up the tower " + up
						+ ", pillagers about " + pillagers + ", armed " + site.armed();
			});
			System.out.println("[pillageroutposts] outpost at " + found.toShortString() + " tower " + tower + ": " + report);
			context.takeScreenshot("pillager-outpost-side");
			server.runCommand("gamemode spectator @p");
			context.takeScreenshot("pillager-outpost-side-2");
			tp(context, server, t.getX() + 0.5, tower.maxY() + 12, t.getZ() + 8.5, 180, 60);
			context.takeScreenshot("pillager-outpost-above");
			tp(context, server, tower.minX() + 3.5, tower.minY() + 15.6, tower.minZ() + 3.5, -45, 15);
			context.takeScreenshot("pillager-outpost-top");
			// Every banner broken: the cleared cue (souls rising, the sound) with a creative player near.
			server.runCommand("gamemode creative @p");
			tp(context, server, t.getX() + 0.5, tower.maxY() + 6, t.getZ() + 16.5, 180, 25);
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				for (BlockPos pos : BlockPos.betweenClosed(site.box().minX(), site.box().minY(), site.box().minZ(), site.box().maxX(), site.box().maxY(), site.box().maxZ())) {
					if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.BannerBlockEntity) {
						level.removeBlock(pos, false);
					}
				}
			});
			context.waitTicks(24);
			context.takeScreenshot("pillager-outpost-cleared");
			context.waitTicks(50);
			context.takeScreenshot("pillager-outpost-cleared-later");
			boolean disarmed = server.computeOnServer(s -> !site.armed());
			if (!disarmed) {
				throw new AssertionError("[pillageroutposts] banners broken but still armed");
			}
			if (!report.startsWith("roster " + (CampTuning.OUTPOST_ROSTER + 1) + " ") || !report.contains("captains 1,")) {
				throw new AssertionError("[pillageroutposts] " + report);
			}
		}
	}

	private static CampSite nearest(ServerLevel level, BlockPos at) {
		CampSite best = null;
		for (CampSite site : CampSites.all(level)) {
			if (site.isOutpost() && (best == null || site.centre().distSqr(at) < best.centre().distSqr(at))) {
				best = site;
			}
		}
		return best;
	}

	private static void tp(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		context.waitTicks(15);
	}
}
