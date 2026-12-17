// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.shared.test.PlayerInput;
import io.github.bubba8587.shared.test.PlayerInput.Keys;
import java.util.HashMap;
import java.util.Map;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CoverFinder;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperMind;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperPillar;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperTuning;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.WatcherSpawning;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.look.CreeperSkins;
import io.github.bubba8587.bubbas_reworked_mobs.test.mixin.CreeperAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * The nervous-watcher creeper (specs/creepers/README.md). Each test has its own environment so its batch is alone (a
 * creeper notices anything moving within 16 blocks). Meter tests use a no-AI creeper: its senses and meter tick
 * in Creeper#tick regardless, so the numbers are exact; hiss and watching tests need its goals.
 * Players move with Entity#move once a tick at vanilla speeds (walk 0.216, sprint 0.28).
 */
public class CreeperGameTest {
	static final String FIELD = "bubbas_reworked_mobs-test:hearing_field";
	private static final float EAST = -90.0F;
	private static final float WEST = 90.0F;

	static Creeper creeper(GameTestHelper helper, double x, double z, boolean ai) {
		Creeper creeper = helper.spawn(EntityTypes.CREEPER, new Vec3(x, 1.0, z));
		creeper.setNoAi(!ai);
		creeper.setPersistenceRequired();
		return creeper;
	}

	/**
	 * Midnight, clear sky, right now. The night test environments set the clock at batch start, but these spawn tests
	 * still saw daylight-level sky light (12) now and then (rain, or the clock not applied yet); spawning needs dark.
	 */
	static void forceNight(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		level.getServer().clockManager().setTotalTicks(
				level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK).getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD), 18000L);
		level.getServer().setWeatherParameters(12000, 0, false, false);
		level.updateSkyBrightness();
	}

	private static CreeperMind mind(Creeper creeper) {
		return CreeperAccess.mind(creeper);
	}

	private static void hit(GameTestHelper helper, Creeper creeper, ServerPlayer player) {
		ServerLevel level = helper.getLevel();
		creeper.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
	}

	// --- startle meter ------------------------------------------------------------------------------

	/** One hit fills the meter partway and it calms down; three hits in a row light the hiss. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_meter", structure = FIELD, maxTicks = 380)
	public void hitsFillTheMeterAndItDrains(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, false);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 11.5);
		helper.runAtTickTime(2, () -> {
			hit(helper, creeper, player);
			float meter = mind(creeper).meter();
			helper.assertTrue(meter > CreeperTuning.ATTACK_POINTS - 2 && meter <= CreeperTuning.ATTACK_POINTS, "one hit should add ~" + CreeperTuning.ATTACK_POINTS + ", got " + meter);
		});
		helper.runAtTickTime(14, () -> hit(helper, creeper, player));
		helper.runAtTickTime(14 + 250, () -> helper.assertTrue(mind(creeper).meter() > 0.0F,
				"two hits should still linger after 13 s, meter " + mind(creeper).meter()));
		helper.runAtTickTime(14 + 320, () -> helper.assertTrue(mind(creeper).meter() == 0.0F && !mind(creeper).isFusing(),
				"two hits should calm down within ~16 s, meter " + mind(creeper).meter()));
		helper.runAtTickTime(340, () -> hit(helper, creeper, player));
		helper.runAtTickTime(352, () -> {
			hit(helper, creeper, player);
			helper.assertTrue(!mind(creeper).isFusing(), "two hits shouldn't light it yet, meter " + mind(creeper).meter());
		});
		helper.runAtTickTime(364, () -> {
			hit(helper, creeper, player);
			helper.assertTrue(mind(creeper).isFusing(), "three hits in a row should fill it, meter " + mind(creeper).meter());
			creeper.discard();
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/** Walking right past (2 blocks) doesn't startle it; sprinting past does. Same rule for anyone (B18). */
	public void sprintingNearbyStartlesWalkingDoesNot(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, false);
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 10.5);
		float[] peak = {0.0F, 0.0F};
		int[] tick = {0};
		helper.onEachTick(() -> {
			tick[0]++;
			if (tick[0] <= 70) {
				PlayerInput.face(player, EAST);
				PlayerInput.tick(player, Keys.WALK);
				peak[0] = Math.max(peak[0], mind(creeper).meter());
			} else if (tick[0] <= 125) {
				PlayerInput.face(player, WEST);
				PlayerInput.tick(player, Keys.SPRINT);
				peak[1] = Math.max(peak[1], mind(creeper).meter());
			} else if (tick[0] == 126) {
				helper.assertTrue(peak[0] == 0.0F, "walking past shouldn't startle it, peak " + peak[0]);
				helper.assertTrue(peak[1] >= 3 * CreeperTuning.FAST_MOVE_POINTS, "sprinting past should startle it, peak " + peak[1]);
				helper.assertTrue(mind(creeper).watched() == player, "it should be watching the player");
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** A projectile flying past within 2 blocks is a near-miss (owner C4); one far off isn't. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_near_miss", structure = FIELD, maxTicks = 40)
	public void nearMissesStartle(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, false);
		helper.runAtTickTime(2, () -> {
			Snowball far = new Snowball(helper.getLevel(), helper.absoluteVec(new Vec3(2.5, 2.0, 1.0)).x, helper.absoluteVec(new Vec3(2.5, 2.0, 1.0)).y,
					helper.absoluteVec(new Vec3(2.5, 2.0, 1.0)).z, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SNOWBALL));
			far.setDeltaMovement(1.5, 0.0, 0.0);
			far.setNoGravity(true);
			helper.getLevel().addFreshEntity(far);
			Vec3 at = helper.absoluteVec(new Vec3(2.5, 2.0, 7.5));
			Snowball close = new Snowball(helper.getLevel(), at.x, at.y, at.z, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SNOWBALL));
			close.setDeltaMovement(1.5, 0.0, 0.0);
			close.setNoGravity(true);
			helper.getLevel().addFreshEntity(close);
		});
		helper.runAtTickTime(20, () -> {
			float meter = mind(creeper).meter();
			helper.assertTrue(meter > CreeperTuning.NEAR_MISS_POINTS - 10 && meter <= CreeperTuning.NEAR_MISS_POINTS,
					"one near-miss (and not the far one) should count, meter " + meter);
			creeper.discard();
			helper.succeed();
		});
	}

	/**
	 * Bug: vertical movement added into the speed and a cutoff just above a walk made a walking jump, and walking with
	 * Speed I, count as fast. Neither startles it now; a sprint still does.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_jump", structure = FIELD, maxTicks = 200)
	public void walkingJumpsAndSpeedIDontStartle(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, false);
		ServerPlayer jumper = TestPlayers.survivalAt(helper, 6.5, 10.5);
		ServerPlayer quick = TestPlayers.survivalAt(helper, 6.5, 6.5);
		quick.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 30, 0, false, false));
		float[] peak = {0.0F};
		int[] tick = {0};
		helper.onEachTick(() -> {
			tick[0]++;
			if (tick[0] <= 56) {
				// walking jumps (jump held) and a Speed I walk, there and back
				PlayerInput.face(jumper, tick[0] <= 28 ? EAST : WEST);
				PlayerInput.tick(jumper, Keys.WALK_JUMP);
				PlayerInput.face(quick, tick[0] <= 28 ? EAST : WEST);
				PlayerInput.tick(quick, Keys.WALK);
				peak[0] = Math.max(peak[0], mind(creeper).meter());
			} else if (tick[0] <= 100) {
				PlayerInput.face(quick, tick[0] <= 78 ? EAST : WEST);
				PlayerInput.tick(quick, Keys.SPRINT);
			} else if (tick[0] == 101) {
				helper.assertTrue(peak[0] == 0.0F, "a walking jump and a Speed I walk shouldn't startle it, peak " + peak[0]);
				helper.assertTrue(mind(creeper).meter() >= 3 * CreeperTuning.FAST_MOVE_POINTS, "a Speed I sprint should, meter " + mind(creeper).meter());
				creeper.discard();
				TestPlayers.remove(helper, jumper);
				TestPlayers.remove(helper, quick);
				helper.succeed();
			}
		});
	}

	/** Bug: an arrow that struck it had already counted as a near-miss flying in (65 points). It counts once: the hit's 40. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_arrow", structure = FIELD, maxTicks = 60)
	public void anArrowThatHitsCountsOnce(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, false);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 8.5, -90.0F);
		helper.runAtTickTime(3, () -> {
			var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(helper.getLevel(), player, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
			Vec3 middle = creeper.position().add(0.0, creeper.getBbHeight() / 2.0, 0.0);
			arrow.setPos(middle.x - 6.0, middle.y, middle.z);
			arrow.setDeltaMovement(1.5, 0.0, 0.0);
			arrow.setNoGravity(true);
			helper.getLevel().addFreshEntity(arrow);
		});
		helper.runAtTickTime(25, () -> {
			helper.assertTrue(creeper.getHealth() < creeper.getMaxHealth(), "the arrow should have struck it");
			float meter = mind(creeper).meter();
			helper.assertTrue(meter > CreeperTuning.ATTACK_POINTS - 8 && meter <= CreeperTuning.ATTACK_POINTS,
					"one arrow that strikes counts as one hit (~" + CreeperTuning.ATTACK_POINTS + "), meter " + meter);
			creeper.discard();
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/** Bug: a creeper's blast startled every creeper it hurt (+40, chain reactions). Creepers never startle each other. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_blast", structure = FIELD, maxTicks = 80)
	public void aCreepersBlastDoesntStartleAnother(GameTestHelper helper) {
		Creeper bomb = creeper(helper, 10.5, 8.5, false);
		Creeper other = creeper(helper, 14.5, 8.5, false);
		other.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		other.setHealth(100.0F);
		helper.runAtTickTime(2, bomb::ignite);
		helper.succeedWhen(() -> {
			helper.assertTrue(bomb.isRemoved(), "the lit creeper should have gone off");
			helper.assertTrue(other.getHealth() < other.getMaxHealth(), "the blast should have hurt the other one");
			helper.assertTrue(mind(other).meter() == 0.0F && !mind(other).isFusing(), "another creeper's blast shouldn't startle it, meter " + mind(other).meter());
			other.discard();
		});
	}

	/**
	 * Bug: spawn data with custom fields skips finalizeSpawn, so those spawner creepers came out reworked. Every spawner
	 * mob loaded from spawn data stays vanilla (creeper, enderman, drowned); a command's stays reworked.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_spawner_data", structure = FIELD, maxTicks = 20)
	public void spawnerMobsWithCustomDataStayVanilla(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.0, 8.5));
		for (String id : new String[] {"creeper", "enderman", "drowned"}) {
			for (var reason : new net.minecraft.world.entity.EntitySpawnReason[] {net.minecraft.world.entity.EntitySpawnReason.SPAWNER,
					net.minecraft.world.entity.EntitySpawnReason.TRIAL_SPAWNER, net.minecraft.world.entity.EntitySpawnReason.COMMAND}) {
				net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
				tag.putString("id", "minecraft:" + id);
				tag.putBoolean("PersistenceRequired", true);
				var input = net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag);
				var entity = net.minecraft.world.entity.EntityType.loadEntityRecursive(input, level, reason, e -> {
					e.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
					return e;
				});
				helper.assertTrue(entity != null, "loaded a " + id);
				boolean vanilla = switch (entity) {
					case CreeperAccess c -> c.brm$isVanilla();
					case io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanAccess e -> e.brm$enderMind() == null;
					case io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedAccess d -> d.brm$isVanilla();
					default -> false;
				};
				boolean spawner = reason != net.minecraft.world.entity.EntitySpawnReason.COMMAND;
				helper.assertTrue(vanilla == spawner, "a " + id + " loaded for " + reason + " should be " + (spawner ? "vanilla" : "reworked"));
			}
		}
		helper.succeed();
	}

	/** Bug: the watch goal raised every creeper's path length to 32 for life, charged ones too. Charged creepers path vanilla's 16; a watcher paths 32 only while it watches. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_charged_path", structure = FIELD, maxTicks = 60)
	public void chargedCreepersPathLikeVanilla(GameTestHelper helper) {
		Creeper charged = creeper(helper, 6.5, 4.5, true);
		charged.getEntityData().set(CreeperAccessor.brmTest$powered(), true);
		Creeper watcher = creeper(helper, 18.5, 12.5, true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 8.5);
		helper.runAtTickTime(2, () -> mind(watcher).watch(player, helper.getLevel().getGameTime()));
		helper.runAtTickTime(20, () -> {
			float chargedLength = ((io.github.bubba8587.bubbas_reworked_mobs.test.mixin.PathNavigationAccessor) charged.getNavigation()).brmTest$requiredPathLength();
			float watcherLength = ((io.github.bubba8587.bubbas_reworked_mobs.test.mixin.PathNavigationAccessor) watcher.getNavigation()).brmTest$requiredPathLength();
			helper.assertTrue(chargedLength == CreeperTuning.VANILLA_PATH_LENGTH, "a charged creeper paths vanilla's 16, got " + chargedLength);
			helper.assertTrue(watcherLength == CreeperTuning.WATCH_PATH_LENGTH, "a watching creeper paths 32, got " + watcherLength);
			charged.discard();
			watcher.discard();
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/** Bug: a Fabricator's switched-off creeper still sensed and filled its meter, then woke up hissing. Switched off, nothing startles it. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_fabricator", structure = FIELD, maxTicks = 60)
	public void aSwitchedOffCreeperWakesCalm(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, true);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorMobs.deactivate(creeper);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 11.0);
		helper.startSequence()
				.thenExecuteAfter(3, () -> hit(helper, creeper, player))
				.thenExecuteAfter(11, () -> hit(helper, creeper, player))
				.thenExecuteAfter(11, () -> {
					hit(helper, creeper, player);
					helper.assertTrue(mind(creeper).meter() == 0.0F && !mind(creeper).isFusing(), "switched off, hits don't startle it, meter " + mind(creeper).meter());
					io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorMobs.wake(creeper);
				})
				.thenExecuteAfter(10, () -> {
					helper.assertTrue(!mind(creeper).isFusing() && creeper.getSwellDir() <= 0, "it wakes calm: " + mind(creeper).phases());
					creeper.discard();
					TestPlayers.remove(helper, player);
				})
				.thenSucceed();
	}

	/** Vanilla's fear of cats stays (B17): watching a player, a creeper with a cat beside it moves away from the cat. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_cat", structure = FIELD, maxTicks = 200)
	public void creepersStillFearCats(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, true);
		Mob cat = helper.spawn(EntityTypes.CAT, new Vec3(12.5, 1.0, 10.5));
		cat.setNoAi(true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 2.5, 8.5, -90.0F);
		helper.runAtTickTime(2, () -> mind(creeper).watch(player, helper.getLevel().getGameTime()));
		helper.succeedWhen(() -> {
			helper.assertTrue(creeper.distanceTo(cat) > 6.5, "it should move away from the cat, at " + creeper.distanceTo(cat));
			creeper.discard();
			cat.discard();
			TestPlayers.remove(helper, player);
		});
	}

	// --- the hiss -----------------------------------------------------------------------------------

	/** Puts the player {@code d} blocks from the creeper (toward +z, the field's open side), facing it. */
	static void besides(ServerPlayer player, Creeper creeper, double d) {
		player.snapTo(creeper.getX(), creeper.getY(), creeper.getZ() + d, 180.0F, 0.0F);
		player.setYHeadRot(180.0F);
	}

	/** Four of the player's snowballs flying past 1 block off the creeper's middle, all in one tick: a full meter, lit by near-misses. */
	static void nearMisses(GameTestHelper helper, Creeper creeper, ServerPlayer player) {
		Vec3 middle = creeper.position().add(0.0, creeper.getBbHeight() / 2.0, 0.0);
		for (int i = 0; i < 4; i++) {
			Snowball ball = new Snowball(helper.getLevel(), player, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SNOWBALL));
			ball.setPos(middle.x - 3.0 + i * 0.1, middle.y, middle.z + 1.0);
			ball.setDeltaMovement(1.5, 0.0, 0.0);
			ball.setNoGravity(true);
			helper.getLevel().addFreshEntity(ball);
		}
	}

	/**
	 * A full meter hisses (vanilla swell); lit by near-misses, the target sneaking defuses it, and so does backing out of
	 * range. A hit during the hiss stops a sneak defusing it, but backing out of range still works (vanilla).
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_fuse", structure = FIELD, maxTicks = 140)
	public void fullMeterHissesAndDefuses(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, true);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 13.0);
		long[] at = {0};
		helper.startSequence()
				.thenExecuteAfter(5, () -> nearMisses(helper, creeper, player))
				.thenWaitUntil(() -> helper.assertTrue(creeper.getSwellDir() > 0, "four near-misses should light the hiss, meter " + mind(creeper).meter()))
				.thenExecute(() -> {
					helper.assertTrue(mind(creeper).startler() == player, "the player's snowballs lit it");
					player.setShiftKeyDown(true);
				})
				.thenExecuteAfter(2, () -> {
					helper.assertTrue(!mind(creeper).isFusing() && creeper.getSwellDir() < 0, "sneaking should defuse it");
					helper.assertTrue(mind(creeper).meter() <= CreeperTuning.DEFUSED_METER, "defusing drops the meter");
					player.setShiftKeyDown(false);
				})
				.thenExecuteAfter(5, () -> {
					besides(player, creeper, 4.0);
					nearMisses(helper, creeper, player);
				})
				.thenWaitUntil(() -> helper.assertTrue(creeper.getSwellDir() > 0, "it should hiss again"))
				.thenExecute(() -> besides(player, creeper, CreeperTuning.DEFUSE_RANGE + 2.0))
				.thenExecuteAfter(3, () -> helper.assertTrue(!mind(creeper).isFusing() && creeper.getSwellDir() < 0, "backing out of range should defuse it"))
				.thenExecuteAfter(30, () -> {
					helper.assertTrue(creeper.isAlive(), "a defused creeper doesn't explode");
					besides(player, creeper, 3.5);
					nearMisses(helper, creeper, player);
				})
				.thenWaitUntil(() -> helper.assertTrue(creeper.getSwellDir() > 0, "it should hiss a third time"))
				.thenExecute(() -> {
					// Hit during the hiss: sneaking no longer saves you.
					hit(helper, creeper, player);
					player.setShiftKeyDown(true);
					at[0] = helper.getTick();
				})
				.thenExecuteAfter(10, () -> {
					helper.assertTrue(mind(creeper).isFusing() && creeper.getSwellDir() > 0, "a hit during the hiss means sneaking doesn't defuse it");
					player.setShiftKeyDown(false);
					besides(player, creeper, CreeperTuning.DEFUSE_RANGE + 2.0);
				})
				.thenExecuteAfter(3, () -> {
					helper.assertTrue(!mind(creeper).isFusing() && creeper.getSwellDir() < 0, "hit or not, backing out of range defuses it (vanilla)");
					creeper.discard();
					TestPlayers.remove(helper, player);
				})
				.thenSucceed();
	}

	/** Bug: the hit that lit the hiss counted as a hit during it, so a creeper lit the usual way (chase or hits, then one more hit) could never be defused. Lit by a hit, crouching saves you (a hit once it hisses is fullMeterHissesAndDefuses). */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_lit_by_hit", structure = FIELD, maxTicks = 80)
	public void aHissLitByAHitDefusesOnSneak(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, true);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 11.0);
		helper.startSequence()
				.thenExecuteAfter(3, () -> hit(helper, creeper, player))
				.thenExecuteAfter(11, () -> hit(helper, creeper, player))
				.thenExecuteAfter(11, () -> {
					hit(helper, creeper, player);
					helper.assertTrue(mind(creeper).isFusing(), "three hits light it, meter " + mind(creeper).meter());
					player.setShiftKeyDown(true);
				})
				.thenExecuteAfter(3, () -> {
					helper.assertTrue(!mind(creeper).isFusing() && creeper.getSwellDir() < 0, "lit by a hit 2.5 blocks off, crouching defuses it: " + mind(creeper).phases());
					creeper.discard();
					TestPlayers.remove(helper, player);
				})
				.thenSucceed();
	}

	/** Vanilla's other way out: hit during the hiss, sneaking no longer helps, but breaking its line of sight still defuses it. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_lit_by_hit", structure = FIELD, maxTicks = 100)
	public void aHissDefusesOutOfSightEvenWhenHit(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, true);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 11.0);
		helper.startSequence()
				.thenExecuteAfter(3, () -> hit(helper, creeper, player))
				.thenExecuteAfter(11, () -> hit(helper, creeper, player))
				.thenExecuteAfter(11, () -> {
					hit(helper, creeper, player);
					helper.assertTrue(mind(creeper).isFusing(), "three hits light it, meter " + mind(creeper).meter());
				})
				.thenExecuteAfter(11, () -> {
					hit(helper, creeper, player);
					player.setShiftKeyDown(true);
				})
				.thenExecuteAfter(2, () -> {
					helper.assertTrue(mind(creeper).isFusing() && creeper.getSwellDir() > 0, "hit while it hisses, sneaking doesn't defuse it: " + mind(creeper).phases());
					for (int x = 11; x <= 13; x++) {
						for (int y = 1; y <= 3; y++) {
							helper.setBlock(new BlockPos(x, y, 10), Blocks.STONE);
						}
					}
				})
				.thenExecuteAfter(3, () -> {
					helper.assertTrue(!mind(creeper).isFusing() && creeper.getSwellDir() < 0, "a wall between them defuses it (vanilla): " + mind(creeper).phases());
					creeper.discard();
					TestPlayers.remove(helper, player);
				})
				.thenSucceed();
	}

	/** Owner (archers, 2026-11-29): a hiss lit by an arrow from beyond 7 blocks still defuses, as in vanilla. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_archer", structure = FIELD, maxTicks = 80)
	public void aHissLitFromBeyondItsRangeDefuses(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 18.5, 8.5, true);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		ServerPlayer player = TestPlayers.survivalAt(helper, 6.5, 8.5, -90.0F);
		ServerLevel level = helper.getLevel();
		Runnable shoot = () -> {
			var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(level, player, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
			creeper.hurtServer(level, level.damageSources().arrow(arrow, player), 1.0F);
		};
		helper.startSequence()
				.thenExecuteAfter(3, shoot)
				.thenExecuteAfter(11, shoot)
				.thenExecuteAfter(11, shoot)
				.thenWaitUntil(() -> helper.assertTrue(!mind(creeper).isFusing() && mind(creeper).meter() <= CreeperTuning.DEFUSED_METER,
						"an archer 12 blocks off is out of range: the hiss defuses: " + mind(creeper).phases()))
				.thenExecute(() -> {
					helper.assertTrue(creeper.isAlive(), "it didn't explode");
					creeper.discard();
					TestPlayers.remove(helper, player);
				})
				.thenSucceed();
	}

	/** Bug: the hiss target switched mid-hiss to whatever startled it next (a running animal). Whoever lit it stays the one whose sneak defuses it. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_hiss_target", structure = FIELD, maxTicks = 100)
	public void theHissTargetStaysWhoeverLitIt(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, true);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 13.0);
		Mob cow = helper.spawn(EntityTypes.COW, new Vec3(8.5, 1.0, 6.5));
		cow.setNoAi(true);
		int[] runs = {0};
		helper.startSequence()
				.thenExecuteAfter(5, () -> nearMisses(helper, creeper, player))
				.thenWaitUntil(() -> helper.assertTrue(mind(creeper).isFusing(), "the near-misses light it"))
				.thenExecute(() -> helper.onEachTick(() -> {
					if (runs[0]++ < 16) {
						cow.move(MoverType.SELF, new Vec3(0.45, 0.0, 0.0));
					}
				}))
				.thenExecuteAfter(12, () -> {
					helper.assertTrue(mind(creeper).startler() == player, "a cow running past mid-hiss doesn't become the hiss target, got " + mind(creeper).startler());
					player.setShiftKeyDown(true);
				})
				.thenExecuteAfter(3, () -> {
					helper.assertTrue(!mind(creeper).isFusing(), "the player who lit it sneaks: it defuses");
					creeper.discard();
					cow.discard();
					TestPlayers.remove(helper, player);
				})
				.thenSucceed();
	}

	// --- blindness and charged ------------------------------------------------------------------------

	/** Blinded, it can't see motion: sprinting round it and hitting it do nothing. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_blind", structure = FIELD, maxTicks = 80)
	public void blindedCreeperIgnoresMotion(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, false);
		creeper.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, -1));
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 10.5);
		float[] peak = {0.0F};
		int[] tick = {0};
		helper.onEachTick(() -> {
			tick[0]++;
			if (tick[0] <= 55) {
				PlayerInput.face(player, EAST);
				PlayerInput.tick(player, Keys.SPRINT);
				peak[0] = Math.max(peak[0], mind(creeper).meter());
			} else if (tick[0] == 56) {
				hit(helper, creeper, player);
				peak[0] = Math.max(peak[0], mind(creeper).meter());
				helper.assertTrue(peak[0] == 0.0F, "a blind creeper shouldn't be startled, peak " + peak[0]);
				helper.assertTrue(mind(creeper).watched() == null, "a blind creeper watches nothing");
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** Charged creepers stay vanilla: they target a still player and swell when close; the meter stays empty; they path vanilla's 16 blocks. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_charged", structure = FIELD, maxTicks = 100)
	public void chargedCreeperStaysVanilla(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, true);
		creeper.getEntityData().set(CreeperAccessor.brmTest$powered(), true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 10.5);
		helper.succeedWhen(() -> {
			helper.assertTrue(creeper.getSwellDir() > 0, "a charged creeper should swell at a player 2 blocks away");
			helper.assertTrue(mind(creeper).meter() == 0.0F, "a charged creeper has no startle meter");
			float length = ((io.github.bubba8587.bubbas_reworked_mobs.test.mixin.PathNavigationAccessor) creeper.getNavigation()).brmTest$requiredPathLength();
			helper.assertTrue(length == CreeperTuning.VANILLA_PATH_LENGTH, "a charged creeper paths vanilla's 16 blocks, got " + length);
			creeper.discard();
			TestPlayers.remove(helper, player);
		});
	}

	// --- spawning ------------------------------------------------------------------------------------

	/**
	 * At night a player gets one watcher: behind cover (out of sight), outside their view, at a watching distance, already
	 * watching them; a second isn't placed while it's near. Vanilla's random creeper spawns are blocked.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_spawn", structure = FIELD, maxTicks = 200)
	public void watcherSpawnsBehindCoverOutOfViewAndSpacedOut(GameTestHelper helper) {
		forceNight(helper);
		for (int x = 2; x <= 22; x += 3) {
			for (int y = 1; y <= 3; y++) {
				helper.setBlock(new BlockPos(x, y, 10), Blocks.STONE);
			}
		}
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 1.5);
		player.setYRot(180.0F);
		player.setYHeadRot(180.0F);
		ServerLevel level = helper.getLevel();
		helper.assertTrue(io.github.bubba8587.bubbas_reworked_mobs.creeper.WatcherSpawning.blocksVanillaSpawn(level, EntityTypes.CREEPER),
				"vanilla's random creeper spawns should be blocked: day " + level.isBrightOutside());
		Creeper[] spawned = {null};
		helper.onEachTick(() -> {
			if (spawned[0] == null) {
				spawned[0] = io.github.bubba8587.bubbas_reworked_mobs.creeper.WatcherSpawning.trySpawnFor(level, player);
				if (spawned[0] != null) {
					helper.assertTrue(!CoverFinder.clear(level, player.getEyePosition(), spawned[0].getEyePosition()), "it should spawn out of sight: " + io.github.bubba8587.shared.test.Explain.entity(helper, spawned[0]) + ", player eye " + helper.relativeVec(player.getEyePosition()));
				}
				return;
			}
			Creeper creeper = spawned[0];
			Vec3 eye = player.getEyePosition();
			Vec3 to = creeper.getEyePosition().subtract(eye);
			double angle = Math.toDegrees(Math.acos(player.getViewVector(1.0F).dot(to.normalize())));
			helper.assertTrue(angle > CreeperTuning.SPAWN_OUTSIDE_VIEW_HALF_ANGLE - 5.0, "spawned in view (" + angle + " degrees)");
			double distance = Math.sqrt(creeper.distanceToSqr(player));
			helper.assertTrue(distance >= CreeperTuning.SPAWN_MIN_DISTANCE - 1.5 && distance <= CreeperTuning.SPAWN_MAX_DISTANCE + 1.5, "distance " + distance);
			helper.assertTrue(mind(creeper).watched() == player, "it should be watching its player, watches " + mind(creeper).watched() + "; " + io.github.bubba8587.shared.test.Explain.entity(helper, creeper));
			helper.assertTrue(io.github.bubba8587.bubbas_reworked_mobs.creeper.WatcherSpawning.watchersOf(level, player) == 1, "one watcher, got " + io.github.bubba8587.bubbas_reworked_mobs.creeper.WatcherSpawning.watchersOf(level, player));
			for (int i = 0; i < 20; i++) {
				Creeper second = io.github.bubba8587.bubbas_reworked_mobs.creeper.WatcherSpawning.trySpawnFor(level, player);
				if (second != null) {
					second.discard();
					helper.fail("a second watcher spawned " + Math.sqrt(second.distanceToSqr(creeper)) + " blocks from the first (spacing "
							+ CreeperTuning.WATCHER_SPACING + ")");
				}
			}
			creeper.discard();
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	// --- watching -------------------------------------------------------------------------------------

	/**
	 * With a wall between it and the player it walks to a spot half behind the wall (eyes visible, one side hidden).
	 * Peekaboo: looked at, it slides about 95 % behind the cover; looked away from, it eases back out.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_peekaboo", structure = FIELD, maxTicks = 300)
	public void hidesWhenLookedAt(GameTestHelper helper) {
		// Along the field's long side (creepers keep 10-22 blocks off): a wall at x = 15, z = 7..9.
		for (int z = 7; z <= 9; z++) {
			for (int y = 1; y <= 3; y++) {
				helper.setBlock(new BlockPos(15, y, z), Blocks.STONE);
			}
		}
		Creeper creeper = creeper(helper, 18.5, 8.5, true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 1.5, 8.5);
		player.setYRot(90.0F);
		player.setYHeadRot(90.0F);
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> mind.watch(player, helper.getLevel().getGameTime()));
		int[] stage = {0};
		helper.onEachTick(() -> {
			CoverFinder.PeekSpot spot = mind.spot();
			if (stage[0] == 0 && spot != null && mind.spotReached() && creeper.position().distanceTo(spot.half()) < 0.1) {
				helper.assertTrue(mind.watched() == player, "watching the player");
				helper.assertTrue(CoverFinder.clear(helper.getLevel(), player.getEyePosition(), creeper.getEyePosition()), "half behind the wall, its eyes should be visible");
				// Look straight at it.
				Vec3 to = creeper.getEyePosition().subtract(player.getEyePosition());
				float yaw = (float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F;
				player.setYRot(yaw);
				player.setYHeadRot(yaw);
				player.setXRot(0.0F);
				stage[0] = 1;
			} else if (stage[0] == 1 && spot != null && creeper.position().distanceTo(spot.hidden()) < 0.1) {
				helper.assertTrue(!CoverFinder.clear(helper.getLevel(), player.getEyePosition(), creeper.getEyePosition()), "hidden: its eyes are behind the wall");
				player.setYRot(90.0F);
				player.setYHeadRot(90.0F);
				stage[0] = 2;
			} else if (stage[0] == 2 && spot != null && creeper.position().distanceTo(spot.half()) < 0.1) {
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	// --- cover to cover, leaving -----------------------------------------------------------------------

	/** A 3-tall stone wall along z at {@code x}, from {@code z0} to {@code z1}. */
	private static void wall(GameTestHelper helper, int x, int z0, int z1) {
		for (int z = z0; z <= z1; z++) {
			for (int y = 1; y <= 3; y++) {
				helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
			}
		}
	}

	/** Horizontal distance from the player's eyes to the middle of the spot's cell. */
	private static double spotDistance(CoverFinder.PeekSpot spot, ServerPlayer player) {
		return Vec3.atBottomCenterOf(spot.cell()).subtract(player.getEyePosition()).horizontalDistance();
	}

	/** Two walls off to either side of the line from the player (x 1.5) down the field: a near one (x 7) and a far one (x 18). */
	private static void nearAndFarCover(GameTestHelper helper) {
		wall(helper, 7, 4, 6);
		wall(helper, 18, 10, 12);
	}

	/** Not looked at, it leaves its far cover for a peek spot behind cover much closer to the player. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_approach", structure = FIELD, maxTicks = 500)
	public void creepsToCloserCoverWhenUnseen(GameTestHelper helper) {
		nearAndFarCover(helper);
		Creeper creeper = creeper(helper, 20.5, 9.5, true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 1.5, 8.5, 90.0F);
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> mind.watch(player, helper.getLevel().getGameTime()));
		double[] first = {-1.0};
		helper.onEachTick(() -> {
			CoverFinder.PeekSpot spot = mind.spot();
			if (spot == null || !mind.spotReached()) {
				return;
			}
			double d = spotDistance(spot, player);
			if (first[0] < 0.0) {
				first[0] = d;
				helper.assertTrue(d > 14.0, "it should first take the far cover, took one " + d + " away");
			} else if (d < first[0] - 3.0) {
				helper.assertTrue(d >= CreeperTuning.APPROACH_MIN_DISTANCE - 0.5, "too close: " + d);
				helper.assertTrue(!mind.openGround(), "it has cover");
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** Running from a player fills the meter to CHASE_CAP and no further, without draining; one hit then lights the hiss. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_chase", structure = FIELD, maxTicks = 140)
	public void chasedThenHitOnceLightsIt(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 12.5, 8.5, false);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 11.5);
		CreeperMind mind = mind(creeper);
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick >= 2 && tick < 82) {
				mind.chased(player, helper.getLevel().getGameTime());
				helper.assertTrue(!mind.isFusing() && mind.meter() <= CreeperTuning.CHASE_CAP, "a chase alone never sets it off, meter " + mind.meter());
			} else if (tick == 82) {
				helper.assertTrue(mind.meter() >= CreeperTuning.CHASE_CAP - 1.0F, "80 ticks of running should reach the cap, meter " + mind.meter());
				hit(helper, creeper, player);
				helper.assertTrue(mind.isFusing(), "chased and hit once, it should hiss, meter " + mind.meter());
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** Shot by a player standing still, it runs to a peek spot farther away, the same flee as being walked at, and doesn't hiss. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_shot", structure = FIELD, maxTicks = 400)
	public void runsToFartherCoverWhenShot(GameTestHelper helper) {
		nearAndFarCover(helper);
		Creeper creeper = creeper(helper, 10.5, 8.0, true);
		creeper.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
		creeper.setHealth(100.0F);
		ServerPlayer player = TestPlayers.survivalAt(helper, 1.5, 8.5, -90.0F);
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> mind.watch(player, helper.getLevel().getGameTime()));
		boolean[] shot = {false};
		double[] shotFrom = {0.0};
		helper.onEachTick(() -> {
			CoverFinder.PeekSpot spot = mind.spot();
			if (!shot[0]) {
				if (spot != null && mind.spotReached() && spotDistance(spot, player) < 11.0) {
					shot[0] = true;
					shotFrom[0] = Math.sqrt(creeper.distanceToSqr(player));
					var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(helper.getLevel(), player, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
					creeper.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(arrow, player), 1.0F);
				}
				return;
			}
			helper.assertTrue(!mind.isFusing(), "one arrow shouldn't set it off, meter " + mind.meter());
			if (mind.lastNoticedApproach() >= 0 && spot != null && mind.spotReached() && spotDistance(spot, player) > shotFrom[0] + CreeperTuning.FLEE_MIN_GAIN - 0.5) {
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** A player walking toward it (not sneaking) sends it running to a peek spot farther away. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_flee", structure = FIELD, maxTicks = 400)
	public void runsToFartherCoverWhenApproached(GameTestHelper helper) {
		nearAndFarCover(helper);
		Creeper creeper = creeper(helper, 10.5, 8.0, true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 1.5, 8.5, -90.0F);
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> mind.watch(player, helper.getLevel().getGameTime()));
		int[] walked = {-1};
		double[] fledFrom = {0.0};
		helper.onEachTick(() -> {
			CoverFinder.PeekSpot spot = mind.spot();
			if (walked[0] < 0) {
				if (spot != null && mind.spotReached() && spotDistance(spot, player) < 11.0) {
					walked[0] = 0;
				}
				return;
			}
			if (walked[0] < 24) {
				walked[0]++;
				PlayerInput.face(player, EAST);
				PlayerInput.tick(player, Keys.WALK);
				fledFrom[0] = Math.sqrt(creeper.distanceToSqr(player));
				return;
			}
			helper.assertTrue(mind.meter() <= CreeperTuning.CHASE_CAP && !mind.isFusing(),
					"running from a walker never sets it off alone, meter " + mind.meter());
			helper.assertTrue(mind.lastNoticedApproach() >= 0, "it should have seen the player coming");
			if (spot != null && mind.spotReached() && spotDistance(spot, player) > fledFrom[0] + CreeperTuning.FLEE_MIN_GAIN - 0.5) {
				helper.assertTrue(mind.meter() > 0.0F, "running from the player should have made it jumpy, meter " + mind.meter());
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** A player walking toward it behind a solid wall goes unnoticed: no running off without line of sight. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_flee", structure = FIELD, maxTicks = 200)
	public void approachThroughSolidWallGoesUnnoticed(GameTestHelper helper) {
		approachBehind(helper, Blocks.STONE, false);
	}

	/** Glass doesn't hide the player: walking at it behind a glass wall is noticed. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_flee", structure = FIELD, maxTicks = 200)
	public void approachThroughGlassIsNoticed(GameTestHelper helper) {
		approachBehind(helper, Blocks.GLASS, true);
	}

	private static void approachBehind(GameTestHelper helper, net.minecraft.world.level.block.Block block, boolean noticed) {
		for (int z = 0; z <= 15; z++) {
			for (int y = 1; y <= 3; y++) {
				helper.setBlock(new BlockPos(8, y, z), block);
			}
		}
		Creeper creeper = creeper(helper, 14.5, 8.0, true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 1.5, 8.5, -90.0F);
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> mind.watch(player, helper.getLevel().getGameTime()));
		int[] tick = {0};
		helper.onEachTick(() -> {
			tick[0]++;
			if (tick[0] >= 5 && tick[0] < 29) {
				PlayerInput.face(player, EAST);
				PlayerInput.tick(player, Keys.WALK);
			}
			if (!noticed) {
				helper.assertTrue(mind.lastNoticedApproach() < 0, "it noticed the approach through a solid wall (tick " + tick[0] + ")");
			}
			if (tick[0] == 60) {
				if (noticed) {
					helper.assertTrue(mind.lastNoticedApproach() >= 0, "it should see the player coming through glass");
				}
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** With cover in reach (one lone pillar, like a tree trunk) it holds a peek spot and never takes the open-ground stance. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_cover", structure = FIELD, maxTicks = 300)
	public void neverOpenGroundWithCoverAround(GameTestHelper helper) {
		for (int y = 1; y <= 3; y++) {
			helper.setBlock(new BlockPos(10, y, 8), Blocks.OAK_LOG);
		}
		Creeper creeper = creeper(helper, 20.5, 3.5, true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 1.5, 8.5, 90.0F);
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> mind.watch(player, helper.getLevel().getGameTime()));
		boolean[] reached = {false};
		int[] tick = {0};
		helper.onEachTick(() -> {
			tick[0]++;
			helper.assertTrue(!mind.openGround(), "it took the open-ground stance with a trunk in reach (tick " + tick[0] + ")");
			reached[0] |= mind.spot() != null && mind.spotReached();
			if (tick[0] == 240) {
				helper.assertTrue(reached[0], "it should have reached a spot behind the trunk");
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** Morning, right now (the day test environment sets the clock at batch start; this makes sure). */
	static void forceDay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		level.getServer().clockManager().setTotalTicks(
				level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK).getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD), 1000L);
		level.getServer().setWeatherParameters(12000, 0, false, false);
		level.updateSkyBrightness();
	}

	/** By day a watcher walks out of sight and is gone; it never vanishes while the player can see it. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_leave", structure = FIELD, maxTicks = 900, skyAccess = true)
	public void watcherLeavesOutOfSightByDay(GameTestHelper helper) {
		forceDay(helper);
		wall(helper, 14, 10, 12);
		Creeper creeper = creeper(helper, 6.5, 3.5, true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 1.5, 8.5, -90.0F);
		creeper.setAttached(io.github.bubba8587.bubbas_reworked_mobs.creeper.WatcherSpawning.WATCHER_FOR, player.getUUID());
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> {
			helper.assertTrue(helper.getLevel().isBrightOutside(), "it should be day");
			mind.watch(player, helper.getLevel().getGameTime());
			mind.leaveIn(0);
		});
		int[] seenWhileLeaving = {0};
		helper.onEachTick(() -> {
			if (creeper.isRemoved()) {
				helper.assertTrue(seenWhileLeaving[0] >= 20, "it should have stayed while in view (one leave check a second), seen for " + seenWhileLeaving[0] + " ticks");
				helper.assertTrue(!CreeperMind.seenByAnyPlayer(creeper), "it vanished in plain view at " + creeper.position());
				TestPlayers.remove(helper, player);
				helper.succeed();
				return;
			}
			if (mind.leaving() && CreeperMind.seenByAnyPlayer(creeper)) {
				seenWhileLeaving[0]++;
			}
		});
	}

	// --- cave creepers by day, skins underground ---------------------------------------------------------

	/** A stone roof over the whole field at y 3 and walls round its edge (y 1-2): a dark cave. */
	private static void cave(GameTestHelper helper) {
		for (int x = 0; x < 24; x++) {
			for (int z = 0; z < 16; z++) {
				helper.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
				if (x == 0 || x == 23 || z == 0 || z == 15) {
					helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
					helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
				}
			}
		}
	}

	/** By day a watcher spawns in a dark cave, wears the stone skin, and doesn't leave there. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_cave_day", structure = FIELD, maxTicks = 300, skyAccess = true)
	public void watcherSpawnsInCaveByDayAndStays(GameTestHelper helper) {
		forceDay(helper);
		cave(helper);
		for (int x = 2; x <= 22; x += 3) {
			for (int y = 1; y <= 2; y++) {
				helper.setBlock(new BlockPos(x, y, 10), Blocks.STONE);
			}
		}
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 1.5, 180.0F);
		ServerLevel level = helper.getLevel();
		io.github.bubba8587.shared.test.SettledLight.now(helper);
		helper.assertTrue(WatcherSpawning.inCave(level, player.blockPosition()), "the roofed field is a cave (sky light 0): sky light " + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, player.blockPosition())
				+ " at " + helper.relativePos(player.blockPosition()).toShortString() + ", can see sky " + level.canSeeSky(player.blockPosition()));
		Creeper[] spawned = {null};
		int[] since = {0};
		helper.onEachTick(() -> {
			if (spawned[0] == null) {
				helper.assertTrue(level.isBrightOutside(), "it should be day: sky darken " + level.getSkyDarken() + ", dark outside " + level.isDarkOutside());
				spawned[0] = WatcherSpawning.trySpawnFor(level, player);
				if (spawned[0] != null) {
					Creeper creeper = spawned[0];
					helper.assertTrue(!level.canSeeSky(creeper.blockPosition()), "it should spawn where it can't see the sky, at " + creeper.blockPosition());
					helper.assertTrue(CreeperSkins.skin(creeper).equals(CreeperSkins.STONE), "a cave creeper on stone wears stone, got " + CreeperSkins.skin(creeper));
					mind(creeper).leaveIn(0);
				}
				return;
			}
			Creeper creeper = spawned[0];
			helper.assertTrue(!creeper.isRemoved(), "a cave watcher shouldn't leave by day: " + io.github.bubba8587.shared.test.Explain.entity(helper, creeper));
			helper.assertTrue(!mind(creeper).leaving(), "a cave watcher shouldn't start leaving by day: " + io.github.bubba8587.shared.test.Explain.entity(helper, creeper));
			if (++since[0] == 80) {
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** By day no watcher spawns on the open surface; vanilla's canSeeSky: the open field sees the sky, a leaf block above shades it (as a zombie hides under a tree) but it isn't a cave. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_surface_day", structure = FIELD, maxTicks = 300, skyAccess = true)
	public void noSurfaceWatcherByDay(GameTestHelper helper) {
		forceDay(helper);
		for (int x = 2; x <= 22; x += 3) {
			for (int y = 1; y <= 3; y++) {
				helper.setBlock(new BlockPos(x, y, 10), Blocks.STONE);
			}
		}
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 1.5, 180.0F);
		ServerLevel level = helper.getLevel();
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick < 5) {
				return;
			}
			if (tick < 65) {
				Creeper creeper = WatcherSpawning.trySpawnFor(level, player);
				if (creeper != null) {
					BlockPos at = creeper.blockPosition();
					creeper.discard();
					helper.fail("a watcher spawned on the surface by day at " + at);
				}
				return;
			}
			BlockPos cell = helper.absolutePos(new BlockPos(5, 1, 13));
			if (tick == 65) {
				helper.assertTrue(level.canSeeSky(cell), "the open field should see the sky" + " (sky light " + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, cell) + ", block " + level.getBlockState(cell.above(2)).getBlock() + " two up)");
				helper.setBlock(new BlockPos(5, 3, 13), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				io.github.bubba8587.shared.test.SettledLight.now(helper);
			}
			helper.assertTrue(!level.canSeeSky(cell), "under leaves it can't see the sky (vanilla)" + " (sky light " + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, cell) + ", block " + level.getBlockState(cell.above(2)).getBlock() + " two up)");
			helper.assertTrue(!WatcherSpawning.inCave(level, cell), "under leaves it isn't a cave (sky light reaches it)" + " (sky light " + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, cell) + ", block " + level.getBlockState(cell.above(2)).getBlock() + " two up)");
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/** In a cave (sky light 0): stone skin on stone, deepslate on deepslate, a cave biome's own skin; where daylight reaches, the biome's. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_skins", structure = FIELD, maxTicks = 300, skyAccess = true)
	public void undergroundCreepersWearStoneOrDeepslate(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 0; x <= 8; x++) {
			for (int z = 0; z <= 16; z++) {
				helper.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
				if (x == 0 || x == 8 || z == 0 || z == 16) {
					helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
					helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
				}
			}
		}
		helper.setBlock(new BlockPos(5, 0, 2), Blocks.DEEPSLATE);
		io.github.bubba8587.shared.test.SettledLight.now(helper);
		helper.assertTrue(WatcherSpawning.inCave(level, helper.absolutePos(new BlockPos(2, 1, 2)))
				&& WatcherSpawning.inCave(level, helper.absolutePos(new BlockPos(5, 1, 2))) && WatcherSpawning.inCave(level, helper.absolutePos(new BlockPos(3, 1, 13))),
				"the roofed field goes dark (sky light 0): sky light " + java.util.stream.Stream.of(new BlockPos(2, 1, 2), new BlockPos(5, 1, 2), new BlockPos(3, 1, 13))
						.map(p -> p.toShortString() + "=" + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, helper.absolutePos(p))).toList());
		skinsInAndOutOfTheCave(helper, level);
	}

	private static void skinsInAndOutOfTheCave(GameTestHelper helper, ServerLevel level) {
		BlockPos caveBiome = helper.absolutePos(new BlockPos(3, 1, 13));
		BlockPos openBiome = helper.absolutePos(new BlockPos(18, 1, 13));
		Holder<Biome> caveBefore = level.getBiome(caveBiome);
		Holder<Biome> openBefore = level.getBiome(openBiome);
		var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
		try {
			FillBiomeCommand.fill(level, caveBiome.offset(-2, -2, -2), caveBiome.offset(2, 2, 2), biomes.getOrThrow(Biomes.DRIPSTONE_CAVES));
			FillBiomeCommand.fill(level, openBiome.offset(-2, -2, -2), openBiome.offset(2, 2, 2), biomes.getOrThrow(Biomes.BIRCH_FOREST));
			skinAt(helper, 2.5, 2.5, CreeperSkins.STONE, "underground on stone");
			skinAt(helper, 5.5, 2.5, CreeperSkins.DEEPSLATE, "underground on deepslate");
			skinAt(helper, 3.5, 13.5, BubbasReworkedMobs.id("dripstone"), "underground in dripstone caves");
			skinAt(helper, 18.5, 13.5, BubbasReworkedMobs.id("birch"), "under the sky in a birch forest");
		} finally {
			FillBiomeCommand.fill(level, caveBiome.offset(-2, -2, -2), caveBiome.offset(2, 2, 2), caveBefore);
			FillBiomeCommand.fill(level, openBiome.offset(-2, -2, -2), openBiome.offset(2, 2, 2), openBefore);
		}
		helper.succeed();
	}

	private static void skinAt(GameTestHelper helper, double x, double z, Identifier want, String where) {
		Creeper creeper = creeper(helper, x, z, false);
		Identifier got = CreeperSkins.skin(creeper);
		creeper.discard();
		helper.assertTrue(got.equals(want), where + ": want " + want + ", got " + got);
	}

	// --- players only, rough edges -------------------------------------------------------------------------

	/** Watching an animal in the open (mobGriefing on) it neither takes the open-ground stance nor builds a pillar. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_animal", structure = FIELD, maxTicks = 260)
	public void noOpenGroundOrPillarForAnimals(GameTestHelper helper) {
		Creeper creeper = creeper(helper, 14.5, 8.5, true);
		Mob cow = helper.spawn(EntityTypes.COW, new Vec3(1.5, 1.0, 8.5));
		cow.setNoAi(true);
		CreeperMind mind = mind(creeper);
		helper.onEachTick(() -> {
			mind.watch(cow, helper.getLevel().getGameTime());
			helper.assertTrue(mind.watched() == cow, "it should be watching the cow");
			helper.assertTrue(!mind.openGround(), "open-ground stance for a cow (tick " + helper.getTick() + ")");
			helper.assertTrue(!creeper.hasAttached(CreeperPillar.CARRIED) && mind.pillar() == null, "pillar building for a cow (tick " + helper.getTick() + ")");
			if (helper.getTick() == 200) {
				creeper.discard();
				cow.discard();
				helper.succeed();
			}
		});
	}

	/**
	 * Cover it can't walk to (fenced off with glass) is never picked: each search checks its spots with vanilla's
	 * pathfinder and skips an unreachable one for FAILED_SPOT_TICKS; it settles behind cover it can reach.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_unreachable", structure = FIELD, maxTicks = 900, skyAccess = true)
	public void unreachableCoverIsNotRetried(GameTestHelper helper) {
		// The wall's whole shadow (x 16-23, z 5-11) fenced off with 2-high glass; reachable cover: a wall at x 8, z 13-15.
		wall(helper, 15, 7, 9);
		for (int y = 1; y <= 2; y++) {
			for (int x = 15; x <= 23; x++) {
				helper.setBlock(new BlockPos(x, y, 4), Blocks.GLASS);
				helper.setBlock(new BlockPos(x, y, 12), Blocks.GLASS);
			}
			for (int z : new int[] {5, 6, 10, 11}) {
				helper.setBlock(new BlockPos(15, y, z), Blocks.GLASS);
			}
		}
		wall(helper, 8, 13, 15);
		Creeper creeper = creeper(helper, 20.5, 14.5, true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 1.5, 8.5, 90.0F);
		CreeperMind mind = mind(creeper);
		BlockPos origin = helper.absolutePos(BlockPos.ZERO);
		Map<BlockPos, Long> failed = new HashMap<>();
		CoverFinder.PeekSpot[] last = {null};
		helper.onEachTick(() -> {
			long time = helper.getLevel().getGameTime();
			mind.watch(player, time);
			CoverFinder.PeekSpot spot = mind.spot();
			if (last[0] != null && spot != last[0]) {
				failed.put(last[0].cell(), time);
			}
			last[0] = spot != null && !mind.spotReached() ? spot : null;
			if (spot == null) {
				return;
			}
			BlockPos picked = spot.cell().subtract(origin);
			if (picked.getX() >= 15 && picked.getZ() >= 4 && picked.getZ() <= 12) {
				helper.fail("it picked fenced-off cover " + picked + " (" + mind.phases() + ")");
			}
			Long failedAt = failed.get(spot.cell());
			if (failedAt != null && time - failedAt < CreeperTuning.FAILED_SPOT_TICKS - 5 && !mind.spotReached()) {
				helper.fail("it picked " + spot.cell() + " again " + (time - failedAt) + " ticks after failing to reach it");
			}
			if (mind.spotReached()) {
				BlockPos rel = spot.cell().subtract(origin);
				helper.assertTrue(rel.getX() < 15 || rel.getZ() < 4 || rel.getZ() > 12, "it reached a fenced-off spot " + rel);
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** A 32 x 48 grass field, ground at y 8: room to back off along z. */
	private static final String WIDE = "bubbas_reworked_mobs-test:camp_field";

	private static Creeper wideCreeper(GameTestHelper helper, double x, double z) {
		Creeper creeper = helper.spawn(EntityTypes.CREEPER, new Vec3(x, 8.0, z));
		creeper.setPersistenceRequired();
		return creeper;
	}

	/** A survival player on the wide field facing north (away from +z). */
	private static ServerPlayer widePlayer(GameTestHelper helper, double x, double z) {
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 abs = helper.absoluteVec(new Vec3(x, 8.0, z));
		player.snapTo(abs.x, abs.y, abs.z, 180.0F, 0.0F);
		player.setYHeadRot(180.0F);
		player.setOnGround(true);
		return player;
	}

	/** A sneaking player closing in with no cover around: it backs off to the escape distance, then holds there and keeps watching. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_sneak_open", structure = WIDE, maxTicks = 500)
	public void sneakedUpOnInTheOpenItHoldsAtADistance(GameTestHelper helper) {
		Creeper creeper = wideCreeper(helper, 16.5, 15.5);
		ServerPlayer player = widePlayer(helper, 16.5, 3.5);
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> mind.watch(player, helper.getLevel().getGameTime()));
		int[] sneak = {-1};
		Vec3[] held = {null};
		helper.onEachTick(() -> {
			if (sneak[0] < 0) {
				if (mind.openGround()) {
					sneak[0] = 0;
					player.setShiftKeyDown(true);
				}
				return;
			}
			sneak[0]++;
			if (sneak[0] <= 40) {
				PlayerInput.tick(player, Keys.SNEAK_BACK);
				return;
			}
			helper.assertTrue(mind.watched() == player, "it should keep watching the sneaking player");
			double distance = Math.sqrt(creeper.distanceToSqr(player));
			if (sneak[0] == 240) {
				helper.assertTrue(mind.lastNoticedApproach() >= 0, "it should have noticed the sneak");
				helper.assertTrue(distance >= CreeperTuning.FLEE_ESCAPE_DISTANCE - 1.0 && distance <= CreeperTuning.FLEE_ESCAPE_DISTANCE + 2.5,
						"it should hold about " + CreeperTuning.FLEE_ESCAPE_DISTANCE + " off, at " + distance);
				held[0] = creeper.position();
			} else if (sneak[0] == 300) {
				helper.assertTrue(creeper.position().distanceTo(held[0]) < 0.5, "it should hold still, moved " + creeper.position().distanceTo(held[0]));
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** Sneaked right up to from behind, by a lone tree trunk, it hurries well away instead of circling the trunk next to the player. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_sneak_open", structure = WIDE, maxTicks = 300)
	public void sneakedUpOnBehindATrunkItGetsAway(GameTestHelper helper) {
		for (int y = 8; y <= 13; y++) {
			helper.setBlock(new BlockPos(16, y, 24), Blocks.OAK_LOG);
		}
		Creeper creeper = wideCreeper(helper, 16.5, 25.6);
		ServerPlayer player = widePlayer(helper, 16.5, 12.5);
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> mind.watch(player, helper.getLevel().getGameTime()));
		int[] sneak = {-1};
		Object[] lastSpot = {null};
		helper.onEachTick(() -> {
			double distance = Math.sqrt(creeper.distanceToSqr(player));
			if (sneak[0] < 0) {
				if (helper.getTick() > 40 && mind.spotReached()) {
					sneak[0] = 0;
					player.setShiftKeyDown(true);
					Vec3 behind = creeper.position().add(0.0, 0.0, 3.5);
					player.snapTo(behind.x, behind.y, behind.z, 180.0F, 0.0F);
					player.setYHeadRot(180.0F);
				}
				return;
			}
			sneak[0]++;
			CoverFinder.PeekSpot spot = mind.spot();
			if (mind.is(CreeperMind.State.HIDE) && spot != null && spot != lastSpot[0]) {
				lastSpot[0] = spot;
				double from = Vec3.atBottomCenterOf(spot.cell()).distanceTo(player.position());
				helper.assertTrue(from >= CreeperTuning.COVER_MIN_FROM_PLAYER - 1.0, "it picked a hiding spot only " + from + " from the player");
			}
			if (distance > 2.5 && sneak[0] < 300) {
				PlayerInput.face(player, creeper.position());
				PlayerInput.tick(player, Keys.SNEAK);
			}
			if (sneak[0] == 60) {
				helper.assertTrue(mind.lastNoticedApproach() >= 0, "it should have noticed the sneak: " + mind.phases().get() + " / "
						+ io.github.bubba8587.shared.test.Explain.entity(helper, creeper));
				helper.assertTrue(distance >= CreeperTuning.HIDE_HURRY_DISTANCE + 1.0,
						"it should be well away, at " + distance + " (" + mind.state() + "): " + mind.phases().get() + " / "
								+ io.github.bubba8587.shared.test.Explain.entity(helper, creeper) + " / player " + io.github.bubba8587.shared.test.Explain.entity(helper, player));
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/** Run off in the open, it stays off for the pause after a flee instead of walking straight back. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_open_flee", structure = WIDE, maxTicks = 500)
	public void afterRunningOffInTheOpenItPauses(GameTestHelper helper) {
		Creeper creeper = wideCreeper(helper, 16.5, 14.5);
		ServerPlayer player = widePlayer(helper, 16.5, 2.5);
		CreeperMind mind = mind(creeper);
		helper.runAtTickTime(2, () -> mind.watch(player, helper.getLevel().getGameTime()));
		int[] walked = {-1};
		int[] off = {-1};
		double[] farthest = {0.0};
		helper.onEachTick(() -> {
			if (walked[0] < 0) {
				if (mind.openGround()) {
					walked[0] = 0;
				}
				return;
			}
			if (walked[0] < 16) {
				walked[0]++;
				PlayerInput.tick(player, Keys.BACK);
				return;
			}
			double distance = Math.sqrt(creeper.distanceToSqr(player));
			if (off[0] < 0) {
				if (++walked[0] == 16 + 60) {
					helper.assertTrue(mind.lastNoticedApproach() >= 0, "it should have run from the player: " + mind.phases().get() + " / " + io.github.bubba8587.shared.test.Explain.entity(helper, creeper)
							+ " / player " + io.github.bubba8587.shared.test.Explain.entity(helper, player));
					helper.assertTrue(distance > CreeperTuning.COMFORT_DISTANCE + 2.0, "it should have run past the open-ground distance, at " + distance
							+ ": " + mind.phases().get() + " / " + io.github.bubba8587.shared.test.MobTrace.minds(creeper) + " / at " + creeper.position()
							+ ", player at " + player.position() + ", path " + creeper.getNavigation().getPath());
					off[0] = 0;
				}
				return;
			}
			helper.assertTrue(!io.github.bubba8587.shared.test.MobTrace.minds(creeper).contains("can't reach its step away"),
					"on flat open ground every step away it picks is walkable: " + io.github.bubba8587.shared.test.MobTrace.minds(creeper));
			farthest[0] = Math.max(farthest[0], distance);
			helper.assertTrue(distance >= farthest[0] - 1.5, "it walked back during the pause: " + distance + " after " + farthest[0] + " (tick " + off[0] + ")");
			if (++off[0] == 100) {
				creeper.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}
}
