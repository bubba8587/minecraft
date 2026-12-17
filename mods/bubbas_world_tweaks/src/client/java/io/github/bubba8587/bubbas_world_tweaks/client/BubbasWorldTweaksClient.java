// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.client.golem.AmethystGolemRenderer;
import io.github.bubba8587.bubbas_world_tweaks.client.golem.scuttler.ScuttlerGolemRenderer;
import io.github.bubba8587.bubbas_world_tweaks.client.golem.tether.TetherGolemRenderer;
import io.github.bubba8587.bubbas_world_tweaks.client.glimmer.GlimmerRenderer;
import io.github.bubba8587.bubbas_world_tweaks.client.golem.stoker.StokerGolemRenderer;
import io.github.bubba8587.bubbas_world_tweaks.client.rope.RopeAnchorRenderer;
import io.github.bubba8587.bubbas_world_tweaks.lava.LavaGeysers;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import io.github.bubba8587.bubbas_world_tweaks.lava.ModParticles;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.resources.model.sprite.Material;

public class BubbasWorldTweaksClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ParticleProviderRegistry.getInstance().register(ModParticles.LAVA_BUBBLE, LavaBubbleParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.SOUL_LAVA_BUBBLE, LavaBubbleParticle.Provider::soul);
		ParticleProviderRegistry.getInstance().register(ModParticles.LAVA_GEYSER_PLUME, LavaGeyserPlumeParticle.Provider::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, LavaGeysers.LAVA_GEYSER, NoopRenderer::new);
		FluidRenderingRegistry.register(SoulfireLava.STILL, new FluidModel.Unbaked(
				new Material(BubbasWorldTweaks.id("block/soulfire_lava_still")),
				new Material(BubbasWorldTweaks.id("block/soulfire_lava_flow")),
				null, null));
		AmethystGolemRenderer.initialize();
		ScuttlerGolemRenderer.initialize();
		StokerGolemRenderer.initialize();
		TetherGolemRenderer.initialize();
		RopeAnchorRenderer.initialize();
		net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(
				java.util.List.of(net.minecraft.client.color.block.BlockTintSources.foliage()), io.github.bubba8587.bubbas_world_tweaks.rope.Ropes.HANGING_VINE);
		GlimmerRenderer.initialize();
		io.github.bubba8587.bubbas_world_tweaks.client.brewing.BrewingBookClient.initialize();
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			io.github.bubba8587.bubbas_world_tweaks.rope.RopeSwingPhysics.clearClient();
			io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherLead.clearClient();
		});
	}
}
