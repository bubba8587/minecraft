// dte:C1,C6,B22
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.List;

import net.minecraft.world.item.DyeColor;

/** Haunted camps' rules with no world in them (specs/monster-camps/haunted.md). */
public final class HauntedCampRules {
	/** One layer of the haunted banner: a vanilla banner pattern (its id path) and its dye. */
	public record Layer(String pattern, DyeColor color) {
	}

	/** The haunted banner's field. */
	public static final DyeColor BASE = DyeColor.WHITE;
	/** The haunted banner's layers, bottom first: The Beginning seen from above, a ring with four spokes. */
	public static final List<Layer> LAYERS = List.of(
			new Layer("straight_cross", DyeColor.GRAY),
			new Layer("circle", DyeColor.GRAY),
			new Layer("flower", DyeColor.WHITE));

	/** What turning haunted leaves a camp with. */
	public record Outcome(boolean armed, boolean spawned) {
	}

	private HauntedCampRules() {
	}

	/** Whether a camp's fire quiets it: a lit campfire does, unless the camp is haunted. */
	public static boolean quieted(boolean fireLit, boolean haunted) {
		return fireLit && !haunted;
	}

	/** A camp turning haunted: whether it is armed, and whether its roster still counts as out. */
	public static Outcome haunt(boolean armed, boolean spawned, boolean rosterGone, int bannersPlaced) {
		boolean nowArmed = armed || bannersPlaced > 0;
		return new Outcome(nowArmed, spawned && !(nowArmed && rosterGone));
	}

	/** Whether a banner counts as a camp's key: its kind's, or (once camps haunt) the haunted banner. */
	public static boolean isKey(boolean kindBanner, boolean hauntedBanner, boolean awakened) {
		return kindBanner || awakened && hauntedBanner;
	}
}
