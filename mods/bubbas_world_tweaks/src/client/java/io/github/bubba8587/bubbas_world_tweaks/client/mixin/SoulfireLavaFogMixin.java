// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.client.mixin;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.environment.LavaFogEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Soul-coloured lava fog with the camera in Soulfire Lava. */
@Mixin(LavaFogEnvironment.class)
abstract class SoulfireLavaFogMixin {
	@Unique
	private static final Vector3fc SOUL_COLOR = ARGB.vector3fFromRGB24(WorldTweaksTuning.SOUL_LAVA_FOG_RGB);

	@Inject(method = "getBaseColor", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$soulColor(ClientLevel level, Camera camera, int renderDistance, float partialTicks,
			CallbackInfoReturnable<Vector3fc> cir) {
		if (SoulfireLava.isSoulfireLava(level.getFluidState(BlockPos.containing(camera.position())))) {
			cir.setReturnValue(SOUL_COLOR);
		}
	}
}
