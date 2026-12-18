#!/usr/bin/env python3
# dte:B16
"""Small helpers shared by the texture scripts (specs/textures.md): hand-placed pixel grids, drawn once at 16x and
again at 32x (a 32x is never scaled up from the 16x: "No scripted upscales").

A grid is a list of equal-length strings, one character per pixel; '.' is transparent and every other character is a
key into a palette {char: (r, g, b[, a])}. The texture is the grid as drawn. Needs Pillow.
"""
from PIL import Image


def check(grid, width=None):
	w = width or len(grid[0])
	for i, row in enumerate(grid):
		if len(row) != w:
			raise ValueError(f"row {i} is {len(row)} wide, expected {w}: {row!r}")
	return grid


def rgba(c):
	return tuple(c) + (255,) if len(c) == 3 else tuple(c)


def render(grid, pal):
	"""The grid as an image, one pixel per character."""
	check(grid)
	img = Image.new("RGBA", (len(grid[0]), len(grid)), (0, 0, 0, 0))
	px = img.load()
	for y, row in enumerate(grid):
		for x, ch in enumerate(row):
			if ch != ".":
				px[x, y] = rgba(pal[ch])
	return img


def mix(c, t, k):
	"""Blend colour c toward colour t by k (0..1)."""
	return tuple(int(round(c[i] + (t[i] - c[i]) * k)) for i in range(3))


def lighten(c, k):
	return mix(c, (255, 255, 255), k)


def darken(c, k):
	return mix(c, (0, 0, 0), k)


def hash01(x, y, seed=0):
	n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
	n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
	return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def luma(c):
	return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
