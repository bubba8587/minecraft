// dte:C4
package io.github.bubba8587.bubbas_infused_gems.effect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.bubba8587.bubbas_infused_gems.balance.Balance;
import io.github.bubba8587.bubbas_infused_gems.gem.Gem;
import io.github.bubba8587.bubbas_infused_gems.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;

/** Gems in Bubba's Reworked Beacons. */
public final class GemBeacons {
	/** One beacon's gem on a receiver, until game time until. */
	public record Received(BlockPos beacon, Gem gem, int power, long until) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Received> STREAM_CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Received::beacon, Gem.STREAM_CODEC, Received::gem, ByteBufCodecs.VAR_INT, Received::power,
				ByteBufCodecs.VAR_LONG, Received::until, Received::new);
	}

	private GemBeacons() {
	}

	/** A beacon pulse reached this entity. */
	public static void receive(LivingEntity entity, BlockPos beacon, Gem gem, int power, long until) {
		List<Received> now = entity.getAttached(ModAttachments.BEACON_GEMS);
		List<Received> next = new ArrayList<>();
		boolean changed = true;
		if (now != null) {
			for (Received r : now) {
				if (r.beacon().equals(beacon)) {
					changed = !r.gem().equals(gem) || r.power() != power;
				} else if (r.until() > entity.level().getGameTime()) {
					next.add(r);
				}
			}
		}
		next.add(new Received(beacon.immutable(), gem, power, until));
		entity.setAttached(ModAttachments.BEACON_GEMS, List.copyOf(next));
		if (changed) {
			WornEffects.refresh(entity);
		}
	}

	/** Drops receipts that ran out; recomputes the totals when one did. */
	public static void expire(LivingEntity entity) {
		List<Received> now = entity.getAttached(ModAttachments.BEACON_GEMS);
		if (now == null || now.isEmpty()) {
			return;
		}
		long time = entity.level().getGameTime();
		boolean expired = false;
		for (int i = 0; i < now.size(); i++) {
			if (now.get(i).until() <= time) {
				expired = true;
				break;
			}
		}
		if (!expired) {
			return;
		}
		List<Received> live = new ArrayList<>(now.size());
		for (int i = 0; i < now.size(); i++) {
			Received r = now.get(i);
			if (r.until() > time) {
				live.add(r);
			}
		}
		if (live.isEmpty()) {
			entity.removeAttached(ModAttachments.BEACON_GEMS);
		} else {
			entity.setAttached(ModAttachments.BEACON_GEMS, List.copyOf(live));
		}
		WornEffects.refresh(entity);
	}

	/** The live beacon gems on this entity as totals, or NONE. */
	public static GemTotals totals(LivingEntity entity) {
		List<Received> now = entity.getAttached(ModAttachments.BEACON_GEMS);
		if (now == null || now.isEmpty()) {
			return GemTotals.NONE;
		}
		long time = entity.level().getGameTime();
		Map<String, Double> totals = new HashMap<>();
		Map<String, Double> drawbacks = new HashMap<>();
		Map<String, Integer> counts = new HashMap<>();
		Balance b = Balance.get();
		for (Received r : now) {
			if (r.until() <= time) {
				continue;
			}
			Gem g = r.gem();
			int power = Math.max(1, Math.min(r.power(), g.infusion()));
			double ratio = b.infusion(power).factor() / b.infusion(g.infusion()).factor();
			if (g.hasMain()) {
				totals.merge(g.key(), share(g.key(), g.main() * ratio), Math::max);
			}
			g.other().ifPresent(o -> totals.merge(o.key(), share(o.key(), o.strength() * ratio), Math::max));
			g.drawback().ifPresent(d -> {
				drawbacks.merge(d.key(), b.drawbackSum(List.of((double) d.strength())), Math::max);
				counts.merge(d.key(), 1, Math::max);
			});
		}
		return totals.isEmpty() && drawbacks.isEmpty() ? GemTotals.NONE : new GemTotals(Map.copyOf(totals), Map.copyOf(counts), Map.copyOf(drawbacks));
	}

	/** BEACON_SHARE of a full netherite set of a gem of quality q. */
	private static double share(String key, double q) {
		Balance b = Balance.get();
		Balance.EffectData e = b.effect(key);
		double cap = e != null && e.wornCap() > 0.0 ? e.wornCap() : b.cap;
		return b.beaconShare() * cap * q;
	}
}
