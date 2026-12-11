// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.biome.BiomeBands;
import io.github.bubba8587.shared.test.MobTrace;
import io.github.bubba8587.shared.test.Report;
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

	/**
	 * Biome bands: every biome's share of the overworld's surface, vanilla next to ours, over four seeds; and the band edges
	 * that hit the owner's targets, found by halving the search on the same points.
	 */
	@GameTest(maxTicks = 1)
	public void biomeBands(GameTestHelper helper) {
		long[] seeds = {20261116L, 42L, 1L, 20261211L};
		int half = 12288;
		int step = 160;
		java.util.List<net.minecraft.world.level.biome.Climate.TargetPoint> points = BiomeBandsGameTest.sample(helper.getLevel(), seeds, half, step);
		var vanilla = BiomeBandsGameTest.count(points, BiomeBands.VANILLA);
		var ours = BiomeBandsGameTest.count(points, BiomeBands.current());
		double total = points.size();
		Report r = Report.named("biome_bands")
				.line("Overworld surface biomes over " + seeds.length + " seeds, " + Report.num(2.0 * half / 1000) + " km square each, a sample every " + step
						+ " blocks (" + points.size() + " samples). Shares in percent of all samples, ours (vanilla, x ratio).")
				.blank();
		java.util.List<java.util.List<String>> families = new java.util.ArrayList<>();
		families.add(java.util.List.of("savanna and savanna plateau", Report.vs(100 * BiomeBandsGameTest.of(ours, BiomeBandsGameTest.SAVANNA) / total, 100 * BiomeBandsGameTest.of(vanilla, BiomeBandsGameTest.SAVANNA) / total), "x" + WorldTweaksTuning.SAVANNA_KEEP));
		families.add(java.util.List.of("jungle family", Report.vs(100 * BiomeBandsGameTest.of(ours, BiomeBandsGameTest.JUNGLE) / total, 100 * BiomeBandsGameTest.of(vanilla, BiomeBandsGameTest.JUNGLE) / total), "x" + WorldTweaksTuning.JUNGLE_KEEP));
		families.add(java.util.List.of("ice spikes and frozen oceans", Report.vs(100 * BiomeBandsGameTest.of(ours, BiomeBandsGameTest.FROZEN) / total, 100 * BiomeBandsGameTest.of(vanilla, BiomeBandsGameTest.FROZEN) / total), "x" + WorldTweaksTuning.FROZEN_KEEP));
		families.add(java.util.List.of("desert and badlands", Report.vs(100 * BiomeBandsGameTest.of(ours, BiomeBandsGameTest.HOT) / total, 100 * BiomeBandsGameTest.of(vanilla, BiomeBandsGameTest.HOT) / total), "x1"));
		r.table(java.util.List.of("Family", "Share %", "Target"), families);
		java.util.List<net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>> all = new java.util.ArrayList<>(vanilla.keySet());
		for (var b : ours.keySet()) {
			if (!all.contains(b)) {
				all.add(b);
			}
		}
		all.sort(java.util.Comparator.comparingInt(b -> -vanilla.getOrDefault(b, 0)));
		java.util.List<java.util.List<String>> rows = new java.util.ArrayList<>();
		for (var b : all) {
			rows.add(java.util.List.of(b.identifier().getPath(), Report.vs(100 * ours.getOrDefault(b, 0) / total, 100 * vanilla.getOrDefault(b, 0) / total)));
		}
		r.table(java.util.List.of("Biome", "Share %"), rows);
		// edges that hit the targets: frozen edge, then the warm edge (jungle), then the warm dry edge (savanna)
		float frozen = search(-1.0F, -0.45F, e -> BiomeBandsGameTest.ratio(BiomeBandsGameTest.count(points, BiomeBands.edges((float) e, 0.2F, -0.1F)), vanilla, BiomeBandsGameTest.FROZEN), WorldTweaksTuning.FROZEN_KEEP);
		float warm = search(0.55F, 0.2F, e -> BiomeBandsGameTest.ratio(BiomeBandsGameTest.count(points, BiomeBands.edges(frozen, (float) e, -0.1F)), vanilla, BiomeBandsGameTest.JUNGLE), WorldTweaksTuning.JUNGLE_KEEP);
		float dry = search(-1.0F, -0.1F, e -> BiomeBandsGameTest.ratio(BiomeBandsGameTest.count(points, BiomeBands.edges(frozen, warm, (float) e)), vanilla, BiomeBandsGameTest.SAVANNA), WorldTweaksTuning.SAVANNA_KEEP);
		r.line("Edges for the targets on these points: FROZEN_EDGE " + Report.num(frozen) + " (now " + WorldTweaksTuning.FROZEN_EDGE + "), WARM_EDGE "
				+ Report.num(warm) + " (now " + WorldTweaksTuning.WARM_EDGE + "), WARM_DRY_EDGE " + Report.num(dry) + " (now " + WorldTweaksTuning.WARM_DRY_EDGE + ").");
		for (var f : java.util.List.of(java.util.Map.entry(BiomeBandsGameTest.SAVANNA, WorldTweaksTuning.SAVANNA_KEEP), java.util.Map.entry(BiomeBandsGameTest.JUNGLE, WorldTweaksTuning.JUNGLE_KEEP),
				java.util.Map.entry(BiomeBandsGameTest.FROZEN, WorldTweaksTuning.FROZEN_KEEP))) {
			double got = BiomeBandsGameTest.ratio(ours, vanilla, f.getKey());
			if (Math.abs(got - f.getValue()) > 0.05) {
				r.flag(f.getKey().iterator().next().identifier().getPath() + " family at x" + Report.num(got) + ", target x" + f.getValue());
			}
		}
		r.write();
		helper.succeed();
	}

	/** The edge between from (where the share is vanilla's) and to (where it is least) whose share ratio is closest to target. */
	private static float search(float to, float from, java.util.function.DoubleUnaryOperator ratioAt, double target) {
		float lo = from;
		float hi = to;
		for (int i = 0; i < 14; i++) {
			float mid = (lo + hi) / 2.0F;
			if (ratioAt.applyAsDouble(mid) > target) {
				lo = mid;
			} else {
				hi = mid;
			}
		}
		return (lo + hi) / 2.0F;
	}
}
