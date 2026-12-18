// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.bubba8587.bubbas_reworked_mobs.client.ghostly.GhostlyRendering;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Ghostly entities' equipment (armour, elytra, mob armour): drawn like the body, see-through, whitened and emissive. */
@Mixin(EquipmentLayerRenderer.class)
abstract class GhostlyArmorMixin {
	private static final String RENDER_LAYERS = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I";

	/** The next ghostly layer was enchanted: its glint follows as a separate pass. */
	@Unique
	private boolean brm$ghostGlint;

	@WrapOperation(method = RENDER_LAYERS, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private RenderType brm$ghostlyLayer(Identifier texture, Operation<RenderType> original, @Local(argsOnly = true) Object state) {
		return GhostlyRendering.isGhostly(state) ? RenderTypes.entityTranslucentEmissive(texture) : original.call(texture);
	}

	@WrapOperation(method = RENDER_LAYERS, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCullGlint(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private RenderType brm$ghostlyGlintLayer(Identifier texture, Operation<RenderType> original, @Local(argsOnly = true) Object state) {
		if (!GhostlyRendering.isGhostly(state)) {
			return original.call(texture);
		}
		this.brm$ghostGlint = true;
		return RenderTypes.entityTranslucentEmissive(texture);
	}

	@WrapOperation(method = RENDER_LAYERS, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorTrim(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private RenderType brm$ghostlyTrim(Identifier texture, boolean decal, Operation<RenderType> original, @Local(argsOnly = true) Object state) {
		return GhostlyRendering.isGhostly(state) ? RenderTypes.entityTranslucentEmissive(texture) : original.call(texture, decal);
	}

	@WrapOperation(method = RENDER_LAYERS, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"))
	private void brm$ghostlySubmit(OrderedSubmitNodeCollector collector, @SuppressWarnings("rawtypes") Model model, Object state, PoseStack poseStack,
			RenderType type, int light, int overlay, int color, @Nullable UvMapping uv, int outline, Operation<Void> original) {
		if (!GhostlyRendering.isGhostly(state) || type == RenderTypes.trimmedArmorGlint()) {
			original.call(collector, model, state, poseStack, type, light, overlay, color, uv, outline);
			return;
		}
		original.call(collector, model, state, poseStack, type, light, GhostlyRendering.whiten(overlay), GhostlyRendering.tint(color), uv, outline);
		if (this.brm$ghostGlint) {
			this.brm$ghostGlint = false;
			original.call(collector, model, state, poseStack, RenderTypes.trimmedArmorGlint(), light, OverlayTexture.NO_OVERLAY, -1, null, 0);
		}
	}
}
