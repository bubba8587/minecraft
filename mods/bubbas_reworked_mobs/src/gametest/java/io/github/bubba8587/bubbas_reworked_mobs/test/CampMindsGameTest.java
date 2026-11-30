// dte:C1,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampMemberMind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPatrolGoal;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import io.github.bubba8587.shared.test.MobTrace;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Camp minds' action tests (specs/monster-camps/minds.md, specs/mob-behavior.md "Checking"): a camp member walking
 * home, walled off from home, and a patrol member left alone. Milestone.
 */
public class CampMindsGameTest {
	/** Home at one end of the camp field, the member 37 blocks away at the other: past the 32-block leash. */
	static final BlockPos HOME = new BlockPos(16, 8, 3);
	static final BlockPos LURED = new BlockPos(16, 8, 40);

	/** A camp zombie with a home, as the roster makes them (no post: the surface leash). */
	static Zombie campZombie(GameTestHelper helper, BlockPos at, BlockPos home) {
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, at);
		zombie.addTag(CampTuning.CAMP_TAG);
		zombie.setHomeTo(helper.absolutePos(home), 4);
		zombie.setPersistenceRequired();
		return zombie;
	}

	static CampMemberMind.@Nullable State state(Mob mob) {
		CampMemberMind mind = CampMemberMind.of(mob);
		return mind == null ? null : mind.state();
	}

	static boolean settling(Mob mob) {
		CampMemberMind mind = CampMemberMind.of(mob);
		return mind != null && mind.settling();
	}

	/** A survival player whose game mode can change later, cleaned up when the test ends. */
	static ServerPlayer player(GameTestHelper helper, Vec3 at) {
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		Vec3 abs = helper.absoluteVec(at);
		player.snapTo(abs.x, abs.y, abs.z, 180.0F, 0.0F);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 60, 2, false, false));
		return player;
	}

	/**
	 * Lured past the leash, a camp zombie walks home ignoring the player; hit, it turns and fights within a second and
	 * lands a blow; once the player is no foe (creative), it walks home again within a second.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, maxTicks = 400)
	public void hitWhileWalkingHomeFightsBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Zombie zombie = campZombie(helper, LURED, HOME);
		ServerPlayer player = player(helper, new Vec3(16.5, 8.0, 42.5));
		long[] at = new long[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.WALKING_HOME && !settling(zombie),
						"lured 37 blocks from home, it walks home: " + MobTrace.minds(zombie)))
				.thenExecute(() -> {
					helper.assertTrue(zombie.getTarget() == null, "walking home, it has no target");
					player.setHealth(player.getMaxHealth());
					zombie.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.FIGHTING_BACK && zombie.getTarget() == player,
						"hit while walking home, it turns on the player: " + MobTrace.minds(zombie)))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - at[0] <= 20, "fights back within a second, took " + (helper.getTick() - at[0]) + " ticks"))
				.thenWaitUntil(() -> helper.assertTrue(player.getHealth() < player.getMaxHealth(), "it lands a blow: " + MobTrace.minds(zombie)))
				.thenExecute(() -> {
					player.setGameMode(GameType.CREATIVE);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.WALKING_HOME && zombie.getTarget() == null,
						"with the player no foe, it walks home again: " + MobTrace.minds(zombie)))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - at[0] <= 20, "lets go within a second, took " + (helper.getTick() - at[0]) + " ticks"))
				.thenSucceed();
	}

	/**
	 * Walled off from home (glass all round it), a camp zombie gives up within about 5 s of walking (stranded, well
	 * inside its 60 s limit), stays put for its stranded time, then tries again.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, maxTicks = 900)
	public void walledOffFromHomeGivesUp(GameTestHelper helper) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx != 0 || dz != 0) {
					for (int y = 8; y <= 10; y++) {
						helper.setBlock(LURED.offset(dx, y - LURED.getY(), dz), Blocks.GLASS);
					}
				}
			}
		}
		TestCleanup.whenDone(helper, () -> CampsGameTest.resetField(helper));
		Zombie zombie = campZombie(helper, LURED, HOME);
		long[] at = new long[1];
		int giveUp = CampTuning.LET_GO_BEAT + CampTuning.WALK_HOME_TRIES * CampTuning.WALK_HOME_REPATH + 40;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.WALKING_HOME, "it sets off home: " + MobTrace.minds(zombie)))
				.thenExecute(() -> at[0] = helper.getTick())
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.STRANDED, "walled off, it gives up: " + MobTrace.minds(zombie)))
				.thenExecute(() -> {
					long took = helper.getTick() - at[0];
					helper.assertTrue(took <= giveUp, "gives up within " + giveUp + " ticks of walking, took " + took + ": " + MobTrace.minds(zombie));
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.WALKING_HOME, "after its stranded time it tries again: " + MobTrace.minds(zombie)))
				.thenExecute(() -> {
					long took = helper.getTick() - at[0];
					helper.assertTrue(took >= CampTuning.STRANDED_TICKS - 2 && took <= CampTuning.STRANDED_TICKS + 15,
							"tries again after " + CampTuning.STRANDED_TICKS + " ticks stranded, took " + took);
				})
				.thenSucceed();
	}

	/** A camp patrol member found by its tags and its patrol goal. */
	static Zombie patrolZombie(GameTestHelper helper, Vec3 absolute, boolean leader) {
		Zombie zombie = EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		zombie.snapTo(absolute.x, absolute.y, absolute.z, 0.0F, 0.0F);
		helper.getLevel().addFreshEntity(zombie);
		zombie.addTag(CampTuning.PATROL_TAG);
		zombie.addTag(CampTuning.PATROL_TAG + ":" + 4242L);
		if (leader) {
			zombie.addTag(CampTuning.PATROL_LEADER_TAG);
		}
		zombie.setPersistenceRequired();
		return zombie;
	}

	static CampPatrolGoal.@Nullable State patrolState(Mob mob) {
		for (var goal : mob.getGoalSelector().getAvailableGoals()) {
			if (goal.getGoal() instanceof CampPatrolGoal patrol) {
				return patrol.state();
			}
		}
		return null;
	}

	/**
	 * A patrol leader with no companion near goes alone (it no longer stops for life); once one is back beside it, it
	 * patrols again when its alone time is up and hands its step to the companion.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:patrol_walk", structure = CampsGameTest.FIELD, maxTicks = 700)
	public void aLonePatrolMemberPatrolsAgainLater(GameTestHelper helper) {
		Zombie leader = patrolZombie(helper, helper.absoluteVec(new Vec3(16.5, 8.0, 24.5)), true);
		Zombie[] follower = new Zombie[1];
		long[] at = new long[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(patrolState(leader) == CampPatrolGoal.State.ALONE, "with no companion, the leader goes alone: "
						+ MobTrace.minds(leader)))
				.thenExecute(() -> {
					at[0] = helper.getTick();
					follower[0] = patrolZombie(helper, leader.position().add(2.0, 0.0, 0.0), false);
				})
				.thenIdle(CampTuning.PATROL_ALONE_TICKS / 2)
				.thenExecute(() -> helper.assertTrue(patrolState(leader) == CampPatrolGoal.State.ALONE, "alone is timed: it waits out its time"))
				.thenWaitUntil(() -> helper.assertTrue(patrolState(leader) != CampPatrolGoal.State.ALONE, "leaves alone: " + MobTrace.minds(leader)))
				.thenExecute(() -> {
					long took = helper.getTick() - at[0];
					helper.assertTrue(took <= CampTuning.PATROL_ALONE_TICKS + 2, "leaves alone within its limit, took " + took);
				})
				.thenWaitUntil(() -> helper.assertTrue(CampPatrolGoal.target(follower[0]) != null, "patrols again and hands its step on: " + MobTrace.minds(leader)))
				.thenSucceed();
	}
}
