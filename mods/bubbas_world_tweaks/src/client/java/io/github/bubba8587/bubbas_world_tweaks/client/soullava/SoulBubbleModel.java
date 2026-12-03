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

/** Rising Soulfire bubble: a stepped octagonal dome, 22 px wide and 16 tall. */
public class SoulBubbleModel extends EntityModel<EntityRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(BubbasWorldTweaks.id("soul_bubble"), "main");

	public SoulBubbleModel(ModelPart root) {
		super(root);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// Stepped octagonal dome (boxes from tools-local/make_soulfire_lava_textures.py --java)
		root.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 2.0F, 8.0F), PartPose.ZERO);
		root.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(32, 0).addBox(4.0F, 0.0F, -4.0F, 2.0F, 2.0F, 8.0F), PartPose.ZERO);
		root.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(52, 0).addBox(-6.0F, 0.0F, -4.0F, 2.0F, 2.0F, 8.0F), PartPose.ZERO);
		root.addOrReplaceChild("b3", CubeListBuilder.create().texOffs(72, 0).addBox(-4.0F, 0.0F, 4.0F, 8.0F, 2.0F, 2.0F), PartPose.ZERO);
		root.addOrReplaceChild("b4", CubeListBuilder.create().texOffs(92, 0).addBox(-4.0F, 0.0F, -6.0F, 8.0F, 2.0F, 2.0F), PartPose.ZERO);
		root.addOrReplaceChild("b5", CubeListBuilder.create().texOffs(0, 10).addBox(-6.0F, 2.0F, -6.0F, 12.0F, 2.0F, 12.0F), PartPose.ZERO);
		root.addOrReplaceChild("b6", CubeListBuilder.create().texOffs(48, 10).addBox(6.0F, 2.0F, -6.0F, 3.0F, 2.0F, 12.0F), PartPose.ZERO);
		root.addOrReplaceChild("b7", CubeListBuilder.create().texOffs(78, 10).addBox(-9.0F, 2.0F, -6.0F, 3.0F, 2.0F, 12.0F), PartPose.ZERO);
		root.addOrReplaceChild("b8", CubeListBuilder.create().texOffs(0, 24).addBox(-6.0F, 2.0F, 6.0F, 12.0F, 2.0F, 3.0F), PartPose.ZERO);
		root.addOrReplaceChild("b9", CubeListBuilder.create().texOffs(30, 24).addBox(-6.0F, 2.0F, -9.0F, 12.0F, 2.0F, 3.0F), PartPose.ZERO);
		root.addOrReplaceChild("b10", CubeListBuilder.create().texOffs(60, 24).addBox(-8.0F, 4.0F, -8.0F, 16.0F, 7.0F, 16.0F), PartPose.ZERO);
		root.addOrReplaceChild("b11", CubeListBuilder.create().texOffs(0, 47).addBox(8.0F, 4.0F, -8.0F, 3.0F, 7.0F, 16.0F), PartPose.ZERO);
		root.addOrReplaceChild("b12", CubeListBuilder.create().texOffs(38, 47).addBox(-11.0F, 4.0F, -8.0F, 3.0F, 7.0F, 16.0F), PartPose.ZERO);
		root.addOrReplaceChild("b13", CubeListBuilder.create().texOffs(76, 47).addBox(-8.0F, 4.0F, 8.0F, 16.0F, 7.0F, 3.0F), PartPose.ZERO);
		root.addOrReplaceChild("b14", CubeListBuilder.create().texOffs(0, 70).addBox(-8.0F, 4.0F, -11.0F, 16.0F, 7.0F, 3.0F), PartPose.ZERO);
		root.addOrReplaceChild("b15", CubeListBuilder.create().texOffs(38, 70).addBox(-6.0F, 11.0F, -6.0F, 12.0F, 3.0F, 12.0F), PartPose.ZERO);
		root.addOrReplaceChild("b16", CubeListBuilder.create().texOffs(86, 70).addBox(6.0F, 11.0F, -6.0F, 3.0F, 3.0F, 12.0F), PartPose.ZERO);
		root.addOrReplaceChild("b17", CubeListBuilder.create().texOffs(0, 85).addBox(-9.0F, 11.0F, -6.0F, 3.0F, 3.0F, 12.0F), PartPose.ZERO);
		root.addOrReplaceChild("b18", CubeListBuilder.create().texOffs(30, 85).addBox(-6.0F, 11.0F, 6.0F, 12.0F, 3.0F, 3.0F), PartPose.ZERO);
		root.addOrReplaceChild("b19", CubeListBuilder.create().texOffs(60, 85).addBox(-6.0F, 11.0F, -9.0F, 12.0F, 3.0F, 3.0F), PartPose.ZERO);
		root.addOrReplaceChild("b20", CubeListBuilder.create().texOffs(90, 85).addBox(-4.0F, 14.0F, -4.0F, 8.0F, 2.0F, 8.0F), PartPose.ZERO);
		root.addOrReplaceChild("b21", CubeListBuilder.create().texOffs(0, 100).addBox(4.0F, 14.0F, -4.0F, 2.0F, 2.0F, 8.0F), PartPose.ZERO);
		root.addOrReplaceChild("b22", CubeListBuilder.create().texOffs(20, 100).addBox(-6.0F, 14.0F, -4.0F, 2.0F, 2.0F, 8.0F), PartPose.ZERO);
		root.addOrReplaceChild("b23", CubeListBuilder.create().texOffs(40, 100).addBox(-4.0F, 14.0F, 4.0F, 8.0F, 2.0F, 2.0F), PartPose.ZERO);
		root.addOrReplaceChild("b24", CubeListBuilder.create().texOffs(60, 100).addBox(-4.0F, 14.0F, -6.0F, 8.0F, 2.0F, 2.0F), PartPose.ZERO);
		return LayerDefinition.create(mesh, 128, 128);
	}
}
