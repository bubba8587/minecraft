// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import io.github.bubba8587.bubbas_world_tweaks.rope.RopeAnchorEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;

/** "vinesnatural": natural Swinging Vines per chunk where generation put them, in a jungle and a swamp at a fixed seed. */
@SuppressWarnings("UnstableApiUsage")
public class VineSurveyClientGameTest implements FabricClientGameTest {
	/** Chunks surveyed around each biome found, out to this many in each direction. */
	private static final int RADIUS = 6;
	/** A jungle with fewer vines than 1 per this many chunks fails (the placement tries 1 chunk in 3). */
	private static final int MIN_JUNGLE_CHUNKS_PER_VINE = 5;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.named("vinesnatural")) {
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
			server.runCommand("gamemode spectator @p");
			for (var biome : java.util.List.of(Biomes.JUNGLE, Biomes.SWAMP)) {
				BlockPos at = server.computeOnServer(s -> {
					var found = s.overworld().findClosestBiome3d(b -> b.is(biome), BlockPos.ZERO, 6400, 32, 64);
					return found == null ? null : found.getFirst();
				});
				if (at == null) {
					System.out.println("[vines] no " + biome.identifier() + " found");
					continue;
				}
				int cx = at.getX() >> 4;
				int cz = at.getZ() >> 4;
				server.runCommand(String.format(Locale.ROOT, "forceload add %d %d %d %d", (cx - RADIUS) * 16, (cz - RADIUS) * 16, (cx + RADIUS) * 16 + 15,
						(cz + RADIUS) * 16 + 15));
				server.runCommand(String.format(Locale.ROOT, "tp @p %d 200 %d", at.getX(), at.getZ()));
				context.waitTicks(200);
				server.runOnServer(s -> survey(s.overworld(), cx, cz, biome.identifier().getPath()));
				server.runCommand("forceload remove all");
			}
		}
	}

	private static void survey(ServerLevel level, int cx, int cz, String name) {
		Map<String, int[]> byBiome = new TreeMap<>();
		int strict = 0;
		int loose = 0;
		int columns = 0;
		for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
			for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
				int bx = x * 16 + 8;
				int bz = z * 16 + 8;
				String biome = level.getBiome(new BlockPos(bx, level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz), bz)).unwrapKey().orElseThrow()
						.identifier().getPath();
				int vines = level.getEntitiesOfClass(RopeAnchorEntity.class, new AABB(x * 16, level.getMinY(), z * 16, x * 16 + 16, level.getMaxY(), z * 16 + 16),
						RopeAnchorEntity::isNatural).size();
				int[] t = byBiome.computeIfAbsent(biome, b -> new int[2]);
				t[0]++;
				t[1] += vines;
				if (biome.equals(name)) {
					for (int dx = 0; dx < 16; dx++) {
						for (int dz = 0; dz < 16; dz++) {
							columns++;
							int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x * 16 + dx, z * 16 + dz);
							strict += underside(level, x * 16 + dx, top, z * 16 + dz, true) ? 1 : 0;
							loose += underside(level, x * 16 + dx, top, z * 16 + dz, false) ? 1 : 0;
						}
					}
				}
			}
		}
		byBiome.forEach((b, t) -> System.out.println(String.format(Locale.ROOT, "[vines] around %s: %s, %d chunks, %d natural vines (1 per %.1f chunks)", name, b, t[0],
				t[1], t[1] == 0 ? Double.POSITIVE_INFINITY : t[0] / (double) t[1])));
		int[] own = byBiome.getOrDefault(name, new int[2]);
		if (name.equals("jungle") && own[1] * MIN_JUNGLE_CHUNKS_PER_VINE < own[0]) {
			throw new AssertionError("only " + own[1] + " natural vines in " + own[0] + " jungle chunks");
		}
		System.out.println(String.format(Locale.ROOT, "[vines] %s columns with a leaf over 3 air: %d of %d (%.1f%%); over 3 non-solid: %d (%.1f%%)", name, strict,
				columns, 100.0 * strict / columns, loose, 100.0 * loose / columns));
	}

	private static boolean underside(ServerLevel level, int x, int top, int z, boolean air) {
		for (int y = top; y >= Math.max(level.getMinY() + 4, top - 14); y--) {
			BlockPos p = new BlockPos(x, y, z);
			if (level.getBlockState(p).is(BlockTags.LEAVES) && clear(level, p.below(), air) && clear(level, p.below(2), air) && clear(level, p.below(3), air)) {
				return true;
			}
		}
		return false;
	}

	private static boolean clear(ServerLevel level, BlockPos p, boolean air) {
		var state = level.getBlockState(p);
		return air ? state.isAir() : state.getCollisionShape(level, p).isEmpty() && state.getFluidState().isEmpty() && !state.is(BlockTags.LEAVES);
	}
}
