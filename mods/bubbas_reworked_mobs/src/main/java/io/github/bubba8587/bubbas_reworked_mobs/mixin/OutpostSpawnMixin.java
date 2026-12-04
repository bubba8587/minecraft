// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import java.util.Map;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pillager outposts spawn no pillagers of their own: their roster is the camp's (specs/monster-camps/banners-and-resets.md).
 */
@Mixin(ChunkGenerator.class)
abstract class OutpostSpawnMixin {
	@WrapOperation(method = "getMobsAt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/structure/Structure;spawnOverrides()Ljava/util/Map;"))
	private Map<MobCategory, StructureSpawnOverride> brm$outpostsHaveNoSpawnOverride(Structure structure, Operation<Map<MobCategory, StructureSpawnOverride>> original,
			Level level, StructureManager structureManager, MobCategory mobCategory, BlockPos pos) {
		if (level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getValue(BuiltinStructures.PILLAGER_OUTPOST) == structure) {
			return Map.of();
		}
		return original.call(structure);
	}
}
