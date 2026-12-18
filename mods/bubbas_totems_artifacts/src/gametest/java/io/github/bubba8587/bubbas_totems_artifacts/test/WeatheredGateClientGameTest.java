// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningPatterns;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.WeatheredGatePiece;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.WeatheredGateShares;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;

/**
 * Client part {@code gatesnatural}: the three Weathered Ruined Gates of a normal world at a fixed seed, where generation put
 * them, from the front and behind; prints each gate's distance from spawn, its ring slot and whether its front face shows
 * its share of the pattern, and `/locate`'s answer.
 */
@SuppressWarnings("UnstableApiUsage")
public class WeatheredGateClientGameTest implements FabricClientGameTest {
	private static final long SEED = 20261218L;
	private static final int RENDER_CHUNKS = 5;

	/** One generated gate, as the server found it. */
	record Gate(int half, long seed, BlockPos origin, Direction front, double blocksOut, String report) {
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("gatesnatural")) {
			return;
		}
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> {
					s.setWorldType(new WorldCreationUiState.WorldTypeEntry(
							s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
					s.setSeed(Long.toString(SEED));
					s.setGenerateStructures(true);
					s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
				})
				.create()) {
			sp.getConnection().waitForChunksRender();
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(RENDER_CHUNKS);
				mc.options.broadcastOptions();
			});
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode spectator @a");
			String nearest = server.computeOnServer(s -> locate(s.overworld()));
			System.out.println("[gatesnatural] /locate structure bubbas_totems_artifacts:weathered_gate from spawn: " + nearest);
			boolean[] union = new boolean[BeginningPatterns.RUNES];
			Gate first = null;
			for (int half = 0; half < 2; half++) {
				int h = half;
				Gate gate = server.computeOnServer(s -> find(s.overworld(), h));
				if (gate == null) {
					System.out.println("[gatesnatural] half " + half + ": no gate near spawn");
					continue;
				}
				System.out.println("[gatesnatural] " + gate.report());
				boolean[] keep = WeatheredGateShares.kept(SEED, gate.half(), gate.seed());
				for (int i = 0; i < keep.length; i++) {
					union[i] |= keep[i];
				}
				first = first == null ? gate : first;
				Direction.Axis axis = BeginningPatterns.axisFacing(gate.front());
				Vec3 centre = Vec3.atCenterOf(BeginningPatterns.center(gate.origin(), axis));
				Vec3 out = Vec3.atLowerCornerOf(gate.front().getUnitVec3i());
				Vec3 side = Vec3.atLowerCornerOf(gate.front().getClockWise().getUnitVec3i());
				Vec3 near = server.computeOnServer(s -> viewpoint(s.overworld(), centre, out, side, 6));
				shot(context, sp, server, near, centre, "gatesnatural-" + half + "-near");
				Vec3 far = server.computeOnServer(s -> viewpoint(s.overworld(), centre.add(0, 5, 0), out, side, 26));
				shot(context, sp, server, far, centre, "gatesnatural-" + half + "-far");
				Vec3 behind = server.computeOnServer(s -> viewpoint(s.overworld(), centre, out.scale(-1), side, 8));
				shot(context, sp, server, behind, centre, "gatesnatural-" + half + "-behind");
			}
			int covered = 0;
			for (boolean u : union) {
				covered += u ? 1 : 0;
			}
			System.out.println("[gatesnatural] the nearest gate of each half show " + covered + " of 14 runes");
			if (first != null) {
				// The glow as the player walks up at night: far (unlit), half way, close (fully lit)
				server.runCommand("time set midnight");
				Gate g = first;
				Vec3 centre = Vec3.atCenterOf(BeginningPatterns.center(g.origin(), BeginningPatterns.axisFacing(g.front())));
				Vec3 out = Vec3.atLowerCornerOf(g.front().getUnitVec3i());
				for (int dist : new int[] {26, 16, 6}) {
					shot(context, sp, server, centre.add(out.scale(dist)).add(0, 1, 0), centre, "gatesnatural-night-" + dist);
				}
			}
		}
	}

	private static String locate(ServerLevel level) {
		var holder = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
				.getOrThrow(ResourceKey.create(Registries.STRUCTURE, io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts.id("weathered_gate")));
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), BlockPos.ZERO, 100, false);
		if (found == null) {
			return "none";
		}
		BlockPos at = found.getFirst();
		return String.format(Locale.ROOT, "%d, ~, %d (%.0f blocks away)", at.getX(), at.getZ(), Math.hypot(at.getX(), at.getZ()));
	}

	/** The nearest generated gate of a half to spawn, by vanilla's placement regions. */
	private static Gate find(ServerLevel level, int half) {
		var set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET)
				.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts.id("weathered_gates")));
		RandomSpreadStructurePlacement spread = (RandomSpreadStructurePlacement) set.placement();
		Structure structure = set.structures().getFirst().structure().value();
		List<ChunkPos> tries = new java.util.ArrayList<>();
		for (int rx = -3; rx < 3; rx++) {
			for (int rz = -3; rz < 3; rz++) {
				ChunkPos c = spread.getPotentialStructureChunk(level.getSeed(), rx * spread.spacing(), rz * spread.spacing());
				if (WeatheredGateShares.half(c) == half) {
					tries.add(c);
				}
			}
		}
		tries.sort(java.util.Comparator.comparingDouble(c -> Math.hypot(c.getMiddleBlockX(), c.getMiddleBlockZ())));
		for (ChunkPos chunk : tries) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					level.getChunk(chunk.x() + dx, chunk.z() + dz);
				}
			}
			StructureStart start = level.getChunk(chunk.x(), chunk.z()).getStartForStructure(structure);
			if (start == null || start.getPieces().isEmpty() || !(start.getPieces().getFirst() instanceof WeatheredGatePiece gate)) {
				continue;
			}
			Direction.Axis axis = BeginningPatterns.axisFacing(gate.front());
			int[] pattern = BeginningPatterns.pattern(level.getSeed(), BeginningTuning.OVERWORLD_ID);
			boolean[] keep = WeatheredGateShares.kept(level.getSeed(), gate.half(), gate.pieceSeed());
			List<BlockPos> frame = BeginningPatterns.framePositions(gate.origin(), axis);
			StringBuilder seen = new StringBuilder();
			boolean matches = true;
			for (int i = 0; i < BeginningPatterns.RUNES; i++) {
				BlockPos pos = frame.get(BeginningPatterns.slotReadFrom(gate.front(), i));
				int rune = Runes.at(level, pos, gate.front());
				seen.append(rune == Runes.BLANK ? '.' : '#');
				matches &= keep[i] ? rune == pattern[i] : rune == Runes.BLANK;
				matches &= Runes.at(level, pos, gate.front().getOpposite()) == Runes.BLANK;
			}
			int blocked = 0;
			for (BlockPos z : WeatheredGateShares.runeZone(gate.origin(), gate.front())) {
				blocked += level.getBlockState(z).isAir() ? 0 : 1;
			}
			BlockPos ground = gate.origin().below(2);
			boolean dry = ground.getY() >= level.getSeaLevel() && level.getFluidState(gate.origin()).isEmpty();
			BlockPos c = BeginningPatterns.center(gate.origin(), axis);
			double out = Math.hypot(c.getX(), c.getZ());
			String report = String.format(Locale.ROOT,
					"half %d at %d %d %d facing %s, %.0f blocks from spawn, biome %s, ground y %d (sea level %d, dry %s), runes %s, front shows its share: %s, rune zone blocked: %d",
					half, c.getX(), c.getY(), c.getZ(), gate.front().getSerializedName(), out,
					level.getBiome(c).unwrapKey().map(k -> k.identifier().toString()).orElse("?"), ground.getY(), level.getSeaLevel(), dry, seen, matches, blocked);
			return new Gate(gate.half(), gate.pieceSeed(), gate.origin(), gate.front(), out, report);
		}
		return null;
	}

	/** The nearest clear view of {@code target} from roughly {@code dir} (swinging up to 45 degrees to either side, then higher). */
	private static Vec3 viewpoint(ServerLevel level, Vec3 target, Vec3 dir, Vec3 side, int dist) {
		for (double up = 0.5; up <= 6.5; up += 1.5) {
			for (double swing : new double[] {0, 0.35, -0.35, 0.7, -0.7, 1.0, -1.0}) {
				for (int d = dist; d >= 4; d--) {
					Vec3 eye = target.add(dir.scale(d)).add(side.scale(swing * d)).add(0, up, 0);
					BlockPos at = BlockPos.containing(eye);
					if (!level.getBlockState(at).isAir() || !level.getBlockState(at.below()).isAir()) {
						continue;
					}
					var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, target, net.minecraft.world.level.ClipContext.Block.VISUAL,
							net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
					if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getBlockPos().distToCenterSqr(target) <= 9) {
						return eye;
					}
				}
			}
		}
		return target.add(dir.scale(dist)).add(0, 8, 0);
	}

	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, Vec3 eye, Vec3 at, String name) {
		Vec3 d = at.subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) Math.toDegrees(Math.atan2(-d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y - 1.62, eye.z, yaw, pitch));
		context.waitTicks(20);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot(name);
	}
}
