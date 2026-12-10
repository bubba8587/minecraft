// dte:B15
package io.github.bubba8587.bubbas_wanderings.wanderer;

import io.github.bubba8587.bubbas_reworked_mobs.api.TraderPostArrivals;
import io.github.bubba8587.bubbas_reworked_mobs.traderpost.TraderPosts;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.jspecify.annotations.Nullable;

/** The animals a visitor brings instead of trader llamas, and how they leave (specs/wanderings/visitors.md). */
public final class WandererCompanions {
	/** A companion's ticks left before it leaves on its own (a trader llama's 47,999). */
	public static final int STAY_TICKS = 47999;
	public static final AttachmentType<Integer> STAY = ModAttachments.COMPANION_STAY;

	private WandererCompanions() {
	}

	public static void initialize() {
		TraderPostArrivals.COMPANION.register(WandererCompanions::spawn);
	}

	/** The {@code index}th animal this wanderer brings, or null for vanilla's trader llamas. */
	public static @Nullable EntityType<? extends Mob> type(WanderingTrader trader, int index) {
		if (trader instanceof WanderingExplorer) {
			return EntityTypes.MULE;
		}
		if (trader instanceof WanderingDrover) {
			return index % 2 == 0 ? EntityTypes.GOAT : EntityTypes.FROG;
		}
		return null;
	}

	/** Spawns this wanderer's {@code index}th animal at {@code at}, on its lead; null when it brings trader llamas. */
	public static @Nullable Mob spawn(ServerLevel level, WanderingTrader trader, BlockPos at, int index) {
		EntityType<? extends Mob> type = type(trader, index);
		if (type == null) {
			return null;
		}
		Mob animal = type.spawn(level, at, EntitySpawnReason.EVENT);
		if (animal == null) {
			return null;
		}
		if (animal instanceof AbstractChestedHorse chested) {
			chested.setChest(true);
		}
		animal.setAttached(STAY, STAY_TICKS);
		animal.setLeashedTo(trader, true);
		return animal;
	}

	/** Once a tick: a companion keeps pace with its wanderer's stay, counts down on its own, or stays for good once a player has it. */
	public static void tick(Mob animal) {
		Integer stay = animal.getAttached(STAY);
		if (stay == null || animal.level().isClientSide()) {
			return;
		}
		Entity holder = animal.getLeashHolder();
		int left;
		if (holder instanceof WanderingTrader trader) {
			left = trader.getDespawnDelay() > 0 ? trader.getDespawnDelay() - 1 : stay - 1;
		} else if (holder != null && !animal.entityTags().contains(TraderPosts.TETHER_TAG)) {
			animal.removeAttached(STAY);
			return;
		} else {
			left = stay - 1;
		}
		if (left <= 0) {
			animal.dropLeash();
			animal.discard();
		} else {
			animal.setAttached(STAY, left);
		}
	}
}
