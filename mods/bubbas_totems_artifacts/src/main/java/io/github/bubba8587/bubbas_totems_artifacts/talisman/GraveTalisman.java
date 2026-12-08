// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.talisman;

import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import io.github.bubba8587.bubbas_totems_artifacts.compat.SleeperHook;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Grave Talisman. */
public final class GraveTalisman {
	public static final int OFF = 0;
	public static final int FAINT = 1;
	public static final int BRIGHT = 2;
	public static final int BRIGHTEST = 3;

	private GraveTalisman() {
	}

	/** Glow level (OFF..BRIGHTEST) for the squared distance to the closest undead. */
	public static int glowLevel(double distanceSqr) {
		if (distanceSqr <= TotemsTuning.TALISMAN_BRIGHTEST_WITHIN * TotemsTuning.TALISMAN_BRIGHTEST_WITHIN) {
			return BRIGHTEST;
		}
		if (distanceSqr <= TotemsTuning.TALISMAN_BRIGHT_WITHIN * TotemsTuning.TALISMAN_BRIGHT_WITHIN) {
			return BRIGHT;
		}
		return distanceSqr <= TotemsTuning.TALISMAN_RANGE * TotemsTuning.TALISMAN_RANGE ? FAINT : OFF;
	}

	/** Squared distance from centre to the closest undead within range. */
	public static double nearestUndeadSqr(Level level, Vec3 centre, double range) {
		double rangeSqr = range * range;
		double best = SleeperHook.get().nearestSleeperSqr(level, centre, range);
		for (Entity entity : level.getEntities((Entity) null, new AABB(centre, centre).inflate(range),
				EntitySelector.ENTITY_STILL_ALIVE.and(e -> e.is(EntityTypeTags.UNDEAD)))) {
			double d = centre.distanceToSqr(entity.getBoundingBox().getCenter());
			if (d <= rangeSqr && d < best) {
				best = d;
			}
		}
		return best;
	}

	/** The glow level a talisman held at centre shows right now. */
	public static int glowAt(Level level, Vec3 centre) {
		return glowLevel(nearestUndeadSqr(level, centre, TotemsTuning.TALISMAN_RANGE));
	}
}
