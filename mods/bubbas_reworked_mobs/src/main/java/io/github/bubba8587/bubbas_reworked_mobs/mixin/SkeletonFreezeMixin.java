// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import io.github.bubba8587.bubbas_reworked_mobs.registry.ModEntities;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.entity.WokenSkeleton;
import io.github.bubba8587.bubbas_reworked_mobs.undead.entity.WokenStray;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Powder snow freezing for woken skeletons and strays (specs/undead/variants.md "Staying woken"). */
@Mixin(Skeleton.class)
abstract class SkeletonFreezeMixin {
	private static final String TRACKER = "Lnet/minecraft/world/entity/ConversionTracker;<init>(Lnet/minecraft/world/entity/Mob;"
			+ "Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/util/function/Supplier;Ljava/util/function/Supplier;"
			+ "Ljava/util/function/BooleanSupplier;Ljava/lang/String;ILjava/lang/String;ILjava/util/function/BiConsumer;)V";

	@SuppressWarnings({"unchecked", "rawtypes"})
	@ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = TRACKER), index = 2)
	private Supplier<EntityType<? extends AbstractSkeleton>> brm$freezesIntoWokenStray(Supplier<EntityType<? extends AbstractSkeleton>> original) {
		if ((Object) this instanceof WokenSkeleton) {
			return () -> (EntityType) ModEntities.woken(UndeadVariant.STRAY);
		}
		return original;
	}

	@ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = TRACKER), index = 4)
	private BooleanSupplier brm$wokenStrayNeverFreezes(BooleanSupplier original) {
		return (Object) this instanceof WokenStray ? () -> false : original;
	}
}
