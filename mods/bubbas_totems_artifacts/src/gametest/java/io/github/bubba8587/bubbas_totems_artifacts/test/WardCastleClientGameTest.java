// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.bubbas_totems_artifacts.warding.WardLinks;
import io.github.bubba8587.bubbas_totems_artifacts.warding.Wards;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * A warded castle over a night (client part {@code wardcastle}): an octagonal stone-brick wall 8 high with corner towers,
 * a Warding statue on each tower, seen from straight above. At midnight the server is fast-forwarded in steps; at each
 * step every monster glows (so it shows from above) and the monsters inside the walls and around them are counted and
 * logged ("Ward castle"). Fails if a monster stands inside. Screenshots wardcastle-day, wardcastle-night-<minutes>.
 */
@SuppressWarnings("UnstableApiUsage")
public class WardCastleClientGameTest implements FabricClientGameTest {
	/** Wall side (blocks between neighbouring corners): 16 links, as do corners two apart (30). */
	private static final int SIDE = 16;
	private static final int WALL_HEIGHT = 8;
	private static final int TOWER_HEIGHT = 10;
	/** Camera height over the castle's middle. */
	private static final int CAMERA = 95;
	/** Fast-forward checkpoints, in game ticks after midnight. */
	private static final int[] CHECKS = { 1200, 2400, 3600 };

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("wardcastle")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			// 300 blocks from the world spawn: vanilla never spawns monsters within 24 of it.
			BlockPos spawn = context.computeOnClient(mc -> mc.player.blockPosition());
			BlockPos centre = spawn.offset(300, 0, 0);
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("tp @p %d %d %d".formatted(centre.getX(), centre.getY() + CAMERA, centre.getZ()));
			context.waitTicks(40);
			sp.getConnection().waitForChunksRender();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("difficulty normal");
			server.runCommand("time set 6000");
			List<BlockPos> corners = corners(centre);
			server.runOnServer(s -> build(s.overworld(), centre, corners));
			server.runOnServer(s -> {
				var player = s.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
			});
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(12);
				mc.options.broadcastOptions();
			});
			server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
			overhead(server, centre);
			BlockPos statue = corners.getFirst().above(TOWER_HEIGHT);
			context.waitFor(mc -> mc.level.getBlockState(statue).is(ModBlocks.TOTEM_STATUE), 200);
			context.waitTicks(40);
			int linked = server.computeOnServer(s -> WardLinks.group(s.overworld(), statue).size());
			if (linked != corners.size()) {
				throw new AssertionError("only " + linked + " of " + corners.size() + " statues linked");
			}
			context.takeScreenshot("wardcastle-day");

			server.runCommand("time set 18000");
			server.runCommand("gamerule spawn_mobs true");
			// The server's monster flag only refreshes when spawn_monsters (or the difficulty) changes, not spawn_mobs.
			server.runCommand("gamerule spawn_monsters false");
			server.runCommand("gamerule spawn_monsters true");
			overhead(server, centre);
			context.waitTicks(20);
			context.takeScreenshot("wardcastle-night-0");
			int done = 0;
			for (int check : CHECKS) {
				long target = server.computeOnServer(s -> s.overworld().getGameTime()) + (check - done);
				server.runCommand("tick sprint " + (check - done));
				for (int wait = 0; wait < 1000 && server.computeOnServer(s -> s.overworld().getGameTime()) < target; wait++) {
					context.waitTicks(20);
				}
				done = check;
				int[] count = server.computeOnServer(s -> count(s, centre));
				BubbasTotemsArtifacts.LOGGER.info("Ward castle after {} min of night: {} monsters inside the walls, {} around them (within {} of the middle), {} loaded in the world",
						check / 1200, count[0], count[1], reach(), count[2]);
				overhead(server, centre);
				context.waitTicks(10);
				context.takeScreenshot("wardcastle-night-" + check / 1200);
				if (count[0] > 0) {
					throw new AssertionError(count[0] + " monsters inside the warded castle after " + check / 1200 + " min");
				}
			}
		}
	}

	/** The camera: straight over the castle's middle, looking down. */
	private static void overhead(TestServerContext server, BlockPos centre) {
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %d %.2f 0 90", centre.getX() + 0.5, centre.getY() + CAMERA, centre.getZ() + 0.5));
	}

	/** The eight corners, a regular octagon round centre with sides of SIDE. */
	private static List<BlockPos> corners(BlockPos centre) {
		double radius = SIDE / (2 * Math.sin(Math.PI / 8));
		List<BlockPos> corners = new ArrayList<>();
		for (int k = 0; k < 8; k++) {
			double a = Math.PI / 8 + k * Math.PI / 4;
			corners.add(centre.offset((int) Math.round(radius * Math.cos(a)), 0, (int) Math.round(radius * Math.sin(a))));
		}
		return corners;
	}

	/** Walls between neighbouring corners (2 thick, crenellated), 3 x 3 towers, a Warding statue on each tower. */
	private static void build(ServerLevel level, BlockPos centre, List<BlockPos> corners) {
		BlockState brick = Blocks.STONE_BRICKS.defaultBlockState();
		for (int k = 0; k < corners.size(); k++) {
			BlockPos a = corners.get(k);
			BlockPos b = corners.get((k + 1) % corners.size());
			int steps = Math.max(Math.abs(b.getX() - a.getX()), Math.abs(b.getZ() - a.getZ())) * 2;
			for (int i = 0; i <= steps; i++) {
				int x = (int) Math.round(a.getX() + (b.getX() - a.getX()) * i / (double) steps);
				int z = (int) Math.round(a.getZ() + (b.getZ() - a.getZ()) * i / (double) steps);
				for (int[] d : new int[][] { { 0, 0 }, { 1, 0 }, { 0, 1 } }) {
					for (int y = 0; y < WALL_HEIGHT; y++) {
						level.setBlock(new BlockPos(x + d[0], centre.getY() + y, z + d[1]), brick, Block.UPDATE_CLIENTS);
					}
					if ((x + z) % 2 == 0) {
						level.setBlock(new BlockPos(x + d[0], centre.getY() + WALL_HEIGHT, z + d[1]), brick, Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		for (BlockPos corner : corners) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					for (int y = 0; y < TOWER_HEIGHT; y++) {
						level.setBlock(corner.offset(dx, y, dz), brick, Block.UPDATE_CLIENTS);
					}
				}
			}
			level.setBlock(corner.above(TOWER_HEIGHT), TotemStatueBlock.stateFor(TotemType.WARDING), Block.UPDATE_ALL);
		}
	}

	private static int reach() {
		return 64;
	}

	/** Monsters inside the walls (warded) and around them, within reach of the middle; every one set glowing. */
	private static int[] count(MinecraftServer server, BlockPos centre) {
		ServerLevel level = server.overworld();
		AABB box = new AABB(centre).inflate(reach(), 64, reach());
		int inside = 0;
		int outside = 0;
		for (Monster monster : level.getEntitiesOfClass(Monster.class, box, Monster::isAlive)) {
			monster.setGlowingTag(true);
			if (Wards.isWarded(level, monster.getX(), monster.getY(), monster.getZ())) {
				inside++;
			} else {
				outside++;
			}
		}
		int all = 0;
		for (var entity : level.getAllEntities()) {
			if (entity instanceof Monster) {
				all++;
			}
		}
		return new int[] { inside, outside, all };
	}
}
