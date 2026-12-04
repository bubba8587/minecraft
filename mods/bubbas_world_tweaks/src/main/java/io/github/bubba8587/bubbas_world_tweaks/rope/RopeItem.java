// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.rope;

import net.minecraft.world.item.Item;

/** Coil of Rope or Swinging Vine crafted at a Loom and anchored to Tripwire Hooks (or Leaves for vines). */
public class RopeItem extends Item {
	private final boolean vine;

	public RopeItem(boolean vine, Properties properties) {
		super(properties);
		this.vine = vine;
	}

	public boolean isVine() {
		return this.vine;
	}
}
