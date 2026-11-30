// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.display;

import net.minecraft.util.StringRepresentable;

/** How a displayed item sits (blockstate {@code placement}); {@code facing} is the side its front shows to. */
public enum DisplayPlacement implements StringRepresentable {
	/** Lying flat on the floor, grip toward {@code facing}. */
	GROUND("ground"),
	/** Mostly sunk into the block below, the grip sticking up at an angle. Needs a shovel to take. */
	BURIED("buried"),
	/** Hung flat on the wall behind it. */
	WALL("wall"),
	/** Planted point-down, upright. */
	STUCK("stuck");

	private final String name;

	DisplayPlacement(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
