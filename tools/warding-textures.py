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

# Silver (cool polished iron), darkest (outline) to lightest. Shared with the statue.
STONE = {
	"o": (42, 46, 60),
	"1": (70, 76, 94),
	"2": (106, 114, 134),
	"3": (146, 154, 172),
	"4": (182, 190, 206),
	"5": (214, 220, 232),
	"6": (242, 246, 252),
}
# Soul fire, like vanilla's soul fire and soul lantern: deep teal outline to near-white core.
FIRE = {
	"a": (12, 74, 92),
	"b": (24, 146, 164),
	"c": (88, 220, 228),
	"d": (208, 255, 248),
}
PALETTE = {**STONE, **FIRE}
MATERIAL = {**{k: "stone" for k in STONE if k != "o"}, **{k: "fire" for k in FIRE if k != "a"}}

ICON = check([
	".......aa.......",
	"......abca......",
	".....abddb......",
	".....acddc......",
	"....oabddbao....",
	"...o56544432o...",
	"...o51b11b12o...",
	"...o41c11c11o...",
	".oooo5432221oooo",
	"o566543bb322221o",
	"o45443acdc32111o",
	".oooo43bb211oooo",
	"....o11bc11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])


def main():
	for n, out in OUT.items():
		out.mkdir(parents=True, exist_ok=True)
		if n == 16:
			img = render(ICON, PALETTE)
		else:
			img = render32(ICON, PALETTE, MATERIAL, outline="oa", inner={"o": "1", "a": "b"}, bevel=1, seed=7, cf=True)
		img.save(out / "totem_of_warding.png")
		print("wrote", out / "totem_of_warding.png")


if __name__ == "__main__":
	main()
