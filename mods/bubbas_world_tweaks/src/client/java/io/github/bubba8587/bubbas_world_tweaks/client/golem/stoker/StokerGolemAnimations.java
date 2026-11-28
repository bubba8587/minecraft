// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.stoker;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Stoker Golem poses: head look, walk, carry, stoke (shovelling into a furnace), rummage (in a chest), warm idle. */
public final class StokerGolemAnimations {
	private static final float DEG = Mth.DEG_TO_RAD;
	/** Arms held out in front while carrying, turned in so the hands meet the load. */
	private static final float CARRY_ARMS = -1.2F;
	private static final float CARRY_IN = 0.42F;
	/** Furnace door lying open. */
	private static final float DOOR_OPEN = 1.4F;

	/** Walk strength per unit of walk speed and step rate per unit of walk position (the copper golem's 2.5 and 0.8 s cycle). */
	private static final float WALK_SCALE = 2.5F;
	private static final float WALK_RATE = 0.754F;

	private StokerGolemAnimations() {
	}

	/** Poses the model from a freshly reset pose. */
	public static void apply(StokerGolemModel model, StokerGolemRenderState state) {
		float t = state.ageInTicks;
		model.head.xRot = state.xRot * DEG * 0.5F;
		model.head.yRot = state.yRot * DEG;
		float speed = Math.min(state.walkAnimationSpeed * WALK_SCALE, 1.0F);
		walk(model, state.walkAnimationPos, speed, state.carrying);
		idle(model, t, state.glow);
		if (state.carrying) {
			carry(model, t);
		}
		if (state.rummaging > 0.0F) {
			rummage(model, t, smooth(state.rummaging));
		}
		if (state.stoking > 0.0F) {
			stoke(model, t, smooth(state.stoking));
		}
	}

	/** Heavy, short steps; arms swing unless they carry. */
	private static void walk(StokerGolemModel model, float pos, float speed, boolean carrying) {
		float phase = pos * WALK_RATE;
		float swing = Mth.cos(phase) * speed;
		float sway = Mth.sin(phase) * speed;
		model.rightLeg.xRot = swing * 0.95F;
		model.leftLeg.xRot = -swing * 0.95F;
		if (!carrying) {
			model.rightArm.xRot = -swing * 1.1F;
			model.leftArm.xRot = swing * 1.1F;
		}
		model.body.yRot = swing * 0.18F;
		model.body.zRot = sway * 0.12F;
		model.head.zRot = -sway * 0.12F;
	}

	/** A slow breath; a lit golem's breath is a touch deeper. */
	private static void idle(StokerGolemModel model, float t, float glow) {
		float breath = Mth.sin(t * 0.08F) * (0.015F + 0.02F * glow);
		model.body.xRot += breath;
		model.head.xRot -= breath;
		model.rightArm.zRot = 0.06F + breath;
		model.leftArm.zRot = -0.06F - breath;
	}

	/** Both arms out in front, bobbing a little. */
	private static void carry(StokerGolemModel model, float t) {
		float bob = Mth.sin(t * 0.3F) * 0.04F;
		model.rightArm.xRot = CARRY_ARMS + bob;
		model.leftArm.xRot = CARRY_ARMS + bob;
		model.rightArm.yRot = -CARRY_IN;
		model.leftArm.yRot = CARRY_IN;
		model.rightArm.zRot = 0.0F;
		model.leftArm.zRot = 0.0F;
	}

	/** Leaning in, arms reaching down and digging in turns. */
	private static void rummage(StokerGolemModel model, float t, float w) {
		float dig = Mth.sin(t * 0.45F);
		model.body.xRot = Mth.lerp(w, model.body.xRot, 0.12F);
		model.head.xRot = Mth.lerp(w, model.head.xRot, 0.15F);
		model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, -1.35F + dig * 0.3F);
		model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, -1.35F - dig * 0.3F);
		model.rightArm.yRot = Mth.lerp(w, model.rightArm.yRot, -0.15F);
		model.leftArm.yRot = Mth.lerp(w, model.leftArm.yRot, 0.15F);
	}

	/** Shovelling with its own door swung open: both arms scoop low and heave up into the furnace mouth, the body rocking with each heave. */
	private static void stoke(StokerGolemModel model, float t, float w) {
		float phase = t * 0.32F;
		float heave = Mth.sin(phase);
		float scoop = Math.max(0.0F, -heave);
		float lift = Math.max(0.0F, heave);
		model.body.xRot = Mth.lerp(w, model.body.xRot, 0.06F + scoop * 0.08F - lift * 0.03F);
		model.head.xRot = Mth.lerp(w, model.head.xRot, 0.1F);
		float arms = -0.55F - lift * 0.95F + scoop * 0.25F;
		model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, arms);
		model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, arms);
		model.rightArm.yRot = Mth.lerp(w, model.rightArm.yRot, -0.3F);
		model.leftArm.yRot = Mth.lerp(w, model.leftArm.yRot, 0.3F);
		model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, 0.0F);
		model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, 0.0F);
		model.belly.xRot = Mth.lerp(w, model.belly.xRot, DOOR_OPEN);
		model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, -scoop * 0.25F);
		model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, scoop * 0.15F);
	}

	private static float smooth(float x) {
		return x * x * (3.0F - 2.0F * x);
	}

	/** Carried stack scale, and where the item layer's own offsets (forward, up, sideways) would move it, in pixels. */
	private static final float ITEM_SCALE = 0.85F;
	private static final float ITEM_FORWARD = 10.0F * ITEM_SCALE;
	private static final float ITEM_UP = 5.0F * ITEM_SCALE;
	private static final float ITEM_SIDE = 1.0F * ITEM_SCALE;

	/** The carried stack stands upright between the hands, facing forward. */
	public static void translateToHand(StokerGolemModel model, StokerGolemRenderState state, HumanoidArm arm, PoseStack poseStack) {
		model.root().translateAndRotate(poseStack);
		model.body.translateAndRotate(poseStack);
		Vector3f mid = handCentre(model.rightArm, -1.0F).add(handCentre(model.leftArm, 1.0F)).mul(0.5F);
		float side = arm == HumanoidArm.RIGHT ? ITEM_SIDE : -ITEM_SIDE;
		poseStack.translate((mid.x + side) / 16.0F, (mid.y + ITEM_UP - 1.0F) / 16.0F, (mid.z + ITEM_FORWARD - 1.5F) / 16.0F);
		poseStack.rotateDegrees(Axis.XP, -90.0F);
		poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
	}

	/** Centre of a block hand in body space (side -1 right, 1 left). */
	private static Vector3f handCentre(ModelPart arm, float side) {
		Vector3f hand = new Vector3f(side, 7.5F, 0.0F).rotate(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot));
		return hand.add(arm.x, arm.y, arm.z);
	}
}
