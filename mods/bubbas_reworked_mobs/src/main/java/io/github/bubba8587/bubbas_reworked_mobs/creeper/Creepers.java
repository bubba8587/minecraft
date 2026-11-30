// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.creeper;

import net.minecraft.world.entity.monster.Creeper;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Wiring for the watcher creeper (specs/creepers/README.md): attacks startle it; the per-player watcher spawner ticks. */
public final class Creepers {
	private Creepers() {
	}

	public static void initialize() {
		java.util.Objects.requireNonNull(WatcherSpawning.WATCHER_FOR); // registers the attachment now
		java.util.Objects.requireNonNull(CreeperPillar.CARRIED);
		// A carried pillar block is set down when it dies, explodes, despawns or leaves.
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Creeper creeper && creeper.hasAttached(CreeperPillar.CARRIED)) {
				CreeperPillar.putDown(creeper, null);
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			var reason = entity.getRemovalReason();
			if (entity instanceof Creeper creeper && reason != null && reason.shouldDestroy() && creeper.hasAttached(CreeperPillar.CARRIED)) {
				CreeperPillar.putDown(creeper, null);
			}
		});
		// Damage with an attacker behind it startles it.
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseTaken, taken, blocked) -> {
			if (entity instanceof Creeper creeper && source.getEntity() != null && CreeperMind.active(creeper) && !((CreeperAccess) creeper).brm$isVanilla()) {
				CreeperAccess.mind(creeper).attacked(source.getEntity(), source.getDirectEntity(), creeper.level().getGameTime());
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(WatcherSpawning::tick);
	}
}
