// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Taller trees (specs/world-tweaks/taller-trees.md): every sapling's tree, vanilla-sized and ours, from the same seeds. */
public class TallerTreesGameTest {
	static final int SAMPLES = 6;
	/** Trunk placers whose top log rides on random branches or roots: checked on the mean, not per tree. */
	static final java.util.Set<String> BRANCHY = java.util.Set.of("Fancy oak", "Cherry", "Mangrove", "Tall mangrove");

	/** Crowns already reaching vanilla's decay distance: the extra ring is all trimmed, so they keep vanilla's leaves. */
	static final java.util.Set<String> AT_DECAY_LIMIT = java.util.Set.of("Red poplar");

	/** Every tree is 3 to 6 taller than vanilla's from the same seed, with more leaves, and grows where vanilla's does. */
	@GameTest(maxTicks = 200)
	public void everyTreeIsTallerAndWider(GameTestHelper helper) {
		int min = WorldTweaksTuning.TREE_EXTRA_HEIGHT_MIN;
		int max = WorldTweaksTuning.TREE_EXTRA_HEIGHT_MAX;
		for (TreeSurvey.Kind kind : TreeSurvey.SAPLINGS) {
			int vanillaHeight = 0;
			int ourHeight = 0;
			int vanillaLeaves = 0;
			int ourLeaves = 0;
			int grown = 0;
			int vanillaGrown = 0;
			for (int i = 0; i < SAMPLES; i++) {
				BlockPos site = TreeSurvey.site(helper, i);
				TreeSurvey.Tree vanilla = TreeSurvey.grow(helper, kind, site, 2000L + i, true);
				TreeSurvey.Tree ours = TreeSurvey.grow(helper, kind, site, 2000L + i, false);
				vanillaGrown += vanilla.placed() ? 1 : 0;
				if (!ours.placed() || !vanilla.placed()) {
					continue;
				}
				grown++;
				int taller = ours.height() - vanilla.height();
				helper.assertTrue(BRANCHY.contains(kind.name()) || taller >= min && taller <= max,
						kind.name() + " seed " + i + ": " + taller + " taller than vanilla, not " + min + " to " + max);
				vanillaHeight += vanilla.height();
				ourHeight += ours.height();
				vanillaLeaves += vanilla.leaves();
				ourLeaves += ours.leaves();
			}
			helper.assertTrue(grown > 0, kind.name() + " never grew");
			helper.assertTrue(grown >= vanillaGrown - 1, kind.name() + ": grew " + grown + " times with vanilla's, vanilla " + vanillaGrown);
			double meanTaller = (double) (ourHeight - vanillaHeight) / grown;
			helper.assertTrue(meanTaller >= min - 1 && meanTaller <= max, kind.name() + ": " + meanTaller + " taller on average");
			helper.assertTrue(ourLeaves > vanillaLeaves || AT_DECAY_LIMIT.contains(kind.name()) && ourLeaves == vanillaLeaves,
					kind.name() + ": " + ourLeaves + " leaves, vanilla " + vanillaLeaves);
		}
		helper.succeed();
	}

	/** No tree of ours is left with leaves at vanilla's decay distance: the far ones are trimmed as it grows. */
	@GameTest(maxTicks = 200)
	public void noLeavesLeftToDecay(GameTestHelper helper) {
		for (TreeSurvey.Kind kind : TreeSurvey.SAPLINGS) {
			for (int i = 0; i < SAMPLES; i++) {
				TreeSurvey.Tree ours = TreeSurvey.grow(helper, kind, TreeSurvey.site(helper, i), 3000L + i, false);
				helper.assertTrue(ours.farLeaves() == 0, kind.name() + " seed " + i + ": " + ours.farLeaves() + " leaves would decay");
			}
		}
		helper.succeed();
	}

	/** Bushes stay vanilla's size, leaf for leaf. */
	@GameTest(maxTicks = 200)
	public void bushesStayBushSized(GameTestHelper helper) {
		for (int i = 0; i < SAMPLES; i++) {
			BlockPos site = TreeSurvey.site(helper, i);
			TreeSurvey.Tree vanilla = TreeSurvey.grow(helper, TreeSurvey.BUSH, site, 4000L + i, true);
			TreeSurvey.Tree ours = TreeSurvey.grow(helper, TreeSurvey.BUSH, site, 4000L + i, false);
			helper.assertTrue(vanilla.equals(ours), "bush seed " + i + ": ours " + ours + ", vanilla " + vanilla);
		}
		helper.succeed();
	}
}
