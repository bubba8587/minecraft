// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.lava;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

/** Geyser ride advancements: a lift, a long climb, a lift wearing a glider. */
public final class GeyserRides {
	private static final Identifier GLIDER = Identifier.fromNamespaceAndPath("bubbas_extra_recipes", "glider");
	private static final Map<UUID, Double> RIDE_START = new HashMap<>();

	private GeyserRides() {
	}

	static void lifted(ServerPlayer player) {
		EventTrigger.award(player, "geyser_lift");
		if (BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.CHEST).getItem()).equals(GLIDER)) {
			EventTrigger.award(player, "geyser_glider_lift");
		}
		double start = RIDE_START.computeIfAbsent(player.getUUID(), u -> player.getY());
		if (player.getY() - start >= WorldTweaksTuning.GEYSER_CLIMB_ADVANCEMENT) {
			EventTrigger.award(player, "geyser_climb");
		}
	}

	static void land(ServerPlayer player) {
		RIDE_START.remove(player.getUUID());
	}

	public static void clearPlayer(UUID player) {
		RIDE_START.remove(player);
	}

	public static void clearAll() {
		RIDE_START.clear();
	}
}
