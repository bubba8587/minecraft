// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.curve;

import io.github.bubba8587.bubbas_reworked_mining.BubbasReworkedMining;
import io.github.bubba8587.bubbas_reworked_mining.MiningTuning;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The mining curve: how much slower than vanilla each kind of block mines, and how hard it wears tools. */
public final class MiningCurve {
	public static final TagKey<Block> HARSH_STONE = TagKey.create(Registries.BLOCK, BubbasReworkedMining.id("harsh_stone"));
	public static final TagKey<Block> HARSH_DEEPSLATE = TagKey.create(Registries.BLOCK, BubbasReworkedMining.id("harsh_deepslate"));
	/** The Nether's natural blocks, where quartz tools are faster. */
	public static final TagKey<Block> NETHER_BLOCKS = TagKey.create(Registries.BLOCK, BubbasReworkedMining.id("nether_blocks"));
	/** Quartz tools. */
	public static final TagKey<Item> QUARTZ_TOOLS = TagKey.create(Registries.ITEM, BubbasReworkedMining.id("tier/quartz"));

	/** Id vanilla gives Efficiency's mining_efficiency modifier on the main hand. */
	public static final Identifier VANILLA_EFFICIENCY_MODIFIER = Identifier.withDefaultNamespace("enchantment.efficiency/mainhand");

	private MiningCurve() {
	}

	/** Whether the player is mining bare-handed: an empty hand or an item without a Tool component. */
	public static boolean isFist(ItemStack stack) {
		return stack.isEmpty() || !stack.has(DataComponents.TOOL);
	}

	/** Efficiency level on a stack. */
	public static int efficiencyLevel(ItemStack stack) {
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getEnchantments().entrySet()) {
			if (entry.getKey().is(Enchantments.EFFICIENCY)) {
				return entry.getIntValue();
			}
		}
		return 0;
	}

	/** The tool's speed on a block after the curve and Efficiency, given its vanilla speed (without Efficiency). */
	public static float speed(ItemStack stack, BlockState state, float vanillaSpeed) {
		if (isFist(stack)) {
			return vanillaSpeed * fistFactor(state);
		}
		if (vanillaSpeed <= 1.0F) {
			return vanillaSpeed;
		}
		float speed = vanillaSpeed * MiningTuning.efficiency(efficiencyLevel(stack)) / slowdown(state);
		if (stack.is(QUARTZ_TOOLS) && state.is(NETHER_BLOCKS)) {
			speed *= MiningTuning.QUARTZ_NETHER_SPEED;
		}
		return speed;
	}

	/** How many times vanilla's time a tool takes on this block. */
	public static float slowdown(BlockState state) {
		if (state.is(HARSH_DEEPSLATE)) {
			return MiningTuning.DEEPSLATE_SLOWDOWN;
		}
		if (state.is(HARSH_STONE)) {
			return MiningTuning.STONE_SLOWDOWN;
		}
		return MiningTuning.SOFT_SLOWDOWN;
	}

	private static float fistFactor(BlockState state) {
		if (state.is(HARSH_DEEPSLATE)) {
			return MiningTuning.FIST.deepslate();
		}
		if (state.is(HARSH_STONE)) {
			return MiningTuning.FIST.stone();
		}
		return MiningTuning.FIST.other();
	}

	/** Whether the block needs a better tool than this one to drop anything. */
	public static boolean wontDrop(ItemStack stack, BlockState state) {
		return state.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(state);
	}

	/** The block's hardness, without a level. */
	public static float hardness(BlockState state) {
		return state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	/** Durability a tool loses on this block, given vanilla's amount. */
	public static int wear(ItemStack stack, BlockState state, int vanillaWear) {
		if (isFist(stack) || vanillaWear != 1) {
			return vanillaWear;
		}
		if (state.is(HARSH_DEEPSLATE)) {
			return MiningTuning.DEEPSLATE_WEAR;
		}
		if (state.is(HARSH_STONE)) {
			return MiningTuning.STONE_WEAR;
		}
		return vanillaWear;
	}

	/** Whether vanilla's flat Efficiency bonus should be taken back out (the curve applies its own). */
	public static boolean replacesEfficiency(ItemStack stack, BlockState state) {
		return !isFist(stack);
	}
}
