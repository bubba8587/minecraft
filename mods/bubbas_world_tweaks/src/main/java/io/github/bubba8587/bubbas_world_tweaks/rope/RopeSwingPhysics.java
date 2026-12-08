// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.rope;

import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Inelastic pendulum constraint for players swinging on a Rope or Swinging Vine (zero bounce/spring). */
public final class RopeSwingPhysics {
	private static final Map<Integer, Integer> SERVER_ACTIVE = new ConcurrentHashMap<>();
	private static final Map<Integer, Integer> CLIENT_ACTIVE = new ConcurrentHashMap<>();
	/** Sideways speed vanilla keeps each tick in plain air (LivingEntity.travelInAir), which swingDrag replaces. */
	public static final double VANILLA_AIR_DRAG = 0.91;

	private RopeSwingPhysics() {
	}

	private static Map<Integer, Integer> map(Player player) {
		return player.level().isClientSide() ? CLIENT_ACTIVE : SERVER_ACTIVE;
	}

	public static void registerSwing(Player player, RopeAnchorEntity rope) {
		map(player).put(player.getId(), rope.getId());
	}

	public static void unregisterSwing(Player player) {
		map(player).remove(player.getId());
	}

	public static void clearClient() {
		CLIENT_ACTIVE.clear();
	}

	public static void clearAll() {
		SERVER_ACTIVE.clear();
		CLIENT_ACTIVE.clear();
	}

	public static @Nullable RopeAnchorEntity activeSwing(Player player) {
		Map<Integer, Integer> active = map(player);
		Integer ropeId = active.get(player.getId());
		if (ropeId == null) {
			return null;
		}
		Entity entity = player.level().getEntity(ropeId);
		if (entity instanceof RopeAnchorEntity rope && rope.isAlive()
				&& rope.mode() == RopeAnchorEntity.MODE_SWINGING && rope.holderId() == player.getId()) {
			return rope;
		}
		active.remove(player.getId(), ropeId);
		return null;
	}

	/** Whether the player is off the ground in plain air with nothing else holding them up, so the rope carries their weight. */
	public static boolean isHanging(Player player) {
		return !player.onGround() && !player.onClimbable() && !player.isInWater() && !player.isInLava() && !player.getAbilities().flying
				&& !player.isFallFlying() && !player.isPassenger() && !player.isSleeping();
	}

	/** No gliding on a rope or lead: holding one ends a glide (and {@code tryToStartFallFlying} refuses a new one). */
	public static void endGlide(Player player) {
		if (player.isFallFlying()) {
			player.stopFallFlying();
		}
	}

	/** Hanging in plain air, a swing keeps ROPE_SWING_DRAG of its sideways speed a tick instead of vanilla air's 0.91. */
	private static Vec3 swingDrag(Vec3 vel) {
		double keep = WorldTweaksTuning.ROPE_SWING_DRAG / VANILLA_AIR_DRAG;
		return new Vec3(vel.x * keep, vel.y, vel.z * keep);
	}

	/**
	 * Whether this player's own client runs its rope: a connected player, whose client is authoritative for its movement.
	 * The server then follows where that client puts the player and never pulls it; bots and test mock players (subclasses
	 * of ServerPlayer with no client behind them) are moved by the server's own pendulum.
	 */
	public static boolean clientDrives(Player player) {
		return !player.level().isClientSide() && player.getClass() == ServerPlayer.class;
	}

	/** Keeps a carried rope's end within its reach: along the ground on foot, any way in the air. False when the rope cannot reach where the player stands. */
	private static boolean holdBack(Player player, Vec3 anchor, double limit, boolean inAir) {
		double handOffset = player.getBbHeight() * 0.75;
		Vec3 toPlayer = player.position().add(0.0, handOffset, 0.0).subtract(anchor);
		double dist = toPlayer.length();
		if (dist > limit + WorldTweaksTuning.ROPE_LET_GO_DISTANCE) {
			return false;
		}
		if (clientDrives(player)) {
			// Its own client holds it back; the server only judges whether the rope still reaches
			return inAir || Math.abs(toPlayer.y) <= limit;
		}
		Vec3 vel = player.getDeltaMovement();
		if (inAir) {
			Vec3 rHat = toPlayer.normalize();
			Vec3 held = anchor.add(rHat.scale(limit));
			pull(player, new Vec3(held.x, held.y - handOffset, held.z));
			double outward = vel.dot(rHat);
			if (outward > 0.0) {
				player.setDeltaMovement(vel.subtract(rHat.scale(outward)));
			}
			return player.position().add(0.0, handOffset, 0.0).distanceTo(anchor) <= limit + WorldTweaksTuning.ROPE_LET_GO_DISTANCE;
		}
		if (Math.abs(toPlayer.y) > limit) {
			return false;
		}
		double flat = Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z);
		double reach = Math.sqrt(limit * limit - toPlayer.y * toPlayer.y);
		if (flat > reach && flat > 1.0e-4) {
			double scale = reach / flat;
			pull(player, new Vec3(anchor.x + toPlayer.x * scale, player.getY(), anchor.z + toPlayer.z * scale));
			double outward = (vel.x * toPlayer.x + vel.z * toPlayer.z) / flat;
			if (outward > 0.0) {
				player.setDeltaMovement(vel.x - toPlayer.x / flat * outward, vel.y, vel.z - toPlayer.z / flat * outward);
			}
		}
		return player.position().add(0.0, handOffset, 0.0).distanceTo(anchor) <= limit + WorldTweaksTuning.ROPE_LET_GO_DISTANCE;
	}

	/** Holds a player to within {@code length} of a point that may itself be moving: a rigid pendulum with no bounce, free to swing. */
	public static void hangFrom(Player player, Vec3 anchor, double length) {
		double handOffset = player.getBbHeight() * 0.75;
		Vec3 toPlayer = player.position().add(0.0, handOffset, 0.0).subtract(anchor);
		double dist = toPlayer.length();
		endGlide(player);
		if (dist <= length || dist < 1.0e-4) {
			return;
		}
		Vec3 rHat = toPlayer.scale(1.0 / dist);
		Vec3 held = anchor.add(rHat.scale(length));
		pull(player, new Vec3(held.x, held.y - handOffset, held.z));
		Vec3 vel = player.getDeltaMovement();
		double outward = vel.dot(rHat);
		if (outward > 0.0) {
			vel = vel.subtract(rHat.scale(outward));
		}
		if (isHanging(player)) {
			vel = swingDrag(vel);
		}
		player.setDeltaMovement(vel);
		player.resetFallDistance();
	}

	/** Whether the player is holding a rope right now (a client that has just leapt off no longer is). */
	public static boolean holdsRope(Player player) {
		RopeAnchorEntity rope = activeSwing(player);
		return rope != null && !(player.level().isClientSide() && rope.releasedLocally());
	}

	/** Moves the player toward {@code target} as far as blocks allow; false when something stopped it short. */
	private static boolean pull(Player player, Vec3 target) {
		Vec3 wanted = target.subtract(player.position());
		Vec3 allowed = Entity.collideBoundingBox(player, wanted, player.getBoundingBox(), player.level(), List.of());
		Vec3 to = player.position().add(allowed);
		player.setPos(to.x, to.y, to.z);
		return allowed.distanceToSqr(wanted) < 1.0e-6;
	}

	/** Called at the end of Player.tick on both client and server. */
	public static void tick(Player player) {
		tick(player, false);
	}

	public static void tick(Player player, boolean clientJumping) {
		RopeAnchorEntity rope = activeSwing(player);
		if (rope == null || player.level().isClientSide() && rope.releasedLocally()) {
			return;
		}
		if (player.isPassenger() || player.isSleeping()) {
			if (!player.level().isClientSide()) {
				rope.stopSwing();
			}
			return;
		}
		boolean wantJump = false;
		boolean wantShift = player.isShiftKeyDown();
		float forward = 0.0F;
		float strafe = 0.0F;
		if (player instanceof ServerPlayer sp) {
			Input in = sp.getLastClientInput();
			wantJump = in.jump();
			wantShift = in.shift();
			forward = (in.forward() ? 1.0F : 0.0F) - (in.backward() ? 1.0F : 0.0F);
			strafe = (in.left() ? 1.0F : 0.0F) - (in.right() ? 1.0F : 0.0F);
		} else {
			forward = player.zza;
			strafe = player.xxa;
			wantJump = clientJumping;
		}

		endGlide(player);
		boolean flying = player.getAbilities().flying;
		boolean hanging = isHanging(player);
		boolean letGo = wantShift && wantJump;
		if (letGo && player.level().isClientSide() && player.isLocalPlayer()) {
			if (hanging) {
				// The leaping player's own client knows its true speed: it keeps that and takes the jump's lift
				Vec3 v = player.getDeltaMovement();
				player.setDeltaMovement(v.x, Math.max(v.y, WorldTweaksTuning.ROPE_RELEASE_LIFT), v.z);
			}
			rope.releaseLocally();
			return;
		}
		if (letGo && !player.level().isClientSide()) {
			rope.stopSwing();
			return;
		}

		if (!player.level().isClientSide()) {
			// Swinging into a wall hurts as gliding into one does
			double speed = player.getKnownMovement().horizontalDistance();
			float damage = (float) ((rope.holderSpeed() - speed) * 10.0 - 3.0);
			if (hanging && player.horizontalCollision && rope.bearingWeight() && damage > 0.0F) {
				player.level().playSound(null, player.blockPosition(),
						damage > 4.0F ? SoundEvents.PLAYER_BIG_FALL : SoundEvents.PLAYER_SMALL_FALL, SoundSource.PLAYERS, 1.0F, 1.0F);
				player.hurt(player.damageSources().flyIntoWall(), damage);
			}
			rope.setHolderSpeed(speed);
		}

		Vec3 anchor = rope.anchorPoint();
		double handOffset = player.getBbHeight() * 0.75;
		Vec3 handPos = player.position().add(0.0, handOffset, 0.0);
		Vec3 toPlayer = handPos.subtract(anchor);
		double dist = toPlayer.length();
		double full = rope.heldLength();
		double minGrip = Math.min(WorldTweaksTuning.ROPE_MIN_GRIP, full);
		boolean grabbed = rope.grip() < 0.0;
		if (!grabbed && dist > full + WorldTweaksTuning.ROPE_LET_GO_DISTANCE) {
			if (!player.level().isClientSide()) {
				rope.stopSwing();
			}
			return;
		}
		boolean follow = clientDrives(player);
		if (grabbed && dist > full && !follow) {
			// Taken from just out of reach: drawn in to the rope's end at once
			holdBack(player, anchor, full, true);
			toPlayer = player.position().add(0.0, handOffset, 0.0).subtract(anchor);
			dist = toPlayer.length();
		}
		if (grabbed || !hanging) {
			rope.setGrip(Mth.clamp(dist, minGrip, full));
			if (grabbed && hanging && !follow) {
				// Grabbed short of its end, the rope takes some of the speed
				player.setDeltaMovement(player.getDeltaMovement().scale(1.0 - WorldTweaksTuning.ROPE_GRAB_DAMPING * (1.0 - rope.grip() / full)));
			}
		}
		if (!hanging) {
			// Carried, the rope only holds its end back at its length; it takes no weight
			if (dist > full && !holdBack(player, anchor, full, flying) && !player.level().isClientSide()) {
				rope.stopSwing();
			}
			return;
		}
		if (wantJump != wantShift) {
			if (wantJump) {
				rope.setGrip(Mth.clamp(Math.min(rope.grip(), dist + WorldTweaksTuning.ROPE_CLIMB_DOWN) - WorldTweaksTuning.ROPE_CLIMB_UP, minGrip, full));
			} else {
				rope.setGrip(Mth.clamp(Math.min(rope.grip(), dist) + WorldTweaksTuning.ROPE_CLIMB_DOWN, minGrip, full));
				Vec3 v = player.getDeltaMovement();
				if (v.y < -WorldTweaksTuning.ROPE_CLIMB_DOWN && !follow) {
					player.setDeltaMovement(v.x, -WorldTweaksTuning.ROPE_CLIMB_DOWN, v.z);
				}
				player.resetFallDistance();
			}
		}
		if (follow && dist > rope.grip()) {
			// The client latched its grip when the grab reached it, a round trip later and often lower: follow its hands out
			rope.setGrip(Math.min(dist, full));
		}
		double maxLen = rope.grip();
		if (dist > maxLen - WorldTweaksTuning.ROPE_TAUT_TOLERANCE) {
			rope.markTaut();
			if (player instanceof ServerPlayer swinger && swinger.getKnownMovement().horizontalDistance() > WorldTweaksTuning.ROPE_SWING_ADVANCEMENT_SPEED && rope.countSwingTick()) {
				io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.award(swinger, "rope_swung");
				if (rope.isVine() && rope.isNatural()) {
					io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.award(swinger, "vine_swung");
				}
			}
		}
		if (follow) {
			// Where the player is comes from its own client, which has already held it to the rope
			player.resetFallDistance();
			return;
		}
		if (dist > maxLen && dist > 1e-4) {
			Vec3 rHat = toPlayer.scale(1.0 / dist);
			// Clamp cleanly onto the rope radius without elastic overshoot
			Vec3 clampedHand = anchor.add(rHat.scale(maxLen));
			if (!pull(player, new Vec3(clampedHand.x, clampedHand.y - handOffset, clampedHand.z))) {
				// A block is in the way: the rope cannot haul the player through it
				double afterDist = player.position().add(0.0, handOffset, 0.0).distanceTo(anchor);
				if (afterDist > full + WorldTweaksTuning.ROPE_LET_GO_DISTANCE) {
					if (!player.level().isClientSide()) {
						rope.stopSwing();
					}
					return;
				}
				rope.setGrip(Math.min(full, afterDist));
			}

			// Project out ONLY the outward radial velocity component -> smooth inelastic pendulum arc
			Vec3 vel = player.getDeltaMovement();
			double outward = vel.dot(rHat);
			if (outward > 0.0) {
				vel = vel.subtract(rHat.scale(outward));
			}

			// Hanging, the air barely slows a swing
			if (hanging) {
				vel = swingDrag(vel);
			}

			// Pumping: a push only adds to a swing already going that way, or starts one from rest at the bottom
			if (hanging && (forward != 0.0F || strafe != 0.0F)) {
				float yawRad = player.getYRot() * Mth.DEG_TO_RAD;
				double sin = Math.sin(yawRad);
				double cos = Math.cos(yawRad);
				Vec3 wish = new Vec3(strafe * cos - forward * sin, 0.0, forward * cos + strafe * sin);
				if (wish.lengthSqr() > 1e-4) {
					wish = wish.normalize();
					Vec3 tangent = wish.subtract(rHat.scale(wish.dot(rHat)));
					if (tangent.lengthSqr() > 1e-4) {
						tangent = tangent.normalize();
						double lean = Math.sqrt(rHat.x * rHat.x + rHat.z * rHat.z);
						boolean withTheSwing = vel.dot(tangent) > WorldTweaksTuning.ROPE_PUMP_MIN_SPEED;
						boolean fromRest = lean < WorldTweaksTuning.ROPE_PUMP_START_LEAN && vel.lengthSqr() < WorldTweaksTuning.ROPE_PUMP_MIN_SPEED * WorldTweaksTuning.ROPE_PUMP_MIN_SPEED * 4.0;
						vel = vel.add(tangent.scale(withTheSwing || fromRest ? WorldTweaksTuning.ROPE_SWING_PUMP : -WorldTweaksTuning.ROPE_AIR_STEER_CANCEL));
					}
				}
			}

			player.setDeltaMovement(vel);
			player.resetFallDistance();
		}
	}
}
