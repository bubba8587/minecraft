// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Trees over a structure's clearing (specs/quality.md "Structures clear their trees"). */
final class TreeChecks {
	private TreeChecks() {
	}

	/** What a structure left of the trees: blocks over its clearing, and leaves anywhere near that no log holds up. */
	record Report(int logsOver, int leavesOver, int stuckLeaves, String sample) {
		boolean clean() {
			return logsOver == 0 && leavesOver == 0 && stuckLeaves == 0;
		}
	}

	/** Columns in {@code area} (x, z) inside {@code box}, from {@code floorY} up; orphan leaves within 8 of the box. */
	static Report survey(ServerLevel level, BoundingBox box, int floorY, Predicate<BlockPos> area) {
		int logs = 0;
		int leaves = 0;
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int x = box.minX(); x <= box.maxX(); x++) {
			for (int z = box.minZ(); z <= box.maxZ(); z++) {
				if (!area.test(new BlockPos(x, floorY, z))) {
					continue;
				}
				int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				for (int y = floorY; y < top; y++) {
					BlockState s = level.getBlockState(at.set(x, y, z));
					if (s.is(BlockTags.LOGS) && inTree(level, at)) {
						logs++;
					} else if (s.is(BlockTags.LEAVES) && s.hasProperty(LeavesBlock.PERSISTENT) && !s.getValue(LeavesBlock.PERSISTENT)) {
						leaves++;
					}
				}
			}
		}
		java.util.List<String> sample = new java.util.ArrayList<>();
		int orphans = orphans(level, box.inflatedBy(8, 0, 8), floorY, sample);
		for (int x = box.minX(); x <= box.maxX() && sample.size() < 12; x++) {
			for (int z = box.minZ(); z <= box.maxZ() && sample.size() < 12; z++) {
				int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				for (int y = floorY; y < top; y++) {
					BlockState s = level.getBlockState(at.set(x, y, z));
					if (s.is(BlockTags.LOGS) && area.test(at) && inTree(level, at)) {
						sample.add("log " + s.getBlock().getDescriptionId() + " at " + at.toShortString());
					}
				}
			}
		}
		String biome = level.getBiome(box.getCenter()).unwrapKey().map(k -> k.identifier().toString()).orElse("?");
		return new Report(logs, leaves, orphans, biome + " " + sample);
	}

	/** A log that is part of a tree, not a builder's post: a non-persistent leaf touches it. */
	private static boolean inTree(ServerLevel level, BlockPos pos) {
		for (Direction d : Direction.values()) {
			BlockState n = level.getBlockState(pos.relative(d));
			if (n.is(BlockTags.LEAVES) && n.hasProperty(LeavesBlock.PERSISTENT) && !n.getValue(LeavesBlock.PERSISTENT)) {
				return true;
			}
		}
		return false;
	}

	/** Stuck leaves in the box (from floorY up): more than 6 steps through leaves from anything that holds leaves up (vanilla's tag), yet not marked to decay, so they never will. */
	private static int orphans(ServerLevel level, BoundingBox box, int floorY, java.util.List<String> sample) {
		Map<BlockPos, Integer> dist = new HashMap<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		BoundingBox wide = box.inflatedBy(6);
		for (int x = wide.minX(); x <= wide.maxX(); x++) {
			for (int z = wide.minZ(); z <= wide.maxZ(); z++) {
				int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				for (int y = floorY - 12; y < top; y++) {
					if (level.getBlockState(at.set(x, y, z)).is(BlockTags.PREVENTS_NEARBY_LEAF_DECAY)) {
						BlockPos p = at.immutable();
						dist.put(p, 0);
						queue.add(p);
					}
				}
			}
		}
		while (!queue.isEmpty()) {
			BlockPos p = queue.poll();
			int d = dist.get(p);
			if (d >= 6) {
				continue;
			}
			for (Direction dir : Direction.values()) {
				BlockPos n = p.relative(dir);
				if (n.getX() >= wide.minX() && n.getX() <= wide.maxX() && n.getZ() >= wide.minZ() && n.getZ() <= wide.maxZ()
						&& n.getY() >= floorY - 12 && !dist.containsKey(n) && level.getBlockState(n).is(BlockTags.LEAVES)) {
					dist.put(n, d + 1);
					queue.add(n);
				}
			}
		}
		int orphans = 0;
		for (int x = box.minX(); x <= box.maxX(); x++) {
			for (int z = box.minZ(); z <= box.maxZ(); z++) {
				int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				for (int y = floorY; y < top; y++) {
					BlockState s = level.getBlockState(at.set(x, y, z));
					if (s.is(BlockTags.LEAVES) && s.hasProperty(LeavesBlock.PERSISTENT) && !s.getValue(LeavesBlock.PERSISTENT) && !dist.containsKey(at)
							&& s.getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE) {
						orphans++;
						if (sample.size() < 6) {
							sample.add(s.getBlock().getDescriptionId() + " d" + s.getValue(LeavesBlock.DISTANCE) + " at " + at.toShortString());
						}
					}
				}
			}
		}
		return orphans;
	}
}
