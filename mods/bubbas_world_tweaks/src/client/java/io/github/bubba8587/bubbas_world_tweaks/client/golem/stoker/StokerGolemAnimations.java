// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.stoker;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Stoker Golem poses: head look, walk, carry, stoke (shovelling into a furnace), rummage (in a chest), warm idle. */
public final class StokerGolemAnimations {
	private static final float DEG = Mth.DEG_TO_RAD;
	/** Arms held out in front while carrying. */
	private static final float CARRY_ARMS = -0.95F;

	private StokerGolemAnimations() {
	}

	/** Poses the model from a freshly reset pose. */
	public static void apply(StokerGolemModel model, StokerGolemRenderState state) {
		float t = state.ageInTicks;
		model.head.xRot = state.xRot * DEG;
		model.head.yRot = state.yRot * DEG;
		float speed = Math.min(state.walkAnimationSpeed, 1.0F);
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
		float swing = Mth.cos(pos * 0.6662F) * 1.1F * speed;
		model.rightLeg.xRot = swing;
		model.leftLeg.xRot = -swing;
		if (!carrying) {
			model.rightArm.xRot = -swing * 0.6F;
			model.leftArm.xRot = swing * 0.6F;
		}
		model.body.zRot = Mth.sin(pos * 0.6662F) * 0.06F * speed;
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
		model.rightArm.yRot = -0.25F;
		model.leftArm.yRot = 0.25F;
		model.rightArm.zRot = 0.0F;
		model.leftArm.zRot = 0.0F;
	}

	/** Leaning in, arms reaching down and digging in turns. */
	private static void rummage(StokerGolemModel model, float t, float w) {
		float dig = Mth.sin(t * 0.45F);
		model.body.xRot = Mth.lerp(w, model.body.xRot, 0.3F);
		model.head.xRot = Mth.lerp(w, model.head.xRot, 0.35F);
		model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, -1.35F + dig * 0.3F);
		model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, -1.35F - dig * 0.3F);
		model.rightArm.yRot = Mth.lerp(w, model.rightArm.yRot, -0.15F);
		model.leftArm.yRot = Mth.lerp(w, model.leftArm.yRot, 0.15F);
	}

	/** Shovelling: both arms scoop low and heave up into the furnace mouth, the body rocking with each heave. */
	private static void stoke(StokerGolemModel model, float t, float w) {
		float phase = t * 0.32F;
		float heave = Mth.sin(phase);
		float scoop = Math.max(0.0F, -heave);
		float lift = Math.max(0.0F, heave);
		model.body.xRot = Mth.lerp(w, model.body.xRot, 0.18F + scoop * 0.2F - lift * 0.08F);
		model.head.xRot = Mth.lerp(w, model.head.xRot, 0.2F);
		float arms = -0.55F - lift * 0.95F + scoop * 0.25F;
		model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, arms);
		model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, arms);
		model.rightArm.yRot = Mth.lerp(w, model.rightArm.yRot, -0.3F);
		model.leftArm.yRot = Mth.lerp(w, model.leftArm.yRot, 0.3F);
		model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, 0.0F);
		model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, 0.0F);
		model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, -scoop * 0.25F);
		model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, scoop * 0.15F);
	}

	private static float smooth(float x) {
		return x * x * (3.0F - 2.0F * x);
	}

	/** The carried stack sits between the hands, at the ends of the arms. */
	public static void translateToHand(StokerGolemModel model, StokerGolemRenderState state, HumanoidArm arm, PoseStack poseStack) {
		model.root().translateAndRotate(poseStack);
		model.body.translateAndRotate(poseStack);
		(arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm).translateAndRotate(poseStack);
		float inward = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		poseStack.translate(inward * 5.0F / 16.0F, -0.5F / 16.0F, 0.0F);
		poseStack.scale(0.75F, 0.75F, 0.75F);
	}
}
