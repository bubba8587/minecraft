// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.inventory;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;

/** Extra inventory rows: slot and pixel shifts every remapped vanilla number uses. */
public final class ExtraRows {
	private ExtraRows() {
	}

	public static final int ROWS = WorldTweaksTuning.INVENTORY_EXTRA_ROWS;
	public static final int SLOTS = ROWS * 9;
	public static final int PIXELS = ROWS * 18;
	/** Vanilla main-inventory size (hotbar + 3 rows) and offhand index. */
	public static final int VANILLA_SIZE = 36;
	public static final int VANILLA_OFFHAND = 40;
	public static final int SIZE = VANILLA_SIZE + SLOTS;
	public static final int OFFHAND = VANILLA_OFFHAND + SLOTS;
}
