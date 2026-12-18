package io.github.bubba8587.bubbas_field_guide.book;

import java.util.List;
import java.util.function.Predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

/** What unlocks a page: always, or at least {@code count} of these advancements done. */
public record Unlock(boolean always, List<Identifier> any, int count) {
	public static final Unlock ALWAYS = new Unlock(true, List.of(), 0);

	public Unlock {
		any = List.copyOf(any);
		if (!always && (any.isEmpty() || count < 1 || count > any.size())) {
			throw new IllegalArgumentException("an unlock needs 1.." + any.size() + " of " + any + ", not " + count);
		}
	}

	/** {@code "always"}, a list (any one is enough), or {@code {"any": [...], "count": n}}. */
	public static Unlock parse(JsonElement json) {
		if (json.isJsonPrimitive() && json.getAsString().equals("always")) {
			return ALWAYS;
		}
		if (json.isJsonArray()) {
			return new Unlock(false, ids(json), 1);
		}
		JsonObject object = json.getAsJsonObject();
		return new Unlock(false, ids(object.get("any")), object.has("count") ? object.get("count").getAsInt() : 1);
	}

	private static List<Identifier> ids(JsonElement array) {
		return array.getAsJsonArray().asList().stream().map(e -> Identifier.parse(e.getAsString())).toList();
	}

	/** Whether a player with these advancements done has the page. */
	public boolean unlocked(Predicate<Identifier> done) {
		return this.always || this.any.stream().filter(done).limit(this.count).count() >= this.count;
	}
}
