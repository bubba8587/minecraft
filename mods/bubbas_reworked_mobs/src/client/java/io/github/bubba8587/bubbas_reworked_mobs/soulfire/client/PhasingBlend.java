// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.soulfire.client;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulfireTuning;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.phasing.Phasing;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** How blind Phasing makes its holder right now (0 to 1): fades scaled to how long this Phasing lasts. */
public final class PhasingBlend {
	private static final Map<LivingEntity, Span> SPANS = new WeakHashMap<>();

	private PhasingBlend() {
	}

	/** One stretch of Phasing: the effect instance, its full length, and whether it carried on from an earlier one. */
	private static final class Span {
		MobEffectInstance instance;
		int total;
		int lastRemaining;
		boolean carriedOn;
	}

	/** Span end: once a client tick, drops the spans of holders whose Phasing is gone. */
	public static void initialize() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> SPANS.keySet().removeIf(e -> e.isRemoved() || !e.hasEffect(Phasing.PHASING)));
	}

	public static float factor(LivingEntity entity, MobEffectInstance phasing, float partialTicks) {
		if (phasing.isInfiniteDuration()) {
			return 1.0F;
		}
		int remaining = phasing.getDuration();
		if (remaining <= 0) {
			return 0.0F;
		}
		Span span = SPANS.get(entity);
		if (span == null) {
			span = new Span();
			span.total = remaining;
			SPANS.put(entity, span);
		} else if (phasing != span.instance || remaining > span.lastRemaining) {
			span.carriedOn = span.lastRemaining > 1;
			span.total = remaining;
		}
		span.instance = phasing;
		span.lastRemaining = remaining;
		return SoulfireTuning.phasingBlindness(span.total, span.total - remaining + partialTicks, span.carriedOn);
	}
}
