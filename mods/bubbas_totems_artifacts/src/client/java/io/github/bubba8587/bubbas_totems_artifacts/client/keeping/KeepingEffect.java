// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.keeping;

import io.github.bubba8587.bubbas_totems_artifacts.keeping.Keeping;
import net.minecraft.core.particles.ParticleTypes;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Respawn after a kept death: the totem moment with the Totem of Keeping (specs/totems-artifacts/keeping.md "Effect").
 */
public final class KeepingEffect {
	private KeepingEffect() {
	}

	public static void initialize() {
		ClientPlayNetworking.registerGlobalReceiver(Keeping.KeptPayload.TYPE, (payload, context) -> {
			var mc = context.client();
			if (mc.player != null) {
				mc.particleEngine.createTrackingEmitter(mc.player, ParticleTypes.TOTEM_OF_UNDYING, 30);
				mc.player.displayItemActivation(Keeping.KeptPayload.shown());
			}
		});
	}
}
