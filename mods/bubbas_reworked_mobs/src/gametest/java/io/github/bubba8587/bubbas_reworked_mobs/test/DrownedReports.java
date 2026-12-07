// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import io.github.bubba8587.shared.test.MobTrace;
import io.github.bubba8587.shared.test.Report;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: drowned traces as text (`python3 tools/report.py mobs <method>`; specs/drowned/README.md). */
public class DrownedReports {
	/** A player under water in the pit, then out on the bank: the hunt, and what the drowned does when they climb out. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_hunt_trace", structure = DrownedGameTest.FIELD, maxTicks = 320)
	public void swimmerHunt(GameTestHelper helper) {
		Drowned drowned = DrownedGameTest.drowned(helper, 16.5, 1.0, 5.5);
		ServerPlayer player = DrownedGameTest.swimmer(helper, 13.5, 6.0, 10.5);
		boolean[] done = {false};
		helper.onEachTick(() -> {
			if (!done[0]) {
				player.doTick();
			}
		});
		MobTrace trace = MobTrace.start(helper, "drowned-swimmer-hunt",
				"Drowned on the pit floor (16.5 1 5.5); a survival player floats under water in the pit (13.5 6 10.5), then is put on the bank at tick 40, back in the water at tick 160.",
				drowned, player, 10);
		trace.at(1, "player floats under water in the pit", () -> {
		});
		trace.at(40, "player climbs out onto the bank", () -> {
			net.minecraft.world.phys.Vec3 land = helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 9.0, 8.5));
			player.stopRiding();
			player.snapTo(land.x, land.y, land.z, 90.0F, 0.0F);
			player.setOnGround(true);
		});
		trace.at(160, "player jumps back into the pit", () -> {
			net.minecraft.world.phys.Vec3 water = helper.absoluteVec(new net.minecraft.world.phys.Vec3(13.5, 6.0, 10.5));
			player.snapTo(water.x, water.y, water.z, 90.0F, 0.0F);
			player.setOnGround(false);
		});
		helper.runAtTickTime(300, () -> {
			trace.write();
			done[0] = true;
			DrownedGameTest.mind(drowned).release(drowned, false);
			drowned.discard();
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/** A player sits in a boat over the pit: the hunt, the blows on the hull, the break and the grab. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_boat_trace", structure = DrownedGameTest.FIELD, maxTicks = 320)
	public void boatHunt(GameTestHelper helper) {
		Drowned drowned = DrownedGameTest.drowned(helper, 16.5, 1.0, 5.5);
		ServerPlayer player = DrownedGameTest.swimmer(helper, 14.5, 8.5, 8.5);
		var boat = helper.spawn(net.minecraft.world.entity.EntityTypes.OAK_BOAT, new net.minecraft.world.phys.Vec3(14.5, 8.5, 8.5));
		player.startRiding(boat, true, false);
		boolean[] done = {false};
		MobTrace trace = MobTrace.start(helper, "drowned-boat-hunt",
				"Drowned on the pit floor (16.5 1 5.5); a survival player sits in an oak boat on the water over the pit (14.5 8.5 8.5) and doesn't move.",
				drowned, player, 10);
		float[] hull = {0.0F};
		boolean[] broke = {false};
		helper.onEachTick(() -> {
			if (done[0]) {
				return;
			}
			player.doTick();
			if (boat.getDamage() > hull[0]) {
				trace.note("blow on the hull: boat damage " + boat.getDamage() + " (breaks above 40)");
			}
			hull[0] = boat.getDamage();
			if (!broke[0] && boat.isRemoved()) {
				broke[0] = true;
				trace.note("the boat breaks");
			}
		});
		helper.runAtTickTime(300, () -> {
			trace.write();
			done[0] = true;
			DrownedGameTest.mind(drowned).release(drowned, false);
			drowned.discard();
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/**
	 * What a boat break costs (specs/drowned/mind.md "Cost of a boat break"): three drowned pound a boat; every tick
	 * around the break, the rider's pickup of the boat's item and the grab: the server tick time, the packets the rider
	 * was sent (by type), the entities in the test area, and the advancements the rider earned.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_boat_trace", structure = DrownedGameTest.FIELD, maxTicks = 420)
	public void boatBreakCost(GameTestHelper helper) {
		List<Drowned> drowned = List.of(DrownedGameTest.drowned(helper, 16.5, 1.0, 5.5), DrownedGameTest.drowned(helper, 12.5, 1.0, 5.5),
				DrownedGameTest.drowned(helper, 16.5, 1.0, 11.5));
		ServerPlayer player = DrownedGameTest.swimmer(helper, 14.5, 8.5, 8.5);
		var boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(14.5, 8.5, 8.5));
		player.startRiding(boat, true, false);
		var server = helper.getLevel().getServer();
		var shown = server.getAdvancements().getAllAdvancements().stream().filter(a -> a.value().display().isPresent()).toList();
		Set<String> earned = new HashSet<>();
		for (var a : shown) {
			if (player.getAdvancements().getOrStartProgress(a).isDone()) {
				earned.add(a.id().toString());
			}
		}
		TestPlayers.drainSent(player);
		List<String> events = new ArrayList<>();
		long[] at = {-1, -1, -1}; // break, pickup, grab
		List<long[]> ticks = new ArrayList<>();
		List<String> sent = new ArrayList<>();
		boolean[] done = {false};
		helper.onEachTick(() -> {
			if (done[0]) {
				return;
			}
			long tick = helper.getTick();
			// The tick before this one, finished: its whole server time.
			long previous = server.getTickTimesNanos()[(server.getTickCount() - 1) % 100];
			player.doTick();
			Map<String, Integer> byType = new TreeMap<>();
			for (Object packet : TestPlayers.drainSent(player)) {
				byType.merge(packet.getClass().getSimpleName().replace("Clientbound", "").replace("Packet", ""), 1, Integer::sum);
			}
			int entities = helper.getLevel().getEntities((Entity) null, helper.getBounds(), e -> true).size();
			ticks.add(new long[] {tick, previous, entities});
			sent.add(byType.toString());
			if (at[0] < 0 && boat.isRemoved()) {
				at[0] = tick;
				events.add(tick + ": the boat breaks");
			}
			if (at[1] < 0 && player.getInventory().contains(new ItemStack(Items.OAK_BOAT))) {
				at[1] = tick;
				events.add(tick + ": the rider picks up the boat's item");
			}
			if (at[2] < 0 && player.getVehicle() instanceof Drowned) {
				at[2] = tick;
				events.add(tick + ": the rider is grabbed");
			}
			for (var a : shown) {
				if (!earned.contains(a.id().toString()) && player.getAdvancements().getOrStartProgress(a).isDone()) {
					earned.add(a.id().toString());
					events.add(tick + ": advancement earned " + a.id());
				}
			}
			if (at[2] >= 0 && tick >= at[2] + 6 || tick >= 400) {
				done[0] = true;
				writeBreakCost(ticks, sent, events, at);
				for (Drowned d : drowned) {
					DrownedGameTest.mind(d).release(d, false);
					d.discard();
				}
				TestPlayers.remove(helper, player);
				helper.succeed();
			}
		});
	}

	private static void writeBreakCost(List<long[]> ticks, List<String> sent, List<String> events, long[] at) {
		Report report = Report.named("drowned-boat-break-cost");
		report.line("Three drowned in the pit; a survival player in an oak boat on the water over it. Server tick: the whole server tick"
				+ " (every entity, our minds, vanilla's break, the pickup, any advancement); packets: all the server sent the rider that tick"
				+ " (a tick's packets can show on the next row).");
		report.blank();
		for (String event : events) {
			report.line("- " + event);
		}
		long[] normal = ticks.stream().filter(t -> t[0] > 20 && Arrays.stream(at).allMatch(e -> Math.abs(t[0] - e) > 3)).mapToLong(t -> t[1])
				.sorted().toArray();
		double median = normal.length == 0 ? 0.0 : normal[normal.length / 2] / 1.0E6;
		report.line(String.format(Locale.ROOT, "- an ordinary tick (away from those): median %.2f ms, worst %.2f ms, over %d ticks", median,
				normal.length == 0 ? 0.0 : normal[normal.length - 1] / 1.0E6, normal.length));
		report.blank();
		List<List<String>> rows = new ArrayList<>();
		for (int i = 0; i < ticks.size(); i++) {
			long tick = ticks.get(i)[0];
			if (Arrays.stream(at).noneMatch(e -> e >= 0 && Math.abs(tick - e) <= 2)) {
				continue;
			}
			// Tick n's own server time is read on tick n + 1.
			double ms = i + 1 < ticks.size() ? ticks.get(i + 1)[1] / 1.0E6 : Double.NaN;
			String what = tick == at[0] ? " (break)" : tick == at[1] && tick == at[2] ? " (pickup and grab)" : tick == at[1] ? " (pickup)"
					: tick == at[2] ? " (grab)" : "";
			rows.add(List.of(tick + what, String.format(Locale.ROOT, "%.2f", ms), String.format(Locale.ROOT, "%.1fx", median > 0 ? ms / median : 0.0),
					Long.toString(ticks.get(i)[2]), sent.get(i)));
		}
		report.table(List.of("Tick", "Server tick ms", "vs median", "Entities in area", "Packets to the rider"), rows);
		report.write();
	}

	/**
	 * The parts of a boat break, each timed on the server thread over many rounds, a fresh survival player each time: the
	 * first (cold: first time this session), then the median and worst of the rest.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_boat_trace", structure = DrownedGameTest.FIELD, maxTicks = 100)
	public void boatDestroyParts(GameTestHelper helper) {
		Drowned hitter = DrownedGameTest.drowned(helper, 16.5, 1.0, 5.5);
		hitter.setNoAi(true);
		var level = helper.getLevel();
		String[] names = {"A blow that doesn't break it", "Boat killed, rider aboard (the rider gets off)", "Boat item dropped",
				"Whole break (the killing blow: all three)", "Rider picks up the boat's item (vanilla: inventory_changed criteria, recipe unlocks)",
				"Rider grabbed: starts riding a drowned (Ankle Biter granted)"};
		int rounds = 25;
		long[][] took = new long[names.length][rounds];
		for (int round = 0; round < rounds; round++) {
			for (int part = 0; part < names.length; part++) {
				ServerPlayer rider = TestPlayers.survival(helper);
				var boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(12.5 + part, 8.5, 8.5));
				rider.startRiding(boat, true, false);
				var source = hitter.damageSources().mobAttack(hitter);
				ItemEntity item = null;
				if (part == 4) {
					rider.stopRiding();
					item = new ItemEntity(level, rider.getX(), rider.getY(), rider.getZ(), new ItemStack(Items.OAK_BOAT));
					item.setNoPickUpDelay();
					level.addFreshEntity(item);
				} else if (part == 5) {
					rider.stopRiding();
				}
				long t0 = System.nanoTime();
				switch (part) {
					case 0 -> boat.hurtServer(level, source, 1.0F);
					case 1 -> boat.kill(level);
					case 2 -> boat.spawnAtLocation(level, new ItemStack(Items.OAK_BOAT));
					case 3 -> boat.hurtServer(level, source, 1000.0F);
					case 4 -> {
						item.playerTouch(rider);
						rider.getAdvancements().flushDirty(rider, true);
					}
					default -> {
						rider.startRiding(hitter, true, true);
						rider.getAdvancements().flushDirty(rider, true);
					}
				}
				took[part][round] = System.nanoTime() - t0;
				rider.stopRiding();
				boat.discard();
				level.getEntitiesOfClass(ItemEntity.class, helper.getBounds(), e -> true).forEach(Entity::discard);
				TestPlayers.remove(helper, rider);
			}
		}
		List<List<String>> rows = new ArrayList<>();
		for (int part = 0; part < names.length; part++) {
			long[] warm = Arrays.copyOfRange(took[part], 1, rounds);
			Arrays.sort(warm);
			rows.add(List.of(names[part], ms(took[part][0]), ms(warm[warm.length / 2]), ms(warm[warm.length - 1])));
		}
		Report report = Report.named("drowned-boat-destroy-parts");
		report.line("Oak boats on the pit, a fresh survival rider for each, " + rounds + " rounds; ms on the server thread (a tick has 50 ms).");
		report.blank();
		report.table(List.of("Part", "First (cold)", "Median after", "Worst after"), rows);
		report.write();
		hitter.discard();
		helper.succeed();
	}

	private static String ms(long nanos) {
		return String.format(Locale.ROOT, "%.2f", nanos / 1.0E6);
	}

	/** A player stands still on the bank while every lurk spot is behind a wall: what the drowned in the pit does. */
	@GameTest(environment = "bubbas_reworked_mobs-test:drowned_unreach_trace", structure = DrownedGameTest.FIELD, maxTicks = 420)
	public void unreachableSpot(GameTestHelper helper) {
		ServerPlayer[] player = new ServerPlayer[1];
		Drowned drowned = DrownedGameTest.walledOff(helper, player);
		MobTrace trace = MobTrace.start(helper, "drowned-unreachable-spot",
				"Drowned in the pit (x 16.5); every 2-deep lurk spot is in the shallows behind a wall at x 12; a survival player stands still on the bank (x 2.5), back to the water.",
				drowned, player[0], 10);
		trace.at(1, "player stands still on the bank", () -> {
		});
		helper.runAtTickTime(400, () -> {
			trace.write();
			drowned.discard();
			TestPlayers.remove(helper, player[0]);
			helper.succeed();
		});
	}
}
