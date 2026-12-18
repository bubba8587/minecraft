// dte:C1,C6,B22
package io.github.bubba8587.bubbas_reworked_mobs.api;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampHaunting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/**
 * Public hook for haunted camps, the camps' NG+ layer (specs/monster-camps/haunted.md). Stable: add, don't change.
 * Totems & Artifacts says when camps haunt (Finality).
 */
public final class HauntedCamps {
	private HauntedCamps() {
	}

	/** Camps turn haunted once {@code reached} holds for the server (the world's Finality). */
	public static void awakenWhen(Predicate<MinecraftServer> reached) {
		CampHaunting.awakenWhen(reached);
	}

	/** Called with a cleared haunted camp's level and advancement area when its last white banner comes down. */
	public static void onCleared(BiConsumer<ServerLevel, AABB> listener) {
		CampHaunting.onCleared(listener);
	}

	/** Whether this is a haunted camp's member (server). */
	public static boolean isHaunted(Entity entity) {
		return CampHaunting.isHaunted(entity);
	}
}
