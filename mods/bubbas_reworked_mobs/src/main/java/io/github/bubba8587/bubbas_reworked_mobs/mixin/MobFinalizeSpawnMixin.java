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
 * Which reworked mobs stay vanilla: endermen from vanilla's random natural spawning (specs/endermen/README.md; cairn
 * spawns are marked by EndermanSpawning), and mobs from spawners and trial spawners (world/SpawnerMobs; spawn data with
 * custom fields skips finalizeSpawn and is caught by SpawnerLoadMixin). Spawn eggs and commands give reworked ones.
 * Drowned also have their own finalizeSpawn hook (DrownedMixin), which must run before vanilla picks their gear.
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
