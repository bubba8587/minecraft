// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.warding;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_totems_artifacts.compat.SleeperHook;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

/** The edge of a ward for everything path-blocking can't stop. */
final class WardBarrier {
	/** Outward speed added each tick to a kept-out mob inside a ward (blocks per tick). */
	static final double NUDGE = 0.06;
	/** How far outside the edge a pushed-back steered vehicle ends up. */
	static final double EDGE_MARGIN = 0.6;

	/** Where a kept-out mob near the edge last stood outside the ward, and when. */
	private record Seen(Vec3 pos, long time) {
	}

	private static final Map<Mob, Map<WardShape, Seen>> LAST_OUTSIDE = new WeakHashMap<>();

	private WardBarrier() {
	}

	/** Monsters (all treated the same) and happy ghasts are kept out of wards. */
	static boolean keptOut(Entity entity) {
		return (entity instanceof Enemy || entity.getType() == EntityTypes.HAPPY_GHAST) && !SleeperHook.get().wardIgnores(entity);
	}

	/** After a kept-out mob's own tick (it has moved). */
	static void afterMove(Mob mob, WardShape area, long now) {
		if (!mob.isAlive() || mob.isPassenger()) {
			return;
		}
		if (mob.getControllingPassenger() instanceof ServerPlayer rider) {
			pushSteered(mob, rider, area);
		} else {
			pushBack(mob, area, now);
		}
	}

	private static void pushBack(Mob mob, WardShape area, long now) {
		boolean inside = area.contains(mob.position());
		Vec3 normal = area.exitNormal(mob.position(), mob.isNoGravity());
		Map<WardShape, Seen> seenByArea = LAST_OUTSIDE.computeIfAbsent(mob, k -> new WeakHashMap<>());
		if (!inside) {
			seenByArea.put(area, new Seen(mob.position(), now));
			if (normal.lengthSqr() == 0) {
				return;
			}
		}
		Vec3 motion = mob.getDeltaMovement();
		double inward = motion.dot(normal);
		if (!inside && inward >= 0) {
			return;
		}
		if (inward < 0) {
			motion = motion.subtract(normal.scale(inward));
		}
		if (inside) {
			Seen last = seenByArea.get(area);
			if (last != null && last.time >= now - 1) {
				Vec3 at = putBack(area, mob.position(), last.pos, normal, mob.isNoGravity());
				mob.setPos(at.x, at.y, at.z);
				seenByArea.put(area, new Seen(at, now));
			} else if (!(mob instanceof PathfinderMob walker && WardFleeGoal.isTrapped(walker))) {
				motion = motion.add(normal.scale(NUDGE));
			}
		}
		mob.setDeltaMovement(motion);
		mob.needsSync = true;
	}

	/** Where a mob that crossed in since last tick is put back (specs/totems-artifacts/warding.md, the barrier). */
	static Vec3 putBack(WardShape area, Vec3 pos, Vec3 lastOutside, Vec3 normal, boolean noGravity) {
		boolean fellIn = !noGravity && area.contains(lastOutside.x, pos.y, lastOutside.z);
		if (!fellIn && !area.contains(lastOutside) && lastOutside.distanceToSqr(pos) < 16.0) {
			return lastOutside;
		}
		return pos.add(normal.scale(area.depth(pos, normal) + 0.01));
	}

	private static void pushSteered(Mob vehicle, ServerPlayer rider, WardShape area) {
		Vec3 pos = vehicle.position();
		if (!area.contains(pos)) {
			return;
		}
		Vec3 normal = area.exitNormal(pos, true);
		double depth = area.depth(pos, normal);
		Vec3 to = pos.add(normal.scale(Math.min(depth + EDGE_MARGIN, 1.0)));
		vehicle.setPos(to.x, to.y, to.z);
		Vec3 motion = vehicle.getDeltaMovement();
		double inward = motion.dot(normal);
		if (inward < 0) {
			vehicle.setDeltaMovement(motion.subtract(normal.scale(inward)));
		}
		rider.connection.send(ClientboundMoveVehiclePacket.fromEntity(vehicle));
	}
}
