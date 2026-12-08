# dte:A3
"""Approved poster strings, read from specs/copy-strings.md (the owner's exact wording)."""
import re
from functools import lru_cache
from pathlib import Path

SPEC = Path(__file__).resolve().parents[2] / "specs/copy-strings.md"
NOTE = re.compile(r"\s*\[(Requires [^\]]+)\]\s*")


@lru_cache(maxsize=None)
def _allowed():
	"""{mod section: [string, ...]} from each section's "Allowed" bullets."""
	out, mod, sub = {}, None, None
	for line in SPEC.read_text(encoding="utf-8").splitlines():
		if line.startswith("## "):
			mod, sub = line[3:].strip(), None
		elif line.startswith("### "):
			sub = line[4:].strip()
		elif mod and sub == "Allowed" and line.startswith("- "):
			out.setdefault(mod, []).append(line[2:].strip())
	return out


def line(mod, key):
	"""The one allowed string of that mod containing key, split into (text, requirement note or None)."""
	hits = [s for s in _allowed()[mod] if key in s]
	if len(hits) != 1:
		raise SystemExit(f"copy: {len(hits)} allowed strings in '{mod}' match '{key}'")
	s = hits[0]
	m = NOTE.search(s)
	if not m:
		return s, None
	return (s[:m.start()] + " " + s[m.end():]).strip(), "[" + m.group(1) + "]"


def check(make=Path(__file__).with_name("make.py")):
	"""Every poster card's copy key in make.py still finds exactly one allowed string: (failures, keys seen)."""
	import ast
	tree = ast.parse(make.read_text(encoding="utf-8"))
	consts = {n.targets[0].id: n.value.value for n in tree.body
		if isinstance(n, ast.Assign) and isinstance(n.targets[0], ast.Name) and isinstance(n.value, ast.Constant)}
	where = {"cards": (4, 5), "layout_cards": (1, 2)}
	bad, seen = [], 0
	for call in ast.walk(tree):
		if not (isinstance(call, ast.Call) and isinstance(call.func, ast.Name) and call.func.id in where):
			continue
		mi, ri = where[call.func.id]
		if len(call.args) <= ri:
			continue
		m, rows = call.args[mi], call.args[ri]
		if isinstance(rows, ast.Name):
			continue
		mod = m.value if isinstance(m, ast.Constant) else consts.get(getattr(m, "id", None))
		if not isinstance(mod, str) or not isinstance(rows, ast.List):
			bad.append(f"make.py:{call.lineno}: can't read the mod or rows of {call.func.id}()")
			continue
		for row in rows.elts:
			if isinstance(row, ast.Tuple) and isinstance(row.elts[0], ast.Constant):
				key = row.elts[0].value
				seen += 1
				hits = [s for s in _allowed().get(mod, []) if key in s]
				if len(hits) != 1:
					bad.append(f"make.py:{row.lineno}: {len(hits)} allowed strings in '{mod}' match '{key}'")
	return bad, seen


if __name__ == "__main__":
	import sys
	failures, n = check()
	for f in failures:
		print(f)
	print(f"poster copy: {n} card keys, {len(failures)} not found in specs/copy-strings.md")
	sys.exit(1 if failures else 0)
