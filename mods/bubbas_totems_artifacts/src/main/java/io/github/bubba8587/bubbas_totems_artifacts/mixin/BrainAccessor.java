// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import java.util.Map;

import net.minecraft.world.entity.ai.Brain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A brain's behaviours, by priority. */
@Mixin(Brain.class)
public interface BrainAccessor {
	@Accessor("availableBehaviorsByPriority")
	Map<Integer, ?> bta$behaviorsByPriority();
}
