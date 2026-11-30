// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.test;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_reworked_mining.curve.MiningCurve;
import io.github.bubba8587.bubbas_reworked_mining.registry.ModItems;
import io.github.bubba8587.shared.test.Report;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: the mining curve as numbers next to vanilla's (`python3 tools/report.py mining`). */
public class MiningReports {
	static final Item[] TOOLS = {Items.AIR, Items.WOODEN_PICKAXE, Items.GOLDEN_PICKAXE, Items.STONE_PICKAXE, Items.COPPER_PICKAXE,
			ModItems.QUARTZ_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE};
	static final String[] TOOL_NAMES = {"Hand", "Wood", "Gold", "Stone", "Copper", "Quartz", "Iron", "Diamond", "Netherite"};
	static final Block[] BLOCKS = {Blocks.DIRT, Blocks.OAK_LOG, Blocks.STONE, Blocks.COBBLESTONE, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE,
			Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.DIAMOND_ORE,
			Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.REDSTONE_ORE, Blocks.NETHERRACK, Blocks.OBSIDIAN, Blocks.IRON_BLOCK, Blocks.ANCIENT_DEBRIS};
	/** A cell this many times vanilla's time is flagged for a second look. */
	static final double FLAG_MULTIPLE = 4.0;

	static ItemStack stack(Item item) {
		return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
	}

	/** Vanilla's break time in seconds for this stack on the ground, with no Efficiency or Haste (BlockBehaviour#getDestroyProgress). */
	static double vanillaSeconds(ItemStack tool, BlockState state, int efficiency) {
		float speed = tool.isEmpty() ? 1.0F : tool.getDestroySpeed(state);
		if (efficiency > 0 && speed > 1.0F) {
			speed += efficiency * efficiency + 1;
		}
		boolean correct = !state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state);
		float progress = speed / MiningCurve.hardness(state) / (correct ? 30 : 100);
		return Math.ceil(1.0F / progress) / 20.0;
	}

	static double ourSeconds(GameTestHelper helper, ServerPlayer player, ItemStack tool, BlockState state) {
		player.setItemInHand(InteractionHand.MAIN_HAND, tool);
		return Math.ceil(1.0F / state.getDestroyProgress(player, helper.getLevel(), BlockPos.ZERO)) / 20.0;
	}

	static ServerPlayer survivor(GameTestHelper helper) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		player.setOnGround(true);
		return player;
	}

	/** Seconds per block for every tool on every table block, ours next to vanilla's, and the multiple. */
	@GameTest
	public void curve(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		Report report = Report.named("mining-curve");
		List<String> header = new ArrayList<>(List.of("Block"));
		header.addAll(List.of(TOOL_NAMES));
		List<List<String>> seconds = new ArrayList<>();
		List<List<String>> multiples = new ArrayList<>();
		for (Block block : BLOCKS) {
			BlockState state = block.defaultBlockState();
			String name = block.getName().getString();
			List<String> s = new ArrayList<>(List.of(name));
			List<String> m = new ArrayList<>(List.of(name));
			for (int t = 0; t < TOOLS.length; t++) {
				ItemStack tool = stack(TOOLS[t]);
				player.setItemInHand(InteractionHand.MAIN_HAND, tool);
				String noDrop = player.hasCorrectToolForDrops(state) ? "" : " no drop";
				double ours = ourSeconds(helper, player, tool, state);
				double vanilla = vanillaSeconds(tool, state, 0);
				s.add(Report.num(ours) + " (" + Report.num(vanilla) + ")" + noDrop);
				m.add("x" + Report.num(ours / vanilla));
				if (ours / vanilla > FLAG_MULTIPLE) {
					report.flag(TOOL_NAMES[t] + " on " + name + ": x" + Report.num(ours / vanilla) + " vanilla's time (" + Report.num(ours) + " s)");
				}
			}
			seconds.add(s);
			multiples.add(m);
		}
		report.line("Seconds per block on the ground, no Efficiency or Haste; vanilla's in brackets. \"no drop\": the block drops nothing, as in vanilla.").blank();
		report.table(header, seconds);
		report.line("Times vanilla's time (x1 = vanilla, above 1 = slower).").blank();
		report.table(header, multiples);
		efficiency(helper, report);
		report.write();
		helper.succeed();
	}

	private static void efficiency(GameTestHelper helper, Report report) {
		Item[] tools = {Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE};
		Block[] blocks = {Blocks.STONE, Blocks.DEEPSLATE};
		List<String> header = new ArrayList<>(List.of("Tool on block"));
		for (int level = 0; level <= 5; level++) {
			header.add(level == 0 ? "None" : "Eff " + level);
		}
		List<List<String>> rows = new ArrayList<>();
		for (Item item : tools) {
			for (Block block : blocks) {
				BlockState state = block.defaultBlockState();
				List<String> row = new ArrayList<>(List.of(new ItemStack(item).getHoverName().getString() + " on " + block.getName().getString()));
				for (int level = 0; level <= 5; level++) {
					ServerPlayer player = survivor(helper);
					if (level > 0) {
						player.getAttribute(Attributes.MINING_EFFICIENCY).addTransientModifier(new AttributeModifier(
								MiningCurve.VANILLA_EFFICIENCY_MODIFIER, level * level + 1, AttributeModifier.Operation.ADD_VALUE));
					}
					ItemStack tool = new ItemStack(item);
					if (level > 0) {
						tool.enchant(helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
								.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY), level);
					}
					row.add(Report.num(ourSeconds(helper, player, tool, state)) + " (" + Report.num(vanillaSeconds(tool, state, level)) + ")");
				}
				rows.add(row);
			}
		}
		report.line("Efficiency: seconds per block, vanilla's in brackets.").blank();
		report.table(header, rows);
	}
}
