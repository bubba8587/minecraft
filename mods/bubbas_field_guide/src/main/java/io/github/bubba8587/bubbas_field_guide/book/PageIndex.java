package io.github.bubba8587.bubbas_field_guide.book;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;

/**
 * The book's pages: art and running order from {@code field_guide/pages.json} (written by tools/posters/book.py
 * export-mod), unlocks from {@code field_guide/unlocks.json}, keyed by subject and side so a renumbered book keeps
 * them (specs/field-guide-mod.md).
 */
public record PageIndex(int pageWidth, int pageHeight, int lockedPaper, int lockedInk, Map<Integer, Page> pages, List<Chapter> chapters) {
	public static final String PAGES = "/assets/bubbas_field_guide/field_guide/pages.json";
	public static final String UNLOCKS = "/assets/bubbas_field_guide/field_guide/unlocks.json";

	/** One page: its number, art, subject and what unlocks it. */
	public record Page(int number, Identifier texture, String subject, String what, String unlockText, Unlock unlock) {
	}

	/** One chapter of the running order: its bookmark's label, its name, and its built pages in order. */
	public record Chapter(String tab, String name, List<Integer> pages) {
		/** Whether this spread (by its left page) holds one of the chapter's pages. */
		public boolean holds(int left) {
			return this.pages.contains(left) || this.pages.contains(left + 1);
		}

		/** The chapter's first page this player has, if any. */
		public int firstOpen(PageIndex book, Predicate<Identifier> done) {
			return this.pages.stream().filter(n -> book.pages().get(n).unlock().unlocked(done)).findFirst().orElse(-1);
		}
	}

	/** Loads both files from the mod's own resources. */
	public static PageIndex load() {
		return parse(read(PAGES), read(UNLOCKS));
	}

	public static PageIndex parse(JsonObject pages, JsonObject unlocks) {
		JsonObject bySubject = unlocks.getAsJsonObject("pages");
		Map<Integer, Page> out = new LinkedHashMap<>();
		for (JsonElement e : pages.getAsJsonArray("pages")) {
			JsonObject p = e.getAsJsonObject();
			int number = p.get("page").getAsInt();
			String subject = p.get("subject").getAsString();
			JsonObject sides = bySubject.has(subject) ? bySubject.getAsJsonObject(subject) : null;
			JsonElement unlock = sides == null ? null : sides.get(side(number));
			if (unlock == null) {
				throw new IllegalStateException("page " + number + " (" + subject + ", " + side(number) + ") has no unlock in unlocks.json");
			}
			out.put(number, new Page(number, Identifier.parse(p.get("texture").getAsString()), subject,
					p.get("what").getAsString(), p.get("unlock").getAsString(), Unlock.parse(unlock)));
		}
		List<Chapter> chapters = new ArrayList<>();
		if (pages.has("chapters")) {
			for (JsonElement e : pages.getAsJsonArray("chapters")) {
				JsonObject c = e.getAsJsonObject();
				List<Integer> numbers = new ArrayList<>();
				c.getAsJsonArray("pages").forEach(n -> numbers.add(n.getAsInt()));
				chapters.add(new Chapter(c.get("tab").getAsString(), c.get("name").getAsString(), List.copyOf(numbers)));
			}
		}
		JsonObject locked = pages.getAsJsonObject("locked");
		var size = pages.getAsJsonArray("page_size");
		return new PageIndex(size.get(0).getAsInt(), size.get(1).getAsInt(), colour(locked.get("paper").getAsString()),
				colour(locked.get("ink").getAsString()), Collections.unmodifiableMap(out), List.copyOf(chapters));
	}

	/** The left page number of every spread with at least one page, in order: a spread is an even page and the odd one after. */
	public List<Integer> spreads() {
		TreeSet<Integer> lefts = new TreeSet<>();
		for (int n : this.pages.keySet()) {
			lefts.add(n - Math.floorMod(n, 2));
		}
		return new ArrayList<>(lefts);
	}

	/** A spread's side as unlocks.json names it: even pages are left, odd pages right. */
	public static String side(int number) {
		return Math.floorMod(number, 2) == 0 ? "left" : "right";
	}

	/** The number of a subject's left or right page, wherever the running order puts it. */
	public int number(String subject, boolean right) {
		return this.pages.values().stream().filter(p -> p.subject().equals(subject) && side(p.number()).equals(right ? "right" : "left"))
				.mapToInt(Page::number).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("no " + (right ? "right" : "left") + " page for " + subject));
	}

	/** Pages this player has, by the advancements they've done. */
	public List<Integer> unlocked(Predicate<Identifier> done) {
		return this.pages.values().stream().filter(p -> p.unlock().unlocked(done)).map(Page::number).toList();
	}

	private static int colour(String hex) {
		return 0xFF000000 | Integer.parseInt(hex.substring(1), 16);
	}

	static JsonObject read(String path) {
		try (InputStream in = PageIndex.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IllegalStateException("missing " + path);
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				return JsonParser.parseReader(reader).getAsJsonObject();
			}
		} catch (IOException e) {
			throw new IllegalStateException(path, e);
		}
	}
}
