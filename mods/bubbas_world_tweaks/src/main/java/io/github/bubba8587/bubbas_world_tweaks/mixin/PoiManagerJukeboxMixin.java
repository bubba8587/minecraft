// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolems;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Jukebox POI on chunk load. */
@Mixin(PoiManager.class)
abstract class PoiManagerJukeboxMixin {
	@Inject(method = "checkConsistencyWithBlocks", at = @At("TAIL"))
	private void bubbas_world_tweaks$indexJukeboxes(SectionPos sectionPos, LevelChunkSection blockSection, CallbackInfo ci) {
		AmethystGolems.indexJukeboxes((PoiManager) (Object) this, sectionPos, blockSection);
	}
}
