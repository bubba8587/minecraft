// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.registry;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.Soulfire;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.phasing.Phasing;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

/** The mod's own tab (everything) and its places in vanilla's tabs beside vanilla relatives (specs/undead/robbing-and-mining.md "Creative tab"). */
public final class ModCreativeTabs {
	public static final ResourceKey<CreativeModeTab> MAIN_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, BubbasReworkedMobs.id("main"));
	public static final CreativeModeTab MAIN = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN_KEY,
			FabricCreativeModeTab.builder()
					.icon(() -> new ItemStack(ModItems.sleeper(UndeadVariant.SKELETON)))
					.title(Component.translatable("itemGroup." + BubbasReworkedMobs.MOD_ID))
					.displayItems((params, output) -> {
						// Sleepers: per kind, sleeping then statue; the clicked face picks the pose
						for (UndeadVariant variant : UndeadVariant.values()) {
							output.accept(SleeperItem.form(ModItems.sleeper(variant), false));
							output.accept(SleeperItem.form(ModItems.sleeper(variant), true));
						}
						output.accept(ModItems.GRAVESTONE);
						output.accept(ModItems.BUDDING_SLIME);
						// Wither Captain
						output.accept(ModItems.WITHER_CAPTAIN_SPAWN_EGG);
						output.accept(ModItems.CAPTAINS_HELM);
						output.accept(ModItems.NETHER_STAR_SHARD);
						// Boss piglins
						output.accept(ModItems.BOSS_PIGLIN_SPAWN_EGG);
						output.accept(ModItems.ZOMBIFIED_BOSS_PIGLIN_SPAWN_EGG);
						// Soul fire
						output.accept(ModItems.SOULFIRE_BLAZE_SPAWN_EGG);
						output.accept(Soulfire.SOUL_BLAZE_ROD);
						output.accept(Soulfire.SOUL_BLAZE_POWDER);
						output.accept(Soulfire.SOUL_FIRE_CHARGE);
						output.accept(Phasing.EYE_OF_THE_SOUL);
					})
					.build());

	private ModCreativeTabs() {
	}

	private static void after(ResourceKey<CreativeModeTab> tab, Item vanilla, Item ours) {
		CreativeModeTabEvents.modifyOutputEvent(tab).register(output -> output.insertAfter(vanilla, ours));
	}

	public static void initialize() {
		after(CreativeModeTabs.SPAWN_EGGS, Items.WITHER_SKELETON_SPAWN_EGG, ModItems.WITHER_CAPTAIN_SPAWN_EGG);
		after(CreativeModeTabs.SPAWN_EGGS, Items.BLAZE_SPAWN_EGG, ModItems.SOULFIRE_BLAZE_SPAWN_EGG);
		after(CreativeModeTabs.SPAWN_EGGS, Items.PIGLIN_BRUTE_SPAWN_EGG, ModItems.BOSS_PIGLIN_SPAWN_EGG);
		after(CreativeModeTabs.SPAWN_EGGS, Items.ZOMBIFIED_PIGLIN_SPAWN_EGG, ModItems.ZOMBIFIED_BOSS_PIGLIN_SPAWN_EGG);
		after(CreativeModeTabs.INGREDIENTS, Items.BLAZE_ROD, Soulfire.SOUL_BLAZE_ROD);
		after(CreativeModeTabs.INGREDIENTS, Items.BLAZE_POWDER, Soulfire.SOUL_BLAZE_POWDER);
		after(CreativeModeTabs.INGREDIENTS, Items.NETHER_STAR, ModItems.NETHER_STAR_SHARD);
		after(CreativeModeTabs.INGREDIENTS, Items.FIRE_CHARGE, Soulfire.SOUL_FIRE_CHARGE);
		after(CreativeModeTabs.TOOLS_AND_UTILITIES, Items.FIRE_CHARGE, Soulfire.SOUL_FIRE_CHARGE);
		after(CreativeModeTabs.TOOLS_AND_UTILITIES, Items.ENDER_EYE, Phasing.EYE_OF_THE_SOUL);
		after(CreativeModeTabs.COMBAT, Items.TURTLE_HELMET, ModItems.CAPTAINS_HELM);
		after(CreativeModeTabs.FUNCTIONAL_BLOCKS, Items.WARPED_HANGING_SIGN, ModItems.GRAVESTONE);
		after(CreativeModeTabs.NATURAL_BLOCKS, Items.BUDDING_AMETHYST, ModItems.BUDDING_SLIME);
	}
}
