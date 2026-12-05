// dte:C1,B20
package io.github.bubba8587.bubbas_reworked_mobs.client.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.soulfire.client.PhasingBlend;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.phasing.Phasing;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Iris: shader packs read Phasing's blindness as vanilla Blindness. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CommonUniforms", remap = false)
abstract class IrisPhasingBlindnessMixin {
	@Inject(method = "getBlindness", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
	private static void brm$phasingBlindness(CallbackInfoReturnable<Float> cir) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!(minecraft.getCameraEntity() instanceof LivingEntity living)) {
			return;
		}
		MobEffectInstance phasing = living.getEffect(Phasing.PHASING);
		if (phasing == null) {
			return;
		}
		float blind = PhasingBlend.factor(living, phasing, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
		if (blind > cir.getReturnValueF()) {
			cir.setReturnValue(blind);
		}
	}
}
