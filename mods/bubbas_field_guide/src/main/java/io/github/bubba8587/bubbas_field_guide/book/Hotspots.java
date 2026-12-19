package io.github.bubba8587.bubbas_field_guide.book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jspecify.annotations.Nullable;

/**
 * The click targets the page art draws: page tabs, arrow boxes and the contents' lines, each a box in page-art pixels and
 * the page it points to, from {@code field_guide/hotspots.json} (written by tools/posters/book.py export-mod;
 * specs/field-guide-mod.md "Navigation").
 */
public record Hotspots(Map<Integer, List<Spot>> pages) {
	public static final String PATH = "/assets/bubbas_field_guide/field_guide/hotspots.json";

	/** One target: its box on the page art and the page it goes to. */
	public record Spot(int x, int y, int w, int h, int to, String kind) {
		/** Whether this art point falls in the box grown by {@code pad} art pixels on every side. */
		public boolean contains(double ax, double ay, double pad) {
			return ax >= this.x - pad && ax < this.x + this.w + pad && ay >= this.y - pad && ay < this.y + this.h + pad;
		}
	}

	public static Hotspots load() {
		return parse(PageIndex.read(PATH));
	}

	public static Hotspots parse(JsonObject json) {
		Map<Integer, List<Spot>> out = new LinkedHashMap<>();
		for (Map.Entry<String, JsonElement> page : json.getAsJsonObject("pages").entrySet()) {
			List<Spot> spots = new ArrayList<>();
			for (JsonElement e : page.getValue().getAsJsonArray()) {
				JsonObject s = e.getAsJsonObject();
				spots.add(new Spot(s.get("x").getAsInt(), s.get("y").getAsInt(), s.get("w").getAsInt(), s.get("h").getAsInt(),
						s.get("to").getAsInt(), s.get("kind").getAsString()));
			}
			out.put(Integer.parseInt(page.getKey()), List.copyOf(spots));
		}
		return new Hotspots(Collections.unmodifiableMap(out));
	}

	/** The targets drawn on this page. */
	public List<Spot> on(int page) {
		return this.pages.getOrDefault(page, List.of());
	}

	/** The target under this art point of the page, the box grown by {@code pad} art pixels, or null. */
	public @Nullable Spot at(int page, double ax, double ay, double pad) {
		for (Spot s : this.on(page)) {
			if (s.contains(ax, ay, 0)) {
				return s;
			}
		}
		for (Spot s : this.on(page)) {
			if (s.contains(ax, ay, pad)) {
				return s;
			}
		}
		return null;
	}
}
