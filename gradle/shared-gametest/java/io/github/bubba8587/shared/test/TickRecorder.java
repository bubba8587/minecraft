// dte:A2
package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.LockSupport;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;

/**
 * Server time per tick for a tick budget (specs/quality.md "Tick budget"): each whole server tick's time (the server's
 * own tick times), entity and block entity ticks by type ({@code TickCostMixin}), and optionally the server thread's
 * stacks sampled about every half millisecond, so a slow tick shows what it was doing.
 */
public final class TickRecorder {
	/** The recorder that is on, if any: the type timings read it from the server thread. */
	private static volatile TickRecorder active;

	private final MinecraftServer server;
	private final Thread serverThread;
	private final List<long[]> ticks = new ArrayList<>();
	private final Map<String, long[]> entityTypes = new HashMap<>();
	private final Map<String, long[]> blockEntityTypes = new HashMap<>();
	private final Map<Integer, Map<String, Integer>> stacks = new ConcurrentHashMap<>();
	private final Map<String, Integer> ours = new ConcurrentHashMap<>();
	private final int[] samples = {0};
	private volatile boolean sampling;
	private final Map<Integer, long[]> byTick = new HashMap<>();
	private long tickCpuStart;
	private long tickGcStart;
	private long entityNs;
	private long blockEntityNs;
	private int lastTick = -1;

	/**
	 * A tick's numbers: server tick, whole tick ns, entity ticks ns, block entity ticks ns, and the ms of
	 * stop-the-world garbage collection that fell in it (the JVM's, not the game's: no stacks are sampled while it runs),
	 * and the server thread's CPU time in it (wall time well over CPU time is the thread waiting: on the machine's other
	 * work, a lock, the disk).
	 */
	public record Tick(int serverTick, long totalNs, long entityNs, long blockEntityNs, long gcMs, long cpuNs) {
		public double ms() {
			return totalNs / 1.0E6;
		}

		public double cpuMs() {
			return cpuNs / 1.0E6;
		}
	}

	/** Time spent in one kind of thing over the run: total ns and how many ticks of it. */
	public record Cost(String name, long ns, long count) {
	}

	private TickRecorder(MinecraftServer server, Thread serverThread) {
		this.server = server;
		this.serverThread = serverThread;
	}

	/** Starts recording; call from the server thread. With {@code sample}, a thread samples the server thread's stacks. */
	public static TickRecorder start(MinecraftServer server, boolean sample) {
		TickRecorder recorder = new TickRecorder(server, Thread.currentThread());
		recorder.lastTick = server.getTickCount();
		active = recorder;
		if (sample) {
			recorder.sampling = true;
			Thread sampler = new Thread(recorder::sample, "tick-budget-sampler");
			sampler.setDaemon(true);
			sampler.start();
		}
		return recorder;
	}

	/** Called once a test tick while recording: files the tick before this one (its time is only known once it ended). */
	public void onTick() {
		int now = server.getTickCount();
		int previous = now - 1;
		long[] mine = byTick.computeIfAbsent(now, t -> new long[4]);
		mine[0] = entityNs;
		mine[1] = blockEntityNs;
		long[] before = byTick.remove(previous);
		if (previous > lastTick && before != null) {
			ticks.add(new long[] {previous, server.getTickTimesNanos()[previous % 100], before[0], before[1], before[2], before[3]});
		}
		entityNs = 0;
		blockEntityNs = 0;
		lastTick = previous;
	}

	/** Stops recording and sampling. */
	public void stop() {
		sampling = false;
		if (active == this) {
			active = null;
		}
	}

	/** The start of a server tick, from {@code TickCostMixin}: the server thread's CPU time and the collections so far. */
	public static void serverTickStart() {
		TickRecorder r = active;
		if (r != null) {
			r.tickCpuStart = java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();
			r.tickGcStart = gcMs();
		}
	}

	/** The end of server tick {@code tick}: its CPU time and the stop-the-world collection ms that fell in it. */
	public static void serverTickEnd(int tick) {
		TickRecorder r = active;
		if (r != null && r.tickCpuStart != 0) {
			long[] v = r.byTick.computeIfAbsent(tick, t -> new long[4]);
			v[2] = gcMs() - r.tickGcStart;
			v[3] = java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime() - r.tickCpuStart;
		}
	}

	/** Whether entity and block entity ticks are being timed now. */
	public static boolean timing() {
		return active != null;
	}

	/** One entity's tick (passengers included), from {@code TickCostMixin}. */
	public static void entity(Entity entity, long ns) {
		TickRecorder r = active;
		if (r != null) {
			r.entityNs += ns;
			add(r.entityTypes, BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(), ns);
		}
	}

	/** One block entity's tick, from {@code TickCostMixin}. */
	public static void blockEntity(String type, long ns) {
		TickRecorder r = active;
		if (r != null) {
			r.blockEntityNs += ns;
			add(r.blockEntityTypes, type, ns);
		}
	}

	/** Stop-the-world collection ms so far (collectors named "Concurrent" run beside the game and are left out). */
	private static long gcMs() {
		long ms = 0;
		for (var bean : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
			if (!bean.getName().contains("Concurrent")) {
				ms += Math.max(0, bean.getCollectionTime());
			}
		}
		return ms;
	}

	private static void add(Map<String, long[]> map, String key, long ns) {
		long[] v = map.computeIfAbsent(key, k -> new long[2]);
		v[0] += ns;
		v[1]++;
	}

	/** Every recorded tick, in order. */
	public List<Tick> ticks() {
		return ticks.stream().map(t -> new Tick((int) t[0], t[1], t[2], t[3], t[4], t[5])).toList();
	}

	/** Recorded ticks after the first {@code skip}. */
	public List<Tick> ticksAfter(int skip) {
		List<Tick> all = ticks();
		return all.subList(Math.min(skip, all.size()), all.size());
	}

	/** The value at fraction {@code q} (0.5 median, 0.95) of the sorted tick times, in ms. */
	public static double percentile(List<Tick> ticks, double q) {
		double[] ms = ticks.stream().mapToDouble(Tick::ms).sorted().toArray();
		if (ms.length == 0) {
			return 0.0;
		}
		return ms[Math.min(ms.length - 1, (int) Math.ceil(q * ms.length) - 1 < 0 ? 0 : (int) Math.ceil(q * ms.length) - 1)];
	}

	/** The same for the server thread's CPU time. */
	public static double cpuPercentile(List<Tick> ticks, double q) {
		double[] ms = ticks.stream().mapToDouble(Tick::cpuMs).sorted().toArray();
		return ms.length == 0 ? 0.0 : ms[Math.max(0, Math.min(ms.length - 1, (int) Math.ceil(q * ms.length) - 1))];
	}

	public static double worst(List<Tick> ticks) {
		return ticks.stream().mapToDouble(Tick::ms).max().orElse(0.0);
	}

	/** Entity types by total time, most first. */
	public List<Cost> entityCosts() {
		return costs(entityTypes);
	}

	/** Block entity types by total time, most first. */
	public List<Cost> blockEntityCosts() {
		return costs(blockEntityTypes);
	}

	private static List<Cost> costs(Map<String, long[]> map) {
		return map.entrySet().stream().map(e -> new Cost(e.getKey(), e.getValue()[0], e.getValue()[1]))
				.sorted(Comparator.comparingLong(Cost::ns).reversed()).toList();
	}

	/** Samples taken inside a server tick. */
	public int samples() {
		return samples[0];
	}

	/** Our code's entry points (the outermost frame of one of our mods in a sample) by samples, most first. */
	public List<Map.Entry<String, Integer>> ourCosts() {
		return ours.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).toList();
	}

	/** Samples taken in one server tick. */
	public int samplesIn(int serverTick) {
		return stacks.getOrDefault(serverTick, Map.of()).values().stream().mapToInt(Integer::intValue).sum();
	}

	/** The most sampled stacks of one server tick, most first. */
	public List<Map.Entry<String, Integer>> stacksOf(int serverTick) {
		return stacks.getOrDefault(serverTick, Map.of()).entrySet().stream()
				.sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).toList();
	}

	// --- sampling -----------------------------------------------------------------------------------

	private void sample() {
		while (sampling) {
			LockSupport.parkNanos(500_000L);
			int tick = server.getTickCount();
			StackTraceElement[] stack = serverThread.getStackTrace();
			if (!sampling || Arrays.stream(stack).noneMatch(e -> e.getMethodName().equals("tickServer"))) {
				continue;
			}
			samples[0]++;
			String entry = ourEntry(stack);
			if (entry != null) {
				ours.merge(entry, 1, Integer::sum);
			}
			stacks.computeIfAbsent(tick, t -> new ConcurrentHashMap<>()).merge(where(stack, entry), 1, Integer::sum);
		}
	}

	/** Where a sample was, coarse enough to add up: the tick's path from the server tick down (6 frames), our entry if any, and the 3 innermost frames. */
	static String where(StackTraceElement[] stack, String entry) {
		int root = stack.length - 1;
		while (root > 0 && !stack[root].getMethodName().equals("tickChildren")) {
			root--;
		}
		List<String> path = new ArrayList<>();
		for (int i = root - 1; i >= 0 && path.size() < 6; i--) {
			String cls = stack[i].getClassName();
			String m = stack[i].getMethodName();
			if (cls.startsWith("java.") || cls.startsWith("it.unimi") || m.startsWith("lambda$") || m.equals("forEach") || m.equals("guardEntityTick")
					|| m.contains("mixinextras") || stack[i].getMethodName().contains("$bubbas_wanderings-test$")) {
				continue;
			}
			path.add(cls.substring(cls.lastIndexOf('.') + 1) + "." + stack[i].getMethodName());
		}
		StringBuilder key = new StringBuilder(String.join(" > ", path));
		if (entry != null) {
			key.append("\n      our code: ").append(entry);
		}
		for (int i = 0; i < Math.min(3, stack.length); i++) {
			key.append("\n      at ").append(stack[i]);
		}
		return key.toString();
	}

	/** The outermost frame of one of our mods (a class of ours, or a mixin handler merged into a game class), as "mod: Class.method". */
	static String ourEntry(StackTraceElement[] stack) {
		for (int i = stack.length - 1; i >= 0; i--) {
			String mod = modOf(stack[i]);
			if (mod != null && !mod.endsWith("-test")) {
				String cls = stack[i].getClassName();
				return mod + ": " + cls.substring(cls.lastIndexOf('.') + 1) + "." + stack[i].getMethodName();
			}
		}
		return null;
	}

	private static String modOf(StackTraceElement e) {
		String cls = e.getClassName();
		if (cls.startsWith("io.github.bubba8587.") && !cls.startsWith("io.github.bubba8587.shared.test.") && !cls.contains(".test.")) {
			String rest = cls.substring("io.github.bubba8587.".length());
			return rest.substring(0, Math.max(0, rest.indexOf('.')));
		}
		String method = e.getMethodName();
		int at = method.indexOf("$bubbas_");
		if (at >= 0) {
			int end = method.indexOf('$', at + 1);
			return method.substring(at + 1, end < 0 ? method.length() : end);
		}
		return null;
	}
}
