// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedAccess;
import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedMind;
import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedTuning;
import io.github.bubba8587.bubbas_reworked_mobs.drowned.LurkSpots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * The lurking drowned (specs/drowned/README.md). Structure drowned_pool: land at x 0-6 (top at y 9), 2-deep shallows at
 * x 7-11 (floor top y 7, surface ~8.89), an 8-deep pit at x 12-18 (floor top y 1), all between z 4 and 12. Each test
 * has its own environment so its batch is alone (a drowned senses 16 blocks).
 */
public class DrownedGameTest {
	/** The pool, built into its own structure (the runner clears it between batches; digging under a shared field didn't). */
	static final String FIELD = "bubbas_reworked_mobs-test:drowned_pool";
	/** The lurk spot the tests use: by the shore, 2 deep. */
	static final BlockPos SPOT = new BlockPos(7, 6, 8);

	static Drowned drowned(GameTestHelper helper, double x, double y, double z) {
		Drowned drowned = helper.spawn(EntityTypes.DROWNED, new Vec3(x, y, z));
		drowned.setPersistenceRequired();
		drowned.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		return drowned;
	}

	static LurkSpots.Spot spot(GameTestHelper helper) {
		LurkSpots.Spot spot = LurkSpots.at(helper.getLevel(), helper.absolutePos(SPOT.above(2)));
		helper.assertTrue(spot != null, "the pool's shallows should be a lurk spot");
		return spot;
	}

	/** A drowned lurking at SPOT. */
	static Drowned lurker(GameTestHelper helper) {
		LurkSpots.Spot spot = spot(helper);
		Drowned drowned = drowned(helper, SPOT.getX() + 0.5, SPOT.getY() + 1.0, SPOT.getZ() + 0.5);
		mind(drowned).lurkAt(drowned, spot);
		return drowned;
	}

	static DrownedMind mind(Drowned drowned) {
		return DrownedAccess.mind(drowned);
	}

	/** A survival player standing on the land at (x, 9, z), facing {@code yaw} (90: away from the water, toward -x). */
	static ServerPlayer playerOnLand(GameTestHelper helper, double x, double z, float yaw, float pitch) {
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 abs = helper.absoluteVec(new Vec3(x, 9.0, z));
		player.snapTo(abs.x, abs.y, abs.z, yaw, pitch);
		player.setYHeadRot(yaw);
		player.setOnGround(true);
		return player;
	}

	private static void face(ServerPlayer player, float yaw, float pitch) {
		player.setYRot(yaw);
		player.setYHeadRot(yaw);
		player.setXRot(pitch);
	}

	/** A survival player afloat at (x, y, z); the test calls {@code doTick} on it each tick (no client ticks it). */
	static ServerPlayer swimmer(GameTestHelper helper, double x, double y, double z) {
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 abs = helper.absoluteVec(new Vec3(x, y, z));
		player.snapTo(abs.x, abs.y, abs.z, 0.0F, 0.0F);
		player.setOnGround(false);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 4));
		return player;
	}

	// --- hunting swimmers ------------------------------------------------------------------------------

	/** A player under water in the pit is hunted from the pit floor and grabbed, never hit. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_hunt", structure = FIELD, maxTicks = 320)
	public void huntsASwimmerAndGrabsThem(GameTestHelper helper) {
		Drowned drowned = drowned(helper, 16.5, 1.0, 5.5);
		ServerPlayer player = swimmer(helper, 13.5, 5.0, 10.5);
		boolean[] hunted = {false};
		helper.onEachTick(() -> {
			player.doTick();
			if (mind(drowned).state() == DrownedMind.State.HUNT) {
				hunted[0] = true;
			}
			if (player.getVehicle() == drowned) {
				helper.assertTrue(hunted[0], "it should have hunted the swimmer first, " + mind(drowned).phases());
				helper.assertTrue(mind(drowned).state() == DrownedMind.State.DRAG, "it should drag the swimmer, " + mind(drowned).phases());
				helper.assertTrue(player.getLastHurtByMob() != drowned, "it should grab, not hit");
				helper.assertTrue(drowned.getTarget() == null, "the chase target should be dropped once it holds them");
				mind(drowned).release(drowned, false);
				drowned.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			} else if (helper.getTick() == 300) {
				helper.fail("the drowned should have grabbed the swimmer within 15 s, " + mind(drowned).phases());
			}
		});
	}

	/** A player in a boat over the pit: the drowned pounds the hull until it breaks, then grabs them, never hitting them. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_boat", structure = FIELD, maxTicks = 420)
	public void breaksABoatAndGrabsItsRider(GameTestHelper helper) {
		Drowned drowned = drowned(helper, 16.5, 1.0, 5.5);
		ServerPlayer player = swimmer(helper, 14.5, 8.5, 8.5);
		var boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(14.5, 8.5, 8.5));
		helper.assertTrue(player.startRiding(boat, true, false), "the player should sit in the boat");
		long[] brokeAt = {-1};
		float[] worst = {0.0F};
		helper.onEachTick(() -> {
			player.doTick();
			worst[0] = Math.max(worst[0], boat.getDamage());
			if (brokeAt[0] < 0 && boat.isRemoved()) {
				brokeAt[0] = helper.getTick();
				helper.assertTrue(worst[0] > 30.0F, "the boat should break from blows on its hull, worst " + worst[0]);
			}
			if (player.getVehicle() == drowned) {
				helper.assertTrue(brokeAt[0] >= 0, "it should break the boat before it grabs the rider, " + mind(drowned).phases());
				helper.assertTrue(helper.getTick() - brokeAt[0] >= DrownedTuning.BOAT_BREAK_BEAT, "a beat between the break and the grab");
				helper.assertTrue(player.getLastHurtByMob() != drowned, "it should grab, not hit");
				mind(drowned).release(drowned, false);
				drowned.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			} else if (helper.getTick() == 400) {
				helper.fail("the drowned should have broken the boat and grabbed its rider within 20 s, boat broke at " + brokeAt[0] + ", worst hull "
						+ worst[0] + ", " + mind(drowned).phases());
			}
		});
	}

	/** A rider who steps out of the boat mid-hunt is chased as a swimmer at once: the break beat is only for a broken boat. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_boat", structure = FIELD, maxTicks = 420)
	public void riderSteppingOutIsHuntedWithNoBeat(GameTestHelper helper) {
		Drowned drowned = drowned(helper, 16.5, 1.0, 5.5);
		ServerPlayer player = swimmer(helper, 14.5, 8.5, 8.5);
		var boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(14.5, 8.5, 8.5));
		helper.assertTrue(player.startRiding(boat, true, false), "the player should sit in the boat");
		long[] steppedOut = {-1};
		helper.onEachTick(() -> {
			player.doTick();
			DrownedMind mind = mind(drowned);
			if (steppedOut[0] < 0) {
				if (mind.state() == DrownedMind.State.HUNT && !mind.phases().settling() && mind.phases().ticksIn() > DrownedTuning.HUNT_BEAT + 5) {
					helper.assertTrue(!mind.hunting(), "pounding a boat isn't the swimmer chase, " + mind.phases());
					player.stopRiding();
					steppedOut[0] = helper.getTick();
				} else if (helper.getTick() == 400) {
					helper.fail("the drowned never hunted the boat, " + mind.phases());
				}
				return;
			}
			if (helper.getTick() - steppedOut[0] >= 2) {
				helper.assertTrue(mind.state() == DrownedMind.State.HUNT || mind.state() == DrownedMind.State.DRAG, "it should keep hunting, " + mind.phases());
				helper.assertTrue(mind.state() == DrownedMind.State.DRAG || mind.hunting(), "no break beat when no boat broke, " + mind.phases());
				if (mind.state() == DrownedMind.State.DRAG) {
					mind.release(drowned, false);
				}
				boat.discard();
				drowned.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	/**
	 * Three drowned on one boat: none grabs before the break beat is over, the grab doesn't share a tick with the rider
	 * picking up the boat's item, and no server tick from the break to the grab takes 5 ticks' time (specs/drowned/mind.md
	 * "Cost of a boat break").
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_boat", structure = FIELD, maxTicks = 420)
	public void boatBreakIsOneBeatForEveryDrownedAndCheap(GameTestHelper helper) {
		List<Drowned> drowned = List.of(drowned(helper, 16.5, 1.0, 5.5), drowned(helper, 12.5, 1.0, 5.5), drowned(helper, 16.5, 1.0, 11.5));
		ServerPlayer player = swimmer(helper, 14.5, 8.5, 8.5);
		var boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(14.5, 8.5, 8.5));
		helper.assertTrue(player.startRiding(boat, true, false), "the player should sit in the boat");
		var server = helper.getLevel().getServer();
		long[] brokeAt = {-1};
		long[] pickedUpAt = {-1};
		long[] worstNs = {0};
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			long lastTickNs = server.getTickTimesNanos()[(server.getTickCount() - 1) % 100];
			if (brokeAt[0] >= 0 && tick > brokeAt[0]) {
				worstNs[0] = Math.max(worstNs[0], lastTickNs);
			}
			player.doTick();
			if (brokeAt[0] < 0 && boat.isRemoved()) {
				brokeAt[0] = tick;
			}
			if (pickedUpAt[0] < 0 && player.getInventory().contains(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_BOAT))) {
				pickedUpAt[0] = tick;
			}
			if (player.getVehicle() instanceof Drowned holder) {
				helper.assertTrue(brokeAt[0] >= 0, "it should break the boat before it grabs the rider");
				helper.assertTrue(tick - brokeAt[0] >= DrownedTuning.BOAT_BREAK_BEAT,
						"every drowned waits out the break beat: grabbed " + (tick - brokeAt[0]) + " ticks after the break");
				helper.assertTrue(tick != pickedUpAt[0], "the grab and the pickup of the boat's item share tick " + tick);
				helper.assertTrue(worstNs[0] < 250_000_000L, "a server tick from the break to the grab took " + worstNs[0] / 1_000_000L + " ms");
				mind(holder).release(holder, false);
				drowned.forEach(Drowned::discard);
				TestPlayers.remove(helper, player);
				helper.succeed();
			} else if (tick == 400) {
				helper.fail("the drowned should have broken the boat and grabbed its rider within 20 s, boat broke at " + brokeAt[0]);
			}
		});
	}

	// --- grabbing and the grip (the grab is a core smoke test, run from ReworkedMobsCoreGameTest) ---------

	/** A player at the edge with their back to the water is grabbed, held (can't sneak off) and dragged backwards to deep water. */
	public void grabsAndDragsToDeepWater(GameTestHelper helper) {
		Drowned drowned = lurker(helper);
		ServerPlayer player = playerOnLand(helper, 5.5, 8.5, 90.0F, 0.0F);
		// The tightening grip would kill a test player before the drag is done (it doesn't tick its own air or regen).
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 4));
		double startY = player.getY();
		boolean[] grabbed = {false};
		int[] tick = {0};
		helper.onEachTick(() -> {
			tick[0]++;
			face(player, 90.0F, 0.0F);
			if (!grabbed[0] && player.getVehicle() == drowned) {
				grabbed[0] = true;
				tick[0] = 1000;
				player.setShiftKeyDown(true);
			}
			if (grabbed[0] && tick[0] > 1020) {
				// Held the whole way (sneaking doesn't get you off) until it's out over the pit with the player under.
				helper.assertTrue(player.getVehicle() == drowned, "sneaking shouldn't get you off, state " + mind(drowned).state());
				Vec3 rel = helper.relativeVec(drowned.position());
				boolean under = helper.getLevel().getFluidState(BlockPos.containing(player.getEyePosition())).is(net.minecraft.tags.FluidTags.WATER);
				if (tick[0] < 1200 && !(rel.x > 11.5 && player.getY() < startY - 2.0 && under)) {
					return;
				}
				helper.assertTrue(rel.x > 11.5, "it should have dragged the player out over the deep pit, at " + rel);
				helper.assertTrue(player.getY() < startY - 2.0, "the player should be pulled under, y " + player.getY());
				helper.assertTrue(under, "the player's eyes should be under water");
				helper.assertTrue(!drowned.isSwimming(), "it drags upright in water");
				mind(drowned).release(drowned, false);
				drowned.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
			if (tick[0] == 80 && !grabbed[0]) {
				helper.fail("the drowned should have grabbed the player within 4 s, state " + mind(drowned).state() + " stared " + mind(drowned).isStared());
			}
		});
	}

	/**
	 * The grip starts at half, tightens while it drags, and hits loosen it: a fist hit a little, two fast axe hits all
	 * the way (at 0 it lets go).
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_grip", structure = FIELD, maxTicks = 100)
	public void gripLoosensWithHitsAndTightensWhileDragging(GameTestHelper helper) {
		Drowned drowned = drowned(helper, 9.5, 7.0, 8.5);
		Villager villager = helper.spawn(EntityTypes.VILLAGER, new Vec3(9.5, 7.0, 9.5));
		ServerPlayer friend = playerOnLand(helper, 5.5, 8.5, -90.0F, 0.0F);
		ServerLevel level = helper.getLevel();
		float[] before = {0.0F};
		helper.runAtTickTime(2, () -> {
			mind(drowned).grab(drowned, level, villager);
			helper.assertTrue(villager.getVehicle() == drowned, "the villager should be held");
			helper.assertTrue(mind(drowned).grip() == DrownedTuning.GRIP_START, "the grip should start at half, " + mind(drowned).grip());
		});
		helper.runAtTickTime(4, () -> {
			before[0] = mind(drowned).grip();
			drowned.hurtServer(level, level.damageSources().playerAttack(friend), 1.0F);
			float drop = before[0] - mind(drowned).grip();
			helper.assertTrue(drop > 7 && drop < 11 && villager.getVehicle() == drowned, "a fist hit should loosen it a little, by " + drop);
			before[0] = mind(drowned).grip();
		});
		helper.runAtTickTime(44, () -> {
			float rise = mind(drowned).grip() - before[0];
			helper.assertTrue(Math.abs(rise - 40 * DrownedTuning.GRIP_RISE_PER_TICK) < 0.6, "it should tighten while it drags, by " + rise);
			friend.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
			drowned.hurtServer(level, level.damageSources().playerAttack(friend), 9.0F);
			helper.assertTrue(villager.getVehicle() == drowned, "one axe hit shouldn't free it yet, grip " + mind(drowned).grip());
		});
		helper.runAtTickTime(56, () -> {
			drowned.hurtServer(level, level.damageSources().playerAttack(friend), 9.0F);
			helper.assertTrue(villager.getVehicle() == null, "two fast axe hits should loosen it to nothing, grip " + mind(drowned).grip());
			helper.assertTrue(mind(drowned).state() != DrownedMind.State.DRAG, "it should have let go");
			drowned.discard();
			villager.discard();
			TestPlayers.remove(helper, friend);
			helper.succeed();
		});
	}

	/**
	 * Another drowned nearby swims over and grabs the other leg: the grip then tightens faster, hits loosen it less, and
	 * when the grip breaks both let go.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_join", structure = FIELD, maxTicks = 300)
	public void secondDrownedJoinsAndHoldsHarder(GameTestHelper helper) {
		Drowned drowned = drowned(helper, 9.5, 7.0, 8.5);
		Drowned other = drowned(helper, 15.5, 1.0, 6.5);
		Villager villager = helper.spawn(EntityTypes.VILLAGER, new Vec3(9.5, 7.0, 9.5));
		ServerPlayer friend = playerOnLand(helper, 5.5, 8.5, -90.0F, 0.0F);
		ServerLevel level = helper.getLevel();
		helper.runAtTickTime(2, () -> mind(drowned).grab(drowned, level, villager));
		float[] at = {-1.0F, 0.0F};
		helper.onEachTick(() -> {
			if (at[0] < 0 && mind(other).state() == DrownedMind.State.HELP) {
				helper.assertTrue(mind(other).leader() == drowned && mind(drowned).holdingHelpers() == 1, "it should hold on beside the first");
				helper.assertTrue(other.distanceTo(villager) < 2.0, "it should be at the victim's feet, " + other.distanceTo(villager));
				mind(drowned).setGrip(60.0F);
				at[0] = helper.getTick();
			} else if (at[0] > 0 && helper.getTick() == at[0] + 20) {
				float rise = mind(drowned).grip() - 60.0F;
				float expected = 20 * DrownedTuning.GRIP_RISE_PER_TICK * (1.0F + DrownedTuning.GRIP_RISE_PER_HELPER);
				helper.assertTrue(Math.abs(rise - expected) < 0.6, "with two holding it should tighten faster: " + rise + " (want " + expected + ")");
				at[1] = mind(drowned).grip();
				other.hurtServer(level, level.damageSources().playerAttack(friend), 1.0F);
				float drop = at[1] - mind(drowned).grip();
				float single = DrownedMind.gripPoints(level, ItemStack.EMPTY, 1.0F);
				helper.assertTrue(Math.abs(drop - single / (1.0F + DrownedTuning.GRIP_EXTRA_HOLDER_DIVISOR)) < 0.3,
						"a hit on the helper should loosen the shared grip, less: " + drop);
				mind(drowned).setGrip(1.0F);
				drowned.hurtServer(level, level.damageSources().playerAttack(friend), 1.0F);
				helper.assertTrue(villager.getVehicle() == null, "at 0 the grip breaks");
				helper.assertTrue(mind(other).state() != DrownedMind.State.HELP && mind(other).leader() == null, "the helper lets go too, " + mind(other).state());
				drowned.discard();
				other.discard();
				villager.discard();
				TestPlayers.remove(helper, friend);
				helper.succeed();
			}
		});
	}

	/**
	 * The grip tightens to full while it drags, and at full grip its hits are at their worst: 4 damage, 3 bubbles of air.
	 * (From one second short of full, not the whole 10 s from a fresh grab.)
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_tight", structure = FIELD, maxTicks = 60)
	public void gripTightensToFullAndHitsHarder(GameTestHelper helper) {
		Drowned drowned = drowned(helper, 9.5, 7.0, 8.5);
		Villager villager = helper.spawn(EntityTypes.VILLAGER, new Vec3(9.5, 7.0, 9.5));
		Villager fresh = helper.spawn(EntityTypes.VILLAGER, new Vec3(3.5, 9.0, 12.5));
		ServerLevel level = helper.getLevel();
		villager.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 4));
		villager.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600));
		helper.runAtTickTime(2, () -> {
			mind(drowned).grab(drowned, level, villager);
			helper.assertTrue(mind(drowned).escalation() == 0.0F, "a fresh grab is at the start values");
			mind(drowned).setGrip(DrownedTuning.GRIP_FULL - 20 * DrownedTuning.GRIP_RISE_PER_TICK);
		});
		helper.runAtTickTime(2 + 30, () -> {
			helper.assertTrue(mind(drowned).grip() == DrownedTuning.GRIP_FULL && mind(drowned).escalation() == 1.0F,
					"dragging, the grip should have tightened to full, " + mind(drowned).grip());
			fresh.setAirSupply(300);
			float health = fresh.getHealth();
			DrownedMind.hit(drowned, level, fresh, mind(drowned).escalation());
			helper.assertTrue(fresh.getAirSupply() == 300 - DrownedTuning.HIT_AIR_LOSS_FULL, "a full-grip hit takes 3 bubbles, air " + fresh.getAirSupply());
			helper.assertTrue(health - fresh.getHealth() == DrownedTuning.HIT_DAMAGE_FULL, "a full-grip hit does 4, did " + (health - fresh.getHealth()));
			mind(drowned).release(drowned, false);
			drowned.discard();
			villager.discard();
			fresh.discard();
			helper.succeed();
		});
	}

	/** Lurking, its eyes are just above the water; stared at, it sinks below; looked away from (out of reach), it rises again. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_stare", structure = FIELD, maxTicks = 120)
	public void staredAtItSinks(GameTestHelper helper) {
		Drowned drowned = lurker(helper);
		double surface = spot(helper).surfaceY();
		ServerPlayer player = playerOnLand(helper, 1.5, 8.5, -90.0F, 10.0F);
		int[] tick = {0};
		helper.onEachTick(() -> {
			tick[0]++;
			// Look straight at its head for 40 ticks, then away.
			if (tick[0] <= 40) {
				lookAt(player, DrownedMind.lurkPoint(spot(helper)));
			} else {
				face(player, 90.0F, 0.0F);
			}
			if (tick[0] == 40) {
				helper.assertTrue(mind(drowned).isSunk() && drowned.isCrouching(), "stared at, it should sink (and crouch)");
				helper.assertTrue(drowned.getY() + drowned.getBbHeight() < surface + 0.1, "its head should be at or under the surface: top "
						+ (drowned.getY() + drowned.getBbHeight()) + " surface " + surface);
			}
			if (tick[0] == 90) {
				helper.assertTrue(!mind(drowned).isSunk() && mind(drowned).state() == DrownedMind.State.LURK, "looked away from, it should lurk again, state "
						+ mind(drowned).state());
				helper.assertTrue(drowned.getEyeY() > surface, "its eyes should be above the water: eyes " + drowned.getEyeY() + " surface " + surface);
				helper.assertTrue(!drowned.isSwimming(), "it lurks upright");
				drowned.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	static void lookAt(ServerPlayer player, Vec3 target) {
		Vec3 d = target.subtract(player.getEyePosition());
		float yaw = (float) (Math.atan2(d.z, d.x) * 180.0 / Math.PI) - 90.0F;
		float pitch = (float) -(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0 / Math.PI);
		face(player, yaw, pitch);
	}

	// --- milestone -------------------------------------------------------------------------------

	/** Spawned in the deep pit with a player on the shore, it swims to a 2-deep lurk spot by the shore and lurks there facing it. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_travel", structure = FIELD, maxTicks = 400)
	public void swimsToALurkSpotNearThePlayer(GameTestHelper helper) {
		Drowned drowned = drowned(helper, 16.5, 1.0, 8.5);
		ServerPlayer player = playerOnLand(helper, 2.5, 8.5, 90.0F, 0.0F);
		helper.succeedWhen(() -> {
			face(player, 90.0F, 0.0F);
			DrownedMind mind = mind(drowned);
			helper.assertTrue(mind.state() == DrownedMind.State.LURK, "should reach a lurk spot, state " + mind.state() + " at " + helper.relativeVec(drowned.position()) + "; " + io.github.bubba8587.shared.test.Explain.entity(helper, drowned));
			Vec3 rel = helper.relativeVec(drowned.position());
			// Any 2-deep column within 3 blocks of land is a spot: by the bank (facing -x) or by the pool's side walls,
			// which are 1-block piers you can stand on (facing +z or -z). Flaky until 2026-11-16: this asserted the bank.
			helper.assertTrue(rel.x >= 7.0 && rel.x < 12.0, "the lurk spot should be in the shallows, at " + rel);
			helper.assertTrue(mind.spot() != null && Math.abs(net.minecraft.util.Mth.wrapDegrees(drowned.getYRot() - mind.spot().shoreYaw())) < 30.0F,
					"it should face its spot's shore, yaw " + drowned.getYRot() + " spot " + mind.spot());
			float yaw = mind.spot().shoreYaw() * net.minecraft.util.Mth.DEG_TO_RAD;
			boolean land = false;
			for (int step = 1; step <= 3 && !land; step++) {
				BlockPos ahead = BlockPos.containing(drowned.getX() - net.minecraft.util.Mth.sin(yaw) * step, mind.spot().surfaceY() - 0.5, drowned.getZ() + net.minecraft.util.Mth.cos(yaw) * step);
				land = !helper.getLevel().getBlockState(ahead).getCollisionShape(helper.getLevel(), ahead).isEmpty();
			}
			helper.assertTrue(land, "land (the bank or a wall's top) should be within 3 blocks ahead of it, yaw " + drowned.getYRot());
			drowned.discard();
			TestPlayers.remove(helper, player);
		});
	}

	/** Facing the water, nobody is grabbed (back turned only); a creative player isn't grabbed either. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_facing", structure = FIELD, maxTicks = 100)
	public void onlyBacksTurnedAreGrabbed(GameTestHelper helper) {
		Drowned drowned = lurker(helper);
		ServerPlayer facing = playerOnLand(helper, 5.5, 7.5, -90.0F, 0.0F);
		@SuppressWarnings("deprecation")
		ServerPlayer creative = helper.makeMockServerPlayerInLevel();
		creative.setGameMode(GameType.CREATIVE);
		Vec3 abs = helper.absoluteVec(new Vec3(5.5, 9.0, 10.5));
		creative.snapTo(abs.x, abs.y, abs.z, 90.0F, 0.0F);
		creative.setYHeadRot(90.0F);
		helper.assertTrue(creative.isCreative(), "the creative player should be in creative");
		helper.runAtTickTime(80, () -> {
			helper.assertTrue(facing.getVehicle() == null, "a player facing it shouldn't be grabbed");
			helper.assertTrue(creative.getVehicle() == null, "a creative player shouldn't be grabbed");
			helper.assertTrue(mind(drowned).state() == DrownedMind.State.LURK, "it should still lurk, state " + mind(drowned).state());
			drowned.discard();
			TestPlayers.remove(helper, facing);
			TestPlayers.remove(helper, creative);
			helper.succeed();
		});
	}

	/** Its small hits knock air out; Water Breathing stops that (vanilla: no air lost). */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_air", structure = FIELD, maxTicks = 40)
	public void hitsKnockAirOutUnlessWaterBreathing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Drowned a = drowned(helper, 9.5, 7.0, 4.5);
		Drowned b = drowned(helper, 9.5, 7.0, 11.5);
		Villager plain = helper.spawn(EntityTypes.VILLAGER, new Vec3(9.5, 7.0, 5.5));
		Villager breathing = helper.spawn(EntityTypes.VILLAGER, new Vec3(9.5, 7.0, 12.5));
		breathing.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600));
		helper.runAtTickTime(2, () -> {
			mind(a).grab(a, level, plain);
			mind(b).grab(b, level, breathing);
			plain.setAirSupply(300);
			breathing.setAirSupply(300);
			DrownedMind.hit(a, level, plain);
			DrownedMind.hit(b, level, breathing);
			helper.assertTrue(plain.getAirSupply() <= 300 - DrownedTuning.HIT_AIR_LOSS, "a hit should knock air out, air " + plain.getAirSupply());
			helper.assertTrue(breathing.getAirSupply() == 300, "Water Breathing: no air lost, air " + breathing.getAirSupply());
			mind(a).release(a, false);
			mind(b).release(b, false);
			a.discard();
			b.discard();
			plain.discard();
			breathing.discard();
			helper.succeed();
		});
	}

	/** Axes, Impaling and Knockback count extra against the grip. */
	@GameTest(maxTicks = 5)
	public void gripPointsFavourAxesImpalingKnockback(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		float sword = DrownedMind.gripPoints(level, new ItemStack(Items.IRON_SWORD), 6.0F);
		float axe = DrownedMind.gripPoints(level, new ItemStack(Items.IRON_AXE), 6.0F);
		ItemStack impaling = new ItemStack(Items.TRIDENT);
		impaling.enchant(enchantments.getOrThrow(Enchantments.IMPALING), 3);
		ItemStack knockback = new ItemStack(Items.IRON_SWORD);
		knockback.enchant(enchantments.getOrThrow(Enchantments.KNOCKBACK), 2);
		helper.assertTrue(axe == sword * DrownedTuning.GRIP_AXE_MULTIPLIER, "axe " + axe + " sword " + sword);
		helper.assertTrue(DrownedMind.gripPoints(level, impaling, 6.0F) == sword + 3 * DrownedTuning.GRIP_IMPALING_POINTS_PER_LEVEL, "impaling");
		helper.assertTrue(DrownedMind.gripPoints(level, knockback, 6.0F) == sword + 2 * DrownedTuning.GRIP_KNOCKBACK_POINTS_PER_LEVEL, "knockback");
		helper.succeed();
	}

	/** Much stronger: tuned health and armor; never spawns with a trident. */
	@GameTest(maxTicks = 5)
	public void strongerAndNoTridents(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int i = 0; i < 200; i++) {
			Drowned drowned = EntityTypes.DROWNED.create(level, EntitySpawnReason.NATURAL);
			helper.assertTrue(drowned != null, "drowned");
			drowned.finalizeSpawn(level, level.getCurrentDifficultyAt(helper.absolutePos(BlockPos.ZERO)), EntitySpawnReason.NATURAL, null);
			helper.assertTrue(!drowned.getMainHandItem().is(Items.TRIDENT), "no drowned should spawn with a trident");
			if (i == 0) {
				helper.assertTrue(drowned.getAttributeValue(Attributes.MAX_HEALTH) == DrownedTuning.MAX_HEALTH && drowned.getHealth() == (float) DrownedTuning.MAX_HEALTH, "health");
				helper.assertTrue(drowned.getAttributeValue(Attributes.ARMOR) == DrownedTuning.ARMOR, "armor");
			}
			drowned.discard();
		}
		helper.succeed();
	}

	/** Spawner and trial spawner drowned stay vanilla (owner, 2026-11-16): vanilla health, tridents possible, the flag survives a save. */
	@GameTest(maxTicks = 5)
	public void spawnerDrownedStayVanilla(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int tridents = 0;
		for (int i = 0; i < 200; i++) {
			Drowned drowned = EntityTypes.DROWNED.create(level, EntitySpawnReason.SPAWNER);
			drowned.finalizeSpawn(level, level.getCurrentDifficultyAt(helper.absolutePos(BlockPos.ZERO)), i % 2 == 0 ? EntitySpawnReason.SPAWNER : EntitySpawnReason.TRIAL_SPAWNER, null);
			helper.assertTrue(((DrownedAccess) drowned).brm$isVanilla(), "a spawner drowned should be vanilla");
			helper.assertTrue(drowned.getMaxHealth() == 20.0F && drowned.getHealth() == 20.0F, "vanilla health, got " + drowned.getMaxHealth());
			if (drowned.getMainHandItem().is(Items.TRIDENT)) {
				tridents++;
			}
			if (i == 0) {
				var output = net.minecraft.world.level.storage.TagValueOutput.createWithoutContext(net.minecraft.util.ProblemReporter.DISCARDING);
				drowned.saveWithoutId(output);
				Drowned loaded = EntityTypes.DROWNED.create(level, EntitySpawnReason.LOAD);
				loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
				helper.assertTrue(((DrownedAccess) loaded).brm$isVanilla() && loaded.getMaxHealth() == 20.0F, "the vanilla flag should survive a save");
				loaded.discard();
			}
			drowned.discard();
		}
		helper.assertTrue(tridents > 0, "vanilla drowned can still spawn with tridents");
		helper.succeed();
	}

	// --- ways out: the player-action table's cells (specs/drowned/README.md "Player actions") -------------------

	/**
	 * The pool split by a wall (x 12, three blocks over the surface, across the whole structure): the pit's drowned
	 * can't reach any of the shallows' lurk spots. A survival player stands still on the bank, back to the water.
	 */
	static Drowned walledOff(GameTestHelper helper, ServerPlayer[] player) {
		for (int z = 0; z < 16; z++) {
			for (int y = 7; y <= 10; y++) {
				helper.setBlock(12, y, z, net.minecraft.world.level.block.Blocks.STONE);
			}
		}
		player[0] = playerOnLand(helper, 2.5, 8.5, 90.0F, 0.0F);
		return drowned(helper, 16.5, 1.0, 8.5);
	}

	/**
	 * A player standing still by spots the drowned can't reach: it gives the first up well inside its travel limit
	 * (a few failed paths, not one every tick) and picks another, and never lurks.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_unreach", structure = FIELD, maxTicks = 800)
	public void givesUpAnUnreachableSpotAndPicksAnother(GameTestHelper helper) {
		ServerPlayer[] player = new ServerPlayer[1];
		Drowned drowned = walledOff(helper, player);
		BlockPos[] first = {null};
		long[] travelFrom = {-1, -1};
		int[] paths = {0};
		Object[] lastPath = {null};
		helper.onEachTick(() -> {
			face(player[0], 90.0F, 0.0F);
			DrownedMind mind = mind(drowned);
			Object path = drowned.getNavigation().getPath();
			if (path != null && path != lastPath[0]) {
				paths[0]++;
			}
			lastPath[0] = path;
			helper.assertTrue(mind.state() != DrownedMind.State.LURK, "it can't reach any spot, so it should never lurk: " + mind.phases());
			if (first[0] == null && mind.state() == DrownedMind.State.TRAVEL && mind.spot() != null) {
				first[0] = mind.spot().floor();
				travelFrom[0] = helper.getTick();
			} else if (first[0] != null && travelFrom[1] < 0 && mind.state() != DrownedMind.State.TRAVEL) {
				travelFrom[1] = helper.getTick();
				long took = travelFrom[1] - travelFrom[0];
				helper.assertTrue(took <= DrownedTuning.TRAVEL_LIMIT + 20, "it should give the spot up within its travel limit, took " + took);
				String why = mind.phases().history().getLast().reason();
				helper.assertTrue(why.contains("can't reach") || why.contains("timed out"), "it should give up for can't-get-there, not: " + mind.phases());
			} else if (travelFrom[1] >= 0 && mind.state() == DrownedMind.State.TRAVEL && mind.spot() != null) {
				helper.assertTrue(!mind.spot().floor().equals(first[0]), "it should pick another spot, not the one it gave up: " + mind.phases());
				helper.assertTrue(paths[0] <= 3 * DrownedTuning.PATH_TRIES, "a few paths per spot, not one a tick: " + paths[0]);
				drowned.discard();
				TestPlayers.remove(helper, player[0]);
				helper.succeed();
			}
		});
	}

	/**
	 * A survival player at the edge turns their back, and as it winds up they step back behind a fence: it lunges but
	 * can't get over. The lunge ends within its limit and it backs off; the player is never grabbed.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_fence", structure = FIELD, maxTicks = 200)
	public void lungeAtAFencedPlayerEndsInTime(GameTestHelper helper) {
		Drowned drowned = lurker(helper);
		ServerPlayer player = playerOnLand(helper, 5.5, 8.5, 90.0F, 0.0F);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 4));
		long[] lunge = {-1};
		helper.onEachTick(() -> {
			face(player, 90.0F, 0.0F);
			DrownedMind mind = mind(drowned);
			helper.assertTrue(player.getVehicle() == null, "it can't reach a player behind a fence: " + mind.phases());
			if (lunge[0] < 0 && mind.state() == DrownedMind.State.SURGE) {
				lunge[0] = helper.getTick();
				for (int z = 3; z <= 13; z++) {
					helper.setBlock(5, 9, z, net.minecraft.world.level.block.Blocks.OAK_FENCE);
				}
				Vec3 back = helper.absoluteVec(new Vec3(3.5, 9.0, 8.5));
				player.snapTo(back.x, back.y, back.z, 90.0F, 0.0F);
			} else if (lunge[0] >= 0 && mind.state() != DrownedMind.State.SURGE) {
				long took = helper.getTick() - lunge[0];
				helper.assertTrue(took <= DrownedTuning.SURGE_LIMIT + 20, "the lunge should end within its limit, took " + took);
				helper.assertTrue(mind.state() == DrownedMind.State.RETREAT, "a failed lunge backs off: " + mind.phases());
				drowned.discard();
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
			if (lunge[0] < 0 && helper.getTick() == 80) {
				helper.fail("a back turned at the edge should start a lunge: " + mind.phases());
			}
		});
	}

	/** A held player who switches to creative is let go within a second (vanilla's combat rules: monsters leave creative players be). */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_creative", structure = FIELD, maxTicks = 100)
	public void heldPlayerGoingCreativeIsLetGo(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Drowned drowned = drowned(helper, 9.5, 7.0, 8.5);
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		Vec3 abs = helper.absoluteVec(new Vec3(9.5, 7.0, 9.5));
		player.snapTo(abs.x, abs.y, abs.z, 0.0F, 0.0F);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 4));
		helper.runAtTickTime(2, () -> {
			mind(drowned).grab(drowned, level, player);
			helper.assertTrue(player.getVehicle() == drowned, "the survival player should be held");
		});
		helper.runAtTickTime(20, () -> {
			helper.assertTrue(player.getVehicle() == drowned, "still held while in survival: " + mind(drowned).phases());
			player.setGameMode(GameType.CREATIVE);
		});
		helper.runAtTickTime(40, () -> {
			helper.assertTrue(player.getVehicle() == null, "a creative player should be let go within a second: " + mind(drowned).phases());
			helper.assertTrue(mind(drowned).state() == DrownedMind.State.RETREAT, "letting go, it backs off: " + mind(drowned).phases());
			drowned.discard();
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/**
	 * A held player who lets a Riptide trident go in the water breaks free as the meter running out does: let go, and
	 * Not Today, Davy Jones is awarded (TridentRiptideMixin through DrownedMind.brokenFree).
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_riptide", structure = FIELD, maxTicks = 40)
	public void riptideBreaksFreeAndAwardsTheGripAdvancement(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Drowned drowned = drowned(helper, 16.5, 2.0, 8.5); // in the deep pit
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, drowned::discard);
		Vec3 abs = helper.absoluteVec(new Vec3(16.5, 2.0, 9.5));
		player.snapTo(abs.x, abs.y, abs.z, 0.0F, 0.0F);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 4));
		ItemStack trident = new ItemStack(Items.TRIDENT);
		trident.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.RIPTIDE), 1);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, trident);
		var breakGrip = level.getServer().getAdvancements().get(io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs.id("wild/break_grip"));
		helper.assertTrue(breakGrip != null, "wild/break_grip missing");
		helper.runAtTickTime(2, () -> {
			mind(drowned).grab(drowned, level, player);
			helper.assertTrue(player.getVehicle() == drowned, "the survival player should be held");
		});
		helper.runAtTickTime(6, () -> {
			player.baseTick(); // its in-water state now
			helper.assertTrue(player.isInWaterOrRain(), "set up: the held player is in the water at " + helper.relativeVec(player.position()));
			helper.assertFalse(player.getAdvancements().getOrStartProgress(breakGrip).isDone(), "awarded before breaking free");
			int heldTicks = trident.getUseDuration(player) - 12;
			trident.releaseUsing(level, player, heldTicks);
			helper.assertTrue(player.getVehicle() == null, "Riptide should break the grip: " + mind(drowned).phases());
			helper.assertTrue(player.getAdvancements().getOrStartProgress(breakGrip).isDone(), "breaking free with Riptide didn't award Not Today, Davy Jones");
			helper.succeed();
		});
	}

	/** A drowned saved while lurking (gravity off) comes back from the save with gravity on, sinking rather than hanging. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_reload", structure = FIELD, maxTicks = 5)
	public void savedWhileLurkingHasGravityAfterReload(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Drowned drowned = lurker(helper);
		helper.assertTrue(mind(drowned).state() == DrownedMind.State.LURK && drowned.isNoGravity(), "lurking hangs it with gravity off: " + mind(drowned).phases());
		var output = net.minecraft.world.level.storage.TagValueOutput.createWithoutContext(net.minecraft.util.ProblemReporter.DISCARDING);
		drowned.saveWithoutId(output);
		drowned.discard();
		Drowned loaded = EntityTypes.DROWNED.create(level, EntitySpawnReason.LOAD);
		loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
		helper.assertTrue(!loaded.isNoGravity(), "a drowned saved while lurking came back with gravity off");
		loaded.discard();
		helper.succeed();
	}

	/** Letting go with a recoil lifts the held player, and the lift is sent to the player's own game (vanilla's knockback flag). */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_release", structure = FIELD, maxTicks = 20)
	public void releaseLiftReachesTheHeldPlayer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Drowned drowned = drowned(helper, 9.5, 7.0, 8.5);
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		Vec3 abs = helper.absoluteVec(new Vec3(9.5, 7.0, 9.5));
		player.snapTo(abs.x, abs.y, abs.z, 0.0F, 0.0F);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 4));
		helper.runAtTickTime(2, () -> {
			mind(drowned).grab(drowned, level, player);
			helper.assertTrue(player.getVehicle() == drowned, "the survival player should be held");
			player.syncVelocity = false;
			double before = player.getDeltaMovement().y;
			mind(drowned).release(drowned, true);
			helper.assertTrue(player.getVehicle() == null, "still held after the release");
			helper.assertTrue(player.getDeltaMovement().y >= before + DrownedTuning.RELEASE_LIFT - 1.0E-6, "no lift: " + player.getDeltaMovement());
			helper.assertTrue(player.syncVelocity, "the lift isn't sent to the player's own game");
			drowned.discard();
			helper.succeed();
		});
	}

	/**
	 * Warded off (an avoid target in its brain, as a Totem of Warding's pulse leaves; Totems & Artifacts' WardingGameTest
	 * checks the pulse itself): lurking, dragging, backing off or travelling, it leaves the state within a tick or two,
	 * letting go of its victim, and rests (IDLE) once the scare wears off.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_warded", structure = FIELD, maxTicks = 500)
	public void wardedOffItLeavesEveryState(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = playerOnLand(helper, 3.5, 8.5, -90.0F, 0.0F);
		Drowned drowned = lurker(helper);
		Villager[] villager = new Villager[1];
		long[] at = new long[1];
		Runnable ward = () -> {
			drowned.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.AVOID_TARGET, player, 40L);
			at[0] = helper.getTick();
		};
		Runnable leftAtOnce = () -> {
			helper.assertTrue(mind(drowned).state() == DrownedMind.State.WARDED && mind(drowned).victim() == null && !drowned.isVehicle(),
					"warded off, it leaves what it was doing: " + mind(drowned).phases());
			helper.assertTrue(helper.getTick() - at[0] <= 2, "within a tick or two, took " + (helper.getTick() - at[0]));
		};
		int[] calmed = {0};
		Runnable rests = () -> {
			long rested = mind(drowned).phases().history().stream().filter(t -> t.from() == DrownedMind.State.WARDED && t.to() == DrownedMind.State.IDLE).count();
			helper.assertTrue(mind(drowned).state() != DrownedMind.State.WARDED && rested > calmed[0], "the scare over, it rests: " + mind(drowned).phases());
			calmed[0]++;
		};
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> {
					helper.assertTrue(mind(drowned).state() == DrownedMind.State.LURK, "lurking to start: " + mind(drowned).phases());
					ward.run();
				})
				.thenWaitUntil(leftAtOnce)
				.thenWaitUntil(rests)
				.thenExecute(() -> {
					villager[0] = helper.spawn(EntityTypes.VILLAGER, new Vec3(9.5, 7.0, 9.5));
					mind(drowned).grab(drowned, level, villager[0]);
				})
				.thenExecute(() -> {
					helper.assertTrue(villager[0].getVehicle() == drowned, "dragging: " + mind(drowned).phases());
					ward.run();
				})
				.thenWaitUntil(leftAtOnce)
				.thenExecute(() -> helper.assertTrue(villager[0].getVehicle() == null, "it let go of the villager"))
				.thenWaitUntil(rests)
				.thenExecute(() -> mind(drowned).grab(drowned, level, villager[0]))
				.thenExecute(() -> mind(drowned).release(drowned, false))
				.thenExecute(() -> {
					helper.assertTrue(mind(drowned).state() == DrownedMind.State.RETREAT, "backing off: " + mind(drowned).phases());
					ward.run();
				})
				.thenWaitUntil(leftAtOnce)
				.thenWaitUntil(rests)
				.thenExecute(() -> mind(drowned).pinTo(drowned, spot(helper)))
				.thenExecute(() -> {
					helper.assertTrue(mind(drowned).state() == DrownedMind.State.TRAVEL, "travelling: " + mind(drowned).phases());
					ward.run();
				})
				.thenWaitUntil(leftAtOnce)
				.thenExecute(() -> {
					drowned.discard();
					if (villager[0] != null) {
						villager[0].discard();
					}
					TestPlayers.remove(helper, player);
				})
				.thenSucceed();
	}

	/** Buried treasure holds a trident entry at TREASURE_TRIDENT_CHANCE. */
	@GameTest(maxTicks = 5)
	public void buriedTreasureCanHoldATrident(GameTestHelper helper) {
		var found = io.github.bubba8587.shared.test.LootLook.of(helper.getLevel(), BuiltInLootTables.BURIED_TREASURE, Items.TRIDENT);
		helper.assertTrue(found.stream().anyMatch(e -> Math.abs(e.chance() - DrownedTuning.TREASURE_TRIDENT_CHANCE) < 1.0E-4F),
				"buried treasure's trident entries: " + found.stream().map(io.github.bubba8587.shared.test.LootLook.Entry::chance).toList());
		helper.succeed();
	}
}
