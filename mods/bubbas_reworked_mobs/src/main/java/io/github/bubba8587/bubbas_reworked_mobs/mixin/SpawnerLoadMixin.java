// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.world.SpawnerMobs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Spawner and trial spawner mobs loaded from spawn data (and their passengers) stay vanilla (world/SpawnerMobs). */
@Mixin(EntityType.class)
abstract class SpawnerLoadMixin {
	@Inject(method = "loadEntityRecursive(Lnet/minecraft/world/level/storage/ValueInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnRequest;Lnet/minecraft/world/entity/EntityProcessor;)Lnet/minecraft/world/entity/Entity;",
			at = @At("RETURN"))
	private static void brm$spawnerMobsStayVanilla(ValueInput input, Level level, EntitySpawnRequest request, EntityProcessor processor,
			CallbackInfoReturnable<Entity> cir) {
		Entity entity = cir.getReturnValue();
		if (entity != null && EntitySpawnReason.isSpawner(request.reason())) {
			SpawnerMobs.stayVanilla(entity);
		}
	}
}
