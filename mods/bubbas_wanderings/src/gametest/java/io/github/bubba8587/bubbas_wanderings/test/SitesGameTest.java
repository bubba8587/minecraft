// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.Locale;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModBlocks;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.SitePlacer;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Sites: each kind pays once when solved, can be retried, never pays twice; worldgen finds and builds each kind. */
public class SitesGameTest {
	static final String FIELD = "bubbas_wanderings-test:field";
	private static final BlockPos MID = new BlockPos(10, 2, 10);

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
		helper.assertTrue(level.getBlockState(lone.pos()).is(SitePlacer.LONE_BLOCK), "the lone block is mossy cobblestone");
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
}
