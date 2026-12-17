// dte:C4,B20
package io.github.bubba8587.bubbas_infused_gems.client.compat;

import java.util.List;

import io.github.bubba8587.bubbas_infused_gems.BubbasInfusedGems;
import io.github.bubba8587.bubbas_infused_gems.registry.ModItems;
import io.github.bubba8587.bubbas_infused_gems.station.GemInversion;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** JEI plugin, loaded only with JEI: Gem Socketing and Gem Inversion pages, and a real inversion brew (specs/compat.md). */
public final class InfusedGemsJeiPlugin implements IModPlugin {
	private static final Identifier UID = BubbasInfusedGems.id("jei_plugin");

	@Override
	public Identifier getPluginUid() {
		return UID;
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		// Info pages: EMI's own JSON instead when EMI is loaded (specs/compat.md).
		if (!FabricLoader.getInstance().isModLoaded("emi")) {
			registration.addIngredientInfo(ModItems.GEM,
					Component.translatable("jei.bubbas_infused_gems.socket"),
					Component.translatable("jei.bubbas_infused_gems.invert"));
		}
		ItemStack sample = GemInversion.sampleInput();
		registration.addRecipes(RecipeTypes.BREWING, List.of(
				registration.getVanillaRecipeFactory().createBrewingRecipe(
						List.of(new ItemStack(Items.FERMENTED_SPIDER_EYE)),
						sample,
						GemInversion.invert(sample),
						BubbasInfusedGems.id("jei_invert_gem"))));
	}
}
