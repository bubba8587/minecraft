#!/usr/bin/env python3
# dte:C8,B16
"""Amethyst Golem entity textures (one per look) and spawn egg, 16x (vanilla style) and 32x (Faithful 32x style).

Palette: vanilla's amethyst cluster and bud crystal ramp (lilac to pink), all amethyst, plus deep geode purples for
the mouth and belly hole. The 32x is drawn at 32x from the same face plan (specs/textures.md, "No scripted
upscales"): amethyst surfaces carry Faithful 32x's amethyst block grain, the egg wears Faithful 32x's medium amethyst
bud as its crown, and facets, pits, robes and the egg are drawn at 32x. Box sizes, UV offsets and part rotations are read from AmethystGolemModel.java
(one method per look), so the texture can't drift from the model; overlapping UVs fail the run.

Usage: python3 make_amethyst_golem_textures.py [--dark-eyes] [--preview DIR]
"""
import math
import re
import sys
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))
import pixelart  # noqa: E402
import faithful_mat as fm  # noqa: E402
import faithful32  # noqa: E402

RES = HERE.parent / "src" / "main" / "resources"
JAVA = HERE.parent / "src/client/java/io/github/bubba8587/bubbas_world_tweaks/client/golem/AmethystGolemModel.java"
PACK32 = RES / "resourcepacks" / "bubbas_world_tweaks_32x"
ENTITY_DIR = Path("assets/bubbas_world_tweaks/textures/entity/amethyst_golem")
EGG = Path("assets/bubbas_world_tweaks/textures/item/amethyst_golem_spawn_egg.png")

# Material ramps, darkest to lightest (vanilla block colours)
# Crystal ramp (amethyst cluster / buds)
CRY = [(100, 71, 158), (122, 91, 181), (141, 106, 204), (179, 142, 243), (207, 160, 243), (254, 203, 230),
	(255, 253, 213)]
RAMPS = {
	"ame": [(84, 57, 138)] + CRY[:5],
	"cry": [(84, 57, 138)] + CRY,
	"dark": [(30, 18, 52), (46, 26, 82), (70, 43, 125)],
}
BASE = {"ame": 4, "cry": 3, "dark": 1}
EYE = (27, 22, 44)
GLINT = (240, 245, 244)
EYE_WHITE = (240, 245, 244)
PUPIL = (46, 26, 82)
EYE_RIM = (100, 71, 158)
DARK_EYES = False
# 32x surfaces: Faithful 32x's amethyst block grain on amethyst, its medium bud on the egg
AME32 = fm.Material("block/amethyst_block.png", contrast=0.9, mix=0.3, lo=0.75, hi=1.3)
BUD32 = "block/medium_amethyst_bud.png"
EGG_AME32 = fm.Material("block/amethyst_block.png", contrast=0.5, mix=0.2, lo=0.85, hi=1.2)



def java_parts(method):
	"""[(part, [(u, v, x, y, z, w, h, d)], (px, py, pz, xRot, yRot, zRot))] from one createXLayer() method of the model."""
	src = JAVA.read_text()
	i = src.index(f"static LayerDefinition {method}(")
	body = src[i:src.index("return LayerDefinition.create", i)]
	num = lambda t: float(t.strip().rstrip("Ff"))
	out = []
	for m in re.finditer(r'addOrReplaceChild\("(\w+)"', body):
		j, depth = m.end() - len(m.group(1)) - 3, 0
		for k in range(j, len(body)):
			depth += {"(": 1, ")": -1}.get(body[k], 0)
			if depth == 0:
				break
		call = body[j:k]
		cubes = [(int(u), int(v), *map(num, box.split(",")))
			for u, v, box in re.findall(r"texOffs\((\d+), (\d+)\)\s*\.addBox\(([^)]*)\)", call)]
		pose = re.search(r"PartPose\.(offsetAndRotation|offset)\(([^)]*)\)", call)
		vals = list(map(num, pose.group(2).split(","))) if pose else []
		out.append((m.group(1), cubes, tuple(vals + [0.0] * (6 - len(vals)))))
	return out


def boxes(method, names):
	"""(name, u, v, w, h, d) per cube and each cube's part rotation, naming a part's cubes in order; checks UVs don't overlap."""
	out, rot, used = [], {}, {}
	for part, cubes, pose in java_parts(method):
		if len(names.get(part, ())) != len(cubes):
			raise SystemExit(f"{method}: part {part} has {len(cubes)} cubes, names {names.get(part)}")
		for name, (u, v, x, y, z, w, h, d) in zip(names[part], cubes):
			w, h, d = int(w), int(h), int(d)
			out.append((name, u, v, w, h, d))
			rot[name] = pose[3:]
			for fx, fy, fw, fh in faces(u, v, w, h, d).values():
				for yy in range(fy, fy + fh):
					for xx in range(fx, fx + fw):
						if xx >= 64 or yy >= 64 or used.setdefault((xx, yy), name) != name:
							raise SystemExit(f"{method}: {name} UV at {xx},{yy} overlaps {used.get((xx, yy))} or leaves the sheet")
	return out, rot


# Vanilla entity lighting (Lighting.DIFFUSE_LIGHT_0/1, light.glsl): 0.4 ambient + 0.6 per light, for a golem facing the camera
_L0 = (0.2, 1.0, -0.7)
_L1 = (-0.2, 1.0, 0.7)
_NORMAL = {"top": (0, -1, 0), "bottom": (0, 1, 0), "front": (0, 0, -1), "back": (0, 0, 1), "right": (-1, 0, 0), "left": (1, 0, 0)}


def light(face, rot):
	"""In-game brightness (0.4-1) of a face of a cube on a part rotated by (xRot, yRot, zRot), as ModelPart applies them (Z, Y, X)."""
	x, y, z = _NORMAL[face]
	rx, ry, rz = rot
	y, z = math.cos(rx) * y - math.sin(rx) * z, math.sin(rx) * y + math.cos(rx) * z
	x, z = math.cos(ry) * x + math.sin(ry) * z, -math.sin(ry) * x + math.cos(ry) * z
	x, y = math.cos(rz) * x - math.sin(rz) * y, math.sin(rz) * x + math.cos(rz) * y
	n = (-x, -y, z)  # the renderer flips model x and y
	dot = lambda l: max(0.0, sum(a * b for a, b in zip(l, n)) / math.sqrt(sum(a * a for a in l)))
	return min(1.0, 0.4 + 0.6 * (dot(_L0) + dot(_L1)))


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


CROWNED_PARTS = {
	"body": ["body"], "head": ["skull", "cheek_r", "cheek_l", "throat"], "jaw": ["jaw"], "crystals": [],
	"crystal_center": ["crystal_center", "mid_center", "tip_center"], "crystal_left": ["crystal_left", "tip_left"],
	"crystal_right": ["crystal_right", "tip_right"], "crystal_back": ["crystal_back", "tip_back"],
	"right_arm": ["arm_r"], "left_arm": ["arm_l"], "right_leg": ["leg_r"], "left_leg": ["leg_l"],
}
BOXES, ROT = boxes("createBodyLayer", CROWNED_PARTS)


class Canvas:
	def __init__(self, s):
		self.s = s
		self.img = Image.new("RGBA", (64 * s, 64 * s), (0, 0, 0, 0))
		self.px = self.img.load()

	def face(self, rect, fn):
		"""fn(x, y, W, H, X, Y) -> colour, x/y local and X/Y absolute output pixels."""
		x0, y0, w, h = (c * self.s for c in rect)
		for y in range(h):
			for x in range(w):
				c = fn(x, y, w, h, x0 + x, y0 + y)
				if c is not None:
					self.px[x0 + x, y0 + y] = tuple(c) + (255,)


def shade(mat, level):
	r = RAMPS[mat]
	return r[max(0, min(len(r) - 1, level))]


def fill(mat, X, Y, s, bias=0, seed=0):
	"""Material grain: 16x per-pixel mottling one shade either way, no pink glints (they go beige in shade); 32x Faithful's amethyst block."""
	base = BASE[mat] + bias
	if s == 1:
		n = pixelart.hash01(X, Y, seed + 11)
		m = pixelart.hash01(X // 2, Y // 2, seed + 5)
		off = 0
		if n < 0.14:
			off = -1
		elif n > 0.84:
			off = 1
		if m > 0.9 and mat == "ame" and off < 1:
			off += 1
		return shade(mat, base + off)
	c = shade(mat, base)
	return AME32.at(X, Y, c) if mat == "ame" else c


def grid_at(rows16, rows32, s, x, y):
	rows = rows16 if s == 1 else rows32
	return rows[y][x]


# Face features: one character per pixel at 16x and at 32x (same layout, refined at 32x)
# a amethyst, A amethyst without dark grain (round the face), s amethyst one shade down, l one up, W eye white, P pupil, r eye rim, e dark eye, w dark-eye glint,
# k eye rim (dark eyes), d mouth/geode dark, D darkest, k/j geode rim, p crystal pink, q crystal lilac,
# K crystal light lilac, x budding pit, m mouth line, n mouth corner
FACE16 = [
	"llllllll",
	"AWPAAPWA",
	"AWPAAPWA",
	"AAAAAAAA",
]
FACE32 = [
	"llllllllllllllll",
	"aaaaaaaaaaaaaaaa",
	"aarWWraaaarWWraa",
	"arWWWWraarWWWWra",
	"arWWPPraarPPWWra",
	"arWWPPraarPPWWra",
	"aarWWraaaarWWraa",
	"aassssaaaassssaa",
]
FACE16_DARK = [
	"llllllll",
	"aweaawea",
	"aeeaaeea",
	"aaaaaaaa",
]
FACE32_DARK = [
	"llllllllllllllll",
	"llllllllllllllll",
	"aakeekaaaakeekaa",
	"aaeweeaaaaeweeaa",
	"aaeeeeaaaaeeeeaa",
	"aaeeeeaaaaeeeeaa",
	"aakeekaaaakeekaa",
	"aaaaaaaaaaaaaaaa",
]

# Smile on the jaw (drops open when singing); soft corners
JAW16 = [
	"cuuc",
	"AAAA",
]
JAW32 = [
	"naaaaaan",
	"anmmmmna",
	"aaaaaaaa",
	"aaaaaaaa",
]
CHEEK_R16 = ["AA", "AA"]
CHEEK_L16 = ["AA", "AA"]
CHEEK_R32 = ["aaaa", "aaaa", "aaaa", "aaaa"]
CHEEK_L32 = ["aaaa", "aaaa", "aaaa", "aaaa"]

SOUND16 = [
	"aaaaaaaa",
	"aaaaaaaa",
	"aaakkaaa",
	"aakDdkaa",
	"aakqpkaa",
	"aaakkaaa",
]


def sound32(x, y):
	"""The belly's geode hole at 32x: deep amethyst rim, dark inside with crystals growing up from the bottom."""
	if y < 2:
		return "a"
	dx, dy = x + 0.5 - 8.0, y + 0.5 - 7.6
	r = (dx * dx + dy * dy) ** 0.5
	if r > 3.9:
		return "a"
	if r > 2.4:
		return "k" if dx + dy < -1.0 else "j"
	if dy > 0.6 and abs(dx) < 1.6:
		return "p" if (x, y) == (8, 7) else "q"
	if dx + dy < 0:
		return "D"
	return "d"


SOUND32 = ["".join(sound32(x, y) for x in range(16)) for y in range(12)]


# Budding-amethyst pits on the back
BACK16 = [
	"ssssssss",
	"aaaaaaaa",
	"aKaaaaaa",
	"axaaaaKa",
	"aaaaaaxa",
	"aaaKaaaa",
]


def pits32(rows16):
	"""Budding pits at 32x for a 16x pit plan: each K/x pair a lit rim round a dark socket, drawn at 32x."""
	h, w = len(rows16) * 2, len(rows16[0]) * 2
	g = [["a"] * w for _ in range(h)]
	for y, row in enumerate(rows16):
		for x, ch in enumerate(row):
			if ch in "sl":
				for yy in (2 * y, 2 * y + 1):
					for xx in (2 * x, 2 * x + 1):
						g[yy][xx] = ch
	for y, row in enumerate(rows16):
		for x, ch in enumerate(row):
			if ch == "K":
				for dx, dy, c in ((1, 0, "K"), (2, 0, "K"), (0, 1, "K"), (1, 1, "B"), (2, 1, "x"), (3, 1, "s"),
						(0, 2, "K"), (1, 2, "x"), (2, 2, "D"), (3, 2, "s"), (1, 3, "s"), (2, 3, "s")):
					if 0 <= 2 * x + dx < w and 0 <= 2 * y + dy < h:
						g[2 * y + dy][2 * x + dx] = c
			elif ch in "bB":
				g[2 * y][2 * x] = "b"
				g[2 * y][2 * x + 1] = "B"
				g[2 * y + 1][2 * x] = "B" if ch == "B" else "b"
				g[2 * y + 1][2 * x + 1] = "b"
	return ["".join(r) for r in g]


BACK32 = pits32(BACK16)


def feature(ch):
	return {
		"e": EYE, "w": GLINT, "k": RAMPS["ame"][1], "j": RAMPS["ame"][2], "d": RAMPS["dark"][1], "D": RAMPS["dark"][0],
		"m": RAMPS["dark"][1], "n": RAMPS["dark"][2], "c": RAMPS["ame"][2], "u": RAMPS["ame"][1], "p": RAMPS["cry"][6], "q": RAMPS["cry"][4],
		"W": EYE_WHITE, "P": PUPIL, "r": EYE_RIM, "x": RAMPS["cry"][1], "K": RAMPS["cry"][5],
		"b": RAMPS["dark"][2], "B": RAMPS["ame"][1],
	}.get(ch)


def featured(rows16, rows32, s, seed=0, bias=0, white=None):
	"""Feature grid on a face; bias shifts the amethyst ("a", "A", "s", "l"); "H" is white for the face's light (white)."""
	def fn(x, y, W, H, X, Y):
		ch = grid_at(rows16, rows32, s, x, y)
		if ch == "A":
			c = fill("ame", X, Y, s, bias, seed)
			return c if sum(c) >= sum(shade("ame", BASE["ame"] + bias)) else shade("ame", BASE["ame"] + bias)
		if ch in "aslL":
			return fill("ame", X, Y, s, {"a": 0, "s": -1, "l": 1, "L": 2}[ch] + bias, seed)
		if ch == "H":
			return white
		return feature(ch)
	return fn


S = 1  # current scale while painting (set per canvas)


def mat_face(mat, bias=0, bottom_dark=True, seed=0):
	def fn(x, y, W, H, X, Y):
		b = bias
		if bottom_dark and y >= H - S:
			b -= 1
		return fill(mat, X, Y, S, b, seed)
	return fn


def banded(rows, seed=0):
	"""rows: list of (material, bias) per 16x row, top to bottom; the last S rows of each band step one darker."""
	def fn(x, y, W, H, X, Y):
		r = y // S
		mat, b = rows[r]
		nxt = rows[r + 1] if r + 1 < len(rows) else None
		if nxt is not None and nxt != (mat, b) and y % S == S - 1:
			b -= 1
		return fill(mat, X, Y, S, b, seed)
	return fn


def dark_inside():
	def fn(x, y, W, H, X, Y):
		n = pixelart.hash01(X // S, Y // S, 4)
		return RAMPS["dark"][0] if n < 0.35 else RAMPS["dark"][1]
	return fn


def jaw_top():
	# inside of the lower jaw: dark, a lip one shade lighter along the front edge
	def fn(x, y, W, H, X, Y):
		return RAMPS["dark"][2] if y >= H - S else RAMPS["dark"][1]
	return fn


def top_skull():
	# budding-dark bed where the crystals grow out, a shaded ring round it (cx, cz in face texels)
	def fn(x, y, W, H, X, Y):
		fx, fy = (x + 0.5) / S, (y + 0.5) / S
		dx, dy = (fx - 4.0) / 3.3, (fy - 3.6) / 2.9
		r = (dx * dx + dy * dy) ** 0.5
		wob = (pixelart.hash01(int(fx * 2), int(fy * 2), 31) - 0.5) * 0.25
		if r < 0.45:
			return RAMPS["dark"][2] if pixelart.hash01(X // S, Y // S, 8) > 0.4 else RAMPS["ame"][1]
		if r < 0.8 + wob:
			return fill("ame", X, Y, S, -2, 2)
		return fill("ame", X, Y, S, 1, 2)
	return fn


# Whites: cream-white on up-facing faces (full light), cool near-white on shaded faces (cream goes khaki there,
# pink-white goes mauve); pink-white only as a mid-tone between white and lilac
CREAM = (255, 251, 236)
ICE = (250, 248, 255)
PINKW = CRY[5]


def prism(rot, face, tip=False, mid=False):
	"""Crystal shaft like the vanilla cluster: white point and top, white ridge up well-lit faces, pink-white mid-tone.
	White only where the game's shading leaves it white (rot: the crystal's part rotation), lilac where it would go grey."""
	lum = light(face, rot) if face not in ("top", "bottom") else 1.0
	bright, lit = lum >= 0.78, lum >= 0.68

	def fn(x, y, W, H, X, Y):
		if face == "top":
			return CREAM
		if face == "bottom":
			return shade("cry", 2)
		if tip:
			return ICE if lit else shade("cry", 4)
		t = y / max(1, H - 1)
		col, ncol = x // S, W // S
		if mid:
			if y < H // 2:
				return ICE if lit and (col == 0 or bright) else (PINKW if lit else shade("cry", 4))
			return shade("cry", 4 if col == 0 else 3)
		if col == 0:
			if lit and t <= (0.75 if bright else 0.5):
				return ICE
			if t <= (0.85 if bright else 0.6):
				return PINKW if lit else shade("cry", 4)
			return shade("cry", 3)
		if col == ncol - 1:
			return shade("cry", (4 if lit else 3) - (2 if t > 0.6 else (1 if t > 0.3 else 0)))
		if t <= (0.5 if bright else 0.3):
			return PINKW if lit else shade("cry", 4)
		return shade("cry", (4 if t <= 0.75 else 3))
	return fn


# Facet stamps: chunky white facets, a light lilac rim and a dark facet edge below. C brightest, W white,
# l light lilac, s shadow facet, . untouched. The 32x versions are drawn at 32x with one-pixel facet edges.
STAMPS = {
	"big": (["CWl", "Wls", "ls."], [
		"CWWWl.",
		"WCWls.",
		"WWlls.",
		"Wlls..",
		"lss...",
		"s.....",
	]),
	"small": (["WW", "ls"], [
		"CWWl",
		"WCls",
		"lls.",
		"s...",
	]),
	"tall": (["Wl", "Ws", "s."], [
		"CWl.",
		"WCls",
		"WWs.",
		"Wls.",
		"ls..",
		"s...",
	]),
	"cap": (["CWW", "WWl", "Wls"], [
		"CCWWWl",
		"CWCWls",
		"WWWls.",
		"WWls..",
		"Wls...",
		"ls....",
	]),
}

# (box, face) -> [(stamp, x, y, mirrored)] in 16x face pixels; none on the head front so the eyes stay clear
FACETS = {
	("skull", "top"): [("big", 0, 0, False), ("big", 5, 0, True), ("small", 0, 5, False), ("small", 6, 5, True)],
	("skull", "back"): [("big", 0, 0, False), ("small", 6, 0, True)],
	("skull", "right"): [("small", 1, 0, False), ("small", 4, 2, False)],
	("skull", "left"): [("small", 4, 0, True), ("small", 1, 2, True)],
	("body", "front"): [("big", 0, 0, False), ("small", 6, 0, True), ("tall", 6, 3, True)],
	("body", "back"): [("big", 5, 0, True), ("small", 0, 0, False), ("small", 3, 2, False)],
	("body", "right"): [("small", 1, 0, False), ("small", 2, 3, False)],
	("body", "left"): [("small", 2, 0, True), ("small", 1, 3, True)],
	("arm_r", "top"): [("cap", 0, 0, False)],
	("arm_l", "top"): [("cap", 0, 0, True)],
	("arm_r", "front"): [("small", 0, 0, False), ("small", 1, 4, False)],
	("arm_l", "front"): [("small", 1, 0, True), ("small", 0, 4, True)],
	("arm_r", "right"): [("tall", 0, 0, False), ("small", 1, 4, False)],
	("arm_l", "left"): [("tall", 1, 0, True), ("small", 0, 4, True)],
	("arm_r", "back"): [("small", 1, 0, True)],
	("arm_l", "back"): [("small", 0, 0, False)],
	("leg_r", "front"): [("small", 0, 0, False)],
	("leg_l", "front"): [("small", 1, 0, True)],
	("leg_r", "right"): [("small", 1, 0, False)],
	("leg_l", "left"): [("small", 1, 0, True)],
	("cheek_r", "right"): [("small", 1, 0, False)],
	("cheek_l", "left"): [("small", 1, 0, True)],
}


# Side faces (half light in game): lilac-white, which keeps its hue where white would go grey
SIDE_WHITE = ((242, 230, 255), (228, 208, 255))


def facets(cv, rect, stamps, top, side):
	x0, y0, w, h = rect
	s = cv.s
	if side:
		pal = {"C": SIDE_WHITE[0], "W": SIDE_WHITE[1], "l": CRY[4], "s": RAMPS["ame"][2]}
	else:
		pal = {"C": (255, 255, 250) if top else (255, 255, 255), "W": CREAM if top else ICE, "l": CRY[4], "s": RAMPS["ame"][2]}
	for name, sx, sy, mirror in stamps:
		grid = STAMPS[name][0 if s == 1 else 1]
		for gy, row in enumerate(grid):
			if mirror:
				row = row[::-1]
			for gx, ch in enumerate(row):
				x, y = sx * s + gx, sy * s + gy
				if ch == "." or not (0 <= x < w * s and 0 <= y < h * s):
					continue
				cv.px[x0 * s + x, y0 * s + y] = pal[ch] + (255,)


def paint(s):
	global S
	S = s
	cv = Canvas(s)
	F = {name: faces(u, v, w, h, d) for name, u, v, w, h, d in BOXES}

	# Head
	sk = F["skull"]
	cv.face(sk["top"], top_skull())
	cv.face(sk["bottom"], dark_inside())
	face16, face32 = (FACE16_DARK, FACE32_DARK) if DARK_EYES else (FACE16, FACE32)
	cv.face(sk["front"], featured(face16, face32, s, 1))
	for side in ("right", "left", "back"):
		cv.face(sk[side], mat_face("ame", 0, False, 1))
	for name, inner in (("cheek_r", "left"), ("cheek_l", "right")):
		for side, rect in F[name].items():
			if side == inner or side == "top":
				cv.face(rect, dark_inside())
			elif side == "front":
				r16, r32 = (CHEEK_R16, CHEEK_R32) if name == "cheek_r" else (CHEEK_L16, CHEEK_L32)
				cv.face(rect, featured(r16, r32, s, 1))
			else:
				cv.face(rect, mat_face("ame", -1 if side == "bottom" else 0, side != "bottom", 1))
	for side, rect in F["throat"].items():
		if side in ("front", "top"):
			cv.face(rect, dark_inside())
		else:
			cv.face(rect, mat_face("ame", -1 if side == "bottom" else 0, side != "bottom", 1))
	for side, rect in F["jaw"].items():
		if side == "front":
			cv.face(rect, featured(JAW16, JAW32, s, 1))
		elif side in ("top", "back"):
			cv.face(rect, dark_inside() if side == "back" else jaw_top())
		else:
			cv.face(rect, mat_face("ame", -1, True, 1))

	# Body: geode sound hole on the belly, shadow under the head
	bd = F["body"]
	cv.face(bd["front"], featured(SOUND16, SOUND32, s, 3))
	cv.face(bd["back"], featured(BACK16, BACK32, s, 3))
	for side in ("right", "left"):
		rows = [("ame", -1)] + [("ame", 0)] * 5
		cv.face(bd[side], banded(rows, 3))
	cv.face(bd["top"], mat_face("ame", -1, False, 3))
	cv.face(bd["bottom"], mat_face("ame", -2, False, 3))

	# Arms: amethyst, hands a shade deeper
	for name in ("arm_r", "arm_l"):
		rows = [("ame", 1)] + [("ame", 0)] * 4 + [("ame", -1), ("ame", -1)]
		for side, rect in F[name].items():
			if side == "top":
				cv.face(rect, mat_face("ame", 1, False, 5))
			elif side == "bottom":
				cv.face(rect, mat_face("ame", -2, False, 5))
			else:
				cv.face(rect, banded(rows, 5))

	# Legs: amethyst, feet a shade deeper
	for name in ("leg_r", "leg_l"):
		rows = [("ame", 0), ("ame", 0), ("ame", -1), ("ame", -1)]
		for side, rect in F[name].items():
			if side == "top":
				cv.face(rect, mat_face("ame", -1, False, 7))
			elif side == "bottom":
				cv.face(rect, mat_face("ame", -3, False, 7))
			else:
				cv.face(rect, banded(rows, 7))

	# Crystals
	for name in ("crystal_center", "mid_center", "crystal_left", "crystal_right", "crystal_back"):
		for side, rect in F[name].items():
			cv.face(rect, prism(ROT[name], side, mid=name == "mid_center"))
	for name in ("tip_center", "tip_left", "tip_right", "tip_back"):
		for side, rect in F[name].items():
			cv.face(rect, prism(ROT[name], side, tip=True))

	for (name, side), stamps in FACETS.items():
		facets(cv, F[name][side], stamps, side == "top", side in ("left", "right"))
	return cv.img



# ---- Alternative looks (AmethystGolemLook): same palette, whites and crystal rules, their own shapes ----

def budded(spots, bias=1, seed=2):
	"""Top face with a budding-dark bed where each crystal grows out ((cx, cy, rx, ry) in 16x face texels) and a shaded ring round it."""
	def fn(x, y, W, H, X, Y):
		fx, fy = (x + 0.5) / S, (y + 0.5) / S
		r = min((((fx - cx) / rx) ** 2 + ((fy - cy) / ry) ** 2) ** 0.5 for cx, cy, rx, ry in spots)
		wob = (pixelart.hash01(int(fx * 2), int(fy * 2), 31) - 0.5) * 0.25
		if r < 0.45:
			return RAMPS["dark"][2] if pixelart.hash01(X // S, Y // S, 8) > 0.4 else RAMPS["ame"][1]
		if r < 0.8 + wob:
			return fill("ame", X, Y, S, bias - 3, seed)
		return fill("ame", X, Y, S, bias, seed)
	return fn


def white_for(side):
	"""The white that stays white on a face: cream on top, cool white front and back, lilac-white on the sides."""
	return CREAM if side == "top" else (SIDE_WHITE[1] if side in ("left", "right") else ICE)


def crystal(cv, F, rot, name, **kw):
	for side, rect in F[name].items():
		cv.face(rect, prism(rot[name], side, **kw))


def head_mouth(cv, F, cheeks=("cheek_r", "cheek_l"), throat="throat", jaw16=None, jaw32=None, cheek=("AA", "aaaa"), bias=0):
	"""Cheeks, the back of the mouth and the jaw, dark inside, as the Crowned look paints them."""
	for name, inner in ((cheeks[0], "left"), (cheeks[1], "right")):
		for side, rect in F[name].items():
			if side == inner or side == "top":
				cv.face(rect, dark_inside())
			elif side == "front":
				r16 = [cheek[0][:rect[2]]] * rect[3]
				cv.face(rect, featured(r16, [cheek[1][:rect[2] * 2]] * (rect[3] * 2), S, 1, bias))
			else:
				cv.face(rect, mat_face("ame", (-1 if side == "bottom" else 0) + bias, side != "bottom", 1))
	if throat:
		for side, rect in F[throat].items():
			if side in ("front", "top"):
				cv.face(rect, dark_inside())
			else:
				cv.face(rect, mat_face("ame", (-1 if side == "bottom" else 0) + bias, side != "bottom", 1))
	for side, rect in F["jaw"].items():
		if side == "front":
			cv.face(rect, featured(jaw16, jaw32, S, 1, bias))
		elif side in ("top", "back"):
			cv.face(rect, dark_inside() if side == "back" else jaw_top())
		else:
			cv.face(rect, mat_face("ame", -1 + bias, True, 1))


def limb(cv, F, name, rows, top=1, bottom=-2, seed=5):
	"""Arm, leg or fist: banded sides (rows of (material, bias) top to bottom), a lit top and a dark sole."""
	for side, rect in F[name].items():
		if side == "top":
			cv.face(rect, mat_face("ame", top, False, seed))
		elif side == "bottom":
			cv.face(rect, mat_face("ame", bottom, False, seed))
		else:
			cv.face(rect, banded(rows, seed))


def stamp_all(cv, F, table):
	for (name, side), stamps in table.items():
		facets(cv, F[name][side], stamps, side == "top", side in ("left", "right"))


def face_map(bx):
	return {name: faces(u, v, w, h, d) for name, u, v, w, h, d in bx}


# Fork: a big domed head with big eyes, a small body with a crystal gem set in it, a two-pronged crystal fork on the dome
FORK_PARTS = {
	"body": ["body"], "head": ["skull", "dome", "cheek_r", "cheek_l", "throat"], "jaw": ["jaw"], "crystals": [],
	"crystal_center": ["stem", "bar"], "crystal_left": ["tine_l", "tip_l"], "crystal_right": ["tine_r", "tip_r"],
	"crystal_back": ["bud", "tip_back"], "right_arm": ["arm_r"], "left_arm": ["arm_l"], "right_leg": ["leg_r"], "left_leg": ["leg_l"],
}
FORK_FACE16 = [
	"llllllll",
	"AWWAAWWA",
	"AWPAAPWA",
	"AWPAAPWA",
	"AAAAAAAA",
]
FORK_FACE32 = [
	"llllllllllllllll",
	"aaaaaaaaaaaaaaaa",
	"aarWWraaaarWWraa",
	"arWWWWraarWWWWra",
	"arWWPPraarPPWWra",
	"arWWPPraarPPWWra",
	"arWWPPraarPPWWra",
	"aarWWraaaarWWraa",
	"aAAAAAAAAAAAAAAa",
	"AAAAAAAAAAAAAAAA",
]
# A crystal gem set in the belly: white top facet, lilac below, a deep rim
FORK_GEM16 = [
	"aaaaaa",
	"aakkaa",
	"akHKka",
	"akKqka",
	"aakkaa",
]
FORK_GEM32 = [
	"aaaaaaaaaaaa",
	"aaaaaaaaaaaa",
	"aaaaakkaaaaa",
	"aaaakHHkaaaa",
	"aaakHHHKkaaa",
	"aakHHHKKqkaa",
	"aakKKKqqqkaa",
	"aaakKqqqkaaa",
	"aaaakqqkaaaa",
	"aaaaakkaaaaa",
]
FORK_BACK16 = [
	"aaaaaa",
	"aKaaaa",
	"axaaKa",
	"aaaaxa",
	"aaaaaa",
]
FORK_FACETS = {
	("dome", "top"): [("small", 0, 0, False), ("small", 4, 0, True)],
	("skull", "back"): [("big", 0, 0, False), ("small", 6, 0, True)],
	("skull", "right"): [("small", 1, 0, False), ("small", 4, 2, False)],
	("skull", "left"): [("small", 4, 0, True), ("small", 1, 2, True)],
	("body", "front"): [("small", 0, 0, False), ("small", 4, 0, True)],
	("body", "back"): [("big", 3, 0, True), ("small", 0, 3, False)],
	("body", "right"): [("small", 1, 0, False)],
	("body", "left"): [("small", 1, 0, True)],
	("arm_r", "top"): [("small", 0, 0, False)],
	("arm_l", "top"): [("small", 0, 0, True)],
	("arm_r", "right"): [("tall", 0, 0, False)],
	("arm_l", "left"): [("tall", 1, 0, True)],
	("arm_r", "front"): [("small", 0, 0, False)],
	("arm_l", "front"): [("small", 0, 0, True)],
	("leg_r", "front"): [("small", 0, 0, False)],
	("leg_l", "front"): [("small", 1, 0, True)],
	("cheek_r", "right"): [("small", 1, 0, False)],
	("cheek_l", "left"): [("small", 1, 0, True)],
}


def bar_face(side):
	"""The fork's bar and stem: crystal lilac, a white top, white to lilac along the lit faces."""
	def fn(x, y, W, H, X, Y):
		if side == "top":
			return CREAM
		if side == "bottom":
			return shade("cry", 2)
		if side in ("left", "right"):
			return shade("cry", 3)
		t = x / max(1, W - 1)
		return ICE if t < 0.2 else (PINKW if t < 0.5 else shade("cry", 4 if t < 0.85 else 3))
	return fn


def paint_fork(s):
	global S
	S = s
	cv = Canvas(s)
	bx, rot = boxes("createForkLayer", FORK_PARTS)
	F = face_map(bx)
	sk = F["skull"]
	cv.face(sk["top"], mat_face("ame", 1, False, 1))
	cv.face(sk["bottom"], dark_inside())
	cv.face(sk["front"], featured(FORK_FACE16, FORK_FACE32, s, 1))
	for side in ("right", "left", "back"):
		cv.face(sk[side], mat_face("ame", 0, False, 1))
	dm = F["dome"]
	cv.face(dm["top"], budded([(3.0, 2.5, 1.9, 1.7)]))
	for side in ("front", "back", "left", "right", "bottom"):
		cv.face(dm[side], mat_face("ame", 1, False, 1))
	head_mouth(cv, F, jaw16=JAW16, jaw32=JAW32)

	bd = F["body"]
	cv.face(bd["front"], featured(FORK_GEM16, FORK_GEM32, s, 3, 0, ICE))
	cv.face(bd["back"], featured(FORK_BACK16, pits32(FORK_BACK16), s, 3))
	for side in ("right", "left"):
		cv.face(bd[side], banded([("ame", 0)] * 5, 3))
	cv.face(bd["top"], mat_face("ame", -1, False, 3))
	cv.face(bd["bottom"], mat_face("ame", -2, False, 3))
	for name in ("arm_r", "arm_l"):
		limb(cv, F, name, [("ame", 1)] + [("ame", 0)] * 2 + [("ame", -1)] * 2)
	for name in ("leg_r", "leg_l"):
		limb(cv, F, name, [("ame", 0), ("ame", -1), ("ame", -1)], top=-1, bottom=-3, seed=7)

	for name in ("stem", "bar"):
		for side, rect in F[name].items():
			cv.face(rect, bar_face(side))
	for name in ("tine_l", "tine_r", "bud"):
		crystal(cv, F, rot, name)
	for name in ("tip_l", "tip_r", "tip_back"):
		crystal(cv, F, rot, name, tip=True)
	stamp_all(cv, F, FORK_FACETS)
	return cv.img


# Shardback: a broad hunched body one shade deeper, a small low head with beady eyes, long arms with fists,
# crystals out of its hump, shoulders and lower back, a white crystal vein down its chest
SHARDBACK_PARTS = {
	"body": ["body", "hump"], "head": ["skull", "cheek_r", "cheek_l"], "jaw": ["jaw"], "crystals": [],
	"crystal_center": ["crystal_center", "mid_center", "tip_center"], "crystal_left": ["crystal_left", "tip_left"],
	"crystal_right": ["crystal_right", "tip_right"], "crystal_back": ["crystal_back", "tip_back"],
	"right_arm": ["arm_r", "fist_r"], "left_arm": ["arm_l", "fist_l"], "right_leg": ["leg_r"], "left_leg": ["leg_l"],
}
SB_FACE16 = [
	"lllllll",
	"AWPAPWA",
	"AAAAAAA",
]
SB_FACE32 = [
	"llllllllllllll",
	"aaaaaaaaaaaaaa",
	"arWWPPaaPPWWra",
	"arWWPPaaPPWWra",
	"aaaaaaaaaaaaaa",
	"AAAAAAAAAAAAAA",
]
SB_JAW16 = ["cuuuc", "AAAAA"]
SB_JAW32 = ["naaaaaaaan", "anmmmmmmna", "aaaaaaaaaa", "aaaaaaaaaa"]
# Chest: dark behind the mouth (seen when the jaw drops), a crystal vein below
SB_CHEST16 = [
	"aDDDDDDa",
	"aDDDDDDa",
	"aaaaaaaa",
	"aaakHkaa",
	"aakHqkaa",
	"aaakHkaa",
	"aaaakaaa",
]
SB_CHEST32 = [
	"aaDDDDDDDDDDDDaa",
	"aaDDDDDDDDDDDDaa",
	"aaDDDDDDDDDDDDaa",
	"aaDDDDDDDDDDDDaa",
	"aaaaaaaaaaaaaaaa",
	"aaaaaaaaaaaaaaaa",
	"aaaaaaakkaaaaaaa",
	"aaaaaakHHkaaaaaa",
	"aaaaakHHKqkaaaaa",
	"aaaakHHKqqkaaaaa",
	"aaaakHKqqkaaaaaa",
	"aaaaakHKqkaaaaaa",
	"aaaaaakHqkaaaaaa",
	"aaaaaaakkaaaaaaa",
]
SB_BACK16 = [
	"aaaaaaaa",
	"aKaaaaaa",
	"axabBbaa",
	"aabBBbaa",
	"aaabbaKa",
	"aKaaaaxa",
	"axaaaaaa",
]
SB_FACETS = {
	("body", "front"): [("small", 0, 2, False), ("small", 6, 2, True)],
	("body", "back"): [("big", 5, 0, True)],
	("body", "right"): [("small", 1, 0, False), ("tall", 3, 3, False)],
	("body", "left"): [("small", 3, 0, True), ("tall", 1, 3, True)],
	("body", "top"): [("small", 0, 4, False), ("small", 6, 4, True)],
	("skull", "top"): [("small", 0, 1, False), ("small", 5, 1, True)],
	("skull", "right"): [("small", 1, 0, False)],
	("skull", "left"): [("small", 2, 0, True)],
	("arm_r", "top"): [("cap", 0, 0, False)],
	("arm_l", "top"): [("cap", 0, 0, True)],
	("arm_r", "right"): [("tall", 0, 0, False)],
	("arm_l", "left"): [("tall", 1, 0, True)],
	("arm_r", "front"): [("small", 0, 0, False)],
	("arm_l", "front"): [("small", 1, 0, True)],
	("fist_r", "front"): [("small", 0, 0, False)],
	("fist_l", "front"): [("small", 2, 0, True)],
	("fist_r", "right"): [("small", 1, 0, False)],
	("fist_l", "left"): [("small", 1, 0, True)],
	("leg_r", "front"): [("small", 0, 0, False)],
	("leg_l", "front"): [("small", 1, 0, True)],
}


def paint_shardback(s):
	global S
	S = s
	cv = Canvas(s)
	bx, rot = boxes("createShardbackLayer", SHARDBACK_PARTS)
	F = face_map(bx)
	sk = F["skull"]
	cv.face(sk["top"], mat_face("ame", 1, False, 1))
	cv.face(sk["bottom"], dark_inside())
	cv.face(sk["front"], featured(SB_FACE16, SB_FACE32, s, 1))
	for side in ("right", "left", "back"):
		cv.face(sk[side], mat_face("ame", 0, False, 1))
	head_mouth(cv, F, throat=None, jaw16=SB_JAW16, jaw32=SB_JAW32, cheek=("A", "aa"))

	bd = F["body"]
	cv.face(bd["front"], featured(SB_CHEST16, SB_CHEST32, s, 3, -1, ICE))
	cv.face(bd["back"], featured(SB_BACK16, pits32(SB_BACK16), s, 3, -1))
	for side in ("right", "left"):
		cv.face(bd[side], banded([("ame", 0)] + [("ame", -1)] * 6, 3))
	cv.face(bd["top"], budded([(1.0, 2.5, 1.3, 1.2), (7.0, 2.5, 1.3, 1.2)], 0, 3))
	cv.face(bd["bottom"], mat_face("ame", -3, False, 3))
	hp = F["hump"]
	cv.face(hp["top"], budded([(3.0, 1.5, 2.0, 1.4)], 0, 3))
	for side in ("front", "back", "left", "right", "bottom"):
		cv.face(hp[side], mat_face("ame", 0 if side != "bottom" else -2, False, 3))
	for name in ("arm_r", "arm_l"):
		limb(cv, F, name, [("ame", 0)] + [("ame", -1)] * 5, top=0, bottom=-2)
	for name in ("fist_r", "fist_l"):
		limb(cv, F, name, [("ame", -1), ("ame", -2), ("ame", -2)], top=-1, bottom=-3, seed=6)
	for name in ("leg_r", "leg_l"):
		limb(cv, F, name, [("ame", -1), ("ame", -2), ("ame", -2)], top=-2, bottom=-3, seed=7)

	for name in ("crystal_center", "mid_center", "crystal_left", "crystal_right", "crystal_back"):
		crystal(cv, F, rot, name, mid=name == "mid_center")
	for name in ("tip_center", "tip_left", "tip_right", "tip_back"):
		crystal(cv, F, rot, name, tip=True)
	stamp_all(cv, F, SB_FACETS)
	return cv.img


# Choir: a robe one shade deeper with a lilac stole down the front, a white crystal collar, cuffs and hem,
# lilac feet peeping out, eyes raised and an "o" mouth, a crystal tiara along the front of its head
CHOIR_PARTS = {
	"body": ["chest", "skirt", "collar"], "head": ["skull", "cheek_r", "cheek_l", "throat"], "jaw": ["jaw"], "crystals": [],
	"crystal_center": ["band", "point_c", "tip_c"], "crystal_left": ["point_l", "tip_l"], "crystal_right": ["point_r", "tip_r"],
	"crystal_back": ["point_back", "tip_back"], "right_arm": ["sleeve_r", "cuff_r"], "left_arm": ["sleeve_l", "cuff_l"],
	"right_leg": ["foot_r"], "left_leg": ["foot_l"],
}
CHOIR_FACE16 = [
	"llllllll",
	"AWPAAPWA",
	"AWWAAWWA",
	"AAAAAAAA",
]
CHOIR_FACE32 = [
	"llllllllllllllll",
	"aaaaaaaaaaaaaaaa",
	"aarWWraaaarWWraa",
	"arWWPPraarPPWWra",
	"arWWPPraarPPWWra",
	"arWWWWraarWWWWra",
	"aarWWraaaarWWraa",
	"aAAAAAAAAAAAAAAa",
]
CHOIR_JAW16 = ["cDDc", "AccA"]
CHOIR_JAW32 = ["aanDDnaa", "anDDDDna", "aanDDnaa", "aaaaaaaa"]
CHOIR_CHEST16 = [
	"aaaaaa",
	"aaaaaa",
	"aaLLaa",
	"aaLLaa",
	"aaLLaa",
]
CHOIR_SKIRT16 = [
	"aaaLLaaa",
	"aaaLLaaa",
	"HHHHHHHH",
]
CHOIR_FACETS = {
	("skull", "top"): [("small", 1, 3, False), ("small", 5, 3, True)],
	("skull", "back"): [("big", 0, 0, False), ("small", 6, 0, True)],
	("skull", "right"): [("small", 1, 0, False), ("small", 4, 2, False)],
	("skull", "left"): [("small", 4, 0, True), ("small", 1, 2, True)],
	("cheek_r", "right"): [("small", 1, 0, False)],
	("cheek_l", "left"): [("small", 1, 0, True)],
	("foot_r", "top"): [("small", 0, 0, False)],
	("foot_l", "top"): [("small", 0, 0, True)],
}


def robe32(rows16):
	"""The robe plan drawn at 32x: the stole with a soft left edge and a shaded right edge, the hem with a scalloped
	lilac lower edge and a shadow line above it."""
	h, w = len(rows16) * 2, len(rows16[0]) * 2
	g = []
	for y in range(h):
		row = []
		for x in range(w):
			ch = rows16[y // 2][x // 2]
			left = x == 0 or rows16[y // 2][(x - 1) // 2] != ch
			right = x == w - 1 or rows16[y // 2][(x + 1) // 2] != ch
			below = y < h - 1 and rows16[(y + 1) // 2][x // 2] != ch
			if ch == "L":
				ch = "a" if right else ("l" if left else "L")
			elif ch == "H":
				ch = "c" if y == h - 1 and x % 3 == 1 else "H"
			elif ch == "a" and below and rows16[(y + 1) // 2][x // 2] == "H":
				ch = "s"
			row.append(ch)
		g.append("".join(row))
	return g


def robe(rows16, side, seed=3):
	"""Robe face: amethyst one shade deeper, "L" the light lilac stole, "H" the white hem in the face's white."""
	return featured(rows16, robe32(rows16), S, seed, -1, white_for(side))


def frill(side, scallop=True):
	"""White crystal collar and cuffs: the face's white, a light lilac scallop along the bottom edge."""
	def fn(x, y, W, H, X, Y):
		if side == "bottom":
			return shade("cry", 2)
		w = white_for(side)
		if scallop and side != "top" and y >= H - S and (x // S) % 2 == 1:
			return CRY[4]
		if side == "top" and (x // S + y // S) % 3 == 0:
			return ICE
		return w
	return fn


def cuff_bottom():
	"""Inside the cuff: a dark sleeve opening round a lilac hand."""
	def fn(x, y, W, H, X, Y):
		edge = x < S or x >= W - S or y < S or y >= H - S
		return RAMPS["dark"][1] if edge else shade("ame", 3)
	return fn


def paint_choir(s):
	global S
	S = s
	cv = Canvas(s)
	bx, rot = boxes("createChoirLayer", CHOIR_PARTS)
	F = face_map(bx)
	sk = F["skull"]
	cv.face(sk["top"], budded([(4.0, 1.0, 1.4, 1.3)]))
	cv.face(sk["bottom"], dark_inside())
	cv.face(sk["front"], featured(CHOIR_FACE16, CHOIR_FACE32, s, 1))
	for side in ("right", "left", "back"):
		cv.face(sk[side], mat_face("ame", 0, False, 1))
	head_mouth(cv, F, jaw16=CHOIR_JAW16, jaw32=CHOIR_JAW32)

	for side, rect in F["chest"].items():
		rows = CHOIR_CHEST16 if side == "front" else ["aaaaaa"] * 5
		cv.face(rect, robe([r[:rect[2]] for r in rows][:rect[3]], side))
	for side, rect in F["skirt"].items():
		if side in ("top", "bottom"):
			cv.face(rect, mat_face("ame", 0 if side == "top" else -3, False, 3))
			continue
		rows = CHOIR_SKIRT16 if side == "front" else ["aaaaaaaa", "aaaaaaaa", "HHHHHHHH"]
		cv.face(rect, robe([r[:rect[2]] for r in rows], side))
	for side, rect in F["collar"].items():
		cv.face(rect, frill(side))
	for name in ("sleeve_r", "sleeve_l"):
		for side, rect in F[name].items():
			cv.face(rect, robe(["aaa"[:rect[2]]] * rect[3], side, 5))
	for name in ("cuff_r", "cuff_l"):
		for side, rect in F[name].items():
			cv.face(rect, cuff_bottom() if side == "bottom" else frill(side))
	for name in ("foot_r", "foot_l"):
		limb(cv, F, name, [("ame", 0), ("ame", -1)], top=1, bottom=-3, seed=7)

	for side, rect in F["band"].items():
		cv.face(rect, bar_face(side))
	for name in ("point_c", "point_l", "point_r", "point_back"):
		crystal(cv, F, rot, name)
	for name in ("tip_c", "tip_l", "tip_r", "tip_back"):
		crystal(cv, F, rot, name, tip=True)
	stamp_all(cv, F, CHOIR_FACETS)
	return cv.img


# Spawn egg: 26.x-style faceted amethyst egg with sharp outlined crystal spikes and golem eyes (16x)
EGG_GRID = [
	".......oO.......",
	"..oO..ochO..oO..",
	"..och.ohKO.oKO..",
	"..ohKooKSOoKSO..",
	"...oKKoKSOoSO...",
	"....o3H5443O....",
	"...o3H544332O...",
	"...o34H43432O...",
	"..o3433343221O..",
	"..o33EP33PE21O..",
	"..o2343332311O..",
	"..o23433221d1O..",
	"...o232211d1O...",
	"....O21d1d1O....",
	".....OOOOOO.....",
	"................",
]
EGG_PAL = {
	"o": CRY[0], "O": (58, 32, 110), "d": CRY[0],
	"1": CRY[1], "2": CRY[2], "3": CRY[3], "4": CRY[4], "5": CRY[5], "H": ICE,
	"c": CREAM, "h": ICE, "p": CRY[5], "K": CRY[4], "S": CRY[2], "k": CRY[0],
	"E": EYE_WHITE, "P": PUPIL, "w": GLINT, "e": EYE,
}
# 32x egg: the amethyst egg shaded like Faithful 32x's eggs, Faithful 32x's medium amethyst bud as its crown, golem eyes
EGG_RAMP32 = [(58, 32, 110), CRY[0], CRY[1], CRY[2], CRY[3], CRY[4]]
EGG_EYE32 = ["WWP", "WPP", "rrr"]
EGG_EYE32_DARK = ["wee", "eee", "kkk"]


def egg32():
	img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
	px = img.load()
	body = fm.egg_mask(16, 9, 30, 12, waist=0.2)
	for (x, y), i in fm.egg_shade(body, EGG_RAMP32, lo=1.6, hi=5.0).items():
		c = fm.ramp_at(EGG_RAMP32, i)
		px[x, y] = (EGG_AME32.at(x, y, c) if i >= 1 else c) + (255,)
	bud = faithful32.require_image(BUD32)
	bp = bud.load()
	for y in range(bud.height):
		for x in range(bud.width):
			X, Y = x, y - 17
			p = bp[x, y]
			if p[3] and 0 <= Y < 32 and ((X, Y) not in body or Y < 12):
				px[X, Y] = p
	eye = EGG_EYE32_DARK if DARK_EYES else EGG_EYE32
	pal = {"W": EYE_WHITE, "P": PUPIL, "r": EYE_RIM, "w": GLINT, "e": EYE, "k": EYE_RIM}
	for ox, rows in ((9, eye), (20, [r[::-1] for r in eye])):
		for y, row in enumerate(rows):
			for x, ch in enumerate(row):
				px[ox + x, 18 + y] = pal[ch] + (255,)
	return img


def egg(s):
	grid = EGG_GRID
	if DARK_EYES:
		grid = [r.replace("EP", "we").replace("PE", "ew") for r in EGG_GRID]
	if s == 1:
		return pixelart.render(grid, EGG_PAL)
	return egg32()


# Bright crystal facet whites rendered unshaded so front/side facets stay crisp white in entity lighting.
HIGHLIGHT_COLORS = {
	CREAM, ICE, (255, 255, 250), (255, 255, 255), SIDE_WHITE[0],
}
HIGHLIGHT_ALPHA = 215


def highlight_layer(img):
	"""Unshaded highlight overlay: keeps only bright crystal/facet whites, transparent elsewhere."""
	out = Image.new("RGBA", img.size, (0, 0, 0, 0))
	src = img.load()
	dst = out.load()
	for y in range(img.height):
		for x in range(img.width):
			r, g, b, a = src[x, y]
			if a and (r, g, b) in HIGHLIGHT_COLORS:
				dst[x, y] = (r, g, b, HIGHLIGHT_ALPHA)
	return out


def save(img, root, rel):
	out = root / rel
	out.parent.mkdir(parents=True, exist_ok=True)
	img.save(out)
	print(out)


def preview(dirpath):
	d = Path(dirpath)
	d.mkdir(parents=True, exist_ok=True)
	for s in (1, 2):
		for look, (painter, _) in LOOKS.items():
			painter(s).resize((512, 512), Image.NEAREST).save(d / f"{look}-uv-{16 * s}.png")
		egg(s).resize((256, 256), Image.NEAREST).save(d / f"egg-{16 * s}.png")


# Look -> (painter, texture file); the file names match AmethystGolemLook
LOOKS = {"crowned": (paint, "amethyst_golem.png"), "fork": (paint_fork, "fork.png"), "shardback": (paint_shardback, "shardback.png"),
	"choir": (paint_choir, "choir.png")}


if __name__ == "__main__":
	args = sys.argv[1:]
	if "--dark-eyes" in args:
		DARK_EYES = True
		args.remove("--dark-eyes")
	if len(args) > 1 and args[0] == "--preview":
		preview(args[1])
	else:
		for painter, file in LOOKS.values():
			stem = file.removesuffix(".png")
			for s, root in ((1, RES), (2, PACK32)):
				img = painter(s)
				save(img, root, ENTITY_DIR / file)
				save(highlight_layer(img), root, ENTITY_DIR / f"{stem}_highlight.png")
		save(egg(1), RES, EGG)
		save(egg(2), PACK32, EGG)
