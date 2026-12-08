#!/usr/bin/env python3
# dte:B16,C6
"""The Chisel's item texture, 16x and 32x (agent-made, listed in docs/art-todo.md). Needs Pillow.

  python3 mods/bubbas_totems_artifacts/tools-local/make_chisel_textures.py

A bench chisel lying corner to corner: a wooden handle with an iron cap, an iron ferrule, a long flat blade and a
bevelled tip, in vanilla's iron tool palette and bordering (8 swatches), placed pixel by pixel at each size (no upscale). Carved
runes need no art: they are vanilla's enchanting-table letters (textures/font/ascii_sga.png).
"""
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
RES = HERE.parent / "src/main/resources"
MOD = "bubbas_totems_artifacts"
OUT16 = RES / "assets" / MOD / "textures"
OUT32 = RES / "resourcepacks" / f"{MOD}_32x" / "assets" / MOD / "textures"

# Vanilla's iron tool palette (iron_hoe.png, the same in Faithful 32x): 8 swatches, nothing else.
DARK = (24, 24, 24, 255)          # lower-right outline, head and handle
IRON_EDGE = (68, 68, 68, 255)     # the head's upper-left border
IRON_SHADE = (193, 193, 193, 255)
IRON = (216, 216, 216, 255)
IRON_SHINE = (255, 255, 255, 255)
WOOD_EDGE = (73, 54, 21, 255)     # the handle's borders
WOOD = (104, 78, 30, 255)
WOOD_LIGHT = (137, 103, 39, 255)

# The chisel lies on the diagonal, handle bottom left, tip top right. Each pixel is placed by s = x + y (across the
# tool; smaller is its lit upper-left side) and t = x - y (along it; bigger is toward the tip). Per size: the parts
# as (t from, t to, the s values it covers from lit side to shadow, colours for those s values). As vanilla's tools:
# no full outline, the lit side bordered by its own darkest tone, only the shadow side by DARK.
PARTS = {
	16: [
		(-13, -11, (15, 16, 17), (IRON_EDGE, IRON_SHADE, DARK)),
		(-10, 0, (14, 15, 16, 17), (WOOD_EDGE, WOOD_LIGHT, WOOD, DARK)),
		(1, 2, (14, 15, 16, 17), (IRON_EDGE, IRON, IRON_SHADE, DARK)),
		(3, 11, (14, 15, 16, 17), (IRON_EDGE, IRON_SHINE, IRON, DARK)),
		(12, 12, (14, 16), (IRON_EDGE, DARK)),
		(13, 13, (15,), (IRON_EDGE,)),
	],
	32: [
		(-28, -28, (30, 32), (DARK, DARK)),
		(-27, -24, (28, 29, 30, 31, 32, 33), (IRON_EDGE, IRON_SHINE, IRON, IRON_SHADE, IRON_SHADE, DARK)),
		(-23, 0, (28, 29, 30, 31, 32, 33), (WOOD_EDGE, WOOD_LIGHT, WOOD_LIGHT, WOOD, WOOD_EDGE, DARK)),
		(1, 3, (28, 29, 30, 31, 32, 33), (IRON_EDGE, IRON, IRON_SHADE, IRON_SHADE, IRON_EDGE, DARK)),
		(4, 4, (28, 30, 32), (IRON_EDGE, IRON_EDGE, DARK)),
		(5, 23, (28, 29, 30, 31, 32, 33), (IRON_EDGE, IRON_SHINE, IRON, IRON, IRON_SHADE, DARK)),
		(24, 26, (28, 29, 30, 31, 32), (IRON_EDGE, IRON_SHINE, IRON_SHINE, IRON_SHADE, DARK)),
		(27, 28, (29, 30, 31), (IRON_EDGE, IRON_EDGE, DARK)),
	],
}


def check(size):
	"""Every colour listed lands on a pixel: a pixel has s and t of the same parity, so an s with no t of its parity is lost."""
	for t0, t1, ss, colours in PARTS[size]:
		assert len(ss) == len(colours), (t0, t1)
		for s in ss:
			assert any((s - t) % 2 == 0 for t in range(t0, t1 + 1)), f"{size}x: t {t0}..{t1}, s {s} places no pixel"


def chisel(size):
	check(size)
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
