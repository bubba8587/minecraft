// dte:A2
package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.bubba8587.shared.test.mixin.GameTestHelperAccessor;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;

/** Cleanup a test registers for what it put outside its own area; runs when the test is done, pass or fail. */
public final class TestCleanup {
	private static final Map<GameTestInfo, List<Runnable>> HOOKS = new WeakHashMap<>();

	private TestCleanup() {
	}

	/** Runs {@code action} when {@code helper}'s test is done, whether it passed or failed. */
	public static void whenDone(GameTestHelper helper, Runnable action) {
		GameTestInfo info = ((GameTestHelperAccessor) helper).sharedTest$info();
		synchronized (HOOKS) {
			HOOKS.computeIfAbsent(info, i -> new ArrayList<>()).add(action);
		}
	}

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
