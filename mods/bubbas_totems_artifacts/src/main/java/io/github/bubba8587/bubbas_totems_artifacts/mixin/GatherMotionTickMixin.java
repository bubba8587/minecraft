// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.gathering.GatherMotion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem of Gathering: pulled items and ring members steer at the start of their own tick, on both sides. */
@Mixin({ItemEntity.class, ExperienceOrb.class})
public abstract class GatherMotionTickMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void bta$gatherMotion(CallbackInfo ci) {
		GatherMotion.steer((Entity) (Object) this);
	}
}
