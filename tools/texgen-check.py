#!/usr/bin/env python3
# dte:B16
"""Check that texture generators reproduce the files they own (specs/textures.md, "Generators match the art").

Runs each generator in GENERATORS in this process with every write into the repo caught in memory (PIL saves,
Path.write_text / write_bytes, open() for writing), then compares what it would write with the committed file:
images pixel for pixel (RGBA), everything else byte for byte. Nothing on disk changes. Fails on any difference, and
on a generator that draws with an unseeded roll (hash() of a string, the module-level random functions, numpy's
default_rng() with no seed), which can never reproduce its files.

Generators may draw from outside the repo: Faithful 32x at tools/faithful32.py's pinned commit (from its cache; never
fetched unless --fetch) and vanilla's client jar (tools/vanilla_jar.py). A generator whose outside source isn't on
this machine (CI has the jar from its Gradle cache but no Faithful cache) is reported as skipped, not failed.

  python3 tools/texgen-check.py            # the GENERATORS list (CI quick checks)
  python3 tools/texgen-check.py --slow     # also SLOW (the Beginning's sky ~2 min, needs OpenEXR and downloads its NASA source once, biome creepers ~1 s)
  python3 tools/texgen-check.py --fetch    # fetch missing Faithful 32x files at the pin first (a fresh checkout)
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

import faithful32
import vanilla_jar

ROOT = Path(__file__).resolve().parent.parent
TA = "mods/bubbas_totems_artifacts/tools-local"
WT = "mods/bubbas_world_tweaks/tools-local"


def _statue_skips(g):
	"""The undying statue is drawn from outside art: its 16x front from the vanilla jar, its 32x from Faithful 32x. Without
	them the generator draws fallbacks; its other statues are still checked."""
	base = "mods/bubbas_totems_artifacts/src/main/resources/"
	skip = set()
	if "item/totem_of_undying.png" in faithful32.UNKNOWN:
		pack = f"{base}resourcepacks/bubbas_totems_artifacts_32x/assets/bubbas_totems_artifacts/"
		skip |= {f"{pack}textures/block/totem_statue_undying.png", f"{pack}models/block/totem_statue_undying.json"}
	if g["_load_vanilla_undying"](None) is None:
		skip.add(f"{base}assets/bubbas_totems_artifacts/textures/block/totem_statue_undying.png")
	return skip


# (script, argv, skips(globals) -> repo paths not checked this run)
# Outside sources: Faithful 32x at the pin and the vanilla jar only (never build/mcsrc, which CI lacks).
GENERATORS = [
	(f"{TA}/make_statue_textures.py", ["--textures"], _statue_skips),
	("tools/totems-textures.py", [], None),
	(f"{TA}/make_relic_textures.py", [], None),
	(f"{TA}/make_talisman_textures.py", [], None),
	(f"{TA}/make_beginning_textures.py", [], None),
	(f"{TA}/make_chisel_textures.py", [], None),
	(f"{TA}/make_echo_sword_textures.py", [], None),
	(f"{TA}/make_echo_upgrade_textures.py", [], None),
	(f"{TA}/make_echo_armor_textures.py", [], None),
	("tools/warding-textures.py", [], None),
	("tools/gem-textures.py", [], None),
	("tools/tether-golem-textures.py", [], None),
	("mods/bubbas_extra_recipes/tools-local/make_quartz_shard.py", [], None),
	("mods/bubbas_reworked_mobs/tools-local/make_spun_web_texture.py", [], None),
	("mods/bubbas_reworked_mining/tools-local/make_quartz_textures.py", [], None),
	("mods/bubbas_wanderings/tools-local/make_wanderite_textures.py", [], None),
	(f"{WT}/make_lava_bubble_textures.py", [], None),
	(f"{WT}/make_soulfire_lava_textures.py", [], None),
	(f"{WT}/make_lava_fish_textures.py", [], None),
]
SLOW = [
	(f"{TA}/make_beginning_sky.py", [], None),
	("tools/creeper-biome-textures.py", [], None),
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
	"""(problems, files checked, skip note or None, seconds) for one generator."""
	src = (ROOT / script).read_text(encoding="utf-8")
	problems = [f"{script}:{n}: unseeded roll, the art can't be reproduced: seed it (random.Random(seed), "
		f"zlib.crc32 of a name, default_rng(seed))" for n, line in enumerate(src.splitlines(), 1)
		if UNSEEDED.search(line.split("#", 1)[0])]
	caught, t0, old_argv, old_path = _Caught(), time.time(), sys.argv, list(sys.path)
	sys.argv = [str(ROOT / script), *argv]
	sys.path.insert(0, str((ROOT / script).parent))
	faithful32.UNKNOWN.clear()
	g, ran = {}, []
	try:
		with _catch_writes(caught), _no_jar_noted() as no_jar, contextlib.redirect_stdout(io.StringIO()):
			g = runpy.run_path(str(ROOT / script), run_name="__main__")
	except SystemExit as e:
		if e.code:
			ran.append(f"{script}: exited with {e.code}")
	except Exception as e:  # noqa: BLE001
		ran.append(f"{script}: crashed: {type(e).__name__}: {e}")
	finally:
		sys.argv, sys.path[:] = old_argv, old_path
	skip = skips(g) if skips and g else set()
	if not ran:
		ran = [d for rel, made in sorted(caught.files.items()) if rel not in skip and (d := _diff(rel, made))]
	missing = [f"Faithful 32x {', '.join(sorted(set(faithful32.UNKNOWN))[:3])} (texgen-check --fetch)"] if faithful32.UNKNOWN else []
	missing += ["vanilla client jar (build any mod)"] if no_jar else []
	if ran and missing:
		return problems, -1, f"skipped, no {' or '.join(missing)} here", time.time() - t0
	return problems + ran, len(caught.files) - len(skip & caught.files.keys()), None, time.time() - t0


@contextlib.contextmanager
def _no_jar_noted():
	"""Notes whether a generator asked tools/vanilla_jar.py for a file on a machine with no client jar."""
	real, noted = vanilla_jar.read_bytes, []

	def read_bytes(suffix):
		try:
			return real(suffix)
		except FileNotFoundError:
			if not any(vanilla_jar.client_jars()):
				noted.append(suffix)
			raise
	vanilla_jar.read_bytes = read_bytes
	try:
		yield noted
	finally:
		vanilla_jar.read_bytes = real


def survey():
	scripts = sorted({p.relative_to(ROOT).as_posix() for p in [*ROOT.glob("tools/*.py"), *ROOT.glob("mods/*/tools-local/*.py")]
		if re.search(r"\.save\(|write_png", p.read_text(encoding="utf-8"))} - {"tools/art-sheet.py", "tools/texgen-check.py"})
	listed = {s for s, _, _ in GENERATORS + SLOW}
	for s in scripts:
		problems, n, note, secs = check(s, [], None)
		state = "SKIP" if note and not problems else "DIFF" if problems else "OK  "
		print(f"{'listed ' if s in listed else '       '}{state} {secs:5.1f}s {max(n, 0):3d} files  {s}")
		for line in (problems + [note] if note else problems)[:3]:
			print("      ", line)


def main():
	ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
	ap.add_argument("--slow", action="store_true", help="also check the slow generators")
	ap.add_argument("--fetch", action="store_true", help="fetch Faithful 32x files missing from the cache (at the pin)")
	ap.add_argument("--survey", action="store_true", help="try every texture script in the repo")
	args = ap.parse_args()
	os.environ.pop("FAITHFUL32", None)
	if not args.fetch:
		os.environ["FAITHFUL32_OFFLINE"] = "1"
	if args.survey:
		return survey()
	bad, notes, total = [], [], 0
	for script, argv, skips in GENERATORS + (SLOW if args.slow else []):
		problems, n, note, _ = check(script, argv, skips)
		bad += problems
		total += max(n, 0)
		if note:
			notes.append(f"{script}: {note}")
	for line in notes + bad:
		print(line)
	if bad:
		print(f"FAIL: {len(bad)} problems. A generator and its committed files disagree: rerun the generator if it is "
			"right, or fix it until it draws the committed art (a hand-edited file leaves the generator: specs/textures.md)")
		sys.exit(1)
	n = len(GENERATORS) + (len(SLOW) if args.slow else 0) - len(notes)
	print(f"texgen-check: {n} generators reproduce their {total} files" + (f", {len(notes)} skipped" if notes else ""))


if __name__ == "__main__":
	main()
