// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts;

import io.github.bubba8587.bubbas_totems_artifacts.compat.SleeperHook;
import io.github.bubba8587.bubbas_totems_artifacts.end.TotemOfTheEndItem;
import io.github.bubba8587.bubbas_totems_artifacts.growth.Growth;
import io.github.bubba8587.bubbas_totems_artifacts.keeping.Keeping;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModComponents;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModCreativeTabs;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.seeking.Seeker;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsLoot;
import io.github.bubba8587.bubbas_totems_artifacts.warding.Wards;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;

/**
 * Bubba's Totems & Artifacts (specs/totems-artifacts/README.md): found items that do what potions and enchantments don't.
 * Each artifact has its own package. Optional links: Bubba's Reworked Mobs' sleepers (compat/SleeperHook) and Bubba's
 * Reworked Beacons' payload API (compat/WardingBeaconPayload); neither is required.
 */
public class BubbasTotemsArtifacts implements ModInitializer {
	public static final String MOD_ID = "bubbas_totems_artifacts";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.register();
		io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.initialize();
		ModComponents.initialize();
		ModBlocks.initialize();
		ModItems.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.thebeginning.UnendingParticles.initialize();
		ModCreativeTabs.initialize();
		Wards.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.warding.WardLinks.initialize();
		// Totem setup (Gathering and Fortification need none).
		Keeping.initialize();
		Growth.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.end.EndWater.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.skies.ClearSkies.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.northwind.NorthWind.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.gathering.GatheringRing.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.herding.HerdingWhistle.initialize();
		Seeker.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.seeking.SeekingMap.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.statue.UndyingStatue.initialize();
		TotemsLoot.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.relic.Relics.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.thebeginning.TheBeginning.initialize();
		io.github.bubba8587.bubbas_totems_artifacts.compat.ScuttlerRunesBridge.initialize();
		// Cairn offering and enderman kinship, through Reworked Mobs.
		SleeperHook.get().setUpEndermen(() -> new ItemStack(ModItems.TOTEM_OF_THE_BEGINNING), TotemOfTheEndItem::held);
		// Haunted camps after Finality, through Reworked Mobs.
		SleeperHook.get().setUpHauntedCamps(server -> io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningState.get(server).isFinalityUnlocked());
		SleeperHook.get().onHauntedCampCleared((level, area) ->
				io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.awardIn(level, area, "haunted_camp_cleared"));
	}
}
