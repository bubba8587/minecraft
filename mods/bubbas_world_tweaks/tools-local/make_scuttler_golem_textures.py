#!/usr/bin/env python3
# dte:C8,B16
"""Scuttler Golem entity texture, its glow overlay and the spawn egg, 16x (vanilla style) and 32x (Faithful 32x style).

Palette: vanilla's sculk, sculk sensor, sculk catalyst and shrieker colours only (dark sculk, teal, cyan glow, catalyst
bone). The 32x is drawn at 32x from the same face plan (specs/textures.md, "No scripted upscales"): sculk surfaces
carry Faithful 32x's sculk grain, bone carries the bone of Faithful 32x's sculk catalyst, the face and the egg have
their own 32x drawings. The box list matches ScuttlerGolemModel.createBodyLayer().

Usage: python3 make_scuttler_golem_textures.py [--preview DIR]
"""
import sys
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))
import pixelart  # noqa: E402
import faithful_mat as fm  # noqa: E402

RES = HERE.parent / "src" / "main" / "resources"
PACK32 = RES / "resourcepacks" / "bubbas_world_tweaks_32x"
TEX = Path("assets/bubbas_world_tweaks/textures")
ENTITY_DIR = TEX / "entity/scuttler_golem"
EGG = TEX / "item/scuttler_golem_spawn_egg.png"
W, H = 128, 128

# Material ramps, darkest to lightest (vanilla block colours)
RAMPS = {
	# sculk block / vein: near-black blue to deep teal
	"sk": [(7, 20, 25), (13, 18, 23), (17, 27, 33), (11, 33, 42), (5, 42, 50), (6, 46, 55), (3, 65, 80), (7, 72, 87)],
	# sculk sensor / tendril teal to cyan glow
	"gl": [(6, 38, 45), (7, 50, 59), (22, 74, 87), (8, 110, 104), (0, 146, 149), (26, 180, 190), (41, 223, 235)],
	# catalyst / shrieker bone, slate root to pale bone
	"bn": [(64, 87, 108), (110, 117, 123), (129, 153, 136), (162, 175, 134), (187, 195, 155), (209, 214, 182)],
}
SK, GL, BN = RAMPS["sk"], RAMPS["gl"], RAMPS["bn"]
CYAN = GL[6]
# 32x surfaces: Faithful 32x's sculk and the bone of its sculk catalyst
SCULK32 = fm.Material("block/sculk.png", contrast=0.8, mix=0.35, lo=0.6, hi=1.6)
BONE32 = fm.Material("block/sculk_catalyst_side.png", crop=(0, 21, 32, 27), contrast=1.0, mix=0.25, lo=0.75, hi=1.2)
def faces(u, v, w, h, d):
	"""Face rects (x, y, w, h) in 16x texels. right = -x side, left = +x side, front = -z."""
	return {
		"top": (u + d, v, w, d),
		"bottom": (u + d + w, v, w, d),
		"right": (u, v + d, d, h),
		"front": (u + d, v + d, w, h),
		"left": (u + d + w, v + d, d, h),
		"back": (u + 2 * d + w, v + d, w, h),
	}


class Canvas:
	def __init__(self, s):
		self.s = s
		self.img = Image.new("RGBA", (W * s, H * s), (0, 0, 0, 0))
		self.px = self.img.load()

	def face(self, rect, fn):
		"""fn(x, y, W, H, X, Y) -> colour or None; x/y local and X/Y absolute output pixels."""
		x0, y0, w, h = (c * self.s for c in rect)
		for y in range(h):
			for x in range(w):
				c = fn(x, y, w, h, x0 + x, y0 + y)
				if c is not None:
					self.px[x0 + x, y0 + y] = tuple(c[:3]) + ((c[3],) if len(c) > 3 else (255,))


def h01(x, y, seed):
	return pixelart.hash01(x, y, seed)


def blob(fx, fy, seed, scale=3.0):
	"""Smooth-ish value noise 0..1 at face texel coords (bilinear over a coarse hash grid)."""
	gx, gy = fx / scale, fy / scale
	x0, y0 = int(gx // 1), int(gy // 1)
	tx, ty = gx - x0, gy - y0
	a, b = h01(x0, y0, seed), h01(x0 + 1, y0, seed)
	c, d = h01(x0, y0 + 1, seed), h01(x0 + 1, y0 + 1, seed)
	tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
	return (a * (1 - tx) + b * tx) * (1 - ty) + (c * (1 - tx) + d * tx) * ty


def sculk(s, lift=0, pores=0.05, seed=0, glow=None):
	"""Sculk like the vanilla block: near-black base with deep teal cells and teal pores, some with a cyan core.
	lift raises the base for shaded faces. glow: a set that collects (X, Y) of cyan pixels for the glow layer."""
	def fn(x, y, Wd, Ht, X, Y):
		tx, ty = X // s, Y // s  # 16x texel (absolute, so faces of one box flow together)
		n = blob((X + 0.5) / s, (Y + 0.5) / s, seed + 7, 2.6)
		g = h01(tx, ty, seed + 11) if s == 1 else 0.5
		p = h01(tx, ty, seed + 23)
		if p < pores:
			# pore: teal ring, cyan core
			if s == 1:
				if p < pores * 0.35:
					if glow is not None:
						glow.add((X, Y))
					return CYAN
				return GL[4]
			sx, sy = X % 2, Y % 2
			if p < pores * 0.35:
				if (sx, sy) == (0, 0):
					if glow is not None:
						glow.add((X, Y))
					return CYAN
				return GL[5] if (sx + sy) == 1 else GL[4]
			return GL[4] if (sx, sy) == (0, 0) else GL[3]
		if n > 0.68:
			i = 6 if n > 0.8 else 5
		elif n > 0.55:
			i = 4
		else:
			i = 1 if g < 0.5 else 2
		if s == 2 and n > 0.55:
			# cell rims: lit along the top
			up = blob((X + 0.5) / 2, (Y - 0.5) / 2, seed + 7, 2.6)
			if up <= 0.55:
				i = min(i + 1, 7)
		i += lift
		if g > 0.88:
			i += 1
		c = SK[max(0, min(len(SK) - 1, i))]
		return c if s == 1 else SCULK32.at(X, Y, c)
	return fn


def bone(s, light=4, dark_bottom=1, dark_top=0, seed=0, grooves=False):
	"""Catalyst bone: pale with grain one shade either way; dark_bottom rows fade toward slate at the root."""
	def fn(x, y, Wd, Ht, X, Y):
		i = light
		if y >= Ht - dark_bottom * s:
			i -= 2
		elif y >= Ht - (dark_bottom + 1) * s and dark_bottom:
			i -= 1
		if y < dark_top * s:
			i += 1
		if s == 1:
			g = h01(X, Y, seed + 5)
			if g > 0.85:
				i += 1
			elif g < 0.15:
				i -= 1
		if grooves and s == 2 and x == Wd - 1:
			i -= 1
		c = BN[max(0, min(len(BN) - 1, i))]
		return c if s == 1 else BONE32.at(X, Y, c)
	return fn


def solid(c):
	return lambda *a: c




# (name, u, v, w, h, d) per cube, as in ScuttlerGolemModel.createBodyLayer()
BOXES = [
	("shell", 0, 0, 18, 3, 18),
	("belly", 0, 21, 14, 2, 12),
	("lip_front", 72, 0, 18, 1, 1),
	("lip_back", 72, 2, 18, 1, 1),
	("lip_left", 72, 4, 1, 1, 16),
	("lip_right", 52, 21, 1, 1, 16),
	("head", 86, 21, 10, 5, 5),
	("mandible", 110, 0, 1, 2, 3),
	("rib_low", 106, 5, 2, 4, 2),
	("rib_up", 114, 5, 1, 3, 2),
	("brib_low", 106, 11, 2, 4, 2),
	("brib_up", 114, 11, 2, 3, 1),
	("leg", 0, 35, 3, 5, 3),
	("ant_a", 22, 35, 4, 4, 0),
	("ant_b", 30, 35, 0, 4, 4),
	("tip_a", 40, 35, 4, 4, 0),
	("tip_b", 48, 35, 0, 4, 4),
	("petiole", 56, 80, 4, 3, 3),
	("node", 72, 80, 2, 1, 2),
]


def grid_face(g16, g32, pal, s, glow=None, glowchars="E", mirror=False):
	"""A hand-drawn grid on a face; mirror for the far side of a flat plane, so both sides line up pixel for pixel."""
	rows = g16 if s == 1 else g32

	def fn(x, y, Wd, Ht, X, Y):
		ch = rows[y][Wd - 1 - x if mirror else x]
		if ch == ".":
			return None
		if glow is not None and ch in glowchars:
			glow.add((X, Y))
		return pal[ch]
	return fn


# Head front (10x5): two sensor eyes, a teal brow, a dark shrieker mouth between the bone mandibles
# d dark sculk, D darker, t deep teal, T teal, E cyan eye, G eye mid, g eye rim, b bone, B pale bone, m mouth
FACE16 = [
	"tTtTttTtTt",
	"dEGddddGEd",
	"dGgdttdgGd",
	"ddDbmmbDdd",
	"dDdbmmbdDd",
]
FACE32 = [
	"tTTttTTTtttTTTttTTTt",
	"ttttdttttddttttdtttt",
	"dDggggddddddddggggDd",
	"dgEEEGgddddddgGEEEgd",
	"dgEEGGgddttddgGGEEgd",
	"dgEGGGgdtddtdgGGGEgd",
	"dgGGGggbbmmbbggGGGgd",
	"dDggggbmmmmmmbggggDd",
	"ddDdddbmmmmmmbdddDdd",
	"dDddDddBbmmbBddDddDd",
]
FACE_PAL = {
	"d": SK[2], "D": SK[1], "t": SK[4], "T": SK[6], "E": CYAN, "G": GL[5], "g": GL[3],
	"b": BN[3], "B": BN[4], "m": SK[0],
}

# Elbowed feelers (crossed planes, 4x4 per face per segment): a dark tendril stalk, then a club with a glowing tip
ANT16 = [
	".cb.",
	".ca.",
	".ab.",
	".aa.",
]
ANT32 = [
	"..ccb...",
	"..cca...",
	"..cca...",
	"..caa...",
	"..caab..",
	"..aab...",
	"..aab...",
	"..aaa...",
]
TIP16 = [
	"..E.",
	".EG.",
	".Gc.",
	".cc.",
]
TIP32 = [
	"....EE..",
	"...EEEG.",
	"..EEGG..",
	"..EGG...",
	"..GGc...",
	"..Gcc...",
	"..ccb...",
	"..ccb...",
]
ANT_PAL = {"a": GL[0], "b": GL[1], "c": GL[2], "G": GL[4], "E": CYAN}


def paint(s):
	"""The Scuttler, a sculk ant: low carapace with a bone lip and ribs gripping the barrel, a low head with bone mandibles and
	elbowed feelers, a little gaster behind and three pairs of stubby legs."""
	cv = Canvas(s)
	glow = set()
	F = {name: faces(u, v, w, h, d) for name, u, v, w, h, d in BOXES}

	# Shell: tray floor on top (seen without a barrel), sculk sides with a teal top edge
	sh = F["shell"]
	cv.face(sh["top"], sculk(s, 0, 0.06, 1, glow))
	cv.face(sh["bottom"], sculk(s, -1, 0.0, 2))
	for side in ("front", "back", "left", "right"):
		base = sculk(s, 1 if side in ("left", "right") else 0, 0.07, 3, glow)

		def edged(x, y, Wd, Ht, X, Y, base=base):
			if y < s:
				return SK[6] if (X // s + (X % 2 if s == 2 else 0)) % 3 else SK[5]
			if y >= Ht - s:
				return SK[1]
			return base(x, y, Wd, Ht, X, Y)
		cv.face(sh[side], edged)

	for side, rect in F["belly"].items():
		cv.face(rect, sculk(s, -1, 0.03, 4))

	# Bone lip round the tray
	for name in ("lip_front", "lip_back", "lip_left", "lip_right"):
		for side, rect in F[name].items():
			if side == "top":
				cv.face(rect, bone(s, 5, 0, 0, 6))
			elif side == "bottom":
				cv.face(rect, solid(BN[0]))
			else:
				cv.face(rect, bone(s, 4, 0, 0, 6))

	# Ribs: bone rising from the lip, paler toward the tip
	for name in ("rib_low", "brib_low"):
		for side, rect in F[name].items():
			if side == "top":
				cv.face(rect, bone(s, 4, 0, 0, 8))
			elif side == "bottom":
				cv.face(rect, solid(BN[0]))
			else:
				cv.face(rect, bone(s, 3, 1, 0, 8, grooves=True))
	for name in ("rib_up", "brib_up"):
		for side, rect in F[name].items():
			if side == "top":
				cv.face(rect, solid(BN[5]))
			elif side == "bottom":
				cv.face(rect, solid(BN[2]))
			else:
				cv.face(rect, bone(s, 4, 0, 1, 9))

	# Head: dark sculk with a teal crown, face in front
	hd = F["head"]
	cv.face(hd["front"], grid_face(FACE16, FACE32, FACE_PAL, s, glow))
	cv.face(hd["top"], sculk(s, 1, 0.08, 12, glow))
	cv.face(hd["bottom"], sculk(s, -1, 0.0, 13))
	for side in ("left", "right", "back"):
		cv.face(hd[side], sculk(s, 1, 0.08, 14, glow))

	# Mandibles: shrieker bone, slate root, pale tip
	for side, rect in F["mandible"].items():
		if side == "top":
			cv.face(rect, bone(s, 4, 0, 0, 15))
		elif side == "bottom":
			cv.face(rect, bone(s, 2, 0, 0, 15))
		elif side == "back":
			cv.face(rect, solid(BN[0]))
		elif side == "front":
			cv.face(rect, bone(s, 3, 0, 0, 15))
		else:
			def fang(x, y, Wd, Ht, X, Y, side=side):
				tip = x < Wd // 3 if side == "right" else x >= Wd - Wd // 3
				root = x >= Wd - Wd // 3 if side == "right" else x < Wd // 3
				if root:
					return BN[1]
				return BN[4] if tip and y < Ht // 2 else (BN[3] if tip else BN[2])
			cv.face(rect, fang)

	# Legs: stubby sculk with bone toes
	for side, rect in F["leg"].items():
		if side == "top":
			cv.face(rect, solid(SK[2]))
		elif side == "bottom":
			cv.face(rect, solid(BN[2]))
		else:
			base = sculk(s, 1, 0.06, 45, glow)

			def leg(x, y, Wd, Ht, X, Y, base=base):
				r = y // s
				if r == 4:
					return BN[3] if (x // s) % 2 == 0 else BN[2]
				if r == 3:
					return BN[4] if (x // s) % 2 == 0 else BN[3]
				if r == 0:
					return SK[1]
				return base(x, y, Wd, Ht, X, Y)
			cv.face(rect, leg)

	# Petiole: dark sculk waist with a teal-capped node
	for name in ("petiole", "node"):
		for side, rect in F[name].items():
			if side == "top" and name == "node":
				cv.face(rect, solid(SK[5]))
			elif side == "bottom":
				cv.face(rect, solid(SK[0]))
			else:
				cv.face(rect, sculk(s, 0 if name == "petiole" else 2, 0.0, 53))

	# Gaster: round shaded abdomen from its overlapping boxes
	gaster(cv, s, glow)

	# Feelers: tendril planes, stalk then glowing club
	for name, g16, g32 in (("ant_a", ANT16, ANT32), ("ant_b", ANT16, ANT32), ("tip_a", TIP16, TIP32), ("tip_b", TIP16, TIP32)):
		for side, rect in F[name].items():
			if rect[2] and rect[3]:
				cv.face(rect, grid_face(g16, g32, ANT_PAL, s, glow, mirror=side in ("back", "left")))
	return cv.img, glow


# Gaster boxes (name, u, v, x0, y0, z0, w, h, d) in gaster space (y down, z toward the rear), as in ScuttlerGolemModel
GASTER_BOXES = [
	("core", 0, 64, -6, -4, 2, 12, 8, 8),
	("wide", 44, 64, -7, -3, 3, 14, 6, 6),
	("tall", 88, 64, -4, -5, 3, 8, 10, 6),
	("front", 0, 80, -3, -3, 0, 6, 6, 3),
	("tip", 22, 80, -3, -3, 9, 6, 6, 2),
	("point", 44, 80, -2, -2, 11, 4, 3, 1),
]
# Ellipsoid the boxes approximate: centre and radii, for normals
G_C = (0.0, 0.0, 6.0)
G_R = (7.5, 5.5, 6.5)
# Light from above, a little left and behind (so the rear face reads lit in the middle)
_L = (-0.35, -0.85, 0.4)
_LN = sum(c * c for c in _L) ** 0.5
G_L = tuple(c / _LN for c in _L)
# Segment seams (z) and glowing pores (x, y, z, radius) on the gaster surface
G_SEAMS = (4.5, 7.5)
G_PORES = [
	(-2.5, -5.0, 6.0, 0.75), (3.0, -5.0, 3.6, 0.6), (1.5, -5.0, 8.4, 0.6),
	(7.0, -0.5, 6.0, 0.75), (-7.0, 0.5, 5.8, 0.75),
	(5.0, -2.5, 10.0, 0.6), (-4.5, 1.5, 10.0, 0.5),
]


def face_point(box, side, fx, fy):
	"""3D point (gaster space) of a face texel position (fx, fy in 16x texels), from ModelPart.Cube's UV winding."""
	_, _, _, x0, y0, z0, w, h, d = box
	if side == "top":
		return x0 + fx, y0, z0 + d - fy
	if side == "bottom":
		return x0 + fx, y0 + h, z0 + d - fy
	if side == "right":
		return x0, y0 + fy, z0 + d - fx
	if side == "left":
		return x0 + w, y0 + fy, z0 + fx
	if side == "front":
		return x0 + fx, y0 + fy, z0
	return x0 + w - fx, y0 + fy, z0 + d


FACE_N = {"top": (0, -1, 0), "bottom": (0, 1, 0), "right": (-1, 0, 0), "left": (1, 0, 0), "front": (0, 0, -1), "back": (0, 0, 1)}


def gaster(cv, s, glow):
	"""Shaded like a lit ellipsoid so the stepped boxes read round from every side; seams with sculk veins, a few glowing pores."""
	for box in GASTER_BOXES:
		name, u, v, x0, y0, z0, w, h, d = box
		for side, rect in faces(u, v, w, h, d).items():
			fn_ = FACE_N[side]

			def fn(x, y, Wd, Ht, X, Y, box=box, side=side, fn_=fn_):
				fx, fy = (x + 0.5) / s, (y + 0.5) / s
				px, py, pz = face_point(box, side, fx, fy)
				n = [(p - c) / (r * r) for p, c, r in zip((px, py, pz), G_C, G_R)]
				ln = sum(c * c for c in n) ** 0.5 or 1.0
				n = [0.75 * c / ln + 0.25 * f for c, f in zip(n, fn_)]
				ln = sum(c * c for c in n) ** 0.5 or 1.0
				lit = sum(a * b / ln for a, b in zip(n, G_L))
				# pores
				for qx, qy, qz, qr in G_PORES:
					dist = ((px - qx) ** 2 + (py - qy) ** 2 + (pz - qz) ** 2) ** 0.5
					if dist < qr * (0.55 if s == 2 else 0.7):
						glow.add((X, Y))
						return CYAN
					if dist < qr + (0.35 if s == 2 else 0.0):
						return GL[4] if s == 2 and dist < qr else GL[3]
				# plates: each tucks under the one in front (darker front, lit rear edge), dark seam, sparse sculk veins on it
				bounds = (G_SEAMS[0] - 4.5,) + G_SEAMS + (G_SEAMS[-1] + 4.5,)
				plate = 0.5
				for k in range(len(bounds) - 1):
					if bounds[k] <= pz < bounds[k + 1]:
						plate = (pz - bounds[k]) / (bounds[k + 1] - bounds[k])
				vein = h01(int(px * s) + 40, int(py * s) + 40, 61)
				if side not in ("front", "back"):
					for zb in G_SEAMS:
						dz = pz - zb
						if 0.0 <= dz < 1.0 / s:
							return GL[2] if vein > 0.78 else SK[0]
						if s == 2 and -0.5 <= dz < 0.0 and vein > 0.86:
							return GL[1]
				# body: shade from the light, gently mottled like the sculk block
				i = 2.0 + (lit + 0.35) * 4.0 + (plate - 0.5) * 1.2
				n_ = blob(X / s + 0.5, Y / s + 0.5, 57, 2.4)
				if n_ > 0.75:
					i += 0.6
				elif n_ < 0.2:
					i -= 0.5
				if s == 1:
					g = h01(X, Y, 59)
					if g > 0.93:
						i += 1
					elif g < 0.05:
						i -= 1
				rim = abs(sum(a * b for a, b in zip(n, fn_)))
				if rim < 0.5:
					i -= 0.6
				c = SK[max(0, min(len(SK) - 1, int(round(i))))]
				return c if s == 1 else SCULK32.at(X, Y, c)
			cv.face(rect, fn)


def glow_layer(s, glow):
	img = Image.new("RGBA", (W * s, H * s), (0, 0, 0, 0))
	px = img.load()
	for X, Y in glow:
		px[X, Y] = CYAN + (255,)
	return img


# Spawn egg (26.x style, specs/textures.md): a dark sculk egg lit from the top left, four pale bone ribs rising from its
# upper half and splaying up past the outline (the rib cage on its back), the curling sensor feeler rising from the top
# with a cyan tip, and its two cyan eyes low on the front
EGG_WIDTHS = {3: 6, 4: 8, 5: 10, 6: 10, 7: 12, 8: 12, 9: 12, 10: 12, 11: 12, 12: 12, 13: 10, 14: 8, 15: 6}
# Ribs: 16x cells from base to tip; the 32x draws a smooth curve through the same cells
EGG_RIBS = [
	[(4, 7), (3, 6), (2, 5), (2, 4), (1, 3)],
	[(5, 5), (4, 4), (4, 3), (3, 2), (3, 1)],
	[(10, 5), (11, 4), (11, 3), (12, 2), (12, 1)],
	[(11, 7), (12, 6), (13, 5), (13, 4), (14, 3)],
]
# Feeler: stalk up from the top, curling right to a glowing tip (cell, shade)
EGG_TENDRIL = [((8, 3), "t"), ((8, 2), "g"), ((7, 1), "g"), ((7, 0), "G"), ((8, 0), "E"), ((9, 1), "E")]
EGG_EYES = [((5, 11), (6, 11)), ((10, 11), (9, 11))]


def egg_body_cells():
	return {(x, y) for y, w in EGG_WIDTHS.items() for x in range(8 - w // 2, 8 - w // 2 + w)}


def rib_shade(k, n):
	"""Bone from base (k = 0) to tip: shaded root, pale tip."""
	f = k / max(1, n - 1)
	return "b" if f < 0.3 else ("B" if f < 0.7 else "W")


def egg_grid():
	body = egg_body_cells()
	rows = [["."] * 16 for _ in range(16)]
	for x, y in body:
		out = lambda dx, dy: (x + dx, y + dy) not in body
		if out(1, 0) or out(0, 1):
			ch = "K"
		elif out(-1, 0) or out(0, -1):
			ch = "D" if x + y > 14 else "t"
		else:
			light = (x - 7.5) / 6 + (y - 9) / 7
			n = blob(x + 0.5, y + 0.5, 77, 2.2)
			if n > 0.52 and light < 0.45:
				ch = "T" if light < -0.3 and n > 0.62 else "t"
			else:
				ch = "d" if light < 0.35 else "D"
		rows[y][x] = ch
	for rib in EGG_RIBS:
		for k, (x, y) in enumerate(rib):
			rows[y][x] = rib_shade(k, len(rib))
	for (x, y), ch in EGG_TENDRIL:
		rows[y][x] = ch
	for eye, side in EGG_EYES:
		rows[eye[1]][eye[0]] = "E"
		rows[side[1]][side[0]] = "G"
		rows[eye[1] + 1][eye[0]] = "g"
		rows[side[1] + 1][side[0]] = "g"
	return ["".join(r) for r in rows]


EGG_GRID = egg_grid()
EGG_PAL = {
	"K": (4, 14, 18), "D": SK[1], "d": SK[2], "t": SK[4], "T": SK[6], "E": CYAN, "G": GL[5], "g": GL[3],
	"s": BN[0], "b": BN[2], "B": BN[4], "W": BN[5],
}


def arc32(cells):
	"""32x pixels along a smooth curve through 16x cell centres (Catmull-Rom), in order."""
	pts = [(2 * x + 1.0, 2 * y + 1.0) for x, y in cells]
	pts = [pts[0]] + pts + [pts[-1]]
	out = []
	for k in range(1, len(pts) - 2):
		p0, p1, p2, p3 = pts[k - 1], pts[k], pts[k + 1], pts[k + 2]
		for step in range(12):
			t = step / 12
			pt = [0.5 * (2 * b + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (-a + 3 * b - 3 * c + d) * t ** 3)
				for a, b, c, d in zip(p0, p1, p2, p3)]
			q = (int(pt[0]), int(pt[1]))
			if not out or out[-1] != q:
				out.append(q)
	return out


# 32x egg: the 16x egg's outline traced at 32x, the sculk shaded at 32x on Faithful's sculk, ribs and tendril drawn as
# smooth 32x curves through the 16x cells, eyes at twice their 16x places
EGG_EYE32 = ["EEG", "EGg", "gg."]


def egg32():
	img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
	px = img.load()
	body = fm.trace_mask(egg_body_cells())
	for (x, y), i in fm.egg_shade(body, SK, lo=1.2, hi=5.0).items():
		if i > 0.5 and blob(x / 2 + 0.5, y / 2 + 0.5, 77, 2.2) > 0.62:
			i += 1.4
		c = (4, 14, 18) if i == 0 else SK[max(0, min(len(SK) - 1, int(round(i))))]
		px[x, y] = (SCULK32.at(x, y, c) if i else c) + (255,)

	def bone(x, y, ch):
		px[x, y] = BONE32.at(x, y, EGG_PAL[ch]) + (255,)

	darker = {"W": "B", "B": "b", "b": "s", "s": "s"}
	for rib in EGG_RIBS:
		line = arc32(rib)
		for k, (x, y) in enumerate(line):
			ch = rib_shade(k, len(line))
			bone(x, y, ch)
			if k < len(line) - 2:
				bone(x + 1, y, darker[ch])
	stalk = arc32([c for c, _ in EGG_TENDRIL])
	for k, (x, y) in enumerate(stalk):
		f = k / max(1, len(stalk) - 1)
		ch = "t" if f < 0.15 else ("g" if f < 0.45 else ("G" if f < 0.65 else "E"))
		c = SK[4] if ch == "t" else EGG_PAL[ch]
		px[x, y] = c + (255,)
		if f < 0.45:
			px[x + 1, y] = GL[1] + (255,)
	for eye, _ in EGG_EYES:
		rows = EGG_EYE32 if eye[0] < 8 else [r[::-1] for r in EGG_EYE32]
		ox = 2 * eye[0] if eye[0] < 8 else 2 * eye[0] - 1
		for dy, row in enumerate(rows):
			for dx, ch in enumerate(row):
				if ch != ".":
					px[ox + dx, 2 * eye[1] + dy] = EGG_PAL[ch] + (255,)
	return img


def egg(s):
	if s == 1:
		return pixelart.render(EGG_GRID, EGG_PAL)
	return egg32()


def save(img, root, rel):
	out = root / rel
	out.parent.mkdir(parents=True, exist_ok=True)
	img.save(out)
	print(out)


def preview(dirpath):
	d = Path(dirpath)
	d.mkdir(parents=True, exist_ok=True)
	for s in (1, 2):
		img, g = paint(s)
		bg = Image.new("RGBA", img.size, (120, 120, 120, 255))
		bg.alpha_composite(img)
		bg.resize((1024, 1024), Image.NEAREST).save(d / f"scuttler-uv-{16 * s}.png")
		e = egg(s)
		bg = Image.new("RGBA", e.size, (120, 120, 120, 255))
		bg.alpha_composite(e)
		bg.resize((256, 256), Image.NEAREST).save(d / f"scuttler-egg-{16 * s}.png")


if __name__ == "__main__":
	args = sys.argv[1:]
	if len(args) > 1 and args[0] == "--preview":
		preview(args[1])
	else:
		for s, root in ((1, RES), (2, PACK32)):
			img, g = paint(s)
			save(img, root, ENTITY_DIR / "scuttler_golem.png")
			save(glow_layer(s, g), root, ENTITY_DIR / "scuttler_golem_glow.png")
			save(egg(s), root, EGG)
