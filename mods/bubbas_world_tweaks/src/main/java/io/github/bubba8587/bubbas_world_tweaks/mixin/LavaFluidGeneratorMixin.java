// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_world_tweaks.generator.StoneGenerators;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Stone generators: lava flowing down into water. */
@Mixin(LavaFluid.class)
abstract class LavaFluidGeneratorMixin {
	@WrapOperation(method = "spreadTo",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"),
			require = 1, allow = 1)
	private boolean bubbas_world_tweaks$generatorStone(LevelAccessor level, BlockPos pos, BlockState state, Operation<Boolean> original) {
		return original.call(level, pos, StoneGenerators.replace(level, pos, state));
	}
}
