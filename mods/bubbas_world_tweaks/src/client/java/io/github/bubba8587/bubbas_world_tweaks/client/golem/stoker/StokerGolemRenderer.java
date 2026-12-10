// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.stoker;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolems;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Stoker Golem renderer: body, the belly glow while lit, and what it carries. */
public class StokerGolemRenderer extends MobRenderer<StokerGolem, StokerGolemRenderState, StokerGolemModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(BubbasWorldTweaks.id("stoker_golem"), "main");
	public static final Identifier TEXTURE = BubbasWorldTweaks.id("textures/entity/stoker_golem/stoker_golem.png");
	public static final Identifier GLOW_TEXTURE = BubbasWorldTweaks.id("textures/entity/stoker_golem/stoker_golem_glow.png");

	public StokerGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new StokerGolemModel(context.bakeLayer(LAYER)), 0.45F);
		this.addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW_TEXTURE, (state, ageInTicks) -> state.glow,
				new StokerGolemModel(context.bakeLayer(LAYER)), RenderTypes::eyes, false));
		this.addLayer(new ItemInHandLayer<>(this));
	}

	public static void initialize() {
		ModelLayerRegistry.registerModelLayer(LAYER, StokerGolemModel::createBodyLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, StokerGolems.STOKER_GOLEM, StokerGolemRenderer::new);
	}

	@Override
	public Identifier getTextureLocation(StokerGolemRenderState state) {
		return TEXTURE;
	}

	@Override
	public StokerGolemRenderState createRenderState() {
		return new StokerGolemRenderState();
	}

	@Override
	public void extractRenderState(StokerGolem entity, StokerGolemRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
		state.stoking = entity.stoking(partialTicks);
		state.rummaging = entity.rummaging(partialTicks);
		state.glow = entity.glow(partialTicks);
		state.carrying = !entity.getMainHandItem().isEmpty();
	}
}
