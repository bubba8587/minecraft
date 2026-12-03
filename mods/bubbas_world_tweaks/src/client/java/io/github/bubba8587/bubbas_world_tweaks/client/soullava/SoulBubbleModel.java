// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.client.soullava;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Blobby multi-lobe model for rising Soulfire bubbles. */
public class SoulBubbleModel extends EntityModel<EntityRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(BubbasWorldTweaks.id("soul_bubble"), "main");

	public SoulBubbleModel(ModelPart root) {
		super(root);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// Core wide cushion (22x12x22 px = ~1.375 x 0.75 x 1.375 blocks)
		root.addOrReplaceChild("core",
				CubeListBuilder.create().texOffs(0, 0).addBox(-11.0F, 2.0F, -11.0F, 22.0F, 12.0F, 22.0F),
				PartPose.ZERO);
		// Upper dome cap so the bubble looks rounded and blobby
		root.addOrReplaceChild("cap",
				CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, 0.0F, -8.0F, 16.0F, 16.0F, 16.0F),
				PartPose.ZERO);
		// Soft lower bulge
		root.addOrReplaceChild("belly",
				CubeListBuilder.create().texOffs(0, 0).addBox(-9.0F, 4.0F, -9.0F, 18.0F, 11.0F, 18.0F),
				PartPose.ZERO);
		return LayerDefinition.create(mesh, 16, 16);
	}
}
