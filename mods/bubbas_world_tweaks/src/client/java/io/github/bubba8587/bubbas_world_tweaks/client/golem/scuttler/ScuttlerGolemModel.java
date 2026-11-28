// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.scuttler;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;

/**
 * Scuttler Golem model: root > body > (head > (left_antenna > tip, right_antenna > tip, left_mandible, right_mandible), cargo,
 * petiole > gaster, left_rib_0/1, right_rib_0/1, back_rib_0/1); root > left_leg_0..2, right_leg_0..2.
 */
public class ScuttlerGolemModel extends EntityModel<ScuttlerGolemRenderState> {
	/** Whole-model scale in the renderer; the barrel is drawn at 1 / SCALE so it stays one block. */
	public static final float SCALE = 1.0F;
	/** Leg rest pose: hip z per pair, splay, outward tilt. */
	private static final float[] HIP_Z = {-5.0F, 0.0F, 5.0F};
	private static final float[] SPLAY = {0.45F, 0.0F, -0.45F};
	public static final float LEG_TILT = 0.55F;
	/** Feeler elbow bend and rib rest flare. */
	public static final float ANTENNA_ELBOW = 1.0F;
	public static final float RIB_FLARE = 0.22F;
	/** Gaster rest droop (negative tips its rear end down). */
	public static final float GASTER_DROOP = -0.25F;

	public final ModelPart body;
	public final ModelPart head;
	/** Anchor on its back where the carried barrel sits (bottom centre of the barrel). */
	public final ModelPart cargo;
	/** Narrow waist between the carapace and the gaster. */
	public final ModelPart petiole;
	public final ModelPart gaster;
	/** Feelers: base segment and the elbowed tip segment. */
	public final ModelPart leftAntenna;
	public final ModelPart rightAntenna;
	public final ModelPart leftAntennaTip;
	public final ModelPart rightAntennaTip;
	public final ModelPart leftMandible;
	public final ModelPart rightMandible;
	/** Bone ribs front to back on each side, and the two behind (left, right). */
	public final List<ModelPart> leftRibs;
	public final List<ModelPart> rightRibs;
	public final List<ModelPart> backRibs;
	/** Stubby legs front to back. */
	public final List<ModelPart> leftLegs;
	public final List<ModelPart> rightLegs;

	public ScuttlerGolemModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.cargo = this.body.getChild("cargo");
		this.petiole = this.body.getChild("petiole");
		this.gaster = this.petiole.getChild("gaster");
		this.leftAntenna = this.head.getChild("left_antenna");
		this.rightAntenna = this.head.getChild("right_antenna");
		this.leftAntennaTip = this.leftAntenna.getChild("tip");
		this.rightAntennaTip = this.rightAntenna.getChild("tip");
		this.leftMandible = this.head.getChild("left_mandible");
		this.rightMandible = this.head.getChild("right_mandible");
		this.leftRibs = numbered(this.body, "left_rib_");
		this.rightRibs = numbered(this.body, "right_rib_");
		this.backRibs = numbered(this.body, "back_rib_");
		this.leftLegs = numbered(root, "left_leg_");
		this.rightLegs = numbered(root, "right_leg_");
	}

	/** Numbered children (prefix0, prefix1...). */
	private static List<ModelPart> numbered(ModelPart parent, String prefix) {
		List<ModelPart> parts = new ArrayList<>();
		for (int i = 0; parent.hasChild(prefix + i); i++) {
			parts.add(parent.getChild(prefix + i));
		}
		return List.copyOf(parts);
	}

	/** Geometry, 128x128 texture (layout in tools-local/make_scuttler_golem_textures.py). */
	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();

		// Low carapace: shell, belly, bone lip round the barrel tray
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-9.0F, -2.0F, -9.0F, 18.0F, 3.0F, 18.0F)
						.texOffs(0, 21).addBox(-7.0F, 1.0F, -6.0F, 14.0F, 2.0F, 12.0F)
						.texOffs(72, 0).addBox(-9.0F, -3.0F, -9.0F, 18.0F, 1.0F, 1.0F)
						.texOffs(72, 2).addBox(-9.0F, -3.0F, 8.0F, 18.0F, 1.0F, 1.0F)
						.texOffs(72, 4).addBox(8.0F, -3.0F, -8.0F, 1.0F, 1.0F, 16.0F)
						.texOffs(52, 21).addBox(-9.0F, -3.0F, -8.0F, 1.0F, 1.0F, 16.0F),
				PartPose.offset(0.0F, -6.0F, 0.0F));

		// Barrel anchor: bottom centre of the carried block, on the tray floor
		body.addOrReplaceChild("cargo", CubeListBuilder.create(), PartPose.offset(0.0F, -2.0F, 0.0F));

		// Petiole: narrow waist with a little node, then the big rounded gaster drooping behind the barrel
		PartDefinition petiole = body.addOrReplaceChild("petiole",
				CubeListBuilder.create()
						.texOffs(56, 80).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 3.0F)
						.texOffs(72, 80).addBox(-1.0F, -2.5F, 0.5F, 2.0F, 1.0F, 2.0F),
				PartPose.offset(0.0F, -1.0F, 8.0F));
		petiole.addOrReplaceChild("gaster",
				CubeListBuilder.create()
						.texOffs(0, 64).addBox(-6.0F, -4.0F, 2.0F, 12.0F, 8.0F, 8.0F)
						.texOffs(44, 64).addBox(-7.0F, -3.0F, 3.0F, 14.0F, 6.0F, 6.0F)
						.texOffs(88, 64).addBox(-4.0F, -5.0F, 3.0F, 8.0F, 10.0F, 6.0F)
						.texOffs(0, 80).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 3.0F)
						.texOffs(22, 80).addBox(-3.0F, -3.0F, 9.0F, 6.0F, 6.0F, 2.0F)
						.texOffs(44, 80).addBox(-2.0F, -2.0F, 11.0F, 4.0F, 3.0F, 1.0F),
				PartPose.offsetAndRotation(0.0F, -1.0F, 2.0F, GASTER_DROOP, 0.0F, 0.0F));

		// Bone ribs flared up the barrel's sides and back like fingers holding it
		for (int i = 0; i < 2; i++) {
			float z = i == 0 ? -4.0F : 4.0F;
			body.addOrReplaceChild("left_rib_" + i,
					CubeListBuilder.create()
							.texOffs(106, 5).addBox(0.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F)
							.texOffs(114, 5).addBox(0.0F, -7.0F, -1.0F, 1.0F, 3.0F, 2.0F),
					PartPose.offsetAndRotation(8.0F, -3.0F, z, 0.0F, 0.0F, RIB_FLARE));
			body.addOrReplaceChild("right_rib_" + i,
					CubeListBuilder.create()
							.texOffs(106, 5).mirror().addBox(-2.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F)
							.texOffs(114, 5).mirror().addBox(-1.0F, -7.0F, -1.0F, 1.0F, 3.0F, 2.0F),
					PartPose.offsetAndRotation(-8.0F, -3.0F, z, 0.0F, 0.0F, -RIB_FLARE));
			body.addOrReplaceChild("back_rib_" + i,
					CubeListBuilder.create()
							.texOffs(106, 11).addBox(-1.0F, -4.0F, 0.0F, 2.0F, 4.0F, 2.0F)
							.texOffs(114, 11).addBox(-1.0F, -7.0F, 0.0F, 2.0F, 3.0F, 1.0F),
					PartPose.offsetAndRotation(i == 0 ? 4.0F : -4.0F, -3.0F, 8.0F, -RIB_FLARE, 0.0F, 0.0F));
		}

		// Head low at the front, under the barrel's front edge: sensor eyes, shrieker mouth, bone mandibles, elbowed feelers
		PartDefinition head = body.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(86, 21).addBox(-5.0F, -3.0F, -5.0F, 10.0F, 5.0F, 5.0F),
				PartPose.offset(0.0F, 0.0F, -9.0F));
		for (int side = -1; side <= 1; side += 2) {
			boolean mirror = side < 0;
			String name = side > 0 ? "left" : "right";
			PartDefinition antenna = head.addOrReplaceChild(name + "_antenna",
					CubeListBuilder.create()
							.texOffs(22, 35).mirror(mirror).addBox(-2.0F, -4.0F, 0.0F, 4.0F, 4.0F, 0.0F, EnumSet.of(Direction.NORTH))
							.texOffs(30, 35).mirror(mirror).addBox(0.0F, -4.0F, -2.0F, 0.0F, 4.0F, 4.0F, EnumSet.of(Direction.WEST)),
					PartPose.offsetAndRotation(3.0F * side, -3.0F, -2.5F, -0.2F, 0.0F, 0.4F * side));
			antenna.addOrReplaceChild("tip",
					CubeListBuilder.create()
							.texOffs(40, 35).mirror(mirror).addBox(-2.0F, -4.0F, 0.0F, 4.0F, 4.0F, 0.0F, EnumSet.of(Direction.NORTH))
							.texOffs(48, 35).mirror(mirror).addBox(0.0F, -4.0F, -2.0F, 0.0F, 4.0F, 4.0F, EnumSet.of(Direction.WEST)),
					PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, ANTENNA_ELBOW, 0.0F, 0.0F));
			head.addOrReplaceChild(name + "_mandible",
					CubeListBuilder.create().texOffs(110, 0).mirror(mirror).addBox(-0.5F, -1.0F, -3.0F, 1.0F, 2.0F, 3.0F),
					PartPose.offsetAndRotation(2.0F * side, 1.0F, -5.0F, 0.3F, 0.45F * side, 0.0F));
		}

		// Stubby legs poking out sideways from under the shell, bone toes
		for (int i = 0; i < HIP_Z.length; i++) {
			root.addOrReplaceChild("left_leg_" + i,
					CubeListBuilder.create().texOffs(0, 35).addBox(-1.0F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F),
					PartPose.offsetAndRotation(8.5F, -4.8F, HIP_Z[i], 0.0F, SPLAY[i], -LEG_TILT));
			root.addOrReplaceChild("right_leg_" + i,
					CubeListBuilder.create().texOffs(0, 35).mirror().addBox(-2.0F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F),
					PartPose.offsetAndRotation(-8.5F, -4.8F, HIP_Z[i], 0.0F, -SPLAY[i], LEG_TILT));
		}
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(ScuttlerGolemRenderState state) {
		super.setupAnim(state);
		ScuttlerGolemAnimations.apply(this, state);
	}
}
