// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_reworked_mobs.api.Ghostly;
import io.github.bubba8587.bubbas_reworked_mobs.client.ghostly.GhostlyRendering;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ghostly entities (api/Ghostly): lit from within, the body drawn see-through, whitened and emissive; layers flagged for gear. */
@Mixin(LivingEntityRenderer.class)
abstract class GhostlyRenderMixin<T extends LivingEntity, S extends LivingEntityRenderState> {
	@Shadow
	public abstract Identifier getTextureLocation(S state);

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("TAIL"))
	private void brm$ghostlyState(T entity, S state, float partialTicks, CallbackInfo ci) {
		boolean ghostly = Ghostly.isGhostly(entity);
		state.setData(GhostlyRendering.GHOSTLY, ghostly ? Boolean.TRUE : null);
		if (ghostly) {
			state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
		}
	}

	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getRenderType(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;ZZZ)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private RenderType brm$ghostlyType(LivingEntityRenderer<?, ?, ?> self, LivingEntityRenderState state, boolean bodyVisible, boolean forceTransparent,
			boolean glowing, Operation<RenderType> original) {
		if (bodyVisible && state.getData(GhostlyRendering.GHOSTLY) != null) {
			@SuppressWarnings("unchecked")
			S typed = (S) state;
			return RenderTypes.entityTranslucentEmissive(getTextureLocation(typed));
		}
		return original.call(self, state, bodyVisible, forceTransparent, glowing);
	}

	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"))
	private void brm$ghostlyBody(SubmitNodeCollector collector, @SuppressWarnings("rawtypes") Model model, Object state, PoseStack poseStack, RenderType type,
			int light, int overlay, int tint, @Nullable UvMapping uv, int outline, Operation<Void> original) {
		if (!GhostlyRendering.isGhostly(state)) {
			original.call(collector, model, state, poseStack, type, light, overlay, tint, uv, outline);
			return;
		}
		original.call(collector, model, state, poseStack, type, light, GhostlyRendering.whiten(overlay), GhostlyRendering.tint(tint), uv, outline);
	}

	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/EntityRenderState;FF)V"))
	private void brm$ghostlyLayers(RenderLayer<?, ?> layer, PoseStack poseStack, SubmitNodeCollector collector, int light, EntityRenderState state, float yRot,
			float xRot, Operation<Void> original) {
		if (!GhostlyRendering.isGhostly(state)) {
			original.call(layer, poseStack, collector, light, state, yRot, xRot);
			return;
		}
		GhostlyRendering.setLayersGhostly(true);
		try {
			original.call(layer, poseStack, collector, light, state, yRot, xRot);
		} finally {
			GhostlyRendering.setLayersGhostly(false);
		}
	}
}
