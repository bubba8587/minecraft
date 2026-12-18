#!/usr/bin/env python3
# dte:B16
"""Check that texture generators reproduce the files they own (specs/textures.md, "Generators match the art").

Runs each generator in GENERATORS in this process with every write into the repo caught in memory (PIL saves,
Path.write_text / write_bytes, open() for writing), then compares what it would write with the committed file:
images pixel for pixel (RGBA), everything else byte for byte. Nothing on disk changes. Fails on any difference, and
on a generator that draws with an unseeded roll (hash() of a string, the module-level random functions, numpy's
default_rng() with no seed), which can never reproduce its files.

  python3 tools/texgen-check.py            # the GENERATORS list (CI quick checks)
  python3 tools/texgen-check.py --slow     # also SLOW (the Beginning's sky, ~13 s)
  python3 tools/texgen-check.py --survey   # every texture script in the repo, to find ones that could join the list
"""
import argparse
import builtins
import contextlib
import io
import os
import re
import runpy
import sys
import time
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
TA = "mods/bubbas_totems_artifacts/tools-local"


def _statue_skips(g):
	"""The undying statue is drawn from outside art: its 16x front from the vanilla jar (without it the generator draws a
	fallback), its 32x from Faithful 32x's live branch, which can change under us."""
	base = "mods/bubbas_totems_artifacts/src/main/resources/"
	skip = {f"{base}resourcepacks/bubbas_totems_artifacts_32x/assets/bubbas_totems_artifacts/textures/block/totem_statue_undying.png"}
	if g["_load_vanilla_undying"](None) is None:
		skip.add(f"{base}assets/bubbas_totems_artifacts/textures/block/totem_statue_undying.png")
	return skip


# (script, argv, skips(globals) -> repo paths not checked this run)
# Only generators that draw from nothing outside the repo (no Faithful 32x, no build/mcsrc), so CI can run them.
GENERATORS = [
	(f"{TA}/make_statue_textures.py", ["--textures"], _statue_skips),
	("tools/totems-textures.py", [], None),
	(f"{TA}/make_relic_textures.py", [], None),
	(f"{TA}/make_talisman_textures.py", [], None),
	(f"{TA}/make_beginning_textures.py", [], None),
	(f"{TA}/make_chisel_textures.py", [], None),
	("tools/warding-textures.py", [], None),
	("tools/gem-textures.py", [], None),
	("tools/tether-golem-textures.py", [], None),
	("mods/bubbas_extra_recipes/tools-local/make_quartz_shard.py", [], None),
	("mods/bubbas_reworked_mobs/tools-local/make_spun_web_texture.py", [], None),
]
SLOW = [
	(f"{TA}/make_beginning_sky.py", [], None),
]

UNSEEDED = re.compile(r"(?<![.\w])hash\(|(?<![\w.])random\.(random|choice|choices|randint|randrange|shuffle|uniform|sample)\("
	r"|default_rng\(\s*\)")


class _Caught:
	def __init__(self):
		self.files = {}  # repo-relative path -> bytes or Image

	def owns(self, p):
		try:
			rel = Path(os.path.abspath(p)).relative_to(ROOT)
		except (TypeError, ValueError):
			return None
		return None if rel.parts[:1] in (("build",), (".git",)) else rel.as_posix()


@contextlib.contextmanager
def _catch_writes(caught):
	img_save, write_text, write_bytes, real_open = Image.Image.save, Path.write_text, Path.write_bytes, builtins.open

	def save(self, fp, format=None, **params):
		rel = caught.owns(fp) if isinstance(fp, (str, os.PathLike)) else None
		if rel is None:
			return img_save(self, fp, format, **params)
		caught.files[rel] = self.copy()

	def wtext(self, data, encoding=None, errors=None, newline=None):
		rel = caught.owns(self)
		if rel is None:
			return write_text(self, data, encoding, errors, newline)
		caught.files[rel] = data.encode(encoding or "utf-8", errors or "strict")
		return len(data)

	def wbytes(self, data):
		rel = caught.owns(self)
		if rel is None:
			return write_bytes(self, data)
		caught.files[rel] = bytes(data)
		return len(data)

	def opener(file, mode="r", *a, **kw):
		rel = caught.owns(file) if isinstance(file, (str, os.PathLike)) and any(c in mode for c in "wax+") else None
		if rel is None:
			return real_open(file, mode, *a, **kw)
		enc = kw.get("encoding") or (a[1] if len(a) > 1 else None) or "utf-8"

		class Rec(io.BytesIO if "b" in mode else io.StringIO):
			def close(self):
				v = self.getvalue()
				caught.files[rel] = v if isinstance(v, bytes) else v.encode(enc)
				super().close()
		return Rec()

	Image.Image.save, Path.write_text, Path.write_bytes, builtins.open = save, wtext, wbytes, opener
	try:
		yield
	finally:
		Image.Image.save, Path.write_text, Path.write_bytes, builtins.open = img_save, write_text, write_bytes, real_open


def _rgba(data):
	im = data if isinstance(data, Image.Image) else Image.open(io.BytesIO(data))
	return im.convert("RGBA")


def _diff(rel, made):
	"""A problem line, or None when the committed file matches."""
	p = ROOT / rel
	if not p.is_file():
		return f"{rel}: the generator writes it but it is not committed"
	if rel.endswith(".png"):
		a, b = _rgba(made), Image.open(p).convert("RGBA")
		if a.size != b.size:
			return f"{rel}: generator draws {a.size[0]}x{a.size[1]}, committed is {b.size[0]}x{b.size[1]}"
		if a.tobytes() == b.tobytes():
			return None
		pa, pb = a.load(), b.load()
		pts = [(x, y) for y in range(a.height) for x in range(a.width) if pa[x, y] != pb[x, y]]
		xs, ys = [q[0] for q in pts], [q[1] for q in pts]
		return f"{rel}: {len(pts)} pixels differ, in x {min(xs)}..{max(xs)}, y {min(ys)}..{max(ys)}"
	if isinstance(made, Image.Image):
		return f"{rel}: generator saves an image to a non-PNG path"
	return None if made == p.read_bytes() else f"{rel}: differs from the generator's output"


def check(script, argv, skips):
	"""(problems, files checked, seconds) for one generator."""
	src = (ROOT / script).read_text(encoding="utf-8")
	problems = [f"{script}:{n}: unseeded roll, the art can't be reproduced: seed it (random.Random(seed), "
		f"zlib.crc32 of a name, default_rng(seed))" for n, line in enumerate(src.splitlines(), 1)
		if UNSEEDED.search(line.split("#", 1)[0])]
	caught, t0, old_argv, old_path = _Caught(), time.time(), sys.argv, list(sys.path)
	sys.argv = [str(ROOT / script), *argv]
	sys.path.insert(0, str((ROOT / script).parent))
	try:
		with _catch_writes(caught), contextlib.redirect_stdout(io.StringIO()):
			g = runpy.run_path(str(ROOT / script), run_name="__main__")
	except SystemExit as e:
		if e.code:
			problems.append(f"{script}: exited with {e.code}")
		g = {}
	except Exception as e:  # noqa: BLE001
		return problems + [f"{script}: crashed: {type(e).__name__}: {e}"], 0, time.time() - t0
	finally:
		sys.argv, sys.path[:] = old_argv, old_path
	skip = skips(g) if skips and g else set()
	for rel, made in sorted(caught.files.items()):
		if rel not in skip and (d := _diff(rel, made)):
			problems.append(d)
	return problems, len(caught.files) - len(skip & caught.files.keys()), time.time() - t0


def survey():
	scripts = sorted({p.relative_to(ROOT).as_posix() for p in [*ROOT.glob("tools/*.py"), *ROOT.glob("mods/*/tools-local/*.py")]
		if re.search(r"\.save\(|write_png", p.read_text(encoding="utf-8"))} - {"tools/art-sheet.py", "tools/texgen-check.py"})
	listed = {s for s, _, _ in GENERATORS + SLOW}
	for s in scripts:
		problems, n, secs = check(s, [], None)
		print(f"{'listed ' if s in listed else '       '}{'OK  ' if not problems else 'DIFF'} {secs:5.1f}s {n:3d} files  {s}")
		for line in problems[:3]:
			print("      ", line)


def main():
	os.environ["FAITHFUL32_OFFLINE"] = "1"
	ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
	ap.add_argument("--slow", action="store_true", help="also check the slow generators")
	ap.add_argument("--survey", action="store_true", help="try every texture script in the repo")
	args = ap.parse_args()
	if args.survey:
		return survey()
	bad, total = [], 0
	for script, argv, skips in GENERATORS + (SLOW if args.slow else []):
		problems, n, _ = check(script, argv, skips)
		bad += problems
		total += n
	for line in bad:
		print(line)
	if bad:
		print(f"FAIL: {len(bad)} problems. A generator and its committed files disagree: rerun the generator if it is "
			"right, or fix it until it draws the committed art (a hand-edited file leaves the generator: specs/textures.md)")
		sys.exit(1)
	print(f"texgen-check: {len(GENERATORS) + (len(SLOW) if args.slow else 0)} generators reproduce their {total} files")


if __name__ == "__main__":
	main()
