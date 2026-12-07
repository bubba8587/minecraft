// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.bubba8587.bubbas_reworked_mobs.enderman.CairnSite;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanAccess;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanMind;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanWards;
import io.github.bubba8587.bubbas_reworked_mobs.enderman.TerrainKinds;
import io.github.bubba8587.shared.test.MobTrace;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * The enderman mind's ways out (specs/endermen/minds.md, "Player actions"): each test puts a caretaker in a job, does
 * what a player would, and checks the job ends within its limit in a defined state.
 */
public class EndermanMindsGameTest {
	static final String FIELD = EndermanGameTest.FIELD;

	/** A homed caretaker carrying {@code carried}, with its AI. */
	static Enderman builder(GameTestHelper helper, CairnSite site, double x, double z, BlockState carried) {
		Enderman enderman = EndermanGameTest.enderman(helper, x, z, true);
		enderman.setCarriedBlock(carried);
		((EndermanAccess) enderman).brm$setHome(site.origin());
		TestCleanup.whenDone(helper, enderman::discard);
		return enderman;
	}

	/** Once it teleports away to leave, it is brought back here: the spot it jumps to doesn't tick on the test server. */
	static double[] bringBackWhenItLeaves(GameTestHelper helper, Enderman enderman) {
		double[] jumped = { -1 };
		Vec3[] last = { enderman.position() };
		helper.onEachTick(() -> {
			EndermanMind mind = EndermanMind.of(enderman);
			if (mind != null && mind.is(EndermanMind.State.LEAVE) && jumped[0] < 0 && enderman.position().distanceTo(last[0]) > 4.0) {
				jumped[0] = enderman.position().distanceTo(last[0]);
				enderman.teleportTo(last[0].x, last[0].y, last[0].z);
			}
			last[0] = enderman.position();
		});
		return jumped;
	}

	/** A built cairn with every block above {@code keepUpTo} (relative to its origin) taken down again. */
	static CairnSite halfBuilt(GameTestHelper helper, BlockPos origin, long seed, int keepUpTo) {
		ServerLevel level = helper.getLevel();
		CairnSite site = EndermanGameTest.site(helper, origin, seed);
		site.buildAll(level);
		for (BlockPos pos : site.order()) {
			if (pos.getY() > site.origin().getY() + keepUpTo) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		return site;
	}

	/**
	 * Carrying with nowhere to put it: a builder's cairn is warded, so its block can't go in and there is no open
	 * ground by it to set the block down on. It holds the block for HOLD_TICKS, then leaves with it (teleports away,
	 * vanishes), never setting it down; a defined end within its limits.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_hold", structure = FIELD, maxTicks = 600)
	public void builderWithNowhereToPutItsBlockLeaves(GameTestHelper helper) {
		EndermanGameTest.stoneField(helper, Map.of());
		EndermanGameTest.keepLoaded(helper, 24, () -> leavesWithNowhereToPut(helper));
	}

	private static void leavesWithNowhereToPut(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long start = helper.getTick();
		CairnSite site = halfBuilt(helper, new BlockPos(12, 1, 8), 1234L, 1);
		BlockPos spot = site.order().stream().filter(p -> level.getBlockState(p).isAir()).findFirst().orElseThrow();
		Object ward = new Object();
		EndermanWards.put(level, ward, new AABB(site.origin()).inflate(28.0), 2000);
		TestCleanup.whenDone(helper, () -> EndermanWards.remove(level, ward));
		Enderman enderman = builder(helper, site, 4.5, 4.5, site.at(spot));
		bringBackWhenItLeaves(helper, enderman);
		List<EndermanMind.State> seen = new ArrayList<>();
		String[] last = { "" };
		long[] gone = { -1 };
		helper.onEachTick(() -> {
			EndermanMind mind = EndermanMind.of(enderman);
			if (mind != null && !seen.contains(mind.state())) {
				seen.add(mind.state());
			}
			if (enderman.isRemoved() && gone[0] < 0) {
				gone[0] = helper.getTick() - start;
			} else if (!enderman.isRemoved()) {
				last[0] = MobTrace.minds(enderman);
			}
		});
		int limit = EndermanTuning.JOB_SCAN_INTERVAL + 10 + EndermanTuning.HOLD_TICKS + EndermanTuning.LEAVE_BEAT + EndermanTuning.LEAVE_MIN_TICKS
				+ EndermanTuning.LEAVE_SPREAD_TICKS + 20;
		helper.succeedWhen(() -> {
			helper.assertTrue(gone[0] >= 0, "still holding " + enderman.getCarriedBlock() + ": " + last[0]);
			helper.assertTrue(!seen.contains(EndermanMind.State.SET_DOWN) && !seen.contains(EndermanMind.State.DELIVER),
					"it should have had nowhere to put its block: " + seen + "; " + last[0]);
			helper.assertTrue(seen.contains(EndermanMind.State.HOLD) && seen.contains(EndermanMind.State.LEAVE), "it should hold, then leave: " + seen + "; " + last[0]);
			helper.assertTrue(gone[0] <= limit, "it left on tick " + gone[0] + ", its limits add up to " + limit + "; " + last[0]);
		});
	}

	/**
	 * A builder walled off from the spot its block goes (glass all round, nowhere to stand within reach): it gives the
	 * spot up within seconds (not the job's 30 s limit), sets its block down by the cairn, and doesn't take it back.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_walled", structure = FIELD, maxTicks = 500)
	public void builderWalledOffFromItsSpotGivesUp(GameTestHelper helper) {
		walledOff(helper, enderman -> givesUpWalledOff(helper, enderman));
	}

	private static void givesUpWalledOff(GameTestHelper helper, Enderman enderman) {
		ServerLevel level = helper.getLevel();
		long start = helper.getTick();
		BlockPos spot = EndermanMind.of(enderman).target();
		BlockState block = enderman.getCarriedBlock();
		long[] gaveUp = { -1 };
		long[] setDown = { -1 };
		boolean[] tookBack = { false };
		helper.onEachTick(() -> {
			EndermanMind mind = EndermanMind.of(enderman);
			if (gaveUp[0] < 0 && mind.skipped(spot, level.getGameTime())) {
				gaveUp[0] = helper.getTick() - start;
			}
			if (setDown[0] < 0 && enderman.getCarriedBlock() == null) {
				setDown[0] = helper.getTick() - start;
			}
			if (setDown[0] >= 0 && enderman.getCarriedBlock() != null) {
				tookBack[0] = true;
			}
		});
		helper.runAfterDelay(450, () -> {
			helper.assertTrue(level.getBlockState(spot).isAir(), "the walled-off spot got its block");
			helper.assertTrue(gaveUp[0] >= 0 && gaveUp[0] <= 200, "it should give the spot up within 10 s, gave up on tick " + gaveUp[0] + ": " + MobTrace.minds(enderman));
			helper.assertTrue(setDown[0] >= 0, "it should set its block down by the cairn: " + MobTrace.minds(enderman));
			helper.assertFalse(tookBack[0], "it took its block back up: " + MobTrace.minds(enderman));
			helper.assertTrue(TerrainKinds.matches(lying(helper, block), block), "its " + block + " should lie by the cairn");
			helper.succeed();
		});
	}

	/** The block {@code block} lying on the ground in the test area, else air. */
	private static BlockState lying(GameTestHelper helper, BlockState block) {
		for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-8, -8, -8)), helper.absolutePos(new BlockPos(32, 8, 24)))) {
			BlockState state = helper.getLevel().getBlockState(pos);
			if (state.is(block.getBlock()) && !EndermanGameTest.isDesignBlock(helper.getLevel(), pos)) {
				return state;
			}
		}
		return Blocks.AIR.defaultBlockState();
	}

	/**
	 * The walled-off scene: a cairn missing one block, glass filling every open cell within 6 of the spot (past its
	 * reach, and past where it looks for somewhere to stand), and a builder carrying the block, heading for it.
	 */
	static void walledOff(GameTestHelper helper, java.util.function.Consumer<Enderman> then) {
		EndermanGameTest.stoneField(helper, Map.of());
		EndermanGameTest.keepLoaded(helper, 24, () -> then.accept(walledOffBuilder(helper)));
	}

	private static Enderman walledOffBuilder(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CairnSite site = EndermanGameTest.site(helper, new BlockPos(12, 1, 8), 1234L);
		site.buildAll(level);
		BlockPos spot = site.order().stream().filter(p -> p.getY() == site.origin().getY() + 2).findFirst().orElseThrow();
		level.setBlock(spot, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		AABB bounds = helper.getBounds();
		for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-6, -6, -6), spot.offset(6, 4, 6))) {
			if (!pos.equals(spot) && level.getBlockState(pos).isAir() && bounds.contains(Vec3.atCenterOf(pos))) {
				level.setBlock(pos, Blocks.GLASS.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		Enderman enderman = builder(helper, site, 3.5, 3.5, site.at(spot));
		EndermanMind.of(enderman).go(EndermanMind.State.DELIVER, spot, "test: carries its block to the walled-off spot");
		return enderman;
	}

	/**
	 * A player standing where the block goes, on top of a half-built cairn: the builder never puts it inside them; it
	 * tries a few times, gives that spot up, and its block goes elsewhere (another spot, or set down by the cairn).
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_crowd", structure = FIELD, maxTicks = 500)
	public void playerStandingWhereTheBlockGoesIsSkipped(GameTestHelper helper) {
		EndermanGameTest.stoneField(helper, Map.of());
		EndermanGameTest.keepLoaded(helper, 24, () -> skipsTheSpotUnderAPlayer(helper));
	}

	private static void skipsTheSpotUnderAPlayer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long start = helper.getTick();
		CairnSite site = halfBuilt(helper, new BlockPos(12, 1, 8), 1234L, 0);
		BlockPos spot = site.order().stream().filter(p -> p.getY() == site.origin().getY() + 1 && CairnSite.canPlace(level, p, site.at(p))
				&& level.getBlockState(p.above()).isAir() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP))
				.findFirst().orElseThrow();
		ServerPlayer player = TestPlayers.survival(helper);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		Vec3 feet = Vec3.atBottomCenterOf(spot);
		player.snapTo(feet.x, feet.y, feet.z, 0.0F, 90.0F);
		player.setOnGround(true);
		Enderman enderman = builder(helper, site, 3.5, 3.5, site.at(spot));
		EndermanMind.of(enderman).go(EndermanMind.State.DELIVER, spot, "test: carries its block to where the player stands");
		long[] gaveUp = { -1 };
		helper.onEachTick(() -> {
			player.snapTo(feet.x, feet.y, feet.z, 0.0F, 90.0F);
			if (gaveUp[0] < 0 && EndermanMind.of(enderman).skipped(spot, level.getGameTime())) {
				gaveUp[0] = helper.getTick() - start;
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(level.getBlockState(spot).isAir(), "it put its block inside the player");
			helper.assertTrue(gaveUp[0] >= 0, "it should give the spot up: " + MobTrace.minds(enderman));
			helper.assertTrue(gaveUp[0] <= EndermanTuning.JOB_TIMEOUT, "it gave the spot up on tick " + gaveUp[0]);
			helper.assertTrue(enderman.getCarriedBlock() == null, "its block should go elsewhere: " + MobTrace.minds(enderman));
		});
	}
}
