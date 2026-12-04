// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolPath;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Spool Golem (cave diver): Lodestone build, follow/stay toggle, tidy pathing & loop pruning, and persistence. */
public class SpoolGolemGameTest {
	@GameTest(maxTicks = 40)
	public void builtOnLodestoneKeepsBaseIntact(GameTestHelper helper) {
		BlockPos baseRel = new BlockPos(3, 1, 3);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		helper.setBlock(baseRel.above(), Blocks.CARVED_PUMPKIN);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.LODESTONE, baseRel);
			helper.assertBlockPresent(Blocks.AIR, baseRel.above());
			BlockPos baseAbs = helper.absolutePos(baseRel);
			List<SpoolGolem> found = helper.getLevel().getEntitiesOfClass(SpoolGolem.class, new AABB(baseAbs.above()).inflate(1.5));
			helper.assertTrue(found.size() == 1, "expected 1 Spool Golem above the Lodestone, found " + found.size());
			SpoolGolem golem = found.getFirst();
			helper.assertTrue(baseAbs.equals(golem.basePos()), "basePos should be the Lodestone: " + golem.basePos());
			helper.assertFalse(golem.isFollowing(), "freshly built golem should wait at its base");
		});
	}

	@GameTest(maxTicks = 40)
	public void rightClickTogglesFollowAndStay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos baseRel = new BlockPos(3, 1, 3);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		BlockPos baseAbs = helper.absolutePos(baseRel);
		SpoolGolem golem = helper.spawn(SpoolGolems.SPOOL_GOLEM, baseRel.above());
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

	@GameTest(maxTicks = 40)
	public void pathTidiesCornersAndPrunesBacktracking(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos baseAbs = helper.absolutePos(new BlockPos(2, 2, 2));
		SpoolPath path = new SpoolPath();
		path.anchor(baseAbs);
		Vec3 p0 = SpoolPath.anchorPoint(baseAbs);

		// Move out in a zig-zag across open air: corner straightening should pull it taut.
		path.record(level, p0.add(2.0, 0.0, 1.8));
		path.record(level, p0.add(4.0, 0.0, 0.2));
		path.record(level, p0.add(6.0, 0.0, 1.5));
		helper.assertTrue(path.size() <= 3, "open zig-zag should pull taut, got " + path.size() + " nodes");

		// Walk around a solid pillar so there is no line-of-sight shortcut back to base, then backtrack.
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

		// Backtrack near the corner: the dead-end loop should be pruned cleanly.
		path.record(level, corner.add(0.5, 0.0, 0.5));
		helper.assertTrue(path.size() < beforeBacktrack, "backtracking should prune the dead-end loop: " + path.size() + " vs " + beforeBacktrack);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void savesAndRestoresBaseModeAndPath(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos baseAbs = helper.absolutePos(new BlockPos(2, 1, 2));
		SpoolGolem original = helper.spawn(SpoolGolems.SPOOL_GOLEM, new BlockPos(2, 2, 2));
		original.setBasePos(baseAbs);
		original.setFollowing(true);
		Vec3 p0 = SpoolPath.anchorPoint(baseAbs);
		original.spoolPath().record(level, p0.add(0.0, 0.0, 4.0));
		original.spoolPath().record(level, p0.add(0.0, 0.0, 8.0));
		int savedNodes = original.spoolPath().size();

		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		original.saveWithoutId(out);
		SpoolGolem restored = helper.spawn(SpoolGolems.SPOOL_GOLEM, new BlockPos(4, 2, 4));
		restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));

		helper.assertTrue(baseAbs.equals(restored.basePos()), "restored basePos mismatch");
		helper.assertTrue(restored.isFollowing(), "restored following flag mismatch");
		helper.assertTrue(restored.spoolPath().size() == savedNodes,
				"restored path size " + restored.spoolPath().size() + " != " + savedNodes);
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void leashedCargoReelsBackToLodestone(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos baseRel = new BlockPos(0, 1, 0);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		BlockPos baseAbs = helper.absolutePos(baseRel);

		SpoolGolem golem = helper.spawn(SpoolGolems.SPOOL_GOLEM, new BlockPos(4, 2, 4));
		golem.setBasePos(baseAbs);
		Vec3 p0 = SpoolPath.anchorPoint(baseAbs);
		golem.spoolPath().record(level, p0.add(2.0, 0.0, 2.0));
		golem.spoolPath().record(level, p0.add(4.0, 0.0, 4.0));

		// Attach a live pig to the Spool Golem with a lead: after the pause, the golem reels back to base towing it.
		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(4, 1, 4));
		pig.setLeashedTo(golem, true);

		helper.succeedWhen(() -> {
			double golemDist = golem.centerPos().distanceTo(p0);
			double pigDist = pig.position().distanceTo(p0);
			helper.assertTrue(!golem.isReeling() && golem.reelPauseTicks() == 0,
					"golem still reeling=" + golem.isReeling() + " pause=" + golem.reelPauseTicks());
			helper.assertTrue(golemDist < 2.0, "golem should reach its Lodestone base, dist=" + golemDist);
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
		Vec3 aPt = SpoolPath.anchorPoint(aAbs);
		Vec3 bPt = SpoolPath.anchorPoint(bAbs);

		SpoolGolem golem = helper.spawn(SpoolGolems.SPOOL_GOLEM, new BlockPos(4, 2, 4));
		golem.setBasePos(aAbs);
		golem.spoolPath().record(level, aPt.add(2.0, 0.0, 2.0));
		golem.spoolPath().record(level, aPt.add(4.0, 0.0, 4.0));
		helper.assertTrue(golem.addStation(bAbs), "should add second Lodestone station");
		helper.assertTrue(golem.stations().size() == 2, "expected 2 stations");
		helper.assertTrue(golem.stationIndex() == 1, "should be anchored at station B (index 1)");

		// Leash a pig while parked at B: after the pause, golem should cycle to station A (index 0).
		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(4, 1, 4));
		pig.setLeashedTo(golem, true);

		boolean[] arrivedAtA = {false};
		helper.succeedWhen(() -> {
			if (!arrivedAtA[0]) {
				if (golem.stationIndex() == 0 && !golem.isReeling() && golem.reelPauseTicks() == 0 && golem.centerPos().distanceTo(aPt) < 1.5) {
					arrivedAtA[0] = true;
					pig.removeLeash();
					helper.runAfterDelay(2, () -> pig.setLeashedTo(golem, true));
				}
				helper.assertTrue(false, "waiting to arrive at A (idx=" + golem.stationIndex() + ")");
			}
			helper.assertTrue(golem.stationIndex() == 1 && !golem.isReeling() && golem.reelPauseTicks() == 0,
					"golem should cycle back to B (idx=" + golem.stationIndex() + ")");
			helper.assertTrue(golem.centerPos().distanceTo(bPt) < 1.5, "golem should arrive at B");
		});
	}
}
