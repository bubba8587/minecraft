// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherPath;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Tether Golem (cave diver): Lodestone build, follow/stay toggle, tidy pathing & loop pruning, lead reel-in, and multi-station cycling. */
public class TetherGolemGameTest {
	@GameTest(maxTicks = 40)
	public void builtOnLodestoneKeepsBaseIntact(GameTestHelper helper) {
		BlockPos baseRel = new BlockPos(3, 1, 3);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		helper.setBlock(baseRel.above(), Blocks.CARVED_PUMPKIN);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.LODESTONE, baseRel);
			helper.assertBlockPresent(Blocks.AIR, baseRel.above());
			BlockPos baseAbs = helper.absolutePos(baseRel);
			List<TetherGolem> found = helper.getLevel().getEntitiesOfClass(TetherGolem.class, new AABB(baseAbs.above()).inflate(1.5));
			helper.assertTrue(found.size() == 1, "expected 1 Tether Golem above the Lodestone, found " + found.size());
			TetherGolem golem = found.getFirst();
			helper.assertTrue(baseAbs.equals(golem.basePos()), "basePos should be the Lodestone: " + golem.basePos());
			helper.assertFalse(golem.isFollowing(), "freshly built golem should wait at its base");
		});
	}

	@GameTest(maxTicks = 40)
	public void aLodestoneBesideThePumpkinNeitherHidesTheOneUnderItNorCountsOnItsOwn(GameTestHelper helper) {
		BlockPos baseRel = new BlockPos(3, 1, 3);
		BlockPos lone = new BlockPos(1, 2, 1);
		helper.setBlock(lone.east(), Blocks.LODESTONE);
		helper.assertFalse(TetherGolems.canBuild(helper.getLevel(), helper.absolutePos(lone)), "a Lodestone beside the pumpkin is not a build");
		helper.setBlock(baseRel, Blocks.LODESTONE);
		helper.setBlock(baseRel.above().east(), Blocks.LODESTONE);
		helper.assertTrue(TetherGolems.canBuild(helper.getLevel(), helper.absolutePos(baseRel.above())), "a Lodestone underneath is a build");
		helper.setBlock(baseRel.above(), Blocks.CARVED_PUMPKIN);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.AIR, baseRel.above());
			BlockPos baseAbs = helper.absolutePos(baseRel);
			List<TetherGolem> found = helper.getLevel().getEntitiesOfClass(TetherGolem.class, new AABB(baseAbs.above()).inflate(1.5));
			helper.assertTrue(found.size() == 1 && baseAbs.equals(found.getFirst().basePos()), "expected a Tether Golem on the Lodestone underneath");
		});
	}

	@GameTest(maxTicks = 40)
	public void rightClickTogglesFollowAndStay(GameTestHelper helper) {
		BlockPos baseRel = new BlockPos(3, 1, 3);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		BlockPos baseAbs = helper.absolutePos(baseRel);
		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, baseRel.above());
		golem.setBasePos(baseAbs);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(baseAbs.getX() + 2.5, baseAbs.getY() + 1.0, baseAbs.getZ() + 0.5);

		helper.assertFalse(golem.isFollowing(), "starts staying");
		golem.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertTrue(golem.isFollowing(), "first click starts following");
		golem.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertFalse(golem.isFollowing(), "second click stays in place");
		helper.succeed();
	}

	@GameTest(maxTicks = 80)
	public void followingGolemHoldsStillWhilePlayerTurns(GameTestHelper helper) {
		BlockPos baseRel = new BlockPos(3, 1, 3);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		BlockPos baseAbs = helper.absolutePos(baseRel);
		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, baseRel.above());
		golem.setBasePos(baseAbs);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(baseAbs.getX() + 2.5, baseAbs.getY() + 1.0, baseAbs.getZ() + 0.5);
		golem.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.runAfterDelay(30, () -> {
			Vec3 settled = golem.position();
			float[] yaws = {0.0F, 90.0F, 180.0F, 270.0F};
			for (int i = 0; i < yaws.length; i++) {
				float yaw = yaws[i];
				helper.runAfterDelay(1 + i * 10L, () -> player.setYRot(yaw));
			}
			helper.runAfterDelay(45, () -> {
				double moved = golem.position().distanceTo(settled);
				helper.assertTrue(moved < 0.2, "golem moved " + moved + " blocks while the player only turned");
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void pathTidiesCornersAndPrunesBacktracking(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos baseAbs = helper.absolutePos(new BlockPos(2, 2, 2));
		TetherPath path = new TetherPath();
		path.anchor(baseAbs);
		Vec3 p0 = TetherPath.anchorPoint(baseAbs);

		path.record(level, p0.add(2.0, 0.0, 1.8));
		path.record(level, p0.add(4.0, 0.0, 0.2));
		path.record(level, p0.add(6.0, 0.0, 1.5));
		helper.assertTrue(path.size() <= 3, "open zig-zag should pull taut, got " + path.size() + " nodes");

		for (int y = 1; y <= 4; y++) {
			helper.setBlock(new BlockPos(5, y, 3), Blocks.STONE);
			helper.setBlock(new BlockPos(5, y, 4), Blocks.STONE);
		}
		path.anchor(baseAbs);
		Vec3 corner = p0.add(0.0, 0.0, 4.0);
		Vec3 behindWall = p0.add(6.0, 0.0, 4.0);
		Vec3 deadEnd = p0.add(6.0, 0.0, 8.0);
		path.record(level, corner);
		path.record(level, behindWall);
		path.record(level, deadEnd);
		int beforeBacktrack = path.size();
		helper.assertTrue(beforeBacktrack >= 3, "expected a multi-node path around the wall, got " + beforeBacktrack);

		path.record(level, corner.add(0.5, 0.0, 0.5));
		helper.assertTrue(path.size() < beforeBacktrack, "backtracking should prune the dead-end loop: " + path.size() + " vs " + beforeBacktrack);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void savesAndRestoresBaseModeAndPath(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos baseAbs = helper.absolutePos(new BlockPos(2, 1, 2));
		TetherGolem original = helper.spawn(TetherGolems.TETHER_GOLEM, new BlockPos(2, 2, 2));
		original.setBasePos(baseAbs);
		original.setFollowing(true);
		Vec3 p0 = TetherPath.anchorPoint(baseAbs);
		original.tetherPath().record(level, p0.add(0.0, 0.0, 4.0));
		original.tetherPath().record(level, p0.add(0.0, 0.0, 8.0));
		int savedNodes = original.tetherPath().size();

		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		original.saveWithoutId(out);
		TetherGolem restored = helper.spawn(TetherGolems.TETHER_GOLEM, new BlockPos(4, 2, 4));
		restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));

		helper.assertTrue(baseAbs.equals(restored.basePos()), "restored basePos mismatch");
		helper.assertTrue(restored.isFollowing(), "restored following flag mismatch");
		helper.assertTrue(restored.tetherPath().size() == savedNodes,
				"restored path size " + restored.tetherPath().size() + " != " + savedNodes);
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void leashedCargoReelsBackToLodestone(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos baseRel = new BlockPos(0, 1, 0);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		BlockPos baseAbs = helper.absolutePos(baseRel);

		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, new BlockPos(4, 2, 4));
		golem.setBasePos(baseAbs);
		Vec3 p0 = TetherPath.anchorPoint(baseAbs);
		golem.tetherPath().record(level, p0.add(2.0, 0.0, 2.0));
		golem.tetherPath().record(level, p0.add(4.0, 0.0, 4.0));

		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(4, 1, 4));
		pig.setLeashedTo(golem, true);

		int[] wedged = {0};
		helper.succeedWhen(() -> {
			wedged[0] = Math.max(wedged[0], golem.reelStuckTicks());
			helper.assertTrue(wedged[0] <= 3, "a golem reeling freely should not count as wedged, counted " + wedged[0]);
			double golemDist = golem.centerPos().distanceTo(p0);
			double pigDist = pig.position().distanceTo(p0);
			helper.assertTrue(!golem.isReeling() && golem.reelPauseTicks() == 0,
					"golem still reeling=" + golem.isReeling() + " pause=" + golem.reelPauseTicks());
			helper.assertTrue(golemDist < 0.25, "golem should center over its Lodestone base, dist=" + golemDist);
			helper.assertTrue(pigDist < 4.5, "leashed pig should be dragged near the Lodestone, dist=" + pigDist);
		});
	}

	@GameTest(maxTicks = 260)
	public void multiLodestoneCyclesBetweenStations(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos aRel = new BlockPos(0, 1, 0);
		BlockPos bRel = new BlockPos(4, 1, 4);
		helper.setBlock(aRel, Blocks.LODESTONE);
		helper.setBlock(bRel, Blocks.LODESTONE);
		BlockPos aAbs = helper.absolutePos(aRel);
		BlockPos bAbs = helper.absolutePos(bRel);
		Vec3 aPt = TetherPath.anchorPoint(aAbs);
		Vec3 bPt = TetherPath.anchorPoint(bAbs);

		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, new BlockPos(4, 2, 4));
		golem.setBasePos(aAbs);
		golem.tetherPath().record(level, aPt.add(2.0, 0.0, 2.0));
		golem.tetherPath().record(level, aPt.add(4.0, 0.0, 4.0));
		helper.assertTrue(golem.addStation(bAbs), "should add second Lodestone station");
		helper.assertTrue(golem.stations().size() == 2, "expected 2 stations");
		helper.assertTrue(golem.stationIndex() == 1, "should be anchored at station B (index 1)");

		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(4, 1, 4));
		pig.setLeashedTo(golem, true);

		boolean[] arrivedAtA = {false};
		helper.succeedWhen(() -> {
			if (!arrivedAtA[0]) {
				if (golem.stationIndex() == 0 && !golem.isReeling() && golem.reelPauseTicks() == 0 && golem.centerPos().distanceTo(aPt) < 0.25) {
					arrivedAtA[0] = true;
					pig.removeLeash();
					helper.runAfterDelay(2, () -> pig.setLeashedTo(golem, true));
				}
				helper.assertTrue(false, "waiting to arrive at A (idx=" + golem.stationIndex() + ")");
			}
			helper.assertTrue(golem.stationIndex() == 1 && !golem.isReeling() && golem.reelPauseTicks() == 0,
					"golem should cycle back to B (idx=" + golem.stationIndex() + ")");
			helper.assertTrue(golem.centerPos().distanceTo(bPt) < 0.25, "golem should center over B, dist=" + golem.centerPos().distanceTo(bPt));
		});
	}

	@GameTest(maxTicks = 20)
	public void leadingItBetweenTwoRememberedLodestonesAgainReplacesTheirLeg(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos aRel = new BlockPos(0, 1, 0);
		BlockPos bRel = new BlockPos(4, 1, 4);
		helper.setBlock(aRel, Blocks.LODESTONE);
		helper.setBlock(bRel, Blocks.LODESTONE);
		BlockPos aAbs = helper.absolutePos(aRel);
		BlockPos bAbs = helper.absolutePos(bRel);
		Vec3 aPt = TetherPath.anchorPoint(aAbs);
		Vec3 bPt = TetherPath.anchorPoint(bAbs);
		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, new BlockPos(4, 2, 4));
		golem.setBasePos(aAbs);
		golem.tetherPath().record(level, aPt.add(4.0, 0.0, 4.0));
		helper.assertTrue(golem.addStation(bAbs), "should add second Lodestone station");
		helper.assertTrue(!golem.addStation(aAbs), "with no path laid since, clicking a remembered Lodestone should change nothing");
		Vec3 detour = bPt.add(0.0, 3.0, 0.0);
		golem.tetherPath().record(level, detour);
		helper.assertTrue(golem.addStation(aAbs), "led back to A along a new path, the leg should be re-recorded");
		TetherPath leg = golem.legs().get(0);
		helper.assertTrue(golem.stations().size() == 2 && golem.stationIndex() == 0, "the golem should now be stationed at A with still two stations");
		helper.assertTrue(leg.nodes().getFirst().distanceTo(aPt) < 0.01 && leg.nodes().getLast().distanceTo(bPt) < 0.01,
				"the re-recorded leg should still run from A to B");
		helper.assertTrue(leg.nodes().stream().anyMatch(n -> n.distanceTo(detour) < 0.01), "the re-recorded leg should pass through the new path's point");
		helper.succeed();
	}

	@GameTest(maxTicks = 220)
	public void obstructedLodestoneRefusedUntilCleared(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos aRel = new BlockPos(0, 1, 0);
		BlockPos bRel = new BlockPos(4, 1, 4);
		helper.setBlock(aRel, Blocks.LODESTONE);
		helper.setBlock(bRel, Blocks.LODESTONE);
		helper.setBlock(bRel.above(), Blocks.STONE);
		BlockPos aAbs = helper.absolutePos(aRel);
		BlockPos bAbs = helper.absolutePos(bRel);
		Vec3 aPt = TetherPath.anchorPoint(aAbs);

		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, new BlockPos(4, 2, 4));
		golem.setBasePos(aAbs);
		golem.tetherPath().record(level, aPt.add(2.0, 0.0, 2.0));
		golem.tetherPath().record(level, aPt.add(4.0, 0.0, 4.0));

		// Obstructed Lodestone cannot be added to memory or picked by findNearestLodestone.
		helper.assertTrue(!golem.addStation(bAbs), "obstructed Lodestone should be rejected by addStation");
		helper.assertTrue(TetherGolem.findNearestLodestone(level, bAbs, 1) == null, "findNearestLodestone should skip obstructed Lodestone");

		// Cover base A temporarily; golem keeps A in memory, marks trail invalid, and refuses to reel.
		helper.setBlock(aRel.above(), Blocks.STONE);
		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(4, 1, 4));
		pig.setLeashedTo(golem, true);

		helper.runAfterDelay(10, () -> {
			helper.assertTrue(golem.stations().size() == 1, "base station should stay in memory while temporarily obstructed");
			helper.assertTrue(!golem.isDestinationClear(level), "obstructed destination should report invalid");
			helper.assertTrue(!golem.isReeling() && golem.reelPauseTicks() == 0, "golem should refuse to reel toward obstructed Lodestone");
			helper.setBlock(aRel.above(), Blocks.AIR);
		});

		helper.succeedWhen(() -> {
			helper.assertTrue(golem.isDestinationClear(level), "cleared destination should report valid");
			helper.assertTrue(!golem.isReeling() && golem.reelPauseTicks() == 0
					&& golem.centerPos().distanceTo(aPt) < 0.25,
					"golem should reel back and center on A once cleared, dist=" + golem.centerPos().distanceTo(aPt));
		});
	}

	// --- The mind (specs/world-tweaks/tether-golem.md "Mind"): being hit, and every trip state's way out ---

	/** Ticks of slack on top of a limit (rule: within its limit plus a second). */
	private static final int SECOND = 20;

	/** A Lodestone at (0,1,0) and a golem 5.7 blocks off it at (4,2,4), with a line back: leashed, it reels home. */
	private static TetherGolem awayFromItsLodestone(GameTestHelper helper) {
		BlockPos baseRel = new BlockPos(0, 1, 0);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		BlockPos baseAbs = helper.absolutePos(baseRel);
		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, new BlockPos(4, 2, 4));
		golem.setBasePos(baseAbs);
		Vec3 p0 = TetherPath.anchorPoint(baseAbs);
		golem.tetherPath().record(helper.getLevel(), p0.add(2.0, 0.0, 2.0));
		golem.tetherPath().record(helper.getLevel(), p0.add(4.0, 0.0, 4.0));
		return golem;
	}

	private static void hit(GameTestHelper helper, TetherGolem golem, ServerPlayer player) {
		golem.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1.0F);
	}

	@GameTest(maxTicks = 200)
	public void hitWhileFollowingItFollowsAgainAfter(GameTestHelper helper) {
		BlockPos baseRel = new BlockPos(3, 1, 3);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, baseRel.above());
		golem.setBasePos(helper.absolutePos(baseRel));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 stand = helper.absoluteVec(new Vec3(5.5, 2.0, 3.5));
		player.snapTo(stand.x, stand.y, stand.z, 0.0F, 0.0F);
		golem.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.FOLLOWING, "not following: " + golem.state()))
				.thenExecute(() -> hit(helper, golem, player))
				.thenExecuteAfter(1, () -> {
					helper.assertTrue(golem.state() == TetherGolem.State.STARTLED, "not startled: " + golem.state());
					helper.assertTrue(golem.isFollowing(), "a hit shouldn't change the player's follow order");
				})
				.thenIdle(WorldTweaksTuning.GOLEM_STARTLED_TICKS + SECOND)
				.thenExecute(() -> helper.assertTrue(golem.state() == TetherGolem.State.FOLLOWING, "should follow again: " + golem.state()))
				.thenSucceed();
	}

	@GameTest(maxTicks = 220)
	public void hitDuringTheCountdownCallsTheTripOff(GameTestHelper helper) {
		TetherGolem golem = awayFromItsLodestone(helper);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(4, 1, 4));
		pig.setLeashedTo(golem, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.COUNTDOWN, "no countdown: " + golem.state()))
				.thenExecute(() -> hit(helper, golem, player))
				.thenExecuteAfter(1, () -> helper.assertTrue(golem.state() == TetherGolem.State.STARTLED, "not startled: " + golem.state()))
				.thenIdle(WorldTweaksTuning.GOLEM_STARTLED_TICKS + SECOND)
				.thenExecute(() -> helper.assertTrue(golem.state() == TetherGolem.State.PARKED, "should park: " + golem.state()))
				.thenIdle(SECOND * 2)
				.thenExecute(() -> {
					helper.assertTrue(golem.state() == TetherGolem.State.PARKED, "the trip was called off: it waits for the lead to come off, " + golem.state());
					helper.assertTrue(pig.isLeashed(), "the pig keeps its lead");
				})
				.thenSucceed();
	}

	@GameTest(maxTicks = 300)
	public void hitWhileCarryingItFlinchesAndCarriesOn(GameTestHelper helper) {
		TetherGolem golem = awayFromItsLodestone(helper);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 home = TetherPath.anchorPoint(golem.basePos());
		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(4, 1, 4));
		pig.setLeashedTo(golem, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.REELING, "not reeling: " + golem.state()))
				.thenExecute(() -> hit(helper, golem, player))
				.thenExecuteAfter(1, () -> {
					helper.assertTrue(golem.state() == TetherGolem.State.FLINCH, "should flinch: " + golem.state());
					helper.assertTrue(golem.isReeling(), "flinching, its cargo still hangs on the lead");
				})
				.thenExecuteAfter(WorldTweaksTuning.TETHER_FLINCH_TICKS + SECOND, () ->
						helper.assertTrue(golem.state() != TetherGolem.State.FLINCH, "still flinching"))
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.PARKED && golem.centerPos().distanceTo(home) < 0.25,
						"should carry on home: " + golem.state() + ", " + golem.centerPos().distanceTo(home) + " off"))
				.thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void countdownEndsWhenTheLeadIsCutOrItsLodestoneCovered(GameTestHelper helper) {
		TetherGolem golem = awayFromItsLodestone(helper);
		BlockPos above = new BlockPos(0, 2, 0);
		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(4, 1, 4));
		pig.setLeashedTo(golem, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.COUNTDOWN, "no countdown: " + golem.state()))
				.thenExecute(pig::removeLeash)
				.thenExecuteAfter(2, () -> helper.assertTrue(golem.state() == TetherGolem.State.PARKED, "lead cut, it should park: " + golem.state()))
				.thenExecute(() -> pig.setLeashedTo(golem, true))
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.COUNTDOWN, "no second countdown: " + golem.state()))
				.thenExecute(() -> helper.setBlock(above, Blocks.STONE))
				.thenExecuteAfter(2, () -> helper.assertTrue(golem.state() == TetherGolem.State.GIVING_UP, "covered, it should give up: " + golem.state()))
				.thenExecuteAfter(WorldTweaksTuning.TETHER_GIVE_UP_TICKS + SECOND, () -> {
					helper.assertTrue(golem.state() == TetherGolem.State.PARKED, "then park: " + golem.state());
					helper.setBlock(above, Blocks.AIR);
				})
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.COUNTDOWN, "uncovered, it should leave again: " + golem.state()))
				.thenSucceed();
	}

	@GameTest(maxTicks = 260)
	public void wedgedWhileReelingItGivesUpThenParks(GameTestHelper helper) {
		TetherGolem golem = awayFromItsLodestone(helper);
		ServerLevel level = helper.getLevel();
		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(6, 1, 6));
		pig.setLeashedTo(golem, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.REELING, "not reeling: " + golem.state()))
				.thenExecute(() -> {
					BlockPos at = golem.blockPosition();
					for (Direction d : Direction.values()) {
						if (d != Direction.DOWN) {
							level.setBlock(at.relative(d), Blocks.STONE.defaultBlockState(), 3);
						}
					}
				})
				.thenExecuteAfter(WorldTweaksTuning.TETHER_STUCK_TICKS + SECOND, () ->
						helper.assertTrue(golem.state() == TetherGolem.State.GIVING_UP || golem.state() == TetherGolem.State.PARKED, "wedged, it should give up: " + golem.state()))
				.thenExecuteAfter(WorldTweaksTuning.TETHER_GIVE_UP_TICKS + SECOND, () -> {
					helper.assertTrue(golem.state() == TetherGolem.State.PARKED && !golem.isReeling(), "then park: " + golem.state());
					helper.assertTrue(pig.isLeashed(), "giving up keeps the lead on");
				})
				.thenSucceed();
	}

	@GameTest(maxTicks = 320)
	public void cargoStuckBehindGivesTheTripUp(GameTestHelper helper) {
		TetherGolem golem = awayFromItsLodestone(helper);
		BlockPos penRel = new BlockPos(7, 1, 7);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			helper.setBlock(penRel.relative(d), Blocks.OAK_FENCE);
			helper.setBlock(penRel.below().relative(d), Blocks.OAK_FENCE);
		}
		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, penRel);
		pig.setLeashedTo(golem, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.REELING, "not reeling: " + golem.state()))
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == TetherGolem.State.GIVING_UP, "its pig is penned: it should give up, " + golem.state()))
				.thenExecuteAfter(WorldTweaksTuning.TETHER_GIVE_UP_TICKS + SECOND, () ->
						helper.assertTrue(golem.state() == TetherGolem.State.PARKED, "then park: " + golem.state()))
				.thenSucceed();
	}

	@GameTest(maxTicks = 60)
	public void turnsGraduallyToFaceWhatHitIt(GameTestHelper helper) {
		BlockPos baseRel = new BlockPos(2, 1, 2);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, baseRel.above());
		golem.setBasePos(helper.absolutePos(baseRel));
		golem.setYRot(0.0F);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 east = golem.position().add(4.0, 0.0, 0.0);
		player.snapTo(east.x, east.y, east.z, 0.0F, 0.0F);
		helper.startSequence()
				.thenExecute(() -> hit(helper, golem, player))
				.thenExecuteAfter(1, () -> {
					float yaw = golem.getYRot();
					helper.assertTrue(yaw < -1.0F && yaw >= -2.0F * WorldTweaksTuning.TETHER_TURN_DEGREES - 0.01F,
							"a tick or two in it should have turned toward the attacker (-90) by at most " + WorldTweaksTuning.TETHER_TURN_DEGREES + " a tick, at " + yaw);
				})
				.thenExecuteAfter(WorldTweaksTuning.GOLEM_STARTLE_BEAT_TICKS, () -> {
					float yaw = Mth.wrapDegrees(golem.getYRot());
					helper.assertTrue(Math.abs(yaw + 90.0F) < 1.0F, "through its beat it should come round to face the attacker (-90), at " + yaw);
				})
				.thenSucceed();
	}
}
