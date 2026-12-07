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
import org.spongepowered.asm.mixin.injection.At;

/** Open-world wandering trader spawns draw from the Wanderers pool. */
@Mixin(WanderingTraderSpawner.class)
abstract class WanderingTraderSpawnerMixin {
	@WrapOperation(method = "spawn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/EntityType;spawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntitySpawnReason;)Lnet/minecraft/world/entity/Entity;"))
	private Entity bubbas$pickWandererType(EntityType<?> original, ServerLevel level, BlockPos pos, EntitySpawnReason reason, Operation<Entity> op) {
		return op.call(Wanderers.pickType(level.getRandom()), level, pos, reason);
	}
}
