// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.world;

import io.github.bubba8587.bubbas_reworked_mobs.bogged.BoggedTuning;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess;
import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedAccess;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.skeleton.Bogged;

/**
 * Spawner and trial-spawner creepers, endermen, drowned and bogged stay vanilla (specs/creepers/senses-and-fuse.md).
 */
public final class SpawnerMobs {
	private SpawnerMobs() {
	}

	public static void stayVanilla(Entity entity) {
		if (entity instanceof CreeperAccess creeper) {
			creeper.brm$makeVanilla();
		} else if (entity instanceof EndermanAccess enderman) {
			enderman.brm$makeVanilla();
		} else if (entity instanceof DrownedAccess drowned) {
			drowned.brm$makeVanilla();
		} else if (entity instanceof Bogged bogged) {
			bogged.addTag(BoggedTuning.VANILLA_TAG);
		}
	}
}
