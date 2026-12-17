// dte:C6,B20
package io.github.bubba8587.bubbas_totems_artifacts.client.compat;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.relic.Relics;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** JEI plugin, loaded only with JEI: how Relic Map Shreds combine (specs/compat.md). */
public final class TotemsJeiPlugin implements IModPlugin {
	private static final Identifier UID = BubbasTotemsArtifacts.id("jei_plugin");

	@Override
	public Identifier getPluginUid() {
		return UID;
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		// Info page: EMI's own JSON instead when EMI is loaded (specs/compat.md).
		if (!FabricLoader.getInstance().isModLoaded("emi")) {
			registration.addIngredientInfo(Relics.RELIC_MAP_SHRED,
					Component.translatable("jei.bubbas_totems_artifacts.relic_shreds"));
		}
	}
}
