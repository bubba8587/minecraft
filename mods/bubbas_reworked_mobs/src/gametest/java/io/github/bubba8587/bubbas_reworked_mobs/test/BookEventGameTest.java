// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglin;
import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglinTuning;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.captain.CaptainTuning;
import io.github.bubba8587.bubbas_reworked_mobs.captain.WitherCaptain;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModEntities;
import io.github.bubba8587.bubbas_reworked_mobs.spider.NestSpider;
import io.github.bubba8587.bubbas_reworked_mobs.undead.SleeperPose;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadTuning;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlock;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlockEntity;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * The events Bubba's Field Guide unlocks pages from (specs/advancements/reworked-mobs.md "Events for the Field Guide"),
 * each fired by the real moment. The test mod's criteria-only advancements {@code event/<event>} listen for them the way
 * the Field Guide's do. Milestone.
 */
public class BookEventGameTest {
	private static final BlockPos SLEEPER = new BlockPos(12, 1, 2);
	/** The camp field's grass top (its ground is y 0-7). */
	private static final double FIELD_TOP = 8.0;

	/**
	 * A block broken 4 blocks away makes a sleeper groan (stirred, not woken); a second wakes it. Each reaches a player 15
	 * blocks away and not one 17 away (the groan's reach, 16).
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:book_sleeper", structure = "bubbas_reworked_mobs-test:hearing_field", maxTicks = 60)
	public void aSleeperStirringAndWakingReachesPlayersInEarshot(GameTestHelper helper) {
		helper.setBlock(16, 1, 2, Blocks.STONE);
		helper.setBlock(16, 1, 3, Blocks.STONE);
		helper.setBlock(SLEEPER, ModBlocks.sleeper(UndeadVariant.ZOMBIE).defaultBlockState()
				.setValue(SleeperBlock.POSE, SleeperPose.SITTING).setValue(SleeperBlock.FACING, Direction.EAST));
		SleeperBlockEntity sleeper = helper.getBlockEntity(SLEEPER, SleeperBlockEntity.class);
		Vec3 centre = Vec3.atCenterOf(helper.absolutePos(SLEEPER));
		ServerPlayer breaker = mock(helper, helper.absoluteVec(new Vec3(20.5, 1.0, 8.5)));
		ServerPlayer near = mock(helper, centre.add(0.0, UndeadTuning.STIR_WITNESS_RADIUS - 1.0, 0.0));
		ServerPlayer far = mock(helper, centre.add(0.0, UndeadTuning.STIR_WITNESS_RADIUS + 1.0, 0.0));

		breaker.gameMode.destroyBlock(helper.absolutePos(new BlockPos(16, 1, 2)));
		float meter = sleeper.getDisturbance(helper.getLevel().getGameTime());
		helper.assertTrue(meter >= UndeadTuning.STIR_THRESHOLD && !sleeper.isWakePending(), "one block broken should stir it, not wake it: meter " + meter);
		helper.assertTrue(done(helper, breaker, "sleeper_stirred"), "the groan didn't reach the player who broke the block");
		helper.assertTrue(done(helper, near, "sleeper_stirred"), "the groan didn't reach a player 15 blocks away");
		helper.assertFalse(done(helper, far, "sleeper_stirred"), "the groan reached a player 17 blocks away");
		helper.assertFalse(done(helper, near, "sleeper_woken"), "woken on a groan");

		breaker.gameMode.destroyBlock(helper.absolutePos(new BlockPos(16, 1, 3)));
		helper.assertTrue(sleeper.isWakePending(), "the second block didn't wake it");
		helper.succeedWhen(() -> {
			helper.assertEntityPresent(ModEntities.woken(UndeadVariant.ZOMBIE));
			helper.assertTrue(done(helper, breaker, "sleeper_woken"), "the waking didn't reach the player who broke the blocks");
			helper.assertTrue(done(helper, near, "sleeper_woken"), "the waking didn't reach a player 15 blocks away");
			helper.assertFalse(done(helper, far, "sleeper_woken"), "the waking reached a player 17 blocks away");
		});
	}

	/** The Boss Piglin standing to flee once his roster is gone reaches a player 30 blocks away and not one 34 away (32). */
	@GameTest(environment = "bubbas_reworked_mobs-test:book_flee", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 200)
	public void theBossPiglinFleeingReachesPlayersInRange(GameTestHelper helper) {
		CampPiece piece = BossPiglinGameTest.outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = BossPiglinGameTest.site(helper, piece);
		BossPiglinGameTest.roster(helper, site);
		BossPiglin boss = BossPiglinGameTest.boss(helper, site);
		Vec3 seat = site.throne().seat();
		ServerPlayer near = mock(helper, seat.add(0.0, BossPiglinTuning.FLED_WITNESS_RADIUS - 2.0, 0.0));
		ServerPlayer far = mock(helper, seat.add(0.0, BossPiglinTuning.FLED_WITNESS_RADIUS + 2.0, 0.0));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					helper.assertFalse(done(helper, near, "boss_piglin_fled"), "fled while seated with his roster");
					BossPiglinGameTest.clear(helper, site);
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.isFleeing(), "stands to flee once the roster is gone"))
				.thenExecute(() -> {
					helper.assertTrue(done(helper, near, "boss_piglin_fled"), "fleeing didn't reach a player 30 blocks away");
					helper.assertFalse(done(helper, far, "boss_piglin_fled"), "fleeing reached a player 34 blocks away");
				})
				.thenSucceed();
	}

	/** A nest sleeper dropping on a player reaches that player, not another player in the room outside its drop column. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 100)
	public void aNestDroppingOnAPlayerReachesThem(GameTestHelper helper) {
		NestSpider spider = SpiderGameTest.nest(helper);
		ServerPlayer under = TestPlayers.survivalAt(helper, 4.5, 4.5);
		ServerPlayer aside = TestPlayers.survivalAt(helper, 0.5, 0.5);
		helper.succeedWhen(() -> {
			helper.assertTrue(spider.phase() != NestSpider.Phase.SLEEPING, "it never dropped");
			helper.assertTrue(done(helper, under, "spider_nest_drop"), "dropping on the player didn't reach them");
			helper.assertFalse(done(helper, aside, "spider_nest_drop"), "the drop reached a player it didn't drop on");
		});
	}

	/**
	 * A Wither Captain is seen by a player 30 blocks away in the open, not by one 6 blocks away shut in stone, nor by one
	 * 34 blocks away in the open (past its boss bar's 32).
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:book_captain", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 40)
	public void aWitherCaptainIsSeenInTheOpenWithinItsBarRange(GameTestHelper helper) {
		WitherCaptain captain = CaptainGameTest.captain(helper, 4.5, FIELD_TOP, 4.5);
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(9, 8, 3), new BlockPos(11, 10, 5))) {
			helper.setBlock(pos, Blocks.STONE);
		}
		helper.setBlock(10, 8, 4, Blocks.AIR);
		helper.setBlock(10, 9, 4, Blocks.AIR);
		ServerPlayer open = mock(helper, helper.absoluteVec(new Vec3(4.5, FIELD_TOP, 4.5 + CaptainTuning.BOSS_BAR_RANGE - 2.0)));
		ServerPlayer walled = mock(helper, helper.absoluteVec(new Vec3(10.5, FIELD_TOP, 4.5)));
		ServerPlayer far = mock(helper, helper.absoluteVec(new Vec3(4.5 + CaptainTuning.BOSS_BAR_RANGE + 2.0, FIELD_TOP, 4.5)));
		helper.runAfterDelay(25, () -> {
			helper.assertTrue(captain.bossBarPlayers().contains(walled), "the walled-in player is in its bar range");
			helper.assertTrue(done(helper, open, "wither_captain_seen"), "not seen from 30 blocks in the open");
			helper.assertFalse(done(helper, walled, "wither_captain_seen"), "seen through stone");
			helper.assertFalse(done(helper, far, "wither_captain_seen"), "seen from 34 blocks, past its bar range");
			helper.succeed();
		});
	}

	private static ServerPlayer mock(GameTestHelper helper, Vec3 at) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		return player;
	}

	private static boolean done(GameTestHelper helper, ServerPlayer player, String event) {
		AdvancementHolder holder = helper.getLevel().getServer().getAdvancements()
				.get(Identifier.fromNamespaceAndPath("bubbas_reworked_mobs-test", "event/" + event));
		helper.assertTrue(holder != null, "no test advancement event/" + event);
		return player.getAdvancements().getOrStartProgress(holder).isDone();
	}
}
