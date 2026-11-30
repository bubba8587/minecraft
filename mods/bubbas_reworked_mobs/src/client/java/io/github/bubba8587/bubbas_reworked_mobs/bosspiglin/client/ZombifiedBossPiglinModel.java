// dte:C1,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** The Boss Piglin's model with vanilla zombified piglin arms: held out in front, higher when aggressive. */
public class ZombifiedBossPiglinModel extends BossPiglinModel {
	public ZombifiedBossPiglinModel(ModelPart root) {
		super(root);
	}

	/** Vanilla's AnimationUtils.animateZombieArms for an adult (which takes an undead render state), plus the boss's arms-out. */
	@Override
	protected void poseArms(BossPiglinRenderState state) {
		boolean aggressive = state instanceof ZombifiedBossPiglinRenderState zombified && zombified.isAggressive;
		float armDrop = -Mth.PI / (aggressive ? 1.5F : 2.25F);
		float swingY = Mth.sin(state.swingAnimation * Mth.PI);
		float swingX = Mth.sin((1.0F - (1.0F - state.swingAnimation) * (1.0F - state.swingAnimation)) * Mth.PI);
		float xRot = armDrop + swingY * 1.2F - swingX * 0.4F;
		float yRot = 0.1F - swingY * 0.6F;
		this.rightArm.xRot = xRot;
		this.rightArm.yRot = -yRot;
		this.rightArm.zRot = ARM_OUT;
		this.leftArm.xRot = xRot;
		this.leftArm.yRot = yRot;
		this.leftArm.zRot = -ARM_OUT;
	}
}
