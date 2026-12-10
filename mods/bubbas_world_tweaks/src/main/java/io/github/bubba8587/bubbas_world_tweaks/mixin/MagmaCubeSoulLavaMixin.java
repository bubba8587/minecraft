package io.github.bubba8587.bubbas_world_tweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.level.material.FluidIds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Magma cubes jump out of Soulfire Lava as they do out of lava. */
@Mixin(MagmaCube.class)
public abstract class MagmaCubeSoulLavaMixin {
	@WrapOperation(method = "jumpInLiquid", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Holder;is(Lnet/minecraft/resources/ResourceKey;)Z"))
	private boolean bubbas_world_tweaks$soulLavaJump(Holder<?> fluid, ResourceKey<?> key, Operation<Boolean> original) {
		return original.call(fluid, key) || key == FluidIds.LAVA && fluid.is(SoulfireLava.KEY.identifier());
	}
}
