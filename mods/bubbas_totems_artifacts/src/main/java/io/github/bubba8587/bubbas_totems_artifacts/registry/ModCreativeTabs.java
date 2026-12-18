// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.registry;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

public final class ModCreativeTabs {
	public static final ResourceKey<CreativeModeTab> MAIN_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, BubbasTotemsArtifacts.id("main"));
	public static final CreativeModeTab MAIN = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN_KEY,
			FabricCreativeModeTab.builder()
					.icon(() -> new ItemStack(ModItems.TOTEM_OF_WARDING))
					.title(Component.translatable("itemGroup." + BubbasTotemsArtifacts.MOD_ID))
					.displayItems((params, output) -> {
						output.accept(ModItems.TOTEM_OF_WARDING);
						output.accept(ModItems.TOTEM_OF_KEEPING);
						output.accept(ModItems.TOTEM_OF_GATHERING);
						output.accept(ModItems.TOTEM_OF_FORTIFICATION);
						output.accept(ModItems.TOTEM_OF_GROWTH);
						output.accept(ModItems.TOTEM_OF_SEEKING);
						output.accept(ModItems.TOTEM_OF_THE_BEGINNING);
						output.accept(ModItems.TOTEM_OF_THE_END);
						output.accept(ModItems.TOTEM_OF_HERDING);
						output.accept(ModItems.TOTEM_OF_CLEAR_SKIES);
						output.accept(ModItems.TOTEM_OF_NORTH_WIND);
						output.accept(ModItems.TOTEM_OF_UNENDING);
						output.accept(ModItems.TOTEM_OF_SIFTING);
						output.accept(ModItems.GRAVE_TALISMAN);
						output.accept(ModItems.CHISEL);
						output.accept(ModItems.ECHO_SWORD);
						output.accept(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE);
						output.accept(ModItems.ECHO_HELMET);
						output.accept(ModItems.ECHO_CHESTPLATE);
						output.accept(ModItems.ECHO_LEGGINGS);
						output.accept(ModItems.ECHO_BOOTS);
					})
					.build());

	private ModCreativeTabs() {
	}

	public static void initialize() {
	}
}
