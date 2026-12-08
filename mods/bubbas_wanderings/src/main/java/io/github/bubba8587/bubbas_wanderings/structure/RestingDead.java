// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.Map;

import io.github.bubba8587.bubbas_reworked_mobs.api.Crypts;
import io.github.bubba8587.bubbas_reworked_mobs.undead.SleeperPose;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;

/** Reworked Mobs' resting dead (a sleeper that never wakes). */
public final class RestingDead {
	private RestingDead() {
	}

	/** A resting skeleton at {@code pos} facing {@code facing}, sitting, lying or face down by {@code roll} (0..1, equal thirds); false if it can't be placed. */
	public static boolean place(LevelAccessor level, BlockPos pos, Direction facing, float roll, Map<EquipmentSlot, ItemStack> gear) {
		SleeperPose[] poses = {SleeperPose.SITTING, SleeperPose.LYING, SleeperPose.PRONE};
		return Crypts.placeRestingSleeper(level, pos, facing, poses[Math.min(poses.length - 1, (int) (roll * poses.length))], gear);
	}
}
