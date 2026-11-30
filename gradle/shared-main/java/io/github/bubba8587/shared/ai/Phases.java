// dte:A4
package io.github.bubba8587.shared.ai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * A mob mind's states: each has a time limit and a fallback, or is declared open-ended with a reason; entering one can
 * start with a settling beat. Keeps the last transitions for traces. specs/mob-behavior.md.
 */
public final class Phases<S extends Enum<S>> implements Supplier<String> {
	public static final int HISTORY = 32;

	public record Transition<S>(long tick, S from, S to, String reason) {
		@Override
		public String toString() {
			return "t" + tick + " " + from + "->" + to + " (" + reason + ")";
		}
	}

	private record Limit<S>(int maxTicks, S fallback) {
	}

	private final String name;
	private final Map<S, Limit<S>> limits;
	private final Map<S, Integer> beats;
	private final ArrayDeque<Transition<S>> history = new ArrayDeque<>();
	private S state;
	private int ticksIn;
	private int settle;
	private long clock;

	private Phases(String name, Map<S, Limit<S>> limits, Map<S, Integer> beats, S start) {
		this.name = name;
		this.limits = limits;
		this.beats = beats;
		this.state = start;
		this.settle = beats.getOrDefault(start, 0);
	}

	public static <S extends Enum<S>> Builder<S> of(String name, Class<S> type) {
		return new Builder<>(name, type);
	}

	public static final class Builder<S extends Enum<S>> {
		private final String name;
		private final Class<S> type;
		private final Map<S, Limit<S>> limits;
		private final Map<S, Integer> beats;

		private Builder(String name, Class<S> type) {
			this.name = name;
			this.type = type;
			this.limits = new EnumMap<>(type);
			this.beats = new EnumMap<>(type);
		}

		/** The state lasts at most maxTicks, then the mind goes to fallback. */
		public Builder<S> limit(S state, int maxTicks, S fallback) {
			if (maxTicks <= 0) {
				throw new IllegalArgumentException(name + "." + state + ": a limit must be at least one tick");
			}
			if (fallback == state) {
				throw new IllegalArgumentException(name + "." + state + ": the fallback can't be the state itself");
			}
			limits.put(state, new Limit<>(maxTicks, fallback));
			return this;
		}

		/** A resting state with no limit (idle, asleep); the reason is required so the choice is visible in review. */
		public Builder<S> openEnded(S state, String reason) {
			if (reason == null || reason.isBlank()) {
				throw new IllegalArgumentException(name + "." + state + ": say why it has no limit");
			}
			limits.put(state, new Limit<>(Integer.MAX_VALUE, null));
			return this;
		}

		/** Entering this state starts with a pause of this many ticks (wind-up, a look, a tell). */
		public Builder<S> beat(S state, int ticks) {
			beats.put(state, Math.max(0, ticks));
			return this;
		}

		/** Fails naming every state that has neither a limit nor an open-ended reason. */
		public Phases<S> start(S initial) {
			List<String> missing = new ArrayList<>();
			for (S s : type.getEnumConstants()) {
				if (!limits.containsKey(s)) {
					missing.add(s.name());
				}
			}
			if (!missing.isEmpty()) {
				throw new IllegalStateException(name + ": no limit or open-ended reason for " + String.join(", ", missing));
			}
			return new Phases<>(name, limits, beats, initial);
		}
	}

	public S state() {
		return state;
	}

	public boolean is(S s) {
		return state == s;
	}

	/** Ticks since the state was entered, the beat included. */
	public int ticksIn() {
		return ticksIn;
	}

	/** True during the entry beat: the mob holds still, looks, plays its tell, and doesn't act yet. */
	public boolean settling() {
		return settle > 0;
	}

	/** Moves to another state; staying in the same state does nothing. */
	public void go(S next, String reason) {
		if (next == state) {
			return;
		}
		history.addLast(new Transition<>(clock, state, next, reason));
		if (history.size() > HISTORY) {
			history.removeFirst();
		}
		state = next;
		ticksIn = 0;
		settle = beats.getOrDefault(next, 0);
	}

	/** Once per mob tick: counts time and enforces the current state's limit. */
	public void tick() {
		clock++;
		ticksIn++;
		if (settle > 0) {
			settle--;
		}
		Limit<S> limit = limits.get(state);
		if (limit.fallback() != null && ticksIn >= limit.maxTicks()) {
			go(limit.fallback(), "timed out after " + limit.maxTicks() + " ticks");
		}
	}

	public List<Transition<S>> history() {
		return Collections.unmodifiableList(new ArrayList<>(history));
	}

	/** One line: name, state, time in it, and the recent transitions. */
	@Override
	public String get() {
		StringBuilder out = new StringBuilder(name).append(' ').append(state).append(" for ").append(ticksIn).append(" ticks");
		if (settling()) {
			out.append(" (settling)");
		}
		for (Transition<S> t : history) {
			out.append(" | ").append(t);
		}
		return out.toString();
	}

	@Override
	public String toString() {
		return get();
	}

	// Tracking: which minds belong to which mob, for traces and failure logs (server thread only)

	private static final Map<Object, List<Phases<?>>> TRACKED = new WeakHashMap<>();
	private static boolean published;

	/** Registers this mind under its mob, so traces and failure logs can show it. */
	public Phases<S> track(Object mob) {
		if (!published) {
			published = true;
			MindShare.publish();
		}
		TRACKED.computeIfAbsent(mob, k -> new ArrayList<>()).add(this);
		return this;
	}

	/** Every tracked mind of a mob, one per line, or "" for none. */
	public static String describe(Object mob) {
		List<Phases<?>> minds = TRACKED.get(mob);
		if (minds == null) {
			return "";
		}
		StringBuilder out = new StringBuilder();
		for (Phases<?> p : minds) {
			out.append(out.isEmpty() ? "" : "\n").append(p.get());
		}
		return out.toString();
	}
}
