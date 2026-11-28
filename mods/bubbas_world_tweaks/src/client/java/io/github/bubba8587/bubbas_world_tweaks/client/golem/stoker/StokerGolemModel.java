// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.stoker;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.HumanoidArm;

/** Stoker Golem model: root > body > (head > chimney, left_arm, right_arm, belly), root > left_leg, right_leg. */
public class StokerGolemModel extends EntityModel<StokerGolemRenderState> implements ArmedModel<StokerGolemRenderState> {
	public final ModelPart body;
	public final ModelPart head;
	public final ModelPart chimney;
	public final ModelPart belly;
	public final ModelPart leftArm;
	public final ModelPart rightArm;
	public final ModelPart leftLeg;
	public final ModelPart rightLeg;

	public StokerGolemModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.chimney = this.head.getChild("chimney");
		this.belly = this.body.getChild("belly");
		this.leftArm = this.body.getChild("left_arm");
		this.rightArm = this.body.getChild("right_arm");
		this.leftLeg = root.getChild("left_leg");
		this.rightLeg = root.getChild("right_leg");
	}

	/** Walking furnace: furnace-block body with a barred door, chimney-stack head with a crown cap, short arms, stubby legs; 64x64 texture. */
	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();

		// Furnace block body
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -10.0F, -5.0F, 12.0F, 10.0F, 10.0F),
				PartPose.offset(0.0F, -3.0F, 0.0F));

		// Chimney stack head with its crown cap
		PartDefinition head = body.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 20).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 7.0F, 6.0F),
				PartPose.offset(0.0F, -10.0F, 0.5F));
		head.addOrReplaceChild("chimney",
				CubeListBuilder.create().texOffs(24, 20).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 2.0F, 8.0F),
				PartPose.offset(0.0F, -7.0F, 0.0F));

		// Furnace door, hinged at its bottom edge
		body.addOrReplaceChild("belly",
				CubeListBuilder.create().texOffs(44, 0).addBox(-4.0F, -5.0F, -1.0F, 8.0F, 5.0F, 1.0F),
				PartPose.offset(0.0F, -1.0F, -5.1F));

		// Short arms with block hands
		body.addOrReplaceChild("right_arm",
				CubeListBuilder.create()
						.texOffs(0, 33).addBox(-2.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F)
						.texOffs(16, 33).addBox(-2.5F, 6.0F, -1.5F, 3.0F, 3.0F, 3.0F),
				PartPose.offset(-6.0F, -9.0F, 0.0F));
		body.addOrReplaceChild("left_arm",
				CubeListBuilder.create()
						.texOffs(8, 33).addBox(0.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F)
						.texOffs(28, 33).addBox(-0.5F, 6.0F, -1.5F, 3.0F, 3.0F, 3.0F),
				PartPose.offset(6.0F, -9.0F, 0.0F));

		// Stubby legs
		root.addOrReplaceChild("right_leg",
				CubeListBuilder.create().texOffs(0, 41).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 3.0F, 4.0F),
				PartPose.offset(-3.0F, -3.0F, 0.0F));
		root.addOrReplaceChild("left_leg",
				CubeListBuilder.create().texOffs(16, 41).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 3.0F, 4.0F),
				PartPose.offset(3.0F, -3.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(StokerGolemRenderState state) {
		super.setupAnim(state);
		StokerGolemAnimations.apply(this, state);
	}

	@Override
	public void translateToHand(StokerGolemRenderState state, HumanoidArm arm, PoseStack poseStack) {
		StokerGolemAnimations.translateToHand(this, state, arm, poseStack);
	}
}
