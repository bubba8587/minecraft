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

	/** A camp zombie that drowns into a drowned stays a camp member: its camp tags (vanilla's) and its home (ours), and its mind runs. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 100)
	public void convertedMemberKeepsItsCampAndHome(GameTestHelper helper) {
		Zombie zombie = campZombie(helper, HOME, HOME);
		zombie.addTag(CampTuning.FLOOR_TAG + ":0");
		net.minecraft.world.entity.monster.zombie.Drowned drowned = zombie.convertTo(EntityTypes.DROWNED,
				net.minecraft.world.entity.ConversionParams.single(zombie, true, true), d -> {
				});
		helper.assertTrue(drowned != null, "converted");
		helper.assertTrue(drowned.entityTags().containsAll(zombie.entityTags()), "camp tags kept: " + drowned.entityTags());
		helper.assertTrue(drowned.hasHome() && drowned.getHomePosition().equals(helper.absolutePos(HOME)) && drowned.getHomeRadius() == 4,
				"home kept: " + drowned.hasHome() + " " + drowned.getHomePosition() + " r" + drowned.getHomeRadius());
		helper.succeedWhen(() -> helper.assertTrue(state(drowned) != null, "its camp mind runs: " + MobTrace.minds(drowned)));
	}

	/** Fighting back at player A, a camp zombie turns on player B when B hits it ("a hit from the other makes that one its foe"). */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 400)
	public void aHitFromASecondPlayerMakesThemTheFoe(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Zombie zombie = campZombie(helper, LURED, HOME);
		ServerPlayer a = player(helper, new Vec3(16.5, 8.0, 42.5));
		ServerPlayer b = player(helper, new Vec3(22.5, 8.0, 40.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.WALKING_HOME && !settling(zombie), "it walks home: " + MobTrace.minds(zombie)))
				.thenExecute(() -> zombie.hurtServer(level, level.damageSources().playerAttack(a), 1.0F))
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.FIGHTING_BACK && zombie.getTarget() == a,
						"hit by A, it fights A: " + MobTrace.minds(zombie)))
				.thenIdle(25) // past vanilla's half second of invulnerability after A's hit
				.thenExecute(() -> zombie.hurtServer(level, level.damageSources().playerAttack(b), 1.0F))
				.thenWaitUntil(() -> helper.assertTrue(zombie.getTarget() == b, "hit by B, it turns on B: " + zombie.getTarget() + " " + MobTrace.minds(zombie)))
				.thenSucceed();
	}

	/**
	 * Lured past the leash, a camp zombie walks home ignoring the player; hit, it turns and fights within a second and
	 * lands a blow; once the player is no foe (creative), it walks home again within a second.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 400)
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

	/** A camp zombie at LURED chasing a survival player who stands 4 blocks further from home (41.5 from it). */
	static Zombie chasingAtTheLeash(GameTestHelper helper, ServerPlayer[] player) {
		Zombie zombie = campZombie(helper, LURED, HOME);
		player[0] = player(helper, new Vec3(16.5, 8.0, 44.5));
		zombie.setTarget(player[0]);
		return zombie;
	}

	/** Head yaw minus the yaw from the mob to the player, in degrees (-180..180). */
	static float lookOff(Mob mob, ServerPlayer player) {
		double dx = player.getX() - mob.getX();
		double dz = player.getZ() - mob.getZ();
		float toward = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
		return net.minecraft.util.Mth.wrapDegrees(mob.getYHeadRot() - toward);
	}

	/**
	 * Chasing a player past its 32-block leash, a camp zombie stops at the edge and stares: no target, no steps, its
	 * head on the player after the beat, for 2-4 s; then it walks home.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 400)
	public void atItsLeashItStaresThenWalksHome(GameTestHelper helper) {
		ServerPlayer[] player = new ServerPlayer[1];
		Zombie zombie = chasingAtTheLeash(helper, player);
		long[] at = new long[1];
		Vec3[] from = new Vec3[1];
		String[] fault = new String[1];
		helper.onEachTick(() -> {
			if (state(zombie) != CampMemberMind.State.STARING || fault[0] != null) {
				return;
			}
			if (from[0] == null) {
				from[0] = zombie.position();
			}
			long in = helper.getTick() - at[0];
			if (zombie.getTarget() != null) {
				fault[0] = "staring, it has a target at " + in;
			} else if (Math.hypot(zombie.getX() - from[0].x, zombie.getZ() - from[0].z) > 0.5) {
				fault[0] = "staring, it walked " + Math.hypot(zombie.getX() - from[0].x, zombie.getZ() - from[0].z) + " blocks at " + in;
			} else if (in > CampTuning.STARE_BEAT + 10 && Math.abs(lookOff(zombie, player[0])) > 20.0F) {
				fault[0] = "staring, its head is " + lookOff(zombie, player[0]) + " degrees off the player at " + in;
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.STARING, "past its leash, it stops and stares: " + MobTrace.minds(zombie)))
				.thenExecute(() -> at[0] = helper.getTick())
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.WALKING_HOME, "after its stare, it walks home: " + MobTrace.minds(zombie)))
				.thenExecute(() -> {
					long took = helper.getTick() - at[0];
					helper.assertTrue(fault[0] == null, fault[0] + ": " + MobTrace.minds(zombie));
					helper.assertTrue(took >= CampTuning.STARE_MIN_TICKS - 1 && took <= CampTuning.STARE_MAX_TICKS + 1,
							"stares " + CampTuning.STARE_MIN_TICKS + "-" + CampTuning.STARE_MAX_TICKS + " ticks, took " + took);
					from[0] = zombie.position();
				})
				.thenWaitUntil(() -> helper.assertTrue(zombie.position().distanceTo(from[0]) > 5.0 && zombie.getTarget() == null,
						"it walks home, leaving the player alone: " + MobTrace.minds(zombie)))
				.thenSucceed();
	}

	/** Staring at the leash, a camp zombie chases again once the player steps back inside the leash (23.5 from home). */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 300)
	public void staringItChasesAPlayerWhoComesBack(GameTestHelper helper) {
		ServerPlayer[] player = new ServerPlayer[1];
		Zombie zombie = chasingAtTheLeash(helper, player);
		long[] at = new long[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.STARING && !settling(zombie), "it stares: " + MobTrace.minds(zombie)))
				.thenExecute(() -> {
					Vec3 back = helper.absoluteVec(new Vec3(16.5, 8.0, 26.5));
					player[0].teleportTo(back.x, back.y, back.z);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(state(zombie) == CampMemberMind.State.HOME && zombie.getTarget() == player[0],
						"the player back inside its leash, it chases again: " + MobTrace.minds(zombie)))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - at[0] <= 5, "chases within 5 ticks, took " + (helper.getTick() - at[0])))
				.thenExecuteAfter(60, () -> helper.assertTrue(state(zombie) == CampMemberMind.State.HOME && zombie.getTarget() == player[0]
						&& zombie.distanceTo(player[0]) < 10.0, "it keeps chasing the player homeward, no second stare: " + MobTrace.minds(zombie)))
				.thenSucceed();
	}

	/**
	 * Walled off from home (glass all round it), a camp zombie gives up within about 5 s of walking (stranded, well
	 * inside its 60 s limit), stays put for its stranded time, then tries again.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 900)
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
	@GameTest(environment = "bubbas_reworked_mobs-test:patrol_walk", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 700)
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

	/** A camp skeleton armed with a bow, at its spot with a home. */
	static Mob campSkeleton(GameTestHelper helper, BlockPos at, BlockPos home, int radius) {
		Mob skeleton = helper.spawn(EntityTypes.SKELETON, at);
		skeleton.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW));
		skeleton.addTag(CampTuning.CAMP_TAG);
		skeleton.setHomeTo(helper.absolutePos(home), radius);
		skeleton.setPersistenceRequired();
		return skeleton;
	}

	/**
	 * A ranged camp member at its 32-block leash keeps its target and shoots while staring without stepping further,
	 * then drops its target and walks home.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 400)
	public void rangedMemberShootsWhileStaringWithoutAdvancing(GameTestHelper helper) {
		Mob skeleton = campSkeleton(helper, LURED, HOME, 4);
		ServerPlayer player = player(helper, new Vec3(16.5, 8.0, 44.5));
		skeleton.setTarget(player);
		Vec3[] from = new Vec3[1];
		boolean[] drew = new boolean[1];
		String[] fault = new String[1];
		helper.onEachTick(() -> {
			if (state(skeleton) != CampMemberMind.State.STARING || fault[0] != null) {
				return;
			}
			if (from[0] == null) {
				from[0] = skeleton.position();
			}
			if (skeleton.getTarget() != player) {
				fault[0] = "dropped target while staring: " + skeleton.getTarget();
			} else if (skeleton.position().distanceTo(from[0]) > 0.5) {
				fault[0] = "stepped past its leash while staring: " + skeleton.position().distanceTo(from[0]);
			}
			if (skeleton.isUsingItem() || player.getHealth() < player.getMaxHealth()) {
				drew[0] = true;
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(state(skeleton) == CampMemberMind.State.STARING,
						"past its leash, the skeleton stares: " + MobTrace.minds(skeleton)))
				.thenWaitUntil(() -> helper.assertTrue(state(skeleton) == CampMemberMind.State.WALKING_HOME,
						"after staring, it walks home: " + MobTrace.minds(skeleton)))
				.thenExecute(() -> {
					helper.assertTrue(fault[0] == null, "while staring: " + fault[0]);
					helper.assertTrue(drew[0], "ranged member should draw or fire while staring");
					helper.assertTrue(skeleton.getTarget() == null, "walking home, it drops its target");
				})
				.thenSucceed();
	}

	/**
	 * A watchtower lookout hit from outside its 2-block home stays in HOME on its post, targets the shooter and fires
	 * back without walking off its tower.
	 */
	public void watchtowerLookoutHoldsItsPostWhenShot(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Mob lookout = campSkeleton(helper, HOME, HOME, 2);
		lookout.addTag(CampTuning.LOOKOUT_TAG);
		lookout.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
		ServerPlayer player = player(helper, new Vec3(16.5, 8.0, 13.5));
		Vec3[] post = { lookout.position() };
		boolean[] settled = new boolean[1];
		boolean[] drew = new boolean[1];
		String[] fault = new String[1];
		helper.onEachTick(() -> {
			if (fault[0] != null) {
				return;
			}
			if (state(lookout) != null && state(lookout) != CampMemberMind.State.HOME) {
				fault[0] = "left HOME when shot: " + state(lookout);
			} else if (settled[0] && lookout.position().distanceTo(post[0]) > 0.5) {
				fault[0] = "walked off its post: " + lookout.position().distanceTo(post[0]);
			}
			if (lookout.isUsingItem() || player.getHealth() < player.getMaxHealth()) {
				drew[0] = true;
			}
		});
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> lookout.hurtServer(level, level.damageSources().playerAttack(player), 1.0F))
				.thenIdle(20)
				.thenExecute(() -> {
					helper.assertTrue(lookout.position().distanceTo(post[0]) < 2.5, "the hit's knockback moved it " + lookout.position().distanceTo(post[0]));
					post[0] = lookout.position();
					settled[0] = true;
				})
				.thenIdle(60)
				.thenExecute(() -> {
					helper.assertTrue(fault[0] == null, "holding its post: " + fault[0]);
					helper.assertTrue(lookout.getTarget() == player, "lookout targets its shooter: " + MobTrace.minds(lookout));
					helper.assertTrue(drew[0], "lookout draws or fires back from its post");
				})
				.thenSucceed();
	}

	/**
	 * A Frostbite watchtower lookout throws Ice Balls at a player past vanilla's 16-block throw, within the lookout's
	 * 24, without leaving its post.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 300)
	public void frostbiteLookoutThrowsFromItsPost(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Mob lookout = helper.spawn(EntityTypes.FROSTBITE, HOME);
		lookout.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ICE_BALL));
		lookout.addTag(CampTuning.CAMP_TAG);
		lookout.addTag(CampTuning.LOOKOUT_TAG);
		lookout.setHomeTo(helper.absolutePos(HOME), 2);
		lookout.setPersistenceRequired();
		lookout.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(CampTuning.LOOKOUT_RANGE);
		ServerPlayer player = player(helper, new Vec3(16.5, 8.0, 23.5));
		Vec3 post = lookout.position();
		boolean[] threw = new boolean[1];
		String[] fault = new String[1];
		helper.onEachTick(() -> {
			if (fault[0] == null && lookout.position().distanceTo(post) > 0.5) {
				fault[0] = "walked off its post: " + lookout.position().distanceTo(post);
			}
			if (!level.getEntitiesOfClass(net.minecraft.world.entity.projectile.throwableitemprojectile.IceBall.class, lookout.getBoundingBox().inflate(32),
					ball -> ball.getOwner() == lookout).isEmpty()) {
				threw[0] = true;
			}
		});
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> lookout.setTarget(player))
				.thenIdle(120)
				.thenExecute(() -> {
					helper.assertTrue(player.distanceTo(lookout) > 16.0F, "the player stands past vanilla's throw: " + player.distanceTo(lookout));
					helper.assertTrue(fault[0] == null, "holding its post: " + fault[0]);
					helper.assertTrue(threw[0], "lookout throws Ice Balls from its post: " + MobTrace.minds(lookout));
				})
				.thenSucceed();
	}
}
