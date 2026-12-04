#!/usr/bin/env python3
# dte:C8,B16
"""Lava fish art, 16x + 32x (specs/world-tweaks/lava-fishing.md).

Recolours of vanilla's cod, salmon and pufferfish: 16x from the cached 26.3 client jar, 32x from
Faithful 32x's own sprites (credited in CREDITS.md). Each source colour region (picked by hue) is mapped by brightness onto
its own ramp, so outline and shading stay the source's. Lava fish use a magma ramp, Soulfire Lava fish vanilla soul fire's.

Bonefish is drawn, not recoloured: at 16x the cod's own silhouette as a skeleton; at 32x drawn from rounded bone parts\n(skull, spine, ribs, tail) lit like Faithful 32x's bone. Both have a soul-lit eye.

Usage: python3 make_lava_fish_textures.py [--sheet out.png]
"""
import colorsys
import glob
import io
import os
import sys
import zipfile
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / "tools"))
import faithful32  # noqa: E402

HERE = Path(__file__).resolve().parent
MOD = HERE.parent / "src" / "main" / "resources"
A16 = MOD / "assets" / "bubbas_world_tweaks" / "textures" / "item"
A32 = MOD / "resourcepacks" / "bubbas_world_tweaks_32x" / "assets" / "bubbas_world_tweaks" / "textures" / "item"

# Magma: crust, deep red, orange, yellow (vanilla magma and lava's own range).
MAGMA = [(0x26, 0x0c, 0x08), (0x52, 0x12, 0x07), (0x8c, 0x20, 0x06), (0xc2, 0x3a, 0x05), (0xe8, 0x66, 0x0c), (0xf8, 0x98, 0x20), (0xfd, 0xcc, 0x48), (0xff, 0xf0, 0x9a)]
# Crust: basalt and blackstone greys, for heads, fins and stripes that should read dark.
CRUST = [(0x14, 0x11, 0x14), (0x26, 0x20, 0x24), (0x3a, 0x32, 0x35), (0x52, 0x48, 0x48), (0x6c, 0x60, 0x5c)]
# Soul: vanilla soul_fire_0's colours, dark to light (as make_soulfire_lava_textures.py).
SOUL = [(0x07, 0x2c, 0x33), (0x07, 0x4a, 0x55), (0x01, 0x6e, 0x76), (0x01, 0x80, 0x85), (0x01, 0x98, 0x9d), (0x01, 0xb2, 0xb7), (0x12, 0xd5, 0xdb), (0x34, 0xe8, 0xee), (0x83, 0xfb, 0xff), (0xdb, 0xfe, 0xff)]
SOUL_CRUST = [(0x0e, 0x14, 0x18), (0x1a, 0x26, 0x2b), (0x26, 0x3a, 0x3e), (0x36, 0x50, 0x52), (0x4c, 0x68, 0x68)]
# Bone: vanilla bone.png's own colours, dark to light.
BONE = [(0x3b, 0x37, 0x2c), (0x6d, 0x68, 0x55), (0x9a, 0x94, 0x7a), (0xc8, 0xc3, 0xa6), (0xe1, 0xde, 0xc6), (0xf3, 0xf1, 0xe2)]


def lum(c):
	return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def hue(c):
	h, s, v = colorsys.rgb_to_hsv(c[0] / 255, c[1] / 255, c[2] / 255)
	return h * 360, s, v


def ramp(r, f):
	f = max(0.0, min(len(r) - 1.0, f))
	i = min(int(f), len(r) - 2)
	t = f - i
	return tuple(round(r[i][k] + (r[i + 1][k] - r[i][k]) * t) for k in range(3))


def recolour(img, regions):
	"""regions: (pick(c), ramp, lo_f, hi_f); each picked set's 2nd-98th brightness percentiles map onto lo_f..hi_f of its ramp."""
	img = img.convert("RGBA")
	px = img.load()
	w, h = img.size
	out = img.copy()
	opx = out.load()
	for pick, r, lo_f, hi_f in regions:
		pts = [(x, y) for y in range(h) for x in range(w) if px[x, y][3] and opx[x, y] == px[x, y] and pick(px[x, y])]
		if not pts:
			continue
		ls = sorted(lum(px[p]) for p in pts)
		lo, hi = ls[len(ls) * 2 // 100], ls[len(ls) * 98 // 100]
		for p in pts:
			t = max(0.0, min(1.0, (lum(px[p]) - lo) / max(1.0, hi - lo)))
			opx[p] = (*ramp(r, lo_f + t * (hi_f - lo_f)), px[p][3])
	return out


ANY = lambda c: True
RED = lambda c: hue(c)[0] < 25 or hue(c)[0] > 330
GREEN = lambda c: 60 < hue(c)[0] < 200 and hue(c)[1] > 0.12
BLUE = lambda c: 180 < hue(c)[0] < 260 and hue(c)[1] > 0.25
PALE = lambda c: hue(c)[1] < 0.35 and lum(c) > 150
DARK = lambda c: lum(c) < 45


def fish(base, hot, crust, top):
	"""The three recolours for one lava: (name, source, regions). top is the ramp index the hottest highlight reaches."""
	n = len(hot) - 1
	return [
		(f"{base[0]}", "cod", [(DARK, crust, 0, 0.6), (ANY, hot, 1.0, top)]),
		(f"{base[1]}", "salmon", [(DARK, crust, 0, 0.6), (GREEN, crust, 0.6, len(crust) - 1), (ANY, hot, 1.0, top - 0.5)]),
		(f"{base[2]}", "pufferfish", [(DARK, crust, 0, 0.6), (BLUE, hot, n - 2.0, n), (PALE, hot, top - 2.0, top), (ANY, hot, 1.5, top - 1.0)]),
	]


LAVA = fish(("magma_cod", "ember_salmon", "blaze_puffer"), MAGMA, CRUST, 6.6)
SOULFIRE = fish((None, "soul_salmon", "ghost_puffer"), SOUL, SOUL_CRUST, 8.2)[1:]


# Eyes: a near-white eye, tinted warm on lava fish and cool on Soulfire Lava fish, in a dark socket of the body's crust (owner,
# 2026-12-04: white-ish eyes, but pure white "doesn't seem right"); a 2x2 eye gets a dimmer lower-right pixel.
EYE = {"lava": (0xff, 0xf0, 0xc8), "soul": (0xd8, 0xfc, 0xfd)}
SOCKET = 1.2


def eye_pixels(src):
	"""The source's eye pixels: the near-black eye of a cod or salmon, or a pufferfish's pupils (its darkest pixels, not the mouth,
	which is the lowest group of them)."""
	px = src.load()
	w, h = src.size
	lit = [(lum(px[x, y]), x, y) for y in range(h) for x in range(w) if px[x, y][3]]
	black = {(x, y) for l, x, y in lit if l < 30}
	if black:
		return black
	darkest = min(l for l, _, _ in lit)
	dark = {(x, y) for l, x, y in lit if l <= darkest + 1}
	groups = []
	for p in sorted(dark):
		for g in groups:
			if any(abs(p[0] - q[0]) <= 1 and abs(p[1] - q[1]) <= 1 for q in g):
				g.add(p)
				break
		else:
			groups.append({p})
	mouth = max(groups, key=lambda g: max(y for _, y in g))
	return set().union(*(g for g in groups if g is not mouth))


def white_eyes(img, src, kind):
	out = img.copy()
	op = out.load()
	eyes = eye_pixels(src)
	crust = CRUST if kind == "lava" else SOUL_CRUST
	for (x, y) in eyes:
		for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
			q = (x + dx, y + dy)
			if q not in eyes and op[q][3]:
				op[q] = (*ramp(crust, SOCKET), 255)
	big = len(eyes) > 2
	for (x, y) in eyes:
		lower_right = big and ((x - 1, y) in eyes or (x, y - 1) in eyes) and not ((x + 1, y) in eyes or (x, y + 1) in eyes)
		c = tuple(round(v * 0.86) for v in EYE[kind]) if lower_right else EYE[kind]
		op[x, y] = (*c, 255)
	return out


def bonefish(cod):
	"""The cod's silhouette as a skeleton: skull at the head (lower left), spine and ribs along the body, fin rays at the tail."""
	cod = cod.convert("RGBA")
	w, h = cod.size
	s = w // 16
	cp = cod.load()
	out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
	op = out.load()
	inside = {(x, y) for y in range(h) for x in range(w) if cp[x, y][3]}
	along = lambda x, y: (x - y)
	across = lambda x, y: (x + y)
	alongs = [along(*p) for p in inside]
	a0, a1 = min(alongs), max(alongs)
	head_end = a0 + (a1 - a0) * 0.30
	tail_start = a0 + (a1 - a0) * 0.80
	centre = {}
	for a in range(a0, a1 + 1):
		cs = [across(*p) for p in inside if along(*p) == a]
		if cs:
			centre[a] = (min(cs) + max(cs)) / 2
	edge = {p for p in inside if any((p[0] + dx, p[1] + dy) not in inside for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))}
	eye = next(((x, y) for (x, y) in sorted(inside) if lum(cp[x, y]) < 40), None)
	for (x, y) in inside:
		a, c = along(x, y), across(x, y)
		off = abs(c - centre[a])
		shade = 3.6 + 1.4 * (1.0 - min(1.0, (x + (h - y)) / (w + h) * 1.4))  # lit from the upper left
		if a <= head_end:
			f = shade + (0.4 if (x, y) not in edge else -2.2)
		elif a >= tail_start:
			ray = (c // max(1, s)) % 2 == 0 or (x, y) in edge
			if not ray:
				continue
			f = shade - (1.6 if (x, y) in edge else 0.3)
		else:
			spine = off <= 0.6 * s + 0.01
			rib = ((a - a0) // s) % 3 == 0
			if not (spine or rib):
				continue
			f = shade - (0.5 if spine else 1.0) - (1.4 if (x, y) in edge else 0.0)
		op[x, y] = (*ramp(BONE, f), 255)
	if eye:
		ex, ey = eye
		for dx in range(s):
			for dy in range(s):
				if (ex + dx, ey + dy) in inside:
					op[ex + dx, ey + dy] = (*ramp(SOUL, 7.2 if dx == dy == 0 else 5.5), 255)
	return out


def bonefish_32():
	"""Bonefish drawn at 32x: rounded bone parts (skull, segmented spine, curved ribs, fanned tail) along the cod's diagonal, lit from
	the upper left like Faithful 32x's bone: highlight on the upper-left side of each part, shadow and a darker rim on the lower right."""
	import math
	n = 32
	nose, tail = (3.0, 28.5), (28.5, 3.5)
	length = math.dist(nose, tail)
	ax = ((tail[0] - nose[0]) / length, (tail[1] - nose[1]) / length)
	up = (ax[1], -ax[0])
	if up[0] + up[1] > 0:
		up = (-up[0], -up[1])
	at = lambda u, v: (nose[0] + ax[0] * u + up[0] * v, nose[1] + ax[1] * u + up[1] * v)
	parts = []  # (kind, data): capsule (p, q, r) or ellipse (centre, a, b)
	parts.append(("ellipse", (at(6.4, 0.0), 6.6, 5.4)))
	parts.append(("capsule", (at(11.0, 0.0), at(29.0, 0.0), 1.15)))
	for i, u in enumerate((13.6, 16.6, 19.6, 22.6)):
		reach = (6.4, 6.4, 5.6, 4.4)[i]
		for side in (1, -1):
			parts.append(("rib", (at(u, 0.0), at(u + 1.2, side * reach * 0.55), at(u + 2.6, side * reach), 0.72)))
	for v in (5.2, 1.8, -1.8, -5.2):
		parts.append(("capsule", (at(28.4, 0.0), at(33.2, v), 0.75)))
	L = (-0.7071, -0.7071)

	def capsule(p, q, r, x, y):
		dx, dy = q[0] - p[0], q[1] - p[1]
		t = max(0.0, min(1.0, ((x - p[0]) * dx + (y - p[1]) * dy) / (dx * dx + dy * dy)))
		cx, cy = p[0] + dx * t, p[1] + dy * t
		ox, oy = x - cx, y - cy
		d = math.hypot(ox, oy)
		return 1.0 - d / r, ((ox / d, oy / d) if d > 1e-6 else (0.0, 0.0))

	def depth(x, y):
		"""(inside depth 0..1, unit normal) of the deepest part covering (x, y); depth <= 0 is outside."""
		best = (-1.0, (0.0, 0.0), None)
		for kind, d in parts:
			if kind == "ellipse":
				(cx, cy), a, b = d
				lx, ly = x - cx, y - cy
				u_, v_ = lx * ax[0] + ly * ax[1], lx * up[0] + ly * up[1]
				e = math.hypot(u_ / a, v_ / b)
				nx, ny = (u_ / a * ax[0] + v_ / b * up[0]), (u_ / a * ax[1] + v_ / b * up[1])
				m = math.hypot(nx, ny) or 1.0
				hit = (1.0 - e, (nx / m, ny / m))
			elif kind == "rib":
				p, mid, q, r = d
				h1, h2 = capsule(p, mid, r, x, y), capsule(mid, q, r * 0.9, x, y)
				hit = max(h1, h2, key=lambda h: h[0])
			else:
				hit = capsule(*d, x, y)
			if hit[0] > best[0]:
				best = (hit[0], hit[1], kind)
		return best

	img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
	px = img.load()
	inside = {}
	for y in range(n):
		for x in range(n):
			cover, deep, norm, kind = 0, -1.0, (0.0, 0.0), None
			for sy in range(4):
				for sx in range(4):
					dd, nn, kk = depth(x + (sx + 0.5) / 4, y + (sy + 0.5) / 4)
					if dd > 0:
						cover += 1
					if dd > deep:
						deep, norm, kind = dd, nn, kk
			if cover >= 7:
				inside[(x, y)] = (deep, norm, kind)
	eye = at(5.2, 1.9)
	for (x, y), (deep, norm, kind) in inside.items():
		lit = norm[0] * L[0] + norm[1] * L[1]
		f = 3.55 + 1.35 * lit * (1.0 - 0.5 * max(0.0, deep))
		rim = any((x + dx, y + dy) not in inside for dx, dy in ((1, 0), (0, 1), (1, 1)))
		top = any((x + dx, y + dy) not in inside for dx, dy in ((-1, 0), (0, -1)))
		if rim:
			f -= 1.5
		elif top:
			f += 0.5
		px[x, y] = (*ramp(BONE, f), 255)
	# eye socket, lit by a soul inside
	ex, ey = int(eye[0]), int(eye[1])
	for dx, dy, c in ((0, 0, SOUL[8]), (1, 0, SOUL[6]), (0, 1, SOUL[6]), (1, 1, SOUL[4]), (-1, 0, BONE[1]), (0, -1, BONE[1]), (-1, 1, BONE[1]), (1, -1, BONE[1]), (2, 0, BONE[1]), (2, 1, BONE[1]), (0, 2, BONE[1]), (1, 2, BONE[1])):
		if (ex + dx, ey + dy) in inside:
			px[ex + dx, ey + dy] = (*c, 255)
	# mouth: a dark gap between the jaws at the nose
	for i in range(4):
		mx, my = at(0.6 + i, -1.2)
		if (int(mx), int(my)) in inside:
			px[int(mx), int(my)] = (*BONE[0], 255)
	return img


def client_jar():
	hits = glob.glob(os.path.expanduser("~/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-clientonly-deobf/26.3/*.jar"))
	if not hits:
		sys.exit("no 26.3 client jar in ~/.gradle/caches/fabric-loom: run a gradle build first")
	return hits[0]


def build():
	"""{res: {name: image}} for res 16 and 32."""
	with zipfile.ZipFile(client_jar()) as z:
		van = lambda n: Image.open(io.BytesIO(z.read(f"assets/minecraft/textures/item/{n}.png"))).convert("RGBA")
		srcs = {16: van, 32: lambda n: faithful32.require_image(f"item/{n}.png").convert("RGBA")}
		out = {}
		for res, src in srcs.items():
			made = {name: white_eyes(recolour(src(source), regions), src(source), "soul" if (name, source, regions) in SOULFIRE else "lava")
					for name, source, regions in LAVA + SOULFIRE}
			made["bonefish"] = bonefish(src("cod")) if res == 16 else bonefish_32()
			out[res] = made
		return out


def main():
	sets = build()
	if "--sheet" in sys.argv:
		path = sys.argv[sys.argv.index("--sheet") + 1]
		names = list(sets[16])
		sheet = Image.new("RGBA", (len(names) * 136, 272), (58, 58, 66, 255))
		for i, n in enumerate(names):
			sheet.alpha_composite(sets[16][n].resize((128, 128), Image.NEAREST), (i * 136, 0))  # preview
			sheet.alpha_composite(sets[32][n].resize((128, 128), Image.NEAREST), (i * 136, 136))  # preview
		sheet.save(path)
		return
	for res, dest in ((16, A16), (32, A32)):
		dest.mkdir(parents=True, exist_ok=True)
		for name, img in sets[res].items():
			img.save(dest / f"{name}.png")
	print("wrote 16x + 32x lava fish:", ", ".join(sets[16]))


if __name__ == "__main__":
	main()
