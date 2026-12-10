// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import com.mojang.blaze3d.vertex.PoseStack;

import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.GolemSong;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Amethyst Golem renderer. */
public class AmethystGolemRenderer extends MobRenderer<AmethystGolem, AmethystGolemRenderState, AmethystGolemModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(BubbasWorldTweaks.id("amethyst_golem"), "main");
	private static final Identifier TEXTURE = BubbasWorldTweaks.id("textures/entity/amethyst_golem/amethyst_golem.png");
	private static final Identifier HIGHLIGHT = BubbasWorldTweaks.id("textures/entity/amethyst_golem/amethyst_golem_highlight.png");

	public AmethystGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new AmethystGolemModel(context.bakeLayer(LAYER)), 0.4F);
		this.addLayer(new HighlightLayer(this));
	}

	public static void initialize() {
		ModelLayerRegistry.registerModelLayer(LAYER, AmethystGolemModel::createBodyLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, AmethystGolems.AMETHYST_GOLEM, AmethystGolemRenderer::new);
	}

	@Override
	public Identifier getTextureLocation(AmethystGolemRenderState state) {
		return TEXTURE;
	}

	@Override
	public AmethystGolemRenderState createRenderState() {
		return new AmethystGolemRenderState();
	}

	@Override
	public void extractRenderState(AmethystGolem entity, AmethystGolemRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.dancing = entity.isDancing();
		state.recording = entity.isRecording();
		state.perform = entity.perform(partialTicks);
		state.waiting = entity.waiting(partialTicks);
		state.sinceNote = entity.tickCount - entity.noteTick() + partialTicks;
		state.noteGap = entity.noteGap();
		state.pitch = entity.lastNote() / (float) (GolemSong.NOTES - 1);
		state.prevPitch = entity.prevNote() / (float) (GolemSong.NOTES - 1);
		state.swayProgress = Math.clamp((entity.tickCount - entity.swayTick() + partialTicks) / entity.swayLength(), 0.0F, 1.0F);
		state.swaySide = entity.swayRight() ? 1.0F : -1.0F;
	}

	/** Unshaded crystal facet whites so front and side highlights stay crisp white. */
	private static class HighlightLayer extends RenderLayer<AmethystGolemRenderState, AmethystGolemModel> {
		HighlightLayer(RenderLayerParent<AmethystGolemRenderState, AmethystGolemModel> renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, AmethystGolemRenderState state, float yRot,
				float xRot) {
			if (state.isInvisible) {
				return;
			}
			collector.order(1).submitModel(this.getParentModel(), state, poseStack,
					RenderTypes.entityTranslucentEmissive(HIGHLIGHT), lightCoords,
					LivingEntityRenderer.getOverlayCoords(state, 0.0F), -1, null, state.outlineColor);
		}
	}
}
