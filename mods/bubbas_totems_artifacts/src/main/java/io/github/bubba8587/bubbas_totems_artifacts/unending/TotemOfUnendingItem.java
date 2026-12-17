// dte:C6,B17,B19
package io.github.bubba8587.bubbas_totems_artifacts.unending;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningPortalBlock;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningState;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningTuning;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.DimensionSlot;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Totem of Unending: right-click summons a temporary pure-white Beginning Gate; passive saves from death into The Beginning. */
public class TotemOfUnendingItem extends StatueTotemItem {
	public TotemOfUnendingItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSecondaryUseActive() || player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		DimensionSlot slot = DimensionSlot.forDimension(level.dimension());
		if (slot == null) {
			return InteractionResult.PASS;
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}
		Direction facing = player.getDirection();
		Direction.Axis axis = facing.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
		BlockPos base = player.blockPosition().relative(facing, 3);
		List<BlockPos> cells = new ArrayList<>(6);
		for (int u = 0; u <= 1; u++) {
			for (int v = 0; v <= 2; v++) {
				BlockPos p = axis == Direction.Axis.X
						? new BlockPos(base.getX() + u, base.getY() + v, base.getZ())
						: new BlockPos(base.getX(), base.getY() + v, base.getZ() + u);
				if (!serverLevel.getBlockState(p).isAir()) {
					return InteractionResult.PASS;
				}
				cells.add(p);
			}
		}
		BlockState portal = ModBlocks.BEGINNING_PORTAL.defaultBlockState().setValue(BeginningPortalBlock.AXIS, axis);
		for (BlockPos p : cells) {
			serverLevel.setBlock(p, portal, 3);
		}
		long expiresAt = serverLevel.getServer().overworld().getGameTime() + BeginningTuning.TEMP_GATE_LIFETIME_TICKS;
		BeginningState.addTempGate(slot, cells, expiresAt);
		player.getCooldowns().addCooldown(stack, BeginningTuning.UNENDING_GATE_COOLDOWN_TICKS);
		serverLevel.playSound(null, base, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.4F);
		serverLevel.sendParticles(ParticleTypes.END_ROD, base.getX() + 0.5, base.getY() + 1.5, base.getZ() + 0.5,
				32, 0.7, 1.0, 0.7, 0.04);
		return InteractionResult.SUCCESS;
	}
}
