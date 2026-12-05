// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.advancement;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;

/** The advancement for being hit by your own thrown trident. */
public final class OwnTrident {
	private OwnTrident() {
	}

	public static void initialize() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> award(entity, source));
		ServerLivingEntityEvents.AFTER_DEATH.register(OwnTrident::award);
	}

	private static void award(LivingEntity entity, DamageSource source) {
		if (entity instanceof ServerPlayer player && source.getDirectEntity() instanceof ThrownTrident trident && trident.getOwner() == player) {
			EventTrigger.award(player, "own_trident");
		}
	}
}
