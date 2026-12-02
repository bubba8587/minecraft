#!/usr/bin/env python3
# dte:B16
"""Quartz Shard icon, 16x and 32x (agent-made, docs/art-todo.md): sharp diagonal faceted crystal in vanilla quartz's palette."""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / "tools"))
from pixelart import check, render, render32  # noqa: E402

MOD = Path(__file__).resolve().parents[1] / "src/main/resources"

# Vanilla quartz palette with crisp cool-slate shadow facet vs warm ivory mid-plane vs radiant pure-white ridge.
PALETTE = {
	"o": (76, 64, 64),     # deep quartz fracture outline
	"m": (122, 108, 106),  # cool slate upper outline
	"s": (146, 134, 132),  # deep shaded side facet
	"c": (176, 166, 162),  # cool silver-quartz refraction facet
	"d": (204, 194, 184),  # warm shaded quartz body
	"e": (228, 220, 210),  # warm pearlescent cream facet
	"f": (244, 240, 234),  # bright sunlit plane
	"w": (255, 255, 253),  # specular white prism ridge & tip glint
}

# Chiseled broken quartz crystal shard (16x): sleek diagonal prism + smaller secondary crystal tooth matching 32x.
ICON16 = [
	"................",
	"...........mm...",
	"..........mwwm..",
	".........mwffwm.",
	"........mwffedm.",
	".......mwffedco.",
	"......mwfeedco..",
	".....mwfeedco.m.",
	"....mwfeedco.mwo",
	"...mwfeedcomwfeo",
	"..mffeedcomfedco",
	"..mefedcsfeedco.",
	"...medcsddccso..",
	"....moossssoo...",
	"......oooooo....",
	"................",
]

# Native 32x crystal shard: razor-sharp 1px prism ridge, crisp internal cleavage planes, fractured base + secondary crystal tooth.
ICON32 = [
	"................................",
	"................................",
	".......................mmm......",
	"......................mwwwm.....",
	".....................mwwffwm....",
	"....................mwwffwfwm...",
	"...................mwwffffefwm..",
	"..................mwwffffeefdm..",
	".................mwwffffeedcdm..",
	"................mwwffffeedccdo..",
	"...............mwwffffeedccsco..",
	"..............mwwffffeeedccsco..",
	".............mwwffffeeedccssco..",
	"............mwwffffeeedccssco...",
	"...........mwwffffeeeddcssco.mm.",
	"..........mwwffffeeeddcssco.mwwm",
	".........mwwffffeeeddcsscomwwffo",
	"........mwwffffeeeddcsscmoffeedo",
	".......mwwffffeeedccsscmffeedcco",
	"......mwwffffeeedccsssmffeedcsco",
	".....mwwffffeeedccsssmffeedcsso.",
	".....mwffffeeedccsssmffeedcsso..",
	"....mefeeeeeddccsssmffeedcsso...",
	"....meeeedddccssssmeeeddcsso....",
	"....medddccsssssomddcccssso.....",
	".....mddccsssooomddccsssoo......",
	"......mcsssooo..moossssoo.......",
	".......moooo......oooooo........",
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
