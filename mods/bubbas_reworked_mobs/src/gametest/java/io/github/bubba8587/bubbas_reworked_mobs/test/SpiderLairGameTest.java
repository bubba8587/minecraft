package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.spider.GiantSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.LairPiece;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderCommand;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderLairs;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTerritories;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpunWeb;
import io.github.bubba8587.shared.test.TestWalls;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Giant spider lairs (specs/spiders/lairs.md). Milestone; the wake test is core (through ReworkedMobsCoreGameTest). */
public class SpiderLairGameTest {
	/** A 48 x 48 field: a lair's box reaches LAIR_REACH (22) out from its centre. */
	static final String FIELD = "bubbas_reworked_mobs-test:camp_field";
	private static final BlockPos CENTRE = new BlockPos(24, 8, 24);
	private static final int TOP = 48;

	private static LairPiece lair(GameTestHelper helper, LairPiece.Wood wood, long seed) {
		ServerLevel level = helper.getLevel();
		SpiderLairs.forgetIn(level, TestWalls.area(helper));
		return TestWalls.inside(helper, SpiderCommand.build(level, helper.absolutePos(CENTRE), wood, seed));
	}

	private static SpiderLairs.Lair registered(GameTestHelper helper, LairPiece piece) {
		SpiderLairs.Lair lair = SpiderLairs.get(helper.getLevel(), ChunkPos.containing(piece.centre()).pack());
		helper.assertTrue(lair != null, "the lair isn't registered");
		return lair;
	}

	private static List<SpunWeb> webs(GameTestHelper helper) {
		BoundingBox a = TestWalls.area(helper);
		return helper.getLevel().getEntitiesOfClass(SpunWeb.class, new AABB(a.minX(), a.minY() - 8, a.minZ(), a.maxX() + 1, a.minY() + TOP, a.maxZ() + 1));
	}

	private static List<GiantSpider> giants(GameTestHelper helper) {
		BoundingBox a = TestWalls.area(helper);
		return helper.getLevel().getEntitiesOfClass(GiantSpider.class, new AABB(a.minX(), a.minY() - 8, a.minZ(), a.maxX() + 1, a.minY() + TOP, a.maxZ() + 1),
				Entity::isAlive);
	}

	/**
	 * A lair is a ring of its own big trees under one canopy, thick with cobwebs; woken by a player, its webs are strung
	 * (one per gap between trees and more over the glade), prey hangs cocooned, and a giant comes out to hold it as its
	 * territory, staying put.
	 */
	public void lairWakesWithWebsAndItsGiant(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		LairPiece piece = lair(helper, LairPiece.Wood.JUNGLE, 11L);
		BoundingBox box = piece.getBoundingBox();
		int high = piece.roof() - 6;
		int logs = 0;
		int cobwebs = 0;
		int highWebs = 0;
		int leaves = 0;
		for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			BlockState st = level.getBlockState(p);
			logs += st.is(Blocks.JUNGLE_LOG) ? 1 : 0;
			boolean web = st.is(Blocks.COBWEB);
			cobwebs += web ? 1 : 0;
			highWebs += web && p.getY() >= high ? 1 : 0;
			leaves += st.is(Blocks.JUNGLE_LEAVES) ? 1 : 0;
		}
		helper.assertTrue(piece.trees().size() >= 6, "only " + piece.trees().size() + " trees");
		for (LairPiece.Tree t : piece.trees()) {
			int top = t.y();
			while (level.getBlockState(new BlockPos(t.x(), top + 1, t.z())).is(Blocks.JUNGLE_LOG)) {
				top++;
			}
			helper.assertTrue(top - piece.centre().getY() >= io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTuning.LAIR_TREE_MIN_HEIGHT - 1,
					"a tree at " + t.x() + " " + t.z() + " is only " + (top - t.y()) + " tall");
		}
		helper.assertTrue(logs >= piece.trees().size() * 4 * 20, "only " + logs + " jungle logs");
		helper.assertTrue(leaves >= 300, "only " + leaves + " jungle leaves (vanilla's giant trees' crowns)");
		helper.assertTrue(cobwebs >= 400, "only " + cobwebs + " cobwebs");
		helper.assertTrue(highWebs >= 250, "only " + highWebs + " cobwebs up in the web roof (from " + (high - piece.centre().getY()) + " up)");

		SpiderLairs.Lair lair = registered(helper, piece);
		helper.assertTrue(SpiderLairs.wake(level, lair), "waking changed nothing");
		helper.assertTrue(lair.woken(), "not woken");
		helper.assertTrue(lair.webs().size() >= piece.trees().size() + 1, "only " + lair.webs().size() + " webs strung");
		helper.assertTrue(webs(helper).size() == lair.webs().size(), webs(helper).size() + " webs in the field, the lair has " + lair.webs().size());
		List<GiantSpider> giants = giants(helper);
		helper.assertValueEqual(giants.size(), 1, "giants");
		GiantSpider giant = giants.getFirst();
		helper.assertTrue(giant.getUUID().equals(lair.giant()), "the giant isn't the lair's");
		helper.assertTrue(giant.isPersistenceRequired(), "the lair's giant would despawn");
		helper.assertTrue(SpiderLairs.isLairGiant(giant), "untagged");
		SpiderTerritories.Territory t = SpiderTerritories.of(level, giant.getUUID());
		helper.assertTrue(t != null && t.webs().size() == lair.webs().size(), "the giant doesn't hold the lair's webs as its territory");
		for (LairPiece.Tree tree : piece.trees()) {
			helper.assertTrue(t.contains(new BlockPos(tree.x(), tree.y(), tree.z())) && t.contains(new BlockPos(tree.x() + 1, tree.y(), tree.z() + 1)),
					"the giant's territory leaves out its tree at " + tree.x() + " " + tree.z());
		}
		helper.assertFalse(SpiderLairs.wake(level, lair), "a second wake did something");
		helper.assertValueEqual(giants(helper).size(), 1, "giants after a second wake");
		SpiderLairs.forgetIn(level, TestWalls.area(helper));
		helper.succeed();
	}

	/** Tearing down every web clears the lair for good: the clear cue, Spring Cleaning for those near, no more giants. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void tearingDownEveryWebClearsTheLair(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		LairPiece piece = lair(helper, LairPiece.Wood.SPRUCE, 23L);
		SpiderLairs.Lair lair = registered(helper, piece);
		SpiderLairs.wake(level, lair);
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 at = Vec3.atBottomCenterOf(piece.centre().above());
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		AdvancementHolder clear = level.getServer().getAdvancements().get(BubbasReworkedMobs.id("wild/clear_lair"));
		helper.assertTrue(clear != null, "wild/clear_lair missing");
		List<SpunWeb> standing = webs(helper);
		standing.getFirst().discard();
		SpiderLairs.recheck(level, lair);
		helper.assertFalse(lair.cleared(), "cleared with webs standing");
		helper.assertFalse(player.getAdvancements().getOrStartProgress(clear).isDone(), "Spring Cleaning with webs standing");
		for (SpunWeb web : standing) {
			web.discard();
		}
		SpiderLairs.recheck(level, lair);
		helper.assertTrue(lair.cleared(), "not cleared with every web down");
		helper.assertTrue(player.getAdvancements().getOrStartProgress(clear).isDone(), "no Spring Cleaning");
		giants(helper).forEach(Entity::discard);
		helper.assertFalse(SpiderLairs.resetCheck(level, lair, true), "a cleared lair got a new giant due");
		helper.assertFalse(SpiderLairs.wake(level, lair), "a cleared lair woke");
		helper.assertTrue(giants(helper).isEmpty(), "a giant in a cleared lair");
		TestPlayers.remove(helper, player);
		SpiderLairs.forgetIn(level, TestWalls.area(helper));
		helper.succeed();
	}

	/** Killing the giant with a web still up isn't the end: while everyone's away a new one comes, out the next time someone's near; survives a reload. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 40)
	public void aStandingWebBringsANewGiant(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		LairPiece piece = lair(helper, LairPiece.Wood.JUNGLE, 37L);
		SpiderLairs.Lair lair = registered(helper, piece);
		SpiderLairs.wake(level, lair);
		GiantSpider first = giants(helper).getFirst();
		first.kill(level);
		helper.runAfterDelay(25, () -> {
			helper.assertTrue(first.isRemoved() && lair.giant() == null, "the lair still counts its dead giant");
			helper.assertFalse(SpiderLairs.wake(level, lair), "a new giant came straight back");
			helper.assertTrue(SpiderLairs.resetCheck(level, lair, true), "no new giant due with webs standing");
			SpiderLairs.reloadFromSaved(level);
			SpiderLairs.Lair reloaded = registered(helper, piece);
			helper.assertTrue(SpiderLairs.wake(level, reloaded), "the due giant didn't come out after a reload");
			List<GiantSpider> giants = giants(helper);
			helper.assertValueEqual(giants.size(), 1, "giants");
			helper.assertTrue(!giants.getFirst().getUUID().equals(first.getUUID()) && giants.getFirst().getUUID().equals(reloaded.giant()), "not a new giant");
			SpiderLairs.forgetIn(level, TestWalls.area(helper));
			helper.succeed();
		});
	}

	/** Every giant tree stands, forced, even on ground heaped up under its footing and with a boulder in its trunk's way; no web hangs off a missing tree. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void everyGiantTreeStandsOnRoughGround(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		resetField(helper);
		BlockPos at = helper.absolutePos(CENTRE);
		int ground = at.getY() - 1;
		BlockPos centre = new BlockPos(at.getX(), ground, at.getZ());
		long seed = 77L;
		var trees = LairPiece.plan(seed, centre, (x, z) -> ground);
		for (int i = 0; i < trees.size(); i++) {
			LairPiece.Tree t = trees.get(i);
			for (int dx = -1; dx <= 2; dx++) {
				for (int dz = -1; dz <= 2; dz++) {
					int heap = (i + dx + dz) % 3;
					for (int y = 1; y <= heap; y++) {
						level.setBlock(new BlockPos(t.x() + dx, ground + y, t.z() + dz), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
			level.setBlock(new BlockPos(t.x(), ground + 6, t.z() + 1), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		LairPiece piece = new LairPiece(seed, centre, LairPiece.Wood.JUNGLE, trees, List.of(), 0);
		TestWalls.assertInside(helper, piece.getBoundingBox(), "a lair");
		io.github.bubba8587.bubbas_reworked_mobs.worldgen.ClippedBuild.buildNow(level, piece, centre);
		for (LairPiece.Tree t : trees) {
			int logs = 0;
			for (int y = ground; y <= ground + 40; y++) {
				logs += level.getBlockState(new BlockPos(t.x(), y, t.z())).is(Blocks.JUNGLE_LOG) ? 1 : 0;
			}
			helper.assertTrue(logs >= io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTuning.LAIR_TREE_MIN_HEIGHT - 3,
					"the giant at " + t.x() + " " + t.z() + " has only " + logs + " logs");
		}
		resetField(helper);
		helper.succeed();
	}

	/** A lair comes out block for block the same whole or built in 16-wide slices, forwards and backwards, edges shifted by 8 (worldgen's chunk order). */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void lairsBuildTheSameInAnyChunkOrder(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(CENTRE);
		List<String> diffs = new ArrayList<>();
		String[] builds = { "whole", "forwards", "backwards", "shifted forwards", "shifted backwards" };
		for (LairPiece.Wood wood : LairPiece.Wood.values()) {
			long seed = 1000L + wood.ordinal();
			Map<BlockPos, BlockState> whole = new HashMap<>();
			for (int build = 0; build < builds.length; build++) {
				resetField(helper);
				int ground = at.getY() - 1;
				var trees = LairPiece.plan(seed, new BlockPos(at.getX(), ground, at.getZ()), (x, z) -> ground);
				var extras = LairPiece.extras(seed, new BlockPos(at.getX(), ground, at.getZ()), (x, z) -> ground);
				LairPiece piece = new LairPiece(seed, new BlockPos(at.getX(), ground, at.getZ()), wood, trees, extras, (int) Math.floorMod(seed >>> 7, trees.size()));
				BoundingBox box = piece.getBoundingBox();
				TestWalls.assertInside(helper, box, "a lair");
				int width = build == 0 ? Integer.MAX_VALUE / 4 : 16;
				int shift = build >= 3 ? 8 : 0;
				int ox = at.getX() + shift;
				int oz = at.getZ() + shift;
				List<BoundingBox> slices = new ArrayList<>();
				for (int x = build == 0 ? box.minX() : ox + Math.floorDiv(box.minX() - ox, width) * width; x <= box.maxX(); x += width) {
					for (int z = build == 0 ? box.minZ() : oz + Math.floorDiv(box.minZ() - oz, width) * width; z <= box.maxZ(); z += width) {
						slices.add(new BoundingBox(x, level.getMinY(), z, Math.min(x + width - 1, box.maxX()), level.getMaxY(), Math.min(z + width - 1, box.maxZ())));
					}
				}
				if (build == 2 || build == 4) {
					java.util.Collections.reverse(slices);
				}
				for (BoundingBox slice : slices) {
					piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), slice,
							new ChunkPos(slice.minX() >> 4, slice.minZ() >> 4), at);
				}
				int n = 0;
				List<String> few = new ArrayList<>();
				for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
					BlockState st = level.getBlockState(p);
					if (build == 0) {
						whole.put(p.immutable(), st);
					} else if (whole.get(p).getBlock() != st.getBlock()) {
						n++;
						if (few.size() < 6) {
							few.add(p.subtract(at).toShortString() + " " + name(whole.get(p).getBlock()) + "->" + name(st.getBlock()));
						}
					}
				}
				if (n > 0) {
					diffs.add(wood + " " + builds[build] + ": " + n + " blocks differ, e.g. " + few);
				}
			}
		}
		resetField(helper);
		helper.assertTrue(diffs.isEmpty(), String.join("; ", diffs));
		helper.succeed();
	}

	private static String name(Block block) {
		return block.getDescriptionId().replaceFirst("^.*[.]", "");
	}

	/** Grass over dirt and stone, air above, up past the tallest crown; no entities but players. */
	private static void resetField(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BoundingBox f = TestWalls.area(helper);
		for (int x = 0; x < f.getXSpan(); x++) {
			for (int z = 0; z < f.getZSpan(); z++) {
				for (int y = 0; y < TOP; y++) {
					BlockState state = y < 5 ? Blocks.STONE.defaultBlockState() : y < 7 ? Blocks.DIRT.defaultBlockState()
							: y == 7 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
					BlockPos pos = helper.absolutePos(new BlockPos(x, y, z));
					if (level.getBlockState(pos) != state) {
						level.setBlock(pos, state, Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(f.minX(), f.minY(), f.minZ(), f.maxX() + 1, f.minY() + TOP, f.maxZ() + 1),
				e -> !(e instanceof Player))) {
			e.discard();
		}
	}

	/**
	 * Giants come only from lairs (no biome spawns them), and lairs stand only in the dense tall forests: jungle,
	 * bamboo jungle and both old-growth taigas.
	 */
	@GameTest(maxTicks = 1)
	public void giantsComeOnlyFromLairsInTallForests(GameTestHelper helper) {
		var access = helper.getLevel().registryAccess();
		var biomes = access.lookupOrThrow(Registries.BIOME);
		for (var entry : biomes.listElements().toList()) {
			var monsters = entry.value().getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY)
					.getMobsInCategory(MobCategory.MONSTER);
			boolean spawns = monsters != null && monsters.unwrap().stream().anyMatch(w -> w.value().type() == Spiders.GIANT_SPIDER);
			helper.assertFalse(spawns, "giants spawn naturally in " + entry.key().identifier());
		}
		var lairBiomes = access.lookupOrThrow(Registries.STRUCTURE).getValueOrThrow(Spiders.LAIR_KEY).biomes();
		for (ResourceKey<Biome> key : List.of(Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA)) {
			helper.assertTrue(lairBiomes.contains(biomes.getOrThrow(key)), "no lairs in " + key.identifier());
		}
		for (ResourceKey<Biome> key : List.of(Biomes.SPARSE_JUNGLE, Biomes.PLAINS, Biomes.FOREST, Biomes.TAIGA, Biomes.DARK_FOREST, Biomes.BIRCH_FOREST,
				Biomes.SWAMP, Biomes.SNOWY_TAIGA)) {
			helper.assertFalse(lairBiomes.contains(biomes.getOrThrow(key)), "lairs in " + key.identifier());
		}
		helper.succeed();
	}
}
