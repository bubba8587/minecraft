// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Scuttler golem pattern beside vanilla's snow, iron and copper golem patterns. */
@Mixin(CarvedPumpkinBlock.class)
abstract class CarvedPumpkinScuttlerGolemMixin {
	@Inject(method = "canSpawnGolem", at = @At("RETURN"), cancellable = true)
	private void bubbas_world_tweaks$canSpawnScuttlerGolem(LevelReader level, BlockPos topPos, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && ScuttlerGolems.canBuild(level, topPos)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "trySpawnGolem", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$trySpawnScuttlerGolem(Level level, BlockPos topPos, CallbackInfo ci) {
		BlockPattern.BlockPatternMatch match = ScuttlerGolems.findFlat(ScuttlerGolems.fullPattern(), level, topPos);
		if (match == null) {
			return;
		}
		ScuttlerGolem golem = ScuttlerGolems.SCUTTLER_GOLEM.create(level, EntitySpawnReason.TRIGGERED);
		if (golem != null) {
			BlockPos head = match.getBlock(0, 0, 0).getPos();
			BlockPos middle = match.getBlock(1, 0, 0).getPos();
			CarvedPumpkinBlockInvoker.bubbas_world_tweaks$spawnGolemInWorld(level, match, golem, middle);
			float yaw = Direction.getApproximateNearest(head.getX() - middle.getX(), 0, head.getZ() - middle.getZ()).toYRot();
			golem.setYRot(yaw);
			golem.setYHeadRot(yaw);
			golem.setYBodyRot(yaw);
			ci.cancel();
		}
	}
}
