// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.tether;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.rope.RopeSwingPhysics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** A player carried on a reeling Tether Golem's lead hangs and swings under it as on a rope. */
public final class TetherLead {
	private static final Map<Integer, Integer> GOLEM_BY_PLAYER = new ConcurrentHashMap<>();

	private TetherLead() {
	}

	/** Called by each golem every tick on both sides: notes the player it is carrying. */
	static void note(TetherGolem golem) {
		if (golem.isReeling() && golem.getLeashHolder() instanceof Player player) {
			GOLEM_BY_PLAYER.put(player.getId(), golem.getId());
		}
	}

	public static void clearAll() {
		GOLEM_BY_PLAYER.clear();
	}

	/** Called for each player every tick on both sides. */
	public static void tick(Player player) {
		Integer id = GOLEM_BY_PLAYER.get(player.getId());
		if (id == null) {
			return;
		}
		Entity entity = player.level().getEntity(id);
		if (!(entity instanceof TetherGolem golem) || !golem.isAlive() || !golem.isReeling() || golem.getLeashHolder() != player) {
			if (!player.level().isClientSide() || entity != null) {
				GOLEM_BY_PLAYER.remove(player.getId(), id);
			}
			return;
		}
		if (player.getAbilities().flying || player.isSpectator()) {
			return;
		}
		RopeSwingPhysics.hangFrom(player, golem.centerPos(), WorldTweaksTuning.TETHER_PLAYER_SLACK);
	}
}
