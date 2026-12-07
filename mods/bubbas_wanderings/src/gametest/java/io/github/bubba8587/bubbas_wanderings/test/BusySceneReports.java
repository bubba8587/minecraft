// dte:A2
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import io.github.bubba8587.shared.test.Report;
import io.github.bubba8587.shared.test.TickRecorder;
import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Report: the busy scene's server time per tick (python3 tools/report.py wanderings busyScene; specs/quality.md "Tick budget"). */
public class BusySceneReports {
	/** Vanilla's tick: 20 a second. */
	private static final double VANILLA_TICK_MS = 50.0;

	@GameTest(environment = "bubbas_wanderings-test:busy_night", maxTicks = BusyScene.MAX_TICKS)
	public void busyScene(GameTestHelper helper) {
		BusyScene.run(helper, true, run -> {
			write(run);
			helper.succeed();
		});
	}

	private static void write(BusyScene.Run run) {
		TickRecorder r = run.recorder();
		List<TickRecorder.Tick> ticks = r.ticks();
		int n = ticks.size();
		double median = TickRecorder.percentile(ticks, 0.5);
		double p95 = TickRecorder.percentile(ticks, 0.95);
		double worst = TickRecorder.worst(ticks);
		double mean = ticks.stream().mapToDouble(TickRecorder.Tick::ms).average().orElse(0.0);
		double entityMs = ticks.stream().mapToLong(TickRecorder.Tick::entityNs).sum() / 1.0E6 / Math.max(1, n);
		double blockMs = ticks.stream().mapToLong(TickRecorder.Tick::blockEntityNs).sum() / 1.0E6 / Math.max(1, n);
		Report report = Report.named("busy-scene");
		report.line("Every mod but Reworked Mining (no per-tick code) loaded, at night, " + BusyScene.SIZE + " x " + BusyScene.SIZE
				+ " blocks far from the test areas: a medium skeleton camp with its roster, 8 sleepers and a note block, 3 watcher creepers on a"
				+ " stood-still player, a nest spider, a lurking drowned, Stoker, Scuttler, Tether and Amethyst golems at work, a Glimmer, 4 Warding"
				+ " statues closing a ward, a gem beacon and a Totem of Growth beacon, Soulfire Lava, Wanderings sites, and a survival player"
				+ " sprinting a loop through it all. " + BusyScene.WARM_UP + " ticks of warm-up, then " + n + " ticks recorded (server tick time,"
				+ " the whole tick; the game test server runs flat out, so this is work, not waiting).");
		report.blank();
		double cpuWorst = ticks.stream().mapToDouble(TickRecorder.Tick::cpuMs).max().orElse(0.0);
		report.table(List.of("Tick", "Server time (ms)", "Share of vanilla's 50 ms tick", "Server thread CPU (ms)"), List.of(
				row("Median", median, TickRecorder.cpuPercentile(ticks, 0.5)), row("95th percentile", p95, TickRecorder.cpuPercentile(ticks, 0.95)),
				row("Worst", worst, cpuWorst), row("Mean", mean, ticks.stream().mapToDouble(TickRecorder.Tick::cpuMs).average().orElse(0.0)),
				row("Entity ticks (mean)", entityMs, Double.NaN), row("Block entity ticks (mean)", blockMs, Double.NaN)));
		long gc = ticks.stream().mapToLong(TickRecorder.Tick::gcMs).sum();
		long gcTicks = ticks.stream().filter(t -> t.gcMs() > 0).count();
		report.line("Garbage collection (the JVM's stop-the-world pauses, counted in the tick they fell in): " + gc + " ms over " + gcTicks
				+ " ticks. Server time is wall time: it also counts collections and the machine's other work; CPU time is the server thread's own work.");
		report.line("Entities in the scene at the end: " + run.entities() + " (" + String.join(", ", run.counts()) + ").");
		report.line(String.format(java.util.Locale.ROOT, "Packets sent to the two players: %.1f a tick.", run.packets() / (double) Math.max(1, n)));
		if (!run.notes().isEmpty()) {
			report.line("Scene: " + run.notes() + ".");
		}
		report.blank();
		report.line("**Entity ticks by type** (mean ms a tick; our minds and mixins run inside these):");
		report.blank();
		report.table(List.of("Type", "ms a tick", "Ticks of it a tick"), costRows(r.entityCosts(), n, 10));
		report.line("**Block entity ticks by type:**");
		report.blank();
		report.table(List.of("Type", "ms a tick", "Ticks of it a tick"), costRows(r.blockEntityCosts(), n, 6));
		int samples = r.samples();
		report.line("**Our code** (the outermost frame of one of our mods in " + samples + " stack samples of the server thread, about one each"
				+ " half millisecond; ms a tick is the share of samples times the mean tick):");
		report.blank();
		List<List<String>> ours = new ArrayList<>();
		for (Map.Entry<String, Integer> e : r.ourCosts().stream().limit(12).toList()) {
			double share = e.getValue() / (double) Math.max(1, samples);
			ours.add(List.of(e.getKey(), Report.num(share * 100) + "%", Report.num(share * mean)));
		}
		double oursTotal = r.ourCosts().stream().mapToInt(Map.Entry::getValue).sum() / (double) Math.max(1, samples);
		ours.add(List.of("All our code", Report.num(oursTotal * 100) + "%", Report.num(oursTotal * mean)));
		report.table(List.of("Entry point", "Share of samples", "ms a tick"), ours);
		if (TickRecorder.cpuPercentile(ticks, 0.95) > VANILLA_TICK_MS / 2) {
			report.flag("95th percentile CPU " + Report.num(TickRecorder.cpuPercentile(ticks, 0.95)) + " ms is over half of vanilla's 50 ms tick");
		}
		TickRecorder.Tick worstTick = ticks.stream().max(Comparator.comparingDouble(TickRecorder.Tick::ms)).orElse(null);
		if (worstTick != null && worst > VANILLA_TICK_MS && worstTick.cpuMs() > VANILLA_TICK_MS / 2) {
			report.flag("worst tick " + Report.num(worst) + " ms (CPU " + Report.num(worstTick.cpuMs()) + ") is over vanilla's 50 ms tick: a visible stutter");
		}
		report.line("The slowest ticks' stacks: build/reports/bubba/busy-scene-slow-ticks.md (printed by the same run).");
		report.write();
		Report slow = Report.named("busy-scene-slow-ticks");
		slow.line("The busy scene's " + Math.min(3, n) + " slowest ticks by server thread CPU time and the server thread's most sampled places in each: the path"
				+ " from the server tick down, our outermost frame if any, and the innermost frames.");
		slow.blank();
		List<TickRecorder.Tick> slowest = ticks.stream().sorted(Comparator.comparingDouble(TickRecorder.Tick::cpuMs).reversed()).limit(3).toList();
		for (TickRecorder.Tick t : slowest) {
			slow.line(String.format(java.util.Locale.ROOT, "- tick %d (%d of the run): %.2f ms (CPU %.2f ms); entities %.2f ms, block entities %.2f ms,"
					+ " garbage collection %d ms; %d samples", t.serverTick(), ticks.indexOf(t) + 1, t.ms(), t.cpuMs(), t.entityNs() / 1.0E6,
					t.blockEntityNs() / 1.0E6, t.gcMs(), r.samplesIn(t.serverTick())));
			slow.line("```");
			for (Map.Entry<String, Integer> e : r.stacksOf(t.serverTick()).stream().limit(4).toList()) {
				slow.line(e.getValue() + " x " + e.getKey());
			}
			slow.line("```");
		}
		slow.write();
	}

	private static List<String> row(String what, double ms, double cpu) {
		return List.of(what, Report.num(ms), Report.num(ms / VANILLA_TICK_MS * 100) + "%", Double.isNaN(cpu) ? "" : Report.num(cpu));
	}

	private static List<List<String>> costRows(List<TickRecorder.Cost> costs, int ticks, int limit) {
		List<List<String>> rows = new ArrayList<>();
		for (TickRecorder.Cost c : costs.stream().limit(limit).toList()) {
			rows.add(List.of(c.name().replace("minecraft:", ""), Report.num(c.ns() / 1.0E6 / Math.max(1, ticks)),
					Report.num(c.count() / (double) Math.max(1, ticks))));
		}
		return rows;
	}
}
