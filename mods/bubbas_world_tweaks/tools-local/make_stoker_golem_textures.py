#!/usr/bin/env python3
# dte:C8,B16
"""Stoker Golem entity texture, its glow overlay and spawn egg, 16x (vanilla style) and 32x (Faithful 32x style).

Palette: vanilla's polished blackstone ramp, stretched two shades lighter for edge highlights (a black mob needs lit
edges to read), gilded blackstone's golds, and the furnace / campfire fire colours for the firebox, eyes and embers.
The 32x is drawn at 32x from the same plan (specs/textures.md, "No scripted upscales"): bevels and seams one 32x pixel
wide, every blackstone surface carrying Faithful 32x's polished blackstone grain, the fire behind the door Faithful
32x's lit furnace fire; the face grids (door, stack face, hands) and the egg have their own 32x drawings. The design
is the walking furnace (the owner's pick of three): a furnace-block body with a barred door, a
chimney-stack head with slit eyes and a crown cap. BOXES matches StokerGolemModel.createBodyLayer().

The glow texture is transparent except the firebox, the hot edges of the door bars, the eyes and the crown's flue;
the renderer draws it unshaded (eyes render type) while the golem is lit.

Usage: python3 make_stoker_golem_textures.py [--preview DIR]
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
ENTITY = TEX / "entity/stoker_golem/stoker_golem.png"
GLOW = TEX / "entity/stoker_golem/stoker_golem_glow.png"
EGG = TEX / "item/stoker_golem_spawn_egg.png"

# Polished blackstone, darkest to lightest: vanilla's six shades with two lighter edge shades added
PB = [(22, 15, 16), (31, 18, 27), (41, 35, 44), (49, 44, 54), (60, 57, 71), (78, 75, 84), (98, 94, 108),
	(122, 117, 134), (150, 145, 162)]
BASE = 5
WARM = (39, 34, 28)  # vanilla blackstone's brown-black grain pixel
# Gilded blackstone golds
GOLD = [(69, 27, 3), (126, 69, 14), (218, 145, 15), (252, 238, 75)]
# Furnace / campfire fire
FIRE = [(126, 40, 10), (195, 93, 27), (255, 143, 0), (255, 216, 0), (255, 255, 151)]
ASH = (60, 57, 59)

# 32x surfaces: Faithful 32x's polished blackstone grain on the blackstone fill, its lit furnace fire behind the door
STONE32 = fm.Material("block/polished_blackstone.png", contrast=0.85, mix=0.75, lo=0.6, hi=1.3)
STONE_SET = set(PB) | {WARM, ASH}
FIRE32 = fm.Material("block/furnace_front_on.png", crop=(10, 22, 22, 32))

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


def pb(i):
	return PB[max(0, min(len(PB) - 1, i))]


class Face:
	"""One face of a box on a canvas at scale s (1 = 16x, 2 = 32x). Coordinates in output pixels unless named f*."""

	def __init__(self, img, rect, s, seed=0):
		self.px = img.load()
		self.x0, self.y0 = rect[0] * s, rect[1] * s
		self.w, self.h = rect[2] * s, rect[3] * s
		self.s = s
		self.seed = seed

	def put(self, x, y, c):
		if 0 <= x < self.w and 0 <= y < self.h:
			self.px[self.x0 + x, self.y0 + y] = c if len(c) == 4 else tuple(c) + (255,)

	def get(self, x, y):
		return self.px[self.x0 + x, self.y0 + y]

	def grain(self, x, y, bias=0, warm=True):
		"""Polished blackstone grain: 16x per-pixel mottling one shade either way; 32x Faithful's polished blackstone."""
		X, Y = self.x0 + x, self.y0 + y
		if self.s == 2:
			return STONE32.at(X, Y, pb(BASE + bias))
		n = pixelart.hash01(X, Y, self.seed + 11)
		off = -1 if n < 0.16 else (1 if n > 0.82 else 0)
		if warm and off == -1 and pixelart.hash01(X, Y, self.seed + 29) < 0.3:
			return WARM
		return pb(BASE + bias + off)

	def fill(self, bias=0, warm=True):
		for y in range(self.h):
			for x in range(self.w):
				self.put(x, y, self.grain(x, y, bias, warm))

	def flat(self, c):
		for y in range(self.h):
			for x in range(self.w):
				self.put(x, y, c)

	def bevel(self, top=2, left=1, bottom=-2, right=-1, fx=0, fy=0, fw=None, fh=None):
		"""Raised edge: one output pixel lines, shade offsets from BASE (None leaves an edge alone)."""
		s = self.s
		x0, y0 = int(fx * s), int(fy * s)
		x1 = self.w if fw is None else int((fx + fw) * s)
		y1 = self.h if fh is None else int((fy + fh) * s)
		for x in range(x0, x1):
			if bottom is not None:
				self.put(x, y1 - 1, pb(BASE + bottom))
			if top is not None:
				self.put(x, y0, pb(BASE + top))
		for y in range(y0 + (top is not None), y1 - (bottom is not None)):
			if left is not None:
				self.put(x0, y, pb(BASE + left))
			if right is not None:
				self.put(x1 - 1, y, pb(BASE + right))

	def seam(self, fy, fx0=0, fx1=None, dark=-3, light=1):
		"""Horizontal seam (mortar) at 16x row fy: a dark line; at 32x a dark line with a lit line under it."""
		s = self.s
		x1 = self.w if fx1 is None else int(fx1 * s)
		y = int(fy * s)
		for x in range(int(fx0 * s), x1):
			self.put(x, y, pb(BASE + dark))
			if s > 1 and light is not None:
				self.put(x, y + 1, pb(BASE + light))

	def joint(self, fx, fy0, fy1, dark=-3, light=1):
		"""Vertical seam at 16x column fx between rows fy0 and fy1."""
		s = self.s
		x = int(fx * s)
		for y in range(int(fy0 * s), int(fy1 * s)):
			self.put(x, y, pb(BASE + dark))
			if s > 1 and light is not None:
				self.put(x + 1, y, pb(BASE + light))

	def grid(self, rows16, rows32, pal, ox=0, oy=0):
		rows = rows16 if self.s == 1 else rows32
		for y, row in enumerate(rows):
			for x, ch in enumerate(row):
				if ch == ".":
					continue
				c = pal[ch]
				if callable(c):
					c = c(self, ox + x, oy + y)
				self.put(ox + x, oy + y, c)


def gi(i):
	return lambda f, x, y: f.grain(x, y, i)


# Shared palette for the face grids. a/A grain (A: no darker grain), s/l grain one shade down/up,
# H/h bevel light, d/D dark, k darkest, g/G/y golds, e/E/Y/W eye ember shades, m/n mouth, c blush, o slot (hole)
PAL = {
	"a": gi(0), "s": gi(-1), "S": gi(-2), "l": gi(1), "L": lambda f, x, y: pb(BASE + 1),
	"H": pb(BASE + 3), "h": pb(BASE + 2), "j": pb(BASE + 1), "d": pb(BASE - 2), "D": pb(BASE - 3), "k": PB[0],
	"g": GOLD[1], "G": GOLD[2], "y": GOLD[3], "b": GOLD[0],
	"e": FIRE[1], "E": FIRE[2], "Y": FIRE[3], "W": FIRE[4], "r": (69, 27, 3),
	"m": PB[0], "n": PB[2], "c": (88, 52, 58),
	"o": (0, 0, 0, 0), "f": PB[1], "F": PB[0], "w": WARM, "x": ASH, "q": GOLD[0], "Q": FIRE[0],
}

# Gold veins (gilded blackstone): small diagonal streaks
VEIN16 = [
	".G",
	"Gb",
]
VEIN32 = [
	"...y",
	"..Gb",
	".Gb.",
	"Gb..",
]


def vein(f, fx, fy, mirror=False):
	rows = VEIN16 if f.s == 1 else VEIN32
	if mirror:
		rows = [r[::-1] for r in rows]
	f.grid(rows, rows, PAL, int(fx * f.s), int(fy * f.s))


def chiseled(f, fx, fy, fw, fh, holes=True):
	"""Chiseled polished blackstone motif: raised rim, dark groove, raised inner plate, two carved holes."""
	s = f.s
	f.bevel(2, 2, -2, -2, fx, fy, fw, fh)
	f.bevel(-3, -3, 1, 1, fx + 1, fy + 1, fw - 2, fh - 2)
	if fw >= 5 and fh >= 5:
		f.bevel(2, 1, -2, -1, fx + 2, fy + 2, fw - 4, fh - 4)
	if holes:
		cx = int((fx + fw / 2) * s)
		cy = int((fy + fh / 2) * s)
		if s == 1:
			cy = int(fy + fh // 2)
			f.put(cx - 1, cy, PB[0])
			f.put(cx, cy, PB[0])
		else:
			for hx in (cx - 3, cx + 2):
				f.put(hx, cy - 1, PB[0])
				f.put(hx, cy, PB[0])
				f.put(hx + 1, cy - 1, PB[1])
				f.put(hx + 1, cy, PB[2])


def bricks(f, rows, offset=0, top=True):
	"""Polished blackstone bricks: seams every `rows` texels, staggered joints."""
	W, H = f.w // f.s, f.h // f.s
	for x in range(f.w):
		for y in range(f.h):
			f.put(x, y, f.grain(x, y))
	r = 0
	fy = 0
	while fy < H:
		if fy > 0:
			f.seam(fy)
		jx = (2 + offset + (r % 2) * 2) % 4
		for jfx in range(jx, W, 4):
			if jfx > 0:
				f.joint(jfx, fy + (1 if fy > 0 else 0), min(H, fy + rows))
		fy += rows
		r += 1
	if top:
		for x in range(f.w):
			f.put(x, 0, pb(BASE + 2))


def firebox(f, fx, fy, fw, fh):
	"""Firebox seen through the door (unlit): dark inside, ash and dull embers on the bottom half, dark side walls."""
	s = f.s
	x0, y0, W, H = int(fx * s), int(fy * s), int(fw * s), int(fh * s)
	for y in range(H):
		for x in range(W):
			t = 1.0 - (y + 0.5) / H
			X, Y = f.x0 + x0 + x, f.y0 + y0 + y
			n = pixelart.hash01(X, Y, 17)
			if x == 0:
				c = pb(BASE - 3)
			elif x == W - 1:
				c = pb(BASE - 2)
			elif t < 0.45:
				c = (126, 40, 10) if n > 0.6 else ((69, 27, 3) if n > 0.3 else (WARM if n > 0.12 else ASH))
			else:
				c = PB[0] if n > 0.3 else PB[1]
			f.put(x0 + x, y0 + y, c)


def stamp(f, rows16, rows32, ox=0, oy=0):
	f.grid(rows16, rows32, PAL, ox * f.s, oy * f.s)


def plain(f, bias=0, top=False):
	if top:
		f.fill(bias + 1)
		f.bevel(3, 2, 1, 1)
	else:
		f.fill(bias)
		f.bevel(2 + bias, 1 + bias, -2 + bias, -1 + bias)




# (name, u, v, w, h, d) per cube, as in the model
BOXES = [
	("body", 0, 0, 12, 10, 10),
	("belly", 44, 0, 8, 5, 1),
	("head", 0, 20, 6, 7, 6),
	("crown", 24, 20, 8, 2, 8),
	("upper_r", 0, 33, 2, 6, 2),
	("upper_l", 8, 33, 2, 6, 2),
	("hand_r", 16, 33, 3, 3, 3),
	("hand_l", 28, 33, 3, 3, 3),
	("leg_r", 0, 41, 4, 3, 4),
	("leg_l", 16, 41, 4, 3, 4),
]

# Chimney-stack face: lit brick course, lintel, dark vent with two ember slit eyes, sill
STACK16 = [
	"HHHHHH",
	"aaaaaa",
	"dddddd",
	"kYkkYk",
	"kEkkEk",
	"dddddd",
	"ssssss",
]
STACK32 = [
	"HHHHHHHHHHHH",
	"lllllDllllll",
	"aaaaaDaaaaaa",
	"DDDDDDDDDDDD",
	"jjjjjjjjjjjj",
	"kDDDDDDDDDDk",
	"kkWYkkkkWYkk",
	"kkYYkkkkYYkk",
	"kkYEkkkkYEkk",
	"kkEekkkkEekk",
	"kkkkkkkkkkkk",
	"hhhhhhhhhhhd",
	"ssssssssssss",
	"SSSSSSSSSSSS",
]

# Furnace door: frame, round bars with fire slots (holes) between, a gold latch on the top rail
DOOR16 = [
	"hhhhhhhh",
	"hohoohod",
	"hohoohod",
	"hohoohod",
	"SSSSSSSS",
]
DOOR32 = [
	"HHHHHHHHHHHHHHHH",
	"hjjjjjjGyjjjjjjd",
	"hjooHaooooHaoojd",
	"hjoohaoooohaoojd",
	"hjoohaoooohaoojd",
	"hjoohaoooohaoojd",
	"hjoohaoooohaoojd",
	"hjoohaoooohaoojd",
	"hsssssssssssssSd",
	"SSSSSSSSSSSSSSSS",
]
DOOR_BACK16 = [r.replace("H", "d").replace("h", "d").replace("S", "D") for r in DOOR16]
DOOR_BACK32 = [r.replace("H", "d").replace("h", "d").replace("j", "d").replace("a", "D").replace("S", "D")
	.replace("s", "D").replace("G", "D").replace("y", "D") for r in DOOR32]

# Block hands: lit knuckle ridge, gold rivets
HAND16 = ["HHH", "GaG", "sss"]
HAND32 = [
	"HHHHHH",
	"hlllla",
	"Gyaagy",
	"gGasgG",
	"ssssss",
	"SSSSSS",
]


def crown_top(f):
	"""Crown cap from above: lit rim, a stepped inner wall down to the dark flue (light from the upper left)."""
	s = f.s
	W = f.w
	for y in range(W):
		for x in range(W):
			d = min(x, y, W - 1 - x, W - 1 - y) // s  # ring, in 16x texels from the outside
			near = x + y < W - 1  # upper-left half of the ring faces the light
			if d == 0:
				c = pb(BASE + (3 if near else 1))
				if s == 2 and min(x, y, W - 1 - x, W - 1 - y) == 1:
					c = pb(BASE + (2 if near else 0))
			elif d == 1:
				c = pb(BASE + (-1 if near else -2))
			elif d == 2:
				c = pb(BASE - 3) if near else PB[1]
			else:
				c = PB[0]
			f.put(x, y, c)


def paint(s):
	img = Image.new("RGBA", (64 * s, 64 * s), (0, 0, 0, 0))
	F = {name: faces(u, v, w, h, d) for name, u, v, w, h, d in BOXES}

	# Furnace body: chiseled panel and gold rivets above a recessed firebox; brick sides; chiseled back
	bd = F["body"]
	f = Face(img, bd["front"], s, 1)
	f.fill()
	f.bevel(3, 2, -2, -1)
	chiseled(f, 3, 0, 6, 4)
	stamp(f, ["G"], ["Gy", "gG"], 1, 1)
	stamp(f, ["G"], ["Gy", "gG"], 10, 1)
	f.bevel(-3, -3, 1, 1, 1, 3, 10, 7)
	firebox(f, 2, 4, 8, 5)
	for side in ("right", "left"):
		f = Face(img, bd[side], s, 1)
		bricks(f, 3, 0 if side == "right" else 2)
		f.bevel(3, 1, -2, -1)
	vein(Face(img, bd["left"], s, 1), 4, 4)
	vein(Face(img, bd["right"], s, 1), 2, 6, True)
	f = Face(img, bd["back"], s, 1)
	f.fill()
	chiseled(f, 0, 0, 12, 10)
	f = Face(img, bd["top"], s, 1)
	f.fill(1)
	f.bevel(3, 3, 3, 3)
	vein(f, 8, 6, True)
	Face(img, bd["bottom"], s, 1).fill(-3, False)

	# Door
	bl = F["belly"]
	Face(img, bl["front"], s, 2).grid(DOOR16, DOOR32, PAL)
	Face(img, bl["back"], s, 2).grid(DOOR_BACK16, DOOR_BACK32, PAL)
	for side in ("top", "right", "left"):
		Face(img, bl[side], s, 2).fill(1)
	Face(img, bl["bottom"], s, 2).fill(-3, False)

	# Chimney-stack head
	hd = F["head"]
	Face(img, hd["front"], s, 3).grid(STACK16, STACK32, PAL)
	for side in ("right", "left", "back"):
		f = Face(img, hd[side], s, 3)
		bricks(f, 2, 0 if side != "left" else 2)
		f.bevel(3, 1, -2, -1)
	Face(img, hd["top"], s, 3).flat(PB[0])
	Face(img, hd["bottom"], s, 3).fill(-3, False)

	# Crown cap
	cr = F["crown"]
	for side in ("front", "back", "right", "left"):
		f = Face(img, cr[side], s, 4)
		f.fill()
		f.bevel(3, None, -2, None)
		if s == 2:
			for x in range(f.w):
				f.put(x, 1, pb(BASE + 1))
	crown_top(Face(img, cr["top"], s, 4))
	Face(img, cr["bottom"], s, 4).fill(-3, False)

	# Arms and hands
	for name in ("upper_r", "upper_l"):
		for side, rect in F[name].items():
			plain(Face(img, rect, s, 5), -1, side == "top")
	for name in ("hand_r", "hand_l"):
		for side, rect in F[name].items():
			f = Face(img, rect, s, 6)
			plain(f, 0, side == "top")
			if side == "front":
				f.grid(HAND16, HAND32, PAL)

	# Stubby legs: dark stumps with a lit toe plate
	for name in ("leg_r", "leg_l"):
		for side, rect in F[name].items():
			f = Face(img, rect, s, 7)
			if side in ("top", "bottom"):
				f.fill(-3, False)
			else:
				f.fill(-1)
				f.bevel(1, 0, -3, -2)
	return img


# Glow overlay: fire in the firebox, the door's hot bars, the eyes, the crown's flue
def fire_pixel(x, y, W, H, s):
	"""Firebox fire at output pixel (x, y) of a W x H region: bright coal bed, flames licking up; 32x Faithful's furnace fire."""
	if s == 2:
		p = FIRE32.texel(x, y)
		if fm.luma(p) < 60:
			return FIRE[0] + ((150,) if y >= 2 else (70,))
		return tuple(p[:3]) + (255,)
	t = 1.0 - (y + 0.5) / H  # 0 at the bottom, 1 at the top
	h = 0.35 + 0.55 * pixelart.hash01(x, 7, 41 + s)
	if t < 0.3:
		n = pixelart.hash01(x, y, 5 + s)
		return FIRE[4] if n > 0.75 else (FIRE[3] if n > 0.25 else FIRE[2])
	if t < h:
		k = (t - 0.3) / max(0.01, h - 0.3)
		c = FIRE[3] if k < 0.35 else (FIRE[2] if k < 0.75 else FIRE[1])
		return c + (255,)
	if t < h + 0.2:
		return FIRE[0] + (150,)
	return FIRE[0] + (70,)


GLOW_SLIT16 = ["W", "E"]
GLOW_SLIT32 = ["WY", "YY", "YE", "Ee"]
GLOW_PAL = {"W": FIRE[4], "Y": FIRE[3], "E": FIRE[2], "e": FIRE[1]}
EYES = [(1, 3), (4, 3)]
DOOR_HEAT = 90


def glow(s):
	img = Image.new("RGBA", (64 * s, 64 * s), (0, 0, 0, 0))
	F = {name: faces(u, v, w, h, d) for name, u, v, w, h, d in BOXES}

	# fire behind the door, one texel in from the firebox walls
	f = Face(img, F["body"]["front"], s)
	x0, y0, W, H = 3 * s, 4 * s, 6 * s, 5 * s
	for y in range(H):
		for x in range(W):
			f.put(x0 + x, y0 + y, fire_pixel(x, y, W, H, s))

	# door bars warm where they border a slot
	rows = DOOR16 if s == 1 else DOOR32
	f = Face(img, F["belly"]["front"], s)
	for y in range(f.h):
		for x in range(f.w):
			if rows[y][x] != "o" and any(0 <= x + dx < f.w and rows[y][x + dx] == "o" for dx in (-1, 1)):
				f.put(x, y, FIRE[2] + (DOOR_HEAT,))

	f = Face(img, F["head"]["front"], s)
	for ex, ey in EYES:
		f.grid(GLOW_SLIT16, GLOW_SLIT32, GLOW_PAL, ex * s, ey * s)

	# flue: a hot core and a dimmer ring
	f = Face(img, F["crown"]["top"], s)
	c = f.w / 2
	for y in range(f.h):
		for x in range(f.w):
			d = max(abs(x + 0.5 - c), abs(y + 0.5 - c)) / s
			if d <= 1.0:
				f.put(x, y, FIRE[2] + (220,))
			elif d <= 2.0:
				f.put(x, y, FIRE[1] + (130,))
	return img


# Spawn egg (26.x style, specs/textures.md): a polished blackstone egg lit from the top left, the chimney with its
# crown cap and ember flue on top, slit ember eyes in a dark vent, gilded rivets, and a barred glowing firebox below
EGG_GRID = [
	"...ooooEEoooo...",
	"...ohHHhhhaso...",
	"...ooohaasooo...",
	".....ohaaso.....",
	"....ohhaaaso....",
	"...ohhaaaaaso...",
	"...ohkYkkYkso...",
	"..ohakEkkEkaso..",
	"..ohGaaaaaaGso..",
	"..ohaaassaaaso..",
	"..ohadGGGGdsso..",
	"..ohadEYYEdsso..",
	"..ohadYWWYdsso..",
	"...oaddddddso...",
	"....oassssSo....",
	".....oooooo.....",
]
EGG_PAL = {
	"o": PB[0], "k": PB[0], "d": PB[1], "S": PB[2], "s": PB[3], "a": PB[5], "h": PB[6], "H": PB[7],
	"Y": FIRE[3], "E": FIRE[2], "W": FIRE[4], "G": GOLD[2],
}


# 32x egg: the 16x egg's outline traced at 32x, shaded at 32x on Faithful's polished blackstone, features at twice
# their 16x places: ember flue, slit eyes in the vent, gilded rivets, the barred firebox
EGG_FLUE32 = ["EYYE", "eEEe"]
EGG_EYE32 = ["WY", "YY", "YE", "Ee"]
EGG_RIVET32 = ["Gy", "gG"]
EGG_FIREBOX32 = [
	"dDDDDDDDDDDd",
	"dDGGGGyGGGDd",
	"dDgGGGGGGgDd",
	"dD--------Dd",
	"dD--------Dd",
	"dD--------Dd",
	"dD--------Dd",
	"dddddddddddd",
]
EGG_PAL32 = dict(EGG_PAL, D=PB[1], e=FIRE[1], g=GOLD[1], y=GOLD[3], j=PB[4])


def egg32():
	img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
	px = img.load()

	def put(x, y, c):
		c = tuple(c[:3])
		if c in STONE_SET and c != PB[0]:
			c = STONE32.at(x, y, c)
		px[x, y] = c + (255,)

	full = fm.trace_mask(fm.cells_of(EGG_GRID))
	body = {(x, y) for x, y in full if y >= 8}
	for (x, y), i in fm.egg_shade(body, PB[:8], lo=3.0, hi=7.2, outline=full).items():
		put(x, y, PB[0] if i == 0 else fm.ramp_at(PB, i))
	# cap and neck: lit from the left, the cap's underside an outline round the neck
	for x, y in full:
		if y >= 8:
			continue
		row = [xx for xx, yy in full if yy == y]
		x0, x1 = min(row), max(row)
		t = (x - x0) / max(1, x1 - x0)
		i = 7.4 - 5.0 * t + (0.6 if y == 1 else 0)
		under = y == 5 and not 12 <= x <= 19
		put(x, y, PB[0] if fm.edge(full, x, y) or under else fm.ramp_at(PB, i))

	def grid(rows, ox, oy):
		for y, row in enumerate(rows):
			for x, ch in enumerate(row):
				if ch == "-":
					p = FIRE32.texel(x + 1, y + 2)
					put(ox + x, oy + y, p if fm.luma(p) >= 60 else FIRE[0])
				elif ch == "k":
					put(ox + x, oy + y, PB[0])
				elif ch != ".":
					put(ox + x, oy + y, EGG_PAL32[ch])

	grid(EGG_FLUE32, 14, 0)
	grid(["k" * 12] * 4, 10, 12)
	grid(EGG_EYE32, 12, 12)
	grid(EGG_EYE32, 18, 12)
	grid(["jjjjjjjjjjjj"], 10, 16)
	grid(EGG_RIVET32, 8, 16)
	grid(EGG_RIVET32, 22, 16)
	grid(EGG_FIREBOX32, 10, 20)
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
		bg = Image.new("RGBA", (64 * s, 64 * s), (200, 200, 200, 255))
		bg.alpha_composite(paint(s))
		bg.resize((512, 512), Image.NEAREST).save(d / f"stoker-uv-{16 * s}.png")
		g = Image.new("RGBA", (64 * s, 64 * s), (40, 40, 40, 255))
		g.alpha_composite(glow(s))
		g.resize((512, 512), Image.NEAREST).save(d / f"stoker-glow-{16 * s}.png")
		e = Image.new("RGBA", (16 * s, 16 * s), (150, 150, 150, 255))
		e.alpha_composite(egg(s))
		e.resize((256, 256), Image.NEAREST).save(d / f"stoker-egg-{16 * s}.png")


if __name__ == "__main__":
	args = sys.argv[1:]
	if len(args) > 1 and args[0] == "--preview":
		preview(args[1])
	else:
		for s, root in ((1, RES), (2, PACK32)):
			save(paint(s), root, ENTITY)
			save(glow(s), root, GLOW)
		save(egg(1), RES, EGG)
		save(egg(2), PACK32, EGG)
