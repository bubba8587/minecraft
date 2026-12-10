// dte:A2
package io.github.bubba8587.shared.test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a failure log needs beyond the failing line (specs/quality.md, "A failure says why"): what each test waited on and
 * for how long, which mobs were removed near it and by whom, the players, the server's pace, ticking chunks and light.
 */
public final class TestDiary {
	/** One waited-on message: first and last test tick it was seen, and how often. */
	private record Wait(int first, int last, int times) {
	}

	/** A mob removed: server tick, type, where, why, and the first of our frames (or the first non-entity one) that did it. */
	private record Removal(int serverTick, String type, Vec3 at, String reason, String by) {
	}

	private static final Map<GameTestInfo, Map<String, Wait>> WAITS = new WeakHashMap<>();
	private static final Deque<Removal> REMOVALS = new ArrayDeque<>();
	private static final int REMOVALS_KEPT = 4000;
	private static final StackWalker WALKER = StackWalker.getInstance();

	private TestDiary() {
	}

	/** A sequence's wait didn't pass this tick (vanilla swallows it until the time limit). */
	public static synchronized void waited(GameTestInfo test, String message, int tick) {
		WAITS.computeIfAbsent(test, t -> new LinkedHashMap<>()).merge(message.replaceAll(" on tick -?\\d+$", ""), new Wait(tick, tick, 1),
				(a, b) -> new Wait(a.first(), tick, a.times() + 1));
	}

	/** A living, non-player entity left a server level. */
	public static synchronized void removed(Entity entity, Entity.RemovalReason reason) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}
		String by = WALKER.walk(frames -> {
			List<StackWalker.StackFrame> list = frames.skip(2).limit(40).toList();
			for (StackWalker.StackFrame f : list) {
				String c = f.getClassName();
				if (c.startsWith("io.github.bubba8587.") && !c.startsWith("io.github.bubba8587.shared.test.mixin")) {
					return frame(f);
				}
			}
			for (StackWalker.StackFrame f : list) {
				String c = f.getClassName();
				if (!c.startsWith("net.minecraft.world.entity.") && !c.contains("mixin") && !c.startsWith("java.")) {
					return frame(f);
				}
			}
			return list.isEmpty() ? "?" : frame(list.getFirst());
		});
		REMOVALS.addLast(new Removal(level.getServer().getTickCount(), entity.getType().toShortString(), entity.position(), reason.name(), by));
		if (REMOVALS.size() > REMOVALS_KEPT) {
			REMOVALS.removeFirst();
		}
	}

	private static String frame(StackWalker.StackFrame f) {
		String c = f.getClassName();
		return c.substring(c.lastIndexOf('.') + 1) + "." + f.getMethodName() + ":" + f.getLineNumber();
	}

	/** Everything the diary holds for a failing test, one line. */
	public static synchronized String forFailure(GameTestInfo test, AABB box) {
		ServerLevel level = test.getLevel();
		StringBuilder out = new StringBuilder();
		Map<String, Wait> waits = WAITS.get(test);
		if (waits != null && !waits.isEmpty()) {
			out.append(" | waited on: ");
			List<String> all = new ArrayList<>();
			waits.forEach((m, w) -> all.add(String.format(Locale.ROOT, "\"%s\" t%d-t%d (%dx)", m, w.first(), w.last(), w.times())));
			List<String> lines = all;
			// the first and last few when a changing number makes many
			if (lines.size() > 8) {
				int more = lines.size() - 8;
				List<String> kept = new ArrayList<>(lines.subList(0, 4));
				kept.add("... " + more + " more ...");
				kept.addAll(lines.subList(lines.size() - 4, lines.size()));
				lines = kept;
			}
			out.append(String.join("; ", lines));
		}
		int start = level.getServer().getTickCount() - test.getTick();
		AABB near = box.inflate(40.0, 16.0, 40.0);
		List<String> gone = new ArrayList<>();
		for (Removal r : REMOVALS) {
			if (r.serverTick() >= start && near.contains(r.at())) {
				gone.add(String.format(Locale.ROOT, "%s t%d %s (%.1f,%.1f,%.1f) by %s", r.type(), r.serverTick() - start, r.reason(),
						r.at().x - box.minX, r.at().y - box.minY, r.at().z - box.minZ, r.by()));
			}
		}
		if (!gone.isEmpty()) {
			out.append(" | removed: ").append(String.join("; ", gone));
		}
		List<String> players = new ArrayList<>();
		for (ServerPlayer p : level.players()) {
			if (p.position().distanceToSqr(box.getCenter()) < 128 * 128) {
				players.add(String.format(Locale.ROOT, "%s %s (%.1f,%.1f,%.1f) hp %.1f%s%s%s", p.getGameProfile().name(), p.gameMode().getName(),
						p.getX() - box.minX, p.getY() - box.minY, p.getZ() - box.minZ, p.getHealth(), p.isInvulnerable() ? " invulnerable" : "",
						p.getVehicle() != null ? " riding " + p.getVehicle().getType().toShortString() : "", p.isRemoved() ? " REMOVED" : ""));
			}
		}
		out.append(" | players near: ").append(players.isEmpty() ? "none" : String.join("; ", players));
		long[] times = level.getServer().getTickTimesNanos();
		long max = 0;
		for (long t : times) {
			max = Math.max(max, t);
		}
		out.append(String.format(Locale.ROOT, " | server ticks: mean %.1f ms, worst %.1f ms of the last %d", level.getServer().getAverageTickTimeNanos() / 1e6,
				max / 1e6, times.length));
		List<ChunkPos> chunks = TickingChunks.of(box);
		long ticking = chunks.stream().filter(c -> TickingChunks.ticking(level, List.of(c))).count();
		out.append(" | chunks ticking ").append(ticking).append(" of ").append(chunks.size());
		out.append(" | light work pending ").append(level.getChunkSource().getLightEngine().hasLightWork());
		return out.toString();
	}
}
