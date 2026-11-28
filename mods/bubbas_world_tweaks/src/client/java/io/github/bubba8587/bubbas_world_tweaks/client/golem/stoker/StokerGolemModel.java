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

/** Stoker Golem model: root > body > (head, left_arm, right_arm, belly), root > left_leg, right_leg. */
public class StokerGolemModel extends EntityModel<StokerGolemRenderState> implements ArmedModel<StokerGolemRenderState> {
	public final ModelPart body;
	public final ModelPart head;
	public final ModelPart belly;
	public final ModelPart leftArm;
	public final ModelPart rightArm;
	public final ModelPart leftLeg;
	public final ModelPart rightLeg;

	public StokerGolemModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.belly = this.body.getChild("belly");
		this.leftArm = this.body.getChild("left_arm");
		this.rightArm = this.body.getChild("right_arm");
		this.leftLeg = root.getChild("left_leg");
		this.rightLeg = root.getChild("right_leg");
	}

	/** Placeholder geometry, 64x64 texture. */
	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -7.0F, -3.0F, 9.0F, 7.0F, 6.0F),
				PartPose.offset(0.0F, -5.0F, 0.0F));
		body.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 13).addBox(-3.5F, -5.0F, -3.0F, 7.0F, 5.0F, 6.0F),
				PartPose.offset(0.0F, -7.0F, 0.0F));
		body.addOrReplaceChild("belly",
				CubeListBuilder.create().texOffs(32, 0).addBox(-2.5F, -1.5F, -1.0F, 5.0F, 3.0F, 1.0F),
				PartPose.offset(0.0F, -3.0F, -3.0F));
		body.addOrReplaceChild("right_arm",
				CubeListBuilder.create().texOffs(0, 24).addBox(-3.0F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F),
				PartPose.offset(-4.5F, -6.0F, 0.0F));
		body.addOrReplaceChild("left_arm",
				CubeListBuilder.create().texOffs(12, 24).addBox(0.0F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F),
				PartPose.offset(4.5F, -6.0F, 0.0F));
		root.addOrReplaceChild("right_leg",
				CubeListBuilder.create().texOffs(24, 24).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F),
				PartPose.offset(-2.0F, -5.0F, 0.0F));
		root.addOrReplaceChild("left_leg",
				CubeListBuilder.create().texOffs(36, 24).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F),
				PartPose.offset(2.0F, -5.0F, 0.0F));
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
