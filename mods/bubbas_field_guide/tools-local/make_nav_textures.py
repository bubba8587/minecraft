#!/usr/bin/env python3
"""The Field Guide's navigation sprites, 16x + 32x (specs/field-guide-mod.md "Navigation").

- bookmark, bookmark_highlighted, bookmark_selected, bookmark_locked: a chapter's cloth tab sticking out of the book's
  outer edge, 24 x 16 GUI pixels; its left 3 tuck under the page. Paper in the book's own colors, the chapter you're in
  in the book button's leather red, a chapter with nothing open in dull gray.
- return, return_highlighted: the history button, a hooked arrow pointing back, 14 x 14, in the palettes of vanilla's
  recipe book page arrows (black edge, white light, gray body, dark shade; blue when hovered).

Each size is drawn from the same shapes at its own resolution (one texel of edge, light and shade at either size, and
a cloth weave the 32x can hold), not upscaled. Usage: python3 make_nav_textures.py [--out DIR]   (--out: candidates)
"""
import argparse
import math
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
RES = HERE.parent / "src" / "main" / "resources"
OUT16 = RES / "assets" / "bubbas_field_guide" / "textures" / "gui" / "sprites" / "field_guide"
OUT32 = RES / "resourcepacks" / "bubbas_field_guide_32x" / "assets" / "bubbas_field_guide" / "textures" / "gui" / "sprites" / "field_guide"

TAB_W, TAB_H = 24, 16
RETURN_W, RETURN_H = 14, 14

# (edge, light, body, shade, weave) per bookmark state
TABS = {
	"bookmark": ((0x3A, 0x2E, 0x26), (0xF1, 0xEA, 0xD8), (0xDD, 0xD3, 0xBC), (0xB4, 0xA6, 0x88), (0xD3, 0xC8, 0xAE)),
	"bookmark_highlighted": ((0xFF, 0xFF, 0xFF), (0xFF, 0xFB, 0xEE), (0xF2, 0xEA, 0xD4), (0xCB, 0xBD, 0x9C), (0xE9, 0xE0, 0xC7)),
	"bookmark_selected": ((0x2A, 0x12, 0x12), (0xD0, 0x5E, 0x52), (0xA8, 0x36, 0x2E), (0x76, 0x22, 0x1E), (0x9A, 0x30, 0x29)),
	"bookmark_locked": ((0x3E, 0x3A, 0x33), (0x9E, 0x98, 0x8A), (0x86, 0x80, 0x73), (0x6A, 0x65, 0x5B), (0x7E, 0x78, 0x6C)),
}
# The 16x return arrow, drawn by hand (A edge, B light, C body, D shade): at 14 pixels the shapes below come out ragged
RETURN16 = [
	"..............",
	"...A..........",
	"..ABAAAAAAAA..",
	".ABBBBBBBBBBA.",
	"ABCCCCCCCCCCBA",
	".ACCDDDDDDCCDA",
	"..ADAAAAAABCDA",
	"...A.....ABCDA",
	".........ABCDA",
	".....AAAAABCDA",
	"....ABBBBBCCDA",
	"....ADDDDDDDA.",
	".....AAAAAAA..",
	"..............",
]
# vanilla's recipe book page arrows: edge, light, body, shade
ARROWS = {
	"return": ((0, 0, 0), (255, 255, 255), (139, 139, 139), (55, 55, 55)),
	"return_highlighted": ((0, 7, 62), (255, 255, 255), (136, 146, 201), (52, 62, 117)),
}


def tab_mask(k: int) -> set[tuple[int, int]]:
	"""The tab's cloth at k texels per GUI pixel: a strip open at the left, its right end rounded."""
	w, h = TAB_W * k, TAB_H * k
	r = 3.5 * k
	inside = set()
	for y in range(h):
		for x in range(w):
			cx, cy = x + 0.5, y + 0.5
			if cx > w - r and (cy < r or cy > h - r):
				ey = r if cy < r else h - r
				if math.hypot(cx - (w - r), cy - ey) > r:
					continue
			inside.add((x, y))
	return inside


def return_mask(k: int) -> set[tuple[int, int]]:
	"""A hooked arrow at k texels per GUI pixel: a head pointing left on a shaft that curls round on the right."""
	w, h = RETURN_W * k, RETURN_H * k
	band = 4.0 * k
	ro = 5.5 * k
	ri = ro - band
	cx, cy = w - ro - 0.5 * k, 2.5 * k + ro
	mid = cy - ro + band / 2
	inside = set()
	for y in range(h):
		for x in range(w):
			px, py = x + 0.5, y + 0.5
			d = math.hypot(px - cx, py - cy)
			hook = px >= cx and ri <= d <= ro
			top = 5.0 * k <= px < cx and cy - ro <= py < cy - ri
			tail = 5.5 * k <= px < cx and cy + ri < py <= cy + ro
			head = 0.5 * k <= px < 6.0 * k and abs(py - mid) <= min(4.5 * k, (px - 0.5 * k) * 0.9 + 0.3 * k)
			if hook or top or tail or head:
				inside.add((x, y))
	return inside


def shade(mask: set[tuple[int, int]], size: tuple[int, int], colors, open_left: bool = False, weave: bool = False) -> Image.Image:
	"""Edge round the shape, light on its top and left inner edge, shade on its bottom and right, body inside."""
	edge, light, body, dark = colors[:4]
	img = Image.new("RGBA", size, (0, 0, 0, 0))
	w, h = size

	def solid(x, y):
		return (x, y) in mask or (open_left and x < 0 and 0 <= y < h and (0, y) in mask)

	for (x, y) in mask:
		n = [solid(x + dx, y + dy) for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1))]
		if not all(n):
			c = edge
		elif not solid(x, y - 2) or not solid(x - 2, y) and not open_left:
			c = light
		elif not solid(x, y + 2) or not solid(x + 2, y):
			c = dark
		elif weave and (x + y) % 2 == 0 and (x // 2 + y // 2) % 2 == 0:
			c = colors[4]
		else:
			c = body
		img.putpixel((x, y), c + (255,))
	return img


def draw_all(out16: Path, out32: Path) -> None:
	for k, out in ((1, out16), (2, out32)):
		out.mkdir(parents=True, exist_ok=True)
		tab = tab_mask(k)
		for name, colors in TABS.items():
			shade(tab, (TAB_W * k, TAB_H * k), colors, open_left=True, weave=k == 2).save(out / f"{name}.png")
		arrow = return_mask(k)
		for name, colors in ARROWS.items():
			img = by_hand(RETURN16, colors) if k == 1 else shade(arrow, (RETURN_W * k, RETURN_H * k), colors)
			img.save(out / f"{name}.png")


def by_hand(rows, colors) -> Image.Image:
	img = Image.new("RGBA", (len(rows[0]), len(rows)), (0, 0, 0, 0))
	for y, row in enumerate(rows):
		for x, c in enumerate(row):
			if c != ".":
				img.putpixel((x, y), colors["ABCD".index(c)] + (255,))
	return img


def main():
	parser = argparse.ArgumentParser()
	parser.add_argument("--out")
	args = parser.parse_args()
	draw_all(Path(args.out) / "16" if args.out else OUT16, Path(args.out) / "32" if args.out else OUT32)


if __name__ == "__main__":
	main()
