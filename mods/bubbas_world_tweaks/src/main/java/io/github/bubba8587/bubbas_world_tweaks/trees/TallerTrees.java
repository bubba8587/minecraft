// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.trees;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BushFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;

/** Taller trees: every TreeFeature tree but bushes grows taller and wider (specs/world-tweaks/taller-trees.md). */
public final class TallerTrees {
	/** Test switch: vanilla-sized trees, for side-by-side reports and tests. */
	public static volatile boolean vanillaForTests = false;

	private TallerTrees() {
	}

	/** Bushes keep vanilla's size. */
	/** A plain blob crown (oak, birch, jungle, swamp oak), the kind that gets deeper. */
	public static boolean roundCrown(FoliagePlacer placer) {
		return placer.getClass() == BlobFoliagePlacer.class;
	}

	public static boolean applies(TreeFeature tree) {
		return !vanillaForTests && !(tree.foliagePlacer() instanceof BushFoliagePlacer);
	}

	/** Extra trunk height, MIN to MAX evenly, from the tree's own random. */
	public static int extraHeight(RandomSource random) {
		return Mth.randomBetweenInclusive(random, WorldTweaksTuning.TREE_EXTRA_HEIGHT_MIN, WorldTweaksTuning.TREE_EXTRA_HEIGHT_MAX);
	}

	/** Leaves trimmed so far, for reports. */
	public static final AtomicLong TRIMMED = new AtomicLong();

	/**
	 * Takes away the new leaves that would sit at vanilla's decay distance or farther from the tree's own logs, before decorators
	 * see them: the leaves decay would take anyway. Steps through leaves only, as decay does.
	 */
	public static void trimFarLeaves(WorldGenLevel level, Set<BlockPos> logs, Set<BlockPos> foliage) {
		Map<BlockPos, Integer> distance = new HashMap<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		for (BlockPos log : logs) {
			distance.put(log, 0);
			queue.add(log);
		}
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			int next = distance.get(pos) + 1;
			if (next >= LeavesBlock.DECAY_DISTANCE) {
				continue;
			}
			for (Direction direction : Direction.values()) {
				BlockPos neighbor = pos.relative(direction);
				if (foliage.contains(neighbor) && !distance.containsKey(neighbor) && level.getBlockState(neighbor).hasProperty(LeavesBlock.DISTANCE)) {
					distance.put(neighbor, next);
					queue.add(neighbor);
				}
			}
		}
		Iterator<BlockPos> leaves = foliage.iterator();
		while (leaves.hasNext()) {
			BlockPos pos = leaves.next();
			BlockState state = level.getBlockState(pos);
			if (!distance.containsKey(pos) && state.hasProperty(LeavesBlock.DISTANCE) && !state.getValue(LeavesBlock.PERSISTENT)) {
				level.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				leaves.remove();
				TRIMMED.incrementAndGet();
			}
		}
	}
}
