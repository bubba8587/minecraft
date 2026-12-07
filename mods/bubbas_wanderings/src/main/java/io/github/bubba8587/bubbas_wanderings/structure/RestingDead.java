// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;

import net.fabricmc.loader.api.FabricLoader;

/** Reworked Mobs' resting dead (a sleeper that never wakes), when that mod is installed; nothing without it. */
public final class RestingDead {
	private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("bubbas_reworked_mobs");

	private RestingDead() {
	}

	public static boolean available() {
		return LOADED;
	}

	/** A resting skeleton lying at {@code pos} with its head toward {@code facing}; false without Reworked Mobs. */
	public static boolean place(LevelAccessor level, BlockPos pos, Direction facing, Map<EquipmentSlot, ItemStack> gear) {
		if (!LOADED) {
			return false;
		}
		try {
			return Hook.place(level, pos, facing, gear);
		} catch (LinkageError e) {
			return false;
		}
	}

	/** The only class that touches Reworked Mobs; loaded only when it is installed. */
	private static final class Hook {
		static boolean place(LevelAccessor level, BlockPos pos, Direction facing, Map<EquipmentSlot, ItemStack> gear) {
			return io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.placeRestingSleeper(level, pos, facing, gear);
		}
	}
}
