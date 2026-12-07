// dte:B15
package io.github.bubba8587.bubbas_wanderings.compat;

import io.github.bubba8587.bubbas_reworked_mobs.api.TraderPostArrivals;
import io.github.bubba8587.bubbas_wanderings.wanderer.Wanderers;

/** Reworked Mobs tie-in: its trader posts draw from the Wanderers pool. Loaded only when that mod is. */
public final class ReworkedMobsTraderPosts {
	private ReworkedMobsTraderPosts() {
	}

	public static void register() {
		TraderPostArrivals.CHOOSE_TYPE.register((level, random) -> Wanderers.pickType(random));
	}
}
