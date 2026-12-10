// dte:C1,D2
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnDesign;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnSite;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnSites;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanMind;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanSpawning;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanWards;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.TargetWorld;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.TerrainKinds;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.TerrainOracle;
import io.github.bubba8587.bubbas_reworked_mobs.test.mixin.EndermanAccessor;
import io.github.bubba8587.shared.test.TestCleanup;
import io.github.bubba8587.shared.test.TickingChunks;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * The caretaker endermen (specs/endermen/README.md). The game test world is superflat, so live tests stand in a known target
 * for the test field ({@link #stoneField}: stone up to the floor, air above; everything outside the field counts as
 * already right). Each live test has its own night environment, so its batch is alone and no sun makes endermen
 * teleport.
 */
public class EndermanGameTest {
	static final String FIELD = CreeperGameTest.FIELD;

	/** The target inside the field: stone to the floor, air above (plus {@code exceptions}); outside it: what is there. */
	static Runnable stoneField(GameTestHelper helper, Map<BlockPos, BlockState> exceptions) {
		ServerLevel level = helper.getLevel();
		AABB bounds = helper.getBounds();
		int floor = helper.absolutePos(BlockPos.ZERO).getY();
		int minX = (int) Math.floor(bounds.minX);
		int minZ = (int) Math.floor(bounds.minZ);
		int maxX = (int) Math.ceil(bounds.maxX) - 1;
		int maxZ = (int) Math.ceil(bounds.maxZ) - 1;
		Map<BlockPos, BlockState> absolute = new java.util.HashMap<>();
		exceptions.forEach((pos, state) -> absolute.put(helper.absolutePos(pos), state));
		BoundingBox box = new BoundingBox(minX - 32, level.getMinY(), minZ - 32, maxX + 32, level.getMaxY(), maxZ + 32);
		return overrideTerrain(helper, box, pos -> {
			BlockState exception = absolute.get(pos);
			if (exception != null) {
				return exception;
			}
			boolean inside = pos.getX() >= minX && pos.getX() <= maxX && pos.getZ() >= minZ && pos.getZ() <= maxZ;
			if (!inside) {
				return level.getBlockState(pos);
			}
			return pos.getY() <= floor ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
		}, (x, z) -> x >= minX && x <= maxX && z >= minZ && z <= maxZ ? floor : level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1);
	}

	/** {@link TargetWorld#overrideTerrain} for this test, undone when the test is done, pass or fail. */
	static Runnable overrideTerrain(GameTestHelper helper, BoundingBox box, java.util.function.Function<BlockPos, BlockState> terrain,
			java.util.function.IntBinaryOperator surface) {
		Runnable undo = TargetWorld.overrideTerrain(helper.getLevel(), box, terrain, surface);
		TestCleanup.whenDone(helper, undo);
		return undo;
	}

	/**
	 * A cairn site placed by hand for this test, taken down and forgotten when the test is done, pass or fail, with the
	 * endermen homed on it wherever they went (only this test's: a neighbouring test's endermen are its own).
	 */
	static CairnSite site(GameTestHelper helper, BlockPos relative, long seed) {
		ServerLevel level = helper.getLevel();
		CairnSite site = CairnSites.addSite(level, helper.absolutePos(relative), seed);
		TestCleanup.whenDone(helper, () -> {
			level.getEntitiesOfClass(Enderman.class, new AABB(site.origin()).inflate(96.0),
					e -> e instanceof io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanAccess a && site.origin().equals(a.brm$home()))
					.forEach(Enderman::discard);
			removeBuilt(level, site);
		});
		return site;
	}

	/**
	 * Keeps the chunks within {@code margin} blocks of the test area loaded and entity-ticking until the test is done, and
	 * runs {@code start} once they tick (an enderman put or teleported out there would otherwise stand frozen).
	 */
	static void keepLoaded(GameTestHelper helper, int margin, Runnable start) {
		TickingChunks.thenStart(helper, TickingChunks.of(helper.getBounds().inflate(margin)), start);
	}

	/** Whether {@code pos} is a block of some cairn's design. */
	static boolean isDesignBlock(ServerLevel level, BlockPos pos) {
		CairnSite site = CairnSites.covering(level, pos);
		return site != null && site.at(pos) != null;
	}

	/** Takes a built cairn down again (its end rods would light up neighbouring tests) and forgets the site. */
	static void removeBuilt(ServerLevel level, CairnSite site) {
		for (BlockPos pos : site.order()) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		CairnSites.removeSite(level, site);
	}

	static Enderman enderman(GameTestHelper helper, double x, double z, boolean ai) {
		Enderman enderman = helper.spawn(EntityTypes.ENDERMAN, new Vec3(x, 1.0, z));
		enderman.setNoAi(!ai);
		enderman.setPersistenceRequired();
		return enderman;
	}

	static EndermanMind mind(GameTestHelper helper, Enderman enderman) {
		EndermanMind mind = EndermanMind.of(enderman);
		helper.assertTrue(mind != null, "an overworld enderman should be a caretaker");
		return mind;
	}

	// --- the target world --------------------------------------------------------------------------

	/** The oracle regenerates the superflat layers exactly, and a cairn's design overrides terrain inside its site. */
	@GameTest(maxTicks = 40)
	public void terrainOracleAnswersFlatLayersAndCairns(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(5, 1, 5));
		long started = System.nanoTime();
		TerrainOracle.TerrainChunk chunk = TerrainOracle.getNow(level, at.getX() >> 4, at.getZ() >> 4);
		System.out.printf("[endermen] flat terrain chunk in %.2f ms%n", (System.nanoTime() - started) / 1e6);
		for (int y = level.getMinY(); y < level.getMinY() + 16; y++) {
			BlockPos pos = at.atY(y);
			BlockState generated = ((net.minecraft.world.level.levelgen.FlatLevelSource) level.getChunkSource().getGenerator()).getBaseColumn(at.getX(), at.getZ(), level, level.getChunkSource().randomState()).isSolid(y)
					? null : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
			helper.assertTrue(generated == null ? !chunk.state(pos).isAir() : chunk.state(pos).isAir(), "oracle and generator disagree at y " + y + ": " + chunk.state(pos));
		}
		helper.assertTrue(chunk.state(at.atY(level.getMinY())).is(Blocks.BEDROCK), "the flat world's bottom should be bedrock");
		helper.assertTrue(chunk.state(at.atY(level.getMaxY() - 1)).isAir(), "the sky should be air");
		CairnSite site = CairnSites.addSite(level, helper.absolutePos(new BlockPos(12, 1, 8)), 42L);
		TerrainOracle.getNow(level, site.origin().getX() >> 4, site.origin().getZ() >> 4);
		try {
			for (BlockPos pos : site.order()) {
				helper.assertTrue(TargetWorld.target(level, pos) == site.at(pos), "the target at a cairn block should be the cairn's block at " + pos);
			}
			helper.assertTrue(TargetWorld.target(level, site.origin().above(40)) == null,
					"outside a cairn, the test server's endermen judge only where a test stands in a target");
			helper.assertTrue(TerrainOracle.getNow(level, site.origin().getX() >> 4, site.origin().getZ() >> 4).state(site.origin().above(40)).isAir(),
					"far above the cairn the terrain is air");
		} finally {
			CairnSites.removeSite(level, site);
		}
		helper.succeed();
	}

	/**
	 * Designs are the same for the same seed, vary between seeds, and their structure is only End blocks. They stay
	 * cheap and buildable (2026-11-22, cairn variety): 2000 designs of every form average well under a millisecond each
	 * (they are worked out once per site, off the main thread), and none has more than 120 End blocks (a site's spawn
	 * check reads its design every 5 s; more blocks also mean more nights to build).
	 */
	@GameTest
	public void cairnDesignsVaryAndUseOnlyEndBlocks(GameTestHelper helper) {
		Set<Block> structural = Set.of(Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR, Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB, Blocks.END_STONE,
				Blocks.END_STONE_BRICKS, Blocks.END_STONE_BRICK_SLAB, Blocks.END_STONE_BRICK_STAIRS, Blocks.END_STONE_BRICK_WALL, Blocks.END_ROD,
				Blocks.STAINED_GLASS.magenta(), Blocks.STAINED_GLASS.purple(), Blocks.STAINED_GLASS.pink());
		Set<Integer> heights = new HashSet<>();
		Set<Integer> sizes = new HashSet<>();
		int multiTrunk = 0;
		int withTnt = 0;
		int designs = 0;
		for (CairnDesign.Offerings palette : CairnDesign.Offerings.values()) {
			for (long seed = 1; seed <= 12; seed++) {
				Direction pointer = Direction.from2DDataValue((int) (seed % 4));
				List<Map.Entry<BlockPos, BlockState>> design = CairnDesign.design(seed * 7919L, palette, pointer, (x, z) -> -1);
				helper.assertTrue(design.equals(CairnDesign.design(seed * 7919L, palette, pointer, (x, z) -> -1)), "a design should be the same for the same seed");
				designs++;
				sizes.add(design.size());
				int trunks = 0;
				int maxY = Integer.MIN_VALUE;
				BlockPos tallestRod = null;
				boolean offering = false;
				for (Map.Entry<BlockPos, BlockState> e : design) {
					BlockState state = e.getValue();
					helper.assertFalse(state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN), "never obsidian (E3)");
					if (state.is(BlockTags.ENDERMAN_HOLDABLE)) {
						offering = true;
						withTnt += state.is(Blocks.TNT) ? 1 : 0;
						continue;
					}
					helper.assertTrue(structural.contains(state.getBlock()), "unexpected structural block " + state);
					helper.assertFalse(TerrainKinds.isNatural(state), "a cairn's structure must not generate naturally: " + state);
					maxY = Math.max(maxY, e.getKey().getY());
					if (state.is(Blocks.PURPUR_PILLAR) && e.getKey().getY() == 0) {
						trunks++;
					}
					if (state.is(Blocks.END_ROD) && (tallestRod == null || e.getKey().getY() > tallestRod.getY())) {
						tallestRod = e.getKey();
					}
				}
				helper.assertTrue(offering, "every cairn should have offerings");
				helper.assertTrue(tallestRod != null, "every cairn should have end rods");
				BlockPos rod = tallestRod;
				BlockState rodState = design.stream().filter(e -> e.getKey().equals(rod)).findFirst().orElseThrow().getValue();
				helper.assertTrue(rodState.getValue(BlockStateProperties.FACING) == pointer,
						"the tallest end rod should point " + pointer + ", it points " + rodState.getValue(BlockStateProperties.FACING) + " (seed " + seed + ")");
				helper.assertTrue(design.stream().filter(e -> e.getValue().is(Blocks.END_ROD) && e.getKey().getY() == rod.getY()).count() == 1,
						"the pointer should be the only rod at the top");
				heights.add(maxY);
				multiTrunk += trunks > 1 ? 1 : 0;
			}
		}
		// Every form turns up (owner, 2026-11-22: as much variety as you like), cheaply and within the block budget.
		Set<CairnDesign.Form> forms = new HashSet<>();
		int most = 0;
		long start = System.nanoTime();
		for (long seed = 1; seed <= 2000; seed++) {
			forms.add(CairnDesign.formOf(seed * 31337L));
			List<Map.Entry<BlockPos, BlockState>> design = CairnDesign.design(seed * 31337L, CairnDesign.Offerings.TEMPERATE, Direction.NORTH, (x, z) -> -1);
			most = Math.max(most, (int) design.stream().filter(e -> !e.getValue().is(BlockTags.ENDERMAN_HOLDABLE)).count());
		}
		double ms = (System.nanoTime() - start) / 1.0e6 / 2000;
		helper.assertTrue(forms.size() == CairnDesign.Form.values().length, "every cairn form should turn up, got " + forms);
		helper.assertTrue(ms < 1.0, "a design takes " + ms + " ms on average");
		helper.assertTrue(most <= 120, "a design has " + most + " End blocks");
		helper.assertTrue(heights.size() >= 5, "heights should vary, got " + heights);
		helper.assertTrue(sizes.size() >= 15, "sizes should vary, got " + sizes.size());
		helper.assertTrue(multiTrunk >= designs / 5, "some cairns should have several trunks: " + multiTrunk + " of " + designs);
		helper.assertTrue(withTnt > 0 && withTnt < designs / 2, "TNT should be rare but present: " + withTnt + " of " + designs);
		helper.succeed();
	}

	/**
	 * Offerings blend into their biome (specs/endermen/cairns.md, "Offerings"): ground blocks sunk flush and of the
	 * biome's own vanilla surface or patches, nothing on a raised block, every plant's soil designed under it.
	 */
	@GameTest
	public void cairnOfferingsSitFlushInTheBiomesGround(GameTestHelper helper) {
		Map<CairnDesign.Offerings, Set<Block>> ground = Map.of(
				CairnDesign.Offerings.TEMPERATE, Set.of(Blocks.GRASS_BLOCK, Blocks.CLAY),
				CairnDesign.Offerings.FLOWERY, Set.of(Blocks.GRASS_BLOCK),
				CairnDesign.Offerings.JUNGLE, Set.of(Blocks.GRASS_BLOCK),
				CairnDesign.Offerings.DARK, Set.of(Blocks.GRASS_BLOCK),
				CairnDesign.Offerings.SWAMP, Set.of(Blocks.GRASS_BLOCK, Blocks.CLAY, Blocks.MUD),
				CairnDesign.Offerings.SNOWY, Set.of(Blocks.GRASS_BLOCK, Blocks.GRAVEL, Blocks.CLAY),
				CairnDesign.Offerings.TAIGA, Set.of(Blocks.GRASS_BLOCK, Blocks.PODZOL),
				CairnDesign.Offerings.MUSHROOM, Set.of(Blocks.MYCELIUM),
				CairnDesign.Offerings.SANDY, Set.of(Blocks.SAND, Blocks.GRAVEL),
				CairnDesign.Offerings.BADLANDS, Set.of(Blocks.RED_SAND));
		for (CairnDesign.Offerings palette : CairnDesign.Offerings.values()) {
			helper.assertTrue(ground.containsKey(palette), "no vanilla ground listed for " + palette);
			for (long seed = 1; seed <= 200; seed++) {
				List<Map.Entry<BlockPos, BlockState>> design = CairnDesign.design(seed * 7919L, palette, Direction.NORTH, (x, z) -> -1);
				Map<BlockPos, BlockState> at = new java.util.HashMap<>();
				design.forEach(e -> at.put(e.getKey(), e.getValue()));
				for (Map.Entry<BlockPos, BlockState> e : design) {
					BlockState state = e.getValue();
					if (!state.is(BlockTags.ENDERMAN_HOLDABLE)) {
						continue;
					}
					BlockPos pos = e.getKey();
					if (pos.getY() < 0) {
						helper.assertTrue(ground.get(palette).contains(state.getBlock()),
								palette + " offering ground " + state + " isn't this biome's own ground (seed " + seed + ")");
						continue;
					}
					helper.assertTrue(TerrainKinds.family(state) == null && !state.is(Blocks.MOSS_BLOCK),
							palette + " offering " + state + " stands raised above the ground at " + pos + " (seed " + seed + ")");
					boolean needsSoil = state.is(BlockTags.SMALL_FLOWERS) || state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.BROWN_MUSHROOM)
							|| state.is(Blocks.CACTUS);
					helper.assertTrue(!needsSoil || at.containsKey(pos.below()),
							palette + " " + state + " at " + pos + " has no soil designed under it (seed " + seed + ")");
				}
			}
		}
		helper.succeed();
	}

	// --- jobs --------------------------------------------------------------------------------------

	/** E1: a block where the ground was open is taken, and carried to a hole whose original block is its family. */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_take", structure = FIELD, maxTicks = 400)
	public void endermanTakesStrayBlockAndFillsHole(GameTestHelper helper) {
		Runnable restore = stoneField(helper, Map.of());
		BlockPos pile = new BlockPos(10, 1, 8);
		BlockPos hole = new BlockPos(13, 0, 8);
		helper.setBlock(pile, Blocks.COBBLESTONE);
		helper.setBlock(hole.below(), Blocks.STONE);
		helper.setBlock(hole, Blocks.AIR);
		Enderman enderman = enderman(helper, 11.5, 6.5, true);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.AIR, pile);
			helper.assertBlockPresent(Blocks.STONE, hole);
			helper.assertTrue(enderman.getCarriedBlock() == null, "it should have put the block down");
			restore.run();
			enderman.discard();
		});
	}

	/**
	 * A picked-up block nothing needs (dirt, no cairn wants it, no hole for it): never set down; it teleports well away
	 * with it and vanishes. Brought back into the test area once it has left, since the spot it jumps to doesn't tick here.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_leftover", structure = FIELD, maxTicks = 600)
	public void leftoverBlockLeavesWithIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Runnable restore = stoneField(helper, Map.of());
		CairnSite site = site(helper, new BlockPos(16, 1, 8), 1234L);
		site.buildAll(level);
		Enderman enderman = enderman(helper, 6.5, 6.5, true);
		enderman.setCarriedBlock(Blocks.DIRT.defaultBlockState());
		Vec3 start = enderman.position();
		Vec3[] last = { start };
		int[] setDowns = { 0 };
		double[] jumped = { -1 };
		helper.onEachTick(() -> {
			EndermanMind mind = EndermanMind.of(enderman);
			if (mind != null && mind.is(EndermanMind.State.SET_DOWN)) {
				setDowns[0]++;
			}
			if (mind != null && mind.is(EndermanMind.State.LEAVE) && jumped[0] < 0 && enderman.position().distanceTo(last[0]) > 4.0) {
				jumped[0] = enderman.position().distanceTo(start);
				enderman.teleportTo(start.x, start.y, start.z);
			}
			last[0] = enderman.position();
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(setDowns[0] == 0, "it set the dirt down " + setDowns[0] + " ticks (it would only pick it back up)");
			helper.assertTrue(jumped[0] >= EndermanTuning.LEAVE_DISTANCE_MIN - 2, "it should teleport well away first, went " + jumped[0]);
			helper.assertTrue(enderman.isRemoved(), "it should have left with the dirt, still holds " + enderman.getCarriedBlock() + "; " + io.github.bubba8587.shared.test.Explain.entity(helper, enderman));
			removeBuilt(level, site);
			restore.run();
		});
	}

	/** A builder carrying a missing cairn block walks over and puts it in place; the cairn is complete again. */
	public void builderEndermanDeliversCairnBlock(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = site(helper, new BlockPos(16, 1, 8), 1234L);
		site.buildAll(level);
		BlockPos spot = site.order().stream().filter(p -> p.getY() == site.origin().getY() + 1 && site.at(p).is(Blocks.PURPUR_PILLAR)).findFirst()
				.orElseThrow();
		level.setBlockAndUpdate(spot, Blocks.AIR.defaultBlockState());
		helper.assertFalse(site.complete(level), "the cairn should be missing a block");
		Enderman enderman = enderman(helper, 4.5, 4.5, true);
		enderman.setCarriedBlock(site.at(spot));
		mind(helper, enderman).go(EndermanMind.State.DELIVER, spot, "test: deliver this block");
		helper.succeedWhen(() -> {
			helper.assertTrue(site.complete(level), "the builder should have finished the cairn: " + site.standing(level) + " of " + site.size() + " standing; " + io.github.bubba8587.shared.test.Explain.entity(helper, enderman));
			helper.assertTrue(enderman.getCarriedBlock() == null, "it should have put its block in");
			removeBuilt(level, site);
			enderman.discard();
		});
	}

	/**
	 * Builders arriving top block first at a half-built cairn: those whose block can't go in yet set it down near the
	 * cairn and carry on; endermen fetch the set-down blocks as they fit, and the cairn is finished with no builder idle.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_relay", structure = FIELD, maxTicks = 8000)
	public void outOfOrderBuildersFinishHalfBuiltCairn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int floor = helper.absolutePos(BlockPos.ZERO).getY();
		BlockPos corner = helper.absolutePos(BlockPos.ZERO);
		BoundingBox box = new BoundingBox(corner.getX() - 40, level.getMinY(), corner.getZ() - 40, corner.getX() + 64, level.getMaxY(), corner.getZ() + 56);
		AABB bounds = helper.getBounds();
		java.util.function.IntBinaryOperator ground = (x, z) -> x >= bounds.minX && x < bounds.maxX && z >= bounds.minZ && z < bounds.maxZ ? floor
				: level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
		Map<Long, Integer> surfaces = new java.util.HashMap<>();
		Runnable unTerrain = overrideTerrain(helper, box, pos -> {
			int top = surfaces.computeIfAbsent(BlockPos.asLong(pos.getX(), 0, pos.getZ()), k -> ground.applyAsInt(pos.getX(), pos.getZ()));
			return pos.getY() > top ? Blocks.AIR.defaultBlockState() : level.getBlockState(pos);
		}, (x, z) -> surfaces.computeIfAbsent(BlockPos.asLong(x, 0, z), k -> ground.applyAsInt(x, z)));
		boolean spawning = level.getGameRules().get(io.github.bubba8587.bubbas_reworked_mobs.registry.ModGameRules.CAIRN_ENDERMEN);
		level.getGameRules().set(io.github.bubba8587.bubbas_reworked_mobs.registry.ModGameRules.CAIRN_ENDERMEN, false, level.getServer());
		BlockPos middle = helper.absolutePos(new BlockPos(12, 1, 8));
		TickingChunks.force(helper, TickingChunks.of(new AABB(middle).inflate(32.0)));
		Runnable restore = () -> {
			unTerrain.run();
			level.getGameRules().set(io.github.bubba8587.bubbas_reworked_mobs.registry.ModGameRules.CAIRN_ENDERMEN, spawning, level.getServer());
		};
		TestCleanup.whenDone(helper, restore);
		CairnSite site = site(helper, new BlockPos(12, 1, 8), 1234L);
		site.buildAll(level);
		int keepUpTo = site.origin().getY() + 1;
		List<BlockPos> missing = new ArrayList<>(site.order().stream().filter(p -> p.getY() > keepUpTo).toList());
		missing.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
		helper.assertTrue(missing.size() >= 4, "the cairn should be missing several blocks, got " + missing.size());
		java.util.Collections.reverse(missing);
		List<Enderman> builders = new ArrayList<>();
		Map<java.util.UUID, Integer> idle = new java.util.HashMap<>();
		Map<java.util.UUID, EndermanMind.State> lastJob = new java.util.HashMap<>();
		List<String> leftWithWanted = new ArrayList<>();
		int[] worstIdle = { 0 };
		double[] farthestCarrier = { 0 };
		int[] setDowns = { 0 };
		List<BlockPos> arrivals = new ArrayList<>();
		for (int dx = 1; dx < 23; dx++) {
			for (int dz = 1; dz < 15; dz++) {
				BlockPos at = helper.absolutePos(new BlockPos(dx, 1, dz));
				if (!site.box().inflatedBy(1).isInside(at) && level.getBlockState(at).isAir() && level.getBlockState(at.above()).isAir()) {
					arrivals.add(new BlockPos(dx, 1, dz));
				}
			}
		}
		helper.assertTrue(!arrivals.isEmpty(), "no room in the field round a cairn of radius " + site.radius());
		AABB area = new AABB(site.origin()).inflate(80.0);
		for (int i = 0; i < missing.size(); i++) {
			BlockPos spot = missing.get(i);
			BlockPos at = arrivals.get((i * 37) % arrivals.size());
			helper.runAtTickTime(1 + i * 40, () -> {
				Enderman builder = helper.spawn(EntityTypes.ENDERMAN, Vec3.atBottomCenterOf(at));
				builder.setPersistenceRequired();
				builder.setCarriedBlock(site.at(spot));
				((io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanAccess) builder).brm$setHome(site.origin());
				builders.add(builder);
			});
		}
		helper.onEachTick(() -> {
			for (Enderman e : level.getEntitiesOfClass(Enderman.class, area, Enderman::isAlive)) {
				EndermanMind mind = EndermanMind.of(e);
				EndermanMind.State job = mind == null ? null : mind.state();
				if (job == EndermanMind.State.SET_DOWN && lastJob.get(e.getUUID()) != EndermanMind.State.SET_DOWN) {
					setDowns[0]++;
				}
				if (job == EndermanMind.State.LEAVE && lastJob.get(e.getUUID()) != EndermanMind.State.LEAVE && e.getCarriedBlock() != null
						&& site.wants(level, e.getCarriedBlock().getBlock())) {
					leftWithWanted.add(e.getCarriedBlock() + " at " + helper.relativePos(e.blockPosition()).toShortString() + ": " + io.github.bubba8587.shared.test.MobTrace.minds(e));
				}
				lastJob.put(e.getUUID(), job);
				int ticks = e.getCarriedBlock() != null && (job == EndermanMind.State.IDLE || job == EndermanMind.State.HOLD) ? idle.getOrDefault(e.getUUID(), 0) + 1 : 0;
				idle.put(e.getUUID(), ticks);
				worstIdle[0] = Math.max(worstIdle[0], ticks);
				if (e.getCarriedBlock() != null) {
					farthestCarrier[0] = Math.max(farthestCarrier[0], Math.hypot(e.getX() - site.origin().getX() - 0.5, e.getZ() - site.origin().getZ() - 0.5));
				}
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(leftWithWanted.isEmpty(), "a builder left with a block its cairn still needs: " + leftWithWanted);
			helper.assertTrue(worstIdle[0] <= 100, "a builder stood idle holding its block for " + worstIdle[0] + " ticks");
			helper.assertTrue(builders.size() == missing.size() && site.complete(level),
					"the cairn (radius " + site.radius() + ") should be finished: " + site.standing(level) + " of " + site.size() + " standing, " + setDowns[0] + " set down, "
							+ builders.stream().filter(Enderman::isAlive).count() + " of " + builders.size() + " builders alive (" + missing.size() + " wanted); cairn base "
							+ level.getBlockState(site.origin()).getBlock() + ", sites registered here " + CairnSites.near(level, site.origin(), 4).size()
							+ "; builders: " + builders.stream().limit(6).map(b -> io.github.bubba8587.shared.test.Explain.entity(helper, b) + " carrying " + b.getCarriedBlock()).toList());
			helper.assertTrue(setDowns[0] > 0, "out of order, some builders should have set their block down: " + builders.size() + " builders, longest idle carry " + worstIdle[0]);
			System.out.println("[relay] cairn of " + site.size() + " blocks, " + missing.size() + " brought, finished at tick " + helper.getTick()
					+ ", " + setDowns[0] + " set down, longest idle carry " + worstIdle[0] + " ticks, farthest carrier " + Math.round(farthestCarrier[0]) + " blocks out");
			restore.run();
			removeBuilt(level, site);
		});
	}

	/** E4: eye contact angers an idle enderman, but one busy on a job ignores it. */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_stare", structure = FIELD, maxTicks = 20)
	public void busyEndermanIgnoresEyeContact(GameTestHelper helper) {
		Enderman enderman = enderman(helper, 12.5, 10.5, false);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 2.5);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, enderman.getEyePosition());
		EndermanAccessor stare = (EndermanAccessor) enderman;
		helper.assertTrue(stare.brmTest$isBeingStaredBy(player), "an idle enderman should notice the stare");
		EndermanMind mind = mind(helper, enderman);
		mind.go(EndermanMind.State.TAKE, enderman.blockPosition(), "test: busy");
		helper.assertFalse(stare.brmTest$isBeingStaredBy(player), "a busy enderman should ignore the stare");
		mind.go(EndermanMind.State.VIGIL, enderman.blockPosition(), "test: on vigil");
		helper.assertTrue(stare.brmTest$isBeingStaredBy(player), "standing on a cairn is not a job");
		TestPlayers.remove(helper, player);
		enderman.discard();
		helper.succeed();
	}

	/** Jumping on farmland where dirt belongs turns it back to dirt (owner's example). */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_trample", structure = FIELD, maxTicks = 400)
	public void trampleFarmlandBackToDirt(GameTestHelper helper) {
		BlockPos farmland = new BlockPos(8, 0, 8);
		BlockPos water = new BlockPos(8, 0, 11);
		Runnable restore = stoneField(helper, Map.of(farmland, Blocks.DIRT.defaultBlockState(), water, Blocks.WATER.defaultBlockState()));
		helper.setBlock(water, Blocks.WATER);
		helper.setBlock(farmland, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
		// The test field is only 4 blocks high and barrier-roofed: open the roof over the farmland so it can jump.
		for (BlockPos roof : BlockPos.betweenClosed(7, 3, 7, 9, 6, 9)) {
			helper.setBlock(roof, Blocks.AIR);
		}
		Enderman enderman = enderman(helper, 9.5, 9.5, true);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.DIRT, farmland);
			restore.run();
			enderman.discard();
		});
	}

	/** E4: breaking a standing cairn block angers the endermen around; so does hitting one near a site. */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_anger", structure = FIELD, maxTicks = 20)
	public void breakingCairnAngersEndermen(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = CairnSites.addSite(level, helper.absolutePos(new BlockPos(16, 1, 8)), 77L);
		site.buildAll(level);
		Enderman watcher = enderman(helper, 6.5, 4.5, false);
		Enderman other = enderman(helper, 6.5, 12.5, false);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 2.5);
		try {
			player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(2, 0, 2)));
			helper.assertTrue(watcher.getTarget() == null, "breaking a floor block shouldn't anger anyone");
			BlockPos cairnBlock = site.order().stream().filter(p -> p.getY() > site.origin().getY() && site.at(p).is(Blocks.PURPUR_BLOCK)).findFirst().orElseThrow();
			player.gameMode.destroyBlock(cairnBlock);
			helper.assertTrue(watcher.getTarget() == player && other.getTarget() == player, "breaking a cairn block should anger the endermen around");
			watcher.setTarget(null);
			other.setTarget(null);
			watcher.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
			helper.assertTrue(other.getTarget() == player, "hitting one near a cairn should anger the others");
		} finally {
			TestPlayers.remove(helper, player);
			removeBuilt(level, site);
			watcher.discard();
			other.discard();
		}
		helper.succeed();
	}

	// --- spawning (D2) -----------------------------------------------------------------------------

	/** Vanilla overworld enderman spawns are blocked while the rule is on; a site spawns builders up to its cap. */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_spawn", structure = FIELD, maxTicks = 40)
	public void siteSpawnsBuildersUpToItsCap(GameTestHelper helper) {
		// The environment's night takes effect on the level's next tick (sky darkness is updated per tick).
		helper.runAtTickTime(5, () -> spawnsBuildersUpToItsCap(helper));
	}

	private void spawnsBuildersUpToItsCap(GameTestHelper helper) {
		CreeperGameTest.forceNight(helper);
		ServerLevel level = helper.getLevel();

		// Vanilla's random natural spawns stay vanilla endermen (owner); the cairn spawner's stay caretakers.
		Enderman natural = EntityTypes.ENDERMAN.create(level, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
		natural.finalizeSpawn(level, level.getCurrentDifficultyAt(natural.blockPosition()), net.minecraft.world.entity.EntitySpawnReason.NATURAL, null);
		helper.assertTrue(EndermanMind.of(natural) == null, "a random natural spawn should stay a vanilla enderman");
		natural.discard();
		// Spawners give vanilla mobs for now (owner): endermen and creepers alike.
		Enderman fromSpawner = EntityTypes.ENDERMAN.create(level, net.minecraft.world.entity.EntitySpawnReason.SPAWNER);
		fromSpawner.finalizeSpawn(level, level.getCurrentDifficultyAt(fromSpawner.blockPosition()), net.minecraft.world.entity.EntitySpawnReason.SPAWNER, null);
		helper.assertTrue(EndermanMind.of(fromSpawner) == null, "a spawner enderman should be vanilla");
		fromSpawner.discard();
		net.minecraft.world.entity.monster.Creeper spawnerCreeper = EntityTypes.CREEPER.create(level, net.minecraft.world.entity.EntitySpawnReason.SPAWNER);
		spawnerCreeper.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnerCreeper.blockPosition()), net.minecraft.world.entity.EntitySpawnReason.SPAWNER, null);
		helper.assertTrue(((io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess) spawnerCreeper).brm$isVanilla(),
				"a spawner creeper should be vanilla");
		spawnerCreeper.discard();
		Enderman fromCairn = EntityTypes.ENDERMAN.create(level, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
		((io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanAccess) fromCairn).brm$markCairnSpawn();
		fromCairn.finalizeSpawn(level, level.getCurrentDifficultyAt(fromCairn.blockPosition()), net.minecraft.world.entity.EntitySpawnReason.NATURAL, null);
		helper.assertTrue(EndermanMind.of(fromCairn) != null, "a cairn spawn should be a caretaker");
		fromCairn.discard();

		CairnSite site = CairnSites.addSite(level, helper.absolutePos(new BlockPos(12, 1, 8)), 99L);
		List<Enderman> spawned = new ArrayList<>();
		// Endermen left by earlier tests nearby would count toward this site's cap.
		EndermanSpawning.endermenAt(level, site).forEach(Enderman::discard);
		try {
			for (int i = 0; i < 40 && spawned.size() < EndermanSpawning.cap(false, site.growth(level)) + 1; i++) {
				Enderman e = EndermanSpawning.trySpawnAt(level, site, true, 4.0, 7.0);
				if (e != null) {
					spawned.add(e);
				}
			}
			helper.assertTrue(spawned.size() == EndermanSpawning.cap(false, site.growth(level))
					|| spawned.size() == EndermanSpawning.cap(false, site.growth(level)) + 1 && spawned.get(spawned.size() - 1).getCarriedBlock() != null, "an unfinished site should spawn up to its cap, got " + spawned.size() + " (nearest player " + level.getNearestPlayer(site.origin().getX(), site.origin().getY(), site.origin().getZ(), 40.0, false) + ", light " + level.getMaxLocalRawBrightness(site.origin().east(5)) + ", sky " + level.getSkyDarken() + ")");
			for (Enderman e : spawned) {
				double d = Math.sqrt(e.blockPosition().distSqr(site.origin().atY(e.getBlockY())));
				helper.assertTrue(d >= 3.0 && d <= 8.0, "spawned " + d + " blocks out, at " + e.blockPosition().subtract(site.origin()).toShortString() + " from the site");
			}
			// Jobs for newcomers: some carry one of the unfinished cairn's missing blocks (going in now when it can).
			int builders = 0;
			for (int i = 0; i < 20; i++) {
				Enderman e = EntityTypes.ENDERMAN.create(level, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
				e.snapTo(Vec3.atBottomCenterOf(site.origin().offset(5, 0, 0)));
				EndermanSpawning.giveJob(level, e, site, false, level.getRandom());
				EndermanMind mind = EndermanMind.of(e);
				if (e.getCarriedBlock() != null && site.wants(level, e.getCarriedBlock().getBlock())
						&& (mind.is(EndermanMind.State.IDLE) || mind.is(EndermanMind.State.DELIVER) && site.at(mind.target()) == e.getCarriedBlock())) {
					builders++;
				}
				e.discard();
			}
			helper.assertTrue(builders > 0, "no newcomer of 20 came as a builder");
			// Builders split the work: each newcomer brings the lowest missing block nobody there carries yet.
			List<Enderman> carriers = new ArrayList<>();
			List<BlockPos> claimed = new ArrayList<>();
			for (int i = 0; i < 3; i++) {
				BlockPos next = site.nextUnclaimed(level, carriers);
				helper.assertTrue(next != null && !claimed.contains(next), "newcomer " + i + " should bring a block nobody carries, got " + next + " after " + claimed);
				Enderman carrier = EntityTypes.ENDERMAN.create(level, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
				carrier.setCarriedBlock(site.at(next));
				carriers.add(carrier);
				claimed.add(next);
			}
			carriers.forEach(Enderman::discard);
		} finally {
			spawned.forEach(e -> e.discard());
			CairnSites.removeSite(level, site);
		}
		helper.succeed();
	}

	/** E2: a ward over a site stops it spawning and keeps endermen's judgement out. */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_ward", structure = FIELD, maxTicks = 20)
	public void wardStopsSpawningAndWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = CairnSites.addSite(level, helper.absolutePos(new BlockPos(12, 1, 8)), 5L);
		Object key = new Object();
		try {
			BlockPos block = site.order().getFirst();
			helper.assertTrue(TargetWorld.target(level, block) != null, "unwarded, the cairn has a target");
			EndermanWards.put(level, key, new AABB(site.origin()).inflate(20.0), 400);
			helper.assertTrue(TargetWorld.target(level, block) == null, "warded, endermen judge nothing");
			for (int i = 0; i < 10; i++) {
				helper.assertTrue(EndermanSpawning.trySpawnAt(level, site, true) == null, "a warded site spawns nothing");
			}
			EndermanWards.remove(level, key);
			helper.assertTrue(TargetWorld.target(level, block) != null, "released, the target is back");
		} finally {
			EndermanWards.remove(level, key);
			CairnSites.removeSite(level, site);
		}
		helper.succeed();
	}

	/** A caretaker carrying a block still despawns (vanilla keeps carriers forever): what it couldn't place vanishes. */
	@GameTest(maxTicks = 20)
	public void carryingCaretakerStillDespawns(GameTestHelper helper) {
		Enderman enderman = enderman(helper, 12.5, 8.5, false);
		enderman.setCarriedBlock(Blocks.PURPUR_BLOCK.defaultBlockState());
		helper.assertFalse(enderman.requiresCustomPersistence(), "a carrying caretaker should still be allowed to despawn");
		enderman.discard();
		helper.succeed();
	}
}
