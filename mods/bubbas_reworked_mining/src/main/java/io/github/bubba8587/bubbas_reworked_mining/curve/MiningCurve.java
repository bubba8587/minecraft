// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.curve;

import io.github.bubba8587.bubbas_reworked_mining.BubbasReworkedMining;
import io.github.bubba8587.bubbas_reworked_mining.MiningTuning;
import io.github.bubba8587.bubbas_reworked_mining.MiningTuning.Tier;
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
import org.jspecify.annotations.Nullable;

/** The mining curve: how much slower than vanilla each tool tier mines each kind of block, and how hard it wears tools. */
public final class MiningCurve {
	public static final TagKey<Block> HARSH_STONE = TagKey.create(Registries.BLOCK, BubbasReworkedMining.id("harsh_stone"));
	public static final TagKey<Block> HARSH_DEEPSLATE = TagKey.create(Registries.BLOCK, BubbasReworkedMining.id("harsh_deepslate"));
	/** The Nether's natural blocks, where quartz tools are faster. */
	public static final TagKey<Block> NETHER_BLOCKS = TagKey.create(Registries.BLOCK, BubbasReworkedMining.id("nether_blocks"));

	/** Id vanilla gives Efficiency's mining_efficiency modifier on the main hand. */
	public static final Identifier VANILLA_EFFICIENCY_MODIFIER = Identifier.withDefaultNamespace("enchantment.efficiency/mainhand");

	private enum TierTag {
		WOOD("wood", MiningTuning.WOOD),
		STONE("stone", MiningTuning.STONE),
		COPPER("copper", MiningTuning.COPPER),
		IRON("iron", MiningTuning.IRON),
		GOLD("gold", MiningTuning.GOLD),
		DIAMOND("diamond", MiningTuning.DIAMOND),
		NETHERITE("netherite", MiningTuning.NETHERITE),
		QUARTZ("quartz", MiningTuning.QUARTZ);

		final TagKey<Item> tag;
		final Tier tier;

		TierTag(String name, Tier tier) {
			this.tag = TagKey.create(Registries.ITEM, BubbasReworkedMining.id("tier/" + name));
			this.tier = tier;
		}
	}

	private static final TierTag[] TIER_TAGS = TierTag.values();

	private MiningCurve() {
	}

	/** The tier of a tool, or null for anything outside the curve. */
	public static @Nullable Tier tier(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		for (TierTag t : TIER_TAGS) {
			if (stack.is(t.tag)) {
				return t.tier;
			}
		}
		return null;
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
		if (isFist(stack) || vanillaSpeed <= 1.0F) {
			return vanillaSpeed / slowdown(MiningTuning.HAND_SHARE, state);
		}
		Tier tier = tier(stack);
		if (tier == null) {
			return vanillaSpeed;
		}
		float speed = vanillaSpeed * MiningTuning.efficiency(efficiencyLevel(stack)) / slowdown(tier.share(), state);
		if (tier == MiningTuning.NETHERITE) {
			speed *= harsh(state) ? MiningTuning.NETHERITE_HARSH_BONUS : MiningTuning.NETHERITE_SOFT_BONUS;
		}
		if (tier == MiningTuning.QUARTZ && state.is(NETHER_BLOCKS)) {
			speed *= MiningTuning.QUARTZ_NETHER_SPEED;
		}
		return speed;
	}

	/** How many times vanilla's time a tool with this share of the slowdown takes on this block. */
	public static float slowdown(float share, BlockState state) {
		return 1.0F + (plateau(state) - 1.0F) * share;
	}

	private static float plateau(BlockState state) {
		if (state.is(HARSH_DEEPSLATE)) {
			return MiningTuning.DEEPSLATE_PLATEAU;
		}
		if (state.is(HARSH_STONE)) {
			return MiningTuning.STONE_PLATEAU;
		}
		return MiningTuning.SOFT_PLATEAU;
	}

	private static boolean harsh(BlockState state) {
		return state.is(HARSH_DEEPSLATE) || state.is(HARSH_STONE);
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
		Tier tier = tier(stack);
		if (tier == null || vanillaWear != 1) {
			return vanillaWear;
		}
		if (state.is(HARSH_DEEPSLATE)) {
			return tier.deepslateWear();
		}
		if (state.is(HARSH_STONE)) {
			return MiningTuning.STONE_WEAR;
		}
		return vanillaWear;
	}

	/** Whether vanilla's flat Efficiency bonus should be taken back out (the curve applies its own). */
	public static boolean replacesEfficiency(ItemStack stack, BlockState state) {
		return tier(stack) != null;
	}
}
