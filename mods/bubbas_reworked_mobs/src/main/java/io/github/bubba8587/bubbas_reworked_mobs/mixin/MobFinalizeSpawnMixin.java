// dte:C1,D2
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanAccess;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Which reworked mobs stay vanilla at spawn (specs/creepers/senses-and-fuse.md "Except spawner creepers",
 * specs/endermen/).
 */
@Mixin(Mob.class)
abstract class MobFinalizeSpawnMixin {
	@Inject(method = "finalizeSpawn", at = @At("HEAD"))
	private void brm$naturalEndermenStayVanilla(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
			@Nullable SpawnGroupData groupData, CallbackInfoReturnable<SpawnGroupData> cir) {
		if (EntitySpawnReason.isSpawner(reason)) {
			io.github.bubba8587.bubbas_reworked_mobs.world.SpawnerMobs.stayVanilla((Mob) (Object) this);
		} else if (this instanceof EndermanAccess access && reason == EntitySpawnReason.NATURAL && !access.brm$isCairnSpawn()) {
			access.brm$makeVanilla();
		}
	}
}
