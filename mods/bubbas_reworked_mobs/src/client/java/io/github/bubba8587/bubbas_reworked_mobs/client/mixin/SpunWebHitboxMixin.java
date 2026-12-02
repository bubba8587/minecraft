// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.client.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.spider.SpunWeb;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonColors;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** F3+B draws each strand of a spun web instead of one giant span box. */
@Mixin(EntityHitboxDebugRenderer.class)
abstract class SpunWebHitboxMixin {
	@Inject(method = "showHitboxes", at = @At("HEAD"), cancellable = true)
	private void brm$showWebStrands(Entity entity, float partialTicks, boolean isServer, CallbackInfo ci) {
		if (!(entity instanceof SpunWeb web)) {
			return;
		}
		Vec3 origin = web.getPosition(partialTicks);
		int color = isServer ? ARGB.colorFromFloat(1.0F, 0.0F, 1.0F, 0.0F) : CommonColors.WHITE;
		for (SpunWeb.Strand strand : web.strands()) {
			Gizmos.line(origin.add(strand.a()), origin.add(strand.b()), color);
		}
		ci.cancel();
	}
}
