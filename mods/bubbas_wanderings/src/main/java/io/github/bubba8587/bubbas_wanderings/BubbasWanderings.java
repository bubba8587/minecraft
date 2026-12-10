package io.github.bubba8587.bubbas_wanderings;

import io.github.bubba8587.bubbas_wanderings.advancement.EventTrigger;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.registry.ModBlocks;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import io.github.bubba8587.bubbas_wanderings.site.RuneLink;
import io.github.bubba8587.bubbas_wanderings.site.SiteFeatures;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import io.github.bubba8587.bubbas_wanderings.wanderer.Wanderers;
import io.github.bubba8587.bubbas_wanderings.structure.GlideRings;
import io.github.bubba8587.bubbas_wanderings.structure.ModStructures;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BubbasWanderings implements ModInitializer {
	public static final String MOD_ID = "bubbas_wanderings";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModAttachments.initialize();
		ModBlocks.initialize();
		ModItems.initialize();
		EventTrigger.register();
		SiteFeatures.initialize();
		Wanderers.initialize();
		io.github.bubba8587.bubbas_wanderings.wanderer.WandererCompanions.initialize();
		ModStructures.initialize();
		io.github.bubba8587.bubbas_wanderings.structure.Landmarks.initialize();
		ServerTickEvents.END_LEVEL_TICK.register(Sites::playTune);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Sites.dropTune());
		RuneLink.initialize();
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> GlideRings.forget(handler.player));
	}
}
