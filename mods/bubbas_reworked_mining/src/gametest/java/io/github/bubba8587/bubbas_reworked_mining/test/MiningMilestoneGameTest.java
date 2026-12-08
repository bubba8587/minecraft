// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mining.MiningTuning;
import io.github.bubba8587.bubbas_reworked_mining.curve.MiningCurve;
import io.github.bubba8587.bubbas_reworked_mining.curve.NoDropCue;
import io.github.bubba8587.bubbas_reworked_mining.enchant.ModEnchantments;
import io.github.bubba8587.bubbas_reworked_mining.registry.ModItems;
import io.github.bubba8587.shared.test.LootLook;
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

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Milestone tests for Reworked Mining. */
public class MiningMilestoneGameTest {
	private static final Item[] TABLE_TOOLS = {Items.AIR, Items.WOODEN_PICKAXE, Items.GOLDEN_PICKAXE, Items.STONE_PICKAXE, Items.COPPER_PICKAXE,
			ModItems.QUARTZ_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE};
	private static final Block[] TABLE_BLOCKS = {Blocks.STONE, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.IRON_ORE, Blocks.GOLD_ORE,
			Blocks.DEEPSLATE_GOLD_ORE, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.REDSTONE_ORE, Blocks.OBSIDIAN, Blocks.GOLD_BLOCK,
			Blocks.IRON_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.RAW_GOLD_BLOCK, Blocks.ANCIENT_DEBRIS};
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
				17, "Efficiency V copper on gold ore");
		within(helper, ticks(helper, efficient, enchanted(helper, Items.IRON_PICKAXE, Enchantments.EFFICIENCY, 5), Blocks.OBSIDIAN),
				178, "Efficiency V iron on obsidian");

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

	/** Every tuned chest holds a True Unbreaking book entry at its tuned chance; True Unbreaking armor takes no damage. */
	@GameTest
	public void trueUnbreakingInChests(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Holder<Enchantment> trueUnbreaking = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.TRUE_UNBREAKING);
		String id = ModEnchantments.TRUE_UNBREAKING.identifier().toString();
		for (var tuned : MiningTuning.TRUE_UNBREAKING_LOOT.entrySet()) {
			helper.assertTrue(LootLook.json(level, tuned.getKey()) != null, tuned.getKey().identifier() + ": no such table");
			var books = LootLook.of(level, tuned.getKey(), Items.BOOK).stream().filter(e -> LootLook.mentions(e, id)).toList();
			helper.assertTrue(books.stream().anyMatch(e -> Math.abs(e.chance() - tuned.getValue()) < 1.0E-4F),
					tuned.getKey().identifier() + ": True Unbreaking book entries " + books.stream().map(LootLook.Entry::chance).toList());
		}

		ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
		chestplate.enchant(trueUnbreaking, 1);
		helper.assertValueEqual(EnchantmentHelper.processDurabilityChange(level, chestplate, 200), 0, "armor damage with True Unbreaking");
		helper.succeed();
	}

	/** World Tweaks' lava and Soulfire Lava fishing treasures give enchanted quartz gear. */
	@GameTest
	public void quartzGearInLavaFishingTreasure(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
				.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, helper.absoluteVec(net.minecraft.world.phys.Vec3.ZERO))
				.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
				.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.FISHING);
		for (var id : MiningTuning.LAVA_FISHING_TREASURE) {
			var key = net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, id);
			boolean gear = false;
			for (int i = 0; i < 400 && !gear; i++) {
				for (ItemStack st : level.getServer().reloadableRegistries().getLootTable(key).getRandomItems(params)) {
					gear |= net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).toString().startsWith("bubbas_reworked_mining:quartz_") && st.isEnchanted();
				}
			}
			helper.assertTrue(gear, id + ": no enchanted quartz gear in 400 rolls");
		}
		helper.succeed();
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
}
