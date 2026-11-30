// dte:A2,A4,B15
package io.github.bubba8587.refmod.blockstate;

import java.util.Set;

import io.github.bubba8587.refmod.network.ExtraStatesHandshake;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The {@code synthetic} property on chosen vanilla ores, for item-keyed drops (specs/reference-projects.md 18). Touches
 * no registry.
 */
public final class SyntheticOre {
	public static final BooleanProperty SYNTHETIC = BooleanProperty.create("synthetic");

	/** Block ids (as in {@code BlockBehaviour.Properties#setId}) that get the property. */
	public static final Set<String> BLOCK_IDS = Set.of("minecraft:deepslate_diamond_ore");

	private SyntheticOre() {
	}

	public static boolean isSynthetic(BlockState state) {
		return state.getValueOrElse(SYNTHETIC, false);
	}

	public static void initialize() {
		ExtraStatesHandshake.initialize();
	}
}
