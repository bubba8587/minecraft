// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_world_tweaks.generator.StoneGenerators;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stone generators: lava flowing into water or Soulfire Lava. */
@Mixin(LavaFluid.class)
abstract class LavaFluidGeneratorMixin {
	@Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$flowIntoSoulfireLava(LevelAccessor level, BlockPos pos, BlockState state, Direction dir,
			FluidState fluidState, CallbackInfo ci) {
		FluidState target = level.getFluidState(pos);
		if (SoulfireLava.isSoulfireLava(target)) {
			BlockState made = target.isSource() ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.MAGMA_BLOCK.defaultBlockState();
			level.setBlock(pos, made, 3);
			level.levelEvent(1501, pos, 0);
			if (target.isSource()) {
				io.github.bubba8587.bubbas_world_tweaks.generator.StoneGenerators.generated(level, pos);
			}
			ci.cancel();
		}
	}

	@WrapOperation(method = "spreadTo",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"),
			require = 1, allow = 1)
	private boolean bubbas_world_tweaks$generatorStone(LevelAccessor level, BlockPos pos, BlockState state, Operation<Boolean> original) {
		return original.call(level, pos, StoneGenerators.replace(level, pos, state));
	}
}
