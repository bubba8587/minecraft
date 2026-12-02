#!/usr/bin/env python3
# dte:B16
"""Quartz Shard icon, 16x and 32x (agent-made, docs/art-todo.md): sharp diagonal faceted crystal in vanilla quartz's palette."""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / "tools"))
from pixelart import check, render, render32  # noqa: E402

MOD = Path(__file__).resolve().parents[1] / "src/main/resources"

# Vanilla quartz palette: crisp stone-taupe outline, warm shaded lower facet, radiant pure-white sunlit upper facet.
PALETTE = {
	"o": (96, 80, 76),
	"m": (138, 122, 112),
	"c": (172, 156, 142),
	"d": (200, 188, 174),
	"e": (222, 214, 202),
	"f": (240, 236, 228),
	"w": (254, 253, 250),
}
MATERIAL = {ch: "quartz" for ch in "cdefw"}

# Sharp tapered crystal shard (amethyst_shard silhouette in quartz): 1px point top-right, crisp sunlit vs shaded facet.
ICON = [
	"................",
	".............m..",
	"...........mmwm.",
	"..........mffwm.",
	".........mfwfwm.",
	"........mfwfedo.",
	".......mfwfedco.",
	"......mfwfeedco.",
	".....mfwfeedco..",
	"....mfwfeedco...",
	"...mfffeedco....",
	"..mefeeddco.....",
	"..medddcco......",
	"...mddcoo.......",
	"....oooo........",
	"................",
]


def main():
	check(ICON, 16)
	out16 = MOD / "assets/bubbas_extra_recipes/textures/item/quartz_shard.png"
	out32 = MOD / "resourcepacks/bubbas_extra_recipes_32x/assets/bubbas_extra_recipes/textures/item/quartz_shard.png"
	render(ICON, PALETTE).save(out16)
	render32(ICON, PALETTE, MATERIAL, outline="om", inner={"o": "c", "m": "d"}, bevel=1, cf=True).save(out32)
	print("wrote", out16.name, "at 16x and 32x")


if __name__ == "__main__":
	main()
