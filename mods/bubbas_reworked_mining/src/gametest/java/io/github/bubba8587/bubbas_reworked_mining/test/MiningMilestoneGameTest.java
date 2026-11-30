// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mining.MiningTuning;
import io.github.bubba8587.bubbas_reworked_mining.curve.MiningCurve;
import io.github.bubba8587.bubbas_reworked_mining.curve.NoDropCue;
import io.github.bubba8587.bubbas_reworked_mining.enchant.ModEnchantments;
import io.github.bubba8587.bubbas_reworked_mining.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Milestone tests for Reworked Mining. */
public class MiningMilestoneGameTest {
	private static final Item[] TABLE_TOOLS = {Items.AIR, Items.WOODEN_PICKAXE, Items.GOLDEN_PICKAXE, Items.STONE_PICKAXE, Items.COPPER_PICKAXE,
			ModItems.QUARTZ_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE};
	private static final Block[] TABLE_BLOCKS = {Blocks.STONE, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.IRON_ORE, Blocks.GOLD_ORE,
			Blocks.DEEPSLATE_GOLD_ORE, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.REDSTONE_ORE, Blocks.OBSIDIAN, Blocks.GOLD_BLOCK,
			Blocks.IRON_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.RAW_GOLD_BLOCK, Blocks.ANCIENT_DEBRIS};
	/** Break seconds, x = no drop: fist, wood, gold, stone, copper, quartz, iron, diamond, netherite. */
	private static final String[] TABLE = {
			"12x 1.8 0.3 0.9 0.75 0.55 0.55 0.3 0.25",
			"48x 7.2 1.2 3.6 2.9 2 2 0.6 0.45",
			"56x 8.4 1.4 4.2 3.4 2.35 2.35 0.7 0.5",
			"24x 12x 2x 1.8 1.45 1.1 1.1 0.6 0.45",
			"24x 12x 2x 6x 4.8x 1.1 1.1 0.6 0.45",
			"72x 36x 6x 18x 14.4x 3 3 0.85 0.65",
			"24x 12x 2x 6x 4.8x 1.1 1.1 0.6 0.45",
			"72x 36x 6x 18x 14.4x 3 3 0.85 0.65",
			"24x 12x 2x 6x 4.8x 1.1 1.1 0.6 0.45",
			"325x 162.5x 27.1x 81.25x 65x 51.05x 51.05x 9.4 7.6",
			"19.5x 9.75x 1.65x 4.9x 3.9x 0.95 0.95 0.6 0.5",
			"32.5x 16.25x 2.75x 2.45 1.95 1.55 1.55 0.95 0.8",
			"32.5x 16.25x 2.75x 8.15x 6.5x 1.55 1.55 0.95 0.8",
			"32.5x 16.25x 2.75x 8.15x 6.5x 1.55 1.55 0.95 0.8",
			"195x 97.5x 16.25x 48.75x 39x 30.65x 30.65x 5.65 4.55"};

	private static ServerPlayer survivor(GameTestHelper helper) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		player.setOnGround(true);
		return player;
	}

	private static ItemStack enchanted(GameTestHelper helper, Item item, ResourceKey<Enchantment> key, int level) {
		ItemStack stack = new ItemStack(item);
		stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), level);
		return stack;
	}

	private static int ticks(GameTestHelper helper, ServerPlayer player, ItemStack tool, Block block) {
		return BubbasReworkedMiningCoreGameTest.breakTicks(helper, player, tool, block.defaultBlockState());
	}

	private static void within(GameTestHelper helper, int actual, int expected, String what) {
		BubbasReworkedMiningCoreGameTest.within(helper, actual, expected, what);
	}

	/** Every cell of the break-time table, drop and no-drop alike. */
	@GameTest
	public void noDropTable(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		StringBuilder wrong = new StringBuilder();
		for (int b = 0; b < TABLE_BLOCKS.length; b++) {
			String[] row = TABLE[b].split(" ");
			BlockState state = TABLE_BLOCKS[b].defaultBlockState();
			for (int t = 0; t < TABLE_TOOLS.length; t++) {
				boolean noDrop = row[t].endsWith("x");
				float expected = Float.parseFloat(noDrop ? row[t].substring(0, row[t].length() - 1) : row[t]);
				ItemStack tool = TABLE_TOOLS[t] == Items.AIR ? ItemStack.EMPTY : new ItemStack(TABLE_TOOLS[t]);
				float seconds = BubbasReworkedMiningCoreGameTest.breakTicks(helper, player, tool, state) / 20.0F;
				boolean drops = player.hasCorrectToolForDrops(state);
				if (Math.abs(seconds - expected) > Math.max(0.06F, expected * 0.006F) || drops == noDrop) {
					wrong.append("\n  ").append(TABLE_BLOCKS[b]).append(" / ").append(TABLE_TOOLS[t]).append(": expected ").append(row[t])
							.append(", got ").append(seconds).append(drops ? "" : "x");
				}
			}
		}
		helper.assertTrue(wrong.isEmpty(), "break table:" + wrong);
		helper.succeed();
	}

	/**
	 * The owner's rules (specs/reworked-mining.md "The curve") on every table block: diamond exactly vanilla, netherite
	 * faster, every tool below iron and a bare hand the same multiple of vanilla, iron between that and vanilla, and
	 * a weaker tool never faster than a stronger one (gold aside, as in vanilla).
	 */
	@GameTest
	public void curveFollowsTheOwnersRules(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		StringBuilder wrong = new StringBuilder();
		Item[] ladder = {Items.AIR, Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.COPPER_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE,
				Items.NETHERITE_PICKAXE};
		Item[] belowIron = {Items.AIR, Items.WOODEN_PICKAXE, Items.GOLDEN_PICKAXE, Items.STONE_PICKAXE, Items.COPPER_PICKAXE};
		for (Block block : TABLE_BLOCKS) {
			BlockState state = block.defaultBlockState();
			float diamond = multiple(player, Items.DIAMOND_PICKAXE, state);
			if (Math.abs(diamond - 1.0F) > 0.001F) {
				wrong.append("\n  ").append(block).append(": diamond x").append(diamond);
			}
			if (multiple(player, Items.NETHERITE_PICKAXE, state) >= 1.0F) {
				wrong.append("\n  ").append(block).append(": netherite not faster than vanilla");
			}
			float plateau = multiple(player, Items.AIR, state);
			for (Item item : belowIron) {
				float m = multiple(player, item, state);
				if (Math.abs(m - plateau) > 0.001F) {
					wrong.append("\n  ").append(block).append(": ").append(item).append(" x").append(m).append(", the rest below iron x").append(plateau);
				}
			}
			float iron = multiple(player, Items.IRON_PICKAXE, state);
			if (iron < 1.0F || iron > plateau) {
				wrong.append("\n  ").append(block).append(": iron x").append(iron).append(" outside 1..").append(plateau);
			}
			float last = Float.MAX_VALUE;
			for (Item item : ladder) {
				float seconds = BubbasReworkedMiningCoreGameTest.breakTicks(helper, player, stack(item), state) / 20.0F;
				if (seconds > last) {
					wrong.append("\n  ").append(block).append(": ").append(item).append(" slower than the tool below it");
				}
				last = seconds;
			}
		}
		helper.assertTrue(wrong.isEmpty(), "the curve breaks the owner's rules:" + wrong);
		helper.succeed();
	}

	private static ItemStack stack(Item item) {
		return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
	}

	/** How many times vanilla's time this item takes on the block (vanilla speed over ours, on the ground). */
	private static float multiple(ServerPlayer player, Item item, BlockState state) {
		ItemStack tool = stack(item);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool);
		float vanilla = tool.isEmpty() ? 1.0F : tool.getDestroySpeed(state);
		return vanilla / player.getDestroySpeed(state);
	}

	/** On a block the tool can't harvest, our Efficiency, Haste and a gem's block_break_speed scale the slowed speed. */
	@GameTest
	public void noDropWithEfficiencyHasteAndGems(GameTestHelper helper) {
		ServerPlayer efficient = survivor(helper);
		flatEfficiency(efficient, 5);
		within(helper, ticks(helper, efficient, enchanted(helper, Items.COPPER_PICKAXE, Enchantments.EFFICIENCY, 5), Blocks.GOLD_ORE),
				23, "Efficiency V copper on gold ore");
		within(helper, ticks(helper, efficient, enchanted(helper, Items.IRON_PICKAXE, Enchantments.EFFICIENCY, 5), Blocks.OBSIDIAN),
				241, "Efficiency V iron on obsidian");

		@SuppressWarnings("removal")
		ServerPlayer hasted = helper.makeMockServerPlayerInLevel();
		hasted.setOnGround(true);
		hasted.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 1));
		within(helper, ticks(helper, hasted, new ItemStack(Items.COPPER_PICKAXE), Blocks.GOLD_ORE), 69, "Haste II copper on gold ore");

		ServerPlayer gem = survivor(helper);
		gem.getAttribute(Attributes.BLOCK_BREAK_SPEED).addTransientModifier(new AttributeModifier(
				Identifier.fromNamespaceAndPath("bubbas_reworked_mining", "test_gem"), 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		within(helper, ticks(helper, gem, new ItemStack(Items.COPPER_PICKAXE), Blocks.GOLD_ORE), 64, "gem +50% copper on gold ore");
		helper.succeed();
	}

	/** Vanilla's flat Efficiency modifier, as the enchantment would add it on an equipment tick. */
	private static void flatEfficiency(ServerPlayer player, int level) {
		player.getAttribute(Attributes.MINING_EFFICIENCY).addTransientModifier(new AttributeModifier(
				MiningCurve.VANILLA_EFFICIENCY_MODIFIER, level * level + 1, AttributeModifier.Operation.ADD_VALUE));
	}

	/** Wrong tool types sit on the plateau like a bare hand; another mod's pickaxe (in no tier tag) stays vanilla, Efficiency included. */
	@GameTest
	public void noDropOnlyForTheRightToolType(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		within(helper, ticks(helper, player, new ItemStack(Items.IRON_AXE), Blocks.STONE), 240, "iron axe on stone (plateau, like a hand)");
		within(helper, ticks(helper, player, new ItemStack(Items.IRON_PICKAXE), Blocks.OAK_LOG), 78, "iron pickaxe on a log (plateau, like a hand)");

		ItemStack foreign = foreignPickaxe(helper, 6.0F);
		foreign.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), 5);
		ServerPlayer efficient = survivor(helper);
		flatEfficiency(efficient, 5);
		within(helper, ticks(helper, efficient, foreign, Blocks.GOLD_ORE), 10, "untagged Efficiency V pickaxe on gold ore (vanilla)");
		within(helper, ticks(helper, efficient, foreign, Blocks.IRON_ORE), 3, "untagged Efficiency V pickaxe on iron ore (vanilla)");
		within(helper, ticks(helper, player, foreignPickaxe(helper, 1.2F), Blocks.GOLD_BLOCK), 250, "untagged slow pickaxe on a gold block (vanilla)");
		helper.succeed();
	}

	/** A pickaxe from no tier tag, like another mod's: mines pickaxe blocks at this speed, can't harvest iron-level ones. */
	private static ItemStack foreignPickaxe(GameTestHelper helper, float speed) {
		HolderGetter<Block> blocks = helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
		ItemStack stack = new ItemStack(Items.STICK);
		stack.set(DataComponents.TOOL, new Tool(List.of(Tool.Rule.deniesDrops(blocks.getOrThrow(BlockTags.NEEDS_IRON_TOOL)),
				Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE), speed)), 1.0F, 1, true));
		return stack;
	}

	/** The cue skips creative, blocks without a tool requirement and blocks the tool harvests, and plays at ticks 4, 24 and 44. */
	@GameTest
	public void noDropCueTiming(GameTestHelper helper) {
		ServerPlayer creative = (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE);
		creative.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COPPER_PICKAXE));
		helper.assertTrue(!NoDropCue.shouldCue(creative, Blocks.GOLD_ORE.defaultBlockState(), 4), "cue in creative");
		ServerPlayer player = survivor(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COPPER_PICKAXE));
		helper.assertTrue(!NoDropCue.shouldCue(player, Blocks.DIRT.defaultBlockState(), 4), "cue on dirt");
		helper.assertTrue(!NoDropCue.shouldCue(player, Blocks.IRON_ORE.defaultBlockState(), 4), "cue on iron ore with copper");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		helper.assertTrue(NoDropCue.shouldCue(player, Blocks.STONE.defaultBlockState(), 4), "no cue for an axe on stone");

		BlockPos rel = new BlockPos(1, 2, 1);
		helper.setBlock(rel, Blocks.GOLD_ORE);
		BlockPos pos = helper.absolutePos(rel);
		ServerPlayer miner = survivor(helper);
		miner.setPos(pos.getX() + 0.5, pos.getY() - 1.0, pos.getZ() - 1.5);
		miner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COPPER_PICKAXE));
		int before = NoDropCue.played();
		miner.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.NORTH,
				helper.getLevel().getMaxY(), 0);
		for (int i = 0; i < 45; i++) {
			miner.gameMode.tick();
		}
		helper.assertValueEqual(NoDropCue.played() - before, 3, "cues in 45 ticks of mining gold ore with copper");
		helper.succeed();
	}

	/** True Unbreaking books turn up in the tuned chests at about the tuned rate. */
	@GameTest
	public void trueUnbreakingInChests(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Holder<Enchantment> trueUnbreaking = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.TRUE_UNBREAKING);
		ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/bastion_treasure"));
		LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
		int rolls = 2000;
		int books = 0;
		for (int i = 0; i < rolls; i++) {
			LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO)).create(LootContextParamSets.CHEST);
			for (ItemStack stack : table.getRandomItems(params)) {
				if (stack.is(Items.ENCHANTED_BOOK) && EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(trueUnbreaking) > 0) {
					books++;
				}
			}
		}
		float expected = rolls * MiningTuning.TRUE_UNBREAKING_LOOT.get(key);
		helper.assertTrue(books > expected * 0.5F && books < expected * 1.5F, "books " + books + " of " + rolls + ", expected about " + expected);

		ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
		chestplate.enchant(trueUnbreaking, 1);
		helper.assertValueEqual(EnchantmentHelper.processDurabilityChange(level, chestplate, 200), 0, "armor damage with True Unbreaking");
		helper.succeed();
	}
}
