// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_world_tweaks.generator.StoneGenerators;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Stone generators: lava meeting water or blue ice. */
@Mixin(LiquidBlock.class)
abstract class LiquidBlockGeneratorMixin {
	/** Blue ice reacts over any floor. */
	@ModifyExpressionValue(method = "shouldSpreadLiquid",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z", ordinal = 0))
	private boolean bubbas_world_tweaks$blueIceOnAnyFloor(boolean overSoulSoil) {
		return true;
	}

	/** The block formed. */
	@WrapOperation(method = "shouldSpreadLiquid",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"),
			require = 2, allow = 2)
	private boolean bubbas_world_tweaks$generatorStone(Level level, BlockPos pos, BlockState state, Operation<Boolean> original) {
		return original.call(level, pos, StoneGenerators.replace(level, pos, state));
	}
}
