// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeAccess;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeGeodeBlend;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeGeodeFeature;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeGeodes;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeTuning;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Visual showcase of a half-open Slime Geode, Budding Slime, and a size-8 Largest Slime ({@code -PclientTests=slime_geode}),
 * and one as generated in a natural swamp from four sides and one underground, to judge their terrain blending ({@code slime_geode_swamp}, only when named).
 */
@SuppressWarnings("UnstableApiUsage")
public class SlimeGeodeClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (ClientTests.named("slime_geode_swamp")) {
			swamp(context);
		}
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
			placeCamera(sp, context, centre.getX() + 0.5, centre.getY() - 2.5, centre.getZ() + 7.0,
					centre.getX() + 0.5, centre.getY() - 1.5, centre.getZ() - 2.0);
			context.takeScreenshot("slime-geode-2-cavity");

			// Shot 3: High 3/4 overview showing the full geode shell layers and scale of the Largest Slime.
			placeCamera(sp, context, centre.getX() - 13.0, centre.getY() + 11.0, centre.getZ() + 20.0,
					centre.getX() + 0.5, centre.getY() - 2.0, centre.getZ() + 3.0);
			context.takeScreenshot("slime-geode-3-overview");
		}
	}

	/** Generates swamps of a fixed seed until one holds a surface geode, and shoots it. */
	private static void swamp(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().adjustSettings(s -> {
			s.setWorldType(new WorldCreationUiState.WorldTypeEntry(
					s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
			s.setSeed("20261116");
		}).create()) {
			Geode geode = sp.getServer().computeOnServer(s -> {
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "time set noon");
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "weather clear");
				return find(s.overworld());
			});
			if (geode == null) {
				throw new AssertionError("no surface geode within the searched swamps");
			}
			System.out.println("[slime_geode_swamp] " + geode);
			BlockPos c = geode.centre();
			int i = 0;
			for (double[] side : new double[][] { { 0, 26 }, { 26, 0 }, { 0, -26 }, { -26, 0 } }) {
				placeCamera(sp, context, c.getX() + side[0] + 0.5, c.getY() + 13.0, c.getZ() + side[1] + 0.5, c.getX() + 0.5, c.getY() - 2.0, c.getZ() + 0.5);
				sp.getConnection().waitForChunksRender();
				context.takeScreenshot("slime-geode-swamp-" + i++);
			}
			// Underground: one opening onto a cave cut into the rock below
			BlockPos deep = new BlockPos(c.getX(), 10, c.getZ());
			sp.getServer().runOnServer(s -> {
				ServerLevel level = s.overworld();
				for (BlockPos p : BlockPos.betweenClosed(deep.offset(-14, -10, -14), deep.offset(14, 10, 22))) {
					boolean cave = p.distSqr(deep.offset(0, 0, 12)) < 81.0;
					level.setBlock(p, (cave ? Blocks.AIR : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
				SlimeGeodeFeature.buildGeode(level, deep, 8, Direction.SOUTH, level.getRandom());
				SlimeGeodeBlend.blend(level, deep, 8, Direction.SOUTH, false, level.getRandom());
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "effect give @a night_vision infinite 0 true");
			});
			placeCamera(sp, context, deep.getX() + 4.5, deep.getY() + 2.0, deep.getZ() + 19.0, deep.getX() + 0.5, deep.getY(), deep.getZ());
			sp.getConnection().waitForChunksRender();
			context.takeScreenshot("slime-geode-underground");
		}
	}

	/** A geode's rough middle: the average of its Budding Slime. */
	private record Geode(BlockPos centre, int buds) {
	}

	private static Geode find(ServerLevel level) {
		for (int[] from : new int[][] { { 0, 0 }, { 3000, 0 }, { -3000, 0 }, { 0, 3000 }, { 0, -3000 } }) {
			var swamp = level.findClosestBiome3d(b -> b.is(Biomes.SWAMP), new BlockPos(from[0], 64, from[1]), 6400, 32, 64);
			if (swamp == null) {
				continue;
			}
			ChunkPos middle = ChunkPos.containing(swamp.getFirst());
			for (int r = 0; r <= 12; r++) {
				for (int x = -r; x <= r; x++) {
					for (int z = -r; z <= r; z++) {
						if (Math.max(Math.abs(x), Math.abs(z)) != r) {
							continue;
						}
						LevelChunk chunk = level.getChunk(middle.x() + x, middle.z() + z);
						List<BlockPos> buds = new ArrayList<>();
						chunk.findBlocks(state -> state.is(ModBlocks.BUDDING_SLIME), (pos, state) -> {
							if (pos.getY() > 58) {
								buds.add(pos.immutable());
							}
						});
						if (!buds.isEmpty()) {
							int y = (int) buds.stream().mapToInt(BlockPos::getY).average().orElse(64);
							return new Geode(new BlockPos(chunk.getPos().getMinBlockX() + 8, y, chunk.getPos().getMinBlockZ() + 8), buds.size());
						}
					}
				}
			}
		}
		return null;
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
