// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.Map;

import io.github.bubba8587.bubbas_reworked_mobs.api.Crypts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;

/** Reworked Mobs' resting dead (a sleeper that never wakes). */
public final class RestingDead {
	private RestingDead() {
	}

	/** A resting skeleton lying at {@code pos} with its head toward {@code facing}; false if it can't be placed. */
	public static boolean place(LevelAccessor level, BlockPos pos, Direction facing, Map<EquipmentSlot, ItemStack> gear) {
		return Crypts.placeRestingSleeper(level, pos, facing, gear);
	}
}
