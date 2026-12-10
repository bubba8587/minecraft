// dte:A2
package io.github.bubba8587.shared.test.mixin;

import io.github.bubba8587.shared.test.TestDiary;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A sequence's wait that doesn't pass yet goes in the test's diary (vanilla drops it until the time limit). */
@Mixin(GameTestSequence.class)
abstract class SequenceWaitMixin {
	@Shadow
	@Final
	private GameTestInfo parent;

	@Shadow
	protected abstract void tick(int tick);

	@Redirect(method = "tickAndContinue", at = @At(value = "INVOKE", target = "Lnet/minecraft/gametest/framework/GameTestSequence;tick(I)V"))
	private void sharedTest$noteWait(GameTestSequence self, int tick) {
		try {
			this.tick(tick);
		} catch (GameTestAssertException e) {
			TestDiary.waited(this.parent, e.getDescription().getString(), tick);
			throw e;
		}
	}
}
