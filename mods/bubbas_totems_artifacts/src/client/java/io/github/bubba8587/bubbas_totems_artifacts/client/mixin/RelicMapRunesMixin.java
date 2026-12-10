// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.bubba8587.bubbas_totems_artifacts.client.chisel.RelicMapRunes;
import io.github.bubba8587.bubbas_totems_artifacts.relic.Relics;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.world.item.ItemStack;

/** A held relic map: its rune code inked in its corner. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class RelicMapRunesMixin {
	@Inject(method = "submitMap", at = @At("TAIL"))
	private void bubbas_totems_artifacts$runes(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, boolean mainHand,
			FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
		ItemStack itemStack = mainHand ? state.mainHandItem : state.offHandItem;
		List<Integer> runes = itemStack.get(Relics.RUNES);
		if (runes != null && !runes.isEmpty()) {
			RelicMapRunes.submit(runes, poseStack, collector, lightCoords);
		}
	}
}
