// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_wanderings.wanderer.Wanderers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTraderSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import io.github.bubba8587.bubbas_wanderings.wanderer.WandererCompanions;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.level.LevelReader;
import org.jspecify.annotations.Nullable;

/** Open-world wandering trader spawns draw from the Wanderers pool. */
@Mixin(WanderingTraderSpawner.class)
abstract class WanderingTraderSpawnerMixin {
	@WrapOperation(method = "spawn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/EntityType;spawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntitySpawnReason;)Lnet/minecraft/world/entity/Entity;"))
	private Entity bubbas$pickWandererType(EntityType<?> original, ServerLevel level, BlockPos pos, EntitySpawnReason reason, Operation<Entity> op) {
		return op.call(Wanderers.pickType(level.getRandom()), level, pos, reason);
	}

	@Shadow
	private native @Nullable BlockPos findSpawnPositionNear(LevelReader level, BlockPos referencePosition, int radius);

	/** The Explorer and Drover bring their own animals instead of trader llamas. */
	@Inject(method = "tryToSpawnLlamaFor", at = @At("HEAD"), cancellable = true)
	private void bubbas$companions(ServerLevel level, WanderingTrader trader, int radius, CallbackInfo ci) {
		if (WandererCompanions.type(trader, 0) == null) {
			return;
		}
		ci.cancel();
		BlockPos at = findSpawnPositionNear(level, trader.blockPosition(), radius);
		if (at != null) {
			int index = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, trader.getBoundingBox().inflate(16.0),
					m -> m.getLeashHolder() == trader && m.hasAttached(WandererCompanions.STAY)).size();
			WandererCompanions.spawn(level, trader, at, index);
		}
	}
}
