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

/**
 * Scuttler Golem model: root > body > (head > (jaw > (left_mandible, right_mandible), left_antenna, right_antenna), cargo,
 * left_rib_0/1, right_rib_0/1, left_back_rib, right_back_rib, each rib > tip); root > left_leg_0..2, right_leg_0..2, each leg >
 * thigh > shin.
 */
public class ScuttlerGolemModel extends EntityModel<ScuttlerGolemRenderState> {
	/** Leg rest pose: hip z per pair, splay, thigh lift and shin bend. */
	private static final float[] HIP_Z = {-5.0F, 1.0F, 7.0F};
	private static final float[] SPLAY = {0.5F, 0.0F, -0.5F};
	private static final float THIGH_TILT = 0.7F;
	private static final float SHIN_TILT = 0.45F;

	public final ModelPart body;
	public final ModelPart head;
	/** Anchor on its back where the carried barrel sits (bottom centre of the barrel). */
	public final ModelPart cargo;
	public final ModelPart jaw;
	public final ModelPart leftAntenna;
	public final ModelPart rightAntenna;
	/** Side ribs front to back (lower segment; each has a "tip" child that curls onto the barrel). */
	public final List<ModelPart> leftRibs;
	public final List<ModelPart> rightRibs;
	public final List<ModelPart> leftRibTips;
	public final List<ModelPart> rightRibTips;
	public final ModelPart leftBackRib;
	public final ModelPart rightBackRib;
	/** Legs front to back: each leg's hip, its thigh and its shin. */
	public final List<ModelPart> leftLegs;
	public final List<ModelPart> rightLegs;
	public final List<ModelPart> leftThighs;
	public final List<ModelPart> rightThighs;
	public final List<ModelPart> leftShins;
	public final List<ModelPart> rightShins;

	public ScuttlerGolemModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.cargo = this.body.getChild("cargo");
		this.jaw = this.head.getChild("jaw");
		this.leftAntenna = this.head.getChild("left_antenna");
		this.rightAntenna = this.head.getChild("right_antenna");
		this.leftRibs = legs(this.body, this.body, "left_rib_");
		this.rightRibs = legs(this.body, this.body, "right_rib_");
		this.leftRibTips = this.leftRibs.stream().map(r -> r.getChild("tip")).toList();
		this.rightRibTips = this.rightRibs.stream().map(r -> r.getChild("tip")).toList();
		this.leftBackRib = this.body.getChild("left_back_rib");
		this.rightBackRib = this.body.getChild("right_back_rib");
		this.leftLegs = legs(root, this.body, "left_leg_");
		this.rightLegs = legs(root, this.body, "right_leg_");
		this.leftThighs = this.leftLegs.stream().map(l -> l.getChild("thigh")).toList();
		this.rightThighs = this.rightLegs.stream().map(l -> l.getChild("thigh")).toList();
		this.leftShins = this.leftThighs.stream().map(t -> t.getChild("shin")).toList();
		this.rightShins = this.rightThighs.stream().map(t -> t.getChild("shin")).toList();
	}

	/** Numbered parts (prefix0, prefix1...) under root or body. */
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

	/** Geometry, 128x64 texture (layout in tools-local/make_scuttler_golem_textures.py). */
	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();

		// Carapace: shell (tray on top), belly, bone lip round the tray
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-10.0F, -4.0F, -9.0F, 20.0F, 6.0F, 19.0F)
						.texOffs(0, 25).addBox(-8.0F, 2.0F, -7.0F, 16.0F, 2.0F, 15.0F)
						.texOffs(78, 0).addBox(-10.0F, -5.0F, -9.0F, 20.0F, 1.0F, 1.0F)
						.texOffs(78, 0).addBox(-10.0F, -5.0F, 9.0F, 20.0F, 1.0F, 1.0F)
						.texOffs(78, 2).addBox(9.0F, -5.0F, -8.0F, 1.0F, 1.0F, 17.0F)
						.texOffs(78, 2).mirror().addBox(-10.0F, -5.0F, -8.0F, 1.0F, 1.0F, 17.0F),
				PartPose.offset(0.0F, -7.0F, 0.0F));

		// Barrel anchor on the tray floor
		body.addOrReplaceChild("cargo", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, 1.0F));

		// Head jutting out in front of the barrel: face plate, jaw with mandibles, sensor feelers
		PartDefinition head = body.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 42).addBox(-6.0F, -5.0F, -5.0F, 12.0F, 7.0F, 5.0F),
				PartPose.offset(0.0F, -1.0F, -9.0F));
		PartDefinition jaw = head.addOrReplaceChild("jaw",
				CubeListBuilder.create().texOffs(34, 42).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 2.0F, 3.0F),
				PartPose.offset(0.0F, 2.0F, -2.0F));
		jaw.addOrReplaceChild("left_mandible",
				CubeListBuilder.create().texOffs(34, 47).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
				PartPose.offsetAndRotation(4.0F, 1.5F, -2.5F, -0.3F, 0.0F, -0.2F));
		jaw.addOrReplaceChild("right_mandible",
				CubeListBuilder.create().texOffs(34, 47).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
				PartPose.offsetAndRotation(-4.0F, 1.5F, -2.5F, -0.3F, 0.0F, 0.2F));
		head.addOrReplaceChild("left_antenna",
				CubeListBuilder.create()
						.texOffs(88, 33).addBox(-2.0F, -5.0F, 0.0F, 4.0F, 5.0F, 0.0F)
						.texOffs(96, 33).addBox(0.0F, -5.0F, -2.0F, 0.0F, 5.0F, 4.0F),
				PartPose.offsetAndRotation(4.5F, -5.0F, -3.0F, -0.35F, 0.0F, 0.4F));
		head.addOrReplaceChild("right_antenna",
				CubeListBuilder.create()
						.texOffs(88, 33).mirror().addBox(-2.0F, -5.0F, 0.0F, 4.0F, 5.0F, 0.0F)
						.texOffs(96, 33).mirror().addBox(0.0F, -5.0F, -2.0F, 0.0F, 5.0F, 4.0F),
				PartPose.offsetAndRotation(-4.5F, -5.0F, -3.0F, -0.35F, 0.0F, -0.4F));

		// Bone ribs curling up round the barrel like fingers: two on each side, two behind
		float[] ribZ = {-2.5F, 4.5F};
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left" : "right";
			boolean mirror = side < 0;
			for (int i = 0; i < ribZ.length; i++) {
				PartDefinition rib = body.addOrReplaceChild(name + "_rib_" + i,
						CubeListBuilder.create().texOffs(62, 24).mirror(mirror).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
						PartPose.offsetAndRotation(7.8F * side, -4.0F, ribZ[i], 0.0F, 0.0F, 0.1F * side));
				rib.addOrReplaceChild("tip",
						CubeListBuilder.create().texOffs(70, 24).mirror(mirror).addBox(-0.5F, -4.0F, -1.0F, 1.0F, 4.0F, 2.0F),
						PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.0F, 0.0F, -0.5F * side));
			}
			PartDefinition back = body.addOrReplaceChild(name + "_back_rib",
					CubeListBuilder.create().texOffs(62, 24).mirror(mirror).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
					PartPose.offsetAndRotation(3.5F * side, -4.0F, 8.4F, -0.1F, 0.0F, 0.0F));
			back.addOrReplaceChild("tip",
					CubeListBuilder.create().texOffs(76, 24).mirror(mirror).addBox(-1.0F, -4.0F, -0.5F, 2.0F, 4.0F, 1.0F),
					PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.5F, 0.0F, 0.0F));
		}

		// Crab legs: hip (splay), thigh up and out to a bone knee, shin down to a bone claw tip
		for (int i = 0; i < HIP_Z.length; i++) {
			PartDefinition left = root.addOrReplaceChild("left_leg_" + i, CubeListBuilder.create(),
					PartPose.offsetAndRotation(9.0F, -7.0F, HIP_Z[i], 0.0F, SPLAY[i], 0.0F));
			PartDefinition leftThigh = left.addOrReplaceChild("thigh",
					CubeListBuilder.create().texOffs(62, 33).addBox(0.0F, -1.5F, -1.5F, 6.0F, 3.0F, 3.0F),
					PartPose.rotation(0.0F, 0.0F, -THIGH_TILT));
			leftThigh.addOrReplaceChild("shin",
					CubeListBuilder.create().texOffs(80, 33).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F),
					PartPose.offsetAndRotation(6.0F, 0.0F, 0.0F, 0.0F, 0.0F, SHIN_TILT));
			PartDefinition right = root.addOrReplaceChild("right_leg_" + i, CubeListBuilder.create(),
					PartPose.offsetAndRotation(-9.0F, -7.0F, HIP_Z[i], 0.0F, -SPLAY[i], 0.0F));
			PartDefinition rightThigh = right.addOrReplaceChild("thigh",
					CubeListBuilder.create().texOffs(62, 33).mirror().addBox(-6.0F, -1.5F, -1.5F, 6.0F, 3.0F, 3.0F),
					PartPose.rotation(0.0F, 0.0F, THIGH_TILT));
			rightThigh.addOrReplaceChild("shin",
					CubeListBuilder.create().texOffs(80, 33).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F),
					PartPose.offsetAndRotation(-6.0F, 0.0F, 0.0F, 0.0F, 0.0F, -SHIN_TILT));
		}
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(ScuttlerGolemRenderState state) {
		super.setupAnim(state);
		ScuttlerGolemAnimations.apply(this, state);
	}
}
