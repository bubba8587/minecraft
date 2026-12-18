// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.client.mixin;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import io.github.bubba8587.bubbas_reworked_mobs.client.ghostly.GhostlyRendering;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Items a ghostly entity's layers submit (held items, a worn block): drawn see-through, whitened and emissive, without glint. */
@Mixin(SubmitNodeCollection.class)
abstract class GhostlyItemMixin {
	@Shadow
	public abstract void submitCustomGeometry(PoseStack poseStack, net.minecraft.client.renderer.rendertype.RenderType renderType,
			net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer renderer);

	@Shadow
	public abstract void submitItem(PoseStack poseStack, ItemDisplayContext displayContext, int lightCoords, int overlayCoords, int outlineColor,
			int[] tintLayers, ItemQuads quads, ItemStackRenderState.FoilType foilType);

	@Inject(method = "submitItem", at = @At("HEAD"), cancellable = true)
	private void brm$ghostlyItem(PoseStack poseStack, ItemDisplayContext displayContext, int light, int overlay, int outline, int[] tints, ItemQuads quads,
			ItemStackRenderState.FoilType foil, CallbackInfo ci) {
		if (!GhostlyRendering.layersGhostly() || quads.isEmpty()) {
			return;
		}
		ci.cancel();
		int whitened = GhostlyRendering.whiten(overlay);
		brm$submitAtlas(poseStack, TextureAtlas.LOCATION_ITEMS, quads.all(), light, whitened, tints);
		brm$submitAtlas(poseStack, TextureAtlas.LOCATION_BLOCKS, quads.all(), light, whitened, tints);
		if (outline != 0) {
			GhostlyRendering.setLayersGhostly(false);
			try {
				this.submitItem(poseStack, displayContext, light, overlay, outline, tints, new ItemQuads(quads.all(), List.of(), List.of()),
						ItemStackRenderState.FoilType.NONE);
			} finally {
				GhostlyRendering.setLayersGhostly(true);
			}
		}
	}

	private void brm$submitAtlas(PoseStack poseStack, Identifier atlas, List<BakedQuad> quads, int light, int overlay, int[] tints) {
		List<BakedQuad> onAtlas = quads.stream().filter(q -> q.materialInfo().sprite().atlasLocation().equals(atlas)).toList();
		if (onAtlas.isEmpty()) {
			return;
		}
		this.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(atlas), (pose, buffer) -> {
			QuadInstance instance = new QuadInstance();
			instance.setLightCoords(light);
			instance.setOverlayCoords(overlay);
			for (BakedQuad quad : onAtlas) {
				BakedQuad.MaterialInfo material = quad.materialInfo();
				int color = material.isTinted() && material.tintIndex() < tints.length ? tints[material.tintIndex()] : -1;
				instance.setColor(GhostlyRendering.tint(color));
				buffer.putBakedQuad(pose, quad, instance);
			}
		});
	}
}
