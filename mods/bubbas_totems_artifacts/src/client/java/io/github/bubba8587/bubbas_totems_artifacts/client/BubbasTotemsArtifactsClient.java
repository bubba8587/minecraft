// dte:C6,B16
package io.github.bubba8587.bubbas_totems_artifacts.client;

import io.github.bubba8587.bubbas_totems_artifacts.client.keeping.KeepingEffect;
import io.github.bubba8587.bubbas_totems_artifacts.client.talisman.GraveTalismanGlow;

import net.fabricmc.api.ClientModInitializer;

public class BubbasTotemsArtifactsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Grave Talisman: glow level worked out on the client, read by the item model.
		GraveTalismanGlow.initialize();

		// Echoes: drawn as their carrier (the ghostly look is Reworked Mobs' shared layer).
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
				io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner.ECHO,
				io.github.bubba8587.bubbas_totems_artifacts.client.echo.EchoRenderer::new);

		// Totem of Unending: its glint.
		net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
				io.github.bubba8587.bubbas_totems_artifacts.thebeginning.UnendingParticles.GLINT, UnendingParticle.Provider::new);

		// Totem of Keeping: the totem animation on respawn after a kept death.
		KeepingEffect.initialize();

		// Chisel: runes drawn on their faces.
		io.github.bubba8587.bubbas_totems_artifacts.client.chisel.RuneRenderer.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.client.chisel.RuneParticles.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.client.chisel.RunePickerScreen.initialize();

		// Totem of Clear Skies: the server's dry areas, so rain and snow aren't drawn there.
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
				io.github.bubba8587.bubbas_totems_artifacts.skies.ClearSkies.AreasPayload.TYPE,
				(payload, context) -> {
					var lvl = context.client().level;
					if (lvl != null) {
						io.github.bubba8587.bubbas_totems_artifacts.skies.ClearSkies.received(payload, lvl.getGameTime());
					}
				});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
				(handler, client) -> io.github.bubba8587.bubbas_totems_artifacts.skies.ClearSkies.clearClient());
	}
}
