// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.api;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * A brewing recipe whose real inputs can't be read off its ingredients (its {@code matches} checks more), naming sample
 * inputs the Brewing Stand recipe book shows (specs/world-tweaks/brewing-book.md, "Samples").
 */
public interface SampledBrewingRecipe {
	List<ItemStack> sampleInputs();
}
