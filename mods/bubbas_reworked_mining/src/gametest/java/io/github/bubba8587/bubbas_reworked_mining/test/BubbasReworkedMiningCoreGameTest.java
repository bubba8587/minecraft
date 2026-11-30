// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mining.MiningTuning;
import io.github.bubba8587.bubbas_reworked_mining.curve.MiningCurve;
import io.github.bubba8587.bubbas_reworked_mining.curve.NoDropCue;
import io.github.bubba8587.bubbas_reworked_mining.enchant.ModEnchantments;
import io.github.bubba8587.bubbas_reworked_mining.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Core smoke tests: one per main mechanic of Reworked Mining. */
public class BubbasReworkedMiningCoreGameTest {
	private static Holder<Enchantment> enchantment(GameTestHelper helper, ResourceKey<Enchantment> key) {
		Registry<Enchantment> registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		return registry.getOrThrow(key);
	}

	private static ItemStack tool(GameTestHelper helper, ItemStack stack, ResourceKey<Enchantment> key, int level) {
		stack.enchant(enchantment(helper, key), level);
		return stack;
	}

	private static float speed(ServerPlayer player, ItemStack tool, BlockState state) {
		player.setItemInHand(InteractionHand.MAIN_HAND, tool);
		return player.getDestroySpeed(state);
	}

	private static void near(GameTestHelper helper, float actual, float expected, String what) {
		helper.assertTrue(Math.abs(actual - expected) < 0.01F, what + ": expected " + expected + ", got " + actual);
	}

	/** Speed: the plateau curve and the Efficiency multiplier reach the player's real dig speed; diamond is vanilla. */
	@GameTest
	public void curveSlowsDeepslateAndEfficiencyMultiplies(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setOnGround(true);
		BlockState stone = Blocks.STONE.defaultBlockState();
		BlockState deepslate = Blocks.DEEPSLATE.defaultBlockState();
		BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();

		float ironStone = speed(player, new ItemStack(Items.IRON_PICKAXE), stone);
		float ironDeepslate = speed(player, new ItemStack(Items.IRON_PICKAXE), deepslate);
		near(helper, ironDeepslate / ironStone, MiningCurve.slowdown(MiningTuning.IRON.share(), stone) / MiningCurve.slowdown(MiningTuning.IRON.share(), deepslate), "iron deepslate/stone");
		float woodStone = speed(player, new ItemStack(Items.WOODEN_PICKAXE), stone);
		float diamondStone = speed(player, new ItemStack(Items.DIAMOND_PICKAXE), stone);
		near(helper, (woodStone / 2.0F) / (diamondStone / 8.0F), 1.0F / MiningTuning.STONE_PLATEAU, "wood vs diamond on stone");
		float woodAxe = speed(player, new ItemStack(Items.WOODEN_AXE), planks);
		float diamondAxe = speed(player, new ItemStack(Items.DIAMOND_AXE), planks);
		near(helper, (woodAxe / 2.0F) / (diamondAxe / 8.0F), 1.0F / MiningTuning.SOFT_PLATEAU, "wood vs diamond axe on planks");
		near(helper, diamondStone, 8.0F, "diamond on stone (vanilla)");
		near(helper, speed(player, new ItemStack(Items.DIAMOND_PICKAXE), deepslate), 8.0F, "diamond on deepslate (vanilla)");

		float efficient = speed(player, tool(helper, new ItemStack(Items.IRON_PICKAXE), Enchantments.EFFICIENCY, 5), deepslate);
		near(helper, efficient / ironDeepslate, MiningTuning.efficiency(5), "Efficiency V multiplier");

		BlockState log = Blocks.OAK_LOG.defaultBlockState();
		player.setOnGround(true);
		near(helper, speed(player, ItemStack.EMPTY, log), 1.0F / MiningTuning.SOFT_PLATEAU, "fist on a log");
		near(helper, speed(player, new ItemStack(Items.STICK), stone), 1.0F / MiningTuning.STONE_PLATEAU, "stick (fist) on stone");
		helper.assertTrue(speed(player, new ItemStack(Items.WOODEN_AXE), log) > speed(player, ItemStack.EMPTY, log), "wood axe beats fist on a log");
		BlockPos grassPos = helper.absolutePos(new BlockPos(1, 2, 1));
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.GRASS_BLOCK);
		helper.setBlock(new BlockPos(1, 2, 1), Blocks.SHORT_GRASS);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.assertTrue(helper.getLevel().getBlockState(grassPos).getDestroyProgress(player, helper.getLevel(), grassPos) >= 1.0F, "short grass still breaks instantly by hand");
		helper.succeed();
	}

	/** Won't drop: a tool too weak for the block takes vanilla's time times its slowdown, and the cue knows when to play. */
	@GameTest
	public void wrongTierTakesVanillaTimesItsSlowdown(GameTestHelper helper) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		player.setOnGround(true);
		BlockState goldOre = Blocks.GOLD_ORE.defaultBlockState();
		within(helper, breakTicks(helper, player, new ItemStack(Items.COPPER_PICKAXE), goldOre), 96, "copper on gold ore");
		within(helper, breakTicks(helper, player, new ItemStack(Items.COPPER_PICKAXE), Blocks.GOLD_BLOCK.defaultBlockState()), 78, "copper on a gold block");
		within(helper, breakTicks(helper, player, new ItemStack(Items.IRON_PICKAXE), Blocks.OBSIDIAN.defaultBlockState()), 1021, "iron on obsidian");
		within(helper, breakTicks(helper, player, new ItemStack(Items.STONE_PICKAXE), Blocks.DEEPSLATE.defaultBlockState()), 72, "stone on deepslate");

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COPPER_PICKAXE));
		helper.assertTrue(NoDropCue.shouldCue(player, goldOre, 4), "copper on gold ore: no cue at tick 4");
		helper.assertTrue(NoDropCue.shouldCue(player, goldOre, 24), "copper on gold ore: no cue at tick 24");
		helper.assertTrue(!NoDropCue.shouldCue(player, goldOre, 5), "copper on gold ore: cue at tick 5");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		helper.assertTrue(!NoDropCue.shouldCue(player, goldOre, 4), "iron on gold ore: cue");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.assertTrue(!NoDropCue.shouldCue(player, goldOre, 4), "empty hand on gold ore: cue");
		helper.succeed();
	}

	/** Ticks to break the block with this tool in hand. */
	static int breakTicks(GameTestHelper helper, ServerPlayer player, ItemStack tool, BlockState state) {
		player.setItemInHand(InteractionHand.MAIN_HAND, tool);
		float progress = state.getDestroyProgress(player, helper.getLevel(), BlockPos.ZERO);
		return (int) Math.ceil(1.0F / progress);
	}

	static void within(GameTestHelper helper, int actual, int expected, String what) {
		helper.assertTrue(Math.abs(actual - expected) <= 1, what + ": expected " + expected + " ticks, got " + actual);
	}

	/** Wear: an iron pickaxe loses the tuned durability per deepslate block. */
	@GameTest
	public void deepslateWearsToolsAndHarvestRulesAreVanilla(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
		ItemStack iron = new ItemStack(Items.IRON_PICKAXE);
		iron.mineBlock(helper.getLevel(), Blocks.DEEPSLATE.defaultBlockState(), pos, player);
		helper.assertValueEqual(iron.getDamageValue(), MiningTuning.IRON.deepslateWear(), "iron wear on deepslate");
		ItemStack ironOnStone = new ItemStack(Items.IRON_PICKAXE);
		ironOnStone.mineBlock(helper.getLevel(), Blocks.STONE.defaultBlockState(), pos, player);
		helper.assertValueEqual(ironOnStone.getDamageValue(), MiningTuning.STONE_WEAR, "iron wear on stone");
		helper.assertTrue(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(Blocks.DEEPSLATE.defaultBlockState()), "wood should harvest deepslate (vanilla)");
		helper.assertTrue(new ItemStack(Items.GOLDEN_PICKAXE).isCorrectToolForDrops(Blocks.DEEPSLATE.defaultBlockState()), "gold should harvest deepslate (vanilla)");
		helper.assertTrue(!new ItemStack(Items.COPPER_PICKAXE).isCorrectToolForDrops(Blocks.GOLD_ORE.defaultBlockState()), "copper shouldn't harvest gold ore (vanilla)");
		helper.succeed();
	}

	/** Finds: stone sometimes drops a find, at the tuned odds with Fortune III. */
	@GameTest
	public void findsFromStoneButNotWithSilkTouch(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
		BlockState stone = Blocks.STONE.defaultBlockState();
		ItemStack fortune = tool(helper, new ItemStack(Items.DIAMOND_PICKAXE), Enchantments.FORTUNE, 3);
		ItemStack silk = tool(helper, new ItemStack(Items.DIAMOND_PICKAXE), Enchantments.SILK_TOUCH, 1);

		int rolls = 3000;
		int found = 0;
		int silkFinds = 0;
		for (int i = 0; i < rolls; i++) {
			found += finds(Block.getDrops(stone, level, pos, null, player, fortune));
			silkFinds += finds(Block.getDrops(stone, level, pos, null, player, silk));
		}
		float expected = rolls * MiningTuning.STONE_FIND_CHANCE[3];
		helper.assertTrue(found > expected * 0.5F && found < expected * 1.5F,
				"finds " + found + " out of " + rolls + ", expected about " + expected);
		helper.assertValueEqual(silkFinds, 0, "finds with Silk Touch");
		helper.succeed();
	}

	private static int finds(List<ItemStack> drops) {
		int n = 0;
		for (ItemStack stack : drops) {
			if (!stack.is(Items.COBBLESTONE) && !stack.is(Items.STONE)) {
				n++;
			}
		}
		return n;
	}

	/** Quartz: iron-level on the curve, faster on Nether blocks, can't harvest ancient debris. */
	@GameTest
	public void quartzIsIronLevelAndFasterInTheNether(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockState netherrack = Blocks.NETHERRACK.defaultBlockState();
		float quartz = speed(player, new ItemStack(ModItems.QUARTZ_PICKAXE), netherrack);
		float iron = speed(player, new ItemStack(Items.IRON_PICKAXE), netherrack);
		near(helper, quartz / iron, MiningTuning.QUARTZ_NETHER_SPEED, "quartz vs iron on netherrack");
		float quartzDeepslate = speed(player, new ItemStack(ModItems.QUARTZ_PICKAXE), Blocks.DEEPSLATE.defaultBlockState());
		float ironDeepslate = speed(player, new ItemStack(Items.IRON_PICKAXE), Blocks.DEEPSLATE.defaultBlockState());
		near(helper, quartzDeepslate / ironDeepslate, 1.0F, "quartz vs iron on deepslate (same rank)");
		ItemStack pick = new ItemStack(ModItems.QUARTZ_PICKAXE);
		helper.assertTrue(!pick.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState()), "quartz harvests ancient debris");
		helper.assertTrue(pick.isCorrectToolForDrops(Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState()), "quartz can't harvest diamond ore");
		helper.assertTrue(pick.is(net.minecraft.tags.ItemTags.PICKAXES), "quartz pickaxe not a pickaxe");
		helper.assertTrue(new ItemStack(ModItems.QUARTZ_CHESTPLATE).is(net.minecraft.tags.ItemTags.CHEST_ARMOR), "quartz chestplate not chest armor");
		helper.succeed();
	}

	/** Unbreaking is stronger. */
	@GameTest
	public void unbreakingStrongerAndTrueUnbreakingIsTotal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int points = 14000;
		int kept = EnchantmentHelper.processDurabilityChange(level, tool(helper, new ItemStack(Items.IRON_PICKAXE), Enchantments.UNBREAKING, 3), points);
		float expected = points / 7.0F;
		helper.assertTrue(kept > expected * 0.85F && kept < expected * 1.15F, "Unbreaking III kept " + kept + " of " + points + ", expected about " + expected);

		Holder<Enchantment> trueUnbreaking = enchantment(helper, ModEnchantments.TRUE_UNBREAKING);
		ItemStack elytra = new ItemStack(Items.ELYTRA);
		elytra.enchant(trueUnbreaking, 1);
		helper.assertValueEqual(EnchantmentHelper.processDurabilityChange(level, elytra, 500), 0, "True Unbreaking damage");
		helper.assertTrue(!Enchantment.areCompatible(trueUnbreaking, enchantment(helper, Enchantments.MENDING)), "True Unbreaking combines with Mending");
		helper.assertTrue(!trueUnbreaking.is(EnchantmentTags.IN_ENCHANTING_TABLE), "True Unbreaking in the enchanting table");
		helper.assertTrue(!trueUnbreaking.is(EnchantmentTags.TRADEABLE), "True Unbreaking tradeable");
		helper.assertTrue(!trueUnbreaking.is(EnchantmentTags.ON_RANDOM_LOOT), "True Unbreaking on random loot");
		helper.succeed();
	}
}
