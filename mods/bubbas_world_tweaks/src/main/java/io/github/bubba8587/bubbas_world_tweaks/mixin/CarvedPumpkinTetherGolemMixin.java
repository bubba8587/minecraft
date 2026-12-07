// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tether Golem pattern: consumes the pumpkin and leaves the Lodestone intact as its base station. */
@Mixin(CarvedPumpkinBlock.class)
abstract class CarvedPumpkinTetherGolemMixin {
	@Inject(method = "canSpawnGolem", at = @At("RETURN"), cancellable = true)
	private void bubbas_world_tweaks$canSpawnTetherGolem(LevelReader level, BlockPos topPos, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && TetherGolems.canBuild(level, topPos)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "trySpawnGolem", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$trySpawnTetherGolem(Level level, BlockPos topPos, CallbackInfo ci) {
		BlockPattern.BlockPatternMatch match = TetherGolems.fullPattern().find(level, topPos);
		if (match == null) {
			return;
		}
		BlockPos pumpkinPos = match.getBlock(0, 0, 0).getPos();
		BlockPos lodestonePos = match.getBlock(0, 1, 0).getPos();
		if (!pumpkinPos.equals(lodestonePos.above())) {
			return;
		}
		TetherGolem golem = TetherGolems.TETHER_GOLEM.create(level, EntitySpawnReason.TRIGGERED);
		if (golem != null) {
			level.setBlock(pumpkinPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			level.levelEvent(2001, pumpkinPos, Block.getId(match.getBlock(0, 0, 0).getState()));
			golem.snapTo(lodestonePos.getX() + 0.5, lodestonePos.getY() + 1.15, lodestonePos.getZ() + 0.5, 0.0F, 0.0F);
			golem.setBasePos(lodestonePos);
			level.addFreshEntity(golem);
			if (level instanceof ServerLevel server) {
				for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, golem.getBoundingBox().inflate(5.0))) {
					CriteriaTriggers.SUMMONED_ENTITY.trigger(player, golem);
				}
				server.playSound(null, lodestonePos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.BLOCKS, 1.0F, 1.0F);
				server.playSound(null, lodestonePos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.3F);
				server.sendParticles(ParticleTypes.END_ROD, lodestonePos.getX() + 0.5, lodestonePos.getY() + 1.35, lodestonePos.getZ() + 0.5, 12, 0.25, 0.25, 0.25, 0.03);
			}
			level.updateNeighborsAt(pumpkinPos, Blocks.AIR);
			ci.cancel();
		}
	}
}
