// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.shared.test.MobTrace;
import io.github.bubba8587.shared.test.Report;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: golem traces as text (`python3 tools/report.py tweaks <method>`; specs/mob-behavior.md "Tracing"). */
public class WorldTweaksReports {
	/**
	 * Scuttler: it has lifted the barrel when the player covers the drop-off's patch and breaks the pickup's sculk. It can't set off,
	 * waits, can't put the barrel back, and sets it down beside itself.
	 */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 1600)
	public void scuttlerSculkBroken(GameTestHelper helper) {
		ScuttlerGolem golem = ScuttlerRouteGameTest.route(helper, true, true);
		MobTrace trace = MobTrace.start(helper, "scuttler_sculk_broken",
				"Scuttler lifts a full barrel; at tick 40 the player covers the drop-off's patch and breaks the pickup's sculk.", golem, null, 20)
				.at(40, "player covers the drop-off patch and breaks the pickup's sculk", () -> {
					ScuttlerRouteGameTest.patch(helper, ScuttlerRouteGameTest.DROPOFF_PATCH.above(), Blocks.STONE);
					helper.setBlock(ScuttlerRouteGameTest.PICKUP.below(), Blocks.STONE);
				});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying(), "did not take the barrel"))
				.thenWaitUntil(() -> helper.assertTrue(!golem.isCarrying() && golem.phase() == ScuttlerGolem.State.IDLE, "still has the barrel"))
				.thenIdle(40)
				.thenExecute(trace::write)
				.thenSucceed();
	}

	/** Taller trees: every vanilla tree, vanilla-sized and ours, from the same seeds at the same spots. */
	@GameTest(maxTicks = 400)
	public void trees(GameTestHelper helper) {
		Report report = Report.named("taller-trees");
		report.line("Each tree grown " + TREE_SAMPLES + " times from the same seeds at the same spots, vanilla-sized and ours. "
				+ "Height: blocks from the ground to the top log. Spread: leaves' farthest reach from the trunk. "
				+ "Taller: our height minus vanilla's for the same seed. Leaves: mean per tree. "
				+ "Far leaves: leaves 7 or more from a log (vanilla's decay limit); ours are trimmed as the tree grows, shown as the share of its leaves.");
		report.blank();
		List<List<String>> rows = new ArrayList<>();
		List<TreeSurvey.Kind> kinds = new ArrayList<>(TreeSurvey.SAPLINGS);
		kinds.add(TreeSurvey.BUSH);
		for (TreeSurvey.Kind kind : kinds) {
			Stats vanilla = new Stats();
			Stats ours = new Stats();
			int minTaller = Integer.MAX_VALUE;
			int maxTaller = Integer.MIN_VALUE;
			for (int i = 0; i < TREE_SAMPLES; i++) {
				BlockPos site = TreeSurvey.site(helper, i);
				TreeSurvey.Tree v = TreeSurvey.grow(helper, kind, site, 1000L + i, true);
				TreeSurvey.Tree o = TreeSurvey.grow(helper, kind, site, 1000L + i, false);
				vanilla.add(v);
				ours.add(o);
				if (v.placed() && o.placed()) {
					minTaller = Math.min(minTaller, o.height() - v.height());
					maxTaller = Math.max(maxTaller, o.height() - v.height());
				}
			}
			String taller = minTaller > maxTaller ? "-" : minTaller == maxTaller ? "+" + minTaller : "+" + minTaller + " to +" + maxTaller;
			double trimmedShare = ours.leaves + ours.trimmed == 0 ? 0 : 100.0 * ours.trimmed / (ours.leaves + ours.trimmed);
			rows.add(List.of(kind.name(), vanilla.heights(), ours.heights(), Report.vs(ours.meanHeight(), vanilla.meanHeight()), taller,
					vanilla.spreads(), ours.spreads(), Report.vs(ours.meanLeaves(), vanilla.meanLeaves()),
					vanilla.far + " / " + (ours.placed == 0 ? 0 : ours.trimmed / ours.placed) + " (" + Report.num(trimmedShare) + "%)",
					vanilla.placed + " / " + ours.placed));
			if (ours.far > 0) {
				report.flag(kind.name() + ": " + ours.far + " leaves left to decay");
			}
			if (ours.placed < vanilla.placed) {
				report.flag(kind.name() + ": grew " + ours.placed + " times, vanilla " + vanilla.placed);
			}
		}
		report.table(List.of("Tree", "Height, vanilla", "Height, ours", "Mean height (vanilla, x)", "Taller", "Spread, vanilla", "Spread, ours",
				"Leaves (vanilla, x)", "Far leaves: vanilla total / ours trimmed per tree", "Grew, vanilla / ours"), rows);
		report.line("Crowding: " + CROWD_ATTEMPTS + " trees tried at random spots of one " + (2 * TreeSurvey.PLOT + 1) + "x"
				+ (2 * TreeSurvey.PLOT + 1) + " plot in turn, as a dense forest does. A trunk may pass through other trees' leaves and logs, so only solid ground or stone "
				+ "over a spot refuses a taller tree.");
		report.blank();
		List<List<String>> crowd = new ArrayList<>();
		for (String name : List.of("Oak", "Fancy oak", "Birch", "Spruce", "Mega spruce", "Jungle", "Dark oak")) {
			TreeSurvey.Kind kind = TreeSurvey.SAPLINGS.stream().filter(k -> k.name().equals(name)).findFirst().orElseThrow();
			int vanilla = 0;
			int ours = 0;
			for (long seed = 0; seed < 3; seed++) {
				vanilla += TreeSurvey.crowd(helper, kind, CROWD_ATTEMPTS, 500L + seed * 100, true);
				ours += TreeSurvey.crowd(helper, kind, CROWD_ATTEMPTS, 500L + seed * 100, false);
			}
			crowd.add(List.of(name, Report.vs(ours / 3.0, vanilla / 3.0)));
		}
		report.table(List.of("Tree", "Trees grown per plot (vanilla, x)"), crowd);
		report.write();
		helper.succeed();
	}

	static final int TREE_SAMPLES = 12;
	static final int CROWD_ATTEMPTS = 40;

	/** Heights and spreads of a set of grown trees. */
	static final class Stats {
		int placed;
		int far;
		long trimmed;
		long leaves;
		int minHeight = Integer.MAX_VALUE;
		int maxHeight;
		int sumHeight;
		int minSpread = Integer.MAX_VALUE;
		int maxSpread;

		void add(TreeSurvey.Tree tree) {
			if (!tree.placed()) {
				return;
			}
			placed++;
			far += tree.farLeaves();
			trimmed += tree.trimmed();
			leaves += tree.leaves();
			minHeight = Math.min(minHeight, tree.height());
			maxHeight = Math.max(maxHeight, tree.height());
			sumHeight += tree.height();
			minSpread = Math.min(minSpread, tree.spread());
			maxSpread = Math.max(maxSpread, tree.spread());
		}

		double meanHeight() {
			return placed == 0 ? 0 : (double) sumHeight / placed;
		}

		double meanLeaves() {
			return placed == 0 ? 0 : (double) leaves / placed;
		}

		String heights() {
			return placed == 0 ? "-" : minHeight == maxHeight ? "" + minHeight : minHeight + "-" + maxHeight;
		}

		String spreads() {
			return placed == 0 ? "-" : minSpread == maxSpread ? "" + minSpread : minSpread + "-" + maxSpread;
		}
	}
}
