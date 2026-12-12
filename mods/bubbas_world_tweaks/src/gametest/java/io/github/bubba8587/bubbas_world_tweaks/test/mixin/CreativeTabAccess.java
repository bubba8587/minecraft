// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Tests: open a creative tab without clicking. */
@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeTabAccess {
	@Invoker("selectTab")
	void bwtTest$selectTab(CreativeModeTab tab);
}
