#!/usr/bin/env python3
"""Wanderite item and Block of Wanderite art, 16x + 32x (specs/wanderings/README.md "Wanderite").

16x: vanilla's emerald, from build/mcsrc/26.3/vanilla (tools/mcsrc.py).
32x: Faithful 32x's own emerald (tools/faithful32.py, credited in CREDITS.md).
Shape: the emerald laid on its side (transposed, so the light still falls from the top left) and two pixels
shorter, centred (see DROP). Then recoloured by brightness onto the red ramp,
keeping the source's outline and shading.

Block: the emerald block's texture turned a quarter (transposed, light still from the top left), on the same ramp, against the gem's brightness range so the block keeps its soft shading.

Usage: python3 make_wanderite_textures.py [--ramp jade|turquoise|amber] [--out DIR]   (--out: candidates, not the mod)
"""
import argparse
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / "tools"))
import faithful32  # noqa: E402

HERE = Path(__file__).resolve().parent
RES = HERE.parent / "src" / "main" / "resources"
T16 = RES / "assets" / "bubbas_wanderings" / "textures"
T32 = RES / "resourcepacks" / "bubbas_wanderings_32x" / "assets" / "bubbas_wanderings" / "textures"
A16 = T16 / "item"
A32 = T32 / "item"
VANILLA = ROOT / "build" / "mcsrc" / "26.3" / "vanilla" / "assets" / "minecraft" / "textures"

# Ramps, dark to light.
RAMPS = {
	"red": [(0x2a, 0x04, 0x0a), (0x52, 0x08, 0x12), (0x80, 0x0e, 0x1a), (0xaa, 0x14, 0x22),
			(0xd0, 0x20, 0x2c), (0xec, 0x3a, 0x3e), (0xfb, 0x70, 0x6c), (0xff, 0xc4, 0xbc)],
	"turquoise": [(0x0c, 0x22, 0x38), (0x12, 0x3c, 0x5c), (0x17, 0x5a, 0x7c), (0x1f, 0x7d, 0x98),
			(0x2f, 0xa3, 0xb1), (0x5c, 0xc8, 0xc8), (0x9f, 0xe6, 0xdf), (0xe6, 0xff, 0xfa)],
	"jade": [(0x10, 0x2c, 0x2a), (0x1a, 0x4d, 0x46), (0x25, 0x6e, 0x62), (0x34, 0x90, 0x7c),
			(0x4f, 0xb0, 0x95), (0x7e, 0xcf, 0xb2), (0xb9, 0xec, 0xd5), (0xec, 0xff, 0xf4)],
	"amber": [(0x3a, 0x1c, 0x0c), (0x63, 0x31, 0x12), (0x8f, 0x4c, 0x18), (0xb8, 0x6b, 0x1e),
			(0xd9, 0x8f, 0x2c), (0xef, 0xb6, 0x4a), (0xfb, 0xd9, 0x86), (0xff, 0xf4, 0xcf)],
}


def lum(c):
	return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def span(img):
	px = img.convert("RGBA").load()
	shades = [lum(px[x, y]) for y in range(img.height) for x in range(img.width) if px[x, y][3] > 0]
	return min(shades), max(shades)


def recolor(img, ramp, lohi=None):
	img = img.convert("RGBA")
	out = img.copy()
	px = out.load()
	lo, hi = lohi or span(img)
	for y in range(img.height):
		for x in range(img.width):
			r, g, b, a = px[x, y]
			if a == 0:
				continue
			t = (lum((r, g, b)) - lo) / max(1, hi - lo)
			px[x, y] = ramp[max(0, min(len(ramp) - 1, round(t * (len(ramp) - 1))))] + (a,)
	return out


# Straight-side rows (its length) and middle columns (its width) dropped from the upright emerald, per size, so the
# sideways gem is two pixels shorter at 16x (four at 32x) and its sides come out even for dead-centre placement.
DROP = {16: [7, 8], 32: [13, 14, 15, 16]}
DROP_COLS = {16: [], 32: [15]}


def sideways(img):
	img = img.convert("RGBA")
	n = img.width
	rows = [y for y in range(n) if y not in DROP[n]]
	cols = [x for x in range(n) if x not in DROP_COLS[n]]
	short = Image.new("RGBA", (n, n), (0, 0, 0, 0))
	for i, y in enumerate(rows):
		for j, x in enumerate(cols):
			short.putpixel((j, i), img.getpixel((x, y)))
	side = short.transpose(Image.Transpose.TRANSPOSE)
	box = side.getbbox()
	gem = side.crop(box)
	out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
	out.paste(gem, ((n - gem.width) // 2, (n - gem.height) // 2))
	return out


def main():
	ap = argparse.ArgumentParser()
	ap.add_argument("--ramp", default="red", choices=RAMPS)
	ap.add_argument("--out")
	args = ap.parse_args()
	ramp = RAMPS[args.ramp]
	src16 = sideways(Image.open(VANILLA / "item" / "emerald.png"))
	src32 = faithful32.open_image("item/emerald.png")
	if src32 is None:
		sys.exit("Faithful 32x has no item/emerald.png")
	src32 = sideways(src32)
	blk16 = Image.open(VANILLA / "block" / "emerald_block.png").convert("RGBA").transpose(Image.Transpose.TRANSPOSE)
	blk32 = faithful32.open_image("block/emerald_block.png")
	if blk32 is None:
		sys.exit("Faithful 32x has no block/emerald_block.png")
	blk32 = blk32.convert("RGBA").transpose(Image.Transpose.TRANSPOSE)
	if args.out:
		out = Path(args.out)
		out.mkdir(parents=True, exist_ok=True)
		recolor(src16, ramp).save(out / f"wanderite-{args.ramp}_16.png")
		recolor(src32, ramp).save(out / f"wanderite-{args.ramp}_32.png")
		recolor(blk16, ramp, span(src16)).save(out / f"wanderite_block-{args.ramp}_16.png")
		recolor(blk32, ramp, span(src32)).save(out / f"wanderite_block-{args.ramp}_32.png")
		return
	for d in (T16 / "block", T32 / "block"):
		d.mkdir(parents=True, exist_ok=True)
	recolor(blk16, ramp, span(src16)).save(T16 / "block" / "wanderite_block.png")
	recolor(blk32, ramp, span(src32)).save(T32 / "block" / "wanderite_block.png")
	A16.mkdir(parents=True, exist_ok=True)
	A32.mkdir(parents=True, exist_ok=True)
	recolor(src16, ramp).save(A16 / "wanderite.png")
	recolor(src32, ramp).save(A32 / "wanderite.png")
	print("wrote", A16 / "wanderite.png", "and", A32 / "wanderite.png")


if __name__ == "__main__":
	main()
