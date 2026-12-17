// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.api;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * A brewing recipe whose result depends on the bottle put in, naming sample inputs it matches. The Brewing Stand recipe
 * book shows it only for bottles the player has (specs/world-tweaks/brewing-book.md, "Samples").
 */
public interface SampledBrewingRecipe {
	List<ItemStack> sampleInputs();
}
