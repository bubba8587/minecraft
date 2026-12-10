// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.bogged.BoggedLurk;
import io.github.bubba8587.bubbas_reworked_mobs.bogged.BoggedTuning;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModEntities;
import io.github.bubba8587.bubbas_reworked_mobs.undead.SleeperPose;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadTuning;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlock;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Husk and stray sleepers and the lurking bogged (specs/undead/variants.md "Undead variants"). Milestone.
 */
public class UndeadVariantsGameTest {
	private static final BlockPos SLEEPER = new BlockPos(3, 1, 3);

	private static SleeperBlockEntity sleeper(GameTestHelper helper, UndeadVariant variant) {
		helper.setBlock(SLEEPER, ModBlocks.sleeper(variant).defaultBlockState().setValue(SleeperBlock.POSE, SleeperPose.LYING)
				.setValue(SleeperBlock.FACING, Direction.EAST));
		return helper.getBlockEntity(SLEEPER, SleeperBlockEntity.class);
	}

	/** A husk sleeper under sand bursts out, the sand gone, blinding a player close by. */
	@GameTest(maxTicks = 40)
	public void huskBurstsOutOfSandAndBlinds(GameTestHelper helper) {
		TestFloors.stone(helper);
		SleeperBlockEntity husk = sleeper(helper, UndeadVariant.HUSK);
		helper.setBlock(SLEEPER.above(), Blocks.SAND);
		ServerPlayer player = TestPlayers.survivalAt(helper, 5.5, 3.5, 90.0F);
		husk.scheduleWake(helper.getLevel(), null, null, 1);
		helper.succeedWhen(() -> {
			helper.assertEntityPresent(ModEntities.woken(UndeadVariant.HUSK));
			helper.assertBlockPresent(Blocks.AIR, SLEEPER.above());
			helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "the sand burst should blind a player 2 blocks away");
			TestPlayers.remove(helper, player);
		});
	}

	@GameTest(maxTicks = 80)
	public void strayCracksItsIceBeforeBreakingFree(GameTestHelper helper) {
		cracksItsIceBeforeBreakingFree(helper, UndeadVariant.STRAY);
	}

	@GameTest(maxTicks = 80)
	public void frostbiteCracksItsIceBeforeBreakingFree(GameTestHelper helper) {
		cracksItsIceBeforeBreakingFree(helper, UndeadVariant.FROSTBITE);
	}

	private static void cracksItsIceBeforeBreakingFree(GameTestHelper helper, UndeadVariant variant) {
		TestFloors.stone(helper);
		SleeperBlockEntity sleeper = sleeper(helper, variant);
		helper.setBlock(SLEEPER.above(), Blocks.PACKED_ICE);
		sleeper.scheduleWake(helper.getLevel(), null, null, 1);
		helper.runAfterDelay(UndeadTuning.STRAY_CRACK_TICKS - 10, () -> {
			// The warning: still frozen a second after it was woken.
			helper.assertBlockPresent(ModBlocks.sleeper(variant), SLEEPER);
			helper.assertBlockPresent(Blocks.PACKED_ICE, SLEEPER.above());
		});
		helper.runAfterDelay(UndeadTuning.STRAY_CRACK_TICKS + 10, () -> {
			helper.assertEntityPresent(ModEntities.woken(variant));
			helper.assertBlockPresent(Blocks.AIR, SLEEPER.above());
			helper.succeed();
		});
	}

	/** A 1x1 shaft of powder snow two deep at (5, 1, 5), walled and roofed with stone: a mob stood in it stays in it. */
	private static Vec3 powderSnowShaft(GameTestHelper helper) {
		TestFloors.stone(helper);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int y = 1; y <= 4; y++) {
					boolean shaft = dx == 0 && dz == 0 && y < 4;
					helper.setBlock(5 + dx, y, 5 + dz, !shaft ? Blocks.STONE : y <= 2 ? Blocks.POWDER_SNOW : Blocks.AIR);
				}
			}
		}
		return new Vec3(5.5, 1.0, 5.5);
	}

	/** A woken stray standing in powder snow past vanilla's freezing time (7 s) is still our woken stray, not shaking. */
	@GameTest(maxTicks = 200)
	public void wokenStrayInPowderSnowStaysAWokenStray(GameTestHelper helper) {
		Monster stray = helper.spawn(ModEntities.woken(UndeadVariant.STRAY), powderSnowShaft(helper));
		helper.runAfterDelay(160, () -> {
			helper.assertTrue(stray.isInPowderSnow || stray.wasInPowderSnow, "the woken stray isn't in the powder snow");
			helper.assertTrue(stray.isAlive(), "the woken stray was replaced");
			helper.assertTrue(!((Skeleton) stray).isShaking(), "the woken stray started freezing");
			helper.assertEntityNotPresent(EntityTypes.STRAY);
			helper.succeed();
		});
	}

	/** A woken skeleton freezing in powder snow (vanilla's conversion, started early) becomes a woken stray, never a vanilla one. */
	@GameTest(maxTicks = 100)
	public void wokenSkeletonFreezesIntoAWokenStray(GameTestHelper helper) {
		Skeleton skeleton = (Skeleton) helper.spawn(ModEntities.woken(UndeadVariant.SKELETON), powderSnowShaft(helper));
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(skeleton.isInPowderSnow || skeleton.wasInPowderSnow, "the woken skeleton isn't in the powder snow");
			skeleton.startFreezeConversion(10);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(skeleton.isRemoved(), "the woken skeleton hasn't frozen yet");
			helper.assertEntityPresent(ModEntities.woken(UndeadVariant.STRAY));
			helper.assertEntityNotPresent(EntityTypes.STRAY);
		});
	}

	/** A pool two deep over stone: the bogged's hiding spot is its feet at (2, 1, 2). */
	private static BlockPos pool(GameTestHelper helper) {
		TestFloors.stone(helper);
		for (int x = 1; x <= 3; x++) {
			for (int z = 1; z <= 3; z++) {
				helper.setBlock(x, 1, z, Blocks.WATER);
				helper.setBlock(x, 2, z, Blocks.WATER);
			}
		}
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				if (x < 1 || x > 3 || z < 1 || z > 3) {
					helper.setBlock(x, 1, z, Blocks.STONE);
					helper.setBlock(x, 2, z, Blocks.STONE);
				}
			}
		}
		return new BlockPos(2, 1, 2);
	}

	@GameTest(maxTicks = 60)
	public void boggedLurksWhileWatchedAndAmbushesAnAvertedBack(GameTestHelper helper) {
		BlockPos spot = pool(helper);
		BlockPos abs = helper.absolutePos(spot);
		helper.assertTrue(abs.equals(BoggedLurk.hideAt(helper.getLevel(), abs.getX(), abs.getZ(), abs.getY() + 2)), "a 2-deep pool should be a hiding spot: " + abs + " vs " + BoggedLurk.hideAt(helper.getLevel(), abs.getX(), abs.getZ(), abs.getY() + 2) + " top "
				+ helper.getLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, abs.getX(), abs.getZ()));
		Bogged bogged = helper.spawn(net.minecraft.world.entity.EntityTypes.BOGGED, spot);
		BoggedLurk.lurkAt(bogged, abs);
		// Facing the bogged from 5 blocks east (yaw 90 looks toward -x).
		ServerPlayer player = TestPlayers.survivalAt(helper, 7.5, 2.5, 90.0F);
		player.snapTo(player.getX(), helper.absoluteVec(new Vec3(0, 3.0, 0)).y, player.getZ(), 90.0F, 0.0F);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(BoggedLurk.isLurking(bogged) && bogged.getPose() == Pose.CROUCHING, "watched, it should stay crouched in hiding");
			helper.assertTrue(bogged.getTarget() == null, "a lurking bogged holds its fire");
			player.snapTo(player.getX(), player.getY(), player.getZ(), -90.0F, 0.0F); // turns away
			player.setYHeadRot(-90.0F);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(!BoggedLurk.isLurking(bogged) && bogged.getTarget() == player, "it should ambush once the player's back is turned");
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/**
	 * Sent to a hiding spot walled in by glass, with a survival player standing still nearby: it gives the spot up
	 * within its travel limit (a few failed paths) and doesn't go back to it.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:bogged_unreach", maxTicks = 800)
	public void boggedGivesUpASpotItCantReach(GameTestHelper helper) {
		BlockPos spot = pool(helper);
		for (int x = 0; x <= 4; x++) {
			for (int z = 0; z <= 4; z++) {
				if (x == 0 || x == 4 || z == 0 || z == 4) {
					for (int y = 3; y <= 5; y++) {
						helper.setBlock(x, y, z, Blocks.GLASS);
					}
				}
			}
		}
		BlockPos abs = helper.absolutePos(spot);
		Bogged bogged = helper.spawn(net.minecraft.world.entity.EntityTypes.BOGGED, new Vec3(6.5, 3.0, 6.5));
		ServerPlayer player = TestPlayers.survivalAt(helper, 6.5, 1.5, 0.0F);
		player.snapTo(player.getX(), helper.absoluteVec(new Vec3(0, 3.0, 0)).y, player.getZ(), 0.0F, 0.0F);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.RESISTANCE, 1200, 4));
		helper.runAtTickTime(2, () -> BoggedLurk.travelTo(bogged, abs));
		long[] gaveUp = {-1};
		helper.onEachTick(() -> {
			if (helper.getTick() < 3) {
				return;
			}
			String mind = io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases.describe(bogged);
			helper.assertTrue(!BoggedLurk.isLurking(bogged), "it can't reach the walled-in pool: " + mind);
			if (gaveUp[0] < 0 && !"TRAVEL".equals(BoggedLurk.state(bogged))) {
				gaveUp[0] = helper.getTick();
				helper.assertTrue(gaveUp[0] - 2 <= BoggedTuning.TRAVEL_TIMEOUT + 20, "it should give up within its travel limit: " + mind);
				helper.assertTrue(mind.contains("can't reach") || mind.contains("timed out"), "it should give up for can't-get-there: " + mind);
			}
			if (gaveUp[0] >= 0) {
				helper.assertTrue(!abs.equals(BoggedLurk.spot(bogged)), "a spot given up is skipped for a while: " + mind);
				if (helper.getTick() > gaveUp[0] + 60) {
					TestPlayers.remove(helper, player);
					helper.succeed();
				}
			}
		});
	}
}
