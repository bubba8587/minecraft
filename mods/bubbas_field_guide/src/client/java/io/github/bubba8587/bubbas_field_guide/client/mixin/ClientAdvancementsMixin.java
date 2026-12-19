package io.github.bubba8587.bubbas_field_guide.client.mixin;

import io.github.bubba8587.bubbas_field_guide.client.NewPages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the new-page cue when the client's advancements change. */
@Mixin(ClientAdvancements.class)
public abstract class ClientAdvancementsMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "update", at = @At("TAIL"))
	private void bubbas_field_guide$afterUpdate(ClientboundUpdateAdvancementsPacket packet, CallbackInfo ci) {
		NewPages.afterUpdate(this.minecraft, packet.shouldReset());
	}
}
