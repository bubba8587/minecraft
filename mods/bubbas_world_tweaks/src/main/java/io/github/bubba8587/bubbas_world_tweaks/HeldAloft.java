// dte:C8
package io.github.bubba8587.bubbas_world_tweaks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Players our ropes, leads and geysers hold up: spared vanilla's floating kick through its own reset, as a teleport is. */
public final class HeldAloft {
	private HeldAloft() {
	}

	/** Called each server tick a player is held up; restarts vanilla's count toward "Flying is not enabled on this server". */
	public static void note(Player player) {
		if (player instanceof ServerPlayer sp && sp.connection != null) {
			sp.connection.resetFlyingTicks();
		}
	}
}
