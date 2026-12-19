package io.github.bubba8587.bubbas_field_guide.book;

import java.util.ArrayDeque;
import java.util.Deque;

import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuideTuning;

/** The spreads a reader jumped away from, newest last, for the back button (specs/field-guide-mod.md "Navigation"). */
public final class History {
	private final Deque<Integer> spreads = new ArrayDeque<>();

	/** Notes the spread (its left page) being left by a jump; the oldest is forgotten past the limit. */
	public void push(int left) {
		if (!this.spreads.isEmpty() && this.spreads.peekLast() == left) {
			return;
		}
		this.spreads.addLast(left);
		while (this.spreads.size() > BubbasFieldGuideTuning.HISTORY_LIMIT) {
			this.spreads.removeFirst();
		}
	}

	/** The spread to go back to, or -1 when there is none. */
	public int pop() {
		return this.spreads.isEmpty() ? -1 : this.spreads.removeLast();
	}

	/** The spread back would go to, or -1. */
	public int peek() {
		return this.spreads.isEmpty() ? -1 : this.spreads.peekLast();
	}

	public boolean isEmpty() {
		return this.spreads.isEmpty();
	}

	public int size() {
		return this.spreads.size();
	}

	public void clear() {
		this.spreads.clear();
	}
}
