// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.scuttler;

import java.util.List;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Scuttler Golem poses: head look, idle feelers and ribs, shuffling scuttle, digging in and climbing out, waiting taps. */
public final class ScuttlerGolemAnimations {
	/** Rib splay with no barrel (rad; the model rests at {@link ScuttlerGolemModel#RIB_FLARE}). */
	private static final float EMPTY_RIB_FLARE = 0.62F;
	private static final float DEG = Mth.DEG_TO_RAD;
	/** Gait cycles per walked unit, stride swing, foot lift. */
	private static final float GAIT_RATE = 2.6F;
	private static final float STRIDE = 0.55F;
	private static final float LIFT = 0.35F;

	private ScuttlerGolemAnimations() {
	}

	/** Poses the model from a freshly reset pose. */
	public static void apply(ScuttlerGolemModel model, ScuttlerGolemRenderState state) {
		float t = state.ageInTicks;
		model.head.yRot = Mth.clamp(state.yRot, -40.0F, 40.0F) * DEG * 0.5F;
		model.head.xRot = Mth.clamp(state.xRot, -30.0F, 30.0F) * DEG * 0.3F;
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
		ribPose(model, state.carrying);
	}

	/** Holding a barrel the ribs stand straight up against it; empty they splay outward. */
	private static void ribPose(ScuttlerGolemModel model, boolean carrying) {
		float out = EMPTY_RIB_FLARE - ScuttlerGolemModel.RIB_FLARE;
		for (ModelPart rib : model.leftRibs) {
			rib.zRot = carrying ? 0.0F : rib.zRot + out;
			rib.xRot = carrying ? 0.0F : rib.xRot;
		}
		for (ModelPart rib : model.rightRibs) {
			rib.zRot = carrying ? 0.0F : rib.zRot - out;
			rib.xRot = carrying ? 0.0F : rib.xRot;
		}
		for (ModelPart rib : model.backRibs) {
			rib.xRot = carrying ? 0.0F : rib.xRot - out;
			rib.zRot = carrying ? 0.0F : rib.zRot;
		}
	}

	/** Feelers sway, fangs click now and then, the gaster breathes, the ribs flex in round the barrel now and then. */
	private static void idle(ScuttlerGolemModel model, float t) {
		model.leftAntenna.zRot += Mth.sin(t * 0.11F) * 0.09F;
		model.rightAntenna.zRot -= Mth.sin(t * 0.11F + 1.3F) * 0.09F;
		model.leftAntenna.xRot += Mth.sin(t * 0.07F) * 0.07F;
		model.rightAntenna.xRot += Mth.sin(t * 0.07F + 0.9F) * 0.07F;
		model.leftAntennaTip.xRot += Mth.sin(t * 0.13F + 0.4F) * 0.12F;
		model.rightAntennaTip.xRot += Mth.sin(t * 0.13F + 2.0F) * 0.12F;
		float breath = Mth.sin(t * 0.08F + 1.0F);
		model.gaster.xRot += breath * 0.04F;
		model.gaster.yScale += breath * 0.03F;
		model.gaster.xScale += breath * 0.025F;
		model.petiole.yRot += Mth.sin(t * 0.045F) * 0.05F;
		float click = Math.max(0.0F, Mth.sin(t * 0.09F) - 0.8F) * 2.5F;
		model.leftMandible.yRot -= click * 0.3F;
		model.rightMandible.yRot += click * 0.3F;
		model.body.y += Mth.sin(t * 0.08F) * 0.12F;
		ribs(model, Math.max(0.0F, Mth.sin(t * 0.06F) - 0.85F) * 1.2F);
	}

	/** Ribs close in on the barrel (positive) or splay out (negative). */
	private static void ribs(ScuttlerGolemModel model, float grip) {
		for (ModelPart rib : model.leftRibs) {
			rib.zRot -= grip;
		}
		for (ModelPart rib : model.rightRibs) {
			rib.zRot += grip;
		}
		for (ModelPart rib : model.backRibs) {
			rib.xRot += grip;
		}
	}

	/**
	 * Quick shuffling scuttle: alternating tripods (left front, right middle, left back, then the other three) take short fast
	 * steps, each stepping leg swinging forward with its foot lifted out; the body wobbles side to side and
	 * the gaster sways a beat behind it, bobbing twice per step cycle.
	 */
	private static void gait(ScuttlerGolemModel model, float pos, float speed) {
		legs(model.leftLegs, pos, speed, 1.0F, 0.0F);
		legs(model.rightLegs, pos, speed, -1.0F, Mth.PI);
		float wobble = Mth.sin(pos);
		model.body.zRot += wobble * 0.07F * speed;
		model.body.yRot += Mth.cos(pos) * 0.04F * speed;
		model.body.y += -Mth.abs(Mth.sin(pos)) * 0.5F * speed;
		model.head.zRot -= wobble * 0.05F * speed;
		model.petiole.yRot -= wobble * 0.08F * speed;
		model.gaster.yRot -= Mth.sin(pos - 0.6F) * 0.14F * speed;
		model.gaster.zRot += wobble * 0.05F * speed;
		model.gaster.xRot += Mth.sin(pos * 2.0F - 0.8F) * 0.07F * speed;
		model.leftAntenna.xRot += Mth.abs(wobble) * 0.15F * speed;
		model.rightAntenna.xRot += Mth.abs(wobble) * 0.15F * speed;
		ribs(model, Mth.sin(pos * 2.0F) * 0.04F * speed);
	}

	/** side: 1 for the left (+x) legs, -1 for the right; offset puts the two sides' matching legs half a cycle apart. */
	private static void legs(List<ModelPart> legs, float pos, float speed, float side, float offset) {
		for (int i = 0; i < legs.size(); i++) {
			float phase = pos + offset + (i % 2 == 0 ? 0.0F : Mth.PI);
			ModelPart leg = legs.get(i);
			leg.xRot -= Mth.sin(phase) * STRIDE * speed;
			leg.zRot -= Math.max(0.0F, Mth.cos(phase)) * LIFT * speed * side;
		}
	}

	/** Digging in (nose first, legs paddling, gaster tucked down) or climbing out (legs reaching up and hauling, gaster tucked and
	 * wriggling free); fangs open, feelers probe. */
	private static void dig(ScuttlerGolemModel model, float t, float sunk, boolean sinking) {
		float churn = Mth.sin(Math.min(sunk, 1.0F) * Mth.PI) * 0.7F + 0.3F;
		float rate = 1.8F;
		for (int i = 0; i < model.leftLegs.size(); i++) {
			float phase = t * rate + i * 2.1F;
			ModelPart left = model.leftLegs.get(i);
			ModelPart right = model.rightLegs.get(i);
			float reach = (Math.max(0.0F, Mth.cos(phase)) * 0.5F + (sinking ? 0.0F : 0.35F)) * churn;
			left.xRot -= Mth.sin(phase) * 0.7F * churn;
			left.zRot -= reach;
			right.xRot -= Mth.sin(phase + Mth.PI) * 0.7F * churn;
			right.zRot += (Math.max(0.0F, Mth.cos(phase + Mth.PI)) * 0.5F + (sinking ? 0.0F : 0.35F)) * churn;
		}
		model.body.xRot = (sinking ? 0.15F : -0.12F) * churn;
		model.body.zRot = Mth.sin(t * 0.9F) * 0.07F * churn;
		model.head.xRot += (sinking ? 0.2F : -0.15F) * churn;
		model.leftMandible.yRot += 0.3F * churn;
		model.rightMandible.yRot -= 0.3F * churn;
		model.leftAntenna.xRot += (sinking ? 0.5F : -0.3F) * churn;
		model.rightAntenna.xRot += (sinking ? 0.5F : -0.3F) * churn;
		if (sinking) {
			model.gaster.xRot -= 0.3F * churn;
		} else {
			model.gaster.xRot -= 0.1F * churn;
			model.gaster.yRot += Mth.sin(t * 0.7F) * 0.18F * churn;
		}
		model.petiole.xRot += (sinking ? -0.1F : 0.1F) * churn;
		ribs(model, 0.12F * churn);
	}

	/** Waiting at a blocked drop-off: the front left leg taps twice now and then, the head tilts, the gaster twitches. */
	private static void tap(ScuttlerGolemModel model, float t) {
		if (model.leftLegs.isEmpty()) {
			return;
		}
		float cycle = t % 50.0F;
		if (cycle < 16.0F) {
			float tap = Math.max(0.0F, Mth.sin(cycle / 8.0F * Mth.TWO_PI));
			ModelPart leg = model.leftLegs.getFirst();
			leg.zRot -= tap * 0.5F;
			leg.xRot -= tap * 0.35F;
		}
		model.head.zRot += Mth.sin(t * 0.05F) * 0.08F;
		model.gaster.yRot += Mth.sin(t * 0.21F) * 0.06F;
	}
}
