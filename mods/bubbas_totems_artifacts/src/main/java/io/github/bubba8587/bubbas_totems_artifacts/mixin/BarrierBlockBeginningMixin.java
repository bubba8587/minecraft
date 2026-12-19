// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningUntouchable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BarrierBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;

/** The Beginning's invisible walkways give nothing away: a held player's crosshair passes through barriers (no outline), feet still stand on them. */
@Mixin(BarrierBlock.class)
abstract class BarrierBlockBeginningMixin extends Block {
	private BarrierBlockBeginningMixin(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (context instanceof EntityCollisionContext entityContext && entityContext.getEntity() instanceof Player player
				&& BeginningUntouchable.applies(player, player.level())) {
			return Shapes.empty();
		}
		return super.getShape(state, level, pos, context);
	}
}
