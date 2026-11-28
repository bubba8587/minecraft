// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.scuttler;

import java.util.List;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Scuttler Golem poses: head look, scuttling gait, digging in and climbing out, waiting taps. */
public final class ScuttlerGolemAnimations {
	private static final float DEG = Mth.DEG_TO_RAD;

	private ScuttlerGolemAnimations() {
	}

	/** Poses the model from a freshly reset pose. */
	public static void apply(ScuttlerGolemModel model, ScuttlerGolemRenderState state) {
		model.head.yRot = state.yRot * DEG * 0.5F;
		model.head.xRot = state.xRot * DEG * 0.5F;
		float t = state.ageInTicks;
		float speed = Math.min(state.walkAnimationSpeed, 1.0F);
		gait(model.leftLegs, state.walkAnimationPos, speed, 1.0F, 0.0F);
		gait(model.rightLegs, state.walkAnimationPos, speed, -1.0F, Mth.PI);
		model.body.y += Mth.abs(Mth.sin(state.walkAnimationPos * 1.3324F)) * -0.6F * speed;
		if (state.sunk > 0.0F) {
			dig(model, t, state.sunk);
		} else if (state.waiting) {
			tap(model, t);
		}
	}

	/** Alternating tripod gait: legs swing forward and back and lift on the forward swing. */
	private static void gait(List<ModelPart> legs, float pos, float speed, float side, float offset) {
		for (int i = 0; i < legs.size(); i++) {
			ModelPart leg = legs.get(i);
			float phase = pos * 0.6662F * 1.5F + offset + (i % 2 == 0 ? 0.0F : Mth.PI);
			leg.yRot += Mth.cos(phase) * 0.45F * speed * side;
			leg.zRot -= Math.max(0.0F, Mth.sin(phase)) * 0.35F * speed * side;
		}
	}

	/** Digging in or climbing out: legs churn fast, the body rocks. */
	private static void dig(ScuttlerGolemModel model, float t, float sunk) {
		float churn = Mth.sin(sunk * Mth.PI);
		for (int i = 0; i < model.leftLegs.size(); i++) {
			float phase = t * 1.6F + i * 2.1F;
			model.leftLegs.get(i).yRot += Mth.cos(phase) * 0.5F * churn;
			model.leftLegs.get(i).zRot -= Math.max(0.0F, Mth.sin(phase)) * 0.4F * churn;
		}
		for (int i = 0; i < model.rightLegs.size(); i++) {
			float phase = t * 1.6F + i * 2.1F + Mth.PI;
			model.rightLegs.get(i).yRot -= Mth.cos(phase) * 0.5F * churn;
			model.rightLegs.get(i).zRot += Math.max(0.0F, Mth.sin(phase)) * 0.4F * churn;
		}
		model.body.zRot = Mth.sin(t * 0.9F) * 0.08F * churn;
		model.head.xRot += 0.3F * churn;
	}

	/** Waiting at a blocked drop-off: a front leg taps now and then. */
	private static void tap(ScuttlerGolemModel model, float t) {
		if (model.leftLegs.isEmpty()) {
			return;
		}
		float cycle = t % 40.0F;
		if (cycle < 10.0F) {
			model.leftLegs.getFirst().zRot -= Mth.sin(cycle / 10.0F * Mth.PI * 2.0F) * 0.25F;
		}
	}
}
