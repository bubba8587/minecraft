// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSky;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningState;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.gamerules.GameRules;
import org.joml.Vector3fc;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** The Beginning's sky follows Finality (specs/totems-artifacts/the-beginning.md, "Sky"). */
public class BeginningSkyGameTest {
	/**
	 * Before Finality the sky reads white and starless; a world loaded after Finality has the galaxy at once; reaching
	 * Finality fades into it over the fade, with time advancing or not.
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 400)
	public void skyFollowsFinality(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerLevel beginning = BeginningSanctuary.level(server);
		if (beginning == null) {
			helper.succeed();
			return;
		}
		boolean finality = BeginningState.get(server).isFinalityUnlocked();
		boolean advance = server.getGlobalGameRules().get(GameRules.ADVANCE_TIME);

		BeginningSky.settle(server, false);
		if (!white(helper, beginning, "before Finality")) {
			return;
		}
		BeginningSky.settle(server, true);
		if (!galaxy(helper, beginning, "a world loaded after Finality")) {
			return;
		}
		// Time held still: the reveal jumps straight to the galaxy
		BeginningSky.settle(server, false);
		server.getGlobalGameRules().set(GameRules.ADVANCE_TIME, false, server);
		BeginningSky.reveal(server);
		if (!galaxy(helper, beginning, "Finality with time held still")) {
			return;
		}
		// Time advancing: still white-ish at the start, the galaxy by the fade's end, then held there
		BeginningSky.settle(server, false);
		server.getGlobalGameRules().set(GameRules.ADVANCE_TIME, true, server);
		BeginningSky.reveal(server);
		if (brightness(beginning) > 0.01F) {
			helper.fail(Component.literal("The galaxy should fade in, not appear at once"));
			return;
		}
		helper.runAfterDelay(BeginningTuning.SKY_FADE_TICKS + 2 * BeginningTuning.SANCTUARY_SWEEP_TICKS, () -> {
			boolean held = server.clockManager().getInstance(BeginningSky.clock(server)).isPaused();
			boolean ok = galaxy(helper, beginning, "the fade's end");
			server.getGlobalGameRules().set(GameRules.ADVANCE_TIME, advance, server);
			BeginningSky.settle(server, finality);
			if (!ok) {
				return;
			}
			if (!held) {
				helper.fail(Component.literal("The sky's clock should hold once the fade has run"));
				return;
			}
			helper.succeed();
		});
	}

	private static Vector3fc sky(ServerLevel level) {
		return level.environmentAttributes().getValue(EnvironmentAttributes.SKY_COLOR, BeginningSanctuaryBuilder.HEART_ALTAR_STATUE);
	}

	private static float brightness(ServerLevel level) {
		return level.environmentAttributes().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, BeginningSanctuaryBuilder.HEART_ALTAR_STATUE);
	}

	private static boolean white(GameTestHelper helper, ServerLevel level, String when) {
		Vector3fc sky = sky(level);
		Vector3fc fog = level.environmentAttributes().getValue(EnvironmentAttributes.FOG_COLOR, BeginningSanctuaryBuilder.HEART_ALTAR_STATUE);
		if (Math.min(sky.x(), Math.min(sky.y(), sky.z())) < 0.99F || Math.min(fog.x(), Math.min(fog.y(), fog.z())) < 0.99F
				|| brightness(level) != 0.0F) {
			helper.fail(Component.literal("Expected a white starless sky " + when + ", got sky " + sky + " fog " + fog
					+ " galaxy " + brightness(level)));
			return false;
		}
		return true;
	}

	private static boolean galaxy(GameTestHelper helper, ServerLevel level, String when) {
		Vector3fc sky = sky(level);
		if (Math.max(sky.x(), Math.max(sky.y(), sky.z())) > 0.05F || brightness(level) < 0.99F) {
			helper.fail(Component.literal("Expected the galaxy " + when + ", got sky " + sky + " galaxy " + brightness(level)));
			return false;
		}
		return true;
	}
}
