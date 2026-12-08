// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.trees.TallerTrees;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Taller trees: trunk height, leaf radius and far-leaf trimming of every TreeFeature tree. */
@Mixin(TreeFeature.class)
abstract class TreeFeatureTallerMixin {
	@ModifyExpressionValue(method = "doPlace", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/feature/trunkplacers/TrunkPlacer;getTreeHeight(Lnet/minecraft/util/RandomSource;)I"))
	private int bwt$tallerTrunk(int height, @Local(argsOnly = true) RandomSource random) {
		return TallerTrees.applies((TreeFeature) (Object) this) ? height + TallerTrees.extraHeight(random) : height;
	}

	@WrapOperation(method = "doPlace", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/feature/foliageplacers/FoliagePlacer;foliageHeight(Lnet/minecraft/util/RandomSource;ILnet/minecraft/world/level/levelgen/feature/TreeFeature;)I"))
	private int bwt$deeperCrown(FoliagePlacer placer, RandomSource random, int treeHeight, TreeFeature tree, Operation<Integer> original) {
		int height = original.call(placer, random, treeHeight, tree);
		return TallerTrees.applies(tree) && TallerTrees.roundCrown(placer) ? height + WorldTweaksTuning.TREE_EXTRA_CROWN_DEPTH : height;
	}

	@ModifyExpressionValue(method = "doPlace", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/feature/foliageplacers/FoliagePlacer;foliageRadius(Lnet/minecraft/util/RandomSource;I)I"))
	private int bwt$widerLeaves(int radius) {
		return TallerTrees.applies((TreeFeature) (Object) this) ? radius + WorldTweaksTuning.TREE_EXTRA_LEAF_RADIUS : radius;
	}

	@ModifyExpressionValue(method = "place", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/feature/TreeFeature;doPlace(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Ljava/util/function/BiConsumer;Ljava/util/function/BiConsumer;Lnet/minecraft/world/level/levelgen/feature/foliageplacers/FoliagePlacer$FoliageSetter;)Z"))
	private boolean bwt$trimFarLeaves(boolean placed, @Local(argsOnly = true) WorldGenLevel level,
			@Local(ordinal = 1) Set<BlockPos> trunks, @Local(ordinal = 2) Set<BlockPos> foliage) {
		if (placed && TallerTrees.applies((TreeFeature) (Object) this)) {
			TallerTrees.trimFarLeaves(level, trunks, foliage);
		}
		return placed;
	}
}
