// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.gathering;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** The Totem of Gathering in a beacon or as a statue: the ring. */
public final class GatheringRing {
	private static final String RING_MEMBER_TAG = "bta.ring_member";

	private static final class Ring {
		final BlockPos beacon;
		AABB area;
		double radius = TotemsTuning.RING_RADIUS;
		double height = TotemsTuning.RING_HEIGHT;
		long expiresAt;
		final List<Entity> members = new ArrayList<>();

		Ring(BlockPos beacon) {
			this.beacon = beacon;
		}

		Vec3 centre() {
			return new Vec3(beacon.getX() + 0.5, beacon.getY() + height, beacon.getZ() + 0.5);
		}
	}

	private static final Map<ServerLevel, Map<BlockPos, Ring>> RINGS = new WeakHashMap<>();

	private GatheringRing() {
	}

	public static void initialize() {
		ServerTickEvents.END_LEVEL_TICK.register(GatheringRing::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (Map<BlockPos, Ring> map : RINGS.values()) {
				for (Ring ring : map.values()) {
					release(ring);
				}
			}
			RINGS.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RINGS.clear());
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.removeTag(RING_MEMBER_TAG)) {
				restore(entity);
			}
		});
	}

	/** Start or refresh the ring round a beacon. */
	public static void put(ServerLevel level, BlockPos beacon, AABB area, int lifetimeTicks) {
		put(level, beacon, area, lifetimeTicks, TotemsTuning.RING_RADIUS, TotemsTuning.RING_HEIGHT);
	}

	/** Start or refresh a ring of the given radius and height round pos (a beacon or a gathering statue). */
	public static void put(ServerLevel level, BlockPos beacon, AABB area, int lifetimeTicks, double radius, double height) {
		Ring ring = RINGS.computeIfAbsent(level, l -> new HashMap<>()).computeIfAbsent(beacon.immutable(), Ring::new);
		ring.area = area;
		boolean resized = ring.radius != radius || ring.height != height;
		ring.radius = radius;
		ring.height = height;
		if (resized) {
			assignSlots(ring);
		}
		ring.expiresAt = level.getGameTime() + lifetimeTicks;
	}

	/** Beacon or statue removed: release its ring immediately. */
	public static void remove(ServerLevel level, BlockPos beacon) {
		Map<BlockPos, Ring> rings = RINGS.get(level);
		if (rings != null) {
			Ring ring = rings.remove(beacon);
			if (ring != null) {
				release(ring);
			}
		}
	}

	/** Entities in a beacon's ring. */
	public static List<Entity> members(ServerLevel level, BlockPos beacon) {
		Map<BlockPos, Ring> rings = RINGS.get(level);
		Ring ring = rings == null ? null : rings.get(beacon);
		return ring == null ? List.of() : List.copyOf(ring.members);
	}

	private static void tick(ServerLevel level) {
		Map<BlockPos, Ring> rings = RINGS.get(level);
		if (rings == null || rings.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		Set<Entity> taken = null;
		for (Iterator<Ring> it = rings.values().iterator(); it.hasNext(); ) {
			Ring ring = it.next();
			if (ring.expiresAt < now) {
				release(ring);
				it.remove();
				continue;
			}
			if (ring.members.removeIf(e -> !e.isAlive())) {
				assignSlots(ring);
			}
			if ((now + ring.beacon.hashCode()) % TotemsTuning.RING_COLLECT_TICKS == 0 && ring.members.size() < TotemsTuning.RING_MAX_MEMBERS) {
				if (taken == null) {
					taken = new HashSet<>();
					for (Ring r : rings.values()) {
						taken.addAll(r.members);
					}
				}
				collect(level, ring, taken);
			}
			steer(level, ring, now);
		}
	}

	private static void collect(ServerLevel level, Ring ring, Set<Entity> taken) {
		int before = ring.members.size();
		for (Entity e : level.getEntities((Entity) null, ring.area, e -> !taken.contains(e)
				&& (e instanceof ItemEntity item && Gathering.pullable(item, null) || e instanceof ExperienceOrb && EntitySelector.ENTITY_STILL_ALIVE.test(e)))) {
			if (ring.members.size() >= TotemsTuning.RING_MAX_MEMBERS) {
				break;
			}
			ring.members.add(e);
			taken.add(e);
			e.addTag(RING_MEMBER_TAG);
			e.setNoGravity(true);
			if (e instanceof ItemEntity item) {
				item.setUnlimitedLifetime();
				io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.awardIn(level, ring.area, "gathering_ring_active");
			}
		}
		if (ring.members.size() != before) {
			assignSlots(ring);
		}
	}

	/** Gives every member its slot; GatherMotion flies it there on both sides. */
	private static void assignSlots(Ring ring) {
		int count = ring.members.size();
		Vec3 centre = ring.centre();
		for (int i = 0; i < count; i++) {
			Entity e = ring.members.get(i);
			GatherMotion.RingSlot slot = new GatherMotion.RingSlot(centre, ring.radius, i, count);
			if (!slot.equals(e.getAttached(ModAttachments.RING_SLOT))) {
				e.setAttached(ModAttachments.RING_SLOT, slot);
			}
		}
	}

	private static void steer(ServerLevel level, Ring ring, long now) {
		boolean left = false;
		for (Iterator<Entity> it = ring.members.iterator(); it.hasNext(); ) {
			Entity e = it.next();
			if (e instanceof ExperienceOrb && level.getNearestPlayer(e.getX(), e.getY(), e.getZ(), TotemsTuning.RING_XP_RELEASE_DISTANCE, EntitySelector.NO_SPECTATORS) instanceof Player) {
				e.removeTag(RING_MEMBER_TAG);
				e.removeAttached(ModAttachments.RING_SLOT);
				e.setNoGravity(false);
				it.remove();
				left = true;
				continue;
			}
			GatherMotion.RingSlot slot = e.getAttached(ModAttachments.RING_SLOT);
			if (slot != null && now % 4 == 0 && e.position().distanceToSqr(GatherMotion.slot(slot, now)) > 4.0) {
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY() + 0.15, e.getZ(), 1, 0.05, 0.05, 0.05, 0.0);
			}
		}
		if (left) {
			assignSlots(ring);
		}
		if (now % 20 == 0 && !ring.members.isEmpty()) {
			Vec3 centre = ring.centre();
			level.sendParticles(ParticleTypes.ENCHANT, centre.x, centre.y, centre.z, 3, ring.radius, 0.1, ring.radius, 0.0);
		}
	}

	private static void restore(Entity e) {
		e.removeAttached(ModAttachments.RING_SLOT);
		e.setNoGravity(false);
		if (e instanceof ItemEntity item) {
			item.setExtendedLifetime();
		}
	}

	private static void release(Ring ring) {
		for (Entity e : ring.members) {
			e.removeTag(RING_MEMBER_TAG);
			if (e.isAlive()) {
				restore(e);
			}
		}
		ring.members.clear();
	}
}
