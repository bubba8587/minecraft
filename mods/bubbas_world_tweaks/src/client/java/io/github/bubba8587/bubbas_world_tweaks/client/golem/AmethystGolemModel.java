// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Amethyst Golem model: root > body > (head > (jaw, crystals > (crystal_center, crystal_left, crystal_right, crystal_back)),
 * left_arm, right_arm), root > left_leg, right_leg. Every look ({@link AmethystGolemLook}) keeps these parts; "crystals" sits
 * on the head or, for crystals on the back, on the body.
 */
public class AmethystGolemModel extends EntityModel<AmethystGolemRenderState> {
	public final ModelPart body;
	public final ModelPart head;
	public final ModelPart jaw;
	public final ModelPart crystals;
	public final ModelPart crystalCenter;
	public final ModelPart crystalLeft;
	public final ModelPart crystalRight;
	public final ModelPart crystalBack;
	public final ModelPart leftArm;
	public final ModelPart rightArm;
	public final ModelPart leftLeg;
	public final ModelPart rightLeg;

	public AmethystGolemModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.crystals = (this.head.hasChild("crystals") ? this.head : this.body).getChild("crystals");
		this.crystalCenter = this.crystals.getChild("crystal_center");
		this.crystalLeft = this.crystals.getChild("crystal_left");
		this.crystalRight = this.crystals.getChild("crystal_right");
		this.crystalBack = this.crystals.getChild("crystal_back");
		this.leftArm = this.body.getChild("left_arm");
		this.rightArm = this.body.getChild("right_arm");
		this.leftLeg = root.getChild("left_leg");
		this.rightLeg = root.getChild("right_leg");
	}

	/** Crowned look: geometry, 64x64 texture (painted by tools-local/make_amethyst_golem_textures.py). */
	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 11).addBox(-4.0F, -6.0F, -2.5F, 8.0F, 6.0F, 5.0F),
				PartPose.offset(0.0F, -4.0F, 0.0F));

		// Head: skull, cheeks either side of the jaw, back of the mouth
		PartDefinition head = body.addOrReplaceChild("head",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-4.0F, -6.0F, -3.5F, 8.0F, 4.0F, 7.0F)
						.texOffs(48, 0).addBox(-4.0F, -2.0F, -3.5F, 2.0F, 2.0F, 4.0F)
						.texOffs(26, 11).addBox(2.0F, -2.0F, -3.5F, 2.0F, 2.0F, 4.0F)
						.texOffs(32, 6).addBox(-4.0F, -2.0F, 0.5F, 8.0F, 2.0F, 3.0F),
				PartPose.offset(0.0F, -6.0F, 0.0F));
		head.addOrReplaceChild("jaw",
				CubeListBuilder.create().texOffs(32, 0).addBox(-2.0F, 0.0F, -4.0F, 4.0F, 2.0F, 4.0F),
				PartPose.offset(0.0F, -2.0F, 0.5F));

		// Crystal cluster growing from the top of the head
		PartDefinition crystals = head.addOrReplaceChild("crystals", CubeListBuilder.create(), PartPose.offset(0.0F, -6.0F, 0.0F));
		crystals.addOrReplaceChild("crystal_center",
				CubeListBuilder.create()
						.texOffs(0, 32).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 5.0F, 3.0F)
						.texOffs(12, 32).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 2.0F, 2.0F)
						.texOffs(12, 36).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.5F, 0.0F, 0.7854F, 0.0F));
		crystals.addOrReplaceChild("crystal_left",
				CubeListBuilder.create()
						.texOffs(20, 32).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 4.0F, 2.0F)
						.texOffs(16, 36).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 2.0F, 1.0F),
				PartPose.offsetAndRotation(2.3F, 0.0F, 0.0F, 0.0F, 0.7854F, 0.6F));
		crystals.addOrReplaceChild("crystal_right",
				CubeListBuilder.create()
						.texOffs(28, 32).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 4.0F, 2.0F)
						.texOffs(44, 32).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(-2.3F, 0.0F, -0.3F, 0.0F, 0.7854F, -0.5F));
		crystals.addOrReplaceChild("crystal_back",
				CubeListBuilder.create()
						.texOffs(36, 32).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 4.0F, 2.0F)
						.texOffs(48, 32).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(-0.3F, 0.0F, 2.2F, -0.55F, -0.7854F, 0.0F));

		// Arms with basalt hands
		body.addOrReplaceChild("right_arm",
				CubeListBuilder.create().texOffs(0, 22).addBox(-3.0F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F),
				PartPose.offset(-4.0F, -5.0F, 0.0F));
		body.addOrReplaceChild("left_arm",
				CubeListBuilder.create().texOffs(12, 22).addBox(0.0F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F),
				PartPose.offset(4.0F, -5.0F, 0.0F));

		// Legs with basalt feet
		root.addOrReplaceChild("right_leg",
				CubeListBuilder.create().texOffs(24, 22).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 4.0F, 4.0F),
				PartPose.offset(-2.0F, -4.0F, 0.0F));
		root.addOrReplaceChild("left_leg",
				CubeListBuilder.create().texOffs(38, 22).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 4.0F, 4.0F),
				PartPose.offset(2.0F, -4.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** Fork look: big domed head, small body, a two-pronged crystal fork on top. */
	public static LayerDefinition createForkLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 12).addBox(-3.0F, -5.0F, -2.0F, 6.0F, 5.0F, 4.0F),
				PartPose.offset(0.0F, -3.0F, 0.0F));

		// Head: skull, dome, cheeks either side of the jaw, back of the mouth
		PartDefinition head = body.addOrReplaceChild("head",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-4.0F, -7.0F, -3.5F, 8.0F, 5.0F, 7.0F)
						.texOffs(30, 0).addBox(-3.0F, -8.0F, -2.5F, 6.0F, 1.0F, 5.0F)
						.texOffs(52, 0).addBox(-4.0F, -2.0F, -3.5F, 2.0F, 2.0F, 4.0F)
						.texOffs(52, 6).addBox(2.0F, -2.0F, -3.5F, 2.0F, 2.0F, 4.0F)
						.texOffs(30, 6).addBox(-4.0F, -2.0F, 0.5F, 8.0F, 2.0F, 3.0F),
				PartPose.offset(0.0F, -5.0F, 0.0F));
		head.addOrReplaceChild("jaw",
				CubeListBuilder.create().texOffs(20, 12).addBox(-2.0F, 0.0F, -4.0F, 4.0F, 2.0F, 4.0F),
				PartPose.offset(0.0F, -2.0F, 0.5F));

		// Crystal fork on the dome: stem and bar, two prongs, a bud at the back
		PartDefinition crystals = head.addOrReplaceChild("crystals", CubeListBuilder.create(), PartPose.offset(0.0F, -8.0F, 0.0F));
		crystals.addOrReplaceChild("crystal_center",
				CubeListBuilder.create()
						.texOffs(0, 26).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F)
						.texOffs(8, 26).addBox(-3.0F, -3.0F, -1.0F, 6.0F, 1.0F, 2.0F),
				PartPose.ZERO);
		crystals.addOrReplaceChild("crystal_left",
				CubeListBuilder.create()
						.texOffs(24, 26).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F)
						.texOffs(40, 26).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(2.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.2F));
		crystals.addOrReplaceChild("crystal_right",
				CubeListBuilder.create()
						.texOffs(32, 26).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F)
						.texOffs(44, 26).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(-2.0F, -3.0F, 0.0F, 0.0F, 0.0F, -0.2F));
		crystals.addOrReplaceChild("crystal_back",
				CubeListBuilder.create()
						.texOffs(48, 26).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F)
						.texOffs(56, 26).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(0.0F, 1.5F, 2.5F, -0.6F, 0.7854F, 0.0F));

		// Short arms and legs
		body.addOrReplaceChild("right_arm",
				CubeListBuilder.create().texOffs(36, 12).addBox(-2.0F, -1.0F, -1.5F, 2.0F, 5.0F, 3.0F),
				PartPose.offset(-3.0F, -4.0F, 0.0F));
		body.addOrReplaceChild("left_arm",
				CubeListBuilder.create().texOffs(46, 12).addBox(0.0F, -1.0F, -1.5F, 2.0F, 5.0F, 3.0F),
				PartPose.offset(3.0F, -4.0F, 0.0F));
		root.addOrReplaceChild("right_leg",
				CubeListBuilder.create().texOffs(20, 18).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F),
				PartPose.offset(-1.5F, -3.0F, 0.0F));
		root.addOrReplaceChild("left_leg",
				CubeListBuilder.create().texOffs(44, 20).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F),
				PartPose.offset(1.5F, -3.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** Shardback look: broad and hunched, a small low head, long arms with fists, crystals growing from its back and shoulders. */
	public static LayerDefinition createShardbackLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-4.0F, -7.0F, -3.0F, 8.0F, 7.0F, 6.0F)
						.texOffs(28, 0).addBox(-3.0F, -9.0F, 0.0F, 6.0F, 2.0F, 3.0F),
				PartPose.offset(0.0F, -3.0F, 0.0F));

		// Head: skull, cheeks either side of the jaw, back of the mouth
		PartDefinition head = body.addOrReplaceChild("head",
				CubeListBuilder.create()
						.texOffs(0, 13).addBox(-3.5F, -5.0F, -3.0F, 7.0F, 3.0F, 5.0F)
						.texOffs(46, 0).addBox(-3.5F, -2.0F, -3.0F, 1.0F, 2.0F, 3.0F)
						.texOffs(46, 5).addBox(2.5F, -2.0F, -3.0F, 1.0F, 2.0F, 3.0F),
				PartPose.offset(0.0F, -5.0F, -2.5F));
		head.addOrReplaceChild("jaw",
				CubeListBuilder.create().texOffs(24, 13).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 2.0F, 3.0F),
				PartPose.offset(0.0F, -2.0F, 0.0F));

		// Crystals out of the hump, the shoulders and the lower back
		PartDefinition crystals = body.addOrReplaceChild("crystals", CubeListBuilder.create(), PartPose.offset(0.0F, -9.0F, 1.5F));
		crystals.addOrReplaceChild("crystal_center",
				CubeListBuilder.create()
						.texOffs(0, 40).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 6.0F, 3.0F)
						.texOffs(12, 40).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 2.0F, 2.0F)
						.texOffs(12, 44).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.35F, 0.7854F, 0.0F));
		crystals.addOrReplaceChild("crystal_left",
				CubeListBuilder.create()
						.texOffs(20, 40).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 4.0F, 2.0F)
						.texOffs(16, 44).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 2.0F, 1.0F),
				PartPose.offsetAndRotation(3.0F, 2.0F, -1.0F, 0.0F, 0.7854F, 0.55F));
		crystals.addOrReplaceChild("crystal_right",
				CubeListBuilder.create()
						.texOffs(28, 40).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 3.0F, 2.0F)
						.texOffs(44, 40).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(-3.0F, 2.5F, -0.5F, 0.0F, 0.7854F, -0.7F));
		crystals.addOrReplaceChild("crystal_back",
				CubeListBuilder.create()
						.texOffs(36, 40).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 4.0F, 2.0F)
						.texOffs(48, 40).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(0.5F, 4.5F, 1.5F, -1.1F, -0.7854F, 0.0F));

		// Long arms with fists, stumpy legs
		body.addOrReplaceChild("right_arm",
				CubeListBuilder.create()
						.texOffs(0, 22).addBox(-3.0F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F)
						.texOffs(24, 22).addBox(-3.5F, 5.0F, -2.0F, 4.0F, 3.0F, 4.0F),
				PartPose.offset(-4.5F, -6.0F, 0.0F));
		body.addOrReplaceChild("left_arm",
				CubeListBuilder.create()
						.texOffs(12, 22).addBox(0.0F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F)
						.texOffs(40, 22).addBox(-0.5F, 5.0F, -2.0F, 4.0F, 3.0F, 4.0F),
				PartPose.offset(4.5F, -6.0F, 0.0F));
		root.addOrReplaceChild("right_leg",
				CubeListBuilder.create().texOffs(0, 31).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F),
				PartPose.offset(-2.0F, -3.0F, 0.0F));
		root.addOrReplaceChild("left_leg",
				CubeListBuilder.create().texOffs(14, 31).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F),
				PartPose.offset(2.0F, -3.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** Choir look: a bell-shaped robe with a white crystal collar and cuffs, feet peeping out, a four-pointed crystal crown. */
	public static LayerDefinition createChoirLayer() {
		MeshDefinition mesh = new MeshDefinition().transformed(p -> p.translated(0.0F, 24.0F, 0.0F));
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create()
						.texOffs(0, 11).addBox(-3.0F, -8.0F, -2.0F, 6.0F, 5.0F, 4.0F)
						.texOffs(20, 11).addBox(-4.0F, -3.0F, -3.0F, 8.0F, 3.0F, 6.0F)
						.texOffs(0, 20).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 1.0F, 6.0F),
				PartPose.offset(0.0F, -2.0F, 0.0F));

		// Head: skull, cheeks either side of the jaw, back of the mouth
		PartDefinition head = body.addOrReplaceChild("head",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-4.0F, -6.0F, -3.5F, 8.0F, 4.0F, 7.0F)
						.texOffs(52, 0).addBox(-4.0F, -2.0F, -3.5F, 2.0F, 2.0F, 4.0F)
						.texOffs(52, 6).addBox(2.0F, -2.0F, -3.5F, 2.0F, 2.0F, 4.0F)
						.texOffs(30, 0).addBox(-4.0F, -2.0F, 0.5F, 8.0F, 2.0F, 3.0F),
				PartPose.offset(0.0F, -8.0F, 0.0F));
		head.addOrReplaceChild("jaw",
				CubeListBuilder.create().texOffs(30, 5).addBox(-2.0F, 0.0F, -4.0F, 4.0F, 2.0F, 4.0F),
				PartPose.offset(0.0F, -2.0F, 0.5F));

		// Tiara along the front of the head: a crystal band with a gem in the middle and one either side, a bud at the back
		PartDefinition crystals = head.addOrReplaceChild("crystals", CubeListBuilder.create(), PartPose.offset(0.0F, -6.0F, 0.0F));
		crystals.addOrReplaceChild("crystal_center",
				CubeListBuilder.create()
						.texOffs(0, 40).addBox(-4.0F, -1.0F, -0.5F, 8.0F, 1.0F, 1.0F)
						.texOffs(18, 40).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 3.0F, 2.0F)
						.texOffs(26, 40).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offset(0.0F, 0.0F, -3.0F));
		crystals.addOrReplaceChild("crystal_left",
				CubeListBuilder.create()
						.texOffs(30, 40).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F)
						.texOffs(38, 40).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(2.75F, -1.0F, -3.0F, 0.0F, 0.7854F, 0.3F));
		crystals.addOrReplaceChild("crystal_right",
				CubeListBuilder.create()
						.texOffs(42, 40).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F)
						.texOffs(50, 40).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(-2.75F, -1.0F, -3.0F, 0.0F, 0.7854F, -0.3F));
		crystals.addOrReplaceChild("crystal_back",
				CubeListBuilder.create()
						.texOffs(54, 40).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F)
						.texOffs(0, 45).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 1.0F, 1.0F),
				PartPose.offsetAndRotation(0.0F, 0.0F, 2.5F, -0.4F, 0.7854F, 0.0F));

		// Sleeves with white cuffs, feet under the hem
		body.addOrReplaceChild("right_arm",
				CubeListBuilder.create()
						.texOffs(0, 27).addBox(-2.0F, -1.0F, -1.5F, 2.0F, 3.0F, 3.0F)
						.texOffs(20, 27).addBox(-2.5F, 2.0F, -2.0F, 3.0F, 2.0F, 4.0F),
				PartPose.offset(-3.0F, -7.0F, 0.0F));
		body.addOrReplaceChild("left_arm",
				CubeListBuilder.create()
						.texOffs(10, 27).addBox(0.0F, -1.0F, -1.5F, 2.0F, 3.0F, 3.0F)
						.texOffs(34, 27).addBox(-0.5F, 2.0F, -2.0F, 3.0F, 2.0F, 4.0F),
				PartPose.offset(3.0F, -7.0F, 0.0F));
		root.addOrReplaceChild("right_leg",
				CubeListBuilder.create().texOffs(0, 34).addBox(-1.0F, 0.0F, -4.0F, 2.0F, 2.0F, 4.0F),
				PartPose.offset(-1.5F, -2.0F, 0.0F));
		root.addOrReplaceChild("left_leg",
				CubeListBuilder.create().texOffs(12, 34).addBox(-1.0F, 0.0F, -4.0F, 2.0F, 2.0F, 4.0F),
				PartPose.offset(1.5F, -2.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(AmethystGolemRenderState state) {
		super.setupAnim(state);
		AmethystGolemAnimations.apply(this, state);
	}
}
