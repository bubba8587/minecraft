// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.Map;
import java.util.TreeMap;

/** Why structure plans said no, counted by reason while a caller listens on this thread (tests and /place diagnostics); off otherwise. */
public final class Refusals {
	private static final ThreadLocal<Map<String, Integer>> LISTENING = new ThreadLocal<>();

	private Refusals() {
	}

	/** Starts counting on this thread. */
	public static void listen() {
		LISTENING.set(new TreeMap<>());
	}

	/** Stops counting and returns what was counted, e.g. "sightline 14, spacing 1". */
	public static String stop() {
		Map<String, Integer> counted = LISTENING.get();
		LISTENING.remove();
		if (counted == null || counted.isEmpty()) {
			return "no refusals counted";
		}
		StringBuilder out = new StringBuilder();
		counted.forEach((why, n) -> out.append(out.isEmpty() ? "" : ", ").append(why).append(' ').append(n));
		return out.toString();
	}

	/** Counts one refusal and returns null, so a planner can write {@code return Refusals.no("why")}. */
	public static <T> T no(String why) {
		Map<String, Integer> counted = LISTENING.get();
		if (counted != null) {
			counted.merge(why, 1, Integer::sum);
		}
		return null;
	}
}
