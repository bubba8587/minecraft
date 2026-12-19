package io.github.bubba8587.bubbas_field_guide.book;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

/**
 * Which open pages the player has seen in the book, per world or server (specs/field-guide-mod.md "New-page cue").
 * Pages are named by subject and side, so a renumbered book keeps them.
 */
public final class SeenPages {
	private final Map<String, Set<String>> worlds = new TreeMap<>();

	/** A page's lasting name: its subject and side. */
	public static String name(PageIndex.Page page) {
		return page.subject() + "/" + PageIndex.side(page.number());
	}

	/** The names of every page open by these advancements. */
	public static Set<String> open(PageIndex book, Predicate<Identifier> done) {
		Set<String> out = new LinkedHashSet<>();
		for (PageIndex.Page page : book.pages().values()) {
			if (page.unlock().unlocked(done)) {
				out.add(name(page));
			}
		}
		return out;
	}

	/** Whether any of these open pages hasn't been seen in this world. */
	public boolean unread(String world, Collection<String> open) {
		Set<String> seen = this.worlds.getOrDefault(world, Set.of());
		return !seen.containsAll(open);
	}

	/** Marks these open pages seen in this world; true if that changed anything. */
	public boolean markSeen(String world, Collection<String> open) {
		return this.worlds.computeIfAbsent(world, w -> new TreeSet<>()).addAll(open);
	}

	/** Forgets one world. */
	public void forget(String world) {
		this.worlds.remove(world);
	}

	/** Pages in {@code now} that weren't in {@code before}. */
	public static List<String> newlyOpen(Collection<String> before, Collection<String> now) {
		return now.stream().filter(p -> !before.contains(p)).toList();
	}

	public JsonObject toJson() {
		JsonObject worlds = new JsonObject();
		this.worlds.forEach((world, pages) -> {
			JsonArray list = new JsonArray();
			pages.forEach(list::add);
			worlds.add(world, list);
		});
		JsonObject out = new JsonObject();
		out.add("worlds", worlds);
		return out;
	}

	/** Reads what {@link #toJson} wrote; anything unreadable is skipped. */
	public static SeenPages fromJson(JsonObject json) {
		SeenPages out = new SeenPages();
		if (json.get("worlds") instanceof JsonObject worlds) {
			for (var entry : worlds.entrySet()) {
				if (entry.getValue() instanceof JsonArray list) {
					Set<String> pages = new TreeSet<>();
					for (JsonElement e : list) {
						if (e.isJsonPrimitive()) {
							pages.add(e.getAsString());
						}
					}
					out.worlds.put(entry.getKey(), pages);
				}
			}
		}
		return out;
	}
}
