// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.glimmer;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.GlimmerEntity;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.Glimmers;
import net.minecraft.client.model.animal.allay.AllayModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/** Renders The Glimmer using the Allay model, shifting from pale yellow-white (moving) to vivid yellow across 3 settled stages. */
public class GlimmerRenderer extends MobRenderer<GlimmerEntity, GlimmerRenderState, AllayModel> {
	private static final Identifier[] STAGE_TEXTURES = {
			BubbasWorldTweaks.id("textures/entity/glimmer/glimmer_stage0.png"),
			BubbasWorldTweaks.id("textures/entity/glimmer/glimmer_stage1.png"),
			BubbasWorldTweaks.id("textures/entity/glimmer/glimmer_stage2.png"),
			BubbasWorldTweaks.id("textures/entity/glimmer/glimmer_stage3.png")
	};

	public GlimmerRenderer(EntityRendererProvider.Context context) {
		super(context, new AllayModel(context.bakeLayer(ModelLayers.ALLAY)), 0.35F);
	}

	public static void initialize() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Glimmers.GLIMMER, GlimmerRenderer::new);
	}

	@Override
	public GlimmerRenderState createRenderState() {
		return new GlimmerRenderState();
	}

	@Override
	public void extractRenderState(GlimmerEntity entity, GlimmerRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.lightStage = entity.lightStage();
		state.isDancing = false;
		state.isSpinning = false;
		state.holdingAnimationProgress = 0.0F;
	}

	@Override
	public Identifier getTextureLocation(GlimmerRenderState state) {
		int idx = Math.max(0, Math.min(STAGE_TEXTURES.length - 1, state.lightStage));
		return STAGE_TEXTURES[idx];
	}

	@Override
	protected int getBlockLightLevel(GlimmerEntity entity, BlockPos pos) {
		return 15;
	}
}
