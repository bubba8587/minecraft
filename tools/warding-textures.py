#!/usr/bin/env python3
# dte:B16,C6
"""The Totem of Warding's item texture (Bubba's Totems & Artifacts), 16x and its 32x twin, drawn as its own
32x grid in Faithful 32x's style (specs/textures.md, "No scripted upscales"). Agent-made, listed in docs/art-todo.md
for the owner to redo or tweak; never AI-generated.

  python3 tools/warding-textures.py
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pixelart import check, render  # noqa: E402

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
	"...........abcdddccba...........",
	"...........abcddddcba...........",
	".........ooabcddddcbaoo.........",
	"........o665aabccbaa442o........",
	"........o65564000034321o........",
	"........o55530000002221o........",
	"........o554dd0000dd321o........",
	"........o553dc0000cd221o........",
	"........o443cb0000bc221o........",
	"........oo33b000000b21oo........",
	"..........o4430000331o..........",
	"..........o2333004221o..........",
	".......ooooo33344221ooooo.......",
	".....oo655443332222232222oo.....",
	"....o6654433221aa1222222232o....",
	"....o555443221abca122222221o....",
	"....o55443321abddba12222211o....",
	"....o4444321abcddcba2222111o....",
	".....oo443322bcddcb321111oo.....",
	"......o3333222bccb3221111o......",
	"........o33333433321111o........",
	"........o23333332221111o........",
	"........oo233333222111oo........",
	"..........o3333322111o..........",
	"..........o3333322111o..........",
	"..........o3333322111o..........",
	"...........o32221111o...........",
	"............oooooooo............",
], 32)


def main():
	for n, img in ((16, render(ICON16, PALETTE)), (32, render(ICON32, PALETTE))):
		out = OUT[n]
		out.mkdir(parents=True, exist_ok=True)
		img.save(out / "totem_of_warding.png")
		print("wrote", out / "totem_of_warding.png")


if __name__ == "__main__":
	main()
