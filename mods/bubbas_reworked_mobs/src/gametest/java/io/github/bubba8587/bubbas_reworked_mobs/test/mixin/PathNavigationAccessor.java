// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test.mixin;

import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test-only: how far a mob's navigation may plan paths. */
@Mixin(PathNavigation.class)
public interface PathNavigationAccessor {
	@Accessor("requiredPathLength")
	float brmTest$requiredPathLength();
}
