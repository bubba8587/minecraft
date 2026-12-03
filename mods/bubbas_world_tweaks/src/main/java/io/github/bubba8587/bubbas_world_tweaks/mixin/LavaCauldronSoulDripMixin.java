// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.LavaCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;

/** Allows already-full vanilla lava cauldrons to convert into Soulfire Lava Cauldrons from stalactite drips. */
@Mixin(LavaCauldronBlock.class)
abstract class LavaCauldronSoulDripMixin extends AbstractCauldronBlock {
	protected LavaCauldronSoulDripMixin(Properties properties, CauldronInteraction.Dispatcher interactions) {
		super(properties, interactions);
	}

	@Override
	protected boolean canReceiveStalactiteDrip(Fluid fluid) {
		return fluid == SoulfireLava.STILL;
	}

	@Override
	protected void receiveStalactiteDrip(BlockState state, Level level, BlockPos pos, Fluid fluid) {
		if (fluid == SoulfireLava.STILL) {
			BlockState next = SoulfireLava.CAULDRON.defaultBlockState();
			level.setBlockAndUpdate(pos, next);
			level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(next));
			level.levelEvent(1046, pos, 0);
		}
	}
}
