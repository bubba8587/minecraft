#!/usr/bin/env python3
# dte:A1,B22
"""Every published mod carries the same release metadata (specs/releasing.md):

    python3 tools/mod-metadata.py            list problems, exit 1 if any (CI, through tools/ci-checks.sh)

Checked for each mod in mods/ that is not `internal=true` in its gradle.properties:
  - fabric.mod.json has `contact` (homepage, sources, issues) and `custom.modmenu.parent` exactly as tools/new-mod.py
    writes them, so Mod Menu groups every mod under one "Bubba's Mods" entry;
  - an `icon`, if named, is a path under assets/<modid>/ (the file itself may still be missing: icons are person-made,
    B14, and land later);
  - MODRINTH.md (the project page body) and CHANGELOG.md with a `## <mod_version>` section (the version's notes) exist.
Standard library only.
"""
import importlib.util
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODS = os.path.join(ROOT, "mods")


def new_mod_constants():
	spec = importlib.util.spec_from_file_location("new_mod", os.path.join(ROOT, "tools", "new-mod.py"))
	mod = importlib.util.module_from_spec(spec)
	spec.loader.exec_module(mod)
	return mod.CONTACT, mod.MODMENU_PARENT


def props(mod):
	out = {}
	path = os.path.join(MODS, mod, "gradle.properties")
	if os.path.exists(path):
		for line in open(path, encoding="utf-8"):
			line = line.strip()
			if line and not line.startswith("#") and "=" in line:
				k, v = line.split("=", 1)
				out[k.strip()] = v.strip()
	return out


def main():
	contact, parent = new_mod_constants()
	problems = []
	for mod in sorted(os.listdir(MODS)):
		fmj_path = os.path.join(MODS, mod, "src", "main", "resources", "fabric.mod.json")
		p = props(mod)
		if not os.path.exists(fmj_path) or p.get("internal") == "true":
			continue
		fmj = json.load(open(fmj_path, encoding="utf-8"))
		where = f"mods/{mod}"
		if fmj.get("contact") != contact:
			problems.append(f"{where}/fabric.mod.json: contact should be {json.dumps(contact)}")
		if fmj.get("custom", {}).get("modmenu", {}).get("parent") != parent:
			problems.append(f"{where}/fabric.mod.json: custom.modmenu.parent should be the shared \"Bubba's Mods\" parent (tools/new-mod.py)")
		icon = fmj.get("icon")
		if icon is not None and icon != f"assets/{mod}/icon.png":
			problems.append(f"{where}/fabric.mod.json: icon should be assets/{mod}/icon.png")
		if not os.path.exists(os.path.join(MODS, mod, "MODRINTH.md")):
			problems.append(f"{where}: no MODRINTH.md (the Modrinth page body, specs/releasing.md)")
		changelog = os.path.join(MODS, mod, "CHANGELOG.md")
		ver = p.get("mod_version", "")
		if not os.path.exists(changelog):
			problems.append(f"{where}: no CHANGELOG.md")
		elif not re.search(rf"(?m)^## {re.escape(ver)}\b", open(changelog, encoding="utf-8").read()):
			problems.append(f"{where}/CHANGELOG.md: no '## {ver}' section for mod_version {ver}")
	for line in problems:
		print(line)
	if problems:
		sys.exit(1)
	print("mod metadata OK")


if __name__ == "__main__":
	main()
