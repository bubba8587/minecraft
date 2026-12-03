#!/usr/bin/env python3
# dte:C6,B16
"""Totem statues. The Totem of Warding (hand-placed, main) and, since 2026-11-22, every other totem (a generic figure in
each item palette, write_others, with the blockstate and loot). Block models and textures, 16x and the Classic Faithful 32x Jappa-style 32x twins (pixelart.py cf mode) (agent-made, listed
in docs/art-todo.md for the owner to redo or tweak; never AI-generated).

  python mods/bubbas_totems_artifacts/tools-local/make_statue_textures.py

The statue is the Totem of Warding item (tools/warding-textures.py) cast life-size in silver and set on a polished
deepslate plinth: a robed figure with stub arms held out, a deep hood with two soul-fire eyes in its shadow, a ward
rune glowing on its chest, and a soul flame burning from the crown of the hood. Eyes, rune and flame are small elements
with light_emission, so they glow at night like the item's. Fits 10x10 and 16 high (TotemStatueBlock.SHAPE).

Writes models/block/totem_statue_warding.json and, at 16x and 32x:
  textures/block/totem_statue_plinth.png  plinth and step (layout: PLINTH below)
  textures/block/totem_statue_warding.png the figure (layout: FIGURE below)
Texture grids are hand-placed at 16x; the 32x twins come from tools/pixelart.py. Needs Pillow.
"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from pixelart import check, render, render32  # noqa: E402

RES = HERE.parent / "src/main/resources"
MOD = "bubbas_totems_artifacts"

# Polished deepslate, vanilla's own ramp (block/polished_deepslate.png).
DEEP = {"0": (36, 36, 36), "1": (45, 45, 45), "2": (56, 55, 55), "3": (65, 65, 65), "4": (75, 76, 79),
	"5": (88, 88, 88), "6": (110, 110, 110)}
# Silver, the item's ramp (tools/warding-textures.py), on letters here: o (darkest) .. u (lightest).
SOUL = {"o": (30, 32, 42), "p": (58, 62, 76), "q": (96, 102, 118), "r": (138, 144, 158), "s": (176, 182, 194),
	"t": (210, 214, 224), "u": (240, 242, 248)}
# Soul fire, vanilla's soul fire ramp.
FIRE = {"a": (1, 128, 133), "b": (10, 206, 212), "c": (106, 247, 252), "d": (207, 253, 255)}
PALETTE = {**DEEP, **SOUL, **FIRE}
MATERIAL = {**{k: "deep" for k in DEEP}, **{k: "soul" for k in SOUL}, **{k: "fire" for k in FIRE}}

# Plinth texture. Regions (u0,v0)-(u1,v1) in 16x pixels:
#   plinth side  (0,0)-(10,3)   chamfered top edge, a band of carved ward notches, shadowed foot
#   plinth top   (0,3)-(10,13)  bevelled rim around a sunken square; the step's top reuses the inner (1,4)-(9,12)
#   step side    (0,13)-(8,14)
# The rest is spare and filled with plain polished deepslate (it shows as block-breaking particles).
PLINTH = check([
	"6655555554" + "455554",
	"4240424042" + "544455",
	"2111111110" + "455545",
	"6666666664" + "545554",
	"6" + "66555554" + "3" + "455455",
	"5" + "65333342" + "3" + "554545",
	"5" + "63444432" + "3" + "545554",
	"5" + "63455432" + "3" + "455455",
	"5" + "63455432" + "3" + "554545",
	"5" + "63444432" + "3" + "545554",
	"5" + "64333322" + "3" + "455455",
	"5" + "42222221" + "2" + "554545",
	"4222222221" + "545554",
	"54444443" + "45455455",
	"5455454545455455",
	"4545545454545545",
])

# Figure texture. Regions:
#   body front  (0,0)-(6,5)    robe under the hood's shadow, the rune element in front
#   body side   (6,0)-(10,5)   robe side with a fold
#   body back   (10,0)-(16,5)  robe back, the hood's drape
#   hood side   (0,6)-(6,10)   top row: the hood's crown band; rows 7-9: the hood's cloth (also its back)
#   hood front  (6,6)-(12,10)  the rim around the face: band on top, a column each side
#   face        (12,6)-(16,9)  the dark recess inside the hood
#   eye         (12,9)-(13,10) and rune (13,9)-(15,11): glowing parts
#   arm end     (6,10)-(8,12), arm side (8,10)-(10,12)
#   hood top    (0,10)-(6,16)  with the ember opening the flame rises from
#   flame       (10,12)-(14,16) the soul flame, on two crossed planes
FIGURE = check([
	"qqqqqp" + "qqqp" + "rrrqqp",
	"srrrrq" + "srqq" + "srrqqp",
	"srqqrq" + "srqp" + "srqrqp",
	"srqqrq" + "rrqp" + "srqrqp",
	"rrqrqp" + "rqqp" + "rqqqpp",
	"qqqqqqqqqqqqqqqq",
	"uuttss" + "uuttss" + "oooo",
	"tttssr" + "tqqqqr" + "oppo",
	"tssrrq" + "sqqqqq" + "pppp",
	"srrqqp" + "sqqqqp" + "c" + "cd" + "q",
	"uuttts" + "ts" + "ts" + "qqq" + "bc" + "q",
	"utoosr" + "sr" + "rq" + "qqqqqq",
	"tobcor" + "qqqq" + "..a." + "qq",
	"tocbor" + "qqqq" + ".bc." + "qq",
	"sroorq" + "qqqq" + "bcdb" + "qq",
	"srrqqq" + "qqqq" + "cddc" + "qq",
])


def face(uv, tex, **extra):
	return {"uv": uv, "texture": tex, **extra}


def box(frm, to, faces, **extra):
	return {"from": frm, "to": to, **extra, "faces": faces}


def _plinth_elements(P, hi=False):
	side4 = lambda uv: {d: face(uv, P) for d in ("north", "east", "south", "west")}
	if hi:
		el = [
			box([2.7, 0, 2.7], [13.3, 0.7, 13.3], {**side4([0, 2, 10, 3]), "up": face([0, 3, 10, 13], P),
				"down": face([0, 3, 10, 13], P, cullface="down")}),
			box([3, 0.7, 3], [13, 2.55, 13], {**side4([0, 0, 10, 3])}),
			box([2.75, 2.55, 2.75], [13.25, 3.05, 13.25], {**side4([0, 0, 10, 1]), "up": face([0, 3, 10, 13], P),
				"down": face([0, 3, 10, 13], P)}),
			box([4, 3.05, 4], [12, 3.6, 12], {**side4([0, 13, 8, 14])}),
			box([3.75, 3.6, 3.75], [12.25, 4.05, 12.25], {**side4([0, 13, 8, 14]), "up": face([1, 4, 9, 12], P),
				"down": face([1, 4, 9, 12], P)}),
		]
	else:
		el = [
			box([3, 0, 3], [13, 3, 13], {**side4([0, 0, 10, 3]), "up": face([0, 3, 10, 13], P),
				"down": face([0, 3, 10, 13], P, cullface="down")}),
			box([4, 3, 4], [12, 4, 12], {**side4([0, 13, 8, 14]), "up": face([1, 4, 9, 12], P)}),
		]
	return el


def model(hi=False):
	P, F = "#plinth", "#figure"
	el = _plinth_elements(P, hi=hi)
	# Body (robe).
	el.append(box([5, 4, 6], [11, 9, 10], {"north": face([0, 0, 6, 5], F), "south": face([10, 0, 16, 5], F),
		"east": face([6, 0, 10, 5], F), "west": face([6, 0, 10, 5], F), "up": face([12, 6, 16, 9], F)}))
	# Draped silver cloak sleeves along the sides of the robe.
	for x0, x1, outer in ((4, 5, "west"), (11, 12, "east")):
		faces = {d: face([8, 10, 10, 12], F) for d in ("north", "south", "up", "down")}
		faces[outer] = face([6, 10, 8, 12], F)
		el.append(box([x0, 4.8, 6.5], [x1, 8.6, 9.5], faces))
	if hi:
		# Sculpted cloak shoulder mantle trim and hem lip.
		for x0, x1 in ((3.8, 5.1), (10.9, 12.2)):
			el.append(box([x0, 8.2, 6.2], [x1, 8.95, 9.8], {d: face([6, 6, 8, 7], F) for d in ("north", "south", "east", "west", "up", "down")}))
		el.append(box([4.8, 4.0, 5.8], [11.2, 4.7, 10.2], {d: face([0, 4, 6, 5], F) for d in ("north", "south", "east", "west", "up", "down")}))
	# The hood: a crown band on top of two side walls, open at the front over a recessed face.
	el.append(box([5, 12, 5], [11, 13, 11], {"north": face([6, 6, 12, 7], F), "south": face([0, 6, 6, 7], F),
		"east": face([0, 6, 6, 7], F), "west": face([0, 6, 6, 7], F), "up": face([0, 10, 6, 16], F),
		"down": face([12, 6, 16, 7], F)}))
	for x0, x1, front, inner_side in ((5, 6, [11, 7, 12, 10], "east"), (10, 11, [6, 7, 7, 10], "west")):
		outer = "west" if inner_side == "east" else "east"
		el.append(box([x0, 9, 5], [x1, 12, 11], {"north": face(front, F),
			"south": face([5, 7, 6, 10] if x0 == 5 else [0, 7, 1, 10], F),
			outer: face([0, 7, 6, 10], F), inner_side: face([12, 6, 13, 9], F)}))
	el.append(box([6, 9, 6.5], [10, 12, 11], {"north": face([12, 6, 16, 9], F), "south": face([1, 7, 5, 10], F)}))
	if hi:
		# Beveled silver hood cowl rim arching forward over the brow + flame brazier collar on top.
		rim = {d: face([6, 6, 12, 7], F) for d in ("north", "south", "east", "west", "up", "down")}
		el.append(box([4.75, 12.15, 4.65], [11.25, 13.05, 5.2], rim))
		for x0, x1 in ((4.75, 5.2), (10.8, 11.25)):
			el.append(box([x0, 9.0, 4.7], [x1, 12.15, 5.4], {d: face([6, 7, 7, 10], F) for d in ("north", "south", "east", "west", "up", "down")}))
		el.append(box([6.5, 13.0, 6.5], [9.5, 13.5, 9.5], {d: face([0, 6, 4, 7], F) for d in ("north", "south", "east", "west", "up")}))
	# Soul-fire eyes in the hood's shadow, the rune on the chest, the flame on the crown: they glow.
	for x in (6.5, 8.5):
		el.append(box([x, 10, 6.25], [x + 1, 11, 6.5], {"north": face([12, 9, 13, 10], F)}, light_emission=15))
	rune = face([13, 9, 15, 11], F)
	if hi:
		# Sculpted silver diamond bezel behind the glowing cyan ward rune.
		sframe = {d: face([6, 6, 9, 7], F) for d in ("north", "east", "west", "up", "down")}
		el.append(box([6.65, 5.15, 5.35], [9.35, 7.85, 6.0], sframe,
			rotation={"origin": [8, 6.5, 5.65], "axis": "z", "angle": 45}))
	# The rune is a small square turned 45 degrees: a diamond, like the item's.
	el.append(box([7, 5.5, 5], [9, 7.5, 6], {"north": rune, "east": face([13, 9, 14, 11], F),
		"west": face([13, 9, 14, 11], F), "up": face([13, 9, 15, 10], F), "down": face([13, 10, 15, 11], F)},
		rotation={"origin": [8, 6.5, 5.5], "axis": "z", "angle": 45}, light_emission=12))
	# The flame stands on the hood's crown; its tip reaches a pixel above the block, like a torch flame.
	flame = face([10, 12, 14, 16], F)
	el.append(box([6, 13, 8], [10, 17, 8], {"north": flame, "south": flame},
		rotation={"origin": [8, 13, 8], "axis": "y", "angle": 45}, light_emission=15))
	el.append(box([8, 13, 6], [8, 17, 10], {"east": flame, "west": flame},
		rotation={"origin": [8, 13, 8], "axis": "y", "angle": 45}, light_emission=15))
	return {
		"parent": "minecraft:block/block",
		"textures": {"particle": f"{MOD}:block/totem_statue_plinth", "plinth": f"{MOD}:block/totem_statue_plinth",
			"figure": f"{MOD}:block/totem_statue_warding"},
		"elements": el,
	}


def write_model(path, hi=False):
	"""Pretty JSON with each face on one line, tab-indented like the rest of the repo's models."""
	path.parent.mkdir(parents=True, exist_ok=True)
	text = json.dumps(model(hi=hi), indent="\t")
	path.write_text(text + "\n", encoding="utf-8")


def main():
	fig = FIGURE
	for s, base in ((1, RES / f"assets/{MOD}"), (2, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
		out = base / "textures/block"
		out.mkdir(parents=True, exist_ok=True)
		if s == 1:
			render(PLINTH, PALETTE).save(out / "totem_statue_plinth.png")
			render(fig, PALETTE).save(out / "totem_statue_warding.png")
		else:
			render32(PLINTH, PALETTE, MATERIAL, smooth=False, bevel=1, grain=("deep",), seed=3, cf=True, grain_p=0.05).save(out / "totem_statue_plinth.png")
			render32(fig, PALETTE, MATERIAL, smooth=False, bevel=1, grain=("soul",), seed=5, cf=True, grain_p=0.04).save(out / "totem_statue_warding.png")
		print("wrote", out)
	write_model(RES / f"assets/{MOD}/models/block/totem_statue_warding.json", hi=False)
	write_model(RES / f"resourcepacks/{MOD}_32x/assets/{MOD}/models/block/totem_statue_warding.json", hi=True)
	print("wrote model (16x & 32x)")


# --- the other totems' statues (owner, 2026-11-22: "generate initial statue for all totems") --------------------------
# Each is its item (tools/totems-textures.py) carved as a figure on the same plinth: the item's material and colours,
# its head (eyes, a helm, a crown, a cap...), its chest emblem, and its arms held out. One generic figure, a topper
# per totem; glowing parts (eyes, a visor) are small elements with light_emission, like Warding's.
import importlib.util
import random

_spec = importlib.util.spec_from_file_location("totems_textures", ROOT / "tools" / "totems-textures.py")
TT = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(TT)

# Figure texture regions (u0, v0, u1, v1) in 16x pixels.
R_BODY_FRONT, R_BODY_SIDE, R_BODY_BACK = (0, 0, 6, 5), (6, 0, 10, 5), (10, 0, 16, 5)
R_HEAD_FRONT, R_HEAD_SIDE = (0, 5, 6, 9), (6, 5, 12, 9)
R_ARM_END, R_ARM_SIDE, R_EMBLEM = (12, 5, 14, 7), (14, 5, 16, 7), (12, 7, 15, 10)
R_HEAD_BACK, R_HEAD_TOP, R_TOPPER = (0, 9, 6, 13), (6, 9, 12, 15), (12, 10, 16, 16)
EYE_ROW = 6  # v of the eyes, in the head front


def _shade_grid(seed, speckle=True):
	"""A 16x16 grid of the material's shades '2'..'6', lit from the top left, with restrained stone/metal grain."""
	rnd = random.Random(seed)
	grid = [["4"] * 16 for _ in range(16)]
	for region in (R_BODY_FRONT, R_BODY_SIDE, R_BODY_BACK, R_HEAD_FRONT, R_HEAD_SIDE, R_ARM_END, R_ARM_SIDE, R_HEAD_BACK, R_HEAD_TOP,
			(0, 13, 6, 16), (15, 7, 16, 10)):
		u0, v0, u1, v1 = region
		for v in range(v0, v1):
			for u in range(u0, u1):
				on_edge = u == u0 or v == v0 or u == u1 - 1 or v == v1 - 1
				level = 4
				if v == v0:
					level += 1
				if u == u0:
					level += 1
				if u == u1 - 1 or v == v1 - 1:
					level -= 1
				grain = rnd.choice((0, 0, 0, 0, 0, 0, 0, 0, 1, -1))
				if speckle and not on_edge and region != R_HEAD_FRONT:  # clean bevels and face so features read
					level += grain
				grid[v][u] = str(max(2, min(6, level)))
	return grid


def _put(grid, region, rows):
	u0, v0 = region[0], region[1]
	for dv, row in enumerate(rows):
		for du, ch in enumerate(row):
			if ch != " ":
				grid[v0 + dv][u0 + du] = ch


def _eyes(grid, ch):
	grid[EYE_ROW][1] = ch
	grid[EYE_ROW][4] = ch


def _darken(grid):
	"""Shift material shades '2'..'6' down one step (for deep dark netherite armor)."""
	mp = {"6": "5", "5": "4", "4": "3", "3": "2", "2": "1"}
	for v in range(16):
		for u in range(16):
			grid[v][u] = mp.get(grid[v][u], grid[v][u])


def _statues(speckle=True):
	"""name -> (palette, materials, grain, grid, topper rows (4 x 6) or None, glowing parts)."""
	defs = {}
	# Keeping: crying obsidian vault keeper, front-only gold brow arch, magenta eyes, gold-bound chest with dark lock.
	g = _shade_grid(21, speckle); _eyes(g, "X")
	_put(g, R_HEAD_FRONT, ["5bccb4"])
	_put(g, R_EMBLEM, ["ccc", "b1b", "aaa"])
	defs["keeping"] = (TT.KEEPING_PAL, TT.KEEPING_MAT, ("stone",), g, None, [])
	# Gathering: polished copper idol, front-only patina forehead mark, pure copper raised cupped arms, hollow patina ring.
	g = _shade_grid(22, speckle); _eyes(g, "X")
	_put(g, R_HEAD_FRONT, ["6qeeq4"])
	_put(g, R_EMBLEM, ["qeq", "p1p", "qpq"])
	defs["gathering"] = (TT.GATHERING_PAL, TT.GATHERING_MAT, ("metal",), g, None, [])
	# Fortification: dark netherite bastion sentinel, sleek flush great-helm with gold brow & 2 glowing ember eyes in dark visor,
	# broad armored pauldrons, wide gold-rimmed lapis heater shield.
	g = _shade_grid(23, speckle); _darken(g)
	_put(g, R_HEAD_FRONT, ["tuuuut", "1f11f1"])
	_put(g, R_HEAD_SIDE, ["ttuuut"]); _put(g, R_HEAD_BACK, ["ttuuut"])
	_put(g, R_EMBLEM, ["sSs", "SSs", "rsr"])
	defs["fortification"] = (TT.FORT_PAL, TT.FORT_MAT, ("metal",), g, ["3322", "tuut", "2211", "3332", "3222", "2211"], ["eyes"])
	# Growth: warm amber dryad, domed leafy canopy with nestled pink/gold blossom, horizontal branch arms, Y-shaped 2-leaf sprout.
	g = _shade_grid(24, speckle); _eyes(g, "X"); _put(g, R_EMBLEM, ["n4n", "mLm", "4l4"])
	defs["growth"] = (TT.GROWTH_PAL, TT.GROWTH_MAT, ("resin", "leaf"), g, ["mnmn", "lmml", "kkyl", "mnmm", "nmnm", "mmnm"], [])
	# Seeking: hooded lapis navigator, flush gold brow arch, recessed dark face with glowing gold eyes, wide gold-bezeled compass.
	g = _shade_grid(25, speckle)
	_put(g, R_HEAD_FRONT, ["abccba", "0c00c0", "000000", "000000"])
	_put(g, R_EMBLEM, ["yyR", "yRy", "wyy"])
	defs["seeking"] = (dict(TT.SEEK_PAL, R=TT.NEEDLE_RED), dict(TT.SEEK_MAT, R="dial"), ("stone",), g,
		["cbba", "bbaa", "cbba", "5544", "4433", "3322"], ["hood_eyes"])
	# The Beginning: emerald monolith idol, domed mossy grass-turf crown, amethyst eyes, monolith pillar arms, grass-block emblem.
	g = _shade_grid(26, speckle); _eyes(g, "X"); _put(g, R_EMBLEM, ["HhH", "hgh", "dDd"])
	defs["beginning"] = (TT.BEGIN_PAL, TT.BEGIN_MAT, ("stone", "grass"), g, ["HHhH", "hghh", "hhhh", "HHHH", "HhhH", "hhgh"], ["eyes"])
	# The End: regal amethyst End-idol, sharp 3-spire front end-stone tiara, obsidian Enderman face with magenta eyes, Ender Pearl.
	g = _shade_grid(27, speckle)
	_put(g, R_HEAD_FRONT, ["kkkkkk", "kMkkMk", "kkkkkk", "kkkkkk"])
	_put(g, R_EMBLEM, ["tTt", "TwT", "tTt"])
	defs["end"] = (TT.END_PAL, TT.END_MAT, ("stone",), g, ["qqqq", "pppp", "pppp", "pppp", "pqqp", "pppp"], ["eyes"])
	# Herding: ruby shepherd ram, domed white wool fleece cap, arched C-curled ram horns, cozy tucked arms, flared gold bell.
	g = _shade_grid(28, speckle); _eyes(g, "X"); _put(g, R_EMBLEM, ["bBb", "BcB", "aba"])
	defs["herding"] = (TT.HERD_PAL, TT.HERD_MAT, ("ruby", "wool"), g, ["WWWW", "WwWW", "WWwW", "HHHH", "hhhh", "HHHH"], [])
	# Clear Skies: pearlescent sun-idol, radiant 3-ray golden sunburst tiara, gold-crested sun-wings, sun-in-sky medallion.
	g = _shade_grid(29, speckle); _eyes(g, "X"); _put(g, R_EMBLEM, ["sSs", "SYS", "ksk"])
	defs["clear_skies"] = (TT.SKY_PAL, TT.SKY_MAT, ("quartz",), g, ["YYYY", "YYYY", "yyyy", "yyyy", "yYYy", "yyyy"], [])
	# North Wind: diamond glacial glider-idol, crisp 3-peak front icicle tiara, frost-crystal glider pinions, 8-pt snowflake.
	g = _shade_grid(30, speckle); _eyes(g, "X"); _put(g, R_EMBLEM, ["bFb", "FfF", "bFb"])
	defs["north_wind"] = (TT.NORTH_PAL, TT.NORTH_MAT, ("ice",), g, ["IIII", "IIII", "iiii", "iiii", "iIIi", "iiii"], [])
	belts = {"keeping": "XZ", "gathering": "XZ", "fortification": "ut", "growth": "XZ", "seeking": "cb", "beginning": "XZ",
		"end": "XZ", "herding": "XZ", "clear_skies": "Yy", "north_wind": "XZ"}
	for name, (pal, mat, grain, grid, topper, glow) in defs.items():
		if topper:
			_put(grid, R_TOPPER, topper)
		_belt(grid, belts[name])
	return defs


def _belt(grid, gem):
	"""The bottom row of the robe is a dark belt, its gem at the front."""
	for region in (R_BODY_FRONT, R_BODY_SIDE, R_BODY_BACK):
		u0, v0, u1, v1 = region
		for u in range(u0, u1):
			grid[v1 - 1][u] = "1"
	grid[R_BODY_FRONT[3] - 1][2] = gem[0]
	grid[R_BODY_FRONT[3] - 1][3] = gem[1]


def _uv(region):
	return [region[0], region[1], region[2], region[3]]


# Hand-crafted native 6x6 32x chest emblems overlaid onto R_EMBLEM ((24, 14)-(30, 20) in 32x pixels) for double-density statue detail.
EMBLEM_32 = {
	"keeping": [
		"cccccc",
		"cddddc",
		"bb11bb",
		"ba11ab",
		"baaaab",
		"aaaaaa",
	],
	"gathering": [
		"4qeeq4",
		"qepppq",
		"ep11pe",
		"ep11pe",
		"qppppq",
		"4qqqq4",
	],
	"fortification": [
		"sSSSSs",
		"SSssSS",
		"SssssS",
		"ssssss",
		"rsrrsr",
		"rrrrrr",
	],
	"growth": [
		"nn44nn",
		"nmLLmn",
		"LmmmmL",
		"4LllL4",
		"44ll44",
		"44LL44",
	],
	"seeking": [
		"yyyyRR",
		"yyyRRy",
		"yyRRyy",
		"yywwyy",
		"ywwyyy",
		"yyyyyy",
	],
	"beginning": [
		"HHHHHH",
		"HhhHHh",
		"hghhgh",
		"dDDddD",
		"dDddDd",
		"dddddd",
	],
	"end": [
		"4tttt4",
		"ttTTtt",
		"tTwwTt",
		"tTwTTt",
		"ttTTtt",
		"4tttt4",
	],
	"herding": [
		"4bBBb4",
		"bBccBb",
		"bBcBBb",
		"BBBBBB",
		"aBBBBa",
		"aaaaaa",
	],
	"clear_skies": [
		"kssssk",
		"ssYYss",
		"sYYYYs",
		"sYYYYs",
		"kSssSk",
		"kkkkkk",
	],
	"north_wind": [
		"bbFFbb",
		"bFffFb",
		"FFffFF",
		"FFffFF",
		"bFffFb",
		"bbFFbb",
	],
}


def statue_model(name, glow, hi=False):
	P, F = "#plinth", "#figure"
	sides = ("north", "east", "south", "west")
	el = _plinth_elements(P, hi=hi)
	# Body.
	el.append(box([5, 4, 6], [11, 9, 10], {"north": face(_uv(R_BODY_FRONT), F), "south": face(_uv(R_BODY_BACK), F),
		"east": face(_uv(R_BODY_SIDE), F), "west": face(_uv(R_BODY_SIDE), F), "up": face([0, 13, 6, 16], F)}))
	if hi:
		# Proud 3D waist belt band (plain dark belt on back/sides, gem only on front!) + 3D front gem clasp.
		belt_dark = face([10, 4, 16, 5], F)
		belt_s = {"north": face([0, 4, 6, 5], F), "south": belt_dark, "east": belt_dark, "west": belt_dark,
			"up": belt_dark, "down": belt_dark}
		el.append(box([4.8, 4.05, 5.8], [11.2, 4.9, 10.2], belt_s))
		el.append(box([7.0, 4.08, 5.45], [9.0, 4.95, 5.8], {d: face([2, 4, 4, 5], F) for d in ("north", "east", "west", "up", "down")}))

	def arm_faces(end_dir=None):
		af = {d: face(_uv(R_ARM_SIDE), F) for d in ("north", "south", "east", "west", "up", "down")}
		if end_dir:
			af[end_dir] = face(_uv(R_ARM_END), F)
		return af

	# Topper UV helpers (rows 10-12: accent bands/spikes/rays/wings; rows 13-15: crown tops / horn ridges).
	def tf(w, h):
		return face([12, 10, 12 + min(w, 4), 10 + min(h, 3)], F)
	ts = face([12, 13, 16, 16], F)

	def ring(h):
		return {d: tf(4, h) for d in sides}

	def post(x, z, w, d, y0, h, **extra):
		return box([x, y0, z], [x + w, y0 + h, z + d], {"north": tf(w, h), "south": tf(w, h), "east": tf(d, h), "west": tf(d, h),
			"up": tf(w, d)}, **extra)

	# Per-totem arms/wings matching each held totem's silhouette and pose.
	if name == "keeping":  # compact folded obsidian arms neatly hugging the wide gold-bound vault chest
		for x0, x1 in ((4.2, 6.0), (10.0, 11.8)):
			el.append(box([x0, 5.5, 4.8], [x1, 7.6, 8.5], arm_faces("north")))
			if hi:
				el.append(box([x0 + 0.1, 5.4, 4.55], [x1 - 0.1, 7.7, 4.8], arm_faces("north")))
	elif name == "gathering":  # pure copper raised cupped welcoming arms
		for sx0, sx1, hx0, hx1, outer in ((3.5, 5, 2.5, 4.3, "west"), (11, 12.5, 11.7, 13.5, "east")):
			el.append(box([sx0, 6, 7], [sx1, 8, 9], arm_faces(outer)))
			el.append(box([hx0, 7.5, 6.95], [hx1, 10.5, 9.05], arm_faces("up")))
			if hi:
				# Sculpted pure-copper cupped palm lip (matches held icon; no patina cuffs on arms).
				el.append(box([hx0 - 0.2 if outer == "west" else hx0 + 0.05, 10.5, 6.9],
					[hx1 - 0.05 if outer == "west" else hx1 + 0.2, 11.1, 9.1], arm_faces("up")))
	elif name == "fortification":  # heavy armored shoulder pauldrons & braced vertical arms
		for px0, px1, ax0, ax1, outer in ((3.3, 5, 4, 5, "west"), (11, 12.7, 11, 12, "east")):
			el.append(box([px0, 7.2, 6], [px1, 9.2, 10], arm_faces("up")))
			el.append(box([ax0, 4.6, 6.5], [ax1, 7.2, 9.5], arm_faces(outer)))
			if hi:
				# Layered outer pauldron plate + forearm vambrace cuff.
				ox0, ox1 = (2.85, 3.3) if outer == "west" else (12.7, 13.15)
				el.append(box([ox0, 7.5, 6.4], [ox1, 9.0, 9.6], arm_faces(outer)))
				el.append(box([ax0 - 0.15, 4.7, 6.35], [ax1 + 0.15, 5.5, 9.65], arm_faces(outer)))
	elif name == "growth":  # horizontal outstretched tapered wooden branch arms (matches held icon)
		for bx0, bx1, tx0, tx1, outer in ((3.2, 5.0, 2.2, 3.2, "west"), (11.0, 12.8, 12.8, 13.8, "east")):
			el.append(box([bx0, 6.2, 7.0], [bx1, 7.7, 8.8], arm_faces(outer)))
			el.append(box([tx0, 6.45, 7.2], [tx1, 7.45, 8.6], arm_faces(outer)))
			if hi:
				kx0, kx1 = (4.75, 5.0) if outer == "west" else (11.0, 11.25)
				kf = {k: v for k, v in arm_faces(outer).items() if k != ("east" if outer == "west" else "west")}
				el.append(box([kx0, 6.05, 6.85], [kx1, 7.85, 8.95], kf))
		if hi:
			for rx0, rx1 in ((4.6, 6.2), (9.8, 11.4)):
				el.append(box([rx0, 4.05, 5.2], [rx1, 4.65, 5.8], arm_faces("north")))
	elif name in ("seeking", "herding"):  # compact cloaked / cozy tucked arms at sides
		for x0, x1, outer in ((4, 5, "west"), (11, 12, "east")):
			el.append(box([x0, 5, 6.4], [x1, 8.2, 9.4], arm_faces(outer)))
		if hi and name == "seeking":
			# Sculpted navigator cloak shoulder collar.
			el.append(box([4.5, 8.35, 5.7], [11.5, 9.05, 10.3], arm_faces("up")))
	elif name == "beginning":  # architectural monolith pillar arms at sides
		for x0, x1, outer in ((3.5, 5, "west"), (11, 12.5, "east")):
			el.append(box([x0, 4.5, 6.3], [x1, 8.8, 9.7], arm_faces(outer)))
			if hi:
				# Stepped monolith shoulder cap & wrist base plinth.
				el.append(box([x0 - 0.2, 8.3, 6.1], [x1 + 0.2, 9.05, 9.9], arm_faces("up")))
				el.append(box([x0 - 0.15, 4.4, 6.15], [x1 + 0.15, 5.1, 9.85], arm_faces(outer)))
	elif name == "end":  # sleek hanging Enderman arms
		for x0, x1, outer in ((3.8, 5, "west"), (11, 12.2, "east")):
			el.append(box([x0, 4.5, 6.8], [x1, 8.6, 9.2], arm_faces(outer)))
			if hi:
				# Regal shoulder mantle caps.
				mx0, mx1 = (3.6, 5.05) if outer == "west" else (10.95, 12.4)
				el.append(box([mx0, 8.15, 6.5], [mx1, 9.05, 9.5], arm_faces("up")))
	elif name == "clear_skies":  # outstretched golden-crested feathered sun-wings
		gold_wing = {d: tf(3, 1) for d in ("north", "south", "east", "west", "up", "down")}
		for wx0, wx1, fx0, fx1, outer in ((2, 5, 3, 5, "west"), (11, 14, 11, 13, "east")):
			el.append(box([wx0, 6.5, 7], [wx1, 8.2, 9], arm_faces(outer)))
			el.append(box([fx0, 5.5, 7.2], [fx1, 6.5, 8.8], arm_faces(outer)))
			el.append(box([wx0, 8.2, 7.2], [wx1, 9, 8.8], gold_wing))
			if hi:
				# 3rd lower feather step + tapered golden outer pinion tip.
				lx0, lx1 = (3.8, 5.0) if outer == "west" else (11.0, 12.2)
				tx0, tx1 = (1.3, 2.0) if outer == "west" else (14.0, 14.7)
				el.append(box([lx0, 4.8, 7.4], [lx1, 5.5, 8.6], arm_faces(outer)))
				el.append(box([tx0, 7.7, 7.4], [tx1, 8.85, 8.6], gold_wing))
	elif name == "north_wind":  # swept-up 3-tier frost-crystal glider pinions rising beside the head
		ice_tip = {d: tf(2, 2) for d in ("north", "south", "east", "west", "up", "down")}
		for r0, r1, m0, m1, t0, t1, outer in (
			(3.2, 5.0, 2.0, 3.6, 1.3, 2.5, "west"),
			(11.0, 12.8, 12.4, 14.0, 13.5, 14.7, "east"),
		):
			el.append(box([r0, 5.8, 7.2], [r1, 7.5, 8.8], arm_faces(outer)))
			el.append(box([m0, 7.2, 7.28], [m1, 9.2, 8.72], arm_faces(outer)))
			el.append(box([t0, 9.0, 7.4], [t1, 11.2, 8.6], ice_tip))
			if hi:
				# Razor-sharp 4th crystal tip + frost leading edge rail along mid pinion.
				px0, px1 = (0.95, 1.85) if outer == "west" else (14.15, 15.05)
				el.append(box([px0, 11.2, 7.6], [px1, 12.1, 8.4], ice_tip))
				el.append(box([m0 - 0.1, 9.2, 7.35], [m1 - 0.1 if outer == "west" else m1 + 0.1, 9.55, 8.65], ice_tip))

	# Head (Seeking uses a recessed dark hood cowl like Warding; others use the solid carved head).
	if name == "seeking":
		el.append(box([5, 12, 5], [11, 13.4, 11], {"north": face([0, 5, 6, 6], F), "south": face(_uv(R_HEAD_BACK), F),
			"east": face(_uv(R_HEAD_SIDE), F), "west": face(_uv(R_HEAD_SIDE), F), "up": face(_uv(R_HEAD_TOP), F),
			"down": face([0, 7, 6, 8], F)}))
		# Compact rounded lapis hood crown + sleek flush gold brow arch inside the front rim (no cap bill overhang).
		el.append(box([5.6, 13.4, 5.6], [10.4, 14.1, 10.4], {"north": face(_uv(R_HEAD_SIDE), F), "south": face(_uv(R_HEAD_BACK), F),
			"east": face(_uv(R_HEAD_SIDE), F), "west": face(_uv(R_HEAD_SIDE), F), "up": face(_uv(R_HEAD_TOP), F)}))
		el.append(box([5.25, 12.0, 4.78], [10.75, 12.75, 5.0], {"north": tf(4, 1), "east": tf(1, 1), "west": tf(1, 1),
			"up": tf(4, 1), "down": tf(4, 1)}))
		for x0, x1, outer, inner in ((5, 6, "west", "east"), (10, 11, "east", "west")):
			el.append(box([x0, 9, 5], [x1, 12, 11], {"north": face([0, 6, 1, 9], F), "south": face([0, 9, 1, 12], F),
				outer: face(_uv(R_HEAD_SIDE), F), inner: face([0, 7, 4, 9], F)}))
		el.append(box([6, 9, 6.2], [10, 12, 11], {"north": face([1, 7, 5, 9], F), "south": face([1, 9, 5, 12], F)}))
		if hi:
			# Sculpted lapis cowl side strips flanking the dark face recess.
			cowl_s = {d: face([0, 6, 1, 9], F) for d in ("north", "south", "east", "west", "up", "down")}
			for x0, x1 in ((4.8, 5.0), (11.0, 11.2)):
				el.append(box([x0, 9.1, 4.82], [x1, 12.6, 5.4], cowl_s))
	else:
		el.append(box([5, 9, 5], [11, 13, 11], {"north": face(_uv(R_HEAD_FRONT), F), "south": face(_uv(R_HEAD_BACK), F),
			"east": face(_uv(R_HEAD_SIDE), F), "west": face(_uv(R_HEAD_SIDE), F), "up": face(_uv(R_HEAD_TOP), F),
			"down": face(_uv(R_HEAD_TOP), F)}))
		if hi and name in ("keeping", "gathering"):
			# Front-only proud centered forehead mark/arch (obsidian/copper sides & back remain clean like held icons).
			brow = {d: face([1, 5, 5, 6], F) for d in ("north", "east", "west", "up", "down")}
			el.append(box([5.8, 12.0, 4.72], [10.2, 12.88, 5.0], brow))

	# Chest emblem, proud of the torso.
	edge = face([12, 7, 13, 10], F)
	if name == "keeping":
		# Wide gold-bound vault chest smoothly hugged by the folded obsidian arms.
		chest_side = face([12, 7, 13.5, 10], F)
		el.append(box([6.0, 5.4, 4.5], [10.0, 8.3, 6.0], {"north": face(_uv(R_EMBLEM), F), "east": chest_side, "west": chest_side,
			"up": face([12, 7, 15, 8], F), "down": face([12, 9, 15, 10], F)}))
		if hi:
			el.append(box([7.45, 6.25, 4.2], [8.55, 7.25, 4.5], {d: face([13, 8, 14, 9], F) for d in ("north", "east", "west", "up", "down")}))
	elif name == "fortification":
		# Broad bold gold-rimmed lapis heater shield dominating the chest.
		gold_trim = {d: face([12, 11, 16, 12], F) for d in ("north", "east", "west", "up", "down")}
		el.append(box([5.8, 5.3, 5.1], [10.2, 8.6, 6.0], gold_trim))
		el.append(box([6.9, 4.6, 5.1], [9.1, 5.3, 6.0], gold_trim))
		el.append(box([6.4, 5.8, 4.8], [9.6, 8.1, 5.1], {"north": face(_uv(R_EMBLEM), F), "east": face([12, 7, 13, 10], F),
			"west": face([14, 7, 15, 10], F), "up": face([12, 7, 15, 8], F), "down": face([12, 9, 15, 10], F)}))
		if hi:
			el.append(box([7.55, 6.25, 4.58], [8.45, 7.65, 4.8], {d: face([13, 8, 14, 9], F) for d in ("north", "east", "west", "up", "down")}))
	elif name == "seeking":
		# Prominent wide gold-bezeled white compass dial with diagonal red/grey needle.
		gold_bezel = {d: tf(4, 1) for d in ("north", "east", "west", "up", "down")}
		el.append(box([5.85, 5.2, 5.0], [10.15, 8.75, 6.0], gold_bezel))
		el.append(box([6.45, 5.8, 4.75], [9.55, 8.15, 5.0], {"north": face(_uv(R_EMBLEM), F), "east": face([12, 7, 13, 10], F),
			"west": face([14, 7, 15, 10], F), "up": face([12, 7, 15, 8], F), "down": face([12, 9, 15, 10], F)}))
		if hi:
			# Pocket compass top suspension loop + proud 3D central needle pivot boss.
			el.append(box([7.4, 8.75, 5.15], [8.6, 9.25, 5.85], gold_bezel))
			el.append(box([7.65, 6.65, 4.58], [8.35, 7.35, 4.75], {d: face([14, 7, 15, 8], F) for d in ("north", "east", "west", "up", "down")}))
	elif name == "herding":
		el.append(box([6.6, 6.2, 4.9], [9.4, 8.6, 6], {"north": face(_uv(R_EMBLEM), F), "east": edge, "west": edge,
			"up": face([12, 7, 15, 8], F), "down": face([12, 9, 15, 10], F)}))
		skirt = {d: face([12, 8, 15, 9], F) for d in ("north", "east", "west", "up", "down")}
		el.append(box([6.1, 5.4, 4.7], [9.9, 6.2, 6], skirt))
		clapper = {d: face([13, 9, 14, 10], F) for d in ("north", "east", "west", "up", "down")}
		el.append(box([7.5, 4.85, 5.0], [8.5, 5.4, 5.75], clapper))
		if hi:
			# Gold bell top suspension loop.
			el.append(box([7.45, 8.6, 5.1], [8.55, 9.1, 5.8], skirt))
	elif name == "clear_skies":
		# Gold-bezeled sky medallion in both 16x and 32x; 32x adds proud gleaming golden sun disc.
		gold_r = {d: tf(4, 1) for d in ("north", "east", "west", "up", "down")}
		el.append(box([6.25, 5.35, 5.05], [9.75, 8.65, 6.0], gold_r))
		el.append(box([6.75, 5.85, 4.85], [9.25, 8.15, 5.05], {"north": face(_uv(R_EMBLEM), F), "east": face([12, 7, 13, 10], F),
			"west": face([14, 7, 15, 10], F), "up": face([12, 7, 15, 8], F), "down": face([12, 9, 15, 10], F)}))
		if hi:
			el.append(box([7.35, 6.65, 4.65], [8.65, 7.8, 4.85], gold_r))
	elif hi and name == "gathering":
		# True 3D hollow oxidized-copper pull-ring (4 flush-butted bars around an open center, zero corner overlap!).
		ring_p = {d: face([12, 7, 15, 8], F) for d in ("north", "south", "east", "west", "up", "down")}
		el.append(box([6.4, 7.8, 4.9], [9.6, 8.6, 6.0], ring_p))
		el.append(box([6.4, 5.4, 4.9], [9.6, 6.2, 6.0], ring_p))
		el.append(box([6.4, 6.2, 4.9], [7.2, 7.8, 6.0], ring_p))
		el.append(box([8.8, 6.2, 4.9], [9.6, 7.8, 6.0], ring_p))
	elif hi and name == "beginning":
		# 3D layered Overworld grass-block chest emblem: overhanging mossy top lip over dirt core.
		el.append(box([6.5, 5.5, 5.0], [9.5, 7.55, 6.0], {"north": face([12, 8, 15, 10], F), "east": face([12, 8, 13, 10], F),
			"west": face([14, 8, 15, 10], F), "down": face([12, 9, 15, 10], F)}))
		el.append(box([6.35, 7.55, 4.7], [9.65, 8.55, 6.0], {"north": face([12, 7, 15, 8], F), "east": face([12, 7, 13, 8], F),
			"west": face([14, 7, 15, 8], F), "up": face([12, 7, 15, 8], F), "down": face([12, 7, 15, 8], F)}))
	elif hi and name == "north_wind":
		# 3D cobalt emblem plate + slim proud white crystalline snowflake cross so rich cobalt backing shines around it.
		el.append(box([6.4, 5.4, 5.0], [9.6, 8.6, 6.0], {"north": face(_uv(R_EMBLEM), F), "east": edge, "west": edge,
			"up": face([12, 7, 15, 8], F), "down": face([12, 9, 15, 10], F)}))
		snow = {d: face([13, 8, 14, 9], F) for d in ("north", "east", "west", "up", "down")}
		el.append(box([7.79, 5.75, 4.72], [8.21, 8.25, 5.0], snow))
		el.append(box([6.75, 6.79, 4.74], [7.79, 7.21, 5.0], snow))
		el.append(box([8.21, 6.79, 4.74], [9.25, 7.21, 5.0], snow))
	else:
		el.append(box([6.5, 5.5, 5.0], [9.5, 8.5, 6], {"north": face(_uv(R_EMBLEM), F), "east": edge, "west": edge,
			"up": face([12, 7, 15, 8], F), "down": face([12, 9, 15, 10], F)}))
		if hi and name == "end":
			# Proud faceted inner Ender Pearl sphere.
			el.append(box([7.1, 6.1, 4.65], [8.9, 7.9, 5.0], {d: face([13, 8, 14, 9], F) for d in ("north", "east", "west", "up", "down")}))

	# Toppers matching each held totem's headwear.
	if name == "fortification":  # sleek flush dark netherite great-helm crown (no mushroom overhang)
		el.append(box([4.85, 12.3, 4.85], [11.15, 13.35, 11.15], {**ring(2), "up": ts, "down": ts}))
		if hi:
			# Low central helm crest ridge + crisp flush front gold brow bar.
			el.append(box([6.9, 13.35, 5.2], [9.1, 13.85, 10.8], {d: ts for d in (*sides, "up")}))
			gold_b = {d: face([12, 11, 16, 12], F) for d in ("north", "east", "west", "up", "down")}
			el.append(box([4.85, 12.05, 4.6], [11.15, 12.6, 4.85], gold_b))
	elif name == "growth":  # domed rounded leafy canopy + nestled off-center pink & gold blossom
		el.append(box([4.6, 12.85, 4.6], [11.4, 14.1, 11.4], {**ring(2), "up": ts}))
		el.append(box([5.5, 14.1, 5.5], [10.5, 15.0, 10.5], {**ring(1), "up": ts}))
		el.append(box([7.8, 15.0, 6.0], [10.2, 15.85, 8.4], {d: face([12, 12, 14, 13], F) for d in (*sides, "up")}))
		el.append(box([8.5, 15.85, 6.7], [9.5, 16.25, 7.7], {d: face([14, 12, 15, 13], F) for d in (*sides, "up")}))
		if hi:
			# Overhanging leafy brow fringe tufts along front & back corners.
			tuft = {d: tf(2, 1) for d in (*sides, "down")}
			for tx, tz in ((4.5, 4.5), (9.9, 4.5), (4.5, 11.0), (9.9, 11.0)):
				el.append(box([tx, 12.35, tz], [tx + 1.6, 12.85, tz + 0.5], tuft))
	elif name == "beginning":  # domed lush mossy grass-turf crown
		el.append(box([4.4, 12.8, 4.4], [11.6, 14.3, 11.6], {**ring(2), "up": ts}))
		el.append(box([5.6, 14.3, 5.6], [10.4, 15.2, 10.4], {**ring(1), "up": ts}))
		if hi:
			# Overhanging mossy turf fringe blocks flush beneath the front crown edge.
			tuft = {d: tf(2, 1) for d in (*sides, "up", "down")}
			for tx, tw, ty in ((4.4, 1.5, 12.25), (7.2, 1.6, 12.35), (10.1, 1.5, 12.25)):
				el.append(box([tx, ty, 4.25], [tx + tw, 12.8, 5.0], tuft))
	elif name == "end":  # sleek regal 3-spire front end-stone tiara (matches held icon; no back castle posts)
		el.append(box([5, 13, 5], [11, 13.8, 11], {**ring(1), "up": ts}))
		el.append(post(7.1, 5, 1.8, 1, 13.8, 2.7))
		el.append(post(5.0, 5, 1.1, 1, 13.8, 1.8))
		el.append(post(9.9, 5, 1.1, 1, 13.8, 1.8))
		if hi:
			# Tapered royal finial tips on the 3 front spires.
			el.append(post(7.55, 5.15, 0.9, 0.7, 16.5, 0.7))
			el.append(post(5.2, 5.15, 0.7, 0.7, 15.6, 0.55))
			el.append(post(10.1, 5.15, 0.7, 0.7, 15.6, 0.55))
	elif name == "herding":  # domed white wool fleece cap + arched C-curled ivory ram horns
		el.append(box([5, 13, 5], [11, 14, 11], {**ring(1), "up": face([12, 10, 16, 13], F)}))
		el.append(box([5.8, 14, 5.8], [10.2, 14.8, 10.2], {**ring(1), "up": face([12, 10, 16, 13], F)}))
		if hi:
			el.append(box([6.6, 14.8, 6.6], [9.4, 15.35, 9.4], {**ring(1), "up": face([12, 10, 16, 13], F)}))
		horn_f = {"north": face([12, 13, 14, 16], F), "south": face([12, 13, 14, 16], F),
			"east": face([12, 13, 15, 16], F), "west": face([12, 13, 15, 16], F),
			"up": face([12, 13, 14, 16], F), "down": face([12, 13, 14, 16], F)}
		curl_f = {**{d: face([12, 13, 14, 14], F) for d in sides}, "up": face([12, 13, 14, 15], F),
			"down": face([12, 13, 14, 15], F)}
		for r0, r1, a0, a1, l0, l1, t0, t1 in (
			(3.5, 5.0, 2.4, 3.7, 2.7, 3.9, 3.3, 4.2),
			(11.0, 12.5, 12.3, 13.6, 12.1, 13.3, 11.8, 12.7),
		):
			el.append(box([r0, 12.2, 6.2], [r1, 13.7, 8.2], horn_f))
			el.append(box([a0, 10.7, 6.0], [a1, 12.7, 7.8], horn_f))
			el.append(box([l0, 9.5, 5.5], [l1, 10.7, 7.0], curl_f))
			if hi:
				el.append(box([t0, 9.3, 4.8], [t1, 10.1, 5.5], curl_f))
	elif name == "clear_skies":  # radiant 3-ray golden sunburst tiara (matches held icon; no 8-tower castle crown)
		el.append(box([5, 13, 5], [11, 13.8, 11], {**ring(1), "up": ts}))
		el.append(post(7.0, 5, 2.0, 1, 13.8, 2.8))
		el.append(post(4.7, 5, 1.3, 1, 13.8, 1.9))
		el.append(post(10.0, 5, 1.3, 1, 13.8, 1.9))
		if hi:
			# Tapered sharp sun-ray tips on the 3 front rays.
			el.append(post(7.5, 5.15, 1.0, 0.7, 16.6, 0.7))
			el.append(post(4.95, 5.15, 0.75, 0.7, 15.7, 0.55))
			el.append(post(10.3, 5.15, 0.75, 0.7, 15.7, 0.55))
	elif name == "north_wind":  # crisp 3-peak front icicle tiara (matches held icon; no back post)
		el.append(box([5, 13, 5], [11, 13.8, 11], {**ring(1), "up": ts}))
		for x, w, h in ((4.9, 1.2, 2.2), (7.3, 1.4, 2.9), (9.9, 1.2, 2.2)):
			el.append(post(x, 5, w, 1, 13.8, h))
		if hi:
			# Razor-sharp tapered crystalline icicle finials.
			el.append(post(7.65, 5.2, 0.7, 0.6, 16.7, 0.7))
			el.append(post(5.15, 5.2, 0.65, 0.6, 16.0, 0.6))
			el.append(post(10.2, 5.2, 0.65, 0.6, 16.0, 0.6))

	# Glowing parts.
	if "eyes" in glow:
		for x, u in ((6, 1), (9, 4)):
			el.append(box([x, 11, 4.75], [x + 1, 12, 5], {"north": face([u, EYE_ROW, u + 1, EYE_ROW + 1], F)}, light_emission=12))
	if "hood_eyes" in glow:
		for x, u in ((6.5, 1), (8.5, 4)):
			el.append(box([x, 10.2, 5.95], [x + 1, 11.2, 6.2], {"north": face([u, EYE_ROW, u + 1, EYE_ROW + 1], F)}, light_emission=12))
	if "visor" in glow:
		el.append(box([6, 11, 4.75], [10, 12, 5], {"north": face([1, EYE_ROW, 5, EYE_ROW + 1], F)}, light_emission=10))
	return {
		"parent": "minecraft:block/block",
		"textures": {"particle": f"{MOD}:block/totem_statue_plinth", "plinth": f"{MOD}:block/totem_statue_plinth",
			"figure": f"{MOD}:block/totem_statue_{name}"},
		"elements": el,
	}


ORDER = ["warding", "keeping", "gathering", "fortification", "growth", "seeking", "beginning", "end", "herding", "clear_skies", "north_wind",
	"undying"]
ITEMS = {"warding": "totem_of_warding", "keeping": "totem_of_keeping", "gathering": "totem_of_gathering",
	"fortification": "totem_of_fortification", "growth": "totem_of_growth", "seeking": "totem_of_seeking",
	"beginning": "totem_of_the_beginning", "end": "totem_of_the_end", "herding": "totem_of_herding",
	"clear_skies": "totem_of_clear_skies", "north_wind": "totem_of_north_wind", "undying": "minecraft:totem_of_undying"}


def _apply_emblem32(img32, name, pal):
	"""Overlay hand-crafted 6x6 native 32x chest emblem onto R_EMBLEM ((24,14)-(30,20))."""
	rows = EMBLEM_32.get(name)
	if not rows:
		return img32
	px = img32.load()
	u0, v0 = R_EMBLEM[0] * 2, R_EMBLEM[1] * 2
	for dy, row in enumerate(rows):
		for dx, ch in enumerate(row):
			r, g, b = pal[ch]
			px[u0 + dx, v0 + dy] = (r, g, b, 255)
	return img32


def write_others():
	flat = _statues(speckle=False)
	for name, (pal, mat, grain, grid, topper, glow) in _statues().items():
		rows = check(["".join(r) for r in grid])
		rows32 = check(["".join(r) for r in flat[name][3]])
		for s, base in ((1, RES / f"assets/{MOD}"), (2, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
			out = base / "textures/block"
			out.mkdir(parents=True, exist_ok=True)
			if s == 1:
				img = render(rows, pal)
			else:
				img = render32(rows32, pal, mat, smooth=False, bevel=1, grain=grain, seed=31 + len(name), cf=True, grain_p=0.04)
				_apply_emblem32(img, name, pal)
			img.save(out / f"totem_statue_{name}.png")
		for hi, base in ((False, RES / f"assets/{MOD}"), (True, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
			mdir = base / "models/block"
			mdir.mkdir(parents=True, exist_ok=True)
			text = json.dumps(statue_model(name, glow, hi=hi), indent="\t")
			(mdir / f"totem_statue_{name}.json").write_text(text + "\n", encoding="utf-8")
		print("wrote statue", name, "(16x & 32x models)")
	# Blockstate: every totem x facing.
	variants = {}
	for name in ORDER:
		for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
			v = {"model": f"{MOD}:block/totem_statue_{name}"}
			if y:
				v["y"] = y
			variants[f"facing={facing},totem={name}"] = v
	(RES / f"assets/{MOD}/blockstates/totem_statue.json").write_text(json.dumps({"variants": variants}, indent="\t") + "\n", encoding="utf-8")
	# Loot: each statue drops its own totem (26.3 format: an entry's "condition" object; match_block on the state).
	entries = []
	for name in ORDER:
		item = ITEMS[name] if ":" in ITEMS[name] else f"{MOD}:{ITEMS[name]}"
		entries.append({"type": "minecraft:item", "name": item,
			"condition": {"type": "minecraft:all_of", "terms": [{"type": "minecraft:survives_explosion"},
				{"type": "minecraft:match_block", "blocks": f"{MOD}:totem_statue", "state": {"totem": name}}]}})
	loot = {"type": "minecraft:block", "pools": [{"entries": [{"type": "minecraft:alternatives", "children": entries}], "rolls": 1}],
		"random_sequence": f"{MOD}:blocks/totem_statue"}
	(RES / f"data/{MOD}/loot_table/blocks/totem_statue.json").write_text(json.dumps(loot, indent="\t") + "\n", encoding="utf-8")
	print("wrote blockstate and loot")


# --- the Totem of Undying's statue: vanilla's item carved as a chunky illager idol in gold, emerald eyes ------------
# Vanilla's own item colours (textures/item/totem_of_undying.png), darkest to lightest, and its emerald.
UNDYING_PAL = {"o": (133, 64, 15), "1": (160, 91, 35), "2": (197, 135, 66), "3": (209, 167, 93), "4": (234, 219, 132),
	"5": (248, 238, 165), "6": (253, 251, 238), "g": (65, 230, 127), "h": (0, 187, 70)}
UNDYING_MAT = {**{k: "gold" for k in "o123456"}, "g": "gem", "h": "gem"}
# Regions: head front (0,0)-(8,6) with a unibrow, 2x2 emerald eyes either side of the nose; head side (8,0)-(16,6), also
# its back; head top (0,6)-(8,14), also its bottom; body front (8,6)-(14,11) with a belt and emerald; body back
# (8,11)-(14,16), its first four columns the body side; nose (14,6)-(16,9); arm band side (14,9)-(16,11); arm band
# front and top (0,14)-(8,16).
UNDYING_FIG = check([
	"45555554" + "55555554",
	"43333332" + "44444433",
	"36g336g3" + "44443333",
	"3gh44gh2" + "43333332",
	"33444332" + "33333222",
	"22333221" + "22222211",
	"66555554" + "433332" + "56",
	"65555543" + "433332" + "45",
	"55555443" + "433322" + "34",
	"55554443" + "332222" + "54",
	"55544433" + "11gh11" + "32",
	"55444333" + "433332" + "33",
	"54443332" + "433322" + "33",
	"44433322" + "332222" + "33",
	"56555543" + "322221" + "33",
	"44433322" + "111111" + "33",
])


def undying_model(hi=False):
	P, F = "#plinth", "#figure"
	head_side = face([8, 0, 16, 6], F)
	band = face([0, 14, 8, 16], F)
	wing_face = face([0, 14, 5, 16], F)
	wing_edge = face([14, 9, 16, 11], F)
	wing_box = {"north": wing_face, "south": wing_face, "up": wing_face, "down": wing_face,
		"east": wing_edge, "west": wing_edge}
	el = _plinth_elements(P, hi=hi) + [
		# Robe.
		box([5, 4, 6], [11, 9, 10], {"north": face([8, 6, 14, 11], F), "south": face([8, 11, 14, 16], F),
			"east": face([8, 11, 12, 16], F), "west": face([8, 11, 12, 16], F)}),
		# Crossed Villager/Illager arms folded across the front of the chest.
		box([4.5, 6, 4.9], [11.5, 8, 6.8], {"north": band, "south": band, "up": band, "down": band,
			"east": wing_edge, "west": wing_edge}),
		# Head.
		box([4, 9, 4], [12, 15, 12], {"north": face([0, 0, 8, 6], F), "south": head_side, "east": head_side, "west": head_side,
			"up": face([0, 6, 8, 14], F), "down": face([0, 6, 8, 14], F)}),
		# The illager's long nose.
		box([7, 9, 3], [9, 12, 4], {"north": face([14, 6, 16, 9], F), "east": face([14, 6, 15, 9], F), "west": face([14, 6, 15, 9], F),
			"up": face([14, 6, 16, 7], F), "down": face([14, 8, 16, 9], F)}),
	]
	# Outstretched golden Vex-style wings sweeping back from the upper shoulder blades.
	for wx0, wx1, lx0, lx1, piv, ang in (
		(1.4, 6.2, 2.6, 6.2, [6.2, 8.2, 10.0], 22.5),
		(9.8, 14.6, 9.8, 13.4, [9.8, 8.2, 10.0], -22.5),
	):
		rot = {"origin": piv, "axis": "y", "angle": ang}
		el.append(box([wx0, 7.6, 9.6], [wx1, 9.6, 10.5], wing_box, rotation=rot))
		el.append(box([lx0, 6.1, 9.7], [lx1, 7.7, 10.4], wing_box, rotation=rot))
		if hi:
			# Sculpted 32x golden wing details: raised leading pinion ridge, extended outer wingtip, and lower feather tier.
			tx0, tx1 = (0.7, 1.6) if ang > 0 else (14.4, 15.3)
			bx0, bx1 = (3.8, 6.2) if ang > 0 else (9.8, 12.2)
			el.append(box([wx0 + 0.2, 9.5, 9.5], [wx1, 10.15, 10.6], wing_box, rotation=rot))
			el.append(box([tx0, 8.2, 9.65], [tx1, 9.9, 10.45], wing_box, rotation=rot))
			el.append(box([bx0, 5.1, 9.75], [bx1, 6.2, 10.35], wing_box, rotation=rot))
	if hi:
		# Sculpted 32x relief: projecting golden unibrow ridge, 3D emerald eyes, sleeve cuffs & waist emerald clasp.
		brow = {d: face([0, 1, 8, 2], F) for d in ("north", "east", "west", "up", "down")}
		el.append(box([4.4, 13.0, 3.6], [11.6, 14.0, 4.0], brow))
		for ex0, ex1, u0 in ((5.0, 6.8, 1), (9.2, 11.0, 5)):
			el.append(box([ex0, 11.1, 3.75], [ex1, 12.9, 4.0], {d: face([u0, 2, u0 + 2, 4], F) for d in ("north", "east", "west", "up", "down")}))
		for cx0, cx1 in ((4.25, 4.85), (11.15, 11.75)):
			el.append(box([cx0, 5.85, 4.8], [cx1, 8.15, 6.95], {d: wing_edge for d in ("north", "south", "east", "west", "up", "down")}))
		ubelt_dark = face([8, 15, 14, 16], F)
		ubelt = {"north": face([8, 10, 14, 11], F), "south": ubelt_dark, "east": ubelt_dark, "west": ubelt_dark,
			"up": ubelt_dark, "down": ubelt_dark}
		el.append(box([4.8, 4.05, 5.8], [11.2, 4.9, 10.2], ubelt))
		el.append(box([7.0, 4.08, 5.45], [9.0, 4.95, 5.8], {d: face([10, 10, 12, 11], F) for d in ("north", "east", "west", "up", "down")}))
	return {
		"parent": "minecraft:block/block",
		"textures": {"particle": f"{MOD}:block/totem_statue_plinth", "plinth": f"{MOD}:block/totem_statue_plinth",
			"figure": f"{MOD}:block/totem_statue_undying"},
		"elements": el,
	}


def write_undying():
	for s, base in ((1, RES / f"assets/{MOD}"), (2, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
		out = base / "textures/block"
		img = render(UNDYING_FIG, UNDYING_PAL) if s == 1 else render32(UNDYING_FIG, UNDYING_PAL, UNDYING_MAT, smooth=False, bevel=1,
			grain=("gold",), seed=41, cf=True, grain_p=0.04)
		img.save(out / "totem_statue_undying.png")
	for hi, base in ((False, RES / f"assets/{MOD}"), (True, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
		mdir = base / "models/block"
		mdir.mkdir(parents=True, exist_ok=True)
		text = json.dumps(undying_model(hi=hi), indent="\t")
		(mdir / "totem_statue_undying.json").write_text(text + "\n", encoding="utf-8")
	print("wrote statue undying (16x & 32x models)")


if __name__ == "__main__":
	main()
	write_others()
	write_undying()
