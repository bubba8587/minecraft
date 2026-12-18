// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * The Beginning's sky: the {@code finality_sky} world clock drives the {@code beginning_sky} timeline
 * (white void at 0, galaxy from {@link BeginningTuning#SKY_FADE_TICKS}).
 */
public final class BeginningSky {
	public static final ResourceKey<WorldClock> CLOCK = ResourceKey.create(Registries.WORLD_CLOCK, BubbasTotemsArtifacts.id("finality_sky"));

	private BeginningSky() {
	}

	public static void initialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> settle(server, BeginningState.get(server).isFinalityUnlocked()));
	}

	public static Holder<WorldClock> clock(MinecraftServer server) {
		return server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(CLOCK);
	}

	/** Puts the clock where the world's progress says, with no fade: white and held before Finality, galaxy after. */
	public static void settle(MinecraftServer server, boolean finality) {
		ServerClockManager clocks = server.clockManager();
		Holder<WorldClock> clock = clock(server);
		ServerClockManager.ServerClockInstance instance = clocks.getInstance(clock);
		if (!finality) {
			if (instance.totalTicks() != 0 || !instance.isPaused()) {
				clocks.setPaused(clock, true);
				clocks.setTotalTicks(clock, 0);
			}
		} else if (instance.totalTicks() < BeginningTuning.SKY_FADE_TICKS || !instance.isPaused()) {
			clocks.setPaused(clock, true);
			clocks.setTotalTicks(clock, BeginningTuning.SKY_FADE_TICKS);
		}
	}

	/** Finality reached: the white fades into the galaxy over the fade, or at once when time doesn't advance. */
	public static void reveal(MinecraftServer server) {
		ServerClockManager clocks = server.clockManager();
		Holder<WorldClock> clock = clock(server);
		if (!server.getGlobalGameRules().get(GameRules.ADVANCE_TIME)) {
			settle(server, true);
			return;
		}
		clocks.setTotalTicks(clock, 0);
		clocks.setPaused(clock, false);
	}

	/** Holds the clock once the fade has run, so it stays at the galaxy keyframe. */
	public static void tick(MinecraftServer server) {
		ServerClockManager.ServerClockInstance instance = server.clockManager().getInstance(clock(server));
		if (!instance.isPaused() && instance.totalTicks() >= BeginningTuning.SKY_FADE_TICKS) {
			settle(server, true);
		}
	}
}
