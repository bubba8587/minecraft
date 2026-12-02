// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.warding.WardFleeGoal;
import io.github.bubba8587.bubbas_totems_artifacts.warding.Wards;
import io.github.bubba8587.bubbas_totems_artifacts.warding.WardingTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Warding (specs/totems-artifacts/warding.md "Warding", moved here: specs/totems-artifacts/README.md): the held Totem of Warding's pulse, ward
 * areas, loot. Core tests run through BubbasTotemsArtifactsCoreGameTest; the rest is milestone. The sleeper parts need
 * Bubba's Reworked Mobs (-PwithMobs) and pass at once without it. (Light and bells at sleepers stayed in Reworked Mobs.)
 */
public class WardingGameTest {
	private static final String FIELD = TestSupport.FIELD;

	// --- the held totem -----------------------------------------------------------------------------

	/**
	 * Core. Held in the main hand, the totem pulses once and goes on vanilla's item cooldown (the hotbar sweep); a
	 * zombie 4 blocks away runs from the holder. Works without Reworked Mobs.
	 */
	public void heldTotemPulsesAndScaresMonsters(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.0, 8.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(16, 1, 8));
		zombie.setTarget(player);

		totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
		helper.assertTrue(player.getCooldowns().isOnCooldown(totem), "no cooldown sweep after a pulse");
		helper.assertTrue(WardFleeGoal.isScared(zombie), "zombie within 8 blocks was not scared");

		double start = zombie.distanceTo(player);
		helper.runAfterDelay(40, () -> {
			double after = zombie.distanceTo(player);
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.assertTrue(after > start + 2.0, "zombie did not run: " + start + " -> " + after);
			helper.succeed();
		});
	}

	/**
	 * Core (with Reworked Mobs; passes at once without it). A pulse settles a stirred sleeper within 8 blocks by the calm
	 * points; a second tick on cooldown doesn't.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = TestSupport.FIELD, maxTicks = 20)
	public void pulseCalmsSleepers(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.0, 8.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		BlockPos sleeper = new BlockPos(9, 1, 8);
		TestSupport.Mobs.sleeper(helper, sleeper);
		TestSupport.Mobs.disturb(helper, sleeper, 70.0F);

		totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
		float calmed = TestSupport.Mobs.disturbance(helper, sleeper);
		helper.assertTrue(Math.abs(calmed - (70.0F - WardingTuning.PULSE_CALM_POINTS)) < 0.6F, "sleeper meter after the pulse: " + calmed);
		totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
		helper.assertTrue(Math.abs(TestSupport.Mobs.disturbance(helper, sleeper) - calmed) < 0.01F, "a second pulse while on cooldown");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * Milestone. Piglins and hoglins run on vanilla brains: a pulse sends them off like any monster, even mid-fight with the
	 * holder (their fight outranks their flight, so the pulse does what vanilla's own retreat does).
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = FIELD, maxTicks = 100)
	public void pulseSendsFightingPiglinsAndHoglinsAway(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 200, 4, false, false));
		Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.0, 8.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		var piglin = helper.spawn(EntityTypes.PIGLIN, new BlockPos(16, 1, 8));
		piglin.setBaby(false);
		piglin.setImmuneToZombification(true);
		piglin.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.GOLDEN_SWORD));
		var hoglin = helper.spawn(EntityTypes.HOGLIN, new BlockPos(8, 1, 8));
		hoglin.setBaby(false);
		hoglin.setImmuneToZombification(true);
		java.util.List<net.minecraft.world.entity.Mob> mobs = java.util.List.of(piglin, hoglin);
		double[] start = new double[2];
		helper.onEachTick(() -> player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F));
		helper.startSequence()
				.thenExecute(() -> mobs.forEach(m -> m.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET, player)))
				.thenIdle(5)
				.thenExecute(() -> {
					for (int i = 0; i < mobs.size(); i++) {
						start[i] = mobs.get(i).distanceTo(player);
					}
					totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
				})
				.thenIdle(40)
				.thenExecute(() -> {
					helper.getLevel().getServer().getPlayerList().remove(player);
					for (int i = 0; i < mobs.size(); i++) {
						var mob = mobs.get(i);
						helper.assertTrue(mob.distanceTo(player) > start[i] + 2.0, mob.getType().toShortString() + " did not run: " + start[i] + " -> "
								+ mob.distanceTo(player) + ", activity " + mob.getBrain().getActiveNonCoreActivity() + ", target " + mob.getTarget());
					}
				})
				.thenSucceed();
	}

	/** Monster types a pulse can't move (specs/totems-artifacts/warding.md, "Not affected"): no goals, or a brain with no way to flee. */
	private static final java.util.Set<String> UNMOVED = java.util.Set.of("minecraft:breeze", "minecraft:creaking", "minecraft:ender_dragon",
			"minecraft:ghast", "minecraft:phantom", "minecraft:piglin_brute", "minecraft:warden", "minecraft:zoglin");

	/**
	 * Milestone. The rule over every monster type (with -PwithMobs, Reworked Mobs' too): a pulse reaches each one through
	 * what moves it and never both ways. A brain with behaviours gets vanilla's retreat (its fight and walk target dropped,
	 * the holder its avoid target), a mob moved by goals gets the flee goal (and the avoid target, where its brain keeps
	 * one); only the listed types get neither.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = FIELD, maxTicks = 20)
	public void everyMonsterHearsThePulseThroughWhatMovesIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer holder = TestSupport.survivalPlayer(helper);
		Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.0, 8.5));
		holder.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		java.util.Set<String> unmoved = new java.util.TreeSet<>();
		java.util.List<String> wrong = new java.util.ArrayList<>();
		for (var type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
			if (!type.isEnabled(level.enabledFeatures()) || !(type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND) instanceof net.minecraft.world.entity.Mob mob)) {
				continue;
			}
			String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
			if (mob instanceof net.minecraft.world.entity.monster.Enemy) {
				mob.snapTo(at.x + 3.0, at.y, at.z, 0.0F, 0.0F);
				var brain = mob.getBrain();
				brain.setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET, holder);
				io.github.bubba8587.bubbas_totems_artifacts.warding.TotemOfWardingItem.scare(mob, holder);
				boolean byBrain = WardFleeGoal.isBrainDriven(mob);
				boolean byGoal = mob instanceof net.minecraft.world.entity.PathfinderMob p && WardFleeGoal.isScared(p);
				boolean avoids = brain.checkMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.AVOID_TARGET, net.minecraft.world.entity.ai.memory.MemoryStatus.VALUE_PRESENT)
						&& brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.AVOID_TARGET).get() == holder;
				boolean pacified = brain.checkMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.PACIFIED, net.minecraft.world.entity.ai.memory.MemoryStatus.VALUE_PRESENT);
				if (byBrain && byGoal) {
					wrong.add(id + ": a brain mob given the flee goal too");
				} else if (byBrain && (avoids || pacified) && brain.checkMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET, net.minecraft.world.entity.ai.memory.MemoryStatus.VALUE_PRESENT)) {
					wrong.add(id + ": told to retreat but still has its attack target");
				} else if (!byBrain && !byGoal && (avoids || pacified)) {
					wrong.add(id + ": an avoid target nothing moves it by");
				} else if (!byGoal && !avoids && !pacified) {
					unmoved.add(id);
				}
			}
			mob.discard();
		}
		level.getServer().getPlayerList().remove(holder);
		helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
		java.util.Set<String> expected = new java.util.TreeSet<>(UNMOVED);
		if (!TestSupport.withMobs()) {
			expected.add("minecraft:giant"); // vanilla's giant has no goals; Reworked Mobs gives it some
		}
		helper.assertTrue(unmoved.equals(expected), "monsters a pulse can't move: " + unmoved + ", expected " + expected);
		helper.succeed();
	}

	/**
	 * Milestone (with Reworked Mobs; passes at once without it). The Boss Piglin is a monster like any other (B18): a pulse
	 * stands him up off his throne and he backs off from the holder.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = FIELD, maxTicks = 100)
	public void pulseSendsTheBossPiglinOffHisThrone(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Vec3 at = helper.absoluteVec(new Vec3(4.5, 1.0, 8.5));
		player.snapTo(at.x, at.y, at.z, -90.0F, 0.0F);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		var boss = TestSupport.Mobs.seatedBossPiglin(helper, new Vec3(9.5, 1.0, 8.5), 90.0F);
		double[] start = new double[1];
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					helper.assertTrue(TestSupport.Mobs.bossSeated(boss), "not seated before the pulse: " + TestSupport.Mobs.minds(boss));
					start[0] = boss.distanceTo(player);
					totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
				})
				.thenIdle(60)
				.thenExecute(() -> {
					helper.getLevel().getServer().getPlayerList().remove(player);
					boss.discard();
					helper.assertFalse(TestSupport.Mobs.bossSeated(boss), "still on his throne after a pulse: " + TestSupport.Mobs.minds(boss));
					helper.assertTrue(boss.distanceTo(player) > start[0] + 2.0, "the boss did not back off: " + start[0] + " -> " + boss.distanceTo(player)
							+ " " + TestSupport.Mobs.minds(boss));
				})
				.thenSucceed();
	}

	/**
	 * Milestone (with Reworked Mobs; passes at once without it). A drowned dragging the holder lets go of them on a pulse
	 * (WARDED) and backs off: its mind yields to the flee goal instead of holding the drowned's legs.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = FIELD, maxTicks = 100)
	public void pulseMakesADraggingDrownedLetGo(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 200, 4, false, false));
		Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.0, 8.5));
		player.snapTo(at.x, at.y, at.z, 90.0F, 0.0F);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		var drowned = TestSupport.Mobs.drowned(helper, new Vec3(13.5, 1.0, 8.5));
		double[] start = new double[1];
		helper.startSequence()
				.thenExecute(() -> TestSupport.Mobs.drownedGrabs(helper, drowned, player))
				.thenIdle(5)
				.thenExecute(() -> {
					helper.assertTrue(player.getVehicle() == drowned, "not held before the pulse: " + TestSupport.Mobs.minds(drowned));
					totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertTrue(player.getVehicle() == null, "still held after a pulse: " + TestSupport.Mobs.minds(drowned));
					helper.assertTrue(TestSupport.Mobs.drownedState(drowned).equals("WARDED"), "not warded off: " + TestSupport.Mobs.minds(drowned));
					start[0] = drowned.distanceTo(player);
				})
				.thenIdle(60)
				.thenExecute(() -> {
					helper.getLevel().getServer().getPlayerList().remove(player);
					drowned.discard();
					helper.assertTrue(drowned.distanceTo(player) > start[0] + 2.0, "the drowned did not back off: " + start[0] + " -> "
							+ drowned.distanceTo(player) + " " + TestSupport.Mobs.minds(drowned));
				})
				.thenSucceed();
	}

	/**
	 * Milestone (with Reworked Mobs; passes at once without it). A giant spider waiting on its perch by its cocoon, where no
	 * flee goal can path from, is warded off by a pulse: it comes down, backs off on the ground, and once the scare wears
	 * off heads back to its cocoon.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = TestSupport.TALL_FIELD, maxTicks = 600)
	public void pulseBringsAPerchedGiantSpiderDown(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		for (int y = 1; y <= 6; y++) {
			helper.setBlock(new BlockPos(16, y, 12), net.minecraft.world.level.block.Blocks.SPRUCE_LOG);
		}
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 600, 4, false, false));
		Vec3 at = helper.absoluteVec(new Vec3(19.5, 1.0, 11.5));
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		helper.onEachTick(() -> player.snapTo(at.x, at.y, at.z, 90.0F, 0.0F));
		var giant = TestSupport.Mobs.giantSpider(helper, new Vec3(13.5, 1.0, 12.5));
		var pig = helper.spawn(EntityTypes.PIG, new Vec3(13.5, 1.0, 13.5));
		helper.assertTrue(TestSupport.Mobs.giantSnatches(helper, giant, pig), "no snatch");
		double[] start = new double[2];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(TestSupport.Mobs.giantTask(giant).equals("WAIT"), "cocoons the pig: " + TestSupport.Mobs.minds(giant)))
				.thenExecute(() -> {
					start[0] = Math.hypot(giant.getX() - at.x, giant.getZ() - at.z);
					start[1] = giant.getY();
					totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
				})
				.thenIdle(3)
				.thenExecute(() -> helper.assertTrue(TestSupport.Mobs.giantTask(giant).equals("WARDED"), "not warded off: " + TestSupport.Mobs.minds(giant)))
				.thenIdle(WardingTuning.FLEE_TICKS - 3)
				.thenExecute(() -> {
					double away = Math.hypot(giant.getX() - at.x, giant.getZ() - at.z);
					helper.assertTrue(giant.getY() < start[1] - 2.0, "still up its tree: " + helper.relativeVec(giant.position()) + " " + TestSupport.Mobs.minds(giant));
					helper.assertTrue(away > start[0] + 2.0, "did not back off: " + start[0] + " -> " + away + " " + TestSupport.Mobs.minds(giant));
				})
				.thenIdle(io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTuning.GIANT_WARDED_TICKS - WardingTuning.FLEE_TICKS + 20)
				.thenExecute(() -> {
					String task = TestSupport.Mobs.giantTask(giant);
					String minds = TestSupport.Mobs.minds(giant);
					helper.getLevel().getServer().getPlayerList().remove(player);
					giant.discard();
					helper.assertTrue(!task.equals("WARDED") && minds.contains("WARDED->RETURN"), "not back to its cocoon after the scare: " + minds);
				})
				.thenSucceed();
	}

	/**
	 * Milestone (with Reworked Mobs; passes at once without it). A ward goes up over a giant spider hauling its catch to its
	 * tree: whether the ward's walk-out goal takes its legs on the ground or the ward finds it up its trunk, it drops the
	 * catch (WARDED) and walks out.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = TestSupport.TALL_FIELD, maxTicks = 300)
	public void wardOverAGiantSpiderWithACatchSendsItOut(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		for (int y = 1; y <= 6; y++) {
			helper.setBlock(new BlockPos(8, y, 12), net.minecraft.world.level.block.Blocks.SPRUCE_LOG);
		}
		ServerLevel level = helper.getLevel();
		var giant = TestSupport.Mobs.giantSpider(helper, new Vec3(12.5, 1.0, 12.5));
		var pig = helper.spawn(EntityTypes.PIG, new Vec3(12.5, 1.0, 13.5));
		helper.assertTrue(TestSupport.Mobs.giantSnatches(helper, giant, pig), "no snatch");
		AABB area = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(4, 0, 4))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(16, 8, 20))));
		Object key = new Object();
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> {
					helper.assertTrue(TestSupport.Mobs.giantTask(giant).equals("HAUL"), "not hauling: " + TestSupport.Mobs.minds(giant));
					Wards.put(level, key, area, false, 400);
				})
				.thenWaitUntil(() -> {
					helper.assertTrue(pig.getVehicle() == null, "still carries its catch: " + TestSupport.Mobs.minds(giant));
					helper.assertFalse(area.contains(giant.position()), "still inside the ward at " + helper.relativeVec(giant.position()) + " " + TestSupport.Mobs.minds(giant));
				})
				.thenExecute(() -> {
					Wards.remove(level, key);
					giant.discard();
				})
				.thenSucceed();
	}

	/**
	 * Milestone (with Reworked Mobs; passes at once without it). A Wither Captain summoning stands still holding its legs;
	 * a pulse breaks its summoning off (WARDED) and it backs off.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = FIELD, maxTicks = 100)
	public void pulseBreaksAWitherCaptainsSummoning(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 200, 4, false, false));
		Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.0, 8.5));
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		helper.onEachTick(() -> player.snapTo(at.x, at.y, at.z, -90.0F, 0.0F));
		var captain = TestSupport.Mobs.captain(helper, new Vec3(15.5, 1.0, 8.5));
		double[] start = new double[1];
		helper.startSequence()
				.thenExecute(() -> {
					captain.setTarget(player);
					TestSupport.Mobs.captainSummons(helper, captain);
				})
				.thenIdle(5)
				.thenExecute(() -> {
					helper.assertTrue(TestSupport.Mobs.captainSummoning(captain), "not summoning before the pulse: " + TestSupport.Mobs.minds(captain));
					start[0] = captain.distanceTo(player);
					totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertTrue(TestSupport.Mobs.captainState(captain).equals("WARDED"), "not warded off: " + TestSupport.Mobs.minds(captain));
					helper.assertFalse(TestSupport.Mobs.captainSummoning(captain), "still summoning: " + TestSupport.Mobs.minds(captain));
				})
				.thenIdle(50)
				.thenExecute(() -> {
					helper.getLevel().getServer().getPlayerList().remove(player);
					TestSupport.Mobs.discardCaptain(helper, captain);
					helper.assertTrue(captain.distanceTo(player) > start[0] + 2.0, "the captain did not back off: " + start[0] + " -> "
							+ captain.distanceTo(player) + " " + TestSupport.Mobs.minds(captain));
				})
				.thenSucceed();
	}

	/**
	 * Milestone (with Reworked Mobs; passes at once without it). A vanilla spider resting up in a spun web drops down and
	 * scuttles away from the holder on a Totem of Warding pulse.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = TestSupport.TALL_FIELD, maxTicks = 120)
	public void pulseSendsARestingWebSpiderDownAndAway(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 200, 4, false, false));
		Vec3 at = helper.absoluteVec(new Vec3(10.5, 1.0, 12.5));
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		helper.onEachTick(() -> player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F));
		var spider = TestSupport.Mobs.restingWebSpider(helper, new Vec3(13.5, 1.0, 12.5), 4.5);
		double[] start = new double[2];
		helper.startSequence()
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertTrue(TestSupport.Mobs.webSpiderResting(spider), "spider should be resting in its web before pulse");
					start[0] = Math.hypot(spider.getX() - at.x, spider.getZ() - at.z);
					start[1] = spider.getY();
					totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
				})
				.thenIdle(60)
				.thenExecute(() -> {
					double away = Math.hypot(spider.getX() - at.x, spider.getZ() - at.z);
					boolean resting = TestSupport.Mobs.webSpiderResting(spider);
					double y = spider.getY();
					String minds = TestSupport.Mobs.minds(spider);
					helper.getLevel().getServer().getPlayerList().remove(player);
					spider.discard();
					helper.assertFalse(resting, "spider still resting in its web after pulse: " + minds);
					helper.assertTrue(y < start[1] - 1.5, "spider did not climb down from its web: " + start[1] + " -> " + y + " " + minds);
					helper.assertTrue(away > start[0] + 2.0, "spider did not scuttle away: " + start[0] + " -> " + away + " " + minds);
				})
				.thenSucceed();
	}

	/**
	 * Milestone (with Reworked Mobs; passes at once without it). A cave nest spider reeling a player up lets go on a Totem
	 * of Warding pulse and retreats back up into its nest instead of turning into a hostile ground spider.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = TestSupport.TALL_FIELD, maxTicks = 140)
	public void pulseMakesAReelingNestSpiderDropItsVictimAndRetreat(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 200, 4, false, false));
		Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.0, 12.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		var spider = TestSupport.Mobs.droppingNestSpider(helper, new Vec3(12.5, 9.0, 12.5), player);
		double[] yAtPulse = new double[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(player.getVehicle() == spider && TestSupport.Mobs.nestSpiderPhase(spider).equals("REELING"),
						"nest spider should latch and reel: " + TestSupport.Mobs.minds(spider)))
				.thenIdle(5)
				.thenExecute(() -> {
					yAtPulse[0] = spider.getY();
					totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertTrue(player.getVehicle() == null, "still held after pulse: " + TestSupport.Mobs.minds(spider));
					helper.assertTrue(TestSupport.Mobs.nestSpiderPhase(spider).equals("WARDED"), "not warded: " + TestSupport.Mobs.minds(spider));
				})
				.thenIdle(35)
				.thenExecute(() -> {
					double yNow = spider.getY();
					boolean alive = spider.isAlive() && !spider.isRemoved();
					String minds = TestSupport.Mobs.minds(spider);
					helper.getLevel().getServer().getPlayerList().remove(player);
					spider.discard();
					helper.assertTrue(alive, "nest spider converted/removed instead of retreating up its thread: " + minds);
					helper.assertTrue(yNow > yAtPulse[0] + 2.0, "nest spider did not climb back up: " + yAtPulse[0] + " -> " + yNow + " " + minds);
				})
				.thenSucceed();
	}

	/** Milestone. The totem in the off hand pulses too; in the backpack it does nothing. */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_pulse", structure = FIELD, maxTicks = 20)
	public void offHandPulsesBackpackDoesNot(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.0, 8.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		totem.inventoryTick(helper.getLevel(), player, null);
		helper.assertFalse(player.getCooldowns().isOnCooldown(totem), "pulsed from the backpack");
		totem.inventoryTick(helper.getLevel(), player, EquipmentSlot.OFFHAND);
		helper.assertTrue(player.getCooldowns().isOnCooldown(totem), "did not pulse from the off hand");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	// --- wards -------------------------------------------------------------------------------------

	/**
	 * A ward over part of the field: natural monster spawns are refused inside it (not animals, not outside); a
	 * zombie inside walks out. Works without Reworked Mobs.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_ward", structure = TestSupport.FIELD, maxTicks = 300)
	public void wardStopsSpawnsAndSendsMonstersOut(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		AABB area = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 0, 0))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(10, 4, 16))));
		Object key = new Object();
		Wards.put(level, key, area, true, 400);
		BlockPos inside = helper.absolutePos(new BlockPos(5, 1, 8));
		BlockPos outside = helper.absolutePos(new BlockPos(20, 1, 8));
		helper.assertTrue(Wards.blocksNaturalSpawn(level, EntityTypes.ZOMBIE, inside), "zombie may spawn inside a ward");
		helper.assertFalse(Wards.blocksNaturalSpawn(level, EntityTypes.COW, inside), "a ward stopped a cow");
		helper.assertFalse(Wards.blocksNaturalSpawn(level, EntityTypes.ZOMBIE, outside), "a ward stopped a spawn outside it");

		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(8, 1, 8));
		helper.succeedWhen(() -> {
			helper.assertFalse(area.contains(zombie.position()), "zombie still inside the ward at " + zombie.position());
			Wards.remove(level, key);
		});
	}

	/**
	 * Core (with Reworked Mobs; passes at once without it). A sleeper inside a full-pyramid ward never wakes, one inside
	 * a smaller ward hears as usual, and removing the ward lets it hear again.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_ward", structure = TestSupport.FIELD, maxTicks = 20)
	public void fullWardKeepsSleepersAsleep(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		ServerLevel level = helper.getLevel();
		AABB area = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 0, 0))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(10, 4, 16))));
		Object key = new Object();
		BlockPos sleeper = new BlockPos(3, 1, 3);
		TestSupport.Mobs.sleeper(helper, sleeper);
		Wards.put(level, key, area, true, 400);
		helper.assertTrue(TestSupport.Mobs.sensitivity(helper, sleeper) == 0.0F, "sleeper in a full ward can still wake");
		Wards.put(level, key, area, false, 400);
		helper.assertTrue(TestSupport.Mobs.sensitivity(helper, sleeper) == 1.0F, "a smaller ward calmed the sleeper");
		Wards.put(level, key, area, true, 400);
		Wards.remove(level, key);
		helper.assertTrue(TestSupport.Mobs.sensitivity(helper, sleeper) == 1.0F, "a removed ward still keeps the sleeper asleep");
		helper.succeed();
	}

	/**
	 * Core. Mobs that don't follow paths are held at the edge (owner): a slime pushed toward the ward every tick never
	 * gets in; a slime and a (baby) happy ghast that start inside drift out.
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_barrier", structure = TestSupport.FIELD, maxTicks = 300)
	public void wardPushesBackMobsThatDoNotPath(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		AABB area = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 0, 0))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(10, 6, 16))));
		Object key = new Object();
		Wards.put(level, key, area, false, 400);
		Slime outsider = helper.spawn(EntityTypes.SLIME, new BlockPos(13, 1, 4));
		outsider.setSize(1, true);
		Slime insider = helper.spawn(EntityTypes.SLIME, new BlockPos(8, 1, 12));
		insider.setSize(1, true);
		// A ghastling: an adult is 4 blocks wide and hits the test area's walls.
		var ghast = helper.spawn(EntityTypes.HAPPY_GHAST, new BlockPos(8, 1, 8));
		ghast.setAge(-24000);
		helper.onEachTick(() -> {
			outsider.setDeltaMovement(-0.3, outsider.getDeltaMovement().y, 0.0);
			helper.assertFalse(area.contains(outsider.position()), "a slime got into the ward at " + outsider.position());
		});
		helper.succeedWhen(() -> {
			helper.assertFalse(area.contains(insider.position()), "slime still inside at " + insider.position());
			helper.assertFalse(area.contains(ghast.position()), "happy ghast still inside at " + ghast.position());
			helper.assertTrue(outsider.getX() < area.maxX + 1.5, "the outside slime never reached the edge");
			Wards.remove(level, key);
		});
	}

	/**
	 * Milestone. A player steering a harnessed happy ghast into a ward is put back outside the edge (the server moves
	 * the vehicle and tells the rider's client, vanilla's vehicle correction).
	 */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_barrier", structure = FIELD, maxTicks = 20)
	public void riddenHappyGhastIsPushedOut(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		AABB area = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 0, 0))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(10, 6, 16))));
		Object key = new Object();
		Wards.put(level, key, area, false, 100);
		var ghast = helper.spawn(EntityTypes.HAPPY_GHAST, new BlockPos(9, 1, 8));
		ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(net.minecraft.world.item.Items.HARNESS.white()));
		ServerPlayer rider = TestSupport.survivalPlayer(helper);
		rider.snapTo(ghast.getX(), ghast.getY() + 4, ghast.getZ(), 0.0F, 0.0F);
		rider.startRiding(ghast, true, false);
		helper.assertTrue(ghast.getControllingPassenger() == rider, "the player isn't steering the ghast");
		helper.assertTrue(area.contains(ghast.position()), "ghast didn't start inside");
		helper.runAfterDelay(2, () -> {
			helper.assertFalse(area.contains(ghast.position()), "ridden ghast still inside at " + ghast.position());
			rider.stopRiding();
			level.getServer().getPlayerList().remove(rider);
			Wards.remove(level, key);
			helper.succeed();
		});
	}

	/** Milestone (with Reworked Mobs; passes at once without it). A ward over a seated Boss Piglin's throne sends him out like any monster. */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_ward", structure = FIELD, maxTicks = 300)
	public void wardOverTheBossPiglinsThroneSendsHimOut(GameTestHelper helper) {
		if (!TestSupport.withMobs()) {
			helper.succeed();
			return;
		}
		ServerLevel level = helper.getLevel();
		AABB area = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 0, 0))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(10, 4, 16))));
		Object key = new Object();
		Wards.put(level, key, area, false, 400);
		var boss = TestSupport.Mobs.seatedBossPiglin(helper, new Vec3(6.5, 1.0, 8.5), -90.0F);
		helper.succeedWhen(() -> {
			helper.assertFalse(area.contains(boss.position()), "the boss still inside the ward at " + boss.position() + " " + TestSupport.Mobs.minds(boss));
			Wards.remove(level, key);
			boss.discard();
		});
	}

	/** Milestone. A zombie outside a ward can't path to a point inside it: its path stops short, every node outside. */
	@GameTest(environment = "bubbas_totems_artifacts-test:warding_ward_path", structure = FIELD, maxTicks = 40)
	public void monstersDoNotPathIntoAWard(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		AABB area = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 0, 0))), Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(10, 4, 16))));
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(18, 1, 8));
		BlockPos goal = helper.absolutePos(new BlockPos(4, 1, 8));
		// Ground navigation only paths from the ground: wait for the zombie to land.
		helper.runAfterDelay(10, () -> {
			Path free = zombie.getNavigation().createPath(goal, 0);
			helper.assertTrue(free != null && free.canReach(), "test field has no path even without a ward");
			Object key = new Object();
			Wards.put(level, key, area, false, 100);
			Path path = zombie.getNavigation().createPath(goal, 0);
			Wards.remove(level, key);
			if (path != null) {
				helper.assertFalse(path.canReach(), "zombie found a path into the ward");
				for (int i = 0; i < path.getNodeCount(); i++) {
					Node node = path.getNode(i);
					helper.assertFalse(area.contains(node.x + 0.5, node.y + 0.5, node.z + 0.5), "path node inside the ward: " + node.asBlockPos());
				}
			}
			helper.succeed();
		});
	}

	/**
	 * Milestone (bug 2026-11-16, owner: a skeleton in an enclosed beacon ward was "stuck running/jittering"). A skeleton
	 * and a player shut in a stone room under a ward: with no way out, the skeleton counts as trapped, stops trying to
	 * leave and isn't pushed into the wall, so it fights (its bow goal runs).
	 */
	@GameTest(structure = FIELD, maxTicks = 200)
	public void trappedInAnEnclosedWardItStillFights(GameTestHelper helper) {
		// Room inside x 6..14, z 4..12, y 1..3; stone walls and roof round it.
		for (int x = 5; x <= 15; x++) {
			for (int z = 3; z <= 13; z++) {
				for (int y = 1; y <= 4; y++) {
					boolean wall = x == 5 || x == 15 || z == 3 || z == 13 || y == 4;
					helper.setBlock(new BlockPos(x, y, z), wall ? net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()
							: net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
				}
			}
		}
		ServerLevel level = helper.getLevel();
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Vec3 at = helper.absoluteVec(new Vec3(13.5, 1.0, 8.5));
		player.snapTo(at.x, at.y, at.z, 90.0F, 0.0F);
		Vec3 lo = helper.absoluteVec(new Vec3(6, 1, 4));
		Vec3 hi = helper.absoluteVec(new Vec3(15, 4, 13));
		AABB room = new AABB(Math.min(lo.x, hi.x), lo.y, Math.min(lo.z, hi.z), Math.max(lo.x, hi.x), hi.y, Math.max(lo.z, hi.z));
		Object key = new Object();
		Wards.put(level, key, room, false, 400);
		var skeleton = helper.spawn(EntityTypes.SKELETON, new BlockPos(7, 1, 8));
		skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.BOW));
		skeleton.setPersistenceRequired();
		helper.runAfterDelay(120, () -> {
			var running = ((io.github.bubba8587.bubbas_totems_artifacts.mixin.MobAccessor) skeleton).bta$goalSelector().getAvailableGoals().stream()
					.filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList();
			Wards.remove(level, key);
			level.getServer().getPlayerList().remove(player);
			helper.assertTrue(WardFleeGoal.isTrapped(skeleton), "with no way out it should count as trapped; running " + running);
			helper.assertFalse(running.contains("WardFleeGoal"), "still trying to leave: " + running);
			helper.assertTrue(running.contains("RangedBowAttackGoal"), "it should be fighting: " + running + ", target " + skeleton.getTarget());
			helper.succeed();
		});
	}
}
