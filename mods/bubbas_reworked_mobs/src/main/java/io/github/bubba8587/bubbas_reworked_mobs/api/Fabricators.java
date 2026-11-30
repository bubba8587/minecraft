// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.api;

import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorMobs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Public hook for the Ancient Fabricators (specs/mob-factory/running.md). Stable: add, don't change. */
public final class Fabricators {
	private Fabricators() {
	}

	/** Whether this is a Fabricator mob still deactivated (limp, no AI, waiting to be teleported). */
	public static boolean isDeactivated(Entity entity) {
		return entity instanceof LivingEntity living && FabricatorMobs.isDeactivated(living);
	}
}
