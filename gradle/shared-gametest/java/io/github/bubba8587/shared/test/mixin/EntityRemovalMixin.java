// dte:A2
package io.github.bubba8587.shared.test.mixin;

import io.github.bubba8587.shared.test.TestDiary;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A mob leaving the level goes in the test diary, with what removed it. */
@Mixin(Entity.class)
abstract class EntityRemovalMixin {
	@Inject(method = "setRemoved", at = @At("HEAD"))
	private void sharedTest$noteRemoval(Entity.RemovalReason reason, CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (self instanceof LivingEntity && !(self instanceof Player) && !self.isRemoved()) {
			TestDiary.removed(self, reason);
		}
	}
}
