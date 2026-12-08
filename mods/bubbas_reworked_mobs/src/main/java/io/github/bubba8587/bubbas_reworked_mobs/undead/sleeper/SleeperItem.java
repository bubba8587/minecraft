// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper;

import io.github.bubba8587.bubbas_reworked_mobs.undead.SleeperPose;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.jspecify.annotations.Nullable;

/**
 * One sleeper item per mob kind. The clicked face picks the pose ({@link SleeperBlock#getStateForPlacement}); the stack's
 * minecraft:block_state component carries the statue flag and, on /give or older items, a pose that overrides the face.
 */
public class SleeperItem extends BlockItem {
	public SleeperItem(SleeperBlock block, Properties properties) {
		super(block, properties);
	}

	/** The pose a stack forces, or null when the clicked face decides. */
	public static @Nullable SleeperPose forcedPose(ItemStack stack) {
		return stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(SleeperBlock.POSE);
	}

	/** Whether a stack places a statue (resting, never wakes). */
	public static boolean isStatue(ItemStack stack) {
		return Boolean.TRUE.equals(stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(SleeperBlock.RESTING));
	}

	/** A stack of this kind, sleeping or statue, posed by where it is placed. */
	public static ItemStack form(SleeperItem item, boolean statue) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(SleeperBlock.RESTING, statue));
		return stack;
	}

	/** A stack of this kind that always places in the given pose. */
	public static ItemStack form(SleeperItem item, SleeperPose pose, boolean statue) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(SleeperBlock.POSE, pose).with(SleeperBlock.RESTING, statue));
		return stack;
	}

	/** Name with the form; a forced pose adds its suffix. */
	@Override
	public Component getName(ItemStack stack) {
		Component base = Component.translatable(getDescriptionId() + (isStatue(stack) ? ".statue" : ""));
		SleeperPose pose = forcedPose(stack);
		if (pose == null) {
			return base;
		}
		return Component.translatable("item.bubbas_reworked_mobs.sleeper.form", base,
				Component.translatable("item.bubbas_reworked_mobs.sleeper.pose." + pose.getSerializedName()));
	}
}
