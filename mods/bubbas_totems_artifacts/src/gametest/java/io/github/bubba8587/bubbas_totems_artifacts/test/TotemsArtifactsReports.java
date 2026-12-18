// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import io.github.bubba8587.shared.test.Report;
import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports for Bubba's Totems & Artifacts (`python3 tools/report.py totems`). */
public class TotemsArtifactsReports {
	/** Seeds the nearest gates are counted over (the six natural seeds first). */
	static final int COUNT_SEEDS = 300;

	/** How far from spawn the nearest gate of each half stands, over many seeds' normal worlds. */
	@GameTest(structure = TestSupport.TALL_FIELD, maxTicks = 20)
	public void weatheredGates(GameTestHelper helper) {
		Report report = Report.named("totems-weathered-gates");
		report.line("random_spread spacing " + BeginningTuning.WEATHERED_GATE_SPACING + ", separation " + BeginningTuning.WEATHERED_GATE_SEPARATION
				+ " chunks: one try per " + BeginningTuning.WEATHERED_GATE_SPACING * 16 + " x " + BeginningTuning.WEATHERED_GATE_SPACING * 16
				+ " blocks (vanilla villages 34/8: 544; pillager outposts 32/8 at 20 %: 512; ruined portals 40/15: 640; woodland mansions 80/20: 1280).");
		report.blank();
		List<List<String>> rows = new ArrayList<>();
		List<Double> both = new ArrayList<>();
		int tries = 0;
		int stands = 0;
		int missing = 0;
		for (int n = 0; n < COUNT_SEEDS; n++) {
			long seed = n < WeatheredGateGameTest.SEEDS.length ? WeatheredGateGameTest.SEEDS[n] : n * 7919L;
			WeatheredGateGameTest.Nearest near = WeatheredGateGameTest.nearest(helper.getLevel(), seed);
			tries += near.candidates();
			stands += near.standing();
			if (near.byHalf()[0] == null || near.byHalf()[1] == null) {
				missing++;
				continue;
			}
			double a = WeatheredGateGameTest.blocksFromSpawn(near.byHalf()[0]);
			double b = WeatheredGateGameTest.blocksFromSpawn(near.byHalf()[1]);
			both.add(Math.max(a, b));
			if (n < WeatheredGateGameTest.SEEDS.length) {
				rows.add(List.of(Long.toString(seed), near.byHalf()[0].getMiddleBlockX() + ", " + near.byHalf()[0].getMiddleBlockZ(), Report.num(Math.round(a)),
						near.byHalf()[1].getMiddleBlockX() + ", " + near.byHalf()[1].getMiddleBlockZ(), Report.num(Math.round(b))));
			}
		}
		report.table(List.of("Seed", "Nearest half-A gate", "Blocks out", "Nearest half-B gate", "Blocks out"), rows);
		report.blank();
		java.util.Collections.sort(both);
		report.line("Over " + COUNT_SEEDS + " seeds: " + Report.num(Math.round(100.0 * stands / tries)) + " % of placement tries hold a gate (the rest water or off land); "
				+ "farther of the nearest A and B gate from spawn: median " + Report.num(Math.round(both.get(both.size() / 2)))
				+ ", 90 % within " + Report.num(Math.round(both.get(both.size() * 9 / 10))) + ", worst " + Report.num(Math.round(both.getLast()))
				+ " blocks; seeds with a half missing within " + WeatheredGateGameTest.REACH + " regions: " + missing + ".");
		if (missing > 0) {
			report.flag("Some seeds have no gate of one half near spawn.");
		}
		report.write();
		helper.succeed();
	}
}
