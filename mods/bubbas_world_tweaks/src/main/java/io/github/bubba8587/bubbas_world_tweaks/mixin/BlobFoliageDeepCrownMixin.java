// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.bubba8587.bubbas_world_tweaks.trees.TallerTrees;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Deeper crowns: the added layers under a blob crown stay at its full width. */
@Mixin(BlobFoliagePlacer.class)
abstract class BlobFoliageDeepCrownMixin {
	@ModifyArg(method = "createFoliage", index = 5, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/feature/foliageplacers/BlobFoliagePlacer;placeLeavesRow(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/levelgen/feature/foliageplacers/FoliagePlacer$FoliageSetter;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/feature/TreeFeature;Lnet/minecraft/core/BlockPos;IIZ)V"))
	private int bwt$fullWidthBelow(int radius, @Local(argsOnly = true) TreeFeature tree, @Local(argsOnly = true) FoliagePlacer.FoliageAttachment attachment,
			@Local(argsOnly = true, ordinal = 2) int leafRadius) {
		if (!TallerTrees.applies(tree) || !TallerTrees.roundCrown((FoliagePlacer) (Object) this)) {
			return radius;
		}
		return Math.min(radius, leafRadius + attachment.radiusOffsetXZ());
	}
}
