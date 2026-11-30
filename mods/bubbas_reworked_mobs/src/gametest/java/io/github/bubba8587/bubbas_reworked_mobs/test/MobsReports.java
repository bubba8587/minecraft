// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampMemberMind;
import io.github.bubba8587.shared.test.MobTrace;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: mob timelines as text (`python3 tools/report.py mobs [name]`; specs/mob-behavior.md "Tracing"). */
public class MobsReports {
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
}
