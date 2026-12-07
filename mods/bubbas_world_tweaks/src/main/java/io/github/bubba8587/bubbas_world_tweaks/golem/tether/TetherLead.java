// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.tether;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.rope.RopeSwingPhysics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** A player carried on a reeling Tether Golem's lead hangs and swings under it as on a rope. */
public final class TetherLead {
	private static final Map<Integer, Integer> SERVER_GOLEM = new ConcurrentHashMap<>();
	private static final Map<Integer, Integer> CLIENT_GOLEM = new ConcurrentHashMap<>();

	private TetherLead() {
	}

	private static Map<Integer, Integer> map(Player player) {
		return player.level().isClientSide() ? CLIENT_GOLEM : SERVER_GOLEM;
	}

	/** Called by each golem every tick on both sides: notes the player it is carrying. */
	static void note(TetherGolem golem) {
		if (golem.isReeling() && golem.getLeashHolder() instanceof Player player) {
			map(player).put(player.getId(), golem.getId());
		}
	}

	public static void unregister(Player player) {
		map(player).remove(player.getId());
	}

	public static void clearClient() {
		CLIENT_GOLEM.clear();
	}

	public static void clearAll() {
		SERVER_GOLEM.clear();
		CLIENT_GOLEM.clear();
	}

	/** The reeling golem carrying this player on its lead, or null. */
	public static @Nullable TetherGolem carrier(Player player) {
		Map<Integer, Integer> active = map(player);
		Integer id = active.get(player.getId());
		if (id == null) {
			return null;
		}
		Entity entity = player.level().getEntity(id);
		if (!(entity instanceof TetherGolem golem) || !golem.isAlive() || !golem.isReeling() || golem.getLeashHolder() != player) {
			if (!player.level().isClientSide() || entity != null) {
				active.remove(player.getId(), id);
			}
			return null;
		}
		return golem;
	}

	/** Called for each player every tick on both sides. */
	public static void tick(Player player) {
		TetherGolem golem = carrier(player);
		if (golem == null) {
			return;
		}
		if (player.getAbilities().flying || player.isSpectator() || player.isPassenger() || player.isSleeping() || RopeSwingPhysics.holdsRope(player)) {
			return;
		}
		RopeSwingPhysics.hangFrom(player, golem.centerPos(), WorldTweaksTuning.TETHER_PLAYER_SLACK);
	}
}
