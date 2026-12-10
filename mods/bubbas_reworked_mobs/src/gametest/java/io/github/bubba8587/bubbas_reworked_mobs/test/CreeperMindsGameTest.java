// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.shared.test.PlayerInput;
import io.github.bubba8587.shared.test.PlayerInput.Keys;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperMind;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperMind.State;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperPillar;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperTuning;
import io.github.bubba8587.shared.test.MobTrace;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Creeper minds' action tests (specs/creepers/minds.md, specs/mob-behavior.md "Checking"): losing its target from every
 * acting state, a hit or a look mid-build, backing off in the open without zig-zagging. Milestone.
 */
public class CreeperMindsGameTest {
	/** The states a watching creeper acts in (LEAVE keeps leaving without its target, by design). */
	static final State[] ACTING = {State.WATCH, State.SEEK, State.APPROACH, State.FLEE, State.HIDE, State.OPEN, State.BACK_OFF, State.CLOSE_IN, State.BUILD, State.HISS};

	static CreeperMind mind(Creeper creeper) {
		return CreeperAccess.mind(creeper);
	}

	/** A connected player whose game mode can change, removed when the test ends. */
	static ServerPlayer player(GameTestHelper helper, Vec3 at, float yRot) {
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		Vec3 abs = helper.absoluteVec(at);
		player.snapTo(abs.x, abs.y, abs.z, yRot, 0.0F);
		player.setYHeadRot(yRot);
		player.setOnGround(true);
		return player;
	}

	private static void removeIfThere(GameTestHelper helper, ServerPlayer player) {
		if (helper.getLevel().getServer().getPlayerList().getPlayer(player.getUUID()) != null) {
			TestPlayers.remove(helper, player);
		}
	}

	/**
	 * For each acting state: a creeper watching a fresh player is put in it, the player does {@code action}, and within
	 * a second the creeper lets go of them (IDLE).
	 */
	private static void eachStateLetsGo(GameTestHelper helper, String what, BiConsumer<GameTestHelper, ServerPlayer> action) {
		Creeper creeper = CreeperGameTest.creeper(helper, 12.5, 8.5, true);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		CreeperMind mind = mind(creeper);
		GameTestSequence sequence = helper.startSequence();
		ServerPlayer[] player = new ServerPlayer[1];
		long[] at = new long[1];
		TestCleanup.whenDone(helper, () -> {
			if (player[0] != null) {
				removeIfThere(helper, player[0]);
			}
		});
		for (State state : ACTING) {
			sequence.thenExecute(() -> {
				player[0] = TestPlayers.connected(helper, GameType.SURVIVAL);
				Vec3 abs = helper.absoluteVec(new Vec3(12.5, 1.0, 2.5));
				player[0].snapTo(abs.x, abs.y, abs.z, 0.0F, 0.0F);
				mind.watch(player[0], helper.getLevel().getGameTime());
			})
					.thenExecuteAfter(2, () -> {
						mind.phases().go(state, "test");
						action.accept(helper, player[0]);
						at[0] = helper.getTick();
					})
					.thenWaitUntil(() -> helper.assertTrue(mind.is(State.IDLE) && mind.watched() == null,
							"in " + state + ", the player " + what + ": it should let go: " + MobTrace.minds(creeper)))
					.thenExecute(() -> {
						long took = helper.getTick() - at[0];
						helper.assertTrue(took <= 20, "in " + state + " it let go of a player who " + what + " after " + took + " ticks");
						removeIfThere(helper, player[0]);
					});
		}
		sequence.thenExecute(creeper::discard).thenSucceed();
	}

	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_target_gone", structure = CreeperGameTest.FIELD, maxTicks = 400)
	public void everyStateLetsGoOfAPlayerWhoLogsOut(GameTestHelper helper) {
		eachStateLetsGo(helper, "logs out", TestPlayers::remove);
	}

	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_target_spectator", structure = CreeperGameTest.FIELD, maxTicks = 400)
	public void everyStateLetsGoOfASpectator(GameTestHelper helper) {
		eachStateLetsGo(helper, "goes spectator", (h, p) -> p.setGameMode(GameType.SPECTATOR));
	}

	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_target_far", structure = CreeperGameTest.FIELD, maxTicks = 400)
	public void everyStateLetsGoOfAPlayerWhoWalksAway(GameTestHelper helper) {
		eachStateLetsGo(helper, "walks 40 blocks off", (h, p) -> p.snapTo(p.getX(), p.getY(), p.getZ() - 40.0, 0.0F, 0.0F));
	}

	// --- pillars --------------------------------------------------------------------------------------

	private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();

	/** Grass over dirt across the whole field (y 0 and -1). */
	static void grassField(GameTestHelper helper) {
		for (int x = 0; x < 24; x++) {
			for (int z = 0; z < 16; z++) {
				helper.setBlock(new BlockPos(x, -1, z), Blocks.DIRT);
				helper.setBlock(new BlockPos(x, 0, z), GRASS);
			}
		}
	}

	/** Floor cells (y 0) that are air, and blocks standing on the floor (y 1). */
	static int[] dentsAndBlocks(GameTestHelper helper) {
		int dents = 0;
		int blocks = 0;
		for (int x = 0; x < 24; x++) {
			for (int z = 0; z < 16; z++) {
				if (helper.getBlockState(new BlockPos(x, 0, z)).isAir()) {
					dents++;
				}
				if (!helper.getBlockState(new BlockPos(x, 1, z)).isAir()) {
					blocks++;
				}
			}
		}
		return new int[] {dents, blocks};
	}

	/** Hit while carrying its first block: the job stops, the block goes back in its dent, and it watches again. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_build_hit", structure = CreeperGameTest.FIELD, maxTicks = 600)
	public void hitMidBuildPutsTheBlockBack(GameTestHelper helper) {
		grassField(helper);
		Creeper creeper = CreeperGameTest.creeper(helper, 14.5, 8.5, true);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		ServerPlayer player = player(helper, new Vec3(1.5, 1.0, 8.5), 90.0F);
		ServerLevel level = helper.getLevel();
		CreeperMind mind = mind(creeper);
		helper.onEachTick(() -> mind.watch(player, level.getGameTime()));
		long[] at = new long[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(creeper.hasAttached(CreeperPillar.CARRIED), "no cover: it should dig a block: " + MobTrace.minds(creeper)))
				.thenExecute(() -> {
					player.setYRot(90.0F);
					player.setYHeadRot(90.0F);
					creeper.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(!creeper.hasAttached(CreeperPillar.CARRIED) && !mind.is(State.BUILD), "hit mid-build, it stops: " + MobTrace.minds(creeper)))
				.thenExecute(() -> {
					helper.assertTrue(helper.getTick() - at[0] <= 20, "it stops within a second, took " + (helper.getTick() - at[0]));
					int[] counts = dentsAndBlocks(helper);
					helper.assertTrue(counts[0] == 0 && counts[1] == 0, "the block goes back in its dent: " + counts[0] + " dents, " + counts[1] + " blocks up");
					creeper.discard();
				})
				.thenSucceed();
	}

	/**
	 * Looked at mid-build (the player can see it): it freezes and stares for up to 3 s, then sets its block down beside
	 * itself and backs off, and doesn't start digging again while looked at.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_build_caught", structure = CreeperGameTest.FIELD, maxTicks = 700)
	public void caughtMidBuildFreezesThenDropsTheBlockAndBacksOff(GameTestHelper helper) {
		grassField(helper);
		Creeper creeper = CreeperGameTest.creeper(helper, 14.5, 8.5, true);
		ServerPlayer player = player(helper, new Vec3(1.5, 1.0, 8.5), 180.0F);
		ServerLevel level = helper.getLevel();
		CreeperMind mind = mind(creeper);
		boolean[] looking = {false};
		helper.onEachTick(() -> {
			mind.watch(player, level.getGameTime());
			if (looking[0]) {
				Vec3 to = creeper.getEyePosition().subtract(player.getEyePosition());
				float yaw = (float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F;
				player.setYRot(yaw);
				player.setYHeadRot(yaw);
				player.setXRot(0.0F);
			}
		});
		long[] at = new long[1];
		Vec3[] frozenAt = new Vec3[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(creeper.hasAttached(CreeperPillar.CARRIED), "no cover: it should dig a block: " + MobTrace.minds(creeper)))
				.thenExecute(() -> looking[0] = true)
				.thenWaitUntil(() -> helper.assertTrue(stage(creeper) == CreeperPillar.Stage.CAUGHT, "looked at, it freezes: " + MobTrace.minds(creeper)))
				.thenExecute(() -> {
					at[0] = helper.getTick();
					frozenAt[0] = creeper.position();
				})
				.thenExecuteAfter(CreeperTuning.PILLAR_CAUGHT_TICKS / 2, () -> {
					helper.assertTrue(creeper.position().distanceTo(frozenAt[0]) < 0.3, "frozen, it stands still, moved " + creeper.position().distanceTo(frozenAt[0]));
					helper.assertTrue(creeper.hasAttached(CreeperPillar.CARRIED), "still holding its block while frozen");
				})
				.thenWaitUntil(() -> helper.assertTrue(!creeper.hasAttached(CreeperPillar.CARRIED), "after up to 3 s it drops its block: " + MobTrace.minds(creeper)))
				.thenExecute(() -> {
					long took = helper.getTick() - at[0];
					helper.assertTrue(took <= CreeperTuning.PILLAR_CAUGHT_TICKS + 5, "drops it within 3 s, took " + took);
					int[] counts = dentsAndBlocks(helper);
					helper.assertTrue(counts[0] == 1 && counts[1] == 1, "the block is set down as a block beside it: " + counts[0] + " dents, " + counts[1] + " blocks up");
					helper.assertTrue(mind.is(State.BACK_OFF), "and it backs off: " + MobTrace.minds(creeper));
					frozenAt[0] = creeper.position();
				})
				.thenExecuteAfter(60, () -> {
					helper.assertTrue(creeper.distanceTo(player) > frozenAt[0].distanceTo(player.position()), "it backed away from the player");
					helper.assertTrue(!creeper.hasAttached(CreeperPillar.CARRIED), "looked at, it doesn't dig again");
					creeper.discard();
				})
				.thenSucceed();
	}

	static CreeperPillar.Stage stage(Creeper creeper) {
		for (var goal : creeper.getGoalSelector().getAvailableGoals()) {
			if (goal.getGoal() instanceof io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperWatchGoal watch) {
				return watch.pillarStage();
			}
		}
		return null;
	}

	// --- the open ---------------------------------------------------------------------------------------

	/** A 32 x 48 grass field, ground at y 8. */
	static final String WIDE = "bubbas_reworked_mobs-test:camp_field";

	/**
	 * The scene of the open-ground trace: no cover, a player 8 blocks off facing away walks slowly backwards at the
	 * creeper (1.8 blocks a second, not enough to make it run), so it is well inside 10 blocks by the time it takes the
	 * open-ground stance.
	 */
	static Creeper openGroundScene(GameTestHelper helper, ServerPlayer[] player, int walkTicks) {
		Creeper creeper = helper.spawn(EntityTypes.CREEPER, new Vec3(16.5, 8.0, 14.5));
		creeper.setPersistenceRequired();
		player[0] = player(helper, new Vec3(16.5, 8.0, 6.5), 180.0F);
		// walks backwards at it drawing a bow
		player[0].setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW));
		player[0].startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
		mind(creeper).watch(player[0], helper.getLevel().getGameTime());
		int[] tick = {0};
		helper.onEachTick(() -> {
			if (tick[0]++ < walkTicks) {
				PlayerInput.tick(player[0], Keys.BACK);
			}
		});
		return creeper;
	}

	/**
	 * In the open, a player walks at it drawing a bow (too slow to make it run): it backs off in clean steps (one spot each, kept till reached) and
	 * holds between them; it never zig-zags (no turn over 60 degrees inside a step).
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_open_backoff", structure = WIDE, maxTicks = 400)
	public void backsOffInTheOpenWithoutZigZagging(GameTestHelper helper) {
		ServerPlayer[] player = new ServerPlayer[1];
		Creeper creeper = openGroundScene(helper, player, 250);
		CreeperMind mind = mind(creeper);
		List<Vec3> samples = new ArrayList<>();
		int[] turns = {0};
		int[] steps = {0};
		State[] last = {State.IDLE};
		helper.onEachTick(() -> {
			if (mind.is(State.BACK_OFF) && last[0] != State.BACK_OFF) {
				steps[0]++;
				samples.clear();
			}
			last[0] = mind.state();
			if (!mind.is(State.BACK_OFF) || mind.settling() || helper.getTick() % 4 != 0) {
				return;
			}
			samples.add(creeper.position());
			int n = samples.size();
			if (n >= 3) {
				Vec3 a = samples.get(n - 2).subtract(samples.get(n - 3));
				Vec3 b = samples.get(n - 1).subtract(samples.get(n - 2));
				if (a.horizontalDistance() > 0.3 && b.horizontalDistance() > 0.3) {
					double cos = (a.x * b.x + a.z * b.z) / (a.horizontalDistance() * b.horizontalDistance());
					if (cos < 0.5) {
						turns[0]++;
					}
				}
			}
		});
		helper.runAtTickTime(320, () -> {
			helper.assertTrue(steps[0] >= 2, "it should have backed off more than once, " + steps[0] + " steps: " + MobTrace.minds(creeper));
			helper.assertTrue(turns[0] <= 1, "it zig-zagged: " + turns[0] + " sharp turns inside " + steps[0] + " steps back");
			String minds = MobTrace.minds(creeper);
			helper.assertTrue(!minds.contains("can't reach its step back"), "on flat open ground every step back it picks is walkable: " + minds);
			double distance = creeper.distanceTo(player[0]);
			helper.assertTrue(distance >= CreeperTuning.COMFORT_DISTANCE - CreeperTuning.BACKOFF_MARGIN - 1.0 && distance <= CreeperTuning.FLEE_ESCAPE_DISTANCE + 2.0,
					"it keeps about " + CreeperTuning.COMFORT_DISTANCE + " off, at " + distance + ": " + MobTrace.minds(creeper));
			creeper.discard();
			helper.succeed();
		});
	}
}
