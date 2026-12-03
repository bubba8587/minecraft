#!/usr/bin/env python3
# dte:B16,C6
"""The Relic Map Shred's item textures, 16x and 32x (agent-made, docs/art-todo.md).

The 32x twins are torn pieces of a vanilla map, so their paper is Faithful 32x's item/map.png (tools/faithful32.py),
tinted to our parchment with its shading kept (specs/textures.md, "Faithful 32x sources"). Outline, ink trail, water,
land, fold lines and the red X are drawn on 32x grids ('P' = Faithful's paper at that pixel).

  python3 mods/bubbas_totems_artifacts/tools-local/make_relic_textures.py
"""
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent.parent.parent / "tools"))
import faithful32  # noqa: E402
from pixelart import check, render, rgba  # noqa: E402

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
# 32x-only shades: deep water, light and dark land, the fold's crease and its lit side.
PAL32 = {**PAPER, "w": (66, 98, 136), "h": (138, 170, 92), "d": (78, 106, 52), "s": (164, 136, 92), "S": (244, 232, 196)}

# Faithful 32x map.png shades: paper shades are tinted, edge shades become plain paper (our outline is drawn).
F_BASE = (255, 240, 209)
F_PAPER = {(255, 240, 209), (242, 226, 194), (235, 215, 178), (212, 192, 157)}
F_EDGE = {(115, 96, 65), (135, 114, 81), (148, 127, 93), (186, 165, 127)}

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

SHRED_4_32 = check([
	"................................",
	"................................",
	"..oooooooooooooooooooooo........",
	"..oPPPPPPPPPPPPPPPPPPPPPoo......",
	"..oPPPPPPPPPPPPPPPPPPPPPPPo.....",
	"..oPPPPPPPPPPPPPPiPPPPPPPPPoo...",
	"..oPPPPBBBbPPPPPPiPPPPPPPPPPPoo.",
	"..oPPPBBbbbbPPPPPPiPPPPPPPPPPPPo",
	"..oPPBBbbbbbwPPPPPiPPPPPPPPPPPo.",
	"..oPPBbbbbbwwgPPPPPPPPPPPPPPPPPo",
	"..oPPbbbbbwwhggdPPPiPPPPPPPPPPPo",
	"..oPPPbbbwwhggggPPPPiPPPPPPPPPo.",
	"..oPPPPbwhhggggddPPPPiPPPPPPPPo.",
	"..oPPPPPPhgggggdPPPPPiPPPPPPPo..",
	"..oPPPPPPPggggdPPPPPPPPPPPPPPPo.",
	"..oPPPPPPPPggddPPPPPPPiPPPPPPPo.",
	"..oPPPiPPPPPgdPPPPPPPPPiPPPPPo..",
	"..oPPPPiPPPPPPPPPPPPPPPiPPPPo...",
	"..oPPPPPiPPPPPPPPPPPPPiPPPPPPo..",
	"..oPPPPPPiPPPPPPPPPPPPPPPPPPPPo.",
	"..oPPPPPPPPiPPPPPPPPPiPPPPPPPPPo",
	"..oPPPPPPPPPiiiPPPPiiPPPPPPPPPPo",
	"..oPPPPPPPPPPPPPPPiPPPPPPPPPPPo.",
	"..oPPPPPPPPPPPPPiPPPPPPPPPPPoo..",
	"..oPPPPPPPPPPPPPPPPPPPPPPoo.....",
	"..oPPPPPPPPPPPPPPPPPPPPPo.......",
	"..oPPPPPPPoPPPPPPPPPPPo.........",
	"..oPPPPPPo..oPPPPPPPPo..........",
	"..ooPPPPo....oPPPPPPo...........",
	"...oPPo.......oPPPPo............",
	"....oo.........oooo.............",
	"................................",
], 32)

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

SHRED_9_32 = check([
	"................................",
	"................................",
	"................................",
	"................................",
	"........oooo......oooo..........",
	".......oPPPPo....oPPPPoo........",
	"......oPPPPPPo..oPPPPPPPoo......",
	".....oPPPPPPPPo.oPPPPPPPPPo.....",
	"....oPPPPPPPPPPooPPPPPPPPPPo....",
	"....oPPPPPiPPPPPoPPPPhgPPPPo....",
	"....oPPPPPiPPPPPPPPPhggPPPPo....",
	"....oPPPPPPiPPPPPPPhhggdPPPo....",
	"...oPPPPPPPiPPPPPPhhgggdPPPo....",
	"..oPPPPPPPPPPPPPPhhgggddPPPo....",
	"..oPPPPPPPPPiPPPPPhggddPPPPPo...",
	"..oPPPPPPPPPiPPPPPPggdPPPPPPPo..",
	"...oPPPPPPPPPiPPPPPPgdPPPPPPPo..",
	"....oPPPPPPPPiPPPPPPPPPPPPPPPo..",
	"....oPPPPPPPPPPPPPPPPPPPPPPPPo..",
	"....oPPPPPPPPPiPPPPrrPPPrrPPPo..",
	"....oPPPPPPPPPPiPPPPrrPrrPPPPo..",
	"....oPPPPPPPPPPPiPPPPrRrPPPPPo..",
	"...oPPPPPPPPPPPPPPPPPPRPPPPPPo..",
	"..oPPPPPPPPPPPPPPPPPPrRrPPPPPo..",
	"..oPPPPPPPPPPPPPPPPPrrPrrPPPPo..",
	"..oPPPPPPPPPPPPPPPPrrPPPrrPPo...",
	"...ooPPPPPPPPPPPPPPPPPPPPPoo....",
	".....oooPPPPPPPPPPPPPPPoo.......",
	"........ooPPPPPPPPPPoo..........",
	"..........ooPPPPoo..............",
	"............oooo................",
	"................................",
], 32)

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

WHOLE_32 = check([
	"................................",
	"................................",
	"..oooooooooooooooooooooooooooo..",
	"..oPPPPPPPPPPPPPPPsSPPPPPPPPPo..",
	"..oPPPPBBbPPPPPPPPsSPPPPPPPPPo..",
	"..oPPPBBbbbwPPPPPPsSPPPiPPPPPo..",
	"..oPPBBbbbbwPPPPPPsSPPPPiPPPPo..",
	"..oPPBbbbbwhgPPPPPsSPPPPiPPPPo..",
	"..oPPPbbwPhggdPPPPsSPPPPPiPPPo..",
	"..oPPPPPPhgggdPPPPsSPPPPPPPPPo..",
	"..oPPPPPhggdddPPPPsSPPPPPPiPPo..",
	"..oPPPPPPgddPPPPPPsSPPPPPPPiPo..",
	"..ossssssssssssssssSssssssssso..",
	"..oSSSSSSSSSSSSSSSsSSSSSSSSSSo..",
	"..oPPPPPPPPPPPPPPPsSPPPhhgPPPo..",
	"..oPPPiPPPPPPPPPPPsSPPhhggdPPo..",
	"..oPPPPiPPPPPPPPPPsSPhhgggddPo..",
	"..oPPPPPiPPPPPPPPPsSPhgggggdPo..",
	"..oPPPPPPiPPPPPPPPsSPPhggddPPo..",
	"..oPPPPPPPPPPPPPPPsSPPPgdPPPPo..",
	"..oPPPPPPPPiPPPPPPsSrrPPPrrPPo..",
	"..oPPPPPPPPPiiiPiisSPrrPrrPPPo..",
	"..oPPPPPPPPPPPPPPPsSPPrRrPPPPo..",
	"..oPPPPPPPPPPPPPPPsSPPPRPPPPPo..",
	"..oPPPPPPPPPPPPPPPsSPPrRrPPPPo..",
	"..oPPPPPPPPPPPPPPPsSPrrPrrPPPo..",
	"..oPPPPPPPPPPPPPPPsSrrPPPrrPPo..",
	"..oPPPPPPPPPPPPPPPsSPPPPPPPPPo..",
	"..oPPPPPPPPPPPPPPPsSPPPPPPPPPo..",
	"..oooooooooooooooooooooooooooo..",
	"................................",
	"................................",
], 32)


def render_faithful_paper(grid, pal, paper):
	"""A 32x grid with 'P' as Faithful 32x's map paper, tinted so its base shade becomes paper."""
	fmap = faithful32.require_image("item/map.png")
	fp = fmap.load()
	k = [paper[i] / F_BASE[i] for i in range(3)]
	img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
	px = img.load()
	for y, row in enumerate(grid):
		for x, ch in enumerate(row):
			if ch == ".":
				continue
			if ch != "P":
				px[x, y] = rgba(pal[ch])
				continue
			c = fp[x, y]
			src = c[:3] if c[3] else F_BASE
			if src in F_EDGE:
				src = F_BASE
			elif src not in F_PAPER:
				sys.exit(f"Faithful 32x map.png has a shade with no mapping: {src}")
			px[x, y] = tuple(min(255, round(src[i] * k[i])) for i in range(3)) + (255,)
	return img


def main():
	out16 = RES / f"assets/{MOD}/textures/item"
	out32 = RES / f"resourcepacks/{MOD}_32x/assets/{MOD}/textures/item"
	out16.mkdir(parents=True, exist_ok=True)
	out32.mkdir(parents=True, exist_ok=True)
	for name, grid, grid32, pal in (
		("relic_map_shred_4", SHRED_4, SHRED_4_32, PAPER),
		("relic_map_shred_9", SHRED_9, SHRED_9_32, OLD),
		("relic_map_shred_whole", WHOLE, WHOLE_32, PAPER),
	):
		render(grid, pal).save(out16 / f"{name}.png")
		render_faithful_paper(grid32, PAL32, pal["3"]).save(out32 / f"{name}.png")
	print("wrote relic map shred textures")


if __name__ == "__main__":
	main()
