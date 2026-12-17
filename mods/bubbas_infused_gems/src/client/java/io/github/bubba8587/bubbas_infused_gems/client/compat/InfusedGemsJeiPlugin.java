// dte:C4,B20
package io.github.bubba8587.bubbas_infused_gems.client.compat;

import java.util.List;

import io.github.bubba8587.bubbas_infused_gems.BubbasInfusedGems;
import io.github.bubba8587.bubbas_infused_gems.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Optional JEI plugin (also read by REI/EMI bridges): documents Gem Socketing and Gem Inversion (specs/compat.md). */
public final class InfusedGemsJeiPlugin implements IModPlugin {
	private static final Identifier UID = BubbasInfusedGems.id("jei_plugin");

	@Override
	public Identifier getPluginUid() {
		return UID;
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		registration.addIngredientInfo(ModItems.GEM,
				Component.translatable("jei.bubbas_infused_gems.socket"),
				Component.translatable("jei.bubbas_infused_gems.invert"));
		registration.addRecipes(RecipeTypes.BREWING, List.of(
				registration.getVanillaRecipeFactory().createBrewingRecipe(
						List.of(new ItemStack(Items.FERMENTED_SPIDER_EYE)),
						new ItemStack(ModItems.GEM),
						new ItemStack(ModItems.GEM),
						BubbasInfusedGems.id("jei_invert_gem"))));
	}
}
