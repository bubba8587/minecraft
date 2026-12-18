#!/usr/bin/env python3
"""The Field Guide's pause-menu button, 16x + 32x (specs/field-guide-mod.md "Pause button").

16x: vanilla's recipe book button (gui/sprites/recipe_book/button and button_highlighted, tools/vanilla_jar.py).
32x: Faithful 32x's own recipe book button (tools/faithful32.py, credited in CREDITS.md).
Only the green book is recoloured: each green pixel keeps its brightness and saturation and turns to red (HUE),
so the frame, the pages and the outline stay as they are.

Usage: python3 make_button_textures.py [--out DIR]   (--out: candidates, not the mod)
"""
import argparse
import colorsys
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / "tools"))
import faithful32  # noqa: E402
import vanilla_jar  # noqa: E402

HERE = Path(__file__).resolve().parent
RES = HERE.parent / "src" / "main" / "resources"
OUT16 = RES / "assets" / "bubbas_field_guide" / "textures" / "gui" / "sprites" / "field_guide"
OUT32 = RES / "resourcepacks" / "bubbas_field_guide_32x" / "assets" / "bubbas_field_guide" / "textures" / "gui" / "sprites" / "field_guide"
NAMES = ("button", "button_highlighted")
# Red: a leather-bound red; the green is muted, so the red is pushed more saturated and a little darker, or it reads salmon
HUE = 0.0
SATURATION = 1.45
VALUE = 0.9
# A pixel is the book's green when green leads red and blue by this much (0-255)
GREEN_LEAD = 8


def red(img):
    img = img.convert("RGBA")
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if a and g > r + GREEN_LEAD and g > b + GREEN_LEAD:
                _, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
                nr, ng, nb = colorsys.hsv_to_rgb(HUE, min(1.0, s * SATURATION), v * VALUE)
                px[x, y] = (round(nr * 255), round(ng * 255), round(nb * 255), a)
    return img


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out")
    args = parser.parse_args()
    out16 = Path(args.out) / "16" if args.out else OUT16
    out32 = Path(args.out) / "32" if args.out else OUT32
    out16.mkdir(parents=True, exist_ok=True)
    out32.mkdir(parents=True, exist_ok=True)
    for name in NAMES:
        v = vanilla_jar.open_image(f"assets/minecraft/textures/gui/sprites/recipe_book/{name}.png")
        f = faithful32.open_image(f"gui/sprites/recipe_book/{name}.png")
        if v is None or f is None:
            sys.exit(f"recipe_book/{name}: vanilla or Faithful 32x sprite not found")
        red(v).save(out16 / f"{name}.png")
        red(f).save(out32 / f"{name}.png")
        print(out16 / f"{name}.png", out32 / f"{name}.png")


if __name__ == "__main__":
    main()
