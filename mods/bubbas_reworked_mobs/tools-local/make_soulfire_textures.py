# dte:C1,B16
"""Soulfire art (specs/soulfire.md): Soul Blaze Rod, Soul Blaze Powder, Soul Fire Charge.
16x: vanilla's blaze rod, blaze powder and fire charge recoloured to the soul ramp; 32x: Faithful 32x's own
sprites recoloured the same way (credited). No 32x is ever made by scaling a 16x.

Usage: python3 make_soulfire_textures.py [vanilla_textures_dir]
(default: build/mcsrc/<version>/vanilla/assets/minecraft/textures of the main checkout). Faithful 32x comes from
tools/faithful32.py (FAITHFUL32=<zip or folder>, else fetched). Needs Pillow.
"""
import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import make_captain_textures as mc  # noqa: E402
sys.path.insert(0, str(Path(__file__).resolve().parents[3] / "tools"))
import faithful32  # noqa: E402


# --- OKLab / OKLCh ------------------------------------------------------------------------------------------------

def _s2l(c):
	c /= 255
	return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def _l2s(c):
	c = 12.92 * c if c <= 0.0031308 else 1.055 * max(c, 0) ** (1 / 2.4) - 0.055
	return max(0, min(255, round(c * 255)))


def lch(rgb):
	r, g, b = (_s2l(v) for v in rgb[:3])
	l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b
	m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b
	s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b
	l, m, s = (math.copysign(abs(v) ** (1 / 3), v) for v in (l, m, s))
	L = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s
	a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
	bb = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
	return L, math.hypot(a, bb), math.degrees(math.atan2(bb, a)) % 360


def from_lch(L, C, h):
	"""The colour, chroma reduced until it fits sRGB."""
	while True:
		a, b = C * math.cos(math.radians(h)), C * math.sin(math.radians(h))
		l = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3
		m = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3
		s = (L - 0.0894841775 * a - 1.2914855480 * b) ** 3
		v = (4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
			-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
			-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s)
		if C <= 0 or all(-1e-4 <= x <= 1 + 1e-4 for x in v):
			return tuple(_l2s(x) for x in v)
		C -= 0.002


# --- soul recolour -------------------------------------------------------------------------------------------------

def soul(c, chroma=1.0, lift=0.0):
	"""A blaze colour on the soul ramp (the rule behind make_captain_textures.BLAZE_TO_SOUL): same OKLCh lightness
	(plus lift), hue from the soul lantern's blue-violet (h 267) in the darks to soul fire cyan (h 198) from mid-light up."""
	L, C, _ = lch(c)
	L = min(0.97, L + lift)
	t = min(1.0, max(0.0, (L - 0.22) / (0.76 - 0.22)))
	return from_lch(L, C * chroma, 267 - 69 * t)


def cool(c, dark=0.82, chroma=0.022, hue=275):
	"""A warm rock colour as a cool, dark blackstone-like one (fire charge body)."""
	L, C, _ = lch(c)
	return from_lch(L * dark, min(C, chroma), hue)


def recolour(img, fn):
	out = img.convert("RGBA").copy()
	px = out.load()
	memo = {}
	for y in range(out.height):
		for x in range(out.width):
			p = px[x, y]
			if p[3]:
				if p[:3] not in memo:
					memo[p[:3]] = fn(p[:3])
				px[x, y] = memo[p[:3]] + (p[3],)
	return out


def faithful32_open(member):
	"""A Faithful 32x texture as an image; None when it can't be found."""
	return faithful32.open_image(member)


def charge_colour(c):
	"""Fire charge: orange cracks (and the warm glow around them) to bright soul fire, the rock body to dark blackstone."""
	L, C, h = lch(c)
	if C > 0.06 and 25 < h < 115:  # orange / amber cracks and glow
		return soul(c, chroma=1.14, lift=0.14)
	return cool(c, dark=0.72)


# --- main ------------------------------------------------------------------------------------------------------------

def save_pair(img16, img32, rel):
	mc.save(img16, rel)
	mc.save32(img32, rel)


def main():
	v = mc.vanilla_dir()
	cf = faithful32_open
	if cf("item/blaze_rod.png") is None:
		sys.exit("Faithful 32x not found: set FAITHFUL32=<zip or folder>, or check the network")
	for item, ours, fn in (("blaze_rod", "soul_blaze_rod", soul), ("blaze_powder", "soul_blaze_powder", soul),
			("fire_charge", "soul_fire_charge", charge_colour)):
		save_pair(recolour(Image.open(v / f"item/{item}.png"), fn), recolour(cf(f"item/{item}.png"), fn), f"item/{ours}.png")


if __name__ == "__main__":
	main()
