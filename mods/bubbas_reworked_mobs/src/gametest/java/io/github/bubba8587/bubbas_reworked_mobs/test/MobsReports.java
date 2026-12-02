// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampMemberMind;
import io.github.bubba8587.bubbas_reworked_mobs.spider.GiantSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTerritories;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTuning;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpunWeb;
import io.github.bubba8587.shared.test.Report;
import io.github.bubba8587.shared.test.MobTrace;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: mob timelines as text (`python3 tools/report.py mobs [name]`; specs/mob-behavior.md "Tracing"). */
public class MobsReports {
	private static final int TURNING_TICKS = 3600;

	/**
	 * Giant spider pathing (owner playtest: rapid turning on the spot at a low web between a short and a tall tree): a giant
	 * roams round its home web there for three minutes at night, then a vanilla spider from the same spot with the same
	 * area as its home; body turning per block moved, next to the vanilla spider's. A creative player watches from 24
	 * blocks up, as a player nearby keeps vanilla's idle timer from stopping the vanilla spider's stroll.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:spiders_night", structure = "bubbas_reworked_mobs-test:territory_field", maxTicks = 2 * TURNING_TICKS + 200)
	public void giantTurning(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GiantSpiderGameTest.shortAndTallTree(helper);
		GiantSpiderGameTest.onlooker(helper);
		Vec3 start = helper.absoluteVec(new Vec3(9.5, 1.0, 7.5));
		GiantSpiderGameTest.TurnMeter[] meter = new GiantSpiderGameTest.TurnMeter[1];
		GiantSpiderGameTest.TurnMeter[] giantMeter = new GiantSpiderGameTest.TurnMeter[1];
		GiantSpider[] giant = new GiantSpider[1];
		helper.onEachTick(() -> {
			if (meter[0] != null) {
				meter[0].tick();
			}
		});
		helper.startSequence()
				.thenExecute(() -> {
					giant[0] = GiantSpiderGameTest.giantAtItsWeb(helper, start);
					meter[0] = giantMeter[0] = new GiantSpiderGameTest.TurnMeter(helper, giant[0]);
				})
				.thenIdle(TURNING_TICKS)
				.thenExecute(() -> {
					SpunWeb home = giant[0].restWeb();
					AABB span = home.span();
					int radius = (int) Math.round(Math.max(span.getXsize(), span.getZsize()) * 0.5 + SpiderTuning.WEB_HOME_MARGIN);
					BlockPos hub = BlockPos.containing(home.getX(), start.y, home.getZ());
					SpiderTerritories.release(level, giant[0].getUUID());
					level.getEntitiesOfClass(SpunWeb.class, giant[0].getBoundingBox().inflate(40.0)).forEach(SpunWeb::discard);
					giant[0].discard();
					Spider spider = EntityTypes.SPIDER.create(level, EntitySpawnReason.COMMAND);
					spider.snapTo(start.x, start.y, start.z, 0.0F, 0.0F);
					spider.setPersistenceRequired();
					spider.setHomeTo(hub, radius);
					level.addFreshEntity(spider);
					meter[0] = new GiantSpiderGameTest.TurnMeter(helper, spider);
				})
				.thenIdle(TURNING_TICKS)
				.thenExecute(() -> {
					double ours = giantMeter[0].walkingPerBlock();
					double vanilla = meter[0].walkingPerBlock();
					Report report = Report.named("giant-turning").line("A giant spider roams round its home web (a low web between a short spruce and a tall one,"
							+ " its territory full), then a vanilla spider from the same spot, its home the ground under that web, the same radius; " + TURNING_TICKS / 20
							+ " s each, night, a creative player 24 blocks up. Body turning summed tick by tick, over blocks moved sideways; walking leaves out"
							+ " turns standing still (vanilla's idle look-around); a flip is a turn of over 45 degrees in one tick.").blank();
					report.table(List.of("Spider", "Moved (blocks)", "Turned (degrees)", "Turned standing still", "Flips", "Degrees per block", "Degrees per block walking (vanilla spider)",
							"Where it flipped most (test coords)"),
							List.of(row("giant spider, round its home web", giantMeter[0], ours, vanilla), row("vanilla spider, same spot and area", meter[0], vanilla, vanilla)));
					if (ours > 2.0 * vanilla) {
						report.flag("walking, the giant turns " + Report.num(ours / vanilla) + "x as much per block as a vanilla spider");
					}
					report.write();
				})
				.thenSucceed();
	}

	/**
	 * A giant spider snatches a pig, hauls it up a trunk and cocoons it, waits, comes down and prowls; a survival player
	 * in the dark draws it into a fight and hits it, then goes creative, and the giant walks back, climbs up and feeds.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:spiders_night", structure = SpiderGameTest.ROOM, maxTicks = 2000)
	public void giantCocoon(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int y = 1; y <= 12; y++) {
			helper.setBlock(new BlockPos(7, y, 4), net.minecraft.world.level.block.Blocks.SPRUCE_LOG);
		}
		GiantSpiderGameTest.fillGapUnder(helper, 9, 9);
		GiantSpider giant = Spiders.GIANT_SPIDER.create(level, EntitySpawnReason.COMMAND);
		Vec3 g = helper.absoluteVec(new Vec3(4.5, 1.0, 2.5));
		giant.snapTo(g.x, g.y, g.z, 0.0F, 0.0F);
		giant.setPersistenceRequired();
		level.addFreshEntity(giant);
		net.minecraft.world.entity.animal.pig.Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
		Vec3 p = helper.absoluteVec(new Vec3(4.5, 1.0, 3.5));
		pig.snapTo(p.x, p.y, p.z, 0.0F, 0.0F);
		level.addFreshEntity(pig);
		ServerPlayer player = CampMindsGameTest.player(helper, new Vec3(1.5, 1.0, 7.5));
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 90, 2, false, false));
		MobTrace trace = MobTrace.start(helper, "giant-cocoon-trace", "A giant spider by a lone spruce snatches a pig; a survival player stands in the"
				+ " nest room (open sides), in the dark. Prowling, the giant sees the player and fights; the player hits it, then goes creative. Night; every 20 ticks.", giant, player, 20);
		trace.at(1, "giant snatches the pig", () -> giant.snatch(level, pig))
				.at(300, "player hits it", () -> giant.hurtServer(level, level.damageSources().playerAttack(player), 1.0F))
				.at(340, "player goes creative", () -> player.setGameMode(GameType.CREATIVE));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getTick() > 340 && giant.task() == GiantSpider.Task.FEED, "feeds: " + MobTrace.minds(giant)))
				.thenIdle(40)
				.thenExecute(trace::write)
				.thenSucceed();
	}

	private static List<String> row(String name, GiantSpiderGameTest.TurnMeter m, double ours, double vanilla) {
		return List.of(name, Report.num(m.moved), Report.num(m.turned), Report.num(m.turnedStill), Integer.toString(m.flips), Report.num(m.perBlock()),
				Report.vs(ours, vanilla), m.flipSpots(3));
	}

	/** A camp zombie lured past its leash walks home, is hit and fights back, then walks home once the player is no foe. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, maxTicks = 1500)
	public void walkingHome(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Zombie zombie = CampMindsGameTest.campZombie(helper, CampMindsGameTest.LURED, CampMindsGameTest.HOME);
		ServerPlayer player = CampMindsGameTest.player(helper, new Vec3(16.5, 8.0, 42.5));
		MobTrace trace = MobTrace.start(helper, "walking-home-trace", "A camp zombie 37 blocks from its home (radius 4, leash 32), a survival"
				+ " player beside it. The player hits it while it walks home, then goes creative. Camp field, night; every 40 ticks.", zombie, player, 40);
		trace.at(60, "player hits it", () -> zombie.hurtServer(level, level.damageSources().playerAttack(player), 1.0F))
				.at(200, "player goes creative", () -> player.setGameMode(GameType.CREATIVE));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getTick() > 200 && CampMindsGameTest.state(zombie) == CampMemberMind.State.HOME,
						"back home: " + MobTrace.minds(zombie)))
				.thenIdle(30)
				.thenExecute(trace::write)
				.thenSucceed();
	}

	/** A dungeon leader and a player it can see down a corridor: past its leash, within it, then past it again. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_deep", structure = CampDungeonGameTest.DEEP, skyAccess = true, maxTicks = 480)
	public void leaderLeash(GameTestHelper helper) {
		CampDungeonGameTest.LeashScene scene = CampDungeonGameTest.leashScene(helper);
		scene.playerAt(14);
		MobTrace trace = MobTrace.start(helper, "leader-leash-trace", "A large zombie camp's leader at the mouth of a straight corridor out of its hall"
				+ " (chase leash 10 blocks past the hall); a survival player in the corridor, in its sight. Every 10 ticks.", scene.leader(), scene.player(), 10);
		trace.at(1, "player stands 14 blocks past the hall", () -> {
		}).at(150, "player steps to 4 blocks past the hall", () -> scene.playerAt(4))
				.at(250, "player steps back to 14 blocks past the hall", () -> scene.playerAt(14));
		helper.runAtTickTime(460, () -> {
			trace.write();
			scene.end(helper);
			helper.succeed();
		});
	}

	/** A watcher in the open (no cover, mobGriefing off) with a player closing in slowly: steps back, holds, steps back; no zig-zag. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_open_trace", structure = CreeperMindsGameTest.WIDE, maxTicks = 400)
	public void creeperInTheOpen(GameTestHelper helper) {
		ServerPlayer[] player = new ServerPlayer[1];
		net.minecraft.world.entity.monster.Creeper creeper = CreeperMindsGameTest.openGroundScene(helper, player, 250);
		MobTrace trace = MobTrace.start(helper, "creeper-open-trace", "A watcher creeper on a 32 x 48 grass field with no cover (mobGriefing off, night). A player 8 blocks"
				+ " off, facing away, walks backwards at it at 0.09 blocks a tick (1.8 a second: too slow to make it run) for 250 ticks. Every 10 ticks.", creeper, player[0], 10);
		helper.startSequence()
				.thenIdle(320)
				.thenExecute(trace::write)
				.thenExecute(creeper::discard)
				.thenSucceed();
	}

	/** A builder carrying the block for a spot walled off in glass: it gives the spot up, sets its block down and moves on. */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_walled_trace", structure = EndermanGameTest.FIELD, maxTicks = 300)
	public void endermanWalledOff(GameTestHelper helper) {
		Enderman enderman = EndermanMindsGameTest.walledOff(helper);
		MobTrace trace = MobTrace.start(helper, "enderman-walled-off", "A caretaker carrying the purpur pillar for a cairn spot two above its base, with"
				+ " glass filling every open cell within 6 of the spot; it starts about 10 blocks off (test x 3.5, z 3.5). Night; every 20 ticks.", enderman, null, 20);
		helper.runAtTickTime(240, () -> {
			trace.write();
			helper.succeed();
		});
	}
}
