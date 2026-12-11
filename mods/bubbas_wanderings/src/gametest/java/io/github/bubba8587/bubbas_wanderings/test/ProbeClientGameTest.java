// dte:A2
package io.github.bubba8587.bubbas_wanderings.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.longs.LongSet;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.slf4j.Logger;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Client part "probe", the playtest mirror (tools/probe.py): a normal world at the owner's seed with every mod loaded,
 * a screenshot from the owner's spot and facing, and the structure starts, Wanderings sites and loaded structure-set
 * placements around it, as "[probe]" log lines. Runs only when named and given -Pprobe=<json>.
 */
@SuppressWarnings("UnstableApiUsage")
public class ProbeClientGameTest implements FabricClientGameTest {
	private static final Logger LOG = LogUtils.getLogger();
	/** Most piece centres printed for one structure start. */
	private static final int MAX_PIECES = 60;
	/** Longest wait for the view's chunks to generate and arrive, in client ticks. */
	private static final int DOWNLOAD_TIMEOUT_TICKS = 12000;
	/** How often the wait for chunks checks, and how long no new chunk may arrive before it gives up, in client ticks. */
	private static final int POLL_TICKS = 100;
	/** The dimension looked at (the probe file's "dim", else the Overworld). */
	private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> LEVEL = net.minecraft.world.level.Level.OVERWORLD;
	private static final int STALL_TICKS = 2400;
	/** Longest wait for the arrived chunks to render, in client ticks. */
	private static final int RENDER_TIMEOUT_TICKS = 1200;
	/** Window size while chunks render: software rendering draws each frame far faster small. */
	private static final int WAIT_WIDTH = 320;
	private static final int WAIT_HEIGHT = 180;

	@Override
	public void runTest(ClientGameTestContext context) {
		String file = System.getProperty("bubba.probe");
		if (file == null || !ClientTests.run("probe")) {
			return;
		}
		JsonObject p;
		try {
			p = JsonParser.parseString(Files.readString(Path.of(file))).getAsJsonObject();
		} catch (IOException e) {
			throw new AssertionError("probe: cannot read " + file, e);
		}
		String seed = p.get("seed").getAsString();
		double x = p.get("x").getAsDouble();
		double y = p.get("y").getAsDouble();
		double z = p.get("z").getAsDouble();
		float yaw = p.get("yaw").getAsFloat();
		float pitch = p.get("pitch").getAsFloat();
		int radius = p.get("radius").getAsInt();
		int render = p.get("render").getAsInt();
		int fov = p.get("fov").getAsInt();
		int width = p.get("width").getAsInt();
		int height = p.get("height").getAsInt();
		String dim = p.has("dim") ? p.get("dim").getAsString() : "minecraft:overworld";
		LEVEL = net.minecraft.resources.ResourceKey.create(Registries.DIMENSION, net.minecraft.resources.Identifier.parse(dim));
		context.getInput().resizeWindow(WAIT_WIDTH, WAIT_HEIGHT);
		log("mods: " + String.join(", ", FabricLoader.getInstance().getAllMods().stream()
				.filter(m -> m.getContainingMod().isEmpty())
				.map(m -> m.getMetadata().getId() + " " + m.getMetadata().getVersion().getFriendlyString())
				.filter(s -> !s.startsWith("java ") && !s.startsWith("fabricloader ") && !s.startsWith("mixinextras ")).sorted().toList()));

		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> {
					s.setWorldType(new WorldCreationUiState.WorldTypeEntry(
							s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
					s.setSeed(seed);
					s.setGenerateStructures(true);
					s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
				})
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");
			server.runCommand(String.format(Locale.ROOT, "execute in %s run tp @p %.2f %.2f %.2f %.1f %.1f", dim, x, y, z, yaw, pitch));
			context.runOnClient(mc -> {
				mc.options.fov().set(fov);
				mc.options.renderDistance().set(render);
				mc.options.broadcastOptions();
			});
			context.waitTicks(40);
			long t0 = System.nanoTime();
			waitForView(context, server);
			log(String.format(Locale.ROOT, "chunks generated and sent in %.0f s", (System.nanoTime() - t0) / 1e9));
			try {
				sp.getConnection().waitForChunksRender(false, RENDER_TIMEOUT_TICKS);
			} catch (AssertionError e) {
				log("some sections still compiling after " + RENDER_TIMEOUT_TICKS + " ticks; screenshot taken as is");
			}
			BlockPos eye = BlockPos.containing(x, y + 1.62, z);
			log(server.computeOnServer(s -> {
				ServerLevel level = s.getLevel(LEVEL);
				return String.format(Locale.ROOT, "camera block %s, ground (world surface) at y %d, biome %s",
						BuiltInRegistries.BLOCK.getKey(level.getBlockState(eye).getBlock()).toString(),
						level.getHeight(Heightmap.Types.WORLD_SURFACE, eye.getX(), eye.getZ()), level.getBiome(eye).getRegisteredName());
			}));
			context.getInput().resizeWindow(width, height);
			context.waitTicks(10);
			context.takeScreenshot("probe");
			log(String.format(Locale.ROOT, "screenshot at %.2f %.2f %.2f facing %.1f / %.1f, fov %d, render distance %d", x, y, z, yaw, pitch, fov, render));

			BlockPos at = BlockPos.containing(x, y, z);
			server.runOnServer(s -> sets(s.getLevel(LEVEL)));
			starts(server, at, radius);
			sites(server, at, radius);
		}
	}

	/**
	 * Waits until every chunk the server sends for this view (a round area, not waitForChunksDownload's square, whose
	 * corners never come) has reached the client; gives up once none has arrived for a while, logging which are missing
	 * and how far the server got with them.
	 */
	private static void waitForView(ClientGameTestContext context, TestServerContext server) {
		int lastMissing = -1;
		int stalled = 0;
		for (int waited = 0; waited < DOWNLOAD_TIMEOUT_TICKS; waited += POLL_TICKS) {
			List<ChunkPos> missing = context.computeOnClient(mc -> {
				int r = mc.options.getEffectiveRenderDistance();
				ChunkPos c = mc.player.chunkPosition();
				List<ChunkPos> out = new ArrayList<>();
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						if (ChunkTrackingView.isInViewDistance(c.x(), c.z(), r, c.x() + dx, c.z() + dz)
								&& mc.level.getChunkSource().getChunk(c.x() + dx, c.z() + dz, ChunkStatus.FULL, false) == null) {
							out.add(new ChunkPos(c.x() + dx, c.z() + dz));
						}
					}
				}
				return out;
			});
			if (missing.isEmpty()) {
				return;
			}
			stalled = missing.size() == lastMissing ? stalled + POLL_TICKS : 0;
			lastMissing = missing.size();
			if (stalled >= STALL_TICKS) {
				String where = server.computeOnServer(s -> {
					var source = s.getLevel(LEVEL).getChunkSource();
					List<ChunkStatus> statuses = ChunkStatus.getStatusList();
					StringBuilder b = new StringBuilder();
					for (ChunkPos c : missing.subList(0, Math.min(12, missing.size()))) {
						ChunkStatus reached = null;
						for (int i = statuses.size() - 1; i >= 0 && reached == null; i--) {
							if (source.getChunk(c.x(), c.z(), statuses.get(i), false) != null) {
								reached = statuses.get(i);
							}
						}
						b.append(' ').append(c.x()).append(',').append(c.z()).append('=').append(reached == null ? "none" : reached.toString());
					}
					return b.toString();
				});
				log(missing.size() + " chunks in view never reached the client (chunk=server status):" + where);
				return;
			}
			context.waitTicks(POLL_TICKS);
		}
		log("chunks still arriving after " + DOWNLOAD_TIMEOUT_TICKS + " ticks");
	}

	/** Every structure set of ours as the game loaded it (after any mod or config rewrote it). */
	private static void sets(ServerLevel level) {
		var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
		for (Holder<StructureSet> set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
			String id = set.unwrapKey().map(k -> k.identifier().toString()).orElse("(inline)");
			if (!id.startsWith("bubbas_")) {
				continue;
			}
			StructurePlacement placement = set.value().placement();
			String json = StructurePlacement.CODEC.encodeStart(ops, placement).mapOrElse(Object::toString, e -> "unencodable: " + e.message());
			log("set " + id + ": " + json);
		}
	}

	/** A structure start found near the probe spot. */
	private record Found(String key, double dist, String text) {
	}

	/** Each structure start whose pieces reach a chunk within the radius: id, start chunk, distance, piece centres. */
	private static void starts(TestServerContext server, BlockPos at, int radius) {
		ChunkPos centre = ChunkPos.containing(at);
		Map<String, Found> found = new LinkedHashMap<>();
		for (int dx = -radius; dx <= radius; dx++) {
			int row = dx;
			List<Found> rowFound = server.computeOnServer(s -> {
				ServerLevel level = s.getLevel(LEVEL);
				var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
				List<Found> out = new ArrayList<>();
				for (int dz = -radius; dz <= radius; dz++) {
					ChunkAccess chunk = level.getChunkSource().getChunk(centre.x() + row, centre.z() + dz, ChunkStatus.STRUCTURE_STARTS, true);
					if (chunk == null) {
						continue;
					}
					for (Map.Entry<Structure, LongSet> ref : chunk.getAllReferences().entrySet()) {
						for (long packed : ref.getValue()) {
							ChunkPos c = ChunkPos.unpack(packed);
							String id = String.valueOf(structures.getKey(ref.getKey()));
							ChunkAccess startChunk = level.getChunkSource().getChunk(c.x(), c.z(), ChunkStatus.STRUCTURE_STARTS, true);
							StructureStart start = startChunk == null ? null : startChunk.getStartForStructure(ref.getKey());
							if (start != null) {
								out.add(describe(id + "@" + c.x() + "," + c.z(), id, start, at));
							}
						}
					}
				}
				return out;
			});
			rowFound.forEach(f -> found.putIfAbsent(f.key(), f));
		}
		log(found.size() + " structure starts reach within " + radius + " chunks of " + at.toShortString() + " (chunk " + centre.x() + " " + centre.z() + ")");
		found.values().stream().sorted(Comparator.comparingDouble(Found::dist)).forEach(f -> log("start " + f.text()));
	}

	private static Found describe(String key, String id, StructureStart start, BlockPos at) {
		var box = start.getBoundingBox();
		BlockPos c = box.getCenter();
		double dist = Math.sqrt(Math.pow(c.getX() - at.getX(), 2) + Math.pow(c.getZ() - at.getZ(), 2));
		StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "%s chunk %d %d, %.0f blocks off, box %d %d %d to %d %d %d, %d pieces:", id,
				start.getChunkPos().x(), start.getChunkPos().z(), dist, box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ(),
				start.getPieces().size()));
		int n = 0;
		for (StructurePiece piece : start.getPieces()) {
			if (n++ == MAX_PIECES) {
				b.append(" ... +").append(start.getPieces().size() - MAX_PIECES).append(" more");
				break;
			}
			BlockPos pc = piece.getBoundingBox().getCenter();
			var type = BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType());
			b.append(' ').append(type == null ? "?" : type.getPath()).append('(').append(pc.getX()).append(' ').append(pc.getY()).append(' ')
					.append(pc.getZ()).append(')');
		}
		return new Found(key, dist, b.toString());
	}

	/** Every Wanderings site recorded in the chunks within the radius (chunks generated in full). */
	private static void sites(TestServerContext server, BlockPos at, int radius) {
		ChunkPos centre = ChunkPos.containing(at);
		List<String> lines = new ArrayList<>();
		for (int dx = -radius; dx <= radius; dx++) {
			int row = dx;
			lines.addAll(server.computeOnServer(s -> {
				ServerLevel level = s.getLevel(LEVEL);
				List<String> out = new ArrayList<>();
				for (int dz = -radius; dz <= radius; dz++) {
					var chunk = level.getChunk(centre.x() + row, centre.z() + dz);
					for (Site site : chunk.getAttachedOrElse(ModAttachments.SITES, List.<Site>of())) {
						out.add(String.format(Locale.ROOT, "site %s at %s%s%s%s, chunk %d %d, %.0f blocks off", site.kind().getSerializedName(),
								site.pos().toShortString(), site.ref().equals(site.pos()) ? "" : " ref " + site.ref().toShortString(),
								site.solved() ? " solved" : "", site.face() == null ? "" : " face " + site.face().getSerializedName(),
								chunk.getPos().x(), chunk.getPos().z(), Math.sqrt(site.pos().distSqr(at))));
					}
				}
				return out;
			}));
		}
		log(lines.size() + " Wanderings site records in the chunks within " + radius + " chunks");
		lines.forEach(ProbeClientGameTest::log);
	}

	private static void log(String line) {
		LOG.info("[probe] {}", line);
	}
}
