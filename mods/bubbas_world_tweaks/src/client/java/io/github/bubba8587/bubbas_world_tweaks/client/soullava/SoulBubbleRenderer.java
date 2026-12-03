// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.client.soullava;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulBubble;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Renders rising Soulfire bubbles with a gentle squash/stretch wobble and full-bright cyan glow. */
public class SoulBubbleRenderer extends EntityRenderer<SoulBubble, EntityRenderState> {
	private static final Identifier TEXTURE = BubbasWorldTweaks.id("textures/entity/soul_bubble.png");
	private static final int FULL_BRIGHT = 0x00F000F0;
	private final SoulBubbleModel model;

	public SoulBubbleRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.model = new SoulBubbleModel(context.bakeLayer(SoulBubbleModel.LAYER));
		this.shadowRadius = 0.0F;
	}

	public static void initialize() {
		ModelLayerRegistry.registerModelLayer(SoulBubbleModel.LAYER, SoulBubbleModel::createBodyLayer);
		EntityRenderers.register(SoulfireLava.BUBBLE_ENTITY, SoulBubbleRenderer::new);
	}

	@Override
	public EntityRenderState createRenderState() {
		return new EntityRenderState();
	}

	@Override
	public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		float wobble = Mth.sin(state.ageInTicks * 0.22F) * 0.06F;
		float xz = 1.0F + wobble;
		float y = 1.0F - wobble * 0.85F;
		poseStack.translate(0.0, 1.0, 0.0);
		poseStack.scale(xz, -y, xz);
		collector.submitModel(this.model, state, poseStack, RenderTypes.entityTranslucentEmissive(TEXTURE),
				FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
