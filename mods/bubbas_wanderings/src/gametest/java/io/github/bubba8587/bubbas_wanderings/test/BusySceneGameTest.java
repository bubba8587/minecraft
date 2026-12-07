// dte:A2
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.List;
import java.util.Locale;

import io.github.bubba8587.shared.test.TickRecorder;
import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Milestone: the busy scene stays inside the set's tick budget (specs/quality.md "Tick budget"). */
public class BusySceneGameTest {
	/** Budget for the 95th-percentile tick, server thread CPU ms. */
	static final double P95_BUDGET_MS = 25.0;
	/** Budget for the worst tick after warm-up, server thread CPU ms. */
	static final double WORST_BUDGET_MS = 100.0;

	@GameTest(environment = "bubbas_wanderings-test:busy_night", maxTicks = BusyScene.MAX_TICKS)
	public void busySceneStaysInBudget(GameTestHelper helper) {
		BusyScene.run(helper, false, run -> {
			List<TickRecorder.Tick> ticks = run.recorder().ticks();
			double p95 = TickRecorder.cpuPercentile(ticks, 0.95);
			double worst = ticks.stream().mapToDouble(TickRecorder.Tick::cpuMs).max().orElse(0.0);
			TickRecorder.Tick slowest = ticks.stream().max(java.util.Comparator.comparingDouble(TickRecorder.Tick::cpuMs)).orElseThrow();
			String numbers = String.format(Locale.ROOT, "busy scene over %d ticks, server thread CPU: median %.2f ms, p95 %.2f ms (budget %.0f),"
					+ " worst %.2f ms (budget %.0f, tick %d of the run); server time: median %.2f, p95 %.2f, worst %.2f ms; %d entities",
					ticks.size(), TickRecorder.cpuPercentile(ticks, 0.5), p95, P95_BUDGET_MS, worst, WORST_BUDGET_MS, ticks.indexOf(slowest) + 1,
					TickRecorder.percentile(ticks, 0.5), TickRecorder.percentile(ticks, 0.95), TickRecorder.worst(ticks), run.entities());
			System.out.println("[tick-budget] " + numbers);
			helper.assertTrue(ticks.size() == BusyScene.MEASURE, "recorded " + ticks.size() + " ticks, expected " + BusyScene.MEASURE);
			helper.assertTrue(p95 <= P95_BUDGET_MS && worst <= WORST_BUDGET_MS, "over the tick budget: " + numbers
					+ " (python3 tools/report.py wanderings busyScene shows what the slow ticks were doing)");
			helper.succeed();
		});
	}
}
