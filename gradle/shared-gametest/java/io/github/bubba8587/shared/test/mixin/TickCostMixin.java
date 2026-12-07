// dte:A2
package io.github.bubba8587.shared.test.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.bubba8587.shared.test.TickRecorder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Tick budget (specs/quality.md "Tick budget"): each entity's tick timed by type while a {@link TickRecorder} runs. */
@Mixin(ServerLevel.class)
abstract class TickCostMixin {
	@WrapMethod(method = "tickNonPassenger")
	private void sharedTest$timeEntity(Entity entity, Operation<Void> original) {
		if (!TickRecorder.timing()) {
			original.call(entity);
			return;
		}
		long start = System.nanoTime();
		original.call(entity);
		TickRecorder.entity(entity, System.nanoTime() - start);
	}
}
