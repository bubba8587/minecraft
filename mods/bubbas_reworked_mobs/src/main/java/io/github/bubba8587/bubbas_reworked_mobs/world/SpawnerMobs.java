// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.world;

import io.github.bubba8587.bubbas_reworked_mobs.bogged.BoggedTuning;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess;
import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedAccess;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.skeleton.Bogged;

/**
 * Mobs from spawners and trial spawners stay vanilla (owner: "spawners should spawn vanilla mobs, for now"): creepers,
 * endermen, drowned and bogged. Called from their finalizeSpawn, and from the spawner's entity load for spawn data with
 * custom fields, which vanilla spawns without a finalizeSpawn.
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
