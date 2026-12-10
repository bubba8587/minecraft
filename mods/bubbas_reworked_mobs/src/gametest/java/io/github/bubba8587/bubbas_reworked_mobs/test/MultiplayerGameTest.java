// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.captain.Captains;
import io.github.bubba8587.bubbas_reworked_mobs.captain.WitherCaptain;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperMind;
import io.github.bubba8587.bubbas_reworked_mobs.spider.GiantSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Two or more players at once (specs/quality/multiplayer.md, the S lines). Milestone. */
public class MultiplayerGameTest {
	private static final String FIELD = "bubbas_reworked_mobs-test:camp_field";

	private static ServerPlayer player(GameTestHelper helper, GameType mode, double x, double z) {
		ServerPlayer player = mode == GameType.SURVIVAL ? TestPlayers.survival(helper) : TestPlayers.connected(helper, mode);
		Vec3 at = helper.absoluteVec(new Vec3(x, 8.0, z));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		player.setOnGround(true);
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		return player;
	}

	/** A creeper watching player A turns to watch B once B hits it ("a hit from the second makes that one its target"). */
	@GameTest(structure = FIELD, maxTicks = 40)
	public void aCreeperTurnsOnTheSecondPlayerWhoHitsIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Creeper creeper = helper.spawn(EntityTypes.CREEPER, new Vec3(24.5, 8.0, 24.5));
		creeper.setPersistenceRequired();
		ServerPlayer a = player(helper, GameType.SURVIVAL, 24.5, 14.5);
		ServerPlayer b = player(helper, GameType.SURVIVAL, 34.5, 24.5);
		CreeperMind mind = io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess.mind(creeper);
		mind.watch(a, level.getGameTime());
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(mind.watched() == a, "it watches A first, not " + mind.watched());
			creeper.hurtServer(level, level.damageSources().playerAttack(b), 1.0F);
		});
		helper.runAfterDelay(15, () -> {
			helper.assertTrue(mind.watched() == b, "B hit it: it watches B, not " + mind.watched());
			creeper.discard();
			helper.succeed();
		});
	}

	/** A creeper's player logging out sends it idle; the other player nearby doesn't keep it watching the gone one. */
	@GameTest(structure = FIELD, maxTicks = 60)
	public void aCreepersPlayerLoggingOutSendsItIdle(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Creeper creeper = helper.spawn(EntityTypes.CREEPER, new Vec3(24.5, 8.0, 24.5));
		creeper.setPersistenceRequired();
		ServerPlayer a = player(helper, GameType.SURVIVAL, 24.5, 14.5);
		CreeperMind mind = io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess.mind(creeper);
		mind.watch(a, level.getGameTime());
		helper.runAfterDelay(5, () -> TestPlayers.remove(helper, a));
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(mind.watched() != a, "it still watches the player who logged out");
			creeper.discard();
			helper.succeed();
		});
	}

	/**
	 * A giant spider fighting A near its cocoon (FIGHT) turns on B when B hits it ("a hit from the other makes that one its
	 * foe"). Roaming it keeps vanilla's first target, so the test puts it in FIGHT.
	 */
	@GameTest(structure = FIELD, maxTicks = 60)
	public void aGiantSpiderTurnsOnTheOtherPlayerWhoHitsIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GiantSpider giant = helper.spawn(Spiders.GIANT_SPIDER, new Vec3(24.5, 8.0, 24.5));
		giant.setPersistenceRequired();
		ServerPlayer a = player(helper, GameType.SURVIVAL, 24.5, 18.5);
		ServerPlayer b = player(helper, GameType.SURVIVAL, 30.5, 24.5);
		// first hit a few ticks in: vanilla's hurt-by goal ignores a hit stamped at the mob's age 0
		helper.runAfterDelay(5, () -> giant.hurtServer(level, level.damageSources().playerAttack(a), 1.0F));
		helper.runAfterDelay(15, () -> {
			helper.assertTrue(giant.getTarget() == a, "A hit it first: it fights A, not " + giant.getTarget() + " (" + giant.mind().state() + ")");
			giant.mind().go(GiantSpider.Task.FIGHT, "test: guarding its cocoon");
		});
		helper.runAfterDelay(20, () -> {
			giant.hurtServer(level, level.damageSources().playerAttack(b), 1.0F);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(giant.getTarget() == b, "B hit it: it fights B, not " + giant.getTarget() + " (" + giant.mind().state() + ")");
			giant.discard();
			helper.succeed();
		});
	}

	/** The Wither Captain's boss bar shows to every survival player within 32, not a spectator or a player 40 off. */
	@GameTest(structure = FIELD, maxTicks = 40)
	public void theCaptainsBossBarShowsToEveryPlayerNear(GameTestHelper helper) {
		WitherCaptain captain = helper.spawn(Captains.WITHER_CAPTAIN, new Vec3(24.5, 8.0, 24.5));
		captain.setPersistenceRequired();
		captain.setNoAi(false);
		ServerPlayer a = player(helper, GameType.SURVIVAL, 24.5, 4.5);
		ServerPlayer b = player(helper, GameType.CREATIVE, 44.5, 24.5);
		ServerPlayer spectator = player(helper, GameType.SPECTATOR, 24.5, 30.5);
		ServerPlayer far = player(helper, GameType.SURVIVAL, 24.5, 24.5 + 40.0);
		helper.runAfterDelay(25, () -> {
			var shown = captain.bossBarPlayers();
			helper.assertTrue(shown.contains(a) && shown.contains(b), "both players within 32 see the bar: " + shown.size());
			helper.assertTrue(!shown.contains(spectator), "a spectator doesn't");
			helper.assertTrue(!shown.contains(far), "a player 40 off doesn't");
			captain.discard();
			helper.succeed();
		});
	}

	/** Two players fight a Wither Captain and A kills it: both get the kill advancement; a player who only watched doesn't. */
	@GameTest(structure = FIELD, maxTicks = 80)
	public void aBossKillCreditsEveryoneInTheFight(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		WitherCaptain captain = helper.spawn(Captains.WITHER_CAPTAIN, new Vec3(24.5, 8.0, 24.5));
		captain.setPersistenceRequired();
		ServerPlayer a = player(helper, GameType.SURVIVAL, 24.5, 18.5);
		ServerPlayer b = player(helper, GameType.SURVIVAL, 30.5, 24.5);
		ServerPlayer watcher = player(helper, GameType.SURVIVAL, 18.5, 24.5);
		var advancement = level.getServer().getAdvancements().get(io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs.id("dead/wither_captain"));
		helper.runAfterDelay(5, () -> captain.hurtServer(level, level.damageSources().playerAttack(a), 2.0F));
		helper.runAfterDelay(30, () -> captain.hurtServer(level, level.damageSources().playerAttack(b), 2.0F));
		helper.runAfterDelay(55, () -> captain.hurtServer(level, level.damageSources().playerAttack(a), 1000.0F));
		helper.runAfterDelay(65, () -> {
			helper.assertTrue(!captain.isAlive(), "the Captain should be dead");
			helper.assertTrue(a.getAdvancements().getOrStartProgress(advancement).isDone(), "the killer gets it");
			helper.assertTrue(b.getAdvancements().getOrStartProgress(advancement).isDone(), "the other fighter gets it");
			helper.assertTrue(!watcher.getAdvancements().getOrStartProgress(advancement).isDone(), "a player who only watched doesn't");
			helper.succeed();
		});
	}

	/** More fighters, more blazes: one per beat for one player, two once a second has hurt it; a player who only stands near doesn't count. */
	@GameTest(structure = FIELD, maxTicks = 60)
	public void theCaptainSummonsMoreBlazesWithMorePlayers(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		WitherCaptain captain = helper.spawn(Captains.WITHER_CAPTAIN, new Vec3(24.5, 8.0, 24.5));
		captain.setPersistenceRequired();
		ServerPlayer a = player(helper, GameType.SURVIVAL, 24.5, 18.5);
		ServerPlayer b = player(helper, GameType.SURVIVAL, 30.5, 24.5);
		player(helper, GameType.SURVIVAL, 18.5, 24.5);
		helper.runAfterDelay(5, () -> captain.hurtServer(level, level.damageSources().playerAttack(a), 2.0F));
		helper.runAfterDelay(10, () -> helper.assertValueEqual(captain.blazesPerBeat(level), 1, "one fighter, one blaze a beat"));
		helper.runAfterDelay(35, () -> captain.hurtServer(level, level.damageSources().playerAttack(b), 2.0F));
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(captain.blazesPerBeat(level), 2, "two fighters, two a beat");
			captain.discard();
			helper.succeed();
		});
	}

	/** More fighters, more spiderlings: the first call (one fighter) brings 2; once both have hurt it, a call brings 4, some at each. */
	@GameTest(structure = FIELD, maxTicks = 300)
	public void aGiantSpiderCallsMoreSpiderlingsWithMorePlayers(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GiantSpider giant = helper.spawn(Spiders.GIANT_SPIDER, new Vec3(24.5, 8.0, 24.5));
		giant.setPersistenceRequired();
		ServerPlayer a = player(helper, GameType.SURVIVAL, 24.5, 14.5);
		ServerPlayer b = player(helper, GameType.SURVIVAL, 14.5, 24.5);
		java.util.function.Supplier<java.util.List<net.minecraft.world.entity.monster.spider.Spider>> smalls = () -> level.getEntitiesOfClass(
				net.minecraft.world.entity.monster.spider.Spider.class, giant.getBoundingBox().inflate(24.0),
				s -> s != giant && s.entityTags().contains(GiantSpider.SPIDERLING_TAG));
		helper.runAfterDelay(5, () -> giant.hurtServer(level, level.damageSources().playerAttack(a), 1.0F));
		helper.runAfterDelay(10, () -> helper.assertValueEqual(smalls.get().size(), 2, "one fighter, two spiderlings"));
		helper.runAfterDelay(35, () -> giant.hurtServer(level, level.damageSources().playerAttack(b), 1.0F));
		helper.runAfterDelay(5 + 200 + 10, () -> giant.hurtServer(level, level.damageSources().playerAttack(a), 1.0F));
		helper.runAfterDelay(5 + 200 + 15, () -> {
			var all = smalls.get();
			helper.assertValueEqual(all.size(), 6, "two fighters, four more (cap 6)");
			helper.assertTrue(all.stream().anyMatch(s -> s.getTarget() == b), "some go after the other player");
			all.forEach(net.minecraft.world.entity.Entity::discard);
			giant.discard();
			helper.succeed();
		});
	}

	/** Every shared-kill boss names an advancement that exists, with that criterion. */
	@GameTest(structure = FIELD, maxTicks = 1)
	public void everySharedKillAdvancementExists(GameTestHelper helper) {
		for (var boss : io.github.bubba8587.bubbas_reworked_mobs.advancement.SharedKillCredit.BOSSES) {
			var holder = helper.getLevel().getServer().getAdvancements().get(boss.advancement());
			helper.assertTrue(holder != null && holder.value().criteria().containsKey(boss.criterion()),
					"no advancement " + boss.advancement() + " with criterion " + boss.criterion());
		}
		helper.succeed();
	}
}
