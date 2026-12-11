// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.gathering;

import static io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.PULLED_BY;
import static io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.RING_SLOT;

import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Gathering motion, run in the entity's own tick on both sides (like an XP orb's pull). */
public final class GatherMotion {
	/** A member's place in a ring. */
	public record RingSlot(Vec3 centre, double radius, int index, int count) {
		public static final StreamCodec<RegistryFriendlyByteBuf, RingSlot> STREAM_CODEC = StreamCodec.composite(
				Vec3.STREAM_CODEC, RingSlot::centre, ByteBufCodecs.DOUBLE, RingSlot::radius,
				ByteBufCodecs.VAR_INT, RingSlot::index, ByteBufCodecs.VAR_INT, RingSlot::count, RingSlot::new);
	}

	private GatherMotion() {
	}

	/** Whether holder holds a Totem of Gathering in a hand. */
	public static boolean holding(Entity holder) {
		return holder instanceof LivingEntity living && living.isAlive() && !living.isSpectator()
				&& (living.getMainHandItem().getItem() instanceof TotemOfGatheringItem
						|| living.getOffhandItem().getItem() instanceof TotemOfGatheringItem);
	}

	/** Where a ring member should be at time. */
	public static Vec3 slot(RingSlot s, long time) {
		double angle = time * (2.0 * Math.PI / TotemsTuning.RING_PERIOD_TICKS) + s.index() * (2.0 * Math.PI / Math.max(1, s.count()));
		return new Vec3(s.centre().x + Math.cos(angle) * s.radius(), s.centre().y, s.centre().z + Math.sin(angle) * s.radius());
	}

	/** Start of the entity's tick, both sides. */
	public static void steer(Entity e) {
		RingSlot ring = e.getAttached(RING_SLOT);
		if (ring != null) {
			Vec3 to = slot(ring, e.level().getGameTime()).subtract(e.position());
			double distance = to.length();
			e.setDeltaMovement(distance > TotemsTuning.RING_FLY_SPEED ? to.scale(TotemsTuning.RING_FLY_SPEED / distance) : to);
			return;
		}
		Integer id = e.getAttached(PULLED_BY);
		if (id == null) {
			return;
		}
		Level level = e.level();
		Entity holder = level.getEntity(id);
		double r = TotemsTuning.GATHER_RADIUS;
		if (holder == null || !holding(holder) || holder.distanceToSqr(e) > r * r) {
			if (!level.isClientSide()) {
				e.removeAttached(PULLED_BY);
			}
			return;
		}
		Vec3 delta = new Vec3(holder.getX() - e.getX(), holder.getY() + holder.getEyeHeight() / 2.0 - e.getY(), holder.getZ() - e.getZ());
		double distance = delta.length();
		Vec3 pull = distance > 1.0E-3 ? delta.scale(TotemsTuning.GATHER_SPEED * Math.min(1.0, distance) / distance) : Vec3.ZERO;
		e.setDeltaMovement(pull.add(0.0, e.getGravity(), 0.0));
	}
}
