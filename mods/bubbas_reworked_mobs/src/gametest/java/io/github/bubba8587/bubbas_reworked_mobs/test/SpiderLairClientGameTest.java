// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.spider.LairPiece;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderCommand;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderLairs;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTuning;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Giant spider lairs by eye (specs/spiders/lairs.md; client part {@code lairs}): the nearest natural lair at seed
 * 20261122 (the natural test world's), woken, from above (lair-natural-above), from outside its way in
 * (lair-natural-outside), in its glade (lair-natural-glade) and up at its canopy (lair-natural-up); then a jungle, a spruce and a pine lair built on a flat world
 * (lair-&lt;wood&gt; and lair-&lt;wood&gt;-up from the glade).
 */
@SuppressWarnings("UnstableApiUsage")
public class SpiderLairClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("lairs")) {
			return;
		}
		natural(context);
		built(context);
	}

	private static void natural(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> {
					s.setWorldType(new WorldCreationUiState.WorldTypeEntry(
							s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
					s.setSeed("20261122");
					s.setGenerateStructures(true);
					s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
				})
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			setup(server);
			BlockPos found = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				var lair = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(Spiders.LAIR_KEY);
				var near = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(lair), BlockPos.ZERO, 200, false);
				return near == null ? null : near.getFirst();
			});
			if (found == null) {
				throw new AssertionError("no natural lair within 200 chunks of 0 0");
			}
			tp(context, server, found.getX() + 0.5, 140, found.getZ() + 0.5, 0, 90);
			sp.getConnection().waitForChunksRender();
			LairPiece piece = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValueOrThrow(Spiders.LAIR_KEY);
				StructureStart start = level.getChunk(found.getX() >> 4, found.getZ() >> 4, ChunkStatus.FULL).getStartForStructure(structure);
				if (start == null || !(start.getPieces().getFirst() instanceof LairPiece p)) {
					return null;
				}
				SpiderLairs.wake(level, SpiderLairs.register(level, p));
				return p;
			});
			if (piece == null) {
				throw new AssertionError("no lair start at " + found.toShortString());
			}
			BlockPos c = piece.centre();
			System.out.println("[lairs] natural lair at " + c.toShortString() + ", " + piece.trees().size() + " trees, " + piece.wood());
			context.waitTicks(40);
			BlockPos gap = piece.entranceGap();
			double dx = gap.getX() + 0.5 - (c.getX() + 0.5);
			double dz = gap.getZ() + 0.5 - (c.getZ() + 0.5);
			double len = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
			dx /= len;
			dz /= len;
			float in = (float) Math.toDegrees(Math.atan2(dx, -dz)) + 180.0F;
			tp(context, server, c.getX() + 0.5, c.getY() + 52.0, c.getZ() - 34.5, 0, 45);
			context.takeScreenshot("lair-natural-above");
			tp(context, server, c.getX() + 0.5 + dx * 16.0, c.getY() + 2.6, c.getZ() + 0.5 + dz * 16.0, in, 0);
			context.takeScreenshot("lair-natural-outside");
			tp(context, server, c.getX() + 0.5 + dx * 3.0, c.getY() + 1.6, c.getZ() + 0.5 + dz * 3.0, in, -8);
			context.takeScreenshot("lair-natural-glade");
			tp(context, server, c.getX() + 0.5, c.getY() + 1.6, c.getZ() + 0.5, in + 90.0F, -55);
			context.takeScreenshot("lair-natural-up");
		}
	}

	private static void built(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			setup(server);
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			LairPiece.Wood[] woods = LairPiece.Wood.values();
			for (int i = 0; i < woods.length; i++) {
				BlockPos at = base.offset(i * 80, 0, 64);
				int k = i;
				tp(context, server, at.getX() + 0.5, at.getY() + 30, at.getZ() - 30.5, 0, 40);
				sp.getConnection().waitForChunksRender();
				LairPiece piece = server.computeOnServer(s -> {
					LairPiece p = SpiderCommand.build(s.overworld(), at, woods[k], 7L + k);
					SpiderLairs.wake(s.overworld(), SpiderLairs.get(s.overworld(), net.minecraft.world.level.ChunkPos.containing(p.centre()).pack()));
					return p;
				});
				BlockPos c = piece.centre();
				context.waitTicks(40);
				tp(context, server, c.getX() + 26.5, c.getY() + 16.0, c.getZ() - 32.5, 39, 14);
				context.takeScreenshot("lair-" + woods[i].name().toLowerCase(java.util.Locale.ROOT));
				tp(context, server, c.getX() + 0.5, c.getY() + 1.6, c.getZ() + 0.5, 20, -60);
				context.takeScreenshot("lair-" + woods[i].name().toLowerCase(java.util.Locale.ROOT) + "-up");
			}
		}
	}

	private static void setup(TestServerContext server) {
		server.runCommand("gamerule send_command_feedback false");
		server.runCommand("gamerule spawn_mobs false");
		server.runCommand("gamerule advance_time false");
		server.runCommand("time set noon");
		server.runCommand("weather clear");
		server.runCommand("gamemode spectator @p");
	}

	private static void tp(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		context.waitTicks(15);
	}
}
