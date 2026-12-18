// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.api;

import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulBurning;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.phasing.Phasing;
import net.minecraft.world.entity.LivingEntity;

/** Soulfire reset hook (specs/soulfire.md). Stable: add, don't change. */
public final class Soulfire {
	private Soulfire() {
	}

	/** Clears Phasing, Soulfire burning, and fire on an entity. */
	public static void extinguish(LivingEntity entity) {
		Phasing.clear(entity);
		SoulBurning.clear(entity);
		entity.clearFire();
	}
}
