// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.jspecify.annotations.Nullable;

/** Public hook: which kind of wandering trader arrives at a trader post (specs/monster-camps/trader-posts.md). */
public final class TraderPostArrivals {
	/** The first listener that names a type wins; with none, the vanilla Wandering Trader comes. */
	public static final Event<ChooseType> CHOOSE_TYPE = EventFactory.createArrayBacked(ChooseType.class, listeners -> (level, random) -> {
		for (ChooseType listener : listeners) {
			EntityType<? extends WanderingTrader> type = listener.choose(level, random);
			if (type != null) {
				return type;
			}
		}
		return null;
	});

	private TraderPostArrivals() {
	}

	/** The type of the trader arriving now. */
	public static EntityType<? extends WanderingTrader> chooseType(ServerLevel level, RandomSource random) {
		EntityType<? extends WanderingTrader> type = CHOOSE_TYPE.invoker().choose(level, random);
		return type != null ? type : EntityTypes.WANDERING_TRADER;
	}

	@FunctionalInterface
	public interface ChooseType {
		/** A trader type, or null to leave the choice to others. */
		@Nullable EntityType<? extends WanderingTrader> choose(ServerLevel level, RandomSource random);
	}
}
