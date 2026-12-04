// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.HashSet;
import java.util.Set;

import io.github.bubba8587.bubbas_reworked_mobs.wanderer.Wanderers;
import io.github.bubba8587.bubbas_reworked_mobs.wanderer.WanderingApothecary;
import io.github.bubba8587.bubbas_reworked_mobs.wanderer.WanderingDrover;
import io.github.bubba8587.bubbas_reworked_mobs.wanderer.WanderingExplorer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;

/** Server GameTests for Wandering Explorer, Apothecary, Drover, and shared spawn pool dilution. */
public class WandererGameTest {

	@GameTest(maxTicks = 40)
	public void sharedPoolDrawsAllFourWanderingTypes(GameTestHelper helper) {
		RandomSource rng = RandomSource.create(42L);
		Set<EntityType<? extends WanderingTrader>> seen = new HashSet<>();
		int vanillaCount = 0;
		for (int i = 0; i < 200; i++) {
			EntityType<? extends WanderingTrader> picked = Wanderers.pickType(rng);
			seen.add(picked);
			if (picked == EntityTypes.WANDERING_TRADER) {
				vanillaCount++;
			}
		}
		helper.assertTrue(seen.contains(EntityTypes.WANDERING_TRADER), "pool should include vanilla Wandering Trader");
		helper.assertTrue(seen.contains(Wanderers.WANDERING_EXPLORER), "pool should include Wandering Explorer");
		helper.assertTrue(seen.contains(Wanderers.WANDERING_APOTHECARY), "pool should include Wandering Apothecary");
		helper.assertTrue(seen.contains(Wanderers.WANDERING_DROVER), "pool should include Wandering Drover");
		helper.assertTrue(vanillaCount > 40 && vanillaCount < 120, "vanilla Trader should be diluted (~40%), got " + vanillaCount + "/200");
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void wanderersHaveDistinctCuratedOffers(GameTestHelper helper) {
		WanderingExplorer explorer = helper.spawn(Wanderers.WANDERING_EXPLORER, new BlockPos(1, 2, 2));
		WanderingApothecary apothecary = helper.spawn(Wanderers.WANDERING_APOTHECARY, new BlockPos(2, 2, 2));
		WanderingDrover drover = helper.spawn(Wanderers.WANDERING_DROVER, new BlockPos(3, 2, 2));

		helper.assertTrue(explorer.getOffers().size() >= 5, "Explorer should have at least 5 offers, got " + explorer.getOffers().size());
		helper.assertTrue(apothecary.getOffers().size() >= 6, "Apothecary should have at least 6 offers, got " + apothecary.getOffers().size());
		helper.assertTrue(drover.getOffers().size() >= 5, "Drover should have at least 5 offers, got " + drover.getOffers().size());
		helper.succeed();
	}
}
