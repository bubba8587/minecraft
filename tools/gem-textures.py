#!/usr/bin/env python3
# dte:B16,C4
"""Textures for Bubba's Infused Gems, drawn at 16x and 32x (specs/textures.md).

  python3 tools/gem-textures.py

Each gem has two layers:
- grayscale body tinted in game by the effect's potion color (shaded top-left rim to bottom-right rim, clean faceted
  crown + table for finished gems, smooth polished cabochon orb for infused gems);
- untinted shine layer with crisp specular glints. Needs Pillow.
"""
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "mods" / "bubbas_infused_gems" / "src" / "main" / "resources"
OUT = {16: RES / "assets" / "bubbas_infused_gems" / "textures" / "item",
	32: RES / "resourcepacks" / "bubbas_infused_gems_32x" / "assets" / "bubbas_infused_gems" / "textures" / "item"}
LIGHT = (-0.7071, -0.7071)


def inside(poly, x, y):
	c = False
	for i in range(len(poly)):
		(x1, y1), (x2, y2) = poly[i], poly[(i + 1) % len(poly)]
		if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
			c = not c
	return c


def mask(n, test):
	return [[test((x + 0.5) / n, (y + 0.5) / n) for x in range(n)] for y in range(n)]


def edge(m, x, y):
	n = len(m)
	return m[y][x] and any(not (0 <= x + dx < n and 0 <= y + dy < n and m[y + dy][x + dx]) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))


def quant(v, n):
	steps = 7 if n == 16 else 10
	return int(round(max(0.0, min(1.0, v)) * steps) / steps * 255)


def octagon(hw, hh, c):
	return [(0.5 - hw + c, 0.5 - hh), (0.5 + hw - c, 0.5 - hh), (0.5 + hw, 0.5 - hh + c), (0.5 + hw, 0.5 + hh - c),
		(0.5 + hw - c, 0.5 + hh), (0.5 - hw + c, 0.5 + hh), (0.5 - hw, 0.5 + hh - c), (0.5 - hw, 0.5 - hh + c)]


REG = 2 / (2 + 2 ** 0.5)
OUTER = octagon(0.38, 0.38, 0.38 * REG)
TABLE = octagon(0.19, 0.19, 0.19 * REG)


def put(img, x, y, rgba):
	n = img.size[0]
	if 0 <= x < n and 0 <= y < n:
		img.putpixel((x, y), rgba)


def cut_gem(n):
	m = mask(n, lambda u, v: inside(OUTER, u, v))
	body, shine = (Image.new("RGBA", (n, n), (0, 0, 0, 0)) for _ in range(2))
	edges = []
	for i in range(8):
		(x1, y1), (x2, y2) = OUTER[i], OUTER[(i + 1) % 8]
		nx, ny = y2 - y1, x1 - x2
		ln = math.hypot(nx, ny)
		edges.append((nx / ln, ny / ln, (nx * x1 + ny * y1) / ln))
	for y in range(n):
		for x in range(n):
			if not m[y][x]:
				continue
			u, v = (x + 0.5) / n, (y + 0.5) / n
			nx, ny, _ = min(edges, key=lambda e: e[2] - (e[0] * u + e[1] * v))
			lit = LIGHT[0] * nx + LIGHT[1] * ny  # -1..1
			if edge(m, x, y):
				# Shaded jewel rim like vanilla emerald/diamond: medium-dark top-left, deep bottom-right.
				g = quant(0.38 + 0.10 * lit, n)
				body.putpixel((x, y), (g, g, g, 255))
				continue
			if inside(TABLE, u, v):
				shade = 0.90 - 0.34 * ((u - 0.5) + (v - 0.5))
			else:
				# Crown facets stay brighter than the rim (0.50..0.98), never creating dark chips.
				shade = 0.74 + 0.24 * lit
			g = quant(shade, n)
			body.putpixel((x, y), (g, g, g, 255))
	glint(shine, n, 0.39, 0.37)
	return body, shine


def raw_gem(n):
	def test(u, v):
		return (u - 0.5) ** 2 + (v - 0.5) ** 2 <= 0.35 ** 2
	m = mask(n, test)
	body, shine = (Image.new("RGBA", (n, n), (0, 0, 0, 0)) for _ in range(2))
	for y in range(n):
		for x in range(n):
			if not m[y][x]:
				continue
			u, v = (x + 0.5) / n, (y + 0.5) / n
			du, dv = u - 0.5, v - 0.5
			r = max(1e-6, math.hypot(du, dv))
			lit = (LIGHT[0] * du + LIGHT[1] * dv) / r
			if edge(m, x, y):
				g = quant(0.38 + 0.10 * lit, n)
				body.putpixel((x, y), (g, g, g, 255))
				continue
			# Smooth cabochon orb: bright top-left specular dome + subtle translucent bounce at lower right.
			d_hi = math.hypot(u - 0.39, v - 0.39)
			bounce = max(0.0, 0.14 - 0.65 * math.hypot(u - 0.60, v - 0.60))
			shade = 0.96 - 1.05 * d_hi + bounce
			g = quant(max(0.50, shade), n)
			body.putpixel((x, y), (g, g, g, 255))
	glint(shine, n, 0.38, 0.36)
	return body, shine


def glint(img, n, u, v):
	x, y = int(u * n), int(v * n)
	if n == 16:
		pts = [((0, 0), 255), ((1, 0), 210), ((0, 1), 210), ((-1, -1), 150)]
		twinkle = [((0, 0), 190)]
	else:
		pts = [((0, 0), 255), ((1, 0), 255), ((0, 1), 255), ((1, 1), 220), ((2, 0), 160), ((0, 2), 160),
			((-1, -1), 190), ((-2, -2), 130)]
		twinkle = [((0, 0), 220), ((1, 0), 130), ((-1, 0), 130), ((0, 1), 130), ((0, -1), 130)]
	for (dx, dy), a in pts:
		put(img, x + dx, y + dy, (255, 255, 255, a))
	tx, ty = int(0.62 * n), int(0.62 * n)
	for (dx, dy), a in twinkle:
		put(img, tx + dx, ty + dy, (255, 255, 255, a))


def main():
	for n, out in OUT.items():
		out.mkdir(parents=True, exist_ok=True)
		for name, fn in (("gem", cut_gem), ("infused_gem", raw_gem)):
			body, shine = fn(n)
			body.save(out / f"{name}.png")
			shine.save(out / f"{name}_outline.png")
		(out / "gem_highlight.png").unlink(missing_ok=True)
		print(f"wrote {n}x textures to {out.relative_to(ROOT)}")
	icon()


def jewel(rgb, sat=0.55, bright=0.35):
	import colorsys
	h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in rgb))
	s = s if s < 0.08 else s + (1 - s) * sat
	v = v + (1 - v) * bright
	return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h, s, v))


def tint(img, rgb):
	out = img.copy()
	px = out.load()
	for y in range(out.size[1]):
		for x in range(out.size[0]):
			r, g, b, a = px[x, y]
			px[x, y] = (r * rgb[0] // 255, g * rgb[1] // 255, b * rgb[2] // 255, a)
	return out


def icon():
	body, shine = cut_gem(32)
	img = Image.alpha_composite(tint(body, jewel((51, 172, 220))), shine)
	img.resize((128, 128), Image.Resampling.NEAREST).save(RES / "assets" / "bubbas_infused_gems" / "icon.png")


if __name__ == "__main__":
	main()
