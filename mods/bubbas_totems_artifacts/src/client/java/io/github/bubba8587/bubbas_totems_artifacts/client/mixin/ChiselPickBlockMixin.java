// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Middle click with a Chisel aimed at a carved face: copy that face's rune onto the Chisel. */
@Mixin(Minecraft.class)
abstract class ChiselPickBlockMixin {
	@Shadow
	public @Nullable LocalPlayer player;

	@Shadow
	public @Nullable HitResult hitResult;

	@Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
	private void bta$pickChiselRune(CallbackInfo ci) {
		if (player != null && !player.isShiftKeyDown() && player.getMainHandItem().is(ModItems.CHISEL)
				&& hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			int rune = Runes.at(player.level(), hit.getBlockPos(), hit.getDirection());
			if (rune != Runes.BLANK) {
				ClientPlayNetworking.send(new ChiselPick.Payload(InteractionHand.MAIN_HAND, rune));
				ci.cancel();
			}
		}
	}
}
