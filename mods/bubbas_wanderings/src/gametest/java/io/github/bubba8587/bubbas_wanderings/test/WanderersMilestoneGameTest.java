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

/**
 * Milestone: the Wandering Visitors' Wanderite trades, and Reworked Mobs' trader posts drawing from the Wanderers pool
 * through its TraderPostArrivals hook.
 */
public class WanderersMilestoneGameTest {
	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void wanderersShowTheirWanderiteTrades(GameTestHelper helper) {
		new TradesGameTest().wanderersShowTheirWanderiteTrades(helper);
	}

	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 20)
	public void traderPostsDrawFromTheWanderersPool(GameTestHelper helper) {
		Set<EntityType<?>> seen = WithMobs.draw(helper, 200);
		helper.assertTrue(seen.contains(EntityTypes.WANDERING_TRADER) && seen.contains(Wanderers.WANDERING_EXPLORER)
				&& seen.contains(Wanderers.WANDERING_APOTHECARY) && seen.contains(Wanderers.WANDERING_DROVER), "trader posts drew only " + seen);
		helper.succeed();
	}

	/**
	 * Each wanderer brings its own animals (through vanilla's spawn and Reworked Mobs' trader post hook): the Explorer two
	 * chested mules, the Drover a goat and a frog, the Apothecary and the vanilla trader trader llamas (none from here). They
	 * leave with their wanderer; one a player has on a lead stays.
	 */
	@GameTest(structure = SitesGameTest.FIELD, maxTicks = 60)
	public void wanderersBringTheirOwnAnimals(GameTestHelper helper) {
		net.minecraft.server.level.ServerLevel level = helper.getLevel();
		net.minecraft.core.BlockPos at = helper.absolutePos(new net.minecraft.core.BlockPos(10, 2, 10));
		java.util.List<net.minecraft.world.entity.Mob> all = new java.util.ArrayList<>();
		net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader explorer = wanderer(helper, Wanderers.WANDERING_EXPLORER, 5);
		net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader drover = wanderer(helper, Wanderers.WANDERING_DROVER, 10);
		net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader apothecary = wanderer(helper, Wanderers.WANDERING_APOTHECARY, 15);
		for (int i = 0; i < 2; i++) {
			var mule = TraderPostArrivals.companion(level, explorer, explorer.blockPosition().south(2), i);
			helper.assertTrue(mule instanceof net.minecraft.world.entity.animal.equine.Mule m && m.hasChest() && m.getLeashHolder() == explorer,
					"the Explorer's animal " + i + " is a chested mule on its lead: " + mule);
			all.add(mule);
			var animal = TraderPostArrivals.companion(level, drover, drover.blockPosition().south(2), i);
			helper.assertTrue(animal != null && animal.getType() == (i == 0 ? EntityTypes.GOAT : EntityTypes.FROG) && animal.getLeashHolder() == drover,
					"the Drover's animal " + i + " is a " + (i == 0 ? "goat" : "frog") + " on its lead: " + animal);
			all.add(animal);
			helper.assertTrue(TraderPostArrivals.companion(level, apothecary, apothecary.blockPosition().south(2), i) == null, "the Apothecary brings trader llamas");
		}
		all.forEach(m -> m.setNoAi(true)); // held still: a leaping goat or frog can snap its lead, which this doesn't test
		net.minecraft.world.entity.Mob kept = all.getFirst();
		var player = helper.makeMockServerPlayerInLevel();
		kept.setLeashedTo(player, true);
		explorer.setDespawnDelay(5);
		drover.setDespawnDelay(5);
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(explorer.isRemoved() && drover.isRemoved(), "the wanderers left when their stay was up");
			for (net.minecraft.world.entity.Mob m : all) {
				helper.assertTrue(m == kept ? !m.isRemoved() : m.isRemoved(), m == kept ? "the mule a player took stays" : "a companion leaves with its wanderer: " + m
						+ " (stay left " + m.getAttached(io.github.bubba8587.bubbas_wanderings.registry.ModAttachments.COMPANION_STAY) + ", on " + m.getLeashHolder() + ")");
			}
			kept.discard();
			apothecary.discard();
			helper.succeed();
		});
	}

	private static net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader wanderer(GameTestHelper helper,
			EntityType<? extends net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader> type, int x) {
		var trader = helper.spawn(type, new net.minecraft.core.BlockPos(x, 2, 5));
		trader.setDespawnDelay(48000);
		return trader;
	}

	/** Draws from Reworked Mobs' trader post hook. */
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
