// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.soulfire.Soulfire;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulfireTuning;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Some skeletons spawning in soul sand valleys carry a Soulflame bow. */
@Mixin(AbstractSkeleton.class)
abstract class SoulflameSkeletonMixin {
	@Inject(method = "finalizeSpawn", at = @At("RETURN"))
	private void brm$soulflameBow(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
			@Nullable SpawnGroupData groupData, CallbackInfoReturnable<SpawnGroupData> cir) {
		AbstractSkeleton self = (AbstractSkeleton) (Object) this;
		if (self.getType() != EntityTypes.SKELETON || (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION)
				|| !level.getBiome(self.blockPosition()).is(Biomes.SOUL_SAND_VALLEY)
				|| self.getRandom().nextFloat() >= SoulfireTuning.SOULFLAME_SKELETON_CHANCE) {
			return;
		}
		ItemStack bow = self.getItemBySlot(EquipmentSlot.MAINHAND);
		if (!bow.is(Items.BOW)) {
			return;
		}
		level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Soulfire.SOULFLAME).ifPresent(soulflame -> {
			bow.enchant(soulflame, 1);
			self.reassessWeaponGoal();
		});
	}
}
