// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Accessor for registering cauldron bucket interactions. */
@Mixin(CauldronInteraction.Dispatcher.class)
public interface CauldronDispatcherAccessor {
	@Invoker("put")
	void bubbas_world_tweaks$put(Item item, CauldronInteraction interaction);
}
