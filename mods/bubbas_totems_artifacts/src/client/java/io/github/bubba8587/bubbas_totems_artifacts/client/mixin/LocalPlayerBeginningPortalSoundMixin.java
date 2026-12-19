// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Stepping into a Beginning gate shimmers like amethyst instead of the Nether portal's whoosh. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerBeginningPortalSoundMixin {
	@Redirect(method = "handlePortalTransitionEffect", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;forLocalAmbience(Lnet/minecraft/sounds/SoundEvent;FF)Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;"))
	private SimpleSoundInstance bta$gateSound(SoundEvent sound, float pitch, float volume) {
		LocalPlayer self = (LocalPlayer) (Object) this;
		if (self.portalProcess != null && self.portalProcess.isSamePortal(ModBlocks.BEGINNING_PORTAL)) {
			return SimpleSoundInstance.forLocalAmbience(SoundEvents.AMETHYST_BLOCK_RESONATE, BeginningTuning.GATE_ENTER_PITCH, BeginningTuning.GATE_ENTER_VOLUME);
		}
		return SimpleSoundInstance.forLocalAmbience(sound, pitch, volume);
	}
}
