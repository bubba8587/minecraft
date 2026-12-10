// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_world_tweaks.generator.StoneGenerators;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stone generators: lava meeting water, blue ice, or Soulfire Lava. */
@Mixin(LiquidBlock.class)
abstract class LiquidBlockGeneratorMixin {
	@Shadow
	@Final
	protected FlowingFluid fluid;

	/** Regular lava meeting Soulfire Lava forms Obsidian (source) or Magma Block (flowing); Soulfire Lava itself skips vanilla lava's reactions (it has its own, in SoulfireLavaBlock). */
	@Inject(method = "shouldSpreadLiquid", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$meetSoulfireLava(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
		if (SoulfireLava.isSoulfireLava(this.fluid)) {
			cir.setReturnValue(true);
			return;
		}
		if (!this.fluid.builtInRegistryHolder().is(FluidTags.LAVA)) {
			return;
		}
		for (Direction dir : LiquidBlock.POSSIBLE_FLOW_DIRECTIONS) {
			BlockPos beside = pos.relative(dir.getOpposite());
			if (SoulfireLava.isSoulfireLava(level.getFluidState(beside))) {
				Block made = level.getFluidState(pos).isSource() ? Blocks.OBSIDIAN : Blocks.MAGMA_BLOCK;
				level.setBlockAndUpdate(pos, made.defaultBlockState());
				level.levelEvent(1501, pos, 0);
				cir.setReturnValue(false);
				return;
			}
		}
	}

	/** Blue ice reacts over any floor. */
	@ModifyExpressionValue(method = "shouldSpreadLiquid",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z", ordinal = 0))
	private boolean bubbas_world_tweaks$blueIceOnAnyFloor(boolean overSoulSoil) {
		return true;
	}

	/** The block formed (lava's cobblestone, obsidian and basalt; water's brittle ice passes through unchanged). */
	@WrapOperation(method = "shouldSpreadLiquid",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"),
			require = 3, allow = 3)
	private boolean bubbas_world_tweaks$generatorStone(Level level, BlockPos pos, BlockState state, Operation<Boolean> original) {
		return original.call(level, pos, StoneGenerators.replace(level, pos, state));
	}
}
