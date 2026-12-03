#!/usr/bin/env python3
# dte:B16,C1
"""The gravestone's art and models (Bubba's Reworked Mobs, specs/graveyards.md): a weathered stone headstone on a
plinth. Agent-made, listed in docs/art-todo.md for the owner to redo or tweak; never AI-generated.

  python tools/gravestone-textures.py

Writes
  textures/block/gravestone.png (16x) and its 32x twin in the 32x pack (Faithful 32x's stone on the same ramp, the
  panel, crack and moss drawn at 32x; tools/faithful32.py);
  models/block/gravestone_rot_0..3.json (turned 0, 22.5, 45, 67.5 degrees, as vanilla's sign templates) and
  models/item/gravestone.json.

Shape (block pixels, front = south): plinth 14 x 2 x 6, body 12 x 10 x 4 on it, a shoulder 10 wide and a crown 6
wide stepping the top. The texture is drawn as the stone seen from the front (auto UVs: u = x, v = 16 - y), with a
carved inset panel round the text area; sides and tops sample its plain middle. Light from the top left. Needs Pillow.
"""
import json
import random
from pathlib import Path

from PIL import Image

import faithful32

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "mods" / "bubbas_reworked_mobs" / "src" / "main" / "resources"
ASSETS = RES / "assets" / "bubbas_reworked_mobs"
PACK32 = RES / "resourcepacks" / "bubbas_reworked_mobs_32x" / "assets" / "bubbas_reworked_mobs"

# Elements (from, to): plinth, body, shoulder, crown.
ELEMENTS = [
	([1, 0, 5], [15, 2, 11]),
	([2, 2, 6], [14, 12, 10]),
	([3, 12, 6], [13, 13, 10]),
	([5, 13, 6], [11, 14, 10]),
]

STONE = (138, 138, 134)  # weathered smooth stone, a touch warm
PLINTH = (112, 112, 108)
GROOVE = (92, 92, 90)
LIGHT = (168, 168, 162)
MOSS = (82, 104, 52)


def clamp(c):
	return tuple(max(0, min(255, int(v))) for v in c)


def shade(c, f):
	return clamp(tuple(v * f for v in c))


def stone_texture(scale, seed):
	"""The front view at 16x: weathered stone blotches, beveled carved panel, and moss along the plinth."""
	n = 16
	rnd = random.Random(seed)
	img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
	px = img.load()
	plinth = lambda y: y >= 14
	for y in range(n):
		for x in range(n):
			px[x, y] = (PLINTH_RAMP if plinth(y) else STONE_RAMP)[2] + (255,)
	# Horizontal stone blotches (vanilla smooth-stone / stone-brick rhythm)
	for _ in range(30):
		x0, y0 = rnd.randrange(0, n), rnd.randrange(0, n)
		w = rnd.randint(2, 4)
		k = rnd.choice((1, 1, 3, 3))
		ramp = PLINTH_RAMP if plinth(y0) else STONE_RAMP
		for x in range(x0, min(n, x0 + w)):
			px[x, y0] = ramp[k] + (255,)
	# Subtle top-left crown highlight and plinth moss tufts
	for x in range(5, 11):
		px[x, 2] = STONE_RAMP[3] + (255,)
	for x0 in (2, 11):
		px[x0, 15] = MOSS_RAMP[0] + (255,)
		px[x0 + 1, 15] = MOSS_RAMP[1] + (255,)
		px[x0 + 1, 14] = MOSS_RAMP[2] + (255,)
	# Carved inset panel (16x: x 3..12, y 5..13)
	for x in range(3, 13):
		px[x, 5] = GROOVE + (255,)
		px[x, 13] = LIGHT + (255,)
	for y in range(5, 14):
		px[3, y] = GROOVE + (255,)
		px[12, y] = LIGHT + (255,)
	px[9, 7] = STONE_RAMP[0] + (255,)
	px[9, 8] = STONE_RAMP[0] + (255,)
	return img


# Stone ramps, darkest to lightest: weathered stone a touch warm, and the darker plinth.
STONE_RAMP = [(104, 104, 100), (120, 120, 116), (138, 138, 134), (152, 152, 147)]
PLINTH_RAMP = [(90, 90, 87), (102, 102, 98), (112, 112, 108), (124, 124, 119)]
MOSS_RAMP = [(62, 82, 38), (82, 104, 52), (104, 128, 64)]

# Faithful 32x stone's four shades -> our ramp steps.
FAITHFUL_STONE = {(104, 104, 104): 0, (116, 116, 116): 1, (127, 127, 127): 2, (143, 143, 143): 3}
# Faithful 32x mossy stone bricks' moss, darkest to lightest.
FAITHFUL_MOSS = [(82, 93, 57), (90, 109, 65), (98, 121, 65), (115, 133, 82), (122, 143, 85)]
# Moss tufts at 32x: rows from the bottom up, 0..4 = FAITHFUL_MOSS shade.
MOSS_TUFTS = [
	(3, ["..43....", ".23432..", "1212210.", "00101100"]),
	(21, ["...4..", ".3432.", "121210", "010100"]),
]


def stone_texture32():
	"""The front view at 32x: Faithful 32x's stone on our weathered ramp, the carved panel, crack and moss drawn at 32x."""
	stone = faithful32.require_image("block/stone.png")
	n = 32
	img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
	px, sp = img.load(), stone.load()
	for y in range(n):
		for x in range(n):
			c = sp[x, y][:3]
			if c not in FAITHFUL_STONE:
				raise SystemExit(f"Faithful 32x stone shade {c} has no mapping in FAITHFUL_STONE")
			px[x, y] = (PLINTH_RAMP if y >= 28 else STONE_RAMP)[FAITHFUL_STONE[c]] + (255,)
	# Plinth top edge: lit lip, shadow under the body.
	for x in range(n):
		px[x, 28] = PLINTH_RAMP[3] + (255,)
		px[x, 27] = STONE_RAMP[1] + (255,)
	# Crown highlight.
	for x in range(10, 22):
		px[x, 4] = STONE_RAMP[3] + (255,)
	# Carved inset panel: shadowed top and left, lit lip bottom and right, an inner line a shade off each.
	for x in range(6, 26):
		px[x, 10] = GROOVE + (255,)
		px[x, 11] = STONE_RAMP[0] + (255,)
		px[x, 26] = LIGHT + (255,)
	for y in range(10, 27):
		px[6, y] = GROOVE + (255,)
		px[25, y] = LIGHT + (255,)
	for y in range(11, 26):
		px[7, y] = STONE_RAMP[0] + (255,)
	for x in range(8, 25):
		px[x, 25] = STONE_RAMP[3] + (255,)
	for y in range(12, 26):
		px[24, y] = STONE_RAMP[3] + (255,)
	# Weathering: a short crack with a lit edge.
	for x, y in ((18, 14), (18, 15), (19, 16), (19, 17), (20, 18), (19, 19)):
		px[x, y] = STONE_RAMP[0] + (255,)
		px[x + 1, y] = STONE_RAMP[3] + (255,)
	# Moss along the plinth.
	for x0, rows in MOSS_TUFTS:
		for i, row in enumerate(reversed(rows)):
			for dx, ch in enumerate(row):
				if ch != ".":
					px[x0 + dx, n - 1 - i] = FAITHFUL_MOSS[int(ch)] + (255,)
	return img


def model(angle):
	elements = []
	for (frm, to) in ELEMENTS:
		faces = {}
		for face in ("north", "east", "south", "west", "up", "down"):
			f = {"texture": "#all"}
			if face == "down" and frm[1] == 0:
				f["cullface"] = "down"
			faces[face] = f
		e = {"from": frm, "to": to, "faces": faces}
		e["rotation"] = {"angle": angle if angle != 0 else 0.0001, "axis": "y", "origin": [8, 0, 8]}
		elements.append(e)
	return {
		"parent": "minecraft:block/block",
		"textures": {"all": "bubbas_reworked_mobs:block/gravestone", "particle": "bubbas_reworked_mobs:block/gravestone"},
		"elements": elements,
	}


def main():
	for scale, base in ((1, ASSETS), (2, PACK32)):
		out = base / "textures" / "block"
		out.mkdir(parents=True, exist_ok=True)
		(stone_texture(scale, 2026 + scale) if scale == 1 else stone_texture32()).save(out / "gravestone.png")
	models = ASSETS / "models"
	(models / "block").mkdir(parents=True, exist_ok=True)
	(models / "item").mkdir(parents=True, exist_ok=True)
	for i, angle in enumerate((0, -22.5, -45, -67.5)):
		(models / "block" / f"gravestone_rot_{i}.json").write_text(json.dumps(model(angle), indent=2) + "\n")
	item = {"parent": "bubbas_reworked_mobs:block/gravestone_rot_0",
		"display": {
			"gui": {"rotation": [20, 200, 0], "translation": [0, 1, 0], "scale": [0.8, 0.8, 0.8]},
			"ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
			"fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
			"thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
			"firstperson_righthand": {"rotation": [0, 225, 0], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
			"firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]}}}
	(models / "item" / "gravestone.json").write_text(json.dumps(item, indent=2) + "\n")
	print("wrote gravestone textures (16x, 32x) and models")


if __name__ == "__main__":
	main()
