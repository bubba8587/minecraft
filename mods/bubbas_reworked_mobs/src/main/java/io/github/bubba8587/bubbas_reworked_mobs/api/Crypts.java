// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.api;

import java.util.List;
import java.util.Map;

import io.github.bubba8587.bubbas_reworked_mobs.display.DisplayPlacement;
import io.github.bubba8587.bubbas_reworked_mobs.display.LootDisplayBlock;
import io.github.bubba8587.bubbas_reworked_mobs.display.LootDisplayBlockEntity;
import io.github.bubba8587.bubbas_reworked_mobs.grave.CryptYardPiece;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import io.github.bubba8587.bubbas_reworked_mobs.undead.SleeperPose;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlock;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import org.jspecify.annotations.Nullable;

/**
 * Public hook for other mods' crypt attachments, sleepers and loot displays (specs/graveyards.md). Stable: add, don't
 * change.
 */
public final class Crypts {
	/** Something built beside a noble crypt, behind its far wall. */
	public interface NobleAttachment {
		/**
		 * The piece to add for the noble crypt whose far wall's middle (floor height, in the wall) is {@code farWall};
		 * the crypt runs north of it (toward -z). Null for none (a chance roll from {@code cryptSeed}).
		 */
		@Nullable StructurePiece attach(long cryptSeed, BlockPos farWall);
	}

	private static volatile @Nullable NobleAttachment noble;

	private Crypts() {
	}

	/** Sets the one noble-crypt attachment (last caller wins). */
	public static void setNobleAttachment(@Nullable NobleAttachment attachment) {
		noble = attachment;
	}

	/** The extra pieces for this crypt yard (none without an attachment or a noble crypt). */
	public static List<StructurePiece> attachments(CryptYardPiece piece) {
		NobleAttachment attachment = noble;
		BlockPos wall = piece.nobleFarWall();
		if (attachment == null || wall == null) {
			return List.of();
		}
		StructurePiece extra = attachment.attach(piece.seed(), wall);
		return extra == null ? List.of() : List.of(extra);
	}

	/** Puts {@code stack} on display lying on the floor at {@code pos} (worldgen or live). */
	public static boolean placeDisplay(LevelAccessor level, BlockPos pos, Direction facing, ItemStack stack) {
		return display(level, pos, facing, stack, DisplayPlacement.GROUND);
	}

	/** Puts {@code stack} (a weapon or tool) on display planted point-down, upright, at {@code pos} (worldgen or live). */
	public static boolean placeStuckDisplay(LevelAccessor level, BlockPos pos, Direction facing, ItemStack stack) {
		return display(level, pos, facing, stack, DisplayPlacement.STUCK);
	}

	/** Whether this block state is a loot display block. */
	public static boolean isDisplay(net.minecraft.world.level.block.state.BlockState state) {
		return state.is(ModBlocks.LOOT_DISPLAY);
	}

	/** The item on a loot display at {@code pos}, or {@link ItemStack#EMPTY} if there is none. */
	public static ItemStack displayedItem(LevelAccessor level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof LootDisplayBlockEntity display ? display.getItem() : ItemStack.EMPTY;
	}

	/** Removes a loot display at {@code pos} without dropping its item. */
	public static boolean clearDisplay(LevelAccessor level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof LootDisplayBlockEntity display) {
			display.takeItem();
			level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			return true;
		}
		return false;
	}

	private static boolean display(LevelAccessor level, BlockPos pos, Direction facing, ItemStack stack, DisplayPlacement placement) {
		level.setBlock(pos, ModBlocks.LOOT_DISPLAY.defaultBlockState().setValue(LootDisplayBlock.PLACEMENT, placement)
				.setValue(LootDisplayBlock.FACING, facing), Block.UPDATE_CLIENTS);
		if (level.getBlockEntity(pos) instanceof LootDisplayBlockEntity display) {
			display.setItem(stack);
			return true;
		}
		return false;
	}

	/** A sitting skeleton sleeper at {@code pos} facing {@code facing}, wearing {@code gear} (worldgen or live). */
	public static boolean placeSittingSleeper(LevelAccessor level, BlockPos pos, Direction facing, Map<EquipmentSlot, ItemStack> gear) {
		level.setBlock(pos, ModBlocks.sleeper(UndeadVariant.SKELETON).defaultBlockState().setValue(SleeperBlock.POSE, SleeperPose.SITTING)
				.setValue(SleeperBlock.FACING, facing), Block.UPDATE_CLIENTS);
		if (level.getBlockEntity(pos) instanceof SleeperBlockEntity sleeper) {
			gear.forEach(sleeper::setGear);
			return true;
		}
		return false;
	}

	/** One of the resting dead: a skeleton lying at {@code pos} facing {@code facing} that never wakes, wearing {@code gear} (worldgen or live). */
	public static boolean placeRestingSleeper(LevelAccessor level, BlockPos pos, Direction facing, Map<EquipmentSlot, ItemStack> gear) {
		return placeRestingSleeper(level, pos, facing, SleeperPose.LYING, gear);
	}

	/** One of the resting dead in the given pose: a skeleton at {@code pos} facing {@code facing} that never wakes, wearing {@code gear} (worldgen or live). */
	public static boolean placeRestingSleeper(LevelAccessor level, BlockPos pos, Direction facing, SleeperPose pose, Map<EquipmentSlot, ItemStack> gear) {
		level.setBlock(pos, ModBlocks.sleeper(UndeadVariant.SKELETON).defaultBlockState().setValue(SleeperBlock.POSE, pose)
				.setValue(SleeperBlock.FACING, facing).setValue(SleeperBlock.RESTING, true), Block.UPDATE_CLIENTS);
		if (level.getBlockEntity(pos) instanceof SleeperBlockEntity sleeper) {
			gear.forEach(sleeper::setGear);
			return true;
		}
		return false;
	}
}
