#!/usr/bin/env python3
# dte:C6,B16
"""The Echo Sword's item texture, 16x and 32x (agent-made, listed in docs/art-todo.md). Needs Pillow.

  python3 mods/bubbas_totems_artifacts/tools-local/make_echo_sword_textures.py

A sword made of echo shard: vanilla's iron sword (16x) and Faithful 32x's iron sword (32x), every grey band mapped to
one shade of the echo shard's own palette (vanilla and Faithful 32x share its seven colours), the wooden grip kept,
then the shard's look added: a few dark flecks in the blade and a few bright cyan glints, like the shard's sparkles.
Faithful-derived at 32x: credited in the mod's CREDITS.md.
"""
import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))
import faithful32  # noqa: E402
import vanilla_jar  # noqa: E402

MOD = "bubbas_totems_artifacts"
RES = HERE.parent / "src/main/resources"
OUT16 = RES / "assets" / MOD / "textures"
OUT32 = RES / "resourcepacks" / f"{MOD}_32x" / "assets" / MOD / "textures"

# The echo shard's palette (item/echo_shard.png, the same seven colours in Faithful 32x), darkest first.
INK, DEEP, NAVY, TEAL_DARK, TEAL, CYAN, GLINT = (13, 18, 23), (17, 27, 33), (5, 42, 50), (3, 65, 80), (10, 80, 96), \
	(0, 146, 149), (41, 223, 235)
# Vanilla's iron greys (also Faithful 32x's) to echo shard shades: mostly deep teal, as the shard reads.
GREY = {24: INK, 68: DEEP, 107: NAVY, 150: TEAL_DARK, 190: TEAL, 216: TEAL, 255: CYAN}
# (dark flecks, bright glints) per size
MARKS = {16: (3, 2), 32: (10, 5)}


def recolour(img, size, seed):
	img = img.convert("RGBA")
	px = img.load()
	for y in range(img.height):
		for x in range(img.width):
			r, g, b, a = px[x, y]
			if a and r == g == b:
				if r not in GREY:
					raise ValueError(f"unmapped iron grey {r}")
				px[x, y] = GREY[r] + (a,)
	rnd = random.Random(seed)
	teal = sorted((x, y) for y in range(img.height) for x in range(img.width) if px[x, y][3] and px[x, y][:3] == TEAL)
	flecks, glints = MARKS[size]
	for (x, y) in rnd.sample(teal, flecks):
		px[x, y] = NAVY + (255,)
	cyan = sorted((x, y) for y in range(img.height) for x in range(img.width) if px[x, y][3] and px[x, y][:3] == CYAN)
	for (x, y) in rnd.sample(cyan, glints):
		px[x, y] = GLINT + (255,)
	return img


def main():
	img16 = recolour(vanilla_jar.open_image("assets/minecraft/textures/item/iron_sword.png"), 16, 16)
	img32 = recolour(faithful32.require_image("item/iron_sword.png"), 32, 32)
	for out, img in ((OUT16, img16), (OUT32, img32)):
		path = out / "item/echo_sword.png"
		path.parent.mkdir(parents=True, exist_ok=True)
		img.save(path)
		print("wrote", path.relative_to(REPO))


if __name__ == "__main__":
	main()
