#!/usr/bin/env python3
# dte:B16
"""Faithful 32x surfaces for the golem texture scripts (specs/textures.md, "No scripted upscales").

Material: a Faithful 32x block texture used as a surface at 32x. at(x, y, colour) gives the colour carrying the
texture's own light and dark pixels, pulled toward the texture's own hue by `mix`, so a face painted in the 16x ramp
reads as Faithful 32x's block. egg_mask / egg_shade draw a spawn-egg body at 32x: an egg silhouette lit from the top
left with a smooth gradient and a dark rim, as Faithful 32x's eggs are.
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / "tools"))
import faithful32  # noqa: E402

SOURCES = []


def luma(c):
	return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def clamp(c):
	return tuple(max(0, min(255, int(round(v)))) for v in c)


def lerp(a, b, t):
	return tuple(x + (y - x) * t for x, y in zip(a[:3], b[:3]))


def ramp_at(ramp, i):
	"""Colour at a fractional index of a ramp (darkest first)."""
	i = max(0.0, min(len(ramp) - 1.0, i))
	k = int(i)
	return clamp(lerp(ramp[k], ramp[min(k + 1, len(ramp) - 1)], i - k))


class Material:
	"""A Faithful 32x texture as surface grain."""

	def __init__(self, rel, crop=None, contrast=1.0, mix=0.0, lo=0.55, hi=1.8, frame=True):
		img = faithful32.require_image(rel)
		if crop is None and frame:
			crop = (0, 0, img.width, img.width)
		if crop is not None:
			img = img.crop(crop)
		self.w, self.h = img.size
		px = img.load()
		self.px = [[px[x, y] for x in range(self.w)] for y in range(self.h)]
		vis = [p for row in self.px for p in row if p[3] > 0]
		self.mean = sum(luma(p) for p in vis) / len(vis)
		self.contrast, self.mix, self.lo, self.hi = contrast, mix, lo, hi
		if rel not in SOURCES:
			SOURCES.append(rel)

	def texel(self, x, y):
		return self.px[y % self.h][x % self.w]

	def detail(self, x, y):
		p = self.texel(x, y)
		if p[3] == 0:
			return 1.0
		return max(self.lo, min(self.hi, (max(1.0, luma(p)) / self.mean) ** self.contrast))

	def at(self, x, y, c):
		p = self.texel(x, y)
		if p[3] == 0:
			return tuple(c[:3])
		d = self.detail(x, y)
		out = [v * d for v in c[:3]]
		if self.mix:
			k = max(1.0, luma(c)) / self.mean
			out = [(1 - self.mix) * v + self.mix * q * k for v, q in zip(out, p[:3])]
		return clamp(out)


def egg_mask(cx, top, bottom, half_w, waist=0.12, p_top=2.0, p_bottom=2.6):
	"""Egg silhouette at 32x as a set of (x, y): widest a little below the middle, rounder at the top."""
	mid = (top + bottom) / 2
	half_h = (bottom - top) / 2
	out = set()
	for y in range(32):
		v = (y + 0.5 - mid) / half_h
		if v < waist:
			t = (waist - v) / (1 + waist)
			p = p_top
		else:
			t = (v - waist) / (1 - waist)
			p = p_bottom
		if t >= 1:
			continue
		hw = half_w * (1 - t ** p) ** (1 / p)
		for x in range(32):
			if abs(x + 0.5 - cx) <= hw:
				out.add((x, y))
	return out


def edge(mask, x, y):
	return any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))


def egg_shade(mask, ramp, lo=0.6, hi=None, light=(-0.5, -0.65, 0.6), outline=None):
	"""{(x, y): fractional ramp index}: lit from the top left, a dark rim (darkest along the bottom right) on the
	edge of outline (default: the mask itself)."""
	if outline is None:
		outline = mask
	if hi is None:
		hi = len(ramp) - 1.0
	xs = [x for x, _ in mask]
	ys = [y for _, y in mask]
	cx, cy = (min(xs) + max(xs) + 1) / 2, (min(ys) + max(ys) + 1) / 2
	rx, ry = (max(xs) - min(xs) + 1) / 2, (max(ys) - min(ys) + 1) / 2
	ln = math.sqrt(sum(c * c for c in light))
	L = [c / ln for c in light]
	out = {}
	for x, y in mask:
		u, v = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
		nz = math.sqrt(max(0.0, 1 - u * u - v * v))
		lam = max(0.0, u * L[0] + v * L[1] + nz * L[2])
		i = lo + (hi - lo) * lam ** 1.3
		if edge(outline, x, y):
			i = 0.0 if u + v > -0.2 else min(i, 1.0)
		out[(x, y)] = i
	return out


def trace_mask(cells, size=16, centre=4.0):
	"""A 16x shape {(x, y)} traced at 32x: the outline's stair-steps become smooth curves (the 16x occupancy is
	softened with a [1, centre, 1] kernel, read at each 32x pixel centre and cut at one half), thin parts kept."""
	k = (1.0, centre, 1.0)
	n = sum(k)
	occ = [[1.0 if (x, y) in cells else 0.0 for x in range(size)] for y in range(size)]
	at = lambda g, x, y: g[y][x] if 0 <= x < size and 0 <= y < size else 0.0
	row = [[sum(k[i + 1] * at(occ, x + i, y) for i in (-1, 0, 1)) / n for x in range(size)] for y in range(size)]
	soft = [[sum(k[i + 1] * at(row, x, y + i) for i in (-1, 0, 1)) / n for x in range(size)] for y in range(size)]
	out = set()
	for y in range(size * 2):
		for x in range(size * 2):
			fx, fy = (x + 0.5) / 2 - 0.5, (y + 0.5) / 2 - 0.5
			x0, y0 = math.floor(fx), math.floor(fy)
			tx, ty = fx - x0, fy - y0
			v = (at(soft, x0, y0) * (1 - tx) * (1 - ty) + at(soft, x0 + 1, y0) * tx * (1 - ty)
				+ at(soft, x0, y0 + 1) * (1 - tx) * ty + at(soft, x0 + 1, y0 + 1) * tx * ty)
			if v >= 0.5 - 1e-9:
				out.add((x, y))
	return out


def cells_of(rows, chars=None):
	"""{(x, y)} of a 16x grid's cells that are not "." (or are in chars)."""
	return {(x, y) for y, r in enumerate(rows) for x, ch in enumerate(r) if (ch in chars if chars else ch != ".")}
