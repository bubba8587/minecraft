// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.registry;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.api.Ghostly;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampHaunting;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperPillar;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.WatcherSpawning;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.look.CreeperSkins;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnGifts;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnSites;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnTrades;
import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorMobs;
import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorSites;
import io.github.bubba8587.bubbas_reworked_mobs.factory.Fabricators;
import io.github.bubba8587.bubbas_reworked_mobs.grave.Wisps;
import io.github.bubba8587.bubbas_reworked_mobs.meter.Meters;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.Soulfire;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderLairs;
import io.github.bubba8587.bubbas_reworked_mobs.traderpost.TraderPostVisits;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTerritories;

import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/**
 * Every data attachment of the mod, registered at startup so saved worlds read them back
 * (docs/knowledge/systems/persistence.md).
 */
public final class ModAttachments {
	public static final List<AttachmentType<?>> ALL = List.of(
			CampSites.SAVED,
			CreeperPillar.CARRIED,
			WatcherSpawning.WATCHER_FOR,
			CreeperSkins.SKIN,
			CairnGifts.GIFTS,
			CairnSites.SAVED_SITES,
			CairnTrades.TRADES,
			CairnTrades.STARES,
			FabricatorMobs.DEACTIVATED,
			FabricatorSites.SAVED,
			FabricatorSites.STATES,
			Fabricators.WARDEN,
			Fabricators.WARDEN_HOME,
			Wisps.FOUND,
			Meters.METER,
			Soulfire.SOUL_BURNING,
			Ghostly.GHOSTLY,
			CampHaunting.HAUNTED,
			SpiderLairs.SAVED,
			TraderPostVisits.SAVED,
			SpiderTerritories.SAVED);

	private ModAttachments() {
	}

	public static void initialize() {
	}
}
