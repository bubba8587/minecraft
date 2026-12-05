// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.soulfire.client;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulfireTuning;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** How blind Phasing makes its holder right now (0 to 1): fades scaled to how long this Phasing lasts. */
public final class PhasingBlend {
	private static final Map<LivingEntity, Span> SPANS = new WeakHashMap<>();

	private PhasingBlend() {
	}

	/** One stretch of Phasing: its full length, and whether it carried on from an earlier one. */
	private static final class Span {
		int total;
		int lastRemaining;
		boolean carriedOn;
	}

	public static float factor(LivingEntity entity, MobEffectInstance phasing, float partialTicks) {
		if (phasing.isInfiniteDuration()) {
			return 1.0F;
		}
		int remaining = phasing.getDuration();
		Span span = SPANS.computeIfAbsent(entity, e -> new Span());
		if (remaining > span.lastRemaining) {
			span.carriedOn = span.lastRemaining > 1;
			span.total = remaining;
		}
		span.lastRemaining = remaining;
		return SoulfireTuning.phasingBlindness(span.total, span.total - remaining + partialTicks, span.carriedOn);
	}
}
