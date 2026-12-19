#!/usr/bin/env python3
"""Advancements for each mod from one compact source file: mods/<mod>/advancements.json.

Writes data/<ns>/advancement/<id>.json for each entry and the title and description lines into the mod's English lang
file (src/main/generated wins over src/main/resources when the mod uses datagen). Generated files carry no hand
edits: rerun after changing the source. --check exits 1 when a file is missing or stale (for CI).

Source format:
{
  "namespace": "bubbas_world_tweaks",
  "datapack": "datapacks/bubbas_extra_recipes",   # optional: the repo datapack that ships "in_datapack" ones
  "advancements": [
    {
      "id": "root",                      # path under data/<ns>/advancement/
      "title": "...", "description": "...",
      "icon": "minecraft:magma_block",   # bare names are minecraft:
      "parent": "root",                  # bare: this mod's id; "minecraft:nether/root" for vanilla tabs; omit for a tab root
      "background": "minecraft:block/basalt_side",   # tab roots only: a texture under textures/, no .png
      "frame": "task",                   # task | goal | challenge
      "xp": 50, "hidden": true,          # optional (also automatic: a Field Guide page's unlock and all under it)
      "event": "geyser_lift",            # shorthand: one criterion on this mod's <ns>:event trigger
      "criteria": {"name": {"trigger": "...", "conditions": {...}}},   # or full criteria
      "any": true,                       # criteria: any one is enough (default: all)
      "requires_mods": ["some_other_mod"],  # fabric:all_mods_loaded; never one of ours (B22: depends instead)
      "in_datapack": true,               # written to the source's "datapack" folder instead, with English fallbacks
      "display": false                   # criteria only: never shown, no toast, no lang lines (title, icon not needed)
    }
  ]
}

Usage: python3 tools/advancements.py [--check] [mod ...]
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FRAMES = {"task", "goal", "challenge"}
UNLOCKS = ROOT / "mods/bubbas_field_guide/src/main/resources/assets/bubbas_field_guide/field_guide/unlocks.json"


def page_unlocks():
	"""Every advancement id a Field Guide page opens on (owner, 2026-12-18: the book, not the advancement tree, reveals secrets)."""
	found = set()

	def walk(v):
		if isinstance(v, str) and ":" in v:
			found.add(v)
		elif isinstance(v, list):
			for x in v:
				walk(x)
		elif isinstance(v, dict):
			for x in v.values():
				walk(x)
	if UNLOCKS.is_file():
		walk(json.loads(UNLOCKS.read_text(encoding="utf-8"))["pages"])
	return found


def secrets(source, ns):
	"""Ids kept hidden until earned: a page's unlock (not a tab root) and every advancement under one."""
	unlocks = page_unlocks()
	parent = {a["id"]: a.get("parent") for a in source["advancements"]}
	seeds = {aid for aid, par in parent.items() if par and f"{ns}:{aid}" in unlocks}
	out = set()
	for aid in parent:
		node = aid
		while node is not None and ":" not in node:
			if node in seeds:
				out.add(aid)
				break
			node = parent.get(node)
	return out


def ident(value, ns="minecraft"):
	return value if ":" in value else f"{ns}:{value}"


def lang_file(mod, ns):
	gen = mod / f"src/main/generated/assets/{ns}/lang/en_us.json"
	return gen if gen.is_file() else mod / f"src/main/resources/assets/{ns}/lang/en_us.json"


def build(source, ns, ids):
	out, lang = {}, {}
	hidden = secrets(source, ns)
	for a in source["advancements"]:
		aid = a["id"]
		key = f"advancements.{ns}.{aid.replace('/', '.')}"
		frame = a.get("frame", "task")
		assert frame in FRAMES, f"{ns}:{aid}: frame {frame}"
		if "event" in a:
			criteria = {a["event"]: {"trigger": f"{ns}:event", "conditions": {"event": a["event"]}}}
		else:
			criteria = a["criteria"]
		names = sorted(criteria)
		pack = a.get("in_datapack", False)
		requirements = [names] if a.get("any") else [[n] for n in names]
		if a.get("display") is False:
			doc = {"parent": ident(a["parent"], ns)} if a.get("parent") else {}
			doc |= {"criteria": criteria, "requirements": requirements}
			out[(pack, f"data/{ns}/advancement/{aid}.json")] = json.dumps(doc, indent=2) + "\n"
			continue
		display = {
			"icon": {"id": ident(a["icon"])},
			"title": {"translate": f"{key}.title"} | ({"fallback": a["title"]} if pack else {}),
			"description": {"translate": f"{key}.description"} | ({"fallback": a["description"]} if pack else {}),
		}
		if frame != "task":
			display["frame"] = frame
		if a.get("hidden") or aid in hidden:
			display["hidden"] = True
		doc = {}
		if a.get("requires_mods"):
			doc["fabric:load_conditions"] = [{"condition": "fabric:all_mods_loaded", "values": a["requires_mods"]}]
		parent = a.get("parent")
		if parent:
			doc["parent"] = parent if ":" in parent else f"{ns}:{parent}"
			if ":" not in parent:
				assert parent in ids, f"{ns}:{aid}: unknown parent {parent}"
		else:
			display["background"] = a["background"]
			display["show_toast"] = False
			display["announce_to_chat"] = False
		doc["criteria"] = criteria
		doc["display"] = display
		doc["requirements"] = requirements
		if a.get("xp"):
			doc["rewards"] = {"experience": a["xp"]}
		out[(pack, f"data/{ns}/advancement/{aid}.json")] = json.dumps(doc, indent=2) + "\n"
		lang[f"{key}.title"] = a["title"]
		lang[f"{key}.description"] = a["description"]
	return out, lang


def run(mod, check):
	src = mod / "advancements.json"
	if not src.is_file():
		return []
	source = json.loads(src.read_text(encoding="utf-8"))
	ns = source["namespace"]
	ids = {a["id"] for a in source["advancements"]}
	files, lang = build(source, ns, ids)
	stale = []
	roots = {False: mod / "src/main/resources", True: ROOT / source["datapack"] if "datapack" in source else None}
	keep = {roots[pack] / p for pack, p in files}
	for root in filter(None, roots.values()):
		adv_dir = root / f"data/{ns}/advancement"
		for old in sorted(adv_dir.rglob("*.json")) if adv_dir.is_dir() else []:
			if old.relative_to(adv_dir).parts[0] != "recipes" and old not in keep:
				stale.append(old)
				if not check:
					old.unlink()
	for (pack, path), text in files.items():
		f = roots[pack] / path
		if not f.is_file() or f.read_text(encoding="utf-8") != text:
			stale.append(f)
			if not check:
				f.parent.mkdir(parents=True, exist_ok=True)
				f.write_text(text, encoding="utf-8")
	lf = lang_file(mod, ns)
	raw = lf.read_text(encoding="utf-8")
	current = json.loads(raw)
	indent = "\t" if raw.startswith("{\n\t") else 2
	prefix = f"advancements.{ns}."
	merged = {k: v for k, v in current.items() if not k.startswith(prefix)}
	merged.update(lang)
	merged = dict(sorted(merged.items())) if list(current) == sorted(current) else merged
	if merged != current or list(merged) != list(current):
		stale.append(lf)
		if not check:
			lf.write_text(json.dumps(merged, indent=indent, ensure_ascii=False) + "\n", encoding="utf-8")
	return stale


def main():
	args = sys.argv[1:]
	check = "--check" in args
	names = [a for a in args if not a.startswith("--")]
	mods = [ROOT / "mods" / n for n in names] or sorted(p for p in (ROOT / "mods").iterdir() if p.is_dir())
	stale = [s for m in mods for s in run(m, check)]
	for s in stale:
		print(("stale: " if check else "wrote: ") + str(s.relative_to(ROOT)))
	if check and stale:
		print("run: python3 tools/advancements.py")
		sys.exit(1)


if __name__ == "__main__":
	main()
