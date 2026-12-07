// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.registry.ModBlocks;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import io.github.bubba8587.bubbas_wanderings.site.RuneLink;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.SitePlacer;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Sites: each kind pays once when solved, can be retried, never pays twice; worldgen finds and builds each kind. */
public class SitesGameTest {
	static final String FIELD = "bubbas_wanderings-test:field";
	private static final BlockPos MID = new BlockPos(10, 2, 10);

	static {
		TestCleanup.onAreaWipe(Sites::forgetIn);
	}

	/** A bench laid across a chunk border, its site recorded on the first pot's chunk: matching the pot in the next chunk pays. */
	public void benchAcrossAChunkBorderPays(GameTestHelper helper) {
		helper.assertTrue(WanderingsTuning.BENCH_MAX_POTS - 1 <= Site.REACH, "a bench of " + WanderingsTuning.BENCH_MAX_POTS + " pots reaches past Site.REACH");
		int x = 2;
		while ((helper.absolutePos(new BlockPos(x, 0, 0)).getX() & 15) != 0) {
			x++;
		}
		BlockPos first = new BlockPos(x - 1, MID.getY(), MID.getZ());
		BlockPos last = first.east(Site.REACH);
		for (int i = 0; i < Site.REACH; i++) {
			helper.setBlock(first.east(i), Blocks.POTTED_POPPY);
		}
		helper.setBlock(last, Blocks.FLOWER_POT);
		addSite(helper, Site.Kind.FLOWER_POTS, first, last);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		pot(helper, player, last, Items.POPPY);
		check(helper, 1, "matching the pot across the chunk border");
		helper.succeed();
	}

	/** A solved site stays solved through the chunk's real save and load (the world's own chunk format, read back from disk data). */
	public void solvedSiteSurvivesAChunkSaveAndLoad(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		helper.destroyBlock(MID);
		check(helper, 1, "breaking the lone block");
		BlockPos abs = helper.absolutePos(MID);
		var chunk = level.getChunkAt(abs);
		var tag = SerializableChunkData.copyOf(level, chunk).write();
		var loaded = SerializableChunkData.parse(level, level.palettedContainerFactory(), tag)
				.read(level, level.getChunkSource().getPoiManager(), new RegionStorageInfo("test", level.dimension(), "chunk"), chunk.getPos());
		var sites = loaded.getAttachedOrElse(ModAttachments.SITES, List.<Site>of());
		helper.assertTrue(sites.stream().anyMatch(s -> s.pos().equals(abs) && s.solved()), "after a save and load the site is " + sites);
		helper.succeed();
	}

	/** Two sites on one block both pay; a finished test's area forgets its sites, so a later test there starts clean. */
	public void sitesOnOneBlockAllPayAndAreForgotten(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		helper.destroyBlock(MID);
		check(helper, 2, "breaking a block two sites watch");
		BlockPos abs = helper.absolutePos(MID);
		TestCleanup.wipeArea(level, new BoundingBox(abs).inflatedBy(1));
		helper.assertTrue(Sites.at(level, abs).stream().noneMatch(s -> s.pos().equals(abs)), "the wiped area still holds its sites");
		helper.succeed();
	}

	/** A lone block: breaking a neighbour pays nothing, breaking it pays once, a new one in its place pays nothing more. */
	public void loneBlockPaysOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		helper.setBlock(MID.east(), SitePlacer.LONE_BLOCK);
		helper.destroyBlock(MID.east());
		check(helper, 0, "breaking a neighbour");
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.destroyBlock(helper.absolutePos(MID));
		check(helper, 1, "breaking the lone block");
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		helper.destroyBlock(MID);
		check(helper, 1, "breaking it again");
		helper.assertTrue(Sites.at(level, helper.absolutePos(MID)).getFirst().solved(), "the site is marked solved");
		helper.succeed();
	}

	/** The "every site" checklist names every kind, and a solve credits the players around it. */
	public void solvesCountTowardTheChecklist(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		net.minecraft.advancements.AdvancementHolder every = level.getServer().getAdvancements().get(io.github.bubba8587.bubbas_wanderings.BubbasWanderings.id("every_site"));
		helper.assertTrue(every != null, "the every_site advancement is loaded");
		for (Site.Kind kind : Site.Kind.values()) {
			helper.assertTrue(every.value().criteria().containsKey(kind.getSerializedName()), "the checklist has " + kind.getSerializedName());
		}
		helper.assertTrue(every.value().criteria().size() == Site.Kind.values().length, "the checklist has nothing but site kinds");
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(MID.east(3))));
		player.gameMode.destroyBlock(helper.absolutePos(MID));
		helper.assertTrue(player.getAdvancements().getOrStartProgress(every).getCriterion("lone_block").isDone(), "the lone block counts for the player who broke it");
		helper.assertFalse(player.getAdvancements().getOrStartProgress(every).getCriterion("dig").isDone(), "other kinds don't");
		helper.succeed();
	}

	/** A dig X: digging an arm pays nothing and can be put back with any block; digging the centre pays once. */
	public void digCentrePaysOnce(GameTestHelper helper) {
		BlockPos centre = MID.below();
		for (BlockPos cell : SitePlacer.xCells(helper.absolutePos(centre))) {
			helper.getLevel().setBlockAndUpdate(cell, Blocks.COARSE_DIRT.defaultBlockState());
		}
		addSite(helper, Site.Kind.DIG, centre);
		BlockPos arm = centre.offset(1, 0, 1);
		helper.destroyBlock(arm);
		check(helper, 0, "digging an arm");
		helper.setBlock(arm, Blocks.DIRT);
		check(helper, 0, "filling the arm with dirt");
		helper.destroyBlock(centre);
		check(helper, 1, "digging the centre");
		helper.setBlock(centre, Blocks.COARSE_DIRT);
		helper.destroyBlock(centre);
		check(helper, 1, "digging the centre again");
		helper.succeed();
	}

	/** A cold campfire: breaking it or placing a cold one pays nothing; lighting any campfire there pays once. */
	public void campfirePaysOnceWhenLit(GameTestHelper helper) {
		helper.setBlock(MID, cold(Blocks.CAMPFIRE));
		addSite(helper, Site.Kind.CAMPFIRE, MID);
		helper.destroyBlock(MID);
		check(helper, 0, "breaking the cold campfire");
		helper.setBlock(MID, cold(Blocks.SOUL_CAMPFIRE));
		check(helper, 0, "placing a cold soul campfire");
		light(helper);
		helper.assertBlockProperty(MID, CampfireBlock.LIT, true);
		check(helper, 1, "lighting it with flint and steel");
		helper.setBlock(MID, cold(Blocks.SOUL_CAMPFIRE));
		light(helper);
		check(helper, 1, "lighting it again");
		helper.succeed();
	}

	/** Worldgen on a little hill: a lone block on top, and a campfire on a second hill. */
	public void surfacePlacesOnHilltops(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(1);
		BlockPos flat = helper.absolutePos(MID);
		helper.assertTrue(SitePlacer.surface(level, random, Site.Kind.CAMPFIRE, flat.getX(), flat.getZ()) == null, "no campfire on flat ground");
		hill(helper, 5, 5);
		hill(helper, 14, 14);
		BlockPos a = helper.absolutePos(new BlockPos(5, 0, 5));
		BlockPos b = helper.absolutePos(new BlockPos(14, 0, 14));
		Site lone = SitePlacer.surface(level, random, Site.Kind.LONE_BLOCK, a.getX(), a.getZ());
		helper.assertTrue(lone != null, "a lone block on the hilltop");
		var loneBlock = level.getBlockState(lone.pos()).getBlock();
		helper.assertTrue(SitePlacer.LONE_BLOCKS.contains(loneBlock), "the lone block on a grassy hill is mossy cobblestone or sandstone, got " + loneBlock);
		Site fire = SitePlacer.surface(level, random, Site.Kind.CAMPFIRE, b.getX(), b.getZ());
		helper.assertTrue(fire != null, "a campfire on the hilltop");
		helper.assertTrue(level.getBlockState(fire.pos()).is(Blocks.CAMPFIRE) && !level.getBlockState(fire.pos()).getValue(CampfireBlock.LIT), "a cold campfire");
		helper.assertTrue(Sites.at(level, lone.pos()).contains(lone), "the lone block's site is recorded");
		helper.succeed();
	}

	/** Worldgen on flat grass: an X of 9 pattern blocks with its centre recorded. */
	public void surfacePlacesDigOnFlatGround(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos c = helper.absolutePos(MID);
		Site site = SitePlacer.surface(level, RandomSource.create(2), Site.Kind.DIG, c.getX(), c.getZ());
		helper.assertTrue(site != null, "an X on flat grass");
		helper.assertTrue(site.pos().equals(c.below()), "the centre is the ground under the column");
		var pattern = level.getBlockState(site.pos()).getBlock();
		helper.assertTrue(pattern != Blocks.GRASS_BLOCK, "the centre is a pattern block");
		for (BlockPos cell : SitePlacer.xCells(site.pos())) {
			helper.assertTrue(level.getBlockState(cell).is(pattern), "every cell of the X is " + pattern);
		}
		helper.succeed();
	}

	/** A fairy ring: standing beside the middle pays nothing; standing in it pays once; coming back pays nothing more. */
	public void ringPaysOnceWhenStoodIn(GameTestHelper helper, Site.Kind kind, Block plant) {
		for (int[] o : SitePlacer.ring(WanderingsTuning.FAIRY_RING_RADIUS)) {
			helper.setBlock(MID.offset(o[0], 0, o[1]), plant);
		}
		addSite(helper, kind, MID);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		stand(helper, player, MID.east());
		check(helper, 0, "standing beside the middle");
		stand(helper, player, MID);
		check(helper, 1, "standing in the middle");
		stand(helper, player, MID.north());
		stand(helper, player, MID);
		check(helper, 1, "standing in the middle again");
		helper.succeed();
	}

	/** A standing stone: a column with dirt in it pays nothing; swapping the dirt for stone pays once; rebuilding it again pays nothing. */
	public void standingStonePaysOnce(GameTestHelper helper) {
		BlockPos base = MID;
		int height = WanderingsTuning.STONE_MAX_HEIGHT;
		BlockPos top = base.above(height - 1);
		addSite(helper, Site.Kind.STANDING_STONES, top, base);
		helper.setBlock(base, Blocks.COBBLESTONE);
		helper.setBlock(base.above(), Blocks.DIRT);
		helper.setBlock(top, Blocks.STONE);
		check(helper, 0, "a column with dirt in it");
		helper.destroyBlock(base.above());
		check(helper, 0, "taking the dirt out");
		helper.setBlock(base.above(), Blocks.MOSSY_COBBLESTONE);
		check(helper, 1, "a column of stone to the ring's height");
		helper.destroyBlock(top);
		helper.setBlock(top, Blocks.STONE);
		check(helper, 1, "rebuilding it again");
		helper.succeed();
	}

	/** A trilithon: dirt between the tops pays nothing; a stone slab there pays once; doing it again pays nothing. */
	public void trilithonPaysOnce(GameTestHelper helper) {
		int height = WanderingsTuning.TRILITHON_HEIGHT;
		for (int i = 0; i < height; i++) {
			helper.setBlock(MID.west().above(i), Blocks.STONE);
			helper.setBlock(MID.east().above(i), Blocks.STONE);
		}
		BlockPos between = MID.above(height - 1);
		addSite(helper, Site.Kind.TRILITHON, MID.above(height), between);
		helper.setBlock(between, Blocks.DIRT);
		check(helper, 0, "dirt between the tops");
		helper.destroyBlock(between);
		helper.setBlock(between, Blocks.STONE_SLAB);
		check(helper, 1, "a stone slab between the tops");
		helper.destroyBlock(between);
		helper.setBlock(MID.above(height), Blocks.COBBLESTONE);
		check(helper, 1, "a block on top again");
		helper.succeed();
	}

	/** Twin boulders: a wrong block in the gap pays nothing; the twin's block pays once; again pays nothing. */
	public void twinBouldersPayOnce(GameTestHelper helper) {
		BlockPos twin = MID.west(3);
		helper.setBlock(twin, Blocks.MOSSY_COBBLESTONE);
		addSite(helper, Site.Kind.TWIN_BOULDERS, MID, twin);
		helper.setBlock(MID, Blocks.COBBLESTONE);
		check(helper, 0, "cobblestone where the twin has mossy cobblestone");
		helper.destroyBlock(MID);
		helper.setBlock(MID, Blocks.MOSSY_COBBLESTONE);
		check(helper, 1, "the matching block");
		helper.destroyBlock(MID);
		helper.setBlock(MID, Blocks.MOSSY_COBBLESTONE);
		check(helper, 1, "matching it again");
		helper.succeed();
	}

	/** Worldgen on flat grass: a ring of standing stones, a trilithon, twin boulders and a flower ring, each whole but for its puzzle. */
	public void surfacePlacesStonesAndRings(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(3);
		BlockPos ring = helper.absolutePos(new BlockPos(13, 2, 13));
		Site stones = SitePlacer.surface(level, random, Site.Kind.STANDING_STONES, ring.getX(), ring.getZ());
		helper.assertTrue(stones != null, "standing stones on flat grass");
		helper.assertTrue(level.getBlockState(stones.ref()).isAir() && !stones.solvedIn(level), "the fallen pillar's gap is open");
		BlockPos tri = helper.absolutePos(new BlockPos(4, 2, 4));
		Site trilithon = SitePlacer.surface(level, random, Site.Kind.TRILITHON, tri.getX(), tri.getZ());
		helper.assertTrue(trilithon != null && !trilithon.solvedIn(level), "a trilithon with its lintel down");
		BlockPos rocks = helper.absolutePos(new BlockPos(4, 2, 14));
		Site boulders = SitePlacer.surface(level, random, Site.Kind.TWIN_BOULDERS, rocks.getX(), rocks.getZ());
		helper.assertTrue(boulders != null && !boulders.solvedIn(level), "twin boulders, one missing a block");
		helper.assertTrue(level.getBlockState(boulders.pos()).canBeReplaced() && !level.getBlockState(boulders.ref()).canBeReplaced(), "the gap's twin block is there");
		BlockPos flowers = helper.absolutePos(new BlockPos(15, 2, 4));
		biome(helper, "minecraft:desert");
		helper.assertTrue(SitePlacer.surface(level, random, Site.Kind.FLOWER_RING, flowers.getX(), flowers.getZ()) == null, "no flower ring in a desert");
		biome(helper, "minecraft:plains");
		Site meadow = SitePlacer.surface(level, random, Site.Kind.FLOWER_RING, flowers.getX(), flowers.getZ());
		helper.assertTrue(meadow != null, "a flower ring in the plains");
		var flower = level.getBlockState(meadow.pos().offset(WanderingsTuning.FAIRY_RING_RADIUS, 0, 0)).getBlock();
		for (int[] o : SitePlacer.ring(WanderingsTuning.FAIRY_RING_RADIUS)) {
			helper.assertTrue(level.getBlockState(meadow.pos().offset(o[0], 0, o[1])).is(flower), "every flower in the ring is " + flower);
		}
		helper.succeed();
	}

	/** Block of Wanderite: 9 Wanderite craft a block and a block crafts back to 9; mined like the emerald block; a beacon base. */
	public void wanderiteBlockLikeEmerald(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var recipes = level.getServer().getRecipeManager();
		ItemStack gem = new ItemStack(ModItems.WANDERITE);
		var nine = CraftingInput.of(3, 3, java.util.Collections.nCopies(9, gem));
		ItemStack block = recipes.getRecipeFor(RecipeType.CRAFTING, nine, level).map(r -> r.value().assemble(nine)).orElse(ItemStack.EMPTY);
		helper.assertTrue(block.is(ModItems.WANDERITE_BLOCK) && block.getCount() == 1, "9 Wanderite make a Block of Wanderite, got " + block);
		var one = CraftingInput.of(1, 1, java.util.List.of(block));
		ItemStack back = recipes.getRecipeFor(RecipeType.CRAFTING, one, level).map(r -> r.value().assemble(one)).orElse(ItemStack.EMPTY);
		helper.assertTrue(back.is(ModItems.WANDERITE) && back.getCount() == 9, "a block makes 9 Wanderite, got " + back);
		var state = ModBlocks.WANDERITE_BLOCK.defaultBlockState();
		var emerald = Blocks.EMERALD_BLOCK.defaultBlockState();
		for (var tag : java.util.List.of(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.BEACON_BASE_BLOCKS, BlockTags.BLOCKS_MOTION_NO_LEAVES)) {
			helper.assertTrue(state.is(tag) && emerald.is(tag), "in " + tag.location() + " like the emerald block");
		}
		helper.assertTrue(state.getDestroySpeed(level, BlockPos.ZERO) == emerald.getDestroySpeed(level, BlockPos.ZERO)
				&& ModBlocks.WANDERITE_BLOCK.getExplosionResistance() == Blocks.EMERALD_BLOCK.getExplosionResistance(), "as hard as the emerald block");
		helper.setBlock(MID, ModBlocks.WANDERITE_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.assertTrue(Block.getDrops(helper.getBlockState(MID), level, helper.absolutePos(MID), null, player, new ItemStack(Items.IRON_PICKAXE))
				.stream().anyMatch(s -> s.is(ModItems.WANDERITE_BLOCK)), "drops itself");
		helper.succeed();
	}

	/** Sets the whole test area's biome, as /fillbiome does. */
	private static void biome(GameTestHelper helper, String biome) {
		var server = helper.getLevel().getServer();
		BlockPos a = helper.absolutePos(BlockPos.ZERO);
		BlockPos b = helper.absolutePos(new BlockPos(19, 9, 19));
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), String.format(Locale.ROOT,
				"fillbiome %d %d %d %d %d %d %s", Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), b.getY(), Math.max(a.getZ(), b.getZ()), biome));
	}

	/** Puts the player's feet in this block and runs a second of its ticks, so vanilla's location check runs. */
	private static void stand(GameTestHelper helper, ServerPlayer player, BlockPos rel) {
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(rel));
		player.snapTo(at.x, at.y, at.z);
		for (int i = 0; i < 20; i++) {
			player.doTick();
			player.snapTo(at.x, at.y, at.z);
		}
	}

	private static void hill(GameTestHelper helper, int x, int z) {
		BlockPos.betweenClosed(x - 1, 2, z - 1, x + 1, 5, z + 1).forEach(p -> helper.setBlock(p, Blocks.STONE));
	}

	private static net.minecraft.world.level.block.state.BlockState cold(net.minecraft.world.level.block.Block block) {
		return block.defaultBlockState().setValue(CampfireBlock.LIT, false);
	}

	private static void light(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
		player.setItemInHand(InteractionHand.MAIN_HAND, flint);
		BlockPos abs = helper.absolutePos(MID);
		flint.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
	}

	private static void addSite(GameTestHelper helper, Site.Kind kind, BlockPos rel) {
		addSite(helper, kind, rel, rel);
	}

	private static void addSite(GameTestHelper helper, Site.Kind kind, BlockPos rel, BlockPos ref) {
		BlockPos abs = helper.absolutePos(rel);
		Sites.add(helper.getLevel().getChunkAt(abs), new Site(kind, abs, helper.absolutePos(ref)));
	}

	private static void check(GameTestHelper helper, int expected, String what) {
		int n = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), e -> e.getItem().is(ModItems.WANDERITE))
				.stream().mapToInt(e -> e.getItem().getCount()).sum();
		helper.assertTrue(n == expected, "after " + what + ": " + n + " Wanderite, expected " + expected);
	}

	/** A lily pad dive: a short drop into the middle, or a long one beside it, pays nothing; a long drop into the middle pays once, and again nothing more. */
	public void lilyDivePaysOnce(GameTestHelper helper) {
		BlockPos middle = MID.below();
		BlockPos.betweenClosed(middle.offset(-4, 0, -4), middle.offset(4, 0, 4)).forEach(p -> helper.setBlock(p, Blocks.WATER));
		addSite(helper, Site.Kind.LILY_DIVE, middle);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		dive(helper, player, middle, 1.0);
		check(helper, 0, "dropping a block into the middle");
		dive(helper, player, middle.east(3), 5.0);
		check(helper, 0, "diving outside the ring");
		dive(helper, player, middle.north(), 5.0);
		check(helper, 1, "diving into the middle");
		dive(helper, player, middle, 5.0);
		check(helper, 1, "diving in again");
		helper.succeed();
	}

	/** Stepping stones: dirt or the wrong stone in the gap pays nothing; the line's own stone pays once; again pays nothing. */
	public void steppingStonesPayOnce(GameTestHelper helper) {
		BlockPos stone = MID.west(2);
		helper.setBlock(stone, Blocks.MOSSY_COBBLESTONE);
		addSite(helper, Site.Kind.STEPPING_STONES, MID, stone);
		helper.setBlock(MID, Blocks.DIRT);
		check(helper, 0, "dirt in the gap");
		helper.setBlock(MID, Blocks.COBBLESTONE);
		check(helper, 0, "cobblestone where the line is mossy cobblestone");
		helper.setBlock(MID, Blocks.WATER);
		helper.setBlock(MID, Blocks.MOSSY_COBBLESTONE);
		check(helper, 1, "the line's own stone");
		helper.destroyBlock(MID);
		helper.setBlock(MID, Blocks.MOSSY_COBBLESTONE);
		check(helper, 1, "putting it back again");
		helper.succeed();
	}

	/** Flower pots: a different plant or an empty pot pays nothing; matching every pot pays once; again pays nothing. */
	public void flowerPotsPayOnce(GameTestHelper helper) {
		helper.setBlock(MID.west(), Blocks.POTTED_POPPY);
		helper.setBlock(MID, Blocks.POTTED_POPPY);
		helper.setBlock(MID.east(), Blocks.FLOWER_POT);
		addSite(helper, Site.Kind.FLOWER_POTS, MID.west(), MID.east());
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		pot(helper, player, MID.east(), Items.DANDELION);
		helper.assertBlockPresent(Blocks.POTTED_DANDELION, MID.east());
		check(helper, 0, "a dandelion among poppies");
		pot(helper, player, MID.east(), Items.AIR);
		helper.assertBlockPresent(Blocks.FLOWER_POT, MID.east());
		check(helper, 0, "taking the dandelion out");
		pot(helper, player, MID.east(), Items.POPPY);
		check(helper, 1, "a poppy in every pot");
		pot(helper, player, MID.east(), Items.AIR);
		pot(helper, player, MID.east(), Items.POPPY);
		check(helper, 1, "matching them again");
		helper.succeed();
	}

	/** Complete the pattern: another block in the gap pays nothing; the shape's block pays once; again pays nothing. */
	public void patternPaysOnce(GameTestHelper helper) {
		BlockPos cell = MID.below();
		helper.setBlock(cell.west(2), Blocks.COARSE_DIRT);
		helper.setBlock(cell.east(2), Blocks.COARSE_DIRT);
		helper.setBlock(cell, Blocks.GRASS_BLOCK);
		addSite(helper, Site.Kind.PATTERN, cell, cell.west(2));
		helper.setBlock(cell, Blocks.GRAVEL);
		check(helper, 0, "gravel where the dots want coarse dirt");
		helper.destroyBlock(cell);
		helper.setBlock(cell, Blocks.COARSE_DIRT);
		check(helper, 1, "coarse dirt in the gap");
		helper.destroyBlock(cell);
		helper.setBlock(cell, Blocks.COARSE_DIRT);
		check(helper, 1, "coarse dirt again");
		helper.succeed();
	}

	/** Cave campfires in a room: worldgen puts a cold campfire on a roomy cave floor far from any cave mouth. */
	public void campfireInCaveRoom(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		caveRoom(helper);
		BlockPos c = helper.absolutePos(new BlockPos(10, 2, 10));
		Site fire = SitePlacer.cave(level, RandomSource.create(4), Site.Kind.CAMPFIRE, c.getX(), c.getZ());
		helper.assertTrue(fire != null && fire.pos().equals(c), "a campfire on the room's floor, got " + fire);
		helper.assertTrue(level.getBlockState(c).is(Blocks.CAMPFIRE) && !level.getBlockState(c).getValue(CampfireBlock.LIT), "a cold campfire");
		helper.succeed();
	}

	/** A rune pattern (with Totems & Artifacts): wrong runes carved with the Chisel pay nothing, nor does clearing with None; the right one pays once, the runes glow, then vanish. */
	public void runePatternPaysOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		caveRoom(helper);
		BlockPos c = helper.absolutePos(new BlockPos(3, 2, 10));
		Site site = SitePlacer.cave(level, RandomSource.create(5), Site.Kind.RUNE_PATTERN, c.getX(), c.getZ());
		helper.assertTrue(site != null, "a rune pattern on the room's west wall");
		Direction face = site.face();
		helper.assertTrue(face == Direction.EAST, "the runes face into the room, got " + face);
		var runes = RuneLink.get();
		int want = runes.at(level, site.ref(), face);
		helper.assertTrue(want >= 0 && runes.at(level, site.pos(), face) < 0, "the ref cell has a rune and the blank none");
		ItemStack chisel = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(RuneLink.TOTEMS, "chisel")));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, chisel);
		// The same rune on another face of the ref cell and the blank (the top, which the old lookup read first) is not the wall's.
		runes.carve(level.getChunk(site.ref()), site.ref(), Direction.UP, 0);
		chisel.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(site.pos()).relative(Direction.UP, 0.5), Direction.UP, site.pos(), false)));
		helper.assertTrue(runes.at(level, site.pos(), Direction.UP) == 0, "the Chisel carved the blank's top");
		check(helper, 0, "a matching rune on a face that isn't the wall's");
		UseOnContext click = new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(site.pos()).relative(face, 0.5), face, site.pos(), false));
		for (int i = 0; i < want; i++) {
			chisel.useOn(click);
			check(helper, 0, "carving rune " + i + " where the pattern wants " + want);
		}
		// The Chisel set to None clears the blank cell again: a blank face matches nothing, twice over.
		io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.choose(chisel, io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.NONE);
		chisel.useOn(click);
		chisel.useOn(click);
		helper.assertTrue(runes.at(level, site.pos(), face) < 0, "None cleared the blank cell");
		check(helper, 0, "clearing the blank cell with None");
		io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.choose(chisel, want);
		chisel.useOn(click);
		helper.assertTrue(runes.at(level, site.pos(), face) == want, "the Chisel carved the wanted rune");
		check(helper, 1, "carving the right rune");
		chisel.useOn(click);
		check(helper, 1, "carving on after it paid");
		helper.assertTrue(lit(level, site, face) > 0, "the runes glow");
		helper.runAfterDelay(WanderingsTuning.RUNE_GLOW_TICKS + 2, () -> {
			helper.assertTrue(runes.at(level, site.ref(), face) < 0, "the runes are gone");
			check(helper, 1, "after the runes vanish");
			helper.succeed();
		});
	}

	/** Worldgen in a pond: a ring of lily pads by a high bank, and stepping stones across, one sunk; nothing without the high bank. */
	public void surfacePlacesWaterKinds(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(6);
		int x0 = chunkRun(helper, true);
		int z0 = chunkRun(helper, false);
		BlockPos.betweenClosed(0, 1, 0, 19, 2, 19).forEach(p -> helper.setBlock(p, p.getY() == 2 ? Blocks.GRASS_BLOCK : Blocks.DIRT));
		BlockPos.betweenClosed(x0 + 1, 1, z0 + 1, x0 + 7, 2, z0 + 7).forEach(p -> helper.setBlock(p, Blocks.WATER));
		BlockPos mid = helper.absolutePos(new BlockPos(x0 + 4, 2, z0 + 4));
		Site stones = SitePlacer.surface(level, random, Site.Kind.STEPPING_STONES, mid.getX(), mid.getZ());
		helper.assertTrue(stones != null, "stepping stones across the pond");
		Block stone = level.getBlockState(stones.ref()).getBlock();
		helper.assertTrue(SitePlacer.STEPPING_STONE_BLOCKS.contains(stone), "the stones are natural stone, got " + stone);
		helper.assertTrue(level.getBlockState(stones.pos()).is(Blocks.WATER) && level.getBlockState(stones.pos().below()).is(stone), "the gap's stone is sunk");
		BlockPos.betweenClosed(0, 1, 0, 19, 2, 19).forEach(p -> helper.setBlock(p, p.getY() == 2 ? Blocks.GRASS_BLOCK : Blocks.DIRT));
		BlockPos.betweenClosed(7, 1, 7, 13, 2, 13).forEach(p -> helper.setBlock(p, Blocks.WATER));
		BlockPos middle = helper.absolutePos(new BlockPos(10, 2, 10));
		helper.assertTrue(SitePlacer.surface(level, random, Site.Kind.LILY_DIVE, middle.getX(), middle.getZ()) == null, "no dive without a high bank");
		BlockPos.betweenClosed(14, 3, 10, 14, 6, 10).forEach(p -> helper.setBlock(p, Blocks.STONE));
		Site dive = SitePlacer.surface(level, random, Site.Kind.LILY_DIVE, middle.getX(), middle.getZ());
		helper.assertTrue(dive != null && dive.pos().equals(middle), "a lily pad ring under the high bank, got " + dive);
		for (int[] o : SitePlacer.ring(WanderingsTuning.LILY_RING_RADIUS)) {
			helper.assertTrue(level.getBlockState(middle.offset(o[0], 1, o[1])).is(Blocks.LILY_PAD), "a lily pad all round the ring");
		}
		helper.assertTrue(level.getBlockState(middle.above()).isAir(), "open water in the middle");
		helper.succeed();
	}

	/** Worldgen on flat grass: a bench of flower pots, all one plant but one, and a pattern of two blocks with one cell odd. */
	public void surfacePlacesBenchAndPattern(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(8);
		BlockPos b = helper.absolutePos(new BlockPos(5, 2, 5));
		Site bench = SitePlacer.surface(level, random, Site.Kind.FLOWER_POTS, b.getX(), b.getZ());
		helper.assertTrue(bench != null && !bench.solvedIn(level), "a bench with one odd pot");
		int pots = 0;
		for (BlockPos p : BlockPos.betweenClosed(bench.pos(), bench.ref())) {
			helper.assertTrue(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.FlowerPotBlock, "a pot on every seat");
			pots++;
		}
		helper.assertTrue(pots >= WanderingsTuning.BENCH_MIN_POTS && pots <= WanderingsTuning.BENCH_MAX_POTS, pots + " pots");
		BlockPos c = helper.absolutePos(new BlockPos(13, 2, 13));
		Site pattern = SitePlacer.surface(level, random, Site.Kind.PATTERN, c.getX(), c.getZ());
		helper.assertTrue(pattern != null && !pattern.solvedIn(level), "a pattern with one odd cell");
		helper.assertTrue(level.getBlockState(pattern.ref()).getBlock() != Blocks.GRASS_BLOCK, "the pattern is laid in the ground");
		helper.succeed();
	}

	/** Puts a plant in a pot (or takes it out, with an empty hand) the way a player does. */
	private static void pot(GameTestHelper helper, ServerPlayer player, BlockPos rel, net.minecraft.world.item.Item item) {
		BlockPos abs = helper.absolutePos(rel);
		ItemStack stack = new ItemStack(item);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
		var state = helper.getLevel().getBlockState(abs);
		if (stack.isEmpty()) {
			state.useWithoutItem(helper.getLevel(), player, hit);
		} else {
			state.useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
		}
	}

	/** The player stands above the water, then drops into it at this block having fallen this far. */
	private static void dive(GameTestHelper helper, ServerPlayer player, BlockPos rel, double fall) {
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(rel));
		player.snapTo(at.x, at.y + 3, at.z);
		player.doTick();
		player.doTick();
		player.fallDistance = fall;
		player.snapTo(at.x, at.y + 0.3, at.z);
		player.doTick();
	}

	/** Runes of the pattern now lit. */
	private static long lit(ServerLevel level, Site site, Direction face) {
		return io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.near(level, site.pos(), WanderingsTuning.RUNE_ROW_MAX).stream()
				.filter(f -> f.face() == face && f.lit()).count();
	}

	/** Fills the test area with stone round a room from (3, 2, 3) to (16, 6, 16) under a thick roof. */
	private static void caveRoom(GameTestHelper helper) {
		BlockPos.betweenClosed(0, 1, 0, 19, 9, 19).forEach(p -> helper.setBlock(p, Blocks.STONE));
		BlockPos.betweenClosed(3, 2, 3, 16, 6, 16).forEach(p -> helper.setBlock(p, Blocks.AIR));
	}

	/** A test-area x (or z) from which 9 blocks stay inside one chunk. */
	private static int chunkRun(GameTestHelper helper, boolean x) {
		for (int i = 0; i <= 10; i++) {
			BlockPos abs = helper.absolutePos(new BlockPos(i, 0, i));
			int v = x ? abs.getX() : abs.getZ();
			int w = x ? helper.absolutePos(new BlockPos(i + 8, 0, i + 8)).getX() : helper.absolutePos(new BlockPos(i + 8, 0, i + 8)).getZ();
			if ((Math.min(v, w) >> 4) == (Math.max(v, w) >> 4)) {
				return i;
			}
		}
		throw new AssertionError("no 9 blocks in one chunk");
	}
}
