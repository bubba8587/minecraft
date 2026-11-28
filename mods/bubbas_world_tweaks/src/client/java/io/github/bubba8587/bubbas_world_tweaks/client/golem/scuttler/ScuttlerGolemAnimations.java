// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.scuttler;

import java.util.List;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Scuttler Golem poses: head look, idle feelers, scuttling gait, digging in and climbing out, waiting taps. */
public final class ScuttlerGolemAnimations {
	private static final float DEG = Mth.DEG_TO_RAD;
	/** Gait cycles per walked block-ish unit, stride swing, foot lift, knee tuck. */
	private static final float GAIT_RATE = 1.4F;
	private static final float STRIDE = 0.42F;
	private static final float LIFT = 0.38F;
	private static final float TUCK = 0.35F;

	private ScuttlerGolemAnimations() {
	}

	/** Poses the model from a freshly reset pose. */
	public static void apply(ScuttlerGolemModel model, ScuttlerGolemRenderState state) {
		float t = state.ageInTicks;
		model.head.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * DEG * 0.5F;
		model.head.xRot = Mth.clamp(state.xRot, -30.0F, 30.0F) * DEG * 0.4F;
		idle(model, t);
		float speed = Math.min(state.walkAnimationSpeed * 1.5F, 1.0F);
		if (speed > 0.01F) {
			gait(model, state.walkAnimationPos * GAIT_RATE, speed);
		}
		if (state.sunk > 0.0F) {
			dig(model, t, state.sunk, state.sinking);
		} else if (state.waiting) {
			tap(model, t);
		}
	}

	/** Feelers sway, jaw chews a little, claws flex. */
	private static void idle(ScuttlerGolemModel model, float t) {
		model.leftAntenna.zRot += Mth.sin(t * 0.11F) * 0.08F;
		model.rightAntenna.zRot -= Mth.sin(t * 0.11F + 1.3F) * 0.08F;
		model.leftAntenna.xRot += Mth.sin(t * 0.07F) * 0.06F;
		model.rightAntenna.xRot += Mth.sin(t * 0.07F + 0.9F) * 0.06F;
		model.jaw.xRot += Math.max(0.0F, Mth.sin(t * 0.05F)) * 0.08F;
		model.body.y += Mth.sin(t * 0.08F) * 0.15F;
		float flex = Math.max(0.0F, Mth.sin(t * 0.06F) - 0.85F) * 2.0F;
		for (ModelPart tip : model.leftRibTips) {
			tip.zRot -= flex * 0.3F;
		}
		for (ModelPart tip : model.rightRibTips) {
			tip.zRot += flex * 0.3F;
		}
	}

	/**
	 * Alternating tripod gait: left front, right middle and left back step together, then the other three. A stepping leg
	 * swings forward with its foot lifted and knee tucked; a planted leg pushes back on the ground.
	 */
	private static void gait(ScuttlerGolemModel model, float pos, float speed) {
		legs(model.leftLegs, model.leftShins, pos, speed, 1.0F, 0.0F);
		legs(model.rightLegs, model.rightShins, pos, speed, -1.0F, Mth.PI);
		float bob = Mth.abs(Mth.sin(pos));
		model.body.y += -bob * 0.7F * speed;
		model.body.zRot += Mth.sin(pos) * 0.05F * speed;
		model.head.zRot += -Mth.sin(pos) * 0.04F * speed;
		model.leftAntenna.xRot += bob * 0.15F * speed;
		model.rightAntenna.xRot += bob * 0.15F * speed;
	}

	/** side: 1 for the left (+x) legs, -1 for the right; offset puts the two sides' matching legs half a cycle apart. */
	private static void legs(List<ModelPart> hips, List<ModelPart> shins, float pos, float speed, float side, float offset) {
		for (int i = 0; i < hips.size(); i++) {
			float phase = pos + offset + (i % 2 == 0 ? 0.0F : Mth.PI);
			float swing = Mth.sin(phase);
			float lift = Math.max(0.0F, Mth.cos(phase));
			ModelPart hip = hips.get(i);
			hip.yRot += swing * STRIDE * speed * side;
			hip.zRot -= lift * LIFT * speed * side;
			shins.get(i).zRot -= lift * TUCK * speed * side;
		}
	}

	/** Digging in (front first, legs raking) or climbing out (legs reaching up and hauling); jaw open, feelers flat. */
	private static void dig(ScuttlerGolemModel model, float t, float sunk, boolean sinking) {
		float churn = Mth.sin(Math.min(sunk, 1.0F) * Mth.PI) * 0.7F + 0.3F;
		float rate = 1.7F;
		for (int i = 0; i < model.leftLegs.size(); i++) {
			float phase = t * rate + i * 2.1F;
			model.leftLegs.get(i).yRot += Mth.sin(phase) * 0.5F * churn;
			model.leftLegs.get(i).zRot -= (Math.max(0.0F, Mth.cos(phase)) * 0.55F + (sinking ? 0.0F : 0.25F)) * churn;
			model.leftShins.get(i).zRot -= Math.max(0.0F, Mth.cos(phase)) * 0.4F * churn;
		}
		for (int i = 0; i < model.rightLegs.size(); i++) {
			float phase = t * rate + i * 2.1F + Mth.PI;
			model.rightLegs.get(i).yRot -= Mth.sin(phase) * 0.5F * churn;
			model.rightLegs.get(i).zRot += (Math.max(0.0F, Mth.cos(phase)) * 0.55F + (sinking ? 0.0F : 0.25F)) * churn;
			model.rightShins.get(i).zRot += Math.max(0.0F, Mth.cos(phase)) * 0.4F * churn;
		}
		model.body.xRot = (sinking ? 0.12F : -0.1F) * churn;
		model.body.zRot = Mth.sin(t * 0.9F) * 0.07F * churn;
		model.jaw.xRot += 0.35F * churn;
		model.head.xRot += (sinking ? 0.2F : -0.15F) * churn;
		model.leftAntenna.xRot -= 0.5F * churn;
		model.rightAntenna.xRot -= 0.5F * churn;
		for (ModelPart tip : model.leftRibTips) {
			tip.zRot -= 0.2F * churn;
		}
		for (ModelPart tip : model.rightRibTips) {
			tip.zRot += 0.2F * churn;
		}
	}

	/** Waiting at a blocked drop-off: the front left leg taps twice now and then, the head tilts. */
	private static void tap(ScuttlerGolemModel model, float t) {
		if (model.leftLegs.isEmpty()) {
			return;
		}
		float cycle = t % 50.0F;
		if (cycle < 16.0F) {
			float tap = Math.max(0.0F, Mth.sin(cycle / 8.0F * Mth.TWO_PI));
			model.leftLegs.getFirst().zRot -= tap * 0.3F;
			model.leftShins.getFirst().zRot -= tap * 0.25F;
		}
		model.head.zRot += Mth.sin(t * 0.05F) * 0.08F;
	}
}
