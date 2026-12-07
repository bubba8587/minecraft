// dte:A2
package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

/**
 * Light that has caught up with the blocks a test placed (specs/quality.md "Test isolation", light): the server thread
 * waits until the light engine has run every update queued so far for the chunks round the test, so a check of sky or
 * block light never races the light thread. The test server doesn't wait between ticks, so the light thread can fall
 * hundreds of ticks behind; a wait counted in ticks is never safe.
 */
public final class SettledLight {
	/** Longest wait, wall clock; the light engine standing still longer fails the test. */
	private static final long LIMIT_MS = 20_000L;
	/** Chunks round the test's own area also waited on (light spreads up to 15 blocks). */
	private static final double MARGIN = 16.0;

	private SettledLight() {
	}

	/** Waits for the light round the test's own area. */
	public static void now(GameTestHelper helper) {
		now(helper, helper.getBounds().inflate(MARGIN));
	}

	/** Waits for the light in the chunks a box (absolute) touches. */
	public static void now(GameTestHelper helper, AABB box) {
		ServerLevel level = helper.getLevel();
		ThreadedLevelLightEngine light = level.getChunkSource().getLightEngine();
		List<CompletableFuture<?>> pending = new ArrayList<>();
		for (ChunkPos c : TickingChunks.of(box)) {
			if (level.getChunkSource().hasChunk(c.x(), c.z())) {
				pending.add(light.waitForPendingTasks(c.x(), c.z()));
			}
		}
		CompletableFuture<Void> all = CompletableFuture.allOf(pending.toArray(CompletableFuture[]::new));
		long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(LIMIT_MS);
		while (!all.isDone()) {
			if (System.nanoTime() > deadline) {
				throw helper.assertionException(net.minecraft.network.chat.Component.literal("the light engine didn't catch up in " + LIMIT_MS / 1000 + " s (" + light.hasLightWork() + " light work left)"));
			}
			light.tryScheduleUpdate();
			LockSupport.parkNanos(200_000L);
		}
	}
}
