// dte:A4
package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootTable;

/** A loaded loot table's entries, read from its codec's JSON: which items it can give and at what chance. No rolling. */
public final class LootLook {
	private static final int MAX_DEPTH = 8;

	/** One item entry and the chance its pool's and its own random_chance conditions give (1 when none). */
	public record Entry(JsonObject json, float chance) {
		public String item() {
			return json.get("name").getAsString();
		}
	}

	private LootLook() {
	}

	/** The table as loaded (after every mod's changes), encoded by vanilla's codec; null when no such table is loaded. */
	public static JsonObject json(ServerLevel level, ResourceKey<LootTable> key) {
		LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
		if (table == LootTable.EMPTY) {
			return null;
		}
		return LootTable.DIRECT_CODEC.encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), table).getOrThrow().getAsJsonObject();
	}

	/** Every item entry in the table, nested tables followed. */
	public static List<Entry> entries(ServerLevel level, ResourceKey<LootTable> key) {
		List<Entry> out = new ArrayList<>();
		table(level, json(level, key), 1.0F, out, 0);
		return out;
	}

	/** The entries giving this item. */
	public static List<Entry> of(ServerLevel level, ResourceKey<LootTable> key, Item item) {
		String id = BuiltInRegistries.ITEM.getKey(item).toString();
		return matching(level, key, e -> e.item().equals(id));
	}

	/** The entries that pass the test. */
	public static List<Entry> matching(ServerLevel level, ResourceKey<LootTable> key, Predicate<Entry> test) {
		return entries(level, key).stream().filter(test).toList();
	}

	/** Whether the entry's JSON names this id anywhere (an enchantment in its function, a component). */
	public static boolean mentions(Entry entry, String id) {
		return entry.json().toString().contains("\"" + id + "\"");
	}

	private static void table(ServerLevel level, JsonObject table, float chance, List<Entry> out, int depth) {
		if (table == null || depth > MAX_DEPTH || !table.has("pools")) {
			return;
		}
		for (JsonElement pool : table.getAsJsonArray("pools")) {
			JsonObject p = pool.getAsJsonObject();
			float c = chance * chanceOf(p.get("condition"));
			for (JsonElement entry : p.getAsJsonArray("entries")) {
				entry(level, entry.getAsJsonObject(), c, out, depth);
			}
		}
	}

	private static void entry(ServerLevel level, JsonObject entry, float chance, List<Entry> out, int depth) {
		float c = chance * chanceOf(entry.get("condition"));
		String type = entry.has("type") ? entry.get("type").getAsString() : "";
		switch (type) {
			case "minecraft:item" -> out.add(new Entry(entry, c));
			case "minecraft:loot_table" -> nested(level, entry.get("value"), c, out, depth + 1);
			default -> {
				if (entry.has("children")) {
					for (JsonElement child : entry.getAsJsonArray("children")) {
						entry(level, child.getAsJsonObject(), c, out, depth);
					}
				}
			}
		}
	}

	private static void nested(ServerLevel level, JsonElement value, float chance, List<Entry> out, int depth) {
		if (value == null) {
			return;
		}
		if (value.isJsonArray()) {
			value.getAsJsonArray().forEach(v -> nested(level, v, chance, out, depth));
		} else if (value.isJsonObject()) {
			table(level, value.getAsJsonObject(), chance, out, depth);
		} else if (!value.getAsString().startsWith("#")) {
			table(level, json(level, ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(value.getAsString()))), chance, out, depth);
		}
	}

	/** The product of the plain random_chance conditions in a condition (all_of followed); other conditions count as 1. */
	public static float chanceOf(JsonElement condition) {
		if (condition == null) {
			return 1.0F;
		}
		if (condition.isJsonArray()) {
			float c = 1.0F;
			for (JsonElement e : condition.getAsJsonArray()) {
				c *= chanceOf(e);
			}
			return c;
		}
		if (!condition.isJsonObject()) {
			return 1.0F;
		}
		JsonObject o = condition.getAsJsonObject();
		String type = o.has("type") ? o.get("type").getAsString() : o.has("condition") ? o.get("condition").getAsString() : "";
		if (type.equals("minecraft:all_of")) {
			return chanceOf(o.get("terms"));
		}
		if (type.equals("minecraft:random_chance")) {
			JsonElement chance = o.get("chance");
			if (chance == null) {
				return 1.0F;
			}
			if (chance.isJsonPrimitive()) {
				return chance.getAsFloat();
			}
			if (chance.isJsonObject() && chance.getAsJsonObject().has("value")) {
				return chance.getAsJsonObject().get("value").getAsFloat();
			}
		}
		return 1.0F;
	}
}
