// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pointed dripstone dripping Soulfire Lava into already-full lava cauldrons. */
@Mixin(PointedDripstoneBlock.class)
abstract class PointedDripstoneSoulLavaMixin extends SpeleothemBlock {
	protected PointedDripstoneSoulLavaMixin(BlockState base, Properties properties) {
		super(base, properties);
	}

	@Shadow
	private static @Nullable BlockPos findFillableCauldronBelowStalactiteTip(Level level, BlockPos tip, Fluid fluid) {
		throw new AssertionError();
	}

	@Inject(method = "canFillCauldron", at = @At("HEAD"), cancellable = true)
	private static void bubbas_world_tweaks$allowSoulfireLava(Fluid fluid, CallbackInfoReturnable<Boolean> cir) {
		if (fluid == SoulfireLava.STILL) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "getDripParticle", at = @At("HEAD"), cancellable = true)
	private static void bubbas_world_tweaks$soulDripParticle(Level level, Fluid fluid, BlockPos pos,
			CallbackInfoReturnable<ParticleOptions> cir) {
		if (SoulfireLava.isSoulfireLava(fluid)) {
			cir.setReturnValue(ParticleTypes.SOUL_FIRE_FLAME);
		}
	}

	@Inject(method = "maybeTransferFluid", at = @At("HEAD"), cancellable = true)
	private static void bubbas_world_tweaks$transferSoulfireLava(BlockState state, ServerLevel level, BlockPos pos,
			float chance, CallbackInfo ci) {
		if (chance >= WorldTweaksTuning.SOUL_LAVA_DRIP_CHANCE || !isStalactiteStartPos(state, level, pos)) {
			return;
		}
		BlockPos tip = findTip(state, level, pos, 11, false);
		if (tip == null) {
			return;
		}
		if (PointedDripstoneBlock.getCauldronFillFluidType(level, tip) != SoulfireLava.STILL) {
			return;
		}
		BlockPos cauldron = findFillableCauldronBelowStalactiteTip(level, tip, SoulfireLava.STILL);
		if (cauldron != null) {
			level.levelEvent(1504, tip, 0);
			int delay = 50 + (tip.getY() - cauldron.getY());
			level.scheduleTick(cauldron, level.getBlockState(cauldron).getBlock(), delay);
		}
		ci.cancel();
	}
}
