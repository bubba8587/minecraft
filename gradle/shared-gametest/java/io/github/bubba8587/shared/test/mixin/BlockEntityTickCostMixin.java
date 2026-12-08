// dte:A2
package io.github.bubba8587.shared.test.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.shared.test.TickRecorder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tick budget (specs/quality.md "Tick budget"): each block entity's tick timed by type while a {@link TickRecorder} runs. */
@Mixin(Level.class)
abstract class BlockEntityTickCostMixin {
	@WrapOperation(method = "tickBlockEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/TickingBlockEntity;tick()V"))
	private void sharedTest$timeBlockEntity(TickingBlockEntity ticker, Operation<Void> original) {
		if (!TickRecorder.timing() || ((Level) (Object) this).isClientSide()) {
			original.call(ticker);
			return;
		}
		long start = System.nanoTime();
		original.call(ticker);
		TickRecorder.blockEntity(ticker.getType(), System.nanoTime() - start);
	}
}
