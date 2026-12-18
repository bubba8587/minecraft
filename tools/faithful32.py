#!/usr/bin/env python3
# dte:B16
"""Faithful 32x textures for the texture scripts (specs/textures.md): the pack our 32x set matches.

  import faithful32; img = faithful32.open_image("item/apple.png")        # RGBA image, or None
  python3 tools/faithful32.py item/apple.png block/stone.png              # fetch into the cache, print paths

Source, first that has the file:
  1. FAITHFUL32=<zip or unpacked folder> (the owner's copy of the pack);
  2. the cache build/faithful32/ (gitignored);
  3. github.com/Faithful-Resource-Pack/Faithful-32x-Java, branch java-latest, fetched into the cache (not with
     FAITHFUL32_OFFLINE=1, which tools/texgen-check.py sets).
Paths are relative to assets/minecraft/textures/ (a leading "assets/minecraft/textures/" is accepted too).
"""
import io
import os
import sys
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CACHE = ROOT / "build" / "faithful32"
REPO = "Faithful-Resource-Pack/Faithful-32x-Java"
BRANCH = "java-latest"
PREFIX = "assets/minecraft/textures/"
NAME = "Faithful 32x"
CREDIT_URL = "https://faithfulpack.net"


def _rel(rel):
	return rel[len(PREFIX):] if rel.startswith(PREFIX) else rel


def read_bytes(rel):
	"""The file's bytes, or None when no source has it."""
	rel = _rel(rel)
	src = os.environ.get("FAITHFUL32")
	if src:
		p = Path(src)
		if p.is_dir() and (p / PREFIX / rel).is_file():
			return (p / PREFIX / rel).read_bytes()
		if p.is_file() and zipfile.is_zipfile(p):
			with zipfile.ZipFile(p) as zf:
				if PREFIX + rel in zf.namelist():
					return zf.read(PREFIX + rel)
	cached = CACHE / rel
	if cached.is_file():
		return cached.read_bytes()
	if os.environ.get("FAITHFUL32_OFFLINE"):
		return None
	url = f"https://raw.githubusercontent.com/{REPO}/{BRANCH}/{PREFIX}{rel}"
	try:
		with urllib.request.urlopen(url, timeout=30) as r:
			data = r.read()
	except Exception:
		return None
	cached.parent.mkdir(parents=True, exist_ok=True)
	cached.write_bytes(data)
	return data


def open_image(rel):
	"""The texture as an RGBA image, or None."""
	from PIL import Image
	data = read_bytes(rel)
	return Image.open(io.BytesIO(data)).convert("RGBA") if data else None


def read_text(rel):
	data = read_bytes(rel)
	return data.decode() if data else None


def require_image(rel):
	img = open_image(rel)
	if img is None:
		sys.exit(f"{NAME} has no {_rel(rel)} (set FAITHFUL32=<zip or folder>, or check the network)")
	return img


if __name__ == "__main__":
	for a in sys.argv[1:]:
		print(CACHE / _rel(a) if read_bytes(a) else f"missing: {a}")
