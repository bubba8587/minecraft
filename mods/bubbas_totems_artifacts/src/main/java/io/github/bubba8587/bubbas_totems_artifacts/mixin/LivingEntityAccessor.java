// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The hurt cooldown's last damage is protected; the echo strike reads a sword hit's damage from it and leaves it as it found it. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
	@Accessor("lastHurt")
	float bta$lastHurt();

	@Accessor("lastHurt")
	void bta$setLastHurt(float lastHurt);
}
