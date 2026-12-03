#!/usr/bin/env python3
# dte:B16
"""Quartz Shard icon, 16x and 32x (agent-made, docs/art-todo.md): nugget-sized angular crystal chip matching vanilla quartz."""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / "tools"))
from pixelart import check, render  # noqa: E402

MOD = Path(__file__).resolve().parents[1] / "src/main/resources"

# Exact warm taupe-brown / cream-ivory mineral palette from vanilla item/quartz.png,
# with crisp 3-plane crystalline contrast between sunlit left face and warm-tan shadow facet.
PALETTE = {
	"o": (104, 86, 82),    # deep warm taupe fracture outline (shadow side & snapped base)
	"m": (137, 123, 115),  # vanilla quartz mid-taupe outline (lit upper-left edges)
	"k": (156, 138, 124),  # deep warm-tan crystal shadow facet
	"s": (182, 164, 145),  # vanilla quartz shaded tan right facet
	"d": (210, 198, 182),  # warm parchment mid-plane
	"e": (229, 223, 214),  # vanilla quartz warm ivory body
	"f": (240, 236, 230),  # bright sunlit crystal face
	"w": (253, 251, 248),  # crisp specular crystal ridge & apex
}

# Nugget-sized angular quartz crystal chip (7x10 px centered in 16x16, matching vanilla quartz facets & gold_nugget scale).
ICON16 = [
	"................",
	"................",
	"................",
	".........m......",
	"........mwm.....",
	".......mwfso....",
	"......mwfdso....",
	".....mwfedso....",
	".....mffedko....",
	".....mefddko....",
	".....medsko.....",
	"......msko......",
	".......oo.......",
	"................",
	"................",
	"................",
]

# Native 32x nugget-sized quartz crystal chip (13x20 px): sharp geometric prism apex, crisp 3-plane cleavage ridge, fractured base.
ICON32 = [
	"................................",
	"................................",
	"................................",
	"................................",
	"................................",
	"................................",
	"..................mm............",
	".................mwwm...........",
	"................mwwfwm..........",
	"...............mwwffeso.........",
	"..............mwwffedso.........",
	".............mwwffeedso.........",
	"............mwwffeedsko.........",
	"...........mwwffeeedsko.........",
	"..........mwwffeeeddsko.........",
	"..........mwffffeeedsko.........",
	"..........mwfffeeeddsko.........",
	"..........mffffeedddkko.........",
	"..........mefffeedddkko.........",
	"..........meefeedddskko.........",
	"..........meeeedddsskko.........",
	"...........meddddsskoo..........",
	"............mdddsskoo...........",
	".............moskkoo............",
	"..............moooo.............",
	"...............ooo..............",
	"................................",
	"................................",
	"................................",
	"................................",
	"................................",
	"................................",
]


def main():
	check(ICON16, 16)
	check(ICON32, 32)
	out16 = MOD / "assets/bubbas_extra_recipes/textures/item/quartz_shard.png"
	out32 = MOD / "resourcepacks/bubbas_extra_recipes_32x/assets/bubbas_extra_recipes/textures/item/quartz_shard.png"
	render(ICON16, PALETTE).save(out16)
	render(ICON32, PALETTE).save(out32)
	print("wrote", out16.name, "at 16x and 32x")


if __name__ == "__main__":
	main()
