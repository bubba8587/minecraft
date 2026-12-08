// dte:B22
package io.github.bubba8587.bubbas_infused_gems.test;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import io.github.bubba8587.bubbas_infused_gems.balance.Balance;
import io.github.bubba8587.bubbas_infused_gems.effect.GemTotals;
import io.github.bubba8587.shared.test.Report;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.Structure;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: where mobs wear gems and how often, next to an ordinary mob (`python3 tools/report.py gems`). */
public class InfusedGemsReports {
	static final TagKey<Structure> HARD_AREAS = TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("bubbas_infused_gems", "gem_hard_areas"));
	/** A mob in full armor with a weapon: 5 pieces, each rolled on its own. */
	static final int FULL_KIT = 5;

	/** A row's condition: its first entity predicate (not under an "inverted") and its random chance. */
	private static void read(JsonObject term, String[] who, double[] chance) {
		switch (term.get("type").getAsString()) {
			case "minecraft:random_chance" -> chance[0] = term.get("chance").getAsDouble();
			case "minecraft:entity_properties" -> {
				if (who[0].equals("every other mob")) {
					who[0] = term.get("predicate").toString().replace("\"", "");
				}
			}
			case "minecraft:all_of" -> term.getAsJsonArray("terms").forEach(t -> read(t.getAsJsonObject(), who, chance));
			default -> {
			}
		}
	}

	/** The hard-area structures as the game loaded them, each row of the mob gear modifier with its chance, and the captain's helm's material. */
	@GameTest
	public void hardAreas(GameTestHelper helper) {
		Report report = Report.named("gems-hard-areas");
		var structures = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE);
		List<List<String>> rows = new ArrayList<>();
		structures.get(HARD_AREAS).ifPresentOrElse(set -> set.forEach(h -> rows.add(List.of(h.getRegisteredName(), "loaded"))),
				() -> report.flag("the tag " + HARD_AREAS.location() + " did not load"));
		report.line("Structures whose mobs wear gems at the hard-area rate (`#" + HARD_AREAS.location() + "`, " + rows.size() + " loaded):").blank();
		report.table(List.of("Structure", "In the game"), rows);
		if (rows.size() < 12) {
			report.flag("only " + rows.size() + " of the 12 hard-area structures loaded");
		}

		List<List<String>> gear = new ArrayList<>();
		double hard = -1;
		double ordinary = -1;
		try (Reader in = helper.getLevel().getServer().getResourceManager()
				.getResourceOrThrow(Identifier.fromNamespaceAndPath("bubbas_infused_gems", "item_modifier/mob_gear.json")).openAsReader()) {
			for (JsonElement e : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("functions")) {
				JsonObject f = e.getAsJsonObject();
				String[] who = {"every other mob"};
				double[] chance = {1.0};
				read(f.getAsJsonObject("condition"), who, chance);
				if (f.get("gear").getAsString().equals("armor")) {
					if (who[0].contains("gem_hard_areas")) {
						hard = chance[0];
					} else if (who[0].equals("every other mob")) {
						ordinary = chance[0];
					}
				}
				gear.add(List.of(who[0], f.get("gear").getAsString(), Report.num(100 * chance[0]) + "%"));
			}
		} catch (java.io.IOException ex) {
			report.flag("mob_gear.json unreadable: " + ex);
		}
		report.line("Each armor piece and weapon a mob spawns with gets gems with this chance (the first matching row; `mob_gear.json`):").blank();
		report.table(List.of("Who", "Gear", "Chance per piece"), gear);
		if (hard > 0 && ordinary > 0) {
			double kitHard = 1 - Math.pow(1 - hard, FULL_KIT);
			double kitOrdinary = 1 - Math.pow(1 - ordinary, FULL_KIT);
			report.line("A mob in full armor with a weapon (" + FULL_KIT + " pieces) carries at least one gemmed piece " + Report.num(100 * kitHard)
					+ "% of the time in a hard area, " + Report.num(100 * kitOrdinary) + "% elsewhere (x" + Report.num(kitHard / kitOrdinary) + ").").blank();
		}

		Balance b = Balance.get();
		List<List<String>> helm = new ArrayList<>();
		var helmItem = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "captains_helm"));
		for (var stack : List.of(new ItemStack(helmItem), new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.IRON_HELMET))) {
			String m = GemTotals.armorMaterial(stack);
			double alone = GemTotals.pieceFactors(new String[] {m, null, null, null})[0];
			double withChest = GemTotals.pieceFactors(new String[] {m, m, null, null})[0];
			helm.add(List.of(stack.getHoverName().getString(), String.valueOf(m), Report.num(alone), Report.num(withChest)));
		}
		report.line("Gear factor of a helmet's gems (material x matching run, at most 1.0); \"with chest\": a chestplate of the same material beside it.").blank();
		report.table(List.of("Helmet", "Material", "Alone", "With chest"), helm);
		if (!"netherite".equals(GemTotals.armorMaterial(new ItemStack(helmItem)))) {
			report.flag("the Captain's Helm reads as " + GemTotals.armorMaterial(new ItemStack(helmItem)) + ", not netherite (its armor numbers)");
		}
		if (b.gearMaterials.isEmpty()) {
			report.flag("balance.json lists no gear materials");
		}
		report.write();
		helper.succeed();
	}
}
