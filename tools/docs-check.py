#!/usr/bin/env python3
# dte:A2
"""Docs pointer check: dead links, the docs index, and size budgets.

    python3 tools/docs-check.py            check everything, exit 1 on an error
    python3 tools/docs-check.py --sizes    also list every doc over its size budget

Errors (exit 1):
  - a path to a .md file (backticked or a markdown link) that doesn't exist, in any live doc, code
    file, tool or build script;
  - a `#anchor` on such a path that matches no heading in the target;
  - a live doc under docs/ or specs/ that docs/README.md doesn't name (the index lists every doc);
  - CLAUDE.md over its line budget (it is a pointer map, not a manual);
  - README.md or the docs index naming another Minecraft version than gradle.properties, or README.md
    missing a project section for a bubbas_* mod;
  - a code comment in main or client sources (mods/*/src/main, mods/*/src/client, gradle/shared-main) that
    isn't a label (DTE B38): a date in it (history belongs to git), or a comment block over
    COMMENT_MAX_WORDS words (WHY goes in a leaf, HOW in the spec). License headers are skipped;
  - British spellings in player-facing text (lang/en_us.json, advancements.json, player-docs/**/*.md,
    and handwritten Note(...) strings in tools/posters/tunic_*.py).
Warnings: docs over the size budget (split them into a folder: specs/<topic>/README.md plus one file
per part), and stale docs/reports/ files (a report is merged, then deleted).
Rules: docs/README.md, "Keeping docs healthy".
"""
import ast
import glob
import os
import re
import sys
import time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SKIP_DIRS = {".git", "build", ".gradle", "run", "node_modules", "vendor", "player-docs", "testworlds", "previews", "patches", "worktrees"}
SCAN_EXT = (".md", ".java", ".py", ".gradle", ".json", ".yml", ".yaml", ".ps1", ".sh", ".mcfunction", ".properties")
CLAUDE_MD_MAX_LINES = 120
DOC_MAX_BYTES = 40_000
REPORT_MAX_DAYS = 3
COMMENT_MAX_WORDS = 40
COMMENT_DATE_RE = re.compile(r"\b20\d\d-\d\d(-\d\d)?\b")
COMMENT_MARK_RE = re.compile(r"^\s*(/\*\*?|\*/|\*|//)")

PATH_RE = re.compile(r"(?<![\w/.-])((?:\.\./|\./)?(?:[\w.-]+/)*[\w.-]+\.md)(#[\w-]+)?")
LINK_RE = re.compile(r"\]\(([^)\s]+?\.md)(#[^)\s]*)?\)")
HEADING_RE = re.compile(r"^#{1,6}\s+(.*?)\s*#*\s*$")


def slug(text):
	text = re.sub(r"`|\*|_(?=\W)|(?<=\W)_", "", text.strip().lower())
	text = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", text)
	text = re.sub(r"[^\w\- ]", "", text)
	return text.replace(" ", "-")


_anchor_cache = {}


def anchors(path):
	if path not in _anchor_cache:
		found = set()
		counts = {}
		in_code = False
		with open(path, encoding="utf-8", errors="replace") as f:
			for line in f:
				if line.lstrip().startswith("```"):
					in_code = not in_code
					continue
				m = None if in_code else HEADING_RE.match(line)
				if m:
					s = slug(m.group(1))
					n = counts.get(s, 0)
					found.add(s if n == 0 else f"{s}-{n}")
					counts[s] = n + 1
		_anchor_cache[path] = found
	return _anchor_cache[path]


def walk():
	for dirpath, dirnames, filenames in os.walk(ROOT):
		rel = os.path.relpath(dirpath, ROOT)
		dirnames[:] = [d for d in dirnames if d not in SKIP_DIRS and not (rel == "." and d.startswith("."))
				or (rel == "." and d in (".github", ".claude"))]
		for name in filenames:
			if name.endswith(SCAN_EXT):
				yield os.path.join(dirpath, name)


def resolve(src, ref):
	"""A referenced .md path, tried from the referring file's folder, then the repo root."""
	for base in (os.path.dirname(src), ROOT):
		p = os.path.normpath(os.path.join(base, ref))
		if os.path.isfile(p):
			return p
	return None


def label_sources():
	roots = [os.path.join(ROOT, "gradle", "shared-main", "java")]
	mods = os.path.join(ROOT, "mods")
	for mod in sorted(os.listdir(mods)) if os.path.isdir(mods) else []:
		roots += [os.path.join(mods, mod, "src", "main"), os.path.join(mods, mod, "src", "client")]
	for root in roots:
		for dirpath, _, files in os.walk(root):
			for f in sorted(files):
				if f.endswith(".java"):
					yield os.path.join(dirpath, f)


def comment_blocks(lines):
	"""(first line index, lines) of every comment block: a /* */ block, or a run of whole-line // comments."""
	i = 0
	while i < len(lines):
		s = lines[i].strip()
		j = i
		if s.startswith("/*"):
			while "*/" not in lines[j] and j + 1 < len(lines):
				j += 1
		elif s.startswith("//"):
			while j + 1 < len(lines) and lines[j + 1].strip().startswith("//"):
				j += 1
		else:
			i += 1
			continue
		yield i, lines[i:j + 1]
		i = j + 1


def comment_errors():
	"""Comments are labels (DTE B38): no dates, no essays."""
	errors = []
	for path in label_sources():
		rel = os.path.relpath(path, ROOT).replace(os.sep, "/")
		lines = open(path, encoding="utf-8").read().split("\n")
		for i, block in comment_blocks(lines):
			text = " ".join(COMMENT_MARK_RE.sub("", l).replace("*/", "").strip() for l in block)
			if "Copyright" in text or "SPDX" in text:
				continue
			words = len(text.split())
			if COMMENT_DATE_RE.search(text):
				errors.append(f"{rel}:{i + 1}: a dated comment: comments are labels, history goes to git (DTE B38)")
			elif words > COMMENT_MAX_WORDS:
				errors.append(f"{rel}:{i + 1}: a {words}-word comment, over {COMMENT_MAX_WORDS}: say WHAT in a few words, move WHY and HOW to the spec (DTE B38)")
	return errors


def drift_errors():
	"""README.md and the docs index name the Minecraft version gradle.properties targets; README.md links every bubbas_* mod."""
	errors = []
	props = open(os.path.join(ROOT, "gradle.properties"), encoding="utf-8").read()
	m = re.search(r"^minecraft_version=(\d+\.\d+)", props, re.M)
	if not m:
		return errors
	version = m.group(1)
	for rel, pattern in (("README.md", r"\*\*Minecraft (\d+\.\d+)"), ("docs/README.md", r"Knowledge: Minecraft (\d+\.\d+)"), ("CLAUDE.md", r"Knowledge\*\* \(`docs/knowledge/README.md`\): Minecraft (\d+\.\d+)")):
		text = open(os.path.join(ROOT, rel), encoding="utf-8").read()
		for found in re.findall(pattern, text):
			if found != version:
				errors.append(f"{rel}: says Minecraft {found}, gradle.properties targets {version}")
	readme = open(os.path.join(ROOT, "README.md"), encoding="utf-8").read()
	for mod in sorted(os.listdir(os.path.join(ROOT, "mods"))):
		if mod.startswith("bubbas_") and f"(mods/{mod})" not in readme:
			errors.append(f"README.md: no project section linking mods/{mod}")
	return errors


BRITISH_SPELLING_RE = re.compile(
	r"\b(armour\w*|colour\w*|behaviour\w*|neighbour\w*|centre\w*|centred|chisell\w*|artefact\w*|"
	r"defence\w*|offence\w*|travell\w*|cancell\w*|realis\w*|recognis\w*|organis\w*|grey\w*|"
	r"harbour\w*|honour\w*|favour\w*|humour\w*|labour\w*|rumour\w*|sceptre\w*|flavour\w*|"
	r"odour\w*|vapour\w*|vigour\w*|mould\w*|jewell\w*|marvell\w*|labell\w*|skilful|fulfil|"
	r"woollen|plough\w*|ageing|calibre|metre\w*|theatre\w*|fibre\w*|lustre\w*|manoeuvre\w*|"
	r"chequer\w*|levelled|levelling|signall\w*|fuell\w*|smoulder\w*|draught\w*|cosy|"
	r"shovell\w*|modelling|modelled|focuss\w*|speciality|specialities|tunnelled|tunnelling|"
	r"channelled|channelling|quarrell\w*)\b",
	re.I,
)


def spelling_errors():
	"""American English in player-facing files (lang/en_us.json, advancements.json, player-docs, Field Guide Note strings)."""
	errors = []
	for pattern in (
		os.path.join(ROOT, "mods", "*", "src", "*", "resources", "assets", "*", "lang", "en_us.json"),
		os.path.join(ROOT, "mods", "*", "advancements.json"),
		os.path.join(ROOT, "player-docs", "**", "*.md"),
	):
		for path in sorted(glob.glob(pattern, recursive=True)):
			rel = os.path.relpath(path, ROOT).replace(os.sep, "/")
			for lineno, line in enumerate(open(path, encoding="utf-8"), 1):
				for m in BRITISH_SPELLING_RE.finditer(line):
					errors.append(f"{rel}:{lineno}: British spelling '{m.group(0)}' (use American English)")
	for path in sorted(glob.glob(os.path.join(ROOT, "tools", "posters", "tunic_*.py"))):
		rel = os.path.relpath(path, ROOT).replace(os.sep, "/")
		tree = ast.parse(open(path, encoding="utf-8").read(), filename=rel)
		for node in ast.walk(tree):
			if not isinstance(node, ast.Call):
				continue
			fn = node.func
			is_note = (isinstance(fn, ast.Name) and fn.id == "Note") or (isinstance(fn, ast.Attribute) and fn.attr == "Note")
			if is_note and node.args and isinstance(node.args[0], ast.Constant) and isinstance(node.args[0].value, str):
				for m in BRITISH_SPELLING_RE.finditer(node.args[0].value):
					errors.append(f"{rel}:{node.lineno}: British spelling '{m.group(0)}' in Note(...) (use American English)")
	return errors


def main():
	show_sizes = "--sizes" in sys.argv
	errors, warnings = [], []

	for src in walk():
		rel_src = os.path.relpath(src, ROOT).replace(os.sep, "/")
		try:
			text = open(src, encoding="utf-8").read()
		except UnicodeDecodeError:
			continue
		refs = set()
		for m in LINK_RE.finditer(text):
			if "://" not in m.group(1):
				refs.add((m.group(1), (m.group(2) or "")[1:]))
		for m in PATH_RE.finditer(text):
			ref = m.group(1)
			if "/" not in ref and not src.endswith(".md"):
				continue
			nl = text.find("\n", m.end())
			line = text[text.rfind("\n", 0, m.start()) + 1:(len(text) if nl == -1 else nl)]
			if "src:" in line or "://" in line or "github.com" in line:
				continue
			refs.add((ref, (m.group(2) or "")[1:]))
		for ref, anchor in sorted(refs):
			if "<" in ref or "*" in ref or ref.startswith(("http", "mods/<", "specs/<")):
				continue
			target = resolve(src, ref)
			if target is None:
				# bare names like `README.md` in prose, or names inside other repos, only count when they look like ours
				parent = os.path.dirname(ref)
				ours = any(os.path.isdir(os.path.normpath(os.path.join(b, parent))) for b in (os.path.dirname(src), ROOT))
				if "/" in ref and ours and ref.split("/")[0] in ("specs", "docs", "tools", "decisions", ".claude", "mods", "datapacks", "resourcepacks", "..", "."):
					errors.append(f"{rel_src}: dead link {ref}")
				elif "/" not in ref and src.endswith(".md") and os.path.dirname(src) != ROOT and ref[0].islower():
					sib = os.path.join(os.path.dirname(src), ref)
					if not os.path.exists(sib) and not os.path.exists(os.path.join(ROOT, ref)):
						errors.append(f"{rel_src}: dead link {ref}")
				continue
			if anchor and anchor not in anchors(target):
				errors.append(f"{rel_src}: no heading #{anchor} in {os.path.relpath(target, ROOT).replace(os.sep, '/')}")

	index_path = os.path.join(ROOT, "docs", "README.md")
	index = open(index_path, encoding="utf-8").read() if os.path.exists(index_path) else ""
	for top in ("docs", "specs"):
		for dirpath, dirnames, filenames in os.walk(os.path.join(ROOT, top)):
			dirnames[:] = [d for d in dirnames if d not in SKIP_DIRS]
			for name in filenames:
				if not name.endswith(".md"):
					continue
				p = os.path.join(dirpath, name)
				rel = os.path.relpath(p, ROOT).replace(os.sep, "/")
				in_index = rel in index or os.path.relpath(p, os.path.join(ROOT, "docs")).replace(os.sep, "/") in index
				folder_listed = False
				folder = os.path.relpath(dirpath, ROOT).replace(os.sep, "/")
				while folder not in (".", "docs", "specs", ""):
					if folder + "/" in index or os.path.relpath(os.path.join(ROOT, folder), os.path.join(ROOT, "docs")).replace(os.sep, "/") + "/" in index:
						folder_listed = True
						break
					folder = os.path.dirname(folder)
				if p != index_path and not in_index and not folder_listed:
					errors.append(f"docs/README.md doesn't list {rel}")
				size = os.path.getsize(p)
				if size > DOC_MAX_BYTES and name != "glossary.md":
					warnings.append(f"{rel}: {size // 1000} KB, over the {DOC_MAX_BYTES // 1000} KB budget: split it into a folder")
				if "/reports/" in rel and time.time() - os.path.getmtime(p) > REPORT_MAX_DAYS * 86400:
					warnings.append(f"{rel}: a docs report older than {REPORT_MAX_DAYS} days: merge it and delete it")

	claude = os.path.join(ROOT, "CLAUDE.md")
	n = sum(1 for _ in open(claude, encoding="utf-8"))
	if n > CLAUDE_MD_MAX_LINES:
		errors.append(f"CLAUDE.md: {n} lines, over its {CLAUDE_MD_MAX_LINES}-line budget: move detail to the doc it points at")

	errors += comment_errors()
	errors += drift_errors()
	errors += spelling_errors()

	errors = [e + " (a leaf: fix the wording and log it, vendor/dte/SPEC.md R6)" if e.startswith("decisions/") else e for e in errors]
	try:
		for e in errors:
			print("ERROR", e)
		if show_sizes:
			for w in warnings:
				print("warn ", w)
		elif warnings:
			print(f"({len(warnings)} size/staleness warnings; --sizes lists them)")
		print("OK" if not errors else f"{len(errors)} error(s)")
	except BrokenPipeError:
		pass
	return 1 if errors else 0


if __name__ == "__main__":
	sys.exit(main())
