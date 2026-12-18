// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoEntity;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoMind;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoTuning;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.shared.test.MobTrace;
import io.github.bubba8587.shared.test.Report;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Echo reports (`python3 tools/report.py totems echoStare`, `echoStareCone`). */
public class EchoReports {
	/** The stare cone next to the Enderman's, by distance. */
	@GameTest(maxTicks = 20)
	public void echoStareCone(GameTestHelper helper) {
		Report report = Report.named("totems-echo-stare-cone");
		report.line("Vanilla isLookingAtMe, distance-scaled: a look counts within acos(1 - cone / distance) of the eyes or chest.");
		report.blank();
		List<List<String>> rows = new ArrayList<>();
		for (double d : new double[] {2, 4, 8, 16, 32}) {
			double echo = EchoMind.stareHalfAngleDegrees(d);
			double ender = Math.toDegrees(Math.acos(1.0 - 0.025 / d));
			rows.add(List.of(Report.num(d), String.format(Locale.ROOT, "%.1f", echo), String.format(Locale.ROOT, "%.1f", ender),
					String.format(Locale.ROOT, "%.2f", d * Math.tan(Math.toRadians(echo))), String.format(Locale.ROOT, "%.2f", d * Math.tan(Math.toRadians(ender)))));
		}
		report.table(List.of("Blocks away", "Echo (degrees)", "Enderman (degrees)", "Echo (blocks off its body)", "Enderman (blocks off)"), rows);
		report.write();
		helper.succeed();
	}

	/** A carrier looks away, then stares: the Echo stalks, freezes, vanishes, comes back behind and fights. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 200)
	public void echoStare(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 1, 4)));
		float[] yaw = {180.0F};
		player.getInventory().setItem(8, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		helper.onEachTick(() -> {
			player.snapTo(at.x, at.y, at.z, yaw[0], 0.0F);
			player.setYHeadRot(yaw[0]);
		});
		EchoEntity echo = EchoSpawner.spawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(8, 1, 14)), player);
		MobTrace trace = MobTrace.start(helper, "totems-echo-stare", "Carrier at (8, 1, 4) facing away (north), the Echo 10 blocks south. Stare cone "
				+ EchoTuning.STARE_CONE + ".", echo, player, 5);
		trace.at(40, "carrier turns to face it (south)", () -> yaw[0] = 0.0F);
		helper.runAtTickTime(190, () -> {
			trace.write();
			echo.discard();
			helper.succeed();
		});
	}
}
