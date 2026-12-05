// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.mixin;

import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Loom results that are not banners (Rope, Swinging Vine) get no banner preview. */
@Mixin(LoomScreen.class)
abstract class LoomScreenRopeMixin {
	@Shadow private @Nullable BannerPatternLayers resultBannerPatterns;

	@Inject(method = "containerChanged", at = @At("TAIL"))
	private void bubbas_world_tweaks$noPreviewForNonBanners(CallbackInfo ci) {
		LoomScreen screen = (LoomScreen) (Object) this;
		if (!(screen.getMenu().getResultSlot().getItem().getItem() instanceof BannerItem)) {
			this.resultBannerPatterns = null;
		}
	}
}
