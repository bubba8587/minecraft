// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.GolemSong;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Amethyst Golem renderer: one baked model per look, swapped per golem like vanilla's salmon sizes. */
public class AmethystGolemRenderer extends MobRenderer<AmethystGolem, AmethystGolemRenderState, AmethystGolemModel> {
	private final Map<AmethystGolemLook, AmethystGolemModel> models = new EnumMap<>(AmethystGolemLook.class);

	public AmethystGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new AmethystGolemModel(context.bakeLayer(AmethystGolemLook.CROWNED.layer)), 0.4F);
		for (AmethystGolemLook look : AmethystGolemLook.values()) {
			this.models.put(look, look == AmethystGolemLook.CROWNED ? this.model : new AmethystGolemModel(context.bakeLayer(look.layer)));
		}
		this.addLayer(new HighlightLayer(this));
	}

	public static void initialize() {
		for (AmethystGolemLook look : AmethystGolemLook.values()) {
			ModelLayerRegistry.registerModelLayer(look.layer, look.geometry);
		}
		EntityRenderers.register(AmethystGolems.AMETHYST_GOLEM, AmethystGolemRenderer::new);
	}

	@Override
	public void submit(AmethystGolemRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		this.model = this.models.get(state.look);
		super.submit(state, poseStack, collector, camera);
	}

	@Override
	public Identifier getTextureLocation(AmethystGolemRenderState state) {
		return state.look.texture;
	}

	@Override
	public AmethystGolemRenderState createRenderState() {
		return new AmethystGolemRenderState();
	}

	@Override
	public void extractRenderState(AmethystGolem entity, AmethystGolemRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.look = AmethystGolemLook.of(entity.getCustomName());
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
					RenderTypes.entityTranslucentEmissive(state.look.highlight), lightCoords,
					LivingEntityRenderer.getOverlayCoords(state, 0.0F), -1, null, state.outlineColor);
		}
	}
}
