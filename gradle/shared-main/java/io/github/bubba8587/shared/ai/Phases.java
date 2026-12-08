// dte:A4
package io.github.bubba8587.shared.ai;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/** A mob mind's states, each with a time limit and a way out (specs/mob-behavior.md rule 1). */
public final class Phases<S extends Enum<S>> implements Supplier<String> {
	public static final int HISTORY = 32;

	public record Transition<S>(long tick, S from, S to, String reason) {
		@Override
		public String toString() {
			return "t" + tick + " " + from + "->" + to + " (" + reason + ")";
		}
	}

	private record Limit<S>(int minTicks, int maxTicks, S fallback, boolean planned) {
	}

	private record Range(int min, int max) {
	}

	private final String name;
	private final Map<S, Limit<S>> limits;
	private final Map<S, Integer> beats;
	private final Map<S, Range> cooldowns;
	private final Map<S, Long> coolUntil;
	private final Map<S, List<Consumer<String>>> onEnter;
	private final Map<S, List<Consumer<String>>> onExit;
	private final RandomGenerator random;
	private final ArrayDeque<Transition<S>> history = new ArrayDeque<>();
	private S state;
	private int ticksIn;
	private int settle;
	private int limitNow;
	private long clock;

	private Phases(Builder<S> b, S start) {
		this.name = b.name;
		this.limits = b.limits;
		this.beats = b.beats;
		this.cooldowns = b.cooldowns;
		this.coolUntil = new EnumMap<>(b.type);
		this.onEnter = b.onEnter;
		this.onExit = b.onExit;
		this.random = b.random;
		this.state = start;
		this.settle = beats.getOrDefault(start, 0);
		this.limitNow = draw(limits.get(start));
	}

	private int draw(Limit<S> limit) {
		if (limit.maxTicks() == Integer.MAX_VALUE || limit.minTicks() >= limit.maxTicks()) {
			return limit.maxTicks();
		}
		return limit.minTicks() + random.nextInt(limit.maxTicks() - limit.minTicks() + 1);
	}

	public static <S extends Enum<S>> Builder<S> of(String name, Class<S> type) {
		return new Builder<>(name, type);
	}

	public static final class Builder<S extends Enum<S>> {
		private final String name;
		private final Class<S> type;
		private final Map<S, Limit<S>> limits;
		private final Map<S, Integer> beats;
		private final Map<S, Range> cooldowns;
		private final Map<S, List<Consumer<String>>> onEnter;
		private final Map<S, List<Consumer<String>>> onExit;
		private RandomGenerator random = new SplittableRandom();

		private Builder(String name, Class<S> type) {
			this.name = name;
			this.type = type;
			this.limits = new EnumMap<>(type);
			this.beats = new EnumMap<>(type);
			this.cooldowns = new EnumMap<>(type);
			this.onEnter = new EnumMap<>(type);
			this.onExit = new EnumMap<>(type);
		}

		/** The state lasts at most maxTicks, then the mind goes to fallback (a rescue: traced as "timed out"). */
		public Builder<S> limit(S state, int maxTicks, S fallback) {
			return limit(state, maxTicks, maxTicks, fallback);
		}

		/** A limit drawn between minTicks and maxTicks on each entry, so a group doesn't act in lockstep. */
		public Builder<S> limit(S state, int minTicks, int maxTicks, S fallback) {
			check(state, minTicks, maxTicks, fallback);
			limits.put(state, new Limit<>(minTicks, maxTicks, fallback, false));
			return this;
		}

		/** A planned step: after the ticks the mind moves on to next (traced as "finished", not "timed out"). */
		public Builder<S> then(S state, int ticks, S next) {
			return then(state, ticks, ticks, next);
		}

		public Builder<S> then(S state, int minTicks, int maxTicks, S next) {
			check(state, minTicks, maxTicks, next);
			limits.put(state, new Limit<>(minTicks, maxTicks, next, true));
			return this;
		}

		private void check(S state, int minTicks, int maxTicks, S next) {
			if (minTicks <= 0 || maxTicks < minTicks) {
				throw new IllegalArgumentException(name + "." + state + ": a limit must be at least one tick, min <= max");
			}
			if (next == state) {
				throw new IllegalArgumentException(name + "." + state + ": the fallback can't be the state itself");
			}
		}

		/** After the state ends, however it ends, it can't be entered again for this many ticks (min to max). */
		public Builder<S> cooldown(S state, int minTicks, int maxTicks) {
			cooldowns.put(state, new Range(Math.max(0, minTicks), Math.max(minTicks, maxTicks)));
			return this;
		}

		/** Runs on entering the state, with the transition's reason. */
		public Builder<S> onEnter(S state, Consumer<String> hook) {
			onEnter.computeIfAbsent(state, k -> new ArrayList<>()).add(hook);
			return this;
		}

		/** Runs on leaving the state, a timeout included, with the transition's reason. */
		public Builder<S> onExit(S state, Consumer<String> hook) {
			onExit.computeIfAbsent(state, k -> new ArrayList<>()).add(hook);
			return this;
		}

		/** The random source for ranged limits and cooldowns (the mob's own random, for repeatable tests). */
		public Builder<S> random(RandomGenerator random) {
			this.random = random;
			return this;
		}

		/** A resting state with no limit (idle, asleep); the reason is required so the choice is visible in review. */
		public Builder<S> openEnded(S state, String reason) {
			if (reason == null || reason.isBlank()) {
				throw new IllegalArgumentException(name + "." + state + ": say why it has no limit");
			}
			limits.put(state, new Limit<>(Integer.MAX_VALUE, Integer.MAX_VALUE, null, false));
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
			return new Phases<>(this, initial);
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

	/** Whether the state is past its cooldown (always true for a state without one). */
	public boolean ready(S s) {
		Long until = coolUntil.get(s);
		return until == null || clock >= until;
	}

	/** Moves to another state; false (and no move) when it is the current state or still cooling down. */
	public boolean go(S next, String reason) {
		if (next == state || !ready(next)) {
			return false;
		}
		move(next, reason);
		return true;
	}

	/** Loading a save: enters the state as if it had been in it this many ticks (its beat and limit counted from then). */
	public void resume(S next, int ticks, String reason) {
		S from = state;
		int elapsed = Math.max(0, ticks);
		if (next != from) {
			history.addLast(new Transition<>(clock, from, next, reason));
			if (history.size() > HISTORY) {
				history.removeFirst();
			}
		}
		state = next;
		ticksIn = elapsed;
		settle = Math.max(0, beats.getOrDefault(next, 0) - elapsed);
		limitNow = draw(limits.get(next));
		for (Consumer<String> hook : onEnter.getOrDefault(next, List.of())) {
			hook.accept(reason);
		}
	}

	private void move(S next, String reason) {
		S from = state;
		Range cool = cooldowns.get(from);
		if (cool != null) {
			int ticks = cool.min() >= cool.max() ? cool.max() : cool.min() + random.nextInt(cool.max() - cool.min() + 1);
			coolUntil.put(from, clock + ticks);
		}
		for (Consumer<String> hook : onExit.getOrDefault(from, List.of())) {
			hook.accept(reason);
		}
		history.addLast(new Transition<>(clock, from, next, reason));
		if (history.size() > HISTORY) {
			history.removeFirst();
		}
		state = next;
		ticksIn = 0;
		settle = beats.getOrDefault(next, 0);
		limitNow = draw(limits.get(next));
		for (Consumer<String> hook : onEnter.getOrDefault(next, List.of())) {
			hook.accept(reason);
		}
	}

	/** Once per mob tick: counts time and enforces the current state's limit (a fallback ignores cooldowns). */
	public void tick() {
		clock++;
		ticksIn++;
		if (settle > 0) {
			settle--;
		}
		Limit<S> limit = limits.get(state);
		if (limit.fallback() != null && ticksIn >= limitNow) {
			move(limit.fallback(), limit.planned() ? "finished" : "timed out after " + limitNow + " ticks");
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

	// Tracking: weak refs so capturing hooks never pin mobs in WeakHashMap; one lock, as mobs are built on worldgen threads too

	private static final Map<Object, List<WeakReference<Phases<?>>>> TRACKED = new WeakHashMap<>();
	private static boolean published;

	/** Registers this mind under its mob, so traces and failure logs can show it. */
	public Phases<S> track(Object mob) {
		synchronized (TRACKED) {
			if (!published) {
				published = true;
				MindShare.publish();
			}
			List<WeakReference<Phases<?>>> list = TRACKED.computeIfAbsent(mob, k -> new ArrayList<>());
			list.removeIf(r -> r.get() == null);
			list.add(new WeakReference<>(this));
		}
		return this;
	}

	/** Drops every tracked reference (server stop cleanup, registered by MindShare on first track). */
	public static void clearAll() {
		synchronized (TRACKED) {
			TRACKED.clear();
		}
	}

	/** Every tracked mind of a mob, one per line, or "" for none. */
	public static String describe(Object mob) {
		synchronized (TRACKED) {
			List<WeakReference<Phases<?>>> minds = TRACKED.get(mob);
			if (minds == null) {
				return "";
			}
			StringBuilder out = new StringBuilder();
			for (Iterator<WeakReference<Phases<?>>> it = minds.iterator(); it.hasNext(); ) {
				Phases<?> p = it.next().get();
				if (p == null) {
					it.remove();
				} else {
					out.append(out.isEmpty() ? "" : "\n").append(p.get());
				}
			}
			return out.toString();
		}
	}
}
