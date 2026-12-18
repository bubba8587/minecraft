// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.List;
import java.util.OptionalInt;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningPatterns;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.WeatheredGatePiece;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.WeatheredGateShares;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.WeatheredGateStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Weathered Ruined Gates (specs/totems-artifacts/the-beginning.md): their ring round spawn, their base, and each gate's share. */
public class WeatheredGateGameTest {
	private static final String TALL_FIELD = TestSupport.TALL_FIELD;
	/** Seeds checked (the natural client part's among them). */
	static final long[] SEEDS = {20261218L, 20261207L, 20261122L, -2133377435L, 1L, 42L};
	/** Seeds the nearest gates are measured over. */
	static final int LAND_SEEDS = 64;
	/** Placement regions searched out from spawn, each way. */
	static final int REACH = 4;
	static final TagKey<Biome> GROUND = TagKey.create(Registries.BIOME, BubbasTotemsArtifacts.id("weathered_gate_ground"));

	/** The nearest gate of each half to spawn in a normal world at a seed: its chunk, or null within REACH regions. */
	record Nearest(ChunkPos[] byHalf, int candidates, int standing) {
	}

	static Nearest nearest(ServerLevel level, long seed) {
		RegistryAccess access = level.registryAccess();
		MultiNoiseBiomeSource biomes = MultiNoiseBiomeSource.createFromPreset(
				access.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		Holder<NoiseGeneratorSettings> settings = access.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
		RandomState random = RandomState.createForTesting(access.lookupOrThrow(Registries.NOISE), seed, settings.value());
		NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(biomes, settings);
		var resolver = biomes.createResolver(random.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED));
		RandomSpreadStructurePlacement spread = (RandomSpreadStructurePlacement) access.lookupOrThrow(Registries.STRUCTURE_SET)
				.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, BubbasTotemsArtifacts.id("weathered_gates"))).placement();
		ChunkPos[] best = new ChunkPos[2];
		int candidates = 0;
		int standing = 0;
		for (int rx = -REACH; rx < REACH; rx++) {
			for (int rz = -REACH; rz < REACH; rz++) {
				ChunkPos chunk = spread.getPotentialStructureChunk(seed, rx * spread.spacing(), rz * spread.spacing());
				candidates++;
				OptionalInt ground = WeatheredGateStructure.groundY(generator, random, level, chunk);
				if (ground.isEmpty() || !resolver.getNoiseBiome(QuartPos.fromBlock(chunk.getMiddleBlockX()), QuartPos.fromBlock(ground.getAsInt() + 2),
						QuartPos.fromBlock(chunk.getMiddleBlockZ())).is(GROUND)) {
					continue;
				}
				standing++;
				int half = WeatheredGateShares.half(chunk);
				if (best[half] == null || blocksFromSpawn(chunk) < blocksFromSpawn(best[half])) {
					best[half] = chunk;
				}
			}
		}
		return new Nearest(best, candidates, standing);
	}

	static double blocksFromSpawn(ChunkPos chunk) {
		return Math.hypot(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ());
	}

	/**
	 * In 64 seeds' normal worlds, a gate of each half stands within the regions round spawn, so the nearest two together
	 * show all 14 runes; the structure blends into the terrain and never takes a water biome.
	 */
	@GameTest(structure = TALL_FIELD, maxTicks = 20)
	public void bothHalvesStandNearSpawn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValueOrThrow(WeatheredGatePiece.STRUCTURE);
		helper.assertTrue(structure.terrainAdaptation() == TerrainAdjustment.BEARD_BOX, "terrain adaptation " + structure.terrainAdaptation());
		helper.assertTrue(structure.biomes().stream().noneMatch(b -> b.is(net.minecraft.tags.BiomeTags.IS_OCEAN) || b.is(net.minecraft.tags.BiomeTags.IS_RIVER)),
				"the gate's biomes include water");
		for (int n = 0; n < LAND_SEEDS; n++) {
			long seed = n < SEEDS.length ? SEEDS[n] : n * 7919L;
			Nearest near = nearest(level, seed);
			helper.assertTrue(near.byHalf()[0] != null && near.byHalf()[1] != null, "seed " + seed + ": a half has no gate within "
					+ REACH + " regions of spawn");
			boolean[] a = WeatheredGateShares.kept(seed, 0, 1L);
			boolean[] b = WeatheredGateShares.kept(seed, 1, 2L);
			for (int i = 0; i < a.length; i++) {
				helper.assertTrue(a[i] || b[i], "seed " + seed + ": rune " + i + " on neither half");
			}
		}
		helper.succeed();
	}

	/**
	 * A gate built facing each way: kept runes carved front only, read left to right from the front, backs plain, the rest
	 * fallen or worn blank; the interior clear; keystones plain or fallen; two clear blocks of air before and behind every
	 * face, floored with slabs and stairs that snow can't lie on, even with leaves, logs and snow put there before it is
	 * built; full stone under the frame and a paved apron round the dais.
	 */
	@GameTest(structure = TALL_FIELD, maxTicks = 20)
	public void gateKeepsItsShareOnTheFront(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long seed = level.getSeed();
		int[] pattern = BeginningPatterns.pattern(seed, BeginningTuning.OVERWORLD_ID);
		Direction[] fronts = {Direction.SOUTH, Direction.NORTH, Direction.WEST, Direction.EAST};
		for (int g = 0; g < fronts.length; g++) {
			Direction front = fronts[g];
			Direction.Axis axis = BeginningPatterns.axisFacing(front);
			for (int x = 0; x < 24; x++) {
				for (int z = 0; z < 24; z++) {
					helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
					for (int y = 1; y < 12; y++) {
						helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
					}
				}
			}
			BlockPos origin = helper.absolutePos(new BlockPos(10, 2, 10));
			// Things that could hide a rune, already standing where the zone will be
			List<BlockPos> zone = WeatheredGateShares.runeZone(origin, front);
			level.setBlockAndUpdate(zone.get(0), Blocks.OAK_LEAVES.defaultBlockState());
			level.setBlockAndUpdate(zone.get(7), Blocks.OAK_LOG.defaultBlockState());
			level.setBlockAndUpdate(zone.get(zone.size() - 1), Blocks.DIRT.defaultBlockState());
			int half = g & 1;
			WeatheredGatePiece piece = new WeatheredGatePiece(origin, front, 1234L + g, half);
			net.minecraft.world.level.levelgen.structure.BoundingBox box = piece.getBoundingBox();
			piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
					new net.minecraft.world.level.levelgen.structure.BoundingBox(box.minX(), level.getMinY() + 1, box.minZ(), box.maxX(), level.getMaxY(), box.maxZ()),
					ChunkPos.containing(origin), origin);

			boolean[] keep = WeatheredGateShares.kept(seed, half, 1234L + g);
			Direction right = front.getCounterClockWise();
			List<BlockPos> frame = BeginningPatterns.framePositions(origin, axis);
			BlockPos leftCorner = frame.stream().filter(p -> p.getY() == origin.getY())
					.min((a, b) -> Integer.compare(a.get(right.getAxis()) * right.getAxisDirection().getStep(),
							b.get(right.getAxis()) * right.getAxisDirection().getStep()))
					.orElseThrow();
			int standing = 0;
			for (int i = 0; i < BeginningPatterns.RUNES; i++) {
				int[] uv = BeginningPatterns.RUNE_SLOTS[i];
				BlockPos pos = leftCorner.relative(right, uv[0]).above(uv[1]);
				BlockState state = level.getBlockState(pos);
				String where = front + " gate, rune " + i;
				if (keep[i]) {
					standing++;
					helper.assertTrue(state.is(Blocks.STONE_BRICKS) || state.is(Blocks.MOSSY_STONE_BRICKS) || state.is(Blocks.CRACKED_STONE_BRICKS),
							where + ": " + state);
					helper.assertTrue(Runes.at(level, pos, front) == pattern[i], where + ": front reads " + Runes.at(level, pos, front)
							+ ", pattern " + pattern[i]);
					helper.assertTrue(Runes.at(level, pos, front.getOpposite()) == Runes.BLANK, where + ": back is carved");
				} else {
					helper.assertTrue(state.isAir() || state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE),
							where + ": should have fallen or worn, is " + state);
					helper.assertTrue(Runes.at(level, pos, front) == Runes.BLANK && Runes.at(level, pos, front.getOpposite()) == Runes.BLANK,
							where + ": a worn stone is carved");
				}
			}
			helper.assertTrue(standing >= BeginningTuning.WEATHERED_GATE_HALF + BeginningTuning.WEATHERED_GATE_MIN_EXTRA
					&& standing <= BeginningTuning.WEATHERED_GATE_HALF + BeginningTuning.WEATHERED_GATE_MAX_EXTRA,
					front + " gate keeps " + standing);
			for (BlockPos ip : BeginningPatterns.interiorPositions(origin, axis)) {
				helper.assertTrue(level.getBlockState(ip).isAir(), front + " gate interior at " + ip);
			}
			for (BlockPos kp : BeginningPatterns.keystonePositions(origin, axis)) {
				BlockState state = level.getBlockState(kp);
				helper.assertTrue(state.isAir() || state.is(Blocks.CHISELED_STONE_BRICKS), front + " keystone " + state);
				helper.assertTrue(Runes.at(level, kp, front) == Runes.BLANK && Runes.at(level, kp, front.getOpposite()) == Runes.BLANK,
						front + " keystone carved");
			}
			// The rune zone: air, and its floor holds no snow
			for (BlockPos z : zone) {
				helper.assertTrue(level.getBlockState(z).isAir(), front + " gate: rune zone at " + z + " holds " + level.getBlockState(z));
				if (z.getY() == origin.getY()) {
					helper.assertTrue(!Blocks.SNOW.defaultBlockState().canSurvive(level, z), front + " gate: snow could lie at " + z);
				}
			}
			// The base: stone under the frame, a paved apron round the dais
			for (int u = 0; u < BeginningPatterns.WIDTH; u++) {
				BlockState under = level.getBlockState(BeginningPatterns.at(origin, axis, u, 0).below());
				helper.assertTrue(under.is(BlockTags.STONE_BRICKS), front + " gate: under the frame " + under);
			}
			int paved = 0;
			for (int x = 0; x < 24; x++) {
				for (int z = 0; z < 24; z++) {
					BlockState s = level.getBlockState(helper.absolutePos(new BlockPos(x, 0, z)));
					paved += s.is(Blocks.GRASS_BLOCK) ? 0 : 1;
				}
			}
			helper.assertTrue(paved >= 60, front + " gate: only " + paved + " base blocks at ground level");
		}
		helper.succeed();
	}
}
