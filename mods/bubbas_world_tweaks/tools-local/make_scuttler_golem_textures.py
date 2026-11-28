#!/usr/bin/env python3
# dte:C8,B16
"""Scuttler Golem entity texture, its glow overlay and the spawn egg, 16x (vanilla style) and 32x (Classic Faithful
32x Jappa style).

Palette: vanilla's sculk, sculk sensor, sculk catalyst and shrieker colours only (dark sculk, teal, cyan glow, catalyst
bone). The 32x is drawn at 32x from the same face plan, palette shades only, grain as two-pixel clumps
(specs/textures.md), not upscaled. The box list matches ScuttlerGolemModel.createBodyLayer().

Usage: python3 make_scuttler_golem_textures.py [--preview DIR]
"""
import sys
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))
import pixelart  # noqa: E402

RES = HERE.parent / "src" / "main" / "resources"
PACK32 = RES / "resourcepacks" / "bubbas_world_tweaks_32x"
TEX = Path("assets/bubbas_world_tweaks/textures")
ENTITY_DIR = TEX / "entity/scuttler_golem"
EGG = TEX / "item/scuttler_golem_spawn_egg.png"
W, H = 128, 64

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
		n = blob(tx + 0.5, ty + 0.5, seed + 7, 2.6)
		if s == 1:
			g = h01(tx, ty, seed + 11)
		else:
			g = h01(X // 2 + (Y % 2), Y, seed + 3)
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
			# cell rims: light top-left, dark bottom-right (CF32J bevel)
			up = blob(tx + 0.5, (Y - 1) / 2 + 0.25, seed + 7, 2.6)
			if up <= 0.55:
				i = min(i + 1, 7)
		i += lift
		if g > 0.88:
			i += 1
		return SK[max(0, min(len(SK) - 1, i))]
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
		g = h01(X // 2 + (Y % 2), Y, seed) if s == 2 else h01(X, Y, seed + 5)
		if g > 0.85:
			i += 1
		elif g < 0.15:
			i -= 1
		if grooves and s == 2 and x == Wd - 1:
			i -= 1
		return BN[max(0, min(len(BN) - 1, i))]
	return fn


def solid(c):
	return lambda *a: c




# (name, u, v, w, h, d) per cube, as in ScuttlerGolemModel.createBodyLayer()
BOXES = [
	("shell", 0, 0, 20, 6, 19),
	("belly", 0, 25, 16, 2, 15),
	("lip_fb", 78, 0, 20, 1, 1),
	("lip_side", 78, 2, 1, 1, 17),
	("head", 0, 42, 12, 7, 5),
	("jaw", 34, 42, 10, 2, 3),
	("mandible", 34, 47, 1, 2, 1),
	("rib", 62, 24, 2, 5, 2),
	("rib_tip", 70, 24, 1, 4, 2),
	("back_tip", 76, 24, 2, 4, 1),
	("thigh", 62, 33, 6, 3, 3),
	("shin", 80, 33, 2, 11, 2),
	("ant_a", 88, 33, 4, 5, 0),
	("ant_b", 96, 33, 0, 5, 4),
]


def up(rows):
	return pixelart.upscale_grid(rows)


def overlay(grid, stamp, x0, y0, keep="."):
	g = [list(r) for r in grid]
	for y, row in enumerate(stamp):
		for x, ch in enumerate(row):
			if ch not in keep:
				g[y0 + y][x0 + x] = ch
	return ["".join(r) for r in g]


def grid_face(g16, g32, pal, s, glow=None, glowchars="EG", mirror=False):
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


# Face plate (12x7): teal brow, two big sensor eyes, a sensor nub, a dark shrieker mouth with bone teeth
# d dark sculk, D darker, t deep teal, T teal, E cyan eye, G eye mid, g eye rim, b bone, B pale bone, m mouth
FACE16 = [
	"TtTtTttTtTtT",
	"dEEGddddGEEd",
	"dEEGddddGEEd",
	"dGGgdttdgGGd",
	"ddDdtTTtdDdd",
	"dDbmmmmmmbDd",
	"DdDbmbbmbDdD",
]
EYE32 = [
	".gggg.",
	"gEEEGg",
	"gEEEGg",
	"gEEGGg",
	"gGGGgg",
	".gggg.",
]
MOUTH32 = [
	"..bbbbbbbbbbbb..",
	".bmmmmmmmmmmmmb.",
	"bBmmmmmmmmmmmmBb",
	"DbBmmBbmmbBmmBbD",
]
FACE32 = overlay(overlay(overlay(up(FACE16), EYE32, 1, 2), EYE32, 17, 2), MOUTH32, 4, 10)
FACE_PAL = {
	"d": SK[2], "D": SK[1], "t": SK[4], "T": SK[6], "E": CYAN, "G": GL[5], "g": GL[3],
	"b": BN[3], "B": BN[4], "m": SK[0],
}
JAW16 = [
	"BbBbBbBbBb",
	"bbbbbbbbbb",
]
JAW32 = [
	"BBbBBbBBbBBbBBbBBbBB",
	"BbbBbbBbbBbbBbbBbbBb",
	"bbbbbbbbbbbbbbbbbbbb",
	"aabbaabbaabbaabbaabb",
]
JAW_PAL = {"b": BN[3], "B": BN[5], "a": BN[2]}

# Feeler (crossed planes, 4x5 per face): a sensor tendril stalk with a glowing tip
ANT16 = [
	"..E.",
	".EG.",
	".Gc.",
	".ca.",
	".aa.",
]
ANT32 = [
	"....EE..",
	"...EEE..",
	"..EEG...",
	"..EGG...",
	"..GGc...",
	"..Gcc...",
	"..cca...",
	"..caab..",
	"..aab...",
	"..aaa...",
]
ANT_PAL = {"a": GL[0], "b": GL[1], "c": GL[2], "G": GL[4], "E": CYAN}


def paint(s):
	"""The Scuttler: a chunky sculk carapace wider than its barrel, face jutting out in front, bone pincers and ribs."""
	cv = Canvas(s)
	glow = set()
	F = {name: faces(u, v, w, h, d) for name, u, v, w, h, d in BOXES}

	# Shell: tray on top (a darker socket where the barrel sits, glowing pores), sculk sides with a teal top edge and a
	# skirt of catalyst-bone plates along the bottom
	sh = F["shell"]
	rim = sculk(s, 1, 0.05, 1, glow)
	socket = sculk(s, -1, 0.10, 2, glow)

	def tray(x, y, Wd, Ht, X, Y):
		tx, ty = x // s, y // s
		if 4 <= tx < 16 and 3 <= ty < 16:
			if tx in (4, 15) or ty in (3, 15):
				return SK[0]
			return socket(x, y, Wd, Ht, X, Y)
		return rim(x, y, Wd, Ht, X, Y)
	cv.face(sh["top"], tray)
	cv.face(sh["bottom"], sculk(s, -1, 0.0, 3))
	for side in ("front", "back", "left", "right"):
		base = sculk(s, 1 if side in ("left", "right") else 0, 0.07, 4, glow)

		def skirt(x, y, Wd, Ht, X, Y, base=base):
			fx, fy = (x + 0.5) / s, (y + 0.5) / s
			if fy < 1:
				return SK[6] if (X // s + (X % 2 if s == 2 else 0)) % 3 else SK[5]
			lx = fx % 5.0
			arc = 4.2 - 1.6 * (1 - ((lx - 2.5) / 2.5) ** 2)
			if fy >= arc:
				if lx < 0.5 or lx > 4.5:
					return BN[0]
				i = 4 if fy < arc + 0.5 * (1 if s == 1 else 1.5) else 3
				if fy > 5.5:
					i = 2
				g = h01(X // 2 + (Y % 2), Y, 5) if s == 2 else h01(X, Y, 6)
				if g > 0.88:
					i += 1
				elif g < 0.12:
					i -= 1
				return BN[max(0, min(5, i))]
			if fy >= arc - 0.5 * (2 if s == 1 else 1):
				return SK[1]
			return base(x, y, Wd, Ht, X, Y)
		cv.face(sh[side], skirt)

	for side, rect in F["belly"].items():
		cv.face(rect, sculk(s, -1, 0.03, 7))

	# Bone lip round the tray
	for name in ("lip_fb", "lip_side"):
		for side, rect in F[name].items():
			if side == "top":
				cv.face(rect, bone(s, 5, 0, 0, 8))
			elif side == "bottom":
				cv.face(rect, solid(BN[0]))
			else:
				cv.face(rect, bone(s, 4, 0, 0, 8))

	# Head: face plate in front, sculk round it with a teal crown
	hd = F["head"]
	cv.face(hd["front"], grid_face(FACE16, FACE32, FACE_PAL, s, glow))
	cv.face(hd["top"], sculk(s, 2, 0.10, 12, glow))
	cv.face(hd["bottom"], sculk(s, -1, 0.0, 13))
	cv.face(hd["back"], sculk(s, -1, 0.0, 14))
	for side in ("left", "right"):
		cv.face(hd[side], sculk(s, 1, 0.08, 15, glow))

	# Jaw: bone with a row of teeth in front
	for side, rect in F["jaw"].items():
		if side == "front":
			cv.face(rect, grid_face(JAW16, JAW32, JAW_PAL, s))
		elif side == "top":
			cv.face(rect, solid(SK[0]))
		elif side == "bottom":
			cv.face(rect, bone(s, 2, 0, 0, 16))
		else:
			cv.face(rect, bone(s, 3, 0, 0, 16))

	# Mandibles: little shrieker bone fangs, pale tips
	for side, rect in F["mandible"].items():
		if side == "top":
			cv.face(rect, solid(BN[1]))
		elif side == "bottom":
			cv.face(rect, solid(BN[5]))
		else:
			cv.face(rect, lambda x, y, Wd, Ht, X, Y: BN[2] if y < Ht // 2 else BN[4])

	# Ribs: catalyst bone, slate root, a groove down the outer edge; tips paler, pointed
	for side, rect in F["rib"].items():
		if side == "top":
			cv.face(rect, solid(BN[4]))
		elif side == "bottom":
			cv.face(rect, solid(BN[0]))
		else:
			cv.face(rect, bone(s, 3, 2, 0, 18, grooves=True))
	for name in ("rib_tip", "back_tip"):
		for side, rect in F[name].items():
			if side == "top":
				cv.face(rect, solid(BN[5]))
			elif side == "bottom":
				cv.face(rect, solid(BN[2]))
			else:
				def tip(x, y, Wd, Ht, X, Y):
					fy = (y + 0.5) / s
					i = 5 if fy < 1 else (4 if fy < 3 else 3)
					if s == 2 and x == Wd - 1:
						i -= 1
					return BN[i]
				cv.face(rect, tip)

	# Legs: sculk thigh with a bone knee cap, sculk shin with a bone claw tip
	for side, rect in F["thigh"].items():
		if side in ("left", "right"):
			cv.face(rect, bone(s, 3, 0, 0, 25) if side == "left" else sculk(s, 0, 0.0, 26))
		else:
			base = sculk(s, 1 if side == "top" else 0, 0.08, 27, glow)

			def knee(x, y, Wd, Ht, X, Y, base=base):
				fx = (x + 0.5) / s
				if fx >= Wd / s - 1.5:
					return BN[4] if fx >= Wd / s - 1 else BN[2]
				return base(x, y, Wd, Ht, X, Y)
			cv.face(rect, knee)
	for side, rect in F["shin"].items():
		if side == "top":
			cv.face(rect, bone(s, 4, 0, 0, 28))
		elif side == "bottom":
			cv.face(rect, solid(BN[2]))
		else:
			base = sculk(s, 1, 0.06, 29, glow)

			def shin(x, y, Wd, Ht, X, Y, base=base):
				r = y // s
				if r >= 9:
					i = 4 if r == 9 else 3
					if s == 2 and x == Wd - 1:
						i -= 1
					return BN[i]
				if r == 8:
					return BN[1] if (x // s) % 2 == 0 else SK[3]
				if r == 0:
					return BN[2]
				return base(x, y, Wd, Ht, X, Y)
			cv.face(rect, shin)

	# Feelers: tendril planes
	for name in ("ant_a", "ant_b"):
		for side, rect in F[name].items():
			if rect[2] and rect[3]:
				cv.face(rect, grid_face(ANT16, ANT32, ANT_PAL, s, glow, "E", mirror=side in ("back", "left")))
	return cv.img, glow


def glow_layer(s, glow):
	img = Image.new("RGBA", (W * s, H * s), (0, 0, 0, 0))
	px = img.load()
	for X, Y in glow:
		px[X, Y] = CYAN + (255,)
	return img


# Spawn egg (26.x style, specs/textures.md): a sculk egg lit from the top left with glowing sensor spots, a bone rib curling
# up each side and crab-leg claw tips poking out at the bottom
EGG_WIDTHS = {1: 4, 2: 6, 3: 8, 4: 8, 5: 10, 6: 10, 7: 10, 8: 12, 9: 12, 10: 12, 11: 12, 12: 10, 13: 8, 14: 6}
EGG_SPOTS = [(6, 4), (10, 7), (5, 10), (9, 11)]
EGG_BONE = {
	# left rib (lit side) and right rib (shade side), two pixels wide at the root, curling up and in
	(1, 6): "B", (1, 7): "B", (1, 8): "b", (1, 9): "s", (2, 6): "b", (2, 7): "b", (2, 8): "b", (2, 9): "s",
	(2, 5): "B", (2, 4): "W", (3, 4): "B", (3, 3): "W",
	(14, 6): "b", (14, 7): "b", (14, 8): "s", (14, 9): "s", (13, 6): "b", (13, 7): "s", (13, 8): "s", (13, 9): "s",
	(13, 5): "b", (13, 4): "B", (12, 4): "b", (12, 3): "B",
	# crab legs: sculk roots, bone claw tips
	(2, 12): "D", (1, 13): "b", (1, 14): "B", (3, 13): "D", (3, 14): "b", (2, 15): "B",
	(13, 12): "D", (14, 13): "s", (14, 14): "b", (12, 13): "D", (12, 14): "s", (13, 15): "b",
}


def egg_grid():
	rows = []
	for y in range(16):
		row = []
		w = EGG_WIDTHS.get(y, 0)
		x0 = 8 - w // 2
		x1 = x0 + w - 1
		for x in range(16):
			ch = "."
			if w and x0 <= x <= x1:
				wn = EGG_WIDTHS.get(y + 1, 0)
				below_out = not (wn and 8 - wn // 2 <= x <= 8 - wn // 2 + wn - 1)
				wp = EGG_WIDTHS.get(y - 1, 0)
				above_out = not (wp and 8 - wp // 2 <= x <= 8 - wp // 2 + wp - 1)
				if x == x1 or below_out:
					ch = "K"
				elif x == x0 or above_out:
					ch = "T" if (x - x0) + y < 9 else "D"
				else:
					light = (x - 7.5) / 6 + (y - 7.5) / 7
					n = blob(x + 0.5, y + 0.5, 77, 2.2)
					if n > 0.6:
						ch = "T" if light < 0.0 else "t"
					elif n > 0.42:
						ch = "t" if light < 0.3 else "d"
					else:
						ch = "d" if light < 0.45 else "D"
			row.append(ch)
		rows.append(row)
	for x, y in EGG_SPOTS:
		rows[y][x] = "E"
		for dx, dy in ((1, 0), (0, 1)):
			if rows[y + dy][x + dx] in "dDt":
				rows[y + dy][x + dx] = "g"
	for (x, y), ch in EGG_BONE.items():
		rows[y][x] = ch
	return ["".join(r) for r in rows]


EGG_GRID = egg_grid()
EGG_PAL = {
	"K": (4, 14, 18), "D": SK[1], "d": SK[2], "t": SK[4], "T": SK[6], "E": CYAN, "g": GL[3],
	"s": BN[0], "b": BN[2], "B": BN[4], "W": BN[5],
}
EGG_MAT = {"D": "sk", "d": "sk", "t": "sk", "T": "sk", "s": "bn", "b": "bn", "B": "bn", "W": "bn", "E": "gl", "g": "gl"}


def egg(s):
	if s == 1:
		return pixelart.render(EGG_GRID, EGG_PAL)
	return pixelart.render32(EGG_GRID, EGG_PAL, material=EGG_MAT, outline="K", cf=True, grain=("sk",), seed=4)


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
		bg.resize((1024, 512), Image.NEAREST).save(d / f"scuttler-uv-{16 * s}.png")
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
