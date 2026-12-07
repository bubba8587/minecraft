// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.HashSet;
import java.util.Set;

import io.github.bubba8587.bubbas_reworked_mobs.api.TraderPostArrivals;
import io.github.bubba8587.bubbas_wanderings.wanderer.Wanderers;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Milestone: the Wandering Visitors' Wanderite trades, and (with -PwithMobs) Reworked Mobs' trader posts drawing from the
 * Wanderers pool through its TraderPostArrivals hook. Without Reworked Mobs the hook test has nothing to check and passes.
 */
public class WanderersMilestoneGameTest {
	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void wanderersShowTheirWanderiteTrades(GameTestHelper helper) {
		new TradesGameTest().wanderersShowTheirWanderiteTrades(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void traderPostsDrawFromTheWanderersPool(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("bubbas_reworked_mobs")) {
			helper.succeed();
			return;
		}
		Set<EntityType<?>> seen = WithMobs.draw(helper, 200);
		helper.assertTrue(seen.contains(EntityTypes.WANDERING_TRADER) && seen.contains(Wanderers.WANDERING_EXPLORER)
				&& seen.contains(Wanderers.WANDERING_APOTHECARY) && seen.contains(Wanderers.WANDERING_DROVER), "trader posts drew only " + seen);
		helper.succeed();
	}

	/** Touches Reworked Mobs' classes; loaded only when that mod is. */
	private static final class WithMobs {
		static Set<EntityType<?>> draw(GameTestHelper helper, int times) {
			RandomSource random = RandomSource.create(42L);
			Set<EntityType<?>> seen = new HashSet<>();
			for (int i = 0; i < times; i++) {
				seen.add(TraderPostArrivals.chooseType(helper.getLevel(), random));
			}
			return seen;
		}
	}
}
