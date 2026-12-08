// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_world_tweaks.trees.TallerTrees;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * "trees" (only when named): taller trees where generation put them (a forest, a taiga, a jungle, a dark forest at a fixed seed, from
 * above and to the side), then sapling trees in pairs on a sky platform, vanilla-sized on the left of each pair and ours on the right.
 */
@SuppressWarnings("UnstableApiUsage")
public class TallerTreesClientGameTest implements FabricClientGameTest {
	/** Gap between tree centres. */
	private static final int SPACING = 22;
	/** Blocks the natural shots stand back from the biome spot. */
	private static final int CAMERA_BACK = 36;
	private static final int PLATFORM_Y = 230;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.named("trees")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> {
					s.setWorldType(new WorldCreationUiState.WorldTypeEntry(
							s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
					s.setSeed("20261207");
					s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
				})
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("time set 6000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(6);
				mc.options.bobView().set(false);
				mc.options.broadcastOptions();
			});
			for (ResourceKey<Biome> biome : List.of(Biomes.FOREST, Biomes.TAIGA, Biomes.JUNGLE, Biomes.DARK_FOREST)) {
				BlockPos at = server.computeOnServer(s -> {
					var found = s.overworld().findClosestBiome3d(b -> b.is(biome), BlockPos.ZERO, 6400, 32, 64);
					if (found == null) {
						return null;
					}
					BlockPos p = found.getFirst();
					ServerLevel level = s.overworld();
					level.getChunk(p.getX() >> 4, p.getZ() >> 4);
					level.getChunk((p.getX() - CAMERA_BACK) >> 4, p.getZ() >> 4);
					int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ());
					int overCamera = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX() - CAMERA_BACK, p.getZ());
					return new BlockPos(p.getX(), Math.max(ground + 20, overCamera + 4), p.getZ());
				});
				if (at == null) {
					System.out.println("[trees] no " + biome.identifier() + " found");
					continue;
				}
				System.out.println("[trees] " + biome.identifier().getPath() + " at " + at.toShortString());
				shot(context, sp, at.getX() - CAMERA_BACK, at.getY(), at.getZ(), -90.0F, 20.0F, "trees-" + biome.identifier().getPath());
			}
			List<List<TreeSurvey.Kind>> rows = List.of(row("Oak", "Fancy oak", "Birch"), row("Spruce", "Jungle", "Acacia"), row("Dark oak", "Pale oak", "Cherry"),
					row("Azalea", "Red poplar", "Swamp oak"), row("Mega spruce", "Mega jungle", "Mangrove"));
			for (int r = 0; r < rows.size(); r++) {
				List<TreeSurvey.Kind> row = rows.get(r);
				int z = r * 200;
				int spacing = SPACING;
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					for (int i = 0; i < row.size(); i++) {
						for (int side = 0; side < 2; side++) {
							grow(level, row.get(i), new BlockPos((2 * i + side) * spacing, PLATFORM_Y, z), side == 0);
						}
					}
				});
				int width = 2 * row.size() * spacing;
				shot(context, sp, width / 2.0 - spacing / 2.0, PLATFORM_Y + 12.0, z + width * 0.36, 180.0F, 6.0F, "trees-pairs-" + (r + 1));
			}
		}
	}

	private static List<TreeSurvey.Kind> row(String... names) {
		return java.util.Arrays.stream(names).map(n -> TreeSurvey.SAPLINGS.stream().filter(k -> k.name().equals(n)).findFirst().orElseThrow()).toList();
	}

	private static void grow(ServerLevel level, TreeSurvey.Kind kind, BlockPos origin, boolean vanilla) {
		boolean mangrove = kind.name().contains("angrove");
		int pad = mangrove ? 9 : 3;
		for (int x = -pad; x <= pad + 1; x++) {
			for (int z = -pad; z <= pad + 1; z++) {
				level.setBlock(origin.offset(x, -1, z), (mangrove ? Blocks.MUD : Blocks.GRASS_BLOCK).defaultBlockState(), Block.UPDATE_CLIENTS);
				level.setBlock(origin.offset(x, -2, z), (mangrove ? Blocks.MUD : Blocks.DIRT).defaultBlockState(), Block.UPDATE_CLIENTS);
				level.setBlock(origin.offset(x, -3, z), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		Feature feature = level.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(kind.key()).value();
		TallerTrees.vanillaForTests = vanilla;
		try {
			for (long seed = 7; seed < 17; seed++) {
				if (feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), origin)) {
					return;
				}
			}
		} finally {
			TallerTrees.vanillaForTests = false;
		}
	}

	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, double x, double y, double z, float yaw, float pitch, String name) {
		context.runOnClient(mc -> mc.player.snapTo(x, y - mc.player.getEyeHeight(), z, yaw, pitch));
		sp.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y - 1.62, z, yaw, pitch));
		context.waitTicks(160);
		try {
			sp.getConnection().waitForChunksRender(false, 400);
		} catch (AssertionError e) {
			System.out.println("[trees] " + name + ": some sections still compiling; shot taken as is");
		}
		context.waitTicks(10);
		context.takeScreenshot(name);
	}
}
