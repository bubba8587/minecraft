// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.drowned;

import net.minecraft.world.entity.monster.zombie.Drowned;

/** Implemented on every vanilla {@link Drowned} by {@code DrownedMixin}: its {@link DrownedMind}. */
public interface DrownedAccess {
	DrownedMind brm$mind();

	/** Turns the rework off for this drowned for good (saved as {@code bubbas_reworked_mobs:vanilla}). */
	void brm$makeVanilla();

	boolean brm$isVanilla();

	static DrownedMind mind(Drowned drowned) {
		return ((DrownedAccess) drowned).brm$mind();
	}
}
