// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.bogged.BoggedLurk;
import io.github.bubba8587.bubbas_reworked_mobs.undead.FireWard;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import org.spongepowered.asm.mixin.Mixin;

/** The lurking bogged's mind, as the fire ward asks it (specs/undead/fire-ward.md). */
@Mixin(Bogged.class)
abstract class BoggedMindMixin implements FireWard.MindAtWork {
	@Override
	public boolean atWork() {
		return BoggedLurk.atWork((Bogged) (Object) this);
	}
}
