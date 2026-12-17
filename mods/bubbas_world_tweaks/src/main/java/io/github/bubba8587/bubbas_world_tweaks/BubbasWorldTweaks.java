// dte:C8
package io.github.bubba8587.bubbas_world_tweaks;

import io.github.bubba8587.bubbas_world_tweaks.fortress.DeepseaFortresses;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.Glimmers;
import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerNetwork;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerCooking;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolems;
import io.github.bubba8587.bubbas_world_tweaks.lava.LavaGeysers;
import io.github.bubba8587.bubbas_world_tweaks.lava.ModParticles;
import io.github.bubba8587.bubbas_world_tweaks.parasitic.Parasitic;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherLead;
import io.github.bubba8587.bubbas_world_tweaks.rope.RopeSwingPhysics;
import io.github.bubba8587.bubbas_world_tweaks.rope.Ropes;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Bubba's World Tweaks. */
public class BubbasWorldTweaks implements ModInitializer {
	public static final String MOD_ID = "bubbas_world_tweaks";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.register();
		io.github.bubba8587.bubbas_world_tweaks.advancement.OwnTrident.initialize();
		ModParticles.initialize();
		LavaGeysers.initialize();
		SoulfireLava.initialize();
		io.github.bubba8587.bubbas_world_tweaks.fishing.LavaFish.initialize();
		io.github.bubba8587.bubbas_world_tweaks.fishing.LavaFishingLoot.initialize();
		Parasitic.initialize();
		DeepseaFortresses.initialize();
		AmethystGolems.initialize();
		ScuttlerGolems.initialize();
		StokerGolems.initialize();
		TetherGolems.initialize();
		Ropes.initialize();
		Glimmers.initialize();
		io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook.initialize();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			StokerCooking.clearCache();
			ScuttlerNetwork.clearTransient();
			RopeSwingPhysics.clearAll();
			TetherLead.clearAll();
			io.github.bubba8587.bubbas_world_tweaks.lava.GeyserRides.clearAll();
		});
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			StokerCooking.clearCache();
			if (success) {
				io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook.syncAll(server);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			RopeSwingPhysics.unregisterSwing(handler.player);
			TetherLead.unregister(handler.player);
			io.github.bubba8587.bubbas_world_tweaks.lava.GeyserRides.clearPlayer(handler.player.getUUID());
		});
	}
}
