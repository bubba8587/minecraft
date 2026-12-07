// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedAccess;
import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedMind;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * What a drowned breaking the camera player's boat costs on the client and the server (client part {@code boatlag}, only
 * when named; specs/drowned/README.md "Cost of a boat break"). The camera player sits in an oak boat on a pool; a drowned
 * below pounds the hull until it breaks and grabs them, twice (cold, then warm). Prints, per tick around each break and
 * grab, the client frame time, the server tick time, and the client's particle and entity counts ("[boatlag]" lines), and
 * for any server tick over 25 ms the server thread's most sampled stacks ("[boatlag-stack]").
 */
@SuppressWarnings("UnstableApiUsage")
public class DrownedBoatLagClientGameTest implements FabricClientGameTest {
	private static final String TAG = "boatlag";

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.named("boatlag")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = (base.getX() & ~15) + 8;
			int y = base.getY() + 14;
			int z = (base.getZ() & ~15) + 8;
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("tp @p %d %d %d".formatted(x, y + 4, z));
			context.waitTicks(5);
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 10, y - 8, z - 10, x + 10, y + 8, z + 10));
			server.runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(x - 10, y - 9, z - 10, x + 10, y - 9, z + 10));
			server.runCommand("fill %d %d %d %d %d %d minecraft:water".formatted(x - 9, y - 8, z - 9, x + 9, y - 1, z + 9));
			context.waitTicks(20);
			Thread serverThread = server.computeOnServer(s -> Thread.currentThread());
			net.minecraft.server.MinecraftServer mcServer = server.computeOnServer(s -> s);
			java.util.Map<Integer, java.util.Map<String, Integer>> samples = new java.util.concurrent.ConcurrentHashMap<>();
			boolean[] sampling = {true};
			Thread sampler = new Thread(() -> {
				while (sampling[0]) {
					int tick = mcServer.getTickCount();
					StackTraceElement[] stack = serverThread.getStackTrace();
					boolean inTick = false;
					for (StackTraceElement e : stack) {
						if (e.getMethodName().equals("tickServer")) {
							inTick = true;
							break;
						}
					}
					if (!inTick) {
						Thread.onSpinWait();
						continue;
					}
					StringBuilder key = new StringBuilder();
					for (int i = 0; i < Math.min(stack.length, 22); i++) {
						key.append("\n      ").append(stack[i]);
					}
					samples.computeIfAbsent(tick, t -> new java.util.concurrent.ConcurrentHashMap<>()).merge(key.toString(), 1, Integer::sum);
				}
			}, "boatlag-sampler");
			sampler.setDaemon(true);
			sampler.start();
			for (int round = 1; round <= 3; round++) {
				run(context, server, x, y, z, round, samples);
			}
			sampling[0] = false;
		}
	}

	private static void run(ClientGameTestContext context, TestServerContext server, int x, int y, int z, int round,
			java.util.Map<Integer, java.util.Map<String, Integer>> samples) {
		server.runCommand("gamemode survival @p");
		server.runCommand("effect give @p minecraft:resistance infinite 4 true");
		server.runCommand("effect give @p minecraft:water_breathing infinite 0 true");
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %d %.2f", x + 0.5, y, z + 0.5));
		server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			AbstractBoat boat = EntityTypes.OAK_BOAT.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			boat.snapTo(x + 0.5, y - 0.4, z + 0.5);
			boat.addTag(TAG);
			level.addFreshEntity(boat);
			level.players().getFirst().startRiding(boat, true, false);
			return null;
		});
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:drowned %.2f %d %.2f {PersistenceRequired:1b,Tags:[\"%s\"]}", x + 3.5, y - 7, z + 3.5, TAG));
		context.waitTicks(20);
		List<String> rows = new ArrayList<>();
		int brokeAt = -1;
		int grabAt = -1;
		long last = context.computeOnClient(mc -> System.nanoTime());
		for (int tick = 0; tick < 600 && (grabAt < 0 || tick < grabAt + 15); tick++) {
			context.waitTick();
			long now = context.computeOnClient(mc -> System.nanoTime());
			long frameNs = context.computeOnClient(mc -> mc.getFrameTimeNs());
			String particles = context.computeOnClient(mc -> mc.particleEngine.countParticles());
			int entities = context.computeOnClient(mc -> mc.level.getEntityCount());
			long serverNs = server.computeOnServer(s -> s.getTickTimesNanos()[s.getTickCount() % 100]);
			int serverTick = server.computeOnServer(s -> s.getTickCount());
			if (serverNs > 25_000_000L) {
				java.util.Map<String, Integer> stacks = samples.getOrDefault(serverTick, java.util.Map.of());
				stacks.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(6)
						.forEach(e -> System.out.println("[boatlag-stack] round " + round + " server tick " + serverTick + " (" + serverNs / 1_000_000L
								+ " ms) samples " + e.getValue() + ":" + e.getKey()));
			}
			String state = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				boolean boat = false;
				String mind = "-";
				for (Entity e : level.getAllEntities()) {
					if (e instanceof AbstractBoat && e.entityTags().contains(TAG) && e.isAlive()) {
						boat = true;
					}
					if (e instanceof Drowned d && e.entityTags().contains(TAG) && d.isAlive()) {
						DrownedMind m = DrownedAccess.mind(d);
						mind = m.state().toString();
					}
				}
				var p = level.players().getFirst();
				return (boat ? "boat" : "no boat") + " " + mind + String.format(Locale.ROOT, " player %.1f %.1f %.1f chunk %s vehicle %s, loaded chunks %d%s",
						p.getX(), p.getY(), p.getZ(), p.chunkPosition(), p.getVehicle() == null ? "-" : p.getVehicle().getType().toShortString(),
						level.getChunkSource().getLoadedChunksCount(),
						p.getInventory().contains(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_BOAT)) ? ", holds the boat item" : "");
			});
			if (brokeAt < 0 && state.startsWith("no boat")) {
				brokeAt = tick;
			}
			if (grabAt < 0 && state.contains("DRAG")) {
				grabAt = tick;
			}
			rows.add(String.format(Locale.ROOT, "[boatlag] round %d tick %d: wall %.1f ms, frame %.1f ms, server %.2f ms, particles %s, entities %d, %s",
					round, tick, (now - last) / 1.0E6, frameNs / 1.0E6, serverNs / 1.0E6, particles, entities, state));
			last = now;
		}
		for (int i = 0; i < rows.size(); i++) {
			if (i < 10 || brokeAt >= 0 && Math.abs(i - brokeAt) <= 5 || grabAt >= 0 && Math.abs(i - grabAt) <= 5) {
				System.out.println(rows.get(i));
			}
		}
		System.out.println("[boatlag] round " + round + " broke at " + brokeAt + ", grabbed at " + grabAt);
		server.runCommand("kill @e[tag=%s]".formatted(TAG));
		server.runCommand("kill @e[type=item]");
		server.runCommand("clear @p");
		context.waitTicks(10);
	}
}
