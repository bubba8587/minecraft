// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import java.util.Objects;

import io.github.bubba8587.bubbas_wanderings.structure.WishingWells;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wishing well offerings from different throwers stay separate stacks, so each player's own nugget pays them. */
@Mixin(ItemEntity.class)
public abstract class OfferingMergeMixin {
	@Inject(method = "tryToMerge", at = @At("HEAD"), cancellable = true)
	private void bubbas$keepThrowersApart(ItemEntity other, CallbackInfo ci) {
		ItemEntity self = (ItemEntity) (Object) this;
		if (self.getItem().is(WishingWells.OFFERINGS) && !Objects.equals(WishingWells.thrower(self), WishingWells.thrower(other))) {
			ci.cancel();
		}
	}
}
