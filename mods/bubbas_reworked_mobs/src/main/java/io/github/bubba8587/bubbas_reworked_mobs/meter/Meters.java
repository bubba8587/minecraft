// dte:C1,B19
package io.github.bubba8587.bubbas_reworked_mobs.meter;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModGameRules;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/** Visible meters behind the {@code show_meters} game rule (specs/drowned/README.md "Meter look"). */
public final class Meters {
	/** A drowned's grip on its victim (blue). */
	public static final byte GRIP = 0;
	/** A creeper's startle meter (red). */
	public static final byte STARTLE = 1;

	/** An entity's shown meter, (kind << 8 | value 1-100); absent when none shows. Synced to everyone tracking it, also players who start tracking later. */
	public static final AttachmentType<Integer> METER = AttachmentRegistry.create(BubbasReworkedMobs.id("meter"),
			b -> b.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

	private Meters() {
	}

	public static void initialize() {
		// class load registers METER
	}

	/** The shown value (1-100) of a packed meter, or 0. */
	public static int value(int packed) {
		return packed & 0xFF;
	}

	/** The kind of a packed meter. */
	public static byte kind(int packed) {
		return (byte) (packed >> 8);
	}

	/**
	 * Shows {@code entity}'s meter if its shown value differs from {@code lastSent}; returns the new last-sent value.
	 */
	public static int sync(Entity entity, byte kind, float value, int lastSent, float full) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return lastSent;
		}
		int shown = level.getGameRules().get(ModGameRules.SHOW_METERS) ? Math.clamp(Math.round(value / full * 100.0F), 0, 100) : 0;
		if (shown == lastSent) {
			return lastSent;
		}
		if (shown <= 0) {
			entity.removeAttached(METER);
		} else {
			entity.setAttached(METER, (kind << 8) | shown);
		}
		return shown;
	}
}
