#!/usr/bin/env python3
"""Recipe book unlock advancements for every recipe-book recipe in our mods and datapacks.

Writes data/<ns>/advancement/recipes/<category>/<recipe>.json next to each recipe, vanilla style: the recipe unlocks
when the player first holds one of its gate items, the recipe's defining or hardest-to-get ingredient(s) (as vanilla
gates the mace on a breeze rod or heavy core and netherite gear on netherite). Gates come from one source file,
tools/recipe-unlocks.json (recipe id -> items or #tags, each one of the recipe's ingredients); every recipe-book recipe
must have an entry, so a new recipe can't skip choosing. The gate table is also written into specs/build.md between
the recipe-unlocks markers. Recipe types the recipe book never shows (brewing, our special types) are skipped; any
other type fails until it is listed in BOOK_TYPES or NON_BOOK_TYPES. Generated files carry no hand edits: rerun
after changing recipes or gates. --check exits 1 when anything is missing, stale or invalid (for CI).

Usage: python3 tools/recipe-unlocks.py [--check]
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
BOOK_TYPES = {
	"minecraft:crafting_shaped", "minecraft:crafting_shapeless", "minecraft:crafting_transmute",
	"minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking",
	"minecraft:smithing_transform", "minecraft:stonecutting",
}
NON_BOOK_TYPES = {
	"minecraft:brewing",
	"bubbas_infused_gems:invert_gem", "bubbas_infused_gems:socket",
	"bubbas_totems_artifacts:relic_shreds",
}
GATES_FILE = ROOT / "tools/recipe-unlocks.json"
SPEC = ROOT / "specs/build.md"
TABLE_START, TABLE_END = "<!-- recipe-unlocks -->", "<!-- /recipe-unlocks -->"


def mod_props(mod_dir):
	f = mod_dir / "gradle.properties"
	if not f.is_file():
		return {}
	return {k.strip(): v.strip() for l in f.read_text(encoding="utf-8").splitlines()
			if "=" in l and not l.lstrip().startswith("#") for k, v in [l.split("=", 1)]}


def data_roots():
	for mod in sorted((ROOT / "mods").iterdir()):
		if not mod.is_dir():
			continue
		props = mod_props(mod)
		if props.get("internal") == "true" or props.get("disabled"):
			continue
		if (mod / "src/main/resources/data").is_dir():
			yield mod / "src/main/resources/data"
	for pack in sorted((ROOT / "datapacks").iterdir()):
		if not pack.is_dir() or pack.name == "refpack" or (pack / "DISABLED").is_file():
			continue
		if (pack / "data").is_dir():
			yield pack / "data"


def norm(ref):
	if ref.startswith("#"):
		return ref if ":" in ref else "#minecraft:" + ref[1:]
	return ref if ":" in ref else "minecraft:" + ref


def ingredients(recipe):
	"""Each ingredient as a list of item ids or tags."""
	t = recipe["type"]
	raw = []
	if t == "minecraft:crafting_shaped":
		used = set("".join(recipe["pattern"]))
		raw = [v for k, v in recipe["key"].items() if k in used]
	elif t == "minecraft:crafting_shapeless":
		raw = recipe["ingredients"]
	elif t == "minecraft:crafting_transmute":
		raw = [recipe["input"], recipe["material"]]
	elif t == "minecraft:smithing_transform":
		raw = [recipe[k] for k in ("template", "base", "addition") if k in recipe]
	else:
		raw = [recipe["ingredient"]]
	out = []
	for r in raw:
		out.append([norm(x) for x in (r if isinstance(r, list) else [r])])
	return out


def result_id(recipe):
	res = recipe.get("result", {})
	return norm(res.get("id", "?") if isinstance(res, dict) else res)


def advancement(recipe_id, gates):
	criteria = {}
	for gate in gates:
		ns, path = gate.lstrip("#").split(":", 1)
		name = "has_" + path.replace("/", "_")
		if name in criteria:
			name = f"has_{ns}_{path.replace('/', '_')}"
		criteria[name] = {"conditions": {"items": [{"items": gate}]}, "trigger": "minecraft:inventory_changed"}
	criteria["has_the_recipe"] = {"conditions": {"recipes": recipe_id}, "trigger": "minecraft:recipe_unlocked"}
	return {
		"parent": "minecraft:recipes/root",
		"criteria": criteria,
		"requirements": [["has_the_recipe"] + [c for c in criteria if c != "has_the_recipe"]],
		"rewards": {"recipes": [recipe_id]},
	}


def short(ref):
	return ref.replace("minecraft:", "")


def table(rows):
	lines = [TABLE_START, "| Recipe | Makes | Unlocks when the player holds | From |", "|---|---|---|---|"]
	for recipe_id, result, gates, source in sorted(rows):
		lines.append(f"| `{recipe_id.split(':', 1)[1]}` | `{short(result)}` | "
				+ " or ".join(f"`{short(g)}`" for g in gates) + f" | {source} |")
	lines.append(TABLE_END)
	return "\n".join(lines)


def main():
	check = "--check" in sys.argv
	gates_all = json.loads(GATES_FILE.read_text(encoding="utf-8"))
	problems = []
	rows = []
	seen = set()
	written = 0
	removed = 0
	for data in data_roots():
		source = data.relative_to(ROOT).parts[1]
		source = ("mod " if data.relative_to(ROOT).parts[0] == "mods" else "datapack ") + source
		for ns_dir in sorted(p for p in data.iterdir() if p.is_dir()):
			expected = set()
			for f in sorted((ns_dir / "recipe").rglob("*.json")) if (ns_dir / "recipe").is_dir() else []:
				recipe = json.loads(f.read_text(encoding="utf-8"))
				rel = f.relative_to(ROOT).as_posix()
				kind = recipe.get("type")
				if kind in NON_BOOK_TYPES:
					continue
				if kind not in BOOK_TYPES:
					problems.append(f"unknown recipe type {kind} in {rel}: add it to BOOK_TYPES or NON_BOOK_TYPES")
					continue
				path = f.relative_to(ns_dir / "recipe").with_suffix("").as_posix()
				recipe_id = f"{ns_dir.name}:{path}"
				seen.add(recipe_id)
				gates = gates_all.get(recipe_id)
				if not gates:
					problems.append(f"no gate for {recipe_id}: add it to tools/recipe-unlocks.json "
							"with its hardest-to-get ingredient(s)")
					continue
				allowed = {a for ing in ingredients(recipe) for a in ing}
				bad = [g for g in gates if g not in allowed]
				if bad:
					problems.append(f"gate {bad} for {recipe_id} is not one of its ingredients {sorted(allowed)}")
					continue
				rows.append((recipe_id, result_id(recipe), gates, source))
				category = recipe.get("category", "misc")
				out = ns_dir / "advancement/recipes" / category / (path + ".json")
				expected.add(out)
				text = json.dumps(advancement(recipe_id, gates), indent="\t") + "\n"
				if out.exists() and out.read_text(encoding="utf-8") == text:
					continue
				if check:
					problems.append("stale or missing: " + out.relative_to(ROOT).as_posix())
					continue
				out.parent.mkdir(parents=True, exist_ok=True)
				out.write_text(text, encoding="utf-8", newline="\n")
				written += 1
			adv_root = ns_dir / "advancement/recipes"
			if adv_root.is_dir():
				for existing in sorted(adv_root.rglob("*.json")):
					if existing not in expected:
						if check:
							problems.append("orphaned unlock: " + existing.relative_to(ROOT).as_posix())
						else:
							existing.unlink()
							removed += 1
	for recipe_id in sorted(set(gates_all) - seen):
		problems.append(f"gate for a recipe that doesn't exist: {recipe_id} (remove it from tools/recipe-unlocks.json)")
	spec = SPEC.read_text(encoding="utf-8")
	if TABLE_START not in spec or TABLE_END not in spec:
		problems.append(f"{SPEC.relative_to(ROOT)} has no {TABLE_START} ... {TABLE_END} block")
	else:
		a, b = spec.index(TABLE_START), spec.index(TABLE_END) + len(TABLE_END)
		new_spec = spec[:a] + table(rows) + spec[b:]
		if new_spec != spec:
			if check:
				problems.append(f"the recipe unlock table in {SPEC.relative_to(ROOT)} is stale")
			else:
				SPEC.write_text(new_spec, encoding="utf-8", newline="\n")
				print(f"updated the table in {SPEC.relative_to(ROOT)}")
	for p in problems:
		print(p)
	if check or problems:
		sys.exit(1 if problems else 0)
	print(f"{len(rows)} gated recipe(s): wrote {written} unlock advancement(s)"
			+ (f", removed {removed} orphan(s)" if removed else ""))


if __name__ == "__main__":
	main()
