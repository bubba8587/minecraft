// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.bubba8587.bubbas_totems_artifacts.keeping.Keeping;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Totem of Keeping (keeping/Keeping): claims a kept death before dropAllDeathLoot so grave mods leave it alone. */
@Mixin(value = LivingEntity.class, priority = 500)
abstract class KeepingDeathSourceMixin {
	@WrapMethod(method = "dropAllDeathLoot")
	private void bta$dyingFrom(ServerLevel level, DamageSource source, Operation<Void> original) {
		if (!((Object) this instanceof ServerPlayer player)) {
			original.call(level, source);
			return;
		}
		Keeping.DYING_FROM.set(source);
		try {
			if (Keeping.tryKeep(level, player)) {
				return;
			}
			original.call(level, source);
		} finally {
			Keeping.DYING_FROM.remove();
		}
	}
}
