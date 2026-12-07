// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Middle click with a Chisel (either hand) aimed at a carved face: copy that face's rune onto the Chisel. */
@Mixin(Minecraft.class)
abstract class ChiselPickBlockMixin {
	@Shadow
	public @Nullable LocalPlayer player;

	@Shadow
	public @Nullable HitResult hitResult;

	@Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
	private void bta$pickChiselRune(CallbackInfo ci) {
		InteractionHand hand = chiselHand();
		if (hand != null && !player.isShiftKeyDown() && hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			int rune = Runes.at(player.level(), hit.getBlockPos(), hit.getDirection());
			if (rune != Runes.BLANK) {
				ClientPlayNetworking.send(new ChiselPick.Payload(hand, rune));
				ci.cancel();
			}
		}
	}

	/** The Chisel's hand: the main hand, or the off hand while the main hand holds no block to pick. */
	private @Nullable InteractionHand chiselHand() {
		if (player == null) {
			return null;
		}
		if (player.getMainHandItem().is(ModItems.CHISEL)) {
			return InteractionHand.MAIN_HAND;
		}
		boolean mainHoldsBlock = player.getMainHandItem().getItem() instanceof BlockItem;
		return !mainHoldsBlock && player.getOffhandItem().is(ModItems.CHISEL) ? InteractionHand.OFF_HAND : null;
	}
}
