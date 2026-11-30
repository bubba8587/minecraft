// dte:C4
package io.github.bubba8587.bubbas_infused_gems.test.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The movement steps gems change, run as the game runs them. */
@Mixin(LivingEntity.class)
public interface LivingEntityInvoker {
	@Invoker("getEffectiveGravity")
	double bubbas$effectiveGravity();

	@Invoker("travelInWater")
	void bubbas$travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY);
}
