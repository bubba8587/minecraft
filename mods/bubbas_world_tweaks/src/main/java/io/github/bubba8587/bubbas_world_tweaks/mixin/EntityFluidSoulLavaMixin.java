package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidIds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Soulfire Lava counts as lava where vanilla asks for lava by id. */
@Mixin(EntityFluidInteraction.class)
public abstract class EntityFluidSoulLavaMixin {
	@Shadow
	public abstract boolean isInFluid(ResourceKey<Fluid> fluid);

	@Inject(method = "isInFluid(Lnet/minecraft/resources/ResourceKey;)Z", at = @At("RETURN"), cancellable = true)
	private void bubbas_world_tweaks$soulLavaIsLava(ResourceKey<Fluid> fluid, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && fluid == FluidIds.LAVA) {
			cir.setReturnValue(this.isInFluid(SoulfireLava.KEY));
		}
	}
}
