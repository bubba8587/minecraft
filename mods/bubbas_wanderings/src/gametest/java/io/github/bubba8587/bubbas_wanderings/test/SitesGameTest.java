// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.SitePlacer;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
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
		BlockPos abs = helper.absolutePos(rel);
		Sites.add(helper.getLevel().getChunkAt(abs), new Site(kind, abs));
	}

	private static void check(GameTestHelper helper, int expected, String what) {
		int n = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), e -> e.getItem().is(ModItems.WANDERITE))
				.stream().mapToInt(e -> e.getItem().getCount()).sum();
		helper.assertTrue(n == expected, "after " + what + ": " + n + " Wanderite, expected " + expected);
	}
}
