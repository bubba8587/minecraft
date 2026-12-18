#!/usr/bin/env python3
# dte:B16,C6
"""The Relic Map Shred's item textures, 16x and 32x, each drawn by hand at its own size (agent-made, docs/art-todo.md).

  python3 mods/bubbas_totems_artifacts/tools-local/make_relic_textures.py
"""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent.parent.parent / "tools"))
from pixelart import check, render  # noqa: E402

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
# 32x only: c paper fleck and fold, w deep water, G land shadow, h land highlight.
EXTRA_32 = {"c": (216, 198, 154), "w": (60, 96, 136), "G": (80, 108, 52), "h": (138, 168, 96)}
OLD_EXTRA_32 = {**EXTRA_32, "c": (206, 180, 122)}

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


SHRED_4_32 = check([
	"................................",
	"................................",
	"...ooooooooooooooooooooo........",
	"..o333333333333c33333322o.......",
	"..o333bbbbbb333ii333c333coo.....",
	"..o33bBBBbbbb333ii333c3333co....",
	"..o33bBbbbBBb3333ii333c33322oo..",
	"..o33bbbbbbbb3333333333333333co.",
	"..o33bbBBbbhg333333ii33333332o..",
	"..o33bbbbbhhgg333333ii3333332co.",
	"..o33wwwwhhggggg33333ii333333co.",
	"..o3333hhgggggGG3333333333332o..",
	"..o33333hgggggGG333333ii33c22o..",
	"..o333333gggggGG3333333ii332o...",
	"..o3333333ggggGG33c3333ii332o...",
	"..o33333333ggGGG3333333333322o..",
	"..o333333333gGG33333333ii3333co.",
	"..o33333333333333333333ii33332o.",
	"..o3c3ii33333333333333ii33332co.",
	"..o3333ii333c3333333333333332o..",
	"..o33333333333333333ii333c332o..",
	"..o3333333iii3333iii33333322o...",
	"..o333333333iii333333333332o....",
	"..o33333333333333c33333332o.....",
	"..o333333c33333333322222oo......",
	"..o2233333333333333222oo........",
	"..o2222222oo222333322o..........",
	"..o1222222..o2223322o...........",
	"..o121112o..o12222oo............",
	"..o11o1oo...o1122o..............",
	"...oo.oo.....o11o...............",
	"..............oo................",
], 32)

SHRED_9_32 = check([
	"................................",
	"................................",
	"................................",
	"................................",
	"........ooo.........ooo.........",
	".......o232o......oo232oo.......",
	"......o23332oo...o2333332o......",
	".....o233c3332oco2333c3332o.....",
	".....o2333c3332o23333333332o....",
	"....o23333ii3333333333hg322o....",
	"....o23333ii33333333hhgg332o....",
	"...o2333333ii333333hhggG322o....",
	"..o233333333333333hggggGc32o....",
	"..o2333c333ii33333hgggGG3322o...",
	"...o23333333ii3333ggggG33332o...",
	"....o2333333iic3333gggG333322o..",
	"....o233333333333333gGG333332o..",
	"....o23333333ii33333GG3333322o..",
	".....o233c3333ii333333333c332o..",
	".....o23333333ii3333333333322o..",
	"....o23333333333c333rR333Rr32o..",
	"....o233c333333ii3333rR3Rr322o..",
	"...o233333333333ii3333rRr3332o..",
	"..o223323323323323323rR3Rr322o..",
	"..o2312332332332332crR332Rr2o...",
	"...o221122222222222222222222o...",
	"....oo221112222222222222oooo....",
	"......oo2211222222222ooo........",
	"........ooo122222oooo...........",
	"...........o1122o...............",
	"............oooo................",
	"................................",
], 32)

WHOLE_32 = check([
	"................................",
	"................................",
	"...oooooooooooooooooooooooooo...",
	"..o333333333333333sc333333332o..",
	"..o33bbbbbb3333333sc3ii3c3332o..",
	"..o3bBBBbbbb333333sc33ii33322o..",
	"..o3bBbbbBBb3c3333sc333ii3332o..",
	"..o3bbBBbbhg333333sc333333332o..",
	"..o3bbbbbhhgg33333sc3333ii332o..",
	"..o3wwwwhhggggG333sc33333ii22o..",
	"..o333hgggggGG3333sc333333ii2o..",
	"..o33333gggGGG3333sc333333332o..",
	"..osssssssssssssss1sssssssssso..",
	"..occcccccccccccccscccccccc22o..",
	"..o333333333333333sc333hhg332o..",
	"..o3ii333333333333sc33hhgggg2o..",
	"..o33ii33333333333sc3hgggggGgo..",
	"..o333ii3333333c33sc33gggGGG2o..",
	"..o333333333333333sc33ggGGG32o..",
	"..o3333ii333333333sc333GGG332o..",
	"..o33333ii33333333scrR333Rr32o..",
	"..o3c3333ii3333333sc3rR3Rr322o..",
	"..o333333333iii333sc33rRr3332o..",
	"..o33333333iii33iiic3rR3Rr332o..",
	"..o333333333333ii3scrR333Rr32o..",
	"..o333333333333333sc333333322o..",
	"..o23323323323c233sc323323322o..",
	"..o122222222222222s2222222222o..",
	"..o111222212222122s2122221222o..",
	"...oooooooooooooooooooooooooo...",
	"................................",
	"................................",
], 32)


def main():
	out16 = RES / f"assets/{MOD}/textures/item"
	out32 = RES / f"resourcepacks/{MOD}_32x/assets/{MOD}/textures/item"
	out16.mkdir(parents=True, exist_ok=True)
	out32.mkdir(parents=True, exist_ok=True)
	for name, grid, grid32, pal, extra in (
		("relic_map_shred_4", SHRED_4, SHRED_4_32, PAPER, EXTRA_32),
		("relic_map_shred_9", SHRED_9, SHRED_9_32, OLD, OLD_EXTRA_32),
		("relic_map_shred_whole", WHOLE, WHOLE_32, PAPER, EXTRA_32),
	):
		render(grid, pal).save(out16 / f"{name}.png")
		render(grid32, {**pal, **extra}).save(out32 / f"{name}.png")
	print("wrote relic map shred textures")


if __name__ == "__main__":
	main()
