#!/usr/bin/env python3
# dte:C6
"""Measure chiselled runes on screen: how much darker (carved) and brighter (lit) each block's runes are, in CIELAB L*.

    python3 mods/bubbas_totems_artifacts/tools-local/rune_contrast.py [screenshot dir]

Reads runes-bare, runes-carved and runes-lit from the client part `runes` (RunesClientGameTest: a 12-column wall seen from
8 blocks back), finds each column's rune pixels where carved differs from bare, and prints the mean L* change per block.
"""
import glob
import os
import sys

from PIL import Image

DIR = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "build", "run", "clientGameTest", "screenshots")
BLOCKS = ["stone_bricks", "deepslate_tiles", "sandstone", "oak_planks", "calcite", "polished_blackstone", "red_sandstone", "bricks",
		"lapis_block", "polished_tuff", "spruce_planks", "white_wool"]


def lightness(rgb):
	def lin(v):
		v /= 255.0
		return v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4
	y = 0.2126 * lin(rgb[0]) + 0.7152 * lin(rgb[1]) + 0.0722 * lin(rgb[2])
	f = y ** (1 / 3) if y > 0.008856 else 7.787 * y + 16 / 116
	return 116 * f - 16


def chroma(rgb):
	"""CIELAB chroma: how colourful."""
	def lin(v):
		v /= 255.0
		return v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4
	r, g, b = (lin(v) for v in rgb)
	x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047
	y = 0.2126 * r + 0.7152 * g + 0.0722 * b
	z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883
	f = lambda t: t ** (1 / 3) if t > 0.008856 else 7.787 * t + 16 / 116
	return ((500 * (f(x) - f(y))) ** 2 + (200 * (f(y) - f(z))) ** 2) ** 0.5


def hue(rgb):
	r, g, b = (v / 255 for v in rgb)
	mx, mn = max(r, g, b), min(r, g, b)
	if mx - mn < 0.02:
		return None
	if mx == r:
		h = (g - b) / (mx - mn) % 6
	elif mx == g:
		h = (b - r) / (mx - mn) + 2
	else:
		h = (r - g) / (mx - mn) + 4
	return h * 60


def shot(name):
	hits = glob.glob(os.path.join(DIR, f"*_{name}.png"))
	if not hits:
		sys.exit(f"no {name} screenshot in {DIR}: run ./gradlew :bubbas_totems_artifacts:runClientGameTest -PclientTests=runes")
	return Image.open(hits[0]).convert("RGB")


def sky(rgb):
	return rgb[2] > rgb[0] + 30 and rgb[2] > 150


def wall(image):
	"""The wall's left and right edges (its first unbroken run, not the held item) and its top, against the sky."""
	w, h = image.size
	y = h // 2 - 5
	xs = [x for x in range(w) if not sky(image.getpixel((x, y)))]
	left = right = xs[0]
	while right < w and not sky(image.getpixel((right, y))):
		right += 1
	mid = (left + right) // 2
	top = next(t for t in range(h) if not sky(image.getpixel((mid, t))))
	return left, right, top


def main():
	bare, carved, lit = shot("runes-bare"), shot("runes-carved"), shot("runes-lit")
	left, right, top = wall(bare)
	step = (right - left) / len(BLOCKS)
	print(f"wall at x {left}-{right}, top y {top}: {step:.1f} px a block")
	# The rune rows: the wall's lower two blocks.
	y0, y1 = int(top + step) + 2, int(top + 3 * step) - 2
	print(f"{'block':22} {'L*':>5} {'carved':>7} {'lit':>6} {'hue shift':>9} {'C* bare':>7} {'carved':>6}  pixels")
	for k, name in enumerate(BLOCKS):
		x0 = int(left + (k + 0.1) * step)
		x1 = int(left + (k + 0.9) * step)
		base, dark, light, hues, cb, cc = [], [], [], [], [], []
		for x in range(x0, x1):
			for y in range(y0, y1):
				b, c, l = bare.getpixel((x, y)), carved.getpixel((x, y)), lit.getpixel((x, y))
				if sum(abs(b[i] - c[i]) for i in range(3)) < 15:
					continue
				base.append(lightness(b))
				dark.append(lightness(c))
				light.append(lightness(l))
				cb.append(chroma(b))
				cc.append(chroma(c))
				hb, hc = hue(b), hue(c)
				if hb is not None and hc is not None:
					hues.append((hc - hb + 180) % 360 - 180)
		if not base:
			print(f"{name:22} no rune pixels found")
			continue
		mean = lambda v: sum(v) / len(v)
		shift = f"{mean(hues):+.0f}" if hues else "grey"
		print(f"{name:22} {mean(base):5.1f} {mean(dark) - mean(base):+7.1f} {mean(light) - mean(base):+6.1f} {shift:>9} {mean(cb):7.1f} {mean(cc):6.1f}  {len(base)}")


main()
