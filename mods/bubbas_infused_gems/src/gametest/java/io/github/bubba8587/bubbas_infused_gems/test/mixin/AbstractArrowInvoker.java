// dte:C4
package io.github.bubba8587.bubbas_infused_gems.test.mixin;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the tests land any arrow on an entity without aiming it. */
@Mixin(AbstractArrow.class)
public interface AbstractArrowInvoker {
	@Invoker("onHitEntity")
	void bubbas$land(EntityHitResult hit);
}
