// dte:A2
package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

/**
 * Chunks a test needs entity-ticking outside the runner's own (specs/quality/test-isolation.md, far-off builds):
 * neighbours 2 out generated, forced until the test is done, and the test started once they tick.
 */
public final class TickingChunks {
	private TickingChunks() {
	}

	/** The chunks a box touches. */
	public static List<ChunkPos> of(AABB box) {
		List<ChunkPos> chunks = new ArrayList<>();
		for (int cx = BlockPos.containing(box.minX, 0, 0).getX() >> 4; cx <= BlockPos.containing(box.maxX, 0, 0).getX() >> 4; cx++) {
			for (int cz = BlockPos.containing(0, 0, box.minZ).getZ() >> 4; cz <= BlockPos.containing(0, 0, box.maxZ).getZ() >> 4; cz++) {
				chunks.add(new ChunkPos(cx, cz));
			}
		}
		return chunks;
	}

	/** The chunks holding these spots. */
	public static List<ChunkPos> at(Collection<BlockPos> spots) {
		Set<ChunkPos> chunks = new LinkedHashSet<>();
		spots.forEach(p -> chunks.add(ChunkPos.containing(p)));
		return List.copyOf(chunks);
	}

	/** Generates the chunks 2 out round each, then forces each; only the ones forced here are unforced when the test is done. */
	public static void force(GameTestHelper helper, Collection<ChunkPos> chunks) {
		force(helper, helper.getLevel(), chunks);
	}

	/** As {@link #force(GameTestHelper, Collection)}, in another level (a mod's own dimension, which no test area ticks). */
	public static void force(GameTestHelper helper, ServerLevel level, Collection<ChunkPos> chunks) {
		Set<ChunkPos> ring = new LinkedHashSet<>();
		for (ChunkPos c : chunks) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					ring.add(new ChunkPos(c.x() + dx, c.z() + dz));
				}
			}
		}
		ring.forEach(c -> level.getChunk(c.x(), c.z()));
		List<ChunkPos> ours = new ArrayList<>();
		for (ChunkPos c : chunks) {
			if (level.setChunkForced(c.x(), c.z(), true)) {
				ours.add(c);
			}
		}
		TestCleanup.whenDone(helper, () -> ours.forEach(c -> level.setChunkForced(c.x(), c.z(), false)));
	}

	/** Whether every chunk has its entities loaded and ticking (what the runner waits for on a test's own area). */
	public static boolean ticking(ServerLevel level, Collection<ChunkPos> chunks) {
		return chunks.stream().allMatch(level::areEntitiesActuallyLoadedAndTicking);
	}

	/** Forces {@code chunks} and runs {@code start} on the first tick they all tick entities; the test fails if they never do. */
	public static void thenStart(GameTestHelper helper, Collection<ChunkPos> chunks, Runnable start) {
		thenStart(helper, helper.getLevel(), chunks, start);
	}

	/** As {@link #thenStart(GameTestHelper, Collection, Runnable)}, in another level. */
	public static void thenStart(GameTestHelper helper, ServerLevel level, Collection<ChunkPos> chunks, Runnable start) {
		force(helper, level, chunks);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ticking(level, chunks), "chunks never ticked entities: "
						+ chunks.stream().filter(c -> !level.areEntitiesActuallyLoadedAndTicking(c)).toList()))
				.thenExecute(start);
	}
}
