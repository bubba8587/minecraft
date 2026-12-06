#!/usr/bin/env python3
# dte:B16,C6
"""The Chisel's item texture, 16x and 32x (agent-made, listed in docs/art-todo.md). Needs Pillow.

  python3 mods/bubbas_totems_artifacts/tools-local/make_chisel_textures.py

A bench chisel lying corner to corner: a wooden handle with a steel hoop at its end, a brass ferrule, a long flat steel
blade and a bevelled tip, in vanilla's wood and iron palette, placed pixel by pixel at each size (no upscale). Carved
runes need no art: they are vanilla's enchanting-table letters (textures/font/ascii_sga.png).
"""
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
RES = HERE.parent / "src/main/resources"
MOD = "bubbas_totems_artifacts"
OUT16 = RES / "assets" / MOD / "textures"
OUT32 = RES / "resourcepacks" / f"{MOD}_32x" / "assets" / MOD / "textures"

# Iron, from the shovel's own palette: outline, collar, shadow, mid, light, edge.
OUTLINE = (24, 24, 24, 255)
COLLAR = (68, 68, 68, 255)
SHADOW = (193, 193, 193, 255)
MID = (216, 216, 216, 255)
EDGE = (255, 255, 255, 255)
# The chisel lies on the diagonal, handle bottom left, tip top right. Each pixel is placed by s = x + y (across the
# tool; smaller is its lit upper-left side) and t = x - y (along it; bigger is toward the tip). Per size: the parts
# as (t from, t to, the s values it covers from lit side to shadow, colours for those s values).
WOOD_OUT = (40, 30, 11, 255)
WOOD_DARK = (73, 54, 21, 255)
WOOD_MID = (104, 78, 30, 255)
WOOD_LIGHT = (137, 103, 39, 255)
WOOD_SHINE = (160, 124, 52, 255)
HOOP = (68, 68, 68, 255)
HOOP_LIGHT = (120, 120, 120, 255)
BRASS_LIGHT = (243, 214, 120, 255)
BRASS = (205, 160, 60, 255)
BRASS_DARK = (122, 86, 26, 255)
PARTS = {
	16: [
		(-12, -11, (13, 14, 15, 16, 17), (HOOP_LIGHT, HOOP_LIGHT, HOOP, HOOP, OUTLINE)),
		(-10, -4, (13, 14, 15, 16, 17), (WOOD_LIGHT, WOOD_LIGHT, WOOD_MID, WOOD_DARK, WOOD_OUT)),
		(-3, 0, (14, 15, 16, 17), (WOOD_LIGHT, WOOD_MID, WOOD_DARK, WOOD_OUT)),
		(1, 2, (14, 15, 16, 17), (BRASS_LIGHT, BRASS, BRASS_DARK, OUTLINE)),
		(3, 11, (15, 16, 17), (EDGE, SHADOW, OUTLINE)),
		(12, 13, (15, 16), (EDGE, OUTLINE)),
	],
	32: [
		(-25, -23, (26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36), (HOOP_LIGHT, HOOP_LIGHT, HOOP_LIGHT, HOOP_LIGHT, HOOP, HOOP, HOOP, HOOP, HOOP, OUTLINE, OUTLINE)),
		(-22, -8, (26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36),
			(WOOD_OUT, WOOD_SHINE, WOOD_SHINE, WOOD_LIGHT, WOOD_LIGHT, WOOD_MID, WOOD_MID, WOOD_DARK, WOOD_DARK, WOOD_OUT, WOOD_OUT)),
		(-7, 1, (28, 29, 30, 31, 32, 33, 34), (WOOD_OUT, WOOD_SHINE, WOOD_LIGHT, WOOD_MID, WOOD_DARK, WOOD_OUT, WOOD_OUT)),
		(2, 5, (27, 28, 29, 30, 31, 32, 33, 34, 35),
			(OUTLINE, BRASS_LIGHT, BRASS_LIGHT, BRASS, BRASS, BRASS, BRASS_DARK, OUTLINE, OUTLINE)),
		(6, 7, (29, 30, 31, 32, 33), (OUTLINE, MID, SHADOW, COLLAR, OUTLINE)),
		(8, 23, (29, 30, 31, 32, 33), (OUTLINE, EDGE, MID, SHADOW, OUTLINE)),
		(24, 26, (29, 30, 31, 32, 33), (OUTLINE, EDGE, EDGE, EDGE, OUTLINE)),
		(27, 27, (30, 31, 32), (OUTLINE, OUTLINE, OUTLINE)),
	],
}


def chisel(size):
	img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
	for t0, t1, ss, colours in PARTS[size]:
		for x in range(size):
			for y in range(size):
				t, s = x - y, x + y
				if t0 <= t <= t1 and s in ss:
					img.putpixel((x, y), colours[ss.index(s)])
	return img


def main():
	for out, size in ((OUT16, 16), (OUT32, 32)):
		(out / "item").mkdir(parents=True, exist_ok=True)
		chisel(size).save(out / "item/chisel.png")
	print("wrote chisel.png at 16x and 32x")


if __name__ == "__main__":
	main()
