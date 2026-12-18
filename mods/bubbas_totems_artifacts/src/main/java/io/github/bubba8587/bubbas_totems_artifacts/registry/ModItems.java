// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.registry;

import java.util.function.Function;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.beginning.TotemOfTheBeginningItem;
import io.github.bubba8587.bubbas_totems_artifacts.end.TotemOfTheEndItem;
import io.github.bubba8587.bubbas_totems_artifacts.gathering.TotemOfGatheringItem;
import io.github.bubba8587.bubbas_totems_artifacts.growth.TotemOfGrowthItem;
import io.github.bubba8587.bubbas_totems_artifacts.seeking.TotemOfSeekingItem;
import io.github.bubba8587.bubbas_totems_artifacts.warding.TotemOfWardingItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class ModItems {
	/** Where both items lived before this mod existed (Bubba's Reworked Mobs 0.1). */
	public static final String OLD_NAMESPACE = "bubbas_reworked_mobs";

	/** Grave Talisman (talisman/GraveTalisman): glows near undead; the glow is client-side only. */
	public static final Item GRAVE_TALISMAN = register("grave_talisman", Item::new, new Item.Properties().stacksTo(1));

	/** Totem of Warding (warding/TotemOfWardingItem): an artifact, found only; pulses while held, wards a Reworked Beacons beacon. */
	public static final Item TOTEM_OF_WARDING = register("totem_of_warding",
			TotemOfWardingItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

	// Keeping, Gathering, Fortification, Growth and Seeking: found only, uncommon, one per stack.

	/** Totem of Keeping (keeping/Keeping): carried, used up on death to keep everything. */
	public static final Item TOTEM_OF_KEEPING = registerNew("totem_of_keeping", io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem::new, totem());

	/** Totem of Gathering (gathering/Gathering): held, pulls dropped items; in a beacon, a ring round it. */
	public static final Item TOTEM_OF_GATHERING = registerNew("totem_of_gathering", TotemOfGatheringItem::new, totem());

	/** Totem of Fortification (fortification/Fortification): held or in a beacon, explosions break no blocks. */
	public static final Item TOTEM_OF_FORTIFICATION = registerNew("totem_of_fortification", io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem::new, totem());

	/** Totem of Growth, working name (growth/Growth): held or in a beacon, plants grow faster. */
	public static final Item TOTEM_OF_GROWTH = registerNew("totem_of_growth", TotemOfGrowthItem::new, totem());

	/** Totem of Seeking (seeking/TotemOfSeekingItem): points to the nearest structure of a chosen type. */
	public static final Item TOTEM_OF_SEEKING = registerNew("totem_of_seeking", TotemOfSeekingItem::new, totem());

	// The Totems of the Beginning and the End.

	/** Totem of the Beginning (beginning/TotemOfTheBeginningItem): reusable with a cooldown, the ground round you goes back to how it generated. */
	public static final Item TOTEM_OF_THE_BEGINNING = registerNew("totem_of_the_beginning", TotemOfTheBeginningItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

	/** Totem of the End (end/TotemOfTheEndItem): held, endermen treat you as kin; used, teleports you where you aim. */
	public static final Item TOTEM_OF_THE_END = registerNew("totem_of_the_end", TotemOfTheEndItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

	// Herding and Clear Skies.

	/** Totem of Herding (herding/Herding): held, livestock follow you; in a beacon or as a statue, a pasture. */
	public static final Item TOTEM_OF_HERDING = registerNew("totem_of_herding", io.github.bubba8587.bubbas_totems_artifacts.herding.TotemOfHerdingItem::new, totem());

	/** Totem of Clear Skies (skies/ClearSkies): used, ends a storm and the holder is struck; as a statue, the statue is struck; in a beacon, a chance to end storms. */
	public static final Item TOTEM_OF_CLEAR_SKIES = registerNew("totem_of_clear_skies", io.github.bubba8587.bubbas_totems_artifacts.skies.TotemOfClearSkiesItem::new, totem());

	/** Totem of the North Wind (northwind/NorthWind): used while gliding, a rocket boost; in a beacon or as a statue, gliders get it. */
	public static final Item TOTEM_OF_NORTH_WIND = registerNew("totem_of_north_wind", io.github.bubba8587.bubbas_totems_artifacts.northwind.TotemOfNorthWindItem::new, totem());

	/** Damage a dropped Totem of Unending shrugs off: fire and lava, explosions, cactus, lightning (data tag). */
	public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> UNENDING_RESISTS = net.minecraft.tags.TagKey.create(
			Registries.DAMAGE_TYPE, BubbasTotemsArtifacts.id("totem_of_unending_resists"));

	/** Totem of Unending (thebeginning/TotemOfUnendingItem): capstone reward on Finality Island. */
	public static final Item TOTEM_OF_UNENDING = registerNew("totem_of_unending",
			io.github.bubba8587.bubbas_totems_artifacts.thebeginning.TotemOfUnendingItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).delayedComponent(net.minecraft.core.component.DataComponents.DAMAGE_RESISTANT,
					context -> new net.minecraft.world.item.component.DamageResistant(context.getOrThrow(UNENDING_RESISTS))));

	/** Totem of Sifting (statue/StatueTotemItem): decorative only, dormant until the Sift; creative and commands only. */
	public static final Item TOTEM_OF_SIFTING = registerNew("totem_of_sifting", io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

	/** Chisel (chisel/ChiselItem): used on a block face, carves a rune there; again, the next rune. */
	public static final Item CHISEL = registerNew("chisel", io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselItem::new,
			new Item.Properties().stacksTo(1));

	/** Echo Sword (thebeginning/EchoSwordItem): a diamond sword smithed with an echo shard; a player's hits echo. What Echoes hold. */
	public static final Item ECHO_SWORD = registerNew("echo_sword", io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSwordItem::new,
			new Item.Properties().sword(net.minecraft.world.item.ToolMaterial.DIAMOND, 3.0F, -2.4F)
					.repairable(net.minecraft.world.item.Items.ECHO_SHARD).rarity(Rarity.UNCOMMON));

	/** Echo Upgrade smithing template (thebeginning/EchoUpgradeTemplate): diamond gear plus an echo shard; the Finality Echo drops it. */
	public static final Item ECHO_UPGRADE_SMITHING_TEMPLATE = registerNew("echo_upgrade_smithing_template",
			io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoUpgradeTemplate::create, new Item.Properties().rarity(Rarity.UNCOMMON));

	// Echo Armour (thebeginning/EchoArmor): diamond armour smithed with echo shard; echoes hits back and pushes the wearer clear.

	public static final Item ECHO_HELMET = registerNew("echo_helmet", Item::new, echoArmor(net.minecraft.world.item.equipment.ArmorType.HELMET));
	public static final Item ECHO_CHESTPLATE = registerNew("echo_chestplate", Item::new, echoArmor(net.minecraft.world.item.equipment.ArmorType.CHESTPLATE));
	public static final Item ECHO_LEGGINGS = registerNew("echo_leggings", Item::new, echoArmor(net.minecraft.world.item.equipment.ArmorType.LEGGINGS));
	public static final Item ECHO_BOOTS = registerNew("echo_boots", Item::new, echoArmor(net.minecraft.world.item.equipment.ArmorType.BOOTS));

	private ModItems() {
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BubbasTotemsArtifacts.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
		// Saved worlds: stacks saved under the old Reworked Mobs id load as this item (Fabric's registry alias: a
		// lookup of an id that isn't registered falls back to its alias).
		BuiltInRegistries.ITEM.addAlias(Identifier.fromNamespaceAndPath(OLD_NAMESPACE, name), key.identifier());
		return item;
	}

	private static Item.Properties echoArmor(net.minecraft.world.item.equipment.ArmorType type) {
		return new Item.Properties().humanoidArmor(io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoArmor.MATERIAL, type).rarity(Rarity.UNCOMMON);
	}

	private static Item.Properties totem() {
		return new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON);
	}

	private static Item registerNew(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BubbasTotemsArtifacts.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void initialize() {
	}
}
