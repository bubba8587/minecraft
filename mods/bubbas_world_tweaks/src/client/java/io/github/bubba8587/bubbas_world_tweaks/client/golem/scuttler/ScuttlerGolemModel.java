// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.scuttler;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Scuttler Golem model: root > body > (head, cargo); legs left_leg_0..N and right_leg_0..N (under root or body). */
public class ScuttlerGolemModel extends EntityModel<ScuttlerGolemRenderState> {
	public final ModelPart body;
	public final ModelPart head;
	/** Anchor on its back where the carried barrel sits. */
	public final ModelPart cargo;
	public final List<ModelPart> leftLegs;
	public final List<ModelPart> rightLegs;

	public ScuttlerGolemModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.cargo = this.body.getChild("cargo");
		this.leftLegs = legs(root, this.body, "left_leg_");
		this.rightLegs = legs(root, this.body, "right_leg_");
	}

	private static List<ModelPart> legs(ModelPart root, ModelPart body, String prefix) {
		List<ModelPart> legs = new ArrayList<>();
		for (int i = 0; ; i++) {
			String name = prefix + i;
			if (root.hasChild(name)) {
				legs.add(root.getChild(name));
			} else if (body.hasChild(name)) {
				legs.add(body.getChild(name));
			} else {
				return List.copyOf(legs);
			}
		}
	}

	/** Placeholder geometry, 64x64 texture: a flat sculk body, a low head, three pairs of spider legs. */
	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -4.0F, -6.0F, 14.0F, 4.0F, 12.0F),
				PartPose.offset(0.0F, -5.0F, 0.0F));
		body.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 5.0F, 4.0F),
				PartPose.offset(0.0F, -2.0F, -6.0F));
		body.addOrReplaceChild("cargo", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, 1.0F));
		float[] zs = {-4.0F, 0.0F, 4.0F};
		for (int i = 0; i < zs.length; i++) {
			root.addOrReplaceChild("left_leg_" + i,
					CubeListBuilder.create().texOffs(28, 18).addBox(0.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F),
					PartPose.offsetAndRotation(7.0F, -6.0F, zs[i], 0.0F, 0.0F, 0.785F));
			root.addOrReplaceChild("right_leg_" + i,
					CubeListBuilder.create().texOffs(28, 18).mirror().addBox(-8.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F),
					PartPose.offsetAndRotation(-7.0F, -6.0F, zs[i], 0.0F, 0.0F, -0.785F));
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(ScuttlerGolemRenderState state) {
		super.setupAnim(state);
		ScuttlerGolemAnimations.apply(this, state);
	}
}
