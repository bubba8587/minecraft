#!/usr/bin/env python3
# dte:B16
"""The Glider's textures: the item icon and the worn wings (agent-made, listed in docs/art-todo.md; built on
vanilla's and Faithful 32x's elytra, credited in CREDITS.md). Needs Pillow.

  python mods/bubbas_extra_recipes/tools-local/make_glider_textures.py [vanilla_textures_dir]

Each texture is drawn from rules in 16x pixel units, evaluated at each pixel of the 16x grid and of the 32x grid,
so the 32x has its own finer lines (no upscale). Vanilla's elytra (16x) and Faithful 32x's elytra (32x) give the
silhouette and the membrane's grain; the materials take vanilla's own colours (bamboo, phantom membrane, feather,
diamond).
- Wings (64x32 sheet, ElytraModel: a 10x20x2 box at 22,0, drawn 1 pixel inflated, every face seen from both
  sides): the back face (u 36-46) is the glider seen from behind or above: a bamboo spar down its leading edge, a
  bamboo crossbar at the shoulder with a diamond clasp at the hinge, two reed battens fanning out over phantom
  membrane with a darker hem on the trailing edge, and a fringe of feathers at the wingtip. The spar's outer side
  (u 35) and the shoulder-end cap over spar and crossbar are painted on the back half of the box only, as vanilla's
  elytra does, so it stays slim. The trailing edge's side (u 22) and the wingtip cap (u 34-44, v 0-2) are left
  clear, so the membrane reads as a thin sheet and no plate floats at the tip.
- Icon: vanilla's elytra icon silhouette: bamboo yoke with a diamond clasp, jointed bamboo leading edges (node rings
  like the worn spar's), a reed batten across each wing, a lavender hem on the trailing edges, membrane inside and
  feather tips. The broken icon (shown at 1 durability, like the elytra's)
  is the same rules over vanilla's torn elytra_broken silhouette.
"""
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import faithful32  # noqa: E402

RES = HERE.parent / "src/main/resources"
TEX16 = RES / "assets/bubbas_extra_recipes/textures"
TEX32 = RES / "resourcepacks/bubbas_extra_recipes_32x/assets/bubbas_extra_recipes/textures"
WINGS = "entity/equipment/wings"


def hx(s):
	return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


# Material ramps: vanilla's own colours (item/bamboo + block/bamboo_stalk, item/phantom_membrane, item/feather,
# item/diamond), dark to light.
BAMBOO = ["3d5a1f", "466d0c", "507516", "599003", "5e8a24", "609816", "79a842", "8dc24f"]
MEMBRANE = ["6f516c", "7e627b", "826d72", "8e7f7a", "9c8a83", "a99b87", "c3b9a1", "dcd9c0"]
FEATHER = ["969696", "bebebe", "d3d3d3", "ffffff"]
DIAMOND = ["11727a", "1c919a", "1aaaa7", "20c5b5", "4aedd9", "a1fbe8"]


# --- OKLab -----------------------------------------------------------------------------------------------------

def _lin(c):
	c /= 255.0
	return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def _gam(c):
	c = c * 12.92 if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055
	return max(0, min(255, round(c * 255)))


def oklab(rgb):
	r, g, b = (_lin(v) for v in rgb[:3])
	l = (0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b) ** (1 / 3)
	m = (0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b) ** (1 / 3)
	s = (0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b) ** (1 / 3)
	return (0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s, 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
			0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s)


def from_oklab(lab):
	L, a, b = lab
	l = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3
	m = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3
	s = (L - 0.0894841775 * a - 1.2914855480 * b) ** 3
	return (_gam(4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s), _gam(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s),
			_gam(-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s))


def on_ramp(t, ramp):
	"""The colour at position t (0 darkest .. 1 lightest) along a ramp, by OKLab lightness between its two
	neighbouring colours."""
	labs = sorted((oklab(hx(c)) for c in ramp), key=lambda p: p[0])
	L = labs[0][0] + max(0.0, min(1.0, t)) * (labs[-1][0] - labs[0][0])
	for lo, hi in zip(labs, labs[1:]):
		if lo[0] <= L <= hi[0]:
			k = 0.0 if hi[0] == lo[0] else (L - lo[0]) / (hi[0] - lo[0])
			return from_oklab(tuple(lo[i] + (hi[i] - lo[i]) * k for i in range(3)))
	return from_oklab(labs[-1])


# --- Drawing helpers --------------------------------------------------------------------------------------------

def grain(img, box):
	"""Lightness of each opaque pixel of img inside box (x0, y0, x1, y1), scaled 0..1 over that box."""
	a = img.convert("RGBA").load()
	vals = {(x, y): oklab(a[x, y])[0] for y in range(box[1], box[3]) for x in range(box[0], box[2]) if a[x, y][3]}
	lo, hi = min(vals.values()), max(vals.values())
	return lambda x, y: (vals[(x, y)] - lo) / (hi - lo) if (x, y) in vals else 0.5


def on_line(x, y, p, q, s):
	"""Whether the pixel centred at (x, y) (16x units) lies on the thin 8-connected line p-q at scale s."""
	dx, dy = q[0] - p[0], q[1] - p[1]
	ln = (dx * dx + dy * dy) ** 0.5
	k = ((x - p[0]) * dx + (y - p[1]) * dy) / (ln * ln)
	if k < 0 or k > 1:
		return False
	d = abs((x - p[0]) * dy - (y - p[1]) * dx) / ln
	return d * s < 0.5 * max(abs(dx), abs(dy)) / ln + 1e-6


# --- Wings -----------------------------------------------------------------------------------------------------

SPAR_END = 14.0  # the spar runs down the leading edge from the shoulder to here (back-face v, 16x units)
FEATHERS = 15.5  # the feather fringe starts about here
RIBS = [((1.0, 1.0), (9.6, 8.6)), ((1.0, 1.0), (6.2, 15.0))]  # reed battens from the hinge, back-face (u, v)


def wings(src):
	s = src.width // 64
	src = src.convert("RGBA")
	sa = src.load()
	g = grain(src, (36 * s, 2 * s, 46 * s, 22 * s))
	out = Image.new("RGBA", src.size, (0, 0, 0, 0))
	px = out.load()
	U = lambda x: (x + 0.5) / s
	face = lambda x, y: 36 * s <= x < 46 * s and 2 * s <= y < 22 * s and (sa[x, y][3] > 0 or (U(x) < 37 and U(y) < 2 + SPAR_END))
	sub = lambda u: (u * s) % 1  # position across a 16x pixel at 32x: 0.25 or 0.75; 0.5 at 16x
	bam = lambda t: on_ramp(t, BAMBOO)
	for y in range(out.height):
		for x in range(out.width):
			u, v = U(x), U(y)
			c = None
			if 36 <= u < 46 and 2 <= v < 22:
				if face(x, y):
					c = back_face(x, y, u - 36, v - 2, s, face, g)
			elif 35 <= u < 36 and 2 <= v < 2 + SPAR_END:
				c = bam(0.08 if node(v - 2, s) else (0.3 if s == 1 or u < 35.5 else 0.42))  # the spar's outer side
			elif 24 <= u < 34 and 0 <= v < 1:
				if u >= 33:
					c = on_ramp(0.85, BAMBOO)  # the spar's cut end
				elif u >= 28:
					c = bam(0.62)  # the crossbar's top
			if c:
				px[x, y] = tuple(c) + (255,)
	return out


def node(v, s):
	"""A bamboo node ring across the spar (back-face v)."""
	return any(n <= v < n + 1.0 / s for n in (4.5, 9.5))


def back_face(x, y, u, v, s, face, g):
	bam = lambda t: on_ramp(t, BAMBOO)
	mem = lambda t: on_ramp(t, MEMBRANE)
	if u < 1 and v < 1:
		return on_ramp(0.75 if (s == 1 or (u < 0.5) != (v < 0.5)) else 0.45, DIAMOND) if s == 1 or u + v < 1.5 else on_ramp(0.3, DIAMOND)
	if u < 1 and v < SPAR_END:
		if node(v, s):
			return bam(0.08)
		if any(n + 1.0 / s <= v < n + 2.0 / s for n in (4.5, 9.5)):
			return bam(0.95)
		return bam(0.5 if s == 1 else (0.35 if u < 0.5 else 0.72))
	if v < 1:
		return bam(0.55 if s == 1 else (0.7 if v < 0.5 else 0.38))
	tip = FEATHERS + (1.0 if int(u // 3) % 2 else 0.0) - 0.15 * u
	if v >= tip:
		return feather(u, v, s)
	for p, q in RIBS:
		if on_line(u, v, p, q, s):
			return bam(0.82)
	shade = 0.62 + 0.28 * (g(x, y) - 0.5) - 0.12 * max(0.0, 1 - v / 6)
	if s > 1 and any(on_line(u, v - 1.0 / s, p, q, s) for p, q in RIBS):
		shade -= 0.16  # the batten's shadow
	right = not face(x + 1, y) or not face(x + 1, y - 1) or not face(x, y - 1)
	if right and u > 1:
		shade = 0.12  # the hem on the trailing edge
	return mem(shade)


def feather(u, v, s):
	"""Feathers 3 units wide, leaning toward the tip: white vane, grey vane, a dark gap."""
	k = (u - 0.25 * (v - FEATHERS)) % 3
	if k < 1.0:
		t = 1.0
	elif k < 2.0:
		t = 0.72
	else:
		t = 0.3 if s == 1 or k >= 2.5 else 0.55
	if s == 2 and 0.5 <= k < 1.0:
		t = 0.88
	return on_ramp(t, FEATHER)


# --- Icon ------------------------------------------------------------------------------------------------------

ICON_NODES = (4.0, 8.0)  # bamboo node rings down the icon's spars (v), like the worn spar's
ICON_BATTEN = ((6.0, 2.5), (3.2, 10.5))  # a reed batten from the yoke toward the tip, (u from the outer edge, v)


def icon(src):
	s = src.width // 16
	src = src.convert("RGBA")
	a = src.load()
	g = grain(src, (0, 0, src.width, src.height))
	out = Image.new("RGBA", src.size, (0, 0, 0, 0))
	px = out.load()
	op = lambda x, y: 0 <= x < src.width and 0 <= y < src.height and a[x, y][3] > 0
	rows = [y for y in range(src.height) if any(a[x, y][3] for x in range(src.width))]
	top = min(rows)
	for y in range(src.height):
		for x in range(src.width):
			if not op(x, y):
				continue
			left = x < src.width / 2
			u, v = (x + 0.5) / s, (y + 0.5) / s
			uo = u if left else 16 - u  # mirrored to the left wing
			step = -1 if left else 1  # toward the outside
			outside = not op(x + step, y) or (not op(x, y - 1) and uo < 5)
			inside = not op(x - step, y)
			under = not op(x, y + 1)
			if y < top + s:
				c = on_ramp(0.7 if s == 1 or y == top else 0.4, DIAMOND) if abs(u - 8) < 1 else on_ramp(0.55 if y == top else 0.3, BAMBOO)
			elif v >= 11:
				c = on_ramp(0.0 if (outside or inside or under) else (1.0 if (int(u * s) + (y // s)) % 2 else 0.7), FEATHER)
			elif outside or (s > 1 and not op(x + 2 * step, y)):
				# the spar: one pixel at 16x; at 32x two, a dark rind outside and a lit side in, rings across both
				ring = [n for n in ICON_NODES if n <= v < n + 1.0 / s]
				lit = [n for n in ICON_NODES if n + 1.0 / s <= v < n + 2.0 / s]
				body = 0.5 if s == 1 else (0.3 if outside else 0.72)
				c = on_ramp(0.05 if ring else (0.95 if lit else body), BAMBOO)
			elif inside or under:
				c = on_ramp(0.0, MEMBRANE)
			elif on_line(uo, v, *ICON_BATTEN, 1):
				# the batten: one pixel at 16x; at 32x two, lit above and shaded below
				c = on_ramp(0.82 if s == 1 else (0.4 if on_line(uo, v - 1.0 / s, *ICON_BATTEN, 1) else 0.78), BAMBOO)
			else:
				shade = 0.35 + 0.55 * g(x, y)
				if s > 1 and on_line(uo, v - 1.0 / s, *ICON_BATTEN, 1):
					shade -= 0.18  # the batten's shadow
				c = on_ramp(shade, MEMBRANE)
			px[x, y] = tuple(c) + (255,)
	return out


def make(item, wing_sheet):
	return icon(item), wings(wing_sheet)


def vanilla_dir(arg):
	if arg:
		return Path(arg)
	for base in (ROOT, ROOT.parents[2] if ROOT.parent.name == "worktrees" else ROOT):
		hits = sorted((base / "build/mcsrc").glob("*/vanilla/assets/minecraft/textures"))
		if hits:
			return hits[-1]
	sys.exit("vanilla textures not found; pass the path")


def main():
	v = vanilla_dir(sys.argv[1] if len(sys.argv) > 1 else None)
	sets = [(TEX16, Image.open(v / "item/elytra.png"), Image.open(v / WINGS / "elytra.png"), Image.open(v / "item/elytra_broken.png")),
		(TEX32, faithful32.require_image("item/elytra.png"), faithful32.require_image(WINGS + "/elytra.png"),
			faithful32.require_image("item/elytra_broken.png"))]
	for base, item, wings, broken in sets:
		face, sheet = make(item, wings)
		(base / "item").mkdir(parents=True, exist_ok=True)
		(base / WINGS).mkdir(parents=True, exist_ok=True)
		face.save(base / "item/glider.png")
		icon(broken).save(base / "item/glider_broken.png")
		sheet.save(base / WINGS / "glider.png")
		print("wrote", base)


if __name__ == "__main__":
	main()
