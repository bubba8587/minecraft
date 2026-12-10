// dte:A2
package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

import io.github.bubba8587.shared.test.mixin.GameTestHelperAccessor;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Cleanup a test registers for what it put outside its own area; runs when the test is done, pass or fail. */
public final class TestCleanup {
	private static final Map<GameTestInfo, List<Runnable>> HOOKS = new WeakHashMap<>();
	private static final List<BiConsumer<ServerLevel, BoundingBox>> AREA_WIPES = new CopyOnWriteArrayList<>();

	private TestCleanup() {
	}

	/** Runs {@code action} when {@code helper}'s test is done, whether it passed or failed. */
	public static void whenDone(GameTestHelper helper, Runnable action) {
		GameTestInfo info = ((GameTestHelperAccessor) helper).sharedTest$info();
		synchronized (HOOKS) {
			HOOKS.computeIfAbsent(info, i -> new ArrayList<>()).add(action);
		}
	}

	/** A mod's own wipe for state a block wipe misses (chunk attachments), run on every finished test's area. */
	public static void onAreaWipe(BiConsumer<ServerLevel, BoundingBox> wipe) {
		if (!AREA_WIPES.contains(wipe)) {
			AREA_WIPES.add(wipe);
		}
	}

	/** Called by {@code TestAreaCleanupMixin} with a finished test's area. */
	public static void wipeArea(ServerLevel level, BoundingBox box) {
		for (BiConsumer<ServerLevel, BoundingBox> wipe : AREA_WIPES) {
			wipe.accept(level, box);
		}
	}

	/** Blocks a test built over its own area (camps rise 22 above their floor): no other test's area is above it. */
	public static void clearAbove(ServerLevel level, BoundingBox box) {
		int top = Math.min(box.maxY() + ABOVE, level.getMaxY());
		net.minecraft.core.BlockPos.MutableBlockPos at = new net.minecraft.core.BlockPos.MutableBlockPos();
		net.minecraft.world.level.block.state.BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
		for (int x = box.minX(); x <= box.maxX(); x++) {
			for (int z = box.minZ(); z <= box.maxZ(); z++) {
				for (int y = box.maxY() + 1; y <= top; y++) {
					if (!level.getBlockState(at.set(x, y, z)).isAir()) {
						level.setBlock(at, air, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
					}
				}
			}
		}
	}

	private static final int ABOVE = 32;

	/** Called by {@code TestAreaCleanupMixin} once {@code info} is done. */
	public static void run(GameTestInfo info) {
		List<Runnable> actions;
		synchronized (HOOKS) {
			actions = HOOKS.remove(info);
		}
		if (actions == null) {
			return;
		}
		for (Runnable action : actions) {
			try {
				action.run();
			} catch (RuntimeException e) {
				System.out.println("TEST CLEANUP " + info.id() + " failed: " + e);
			}
		}
	}
}
