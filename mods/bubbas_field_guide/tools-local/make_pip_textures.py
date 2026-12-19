#!/usr/bin/env python3
"""The Field Guide's new-page pip on the pause-menu book button, 16x + 32x (specs/field-guide-mod.md "New-page cue").

A small red dot in vanilla's notification reds (gui/sprites/notification/*, icon/unseen_notification): 7 x 7 at 16x,
14 x 14 drawn at 32x (its own pixel map, not an upscale). Lit from the top left like vanilla's GUI icons.

Usage: python3 make_pip_textures.py [--out DIR]   (--out: candidates, not the mod)
"""
import argparse
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
RES = HERE.parent / "src" / "main" / "resources"
OUT16 = RES / "assets" / "bubbas_field_guide" / "textures" / "gui" / "sprites" / "field_guide"
OUT32 = RES / "resourcepacks" / "bubbas_field_guide_32x" / "assets" / "bubbas_field_guide" / "textures" / "gui" / "sprites" / "field_guide"
NAME = "new_page"
# vanilla's notification reds, edge to highlight
PALETTE = {
	"E": (0x74, 0x0A, 0x0A),
	"D": (0x9D, 0x0D, 0x0D),
	"S": (0xB9, 0x0F, 0x0F),
	"F": (0xD2, 0x23, 0x23),
	"L": (0xF0, 0x5A, 0x5A),
	"H": (0xFF, 0xBC, 0xBC),
}
PIP16 = [
	"..EEE..",
	".EHLFE.",
	"EHLFFSE",
	"ELFFFSE",
	"EFFFSDE",
	".ESSDE.",
	"..EEE..",
]
PIP32 = [
	".....EEEE.....",
	"...EEFFFFEE...",
	"..EFLLFFFFFE..",
	".EFLHHLFFFFSE.",
	".ELHHLFFFFFSE.",
	"EFLHLFFFFFFSSE",
	"EFLLFFFFFFFSSE",
	"EFFFFFFFFFSSSE",
	"EFFFFFFFFSSSDE",
	".EFFFFFFSSSDE.",
	".ESFFSSSSSDDE.",
	"..ESSSSSDDDE..",
	"...EEDDDDEE...",
	".....EEEE.....",
]


def draw(rows):
	size = len(rows)
	assert all(len(r) == size for r in rows), "pixel map must be square"
	img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
	for y, row in enumerate(rows):
		for x, c in enumerate(row):
			if c != ".":
				img.putpixel((x, y), PALETTE[c] + (255,))
	return img


def main():
	parser = argparse.ArgumentParser()
	parser.add_argument("--out")
	args = parser.parse_args()
	out16 = Path(args.out) / "16" if args.out else OUT16
	out32 = Path(args.out) / "32" if args.out else OUT32
	out16.mkdir(parents=True, exist_ok=True)
	out32.mkdir(parents=True, exist_ok=True)
	draw(PIP16).save(out16 / f"{NAME}.png")
	draw(PIP32).save(out32 / f"{NAME}.png")


if __name__ == "__main__":
	main()
