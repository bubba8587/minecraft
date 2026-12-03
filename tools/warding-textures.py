#!/usr/bin/env python3
# dte:B16,C6
"""The Totem of Warding's item texture (Bubba's Totems & Artifacts), 16x and its Classic Faithful 32x Jappa twin
(specs/textures.md). Agent-made, listed in docs/art-todo.md for the owner to redo or tweak; never AI-generated.

  python3 tools/warding-textures.py
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pixelart import check, render, render32  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "mods" / "bubbas_totems_artifacts" / "src" / "main" / "resources"
OUT = {16: RES / "assets" / "bubbas_totems_artifacts" / "textures" / "item",
	32: RES / "resourcepacks" / "bubbas_totems_artifacts_32x" / "assets" / "bubbas_totems_artifacts" / "textures" / "item"}

# Silver (cool polished iron/silver), darkest (outline) to lightest, plus deep hood shadow '0'.
STONE = {
	"o": (30, 34, 46),
	"0": (18, 22, 32),
	"1": (62, 68, 86),
	"2": (96, 104, 124),
	"3": (136, 144, 164),
	"4": (176, 184, 202),
	"5": (212, 218, 232),
	"6": (242, 246, 254),
}
# Soul fire, like vanilla's soul fire and soul lantern: deep teal outline to near-white core.
FIRE = {
	"a": (12, 74, 92),
	"b": (24, 152, 170),
	"c": (92, 228, 236),
	"d": (218, 255, 252),
}
PALETTE = {**STONE, **FIRE}

ICON16 = check([
	".......aa.......",
	"......acca......",
	".....abddba.....",
	"....ooaccaoo....",
	"....o640032o....",
	"....o5d00d2o....",
	"....o4c00c1o....",
	".....o1001o.....",
	"...ooo5432ooo...",
	"..o6511cb1132o..",
	"..o541cddb121o..",
	"...o411cb111o...",
	"....o432221o....",
	"....oo3221oo....",
	".....o4321o.....",
	"......oooo......",
])

ICON32 = check([
	"...............aa...............",
	"..............abba..............",
	".............abccba.............",
	"............abcddcba............",
	"...........abcddddcba...........",
	"...........abccddccba...........",
	".........oo1abccccba1oo.........",
	"........o6654abbbba3322o........",
	"........o65420000002321o........",
	"........o54200000000221o........",
	"........o540cd0000dc021o........",
	"........o430cd0000dc011o........",
	"........o430bc0000cb011o........",
	".........oo3000000001oo.........",
	"..........o2110000111o..........",
	"..........o1110000111o..........",
	".......ooo554433222111ooo.......",
	".....oo66544111aa11123322oo.....",
	"....o665544311acca112222211o....",
	"....o55444321acddca12222111o....",
	"....o4443322acddddca2211111o....",
	".....o433321bcddddcb121111o.....",
	".....o3322211bcddcb1111111o.....",
	"......o3222111bccb1111111o......",
	".......o3222111bb1111111o.......",
	"........o32222211111111o........",
	"........oo322221111111oo........",
	".........o544332221111o.........",
	".........o443322211111o.........",
	"..........oo32221111oo..........",
	"............oooooooo............",
	"................................",
], 32)


def main():
	for n, img in ((16, render(ICON16, PALETTE)), (32, render(ICON32, PALETTE))):
		out = OUT[n]
		out.mkdir(parents=True, exist_ok=True)
		img.save(out / "totem_of_warding.png")
		print("wrote", out / "totem_of_warding.png")


if __name__ == "__main__":
	main()
