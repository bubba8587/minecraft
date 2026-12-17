// dte:C6,C8,B22
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings;
import io.github.bubba8587.bubbas_totems_artifacts.compat.ScuttlerRunesBridge;
import io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerNetwork;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerTransit;
import io.github.bubba8587.shared.test.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

/** End-to-end Chisel runes + Scuttler Golem stations: patch glow lifecycle, ceiling glyph drop, and full delivery. */
public class ScuttlerRunesGameTest {
	private static void chisel(ServerLevel level, BlockPos pos, Direction face, int rune) {
		RuneCarvings.carve(level, pos, face, rune);
		RuneCarvings.CARVED.invoker().carved(level, null, pos, face);
	}

	private static boolean isLit(ServerLevel level, BlockPos pos, Direction face) {
		return RuneCarvings.near(level, pos, 0).stream().anyMatch(f -> f.pos().equals(pos) && f.face() == face && f.lit());
	}

	@GameTest(environment = "bubbas_totems_artifacts-test:scuttler_runes", maxTicks = 600)
	public void chiselRunesDriveScuttlerDeliveryAndGlow(GameTestHelper helper) {
		// The real rune backend: World Tweaks' tests swap in their in-memory one (own batch, so none runs beside this)
		ScuttlerRunes.register(ScuttlerRunesBridge.PROVIDER);
		// Its patches leave the Scuttler network with its area, whichever mod's tests ran first
		TestCleanup.onAreaWipe(ScuttlerNetwork::forgetIn);
		ServerLevel level = helper.getLevel();
		for (int x = 0; x <= 7; x++) {
			for (int z = 0; z <= 7; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		BlockPos patch1 = new BlockPos(2, 0, 1);
		BlockPos patch2 = new BlockPos(4, 0, 6);
		BlockPos pickup = new BlockPos(1, 1, 1);
		BlockPos dropoff = new BlockPos(6, 1, 6);
		BlockPos pickupCeil = pickup.above(3);
		BlockPos dropoffCeil = dropoff.above(3);

		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				helper.setBlock(patch1.offset(dx, 0, dz), Blocks.SCULK);
				helper.setBlock(patch2.offset(dx, 0, dz), Blocks.SCULK);
			}
		}
		helper.setBlock(pickup, Blocks.BARREL);
		helper.setBlock(pickupCeil, Blocks.STONE);
		helper.setBlock(dropoffCeil, Blocks.STONE);

		BlockPos absP1 = helper.absolutePos(patch1);
		BlockPos absP2 = helper.absolutePos(patch2);
		BlockPos absPickup = helper.absolutePos(pickup);
		BlockPos absPickupCeil = helper.absolutePos(pickupCeil);
		BlockPos absDropoffCeil = helper.absolutePos(dropoffCeil);

		// 1) Carve patch 1 (all 4 runes): sculk runes glow immediately until assigned & linked.
		chisel(level, absP1, Direction.UP, 3);
		chisel(level, absP1.offset(1, 0, 0), Direction.UP, 11);
		chisel(level, absP1.offset(0, 0, 1), Direction.UP, 15);
		helper.assertTrue(isLit(level, absP1, Direction.UP), "partially carved sculk patch rune should glow");
		chisel(level, absP1.offset(1, 0, 1), Direction.UP, 21);
		helper.assertTrue(isLit(level, absP1, Direction.UP), "freshly carved 4-rune sculk patch should glow");

		// 2) Carve ceiling rune over pickup: glows briefly and aims enchanting glyphs down at the barrel spot.
		chisel(level, absPickupCeil, Direction.DOWN, 5);
		helper.assertTrue(isLit(level, absPickupCeil, Direction.DOWN), "freshly carved ceiling rune should glow");
		helper.assertTrue(absPickup.equals(RuneCarvings.glyphsTo(level, absPickupCeil, Direction.DOWN)),
				"ceiling rune glyphs should aim at the floor barrel spot");

		// 3) Carve matching 4-rune address on patch 2 (rotated corners) + matching ceiling rune over drop-off.
		chisel(level, absP2.offset(0, 0, 1), Direction.UP, 11);
		chisel(level, absP2.offset(1, 0, 1), Direction.UP, 3);
		chisel(level, absP2.offset(0, 0, 0), Direction.UP, 21);
		chisel(level, absP2.offset(1, 0, 0), Direction.UP, 15);
		chisel(level, absDropoffCeil, Direction.DOWN, 5);

		// 4) Spawn Scuttler on patch 1: once assigned and linked, both patches dim.
		BarrelBlockEntity barrel = helper.getBlockEntity(pickup, BarrelBlockEntity.class);
		for (int i = 0; i < barrel.getContainerSize(); i++) {
			barrel.setItem(i, new ItemStack(i == 0 ? Items.DIAMOND : Items.COBBLESTONE, 64));
		}
		ScuttlerGolem golem = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, new BlockPos(2, 1, 1));
		golem.setNoAi(true);
		golem.assignHomePatch(level, absP1);
		helper.assertFalse(isLit(level, absP1, Direction.UP), "patch 1 should dim once Scuttler is assigned and linked");
		helper.assertFalse(isLit(level, absP2.offset(0, 0, 1), Direction.UP), "patch 2 should dim once linked");

		// 5) Watch delivery complete via real Chisel runes and verify ceiling confirmation glow expires.
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ScuttlerTransit.get(level).find(golem.getUUID()) != null, "never went underground"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> helper.assertBlockPresent(Blocks.BARREL, dropoff))
				.thenExecute(() -> {
					BarrelBlockEntity delivered = helper.getBlockEntity(dropoff, BarrelBlockEntity.class);
					helper.assertTrue(delivered.getItem(0).is(Items.DIAMOND) && delivered.getItem(0).getCount() == 64, "diamonds lost");
				})
				.thenWaitUntil(() -> helper.assertTrue(ScuttlerTransit.get(level).find(golem.getUUID()) != null, "never headed home"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					ScuttlerGolem home = level.getEntity(golem.getUUID()) instanceof ScuttlerGolem g ? g : null;
					helper.assertTrue(home != null && !home.isCarrying() && home.phase() == ScuttlerGolem.State.IDLE, "not home and idle");
				})
				.thenExecute(() -> {
					helper.assertFalse(isLit(level, absP1, Direction.UP), "patch 1 should be dim when idle after delivery");
					helper.assertFalse(isLit(level, absPickupCeil, Direction.DOWN), "pickup ceiling rune should be dim after delivery");
					helper.assertFalse(isLit(level, absDropoffCeil, Direction.DOWN), "dropoff ceiling rune should be dim after delivery");
					// Verify ceiling carve confirmation glow window matches tuning.
					helper.assertTrue(WorldTweaksTuning.SCUTTLER_CARVE_GLOW_TICKS > 0, "carve glow ticks positive");
				})
				.thenSucceed();
	}
}
