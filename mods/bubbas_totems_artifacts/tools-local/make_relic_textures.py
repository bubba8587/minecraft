#!/usr/bin/env python3
# dte:B16,C6
"""The Relic Map Shred's item textures, 16x and Classic Faithful 32x Jappa twins (agent-made, docs/art-todo.md).

  python3 mods/bubbas_totems_artifacts/tools-local/make_relic_textures.py
"""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent.parent.parent / "tools"))
from pixelart import check, render, render32, rgba  # noqa: E402

RES = HERE.parent / "src/main/resources"
MOD = "bubbas_totems_artifacts"

PAPER = {
	"o": (74, 52, 32),
	"1": (154, 124, 84),
	"2": (200, 174, 126),
	"3": (230, 216, 176),
	"i": (92, 66, 44),
	"b": (88, 126, 164),
	"B": (122, 158, 190),
	"g": (106, 138, 72),
	"r": (184, 34, 28),
	"R": (132, 20, 18),
	"s": (146, 118, 78),
}
OLD = {**PAPER, "1": (140, 108, 62), "2": (190, 158, 98), "3": (222, 198, 142)}
MATERIAL = {**{k: "paper" for k in "123s"}, "b": "water", "B": "water", "g": "land", "i": "ink", "r": "mark", "R": "mark"}

SHRED_4 = check([
	"................",
	".ooooooooooo....",
	".o3333333332o...",
	".o3Bbb33i3322o..",
	".o3bbbg3i33322oo",
	".o3bbgg33i33332o",
	".o33gggg33i3322o",
	".o3333gg333i332o",
	".o3i3333333i32o.",
	".o33i33333i332o.",
	".o333iii3i33322o",
	".o333333i333321o",
	".o2333333332oo..",
	".o222o23332o....",
	".oo1o.o222o.....",
	"..o....ooo......",
])

SHRED_9 = check([
	"................",
	"................",
	"....oo...oo.....",
	"...o33o.o23oo...",
	"..o3333o33333o..",
	"..o33i33333g2o..",
	".o333i333gg32o..",
	".o3333i33gg332o.",
	"..o3333i33g332o.",
	"..o2333i333332o.",
	"..o23333i3r3r2o.",
	".o223333333R32o.",
	".o12233333r3r2o.",
	"..oo2223322oo...",
	"....oo22oo......",
	"......oo........",
])

WHOLE = check([
	"................",
	".oooooooooooooo.",
	".o33Bb333s3332o.",
	".o3Bbbb33s3i32o.",
	".o3bbgg33s33i2o.",
	".o33ggg33s333io.",
	".osssssssssssso.",
	".o3i33333s3gg2o.",
	".o33i3333sggggo.",
	".o333i333s3gg2o.",
	".o3333iiisr3r2o.",
	".o2333333s3R32o.",
	".o2233333sr3r2o.",
	".o1222222s2222o.",
	".oooooooooooooo.",
	"................",
])


def draw_crisp_x32(img, cx, cy, pal):
	"""Draws a crisp 6x6 red X at 32x centered at (cx, cy) over the rough scaled mark."""
	px = img.load()
	# Clear the blocky 6x6 area back to parchment first, then paint crisp diagonal strokes.
	bg = rgba(pal["3"])
	red = rgba(pal["r"])
	dark = rgba(pal["R"])
	for y in range(cy - 3, cy + 4):
		for x in range(cx - 3, cx + 4):
			if 0 <= x < img.width and 0 <= y < img.height and px[x, y] in (red, dark):
				px[x, y] = bg
	for d in range(-2, 3):
		for ox, oy in ((d, d), (d, -d)):
			px[cx + ox, cy + oy] = dark if (ox == 0 and oy == 0) else red
			if cx + ox + 1 < cx + 3 and oy != -ox:
				px[cx + ox + 1, cy + oy] = red


def main():
	out16 = RES / f"assets/{MOD}/textures/item"
	out32 = RES / f"resourcepacks/{MOD}_32x/assets/{MOD}/textures/item"
	out16.mkdir(parents=True, exist_ok=True)
	out32.mkdir(parents=True, exist_ok=True)
	for name, grid, pal, x_at in (
		("relic_map_shred_4", SHRED_4, PAPER, None),
		("relic_map_shred_9", SHRED_9, OLD, (23, 23)),
		("relic_map_shred_whole", WHOLE, PAPER, (23, 23)),
	):
		render(grid, pal).save(out16 / f"{name}.png")
		im32 = render32(grid, pal, material=MATERIAL, outline="o", inner={"o": "1"}, bevel=1, grain=("paper",), cf=True, grain_p=0.07)
		if x_at:
			draw_crisp_x32(im32, x_at[0], x_at[1], pal)
		im32.save(out32 / f"{name}.png")
	print("wrote relic map shred textures")


if __name__ == "__main__":
	main()
