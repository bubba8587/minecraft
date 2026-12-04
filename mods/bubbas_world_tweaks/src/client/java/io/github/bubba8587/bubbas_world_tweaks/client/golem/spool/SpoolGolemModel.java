// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.spool;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Small square Lodestone cube with two counter-rotating compass bands (32x32 texture). */
public class SpoolGolemModel extends EntityModel<SpoolGolemRenderState> {
	public final ModelPart core;
	public final ModelPart bandH;
	public final ModelPart bandV;

	public SpoolGolemModel(ModelPart root) {
		super(root);
		this.core = root.getChild("core");
		this.bandH = this.core.getChild("band_h");
		this.bandV = this.core.getChild("band_v");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();
		// Centered hovering 7x7x7 Lodestone core
		PartDefinition core = root.addOrReplaceChild("core",
				CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -3.5F, -3.5F, 7.0F, 7.0F, 7.0F),
				PartPose.offset(0.0F, -4.5F, 0.0F));
		// Thin horizontal and vertical gyroscope bands
		core.addOrReplaceChild("band_h",
				CubeListBuilder.create().texOffs(0, 14).addBox(-4.5F, -1.0F, -4.5F, 9.0F, 2.0F, 9.0F),
				PartPose.ZERO);
		core.addOrReplaceChild("band_v",
				CubeListBuilder.create().texOffs(0, 14).addBox(-1.0F, -4.5F, -4.5F, 2.0F, 9.0F, 9.0F),
				PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(SpoolGolemRenderState state) {
		super.setupAnim(state);
		float t = state.ageInTicks;
		float speed = state.following ? 0.14F : 0.045F;
		this.core.y = -4.5F + Mth.sin(t * 0.12F) * 0.9F;
		this.core.yRot = t * speed * 0.4F;
		this.bandH.yRot = t * speed;
		this.bandH.xRot = Mth.sin(t * 0.08F) * 0.2F;
		this.bandV.xRot = -t * speed * 0.85F;
		this.bandV.zRot = Mth.cos(t * 0.07F) * 0.25F;
	}
}
