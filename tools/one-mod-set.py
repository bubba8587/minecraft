#!/usr/bin/env python3
# dte:B22
"""Our mods are one set (B22 oneModSet; specs/build.md "Our mods as dependencies"): a mod that uses another of ours
declares it in fabric.mod.json `depends`, and nothing treats one of our mods as optional.

    python3 tools/one-mod-set.py            list problems, exit 1 if any (CI, through tools/ci-checks.sh)

Refused:
  - a bubbas_* mod under `suggests` or `recommends` in fabric.mod.json;
  - isModLoaded("bubbas_...") in any code (main, client, game tests);
  - a fabric:load_conditions naming one of our mods, in resources or generated data, or in advancements.json requires_mods;
  - a mod's main or client code or data naming another of our mods' ids that its `depends` doesn't list;
  - a mod's game tests naming one of our mods that isn't on its test game (its `depends`, and theirs in turn);
  - a loop in the build.gradle compile edges (compileOnly/implementation/api project(':...')).
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODS = os.path.join(ROOT, "mods")
OPTIONAL_KEYS = ("suggests", "recommends")
IS_LOADED = re.compile(r'(?:isModLoaded|allModsLoaded|anyModLoaded)\(\s*"(bubbas_[a-z0-9_]+)"')
TEXT = (".java", ".json", ".mcfunction", ".gradle")
COMPILE_EDGE = re.compile(r"^\s*(?:compileOnly|implementation|api)\s*\(?\s*project\(\s*['\"]:([a-z0-9_]+)['\"]", re.M)


def fabric_json(mod):
	path = os.path.join(MODS, mod, "src", "main", "resources", "fabric.mod.json")
	if not os.path.exists(path):
		return None
	return json.load(open(path, encoding="utf-8"))


def files(mod, parts):
	for part in parts:
		base = os.path.join(MODS, mod, "src", part)
		for dirpath, _, names in os.walk(base):
			if "lang" in dirpath.split(os.sep):
				continue
			for name in names:
				if name.endswith(TEXT) and name != "fabric.mod.json":
					yield os.path.join(dirpath, name)


def load_conditions(node):
	if isinstance(node, dict):
		for k, v in node.items():
			if k == "fabric:load_conditions":
				yield v
			else:
				yield from load_conditions(v)
	elif isinstance(node, list):
		for v in node:
			yield from load_conditions(v)


def compile_loops():
	edges = {}
	for mod in sorted(os.listdir(MODS)):
		path = os.path.join(MODS, mod, "build.gradle")
		if os.path.exists(path):
			edges[mod] = COMPILE_EDGE.findall(open(path, encoding="utf-8").read())
	loops, state = [], {}

	def visit(mod, stack):
		state[mod] = "open"
		for dep in edges.get(mod, ()):
			if state.get(dep) == "open":
				loops.append(stack[stack.index(dep):] + [dep])
			elif dep not in state:
				visit(dep, stack + [dep])
		state[mod] = "done"

	for mod in edges:
		if mod not in state:
			visit(mod, [mod])
	return [f"build.gradle compile loop: {' -> '.join(loop)}: reach one of them by id in the registries instead (specs/build.md \"Our mods as dependencies\")" for loop in loops]


def main():
	ours = {}
	for mod in sorted(os.listdir(MODS)):
		data = fabric_json(mod)
		props = os.path.join(MODS, mod, "gradle.properties")
		mod_id = re.search(r"^mod_id=(\S+)", open(props).read(), re.M) if os.path.exists(props) else None
		if data and mod_id and mod_id.group(1).startswith("bubbas_"):
			ours[mod_id.group(1)] = (mod, data)
	ids = set(ours)
	problems = compile_loops()
	mention = re.compile(r"\b(" + "|".join(sorted(ids, key=len, reverse=True)) + r")\b")

	def depends(mod_id):
		return {d for d in (ours[mod_id][1].get("depends") or {}) if d in ids}

	def closure(mod_id):
		seen, todo = set(), [mod_id]
		while todo:
			for d in depends(todo.pop()):
				if d not in seen:
					seen.add(d)
					todo.append(d)
		return seen | {mod_id}

	for mod_id, (mod, data) in sorted(ours.items()):
		for key in OPTIONAL_KEYS:
			for d in data.get(key) or {}:
				if d in ids:
					problems.append(f"mods/{mod}/src/main/resources/fabric.mod.json: {d} under \"{key}\": our mods require each other (move it to depends)")
		adv = os.path.join(MODS, mod, "advancements.json")
		if os.path.exists(adv):
			for m in re.finditer(r'"requires_mods"\s*:\s*\[([^\]]*)\]', open(adv, encoding="utf-8").read()):
				for other in sorted(set(mention.findall(m.group(1)))):
					problems.append(f"mods/{mod}/advancements.json: requires_mods {other} (a load condition): our mods are one set; declare it in depends instead")
		direct, test_game = depends(mod_id) | {mod_id}, closure(mod_id)
		for parts, allowed, what in ((("main", "client"), direct, "depends"), (("gametest", "test"), test_game, "test game (its depends, and theirs)")):
			for path in files(mod, parts):
				rel = os.path.relpath(path, ROOT).replace(os.sep, "/")
				text = open(path, encoding="utf-8", errors="replace").read()
				for m in IS_LOADED.finditer(text):
					problems.append(f"{rel}: isModLoaded(\"{m.group(1)}\"): our mods are one set; declare it in depends instead of a guard")
				if "fabric:load_conditions" in text and path.endswith(".json"):
					for cond in load_conditions(json.loads(text)):
						for other in sorted(set(mention.findall(json.dumps(cond)))):
							problems.append(f"{rel}: a load condition on {other}: our mods are one set; declare it in depends instead")
				for other in sorted(set(mention.findall(text)) - allowed):
					problems.append(f"{rel}: names {other}, which isn't in {mod_id}'s {what}")
	for p in problems:
		print(p)
	if problems:
		print(f"{len(problems)} problem(s): see specs/build.md \"Our mods as dependencies\" (B22 oneModSet)")
		return 1
	print(f"one-mod-set: {len(ours)} mods, every cross-mod use declared in depends, no optional guards")
	return 0


if __name__ == "__main__":
	sys.exit(main())
