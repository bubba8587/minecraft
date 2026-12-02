#!/usr/bin/env python3
# dte:B16,C6
"""Item textures for the totems of Bubba's Totems & Artifacts other than Warding (tools/warding-textures.py), 16x and
their Classic Faithful 32x Jappa twins (specs/textures.md). Agent-made, listed in docs/art-todo.md for the owner to
redo or tweak; never AI-generated.

  python3 tools/totems-textures.py
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pixelart import check, render, render32, rgba  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "mods" / "bubbas_totems_artifacts" / "src" / "main" / "resources"
OUT = {16: RES / "assets" / "bubbas_totems_artifacts" / "textures" / "item",
	32: RES / "resourcepacks" / "bubbas_totems_artifacts_32x" / "assets" / "bubbas_totems_artifacts" / "textures" / "item"}


def shades(*cols):
	"""Outline 'o' then '1'..'6', darkest to lightest."""
	return {k: c for k, c in zip("o123456", cols)}


def gem(light, dark):
	return {"X": light, "Z": dark}


GEM_MAT = {"X": "gem", "Z": "gem"}

# --- Keeping: crying obsidian, gold vault arch on brow, magenta gem eyes, gold-bound chest with keyhole ---
KEEPING_PAL = {**shades((18, 10, 32), (38, 20, 64), (58, 32, 94), (80, 48, 124), (106, 68, 158), (138, 96, 194), (176, 138, 228)),
	"a": (122, 76, 18), "b": (200, 146, 42), "c": (240, 202, 84), "d": (255, 244, 176), **gem((244, 146, 255), (160, 46, 224))}
KEEPING = check([
	"................",
	"......oooo......",
	"....ooabbaoo....",
	"...o56bccb43o...",
	"...o56544332o...",
	"...o56X446X2o...",
	"...o5XZ44XZ2o...",
	"....o4Z33Z1o....",
	".oooo5acca1oooo.",
	"o56654cddb32221o",
	"o54544b11b32211o",
	".oooo4abba1oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
KEEPING_MAT = {**{k: "stone" for k in "123456"}, **{k: "gold" for k in "abcd"}, **GEM_MAT}

# --- Gathering: polished copper, patina brow band, raised cupped hands, shadowed verdigris pull-ring ---
GATHERING_PAL = {**shades((72, 28, 14), (124, 52, 26), (168, 76, 42), (206, 104, 58), (232, 136, 84), (248, 172, 120), (255, 214, 168)),
	"p": (24, 86, 74), "q": (66, 172, 142), "e": (162, 246, 216), **gem((126, 236, 196), (26, 114, 92))}
GATHERING = check([
	"................",
	"................",
	".....oooooo.....",
	"....o5qeeq3o....",
	"...o56544332o...",
	"...o56X436X2o...",
	"oo.o5XZ43XZ2o.oo",
	"o6oo44433221oo3o",
	"o56654peep22221o",
	"o54544q11q22211o",
	".oooo4pqqp1oooo.",
	"....o443321o....",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
GATHERING_MAT = {**{k: "metal" for k in "123456"}, **{k: "patina" for k in "pqe"}, **GEM_MAT}

# --- Fortification: netherite knight's great-helm with gold crest & ember eyes, pointed kite shield ---
FORT_PAL = {**shades((32, 26, 30), (58, 50, 54), (82, 72, 75), (106, 95, 97), (130, 119, 120), (158, 148, 146), (192, 182, 178)),
	"f": (244, 126, 32), "g": (255, 224, 126), "s": (34, 62, 162), "S": (84, 128, 236), "t": (196, 140, 38), "u": (252, 216, 104)}
FORTIFICATION = check([
	"......oooo......",
	"...oooo56oooo...",
	"...o66554432o...",
	"...otuuuuuuto...",
	"...o1gf11fg1o...",
	"...o54322211o...",
	"....o432211o....",
	"..ooo432211ooo..",
	".o6654tuut3221o.",
	"o56544uSst22211o",
	"o45443tsst22111o",
	".oooo43tt31oooo.",
	"....o11tu11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
FORT_MAT = {**{k: "metal" for k in "123456"}, **{k: "glow" for k in "fg"}, **{k: "shield" for k in "sStu"}}

# --- Growth: resin amber, organic leafy crown with blossom bud, emerald eyes, outlined chest sprout ---
GROWTH_PAL = {**shades((76, 24, 8), (124, 44, 12), (168, 68, 16), (208, 100, 24), (234, 134, 38), (250, 172, 64), (255, 214, 128)),
	"L": (20, 62, 16), "l": (36, 96, 24), "m": (66, 148, 42), "n": (122, 202, 68), "k": (246, 132, 178), "y": (255, 232, 124),
	**gem((72, 236, 134), (8, 152, 62))}
GROWTH = check([
	"....LL.LLL......",
	"...LmnmkykLL....",
	"..LmnnmkkmmnL...",
	"..oLmmllllmLo...",
	"...o56544332o...",
	"...o56X436X2o...",
	"...o5XZ43XZ2o...",
	"....o443321o....",
	".oooo5LnnL1oooo.",
	"o5665LnmLmL2221o",
	"o54544LllL32211o",
	".oooo43LL31oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
GROWTH_MAT = {**{k: "resin" for k in "123456"}, **{k: "leaf" for k in "lmn"}, "k": "flower", "y": "flower", **GEM_MAT}

# --- Seeking: lapis, ornate gold-rimmed hood with brow clasp & compass dial ('y' rows 9-12, x 6-9) ---
SEEK_PAL = {**shades((12, 20, 56), (24, 40, 104), (36, 60, 142), (50, 84, 180), (74, 114, 210), (112, 150, 234), (168, 196, 250)),
	"a": (132, 86, 18), "b": (212, 158, 48), "c": (252, 218, 106), "w": (156, 156, 166), "y": (232, 228, 214)}
SEEKING = check([
	"................",
	"......oooo......",
	"....oo5664oo....",
	"...o56bccb42o...",
	"...o5cb11bc2o...",
	"...o51c11c12o...",
	"...o41b11b11o...",
	"....o443321o....",
	".oooo5ccba1oooo.",
	"o5665cyyyya2221o",
	"o5454byyyya2211o",
	".ooooayyyyaoooo.",
	"....oayyyyao....",
	".....obaaao.....",
	".....o4321o.....",
	"......oooo......",
])
SEEK_MAT = {**{k: "stone" for k in "123456"}, **{k: "gold" for k in "abc"}, "y": "dial", "w": "dial"}
NEEDLE_RED = (218, 38, 38)
NEEDLE_DARK = (70, 72, 82)

# --- Beginning: emerald with overhanging grass-tuft cap, amethyst eyes, framed grass-block emblem ---
BEGIN_PAL = {**shades((6, 46, 24), (10, 82, 42), (16, 118, 58), (24, 154, 76), (40, 188, 98), (90, 224, 144), (180, 250, 208)),
	"G": (36, 66, 14), "g": (68, 108, 24), "h": (110, 156, 44), "H": (158, 204, 76),
	"d": (92, 60, 34), "D": (146, 104, 62),
	**gem((212, 156, 255), (124, 60, 198))}
BEGINNING = check([
	"....GGGGGGGG....",
	"...GhHHHHHHhG...",
	"..GghhHhhHhhgG..",
	"..oGgghgghggGo..",
	"...o5g544g42o...",
	"...o56X436X2o...",
	"...o5XZ43XZ2o...",
	"....o443321o....",
	".oooo511111oooo.",
	"o56651HhhH12221o",
	"o54541dDDd12211o",
	".oooo411111oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
BEGIN_MAT = {**{k: "stone" for k in "123456"}, **{k: "grass" for k in "ghH"}, **{k: "dirt" for k in "dD"}, **GEM_MAT}

# --- End: amethyst, harmonious outlined end-stone crown (no gaps), enderman face, gleaming ender pearl ---
END_PAL = {**shades((36, 18, 64), (66, 38, 112), (96, 62, 152), (128, 90, 192), (160, 122, 220), (192, 158, 238), (228, 206, 255)),
	"P": (64, 52, 54), "p": (188, 184, 124), "q": (242, 240, 192), "k": (18, 10, 24), "m": (208, 16, 252), "M": (254, 182, 255),
	"t": (16, 76, 68), "T": (42, 172, 150), "w": (196, 255, 240), **gem((64, 196, 166), (16, 92, 82))}
END = check([
	".......PP.......",
	"...PP.PqqP.PP...",
	"...PqPPqqPPqP...",
	"...PpqppppqpP...",
	"...okkkkkkkko...",
	"...okmMkkmMko...",
	"...okkkkkkkko...",
	"....o443321o....",
	".oooo511111oooo.",
	"o56651TwTt12221o",
	"o54541tTTt12211o",
	".oooo411111oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
END_MAT = {**{k: "stone" for k in "123456"}, **{k: "crown" for k in "pq"}, "k": "face", "m": "eye", "M": "eye",
	**{k: "pearl" for k in "tTw"}, **GEM_MAT}

# --- Herding: ruby-red redstone, distinct wool fleece cap & curled ridged ram horns, flared gold bell ---
HERD_PAL = {**shades((52, 8, 12), (96, 14, 20), (138, 22, 28), (178, 34, 38), (212, 58, 56), (238, 102, 96), (254, 166, 156)),
	"W": (244, 242, 234), "w": (196, 192, 180), "K": (84, 58, 36), "h": (158, 128, 86), "H": (228, 204, 152),
	"a": (122, 76, 18), "b": (200, 146, 42), "B": (242, 204, 86), "c": (255, 246, 180), **gem((252, 218, 106), (172, 112, 24))}
HERDING = check([
	"................",
	".....KKKKKK.....",
	"..KKKWWWWWWKKK..",
	".KHHKWWwwWWKHHK.",
	".KhHKo5653oKHhK.",
	".KhhKoX43XoKhhK.",
	"..KK.oZ43Zo.KK..",
	"....o443321o....",
	".oooo53BB31oooo.",
	"o56654bBcb32221o",
	"o54544BBBB32211o",
	".oooo4aooa1oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
HERD_MAT = {**{k: "ruby" for k in "123456"}, **{k: "wool" for k in "Ww"}, **{k: "horn" for k in "hH"},
	**{k: "gold" for k in "abBc"}, **GEM_MAT}

# --- Clear Skies: pearlescent quartz, continuous golden sunburst crown, framed sky-and-sun medallion ---
SKY_PAL = {**shades((82, 72, 74), (144, 132, 130), (186, 176, 174), (216, 208, 204), (234, 230, 224), (246, 244, 240), (255, 254, 252)),
	"A": (152, 94, 16), "y": (228, 166, 36), "Y": (255, 234, 114), "k": (36, 88, 176), "s": (74, 150, 232), "S": (162, 216, 255),
	**gem((110, 194, 255), (28, 86, 192))}
CLEAR_SKIES = check([
	".......AA.......",
	"...AA.AYYA.AA...",
	"..AyYAAYYAAYyA..",
	"...AyYYYYYYyA...",
	"...o56654332o...",
	"...o56X446X2o...",
	"...o5XZ54XZ2o...",
	"....o443321o....",
	".oooo5yYYy1oooo.",
	"o5665ysYYsy2221o",
	"o5454ykSSky2211o",
	".oooo4yyyy1oooo.",
	"....o11yY11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
SKY_MAT = {**{k: "quartz" for k in "123456"}, **{k: "gold" for k in "yY"}, **{k: "sky" for k in "ksS"}, **GEM_MAT}

# --- North Wind: diamond, continuous jagged glacial tiara (no gaps), symmetrical frost-star emblem ---
NORTH_PAL = {**shades((10, 58, 70), (22, 102, 116), (40, 148, 160), (72, 192, 198), (118, 224, 224), (174, 246, 240), (234, 255, 252)),
	"i": (176, 218, 244), "I": (242, 252, 255), "b": (24, 62, 146), "f": (164, 216, 252), "F": (255, 255, 255),
	"m": (18, 46, 92), **gem((68, 116, 228), (20, 44, 134))}
NORTH_WIND = check([
	".......oo.......",
	"...oo.oIIo.oo...",
	"..oIIooIIooIIo..",
	"...oIiIIIIiIo...",
	"...o56654332o...",
	"...o56X446X2o...",
	"...o5XZ44XZ2o...",
	"....o443321o....",
	".oooo5FbbF1oooo.",
	"o56654bFFb32221o",
	"o54544bFFb32211o",
	".oooo4FbbF1oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
NORTH_MAT = {**{k: "ice" for k in "123456"}, **{k: "icicle" for k in "iI"}, **{k: "flake" for k in "bfF"}, **GEM_MAT}


def dial_centre(grid):
	pts = [(x, y) for y, row in enumerate(grid) for x, ch in enumerate(row) if ch == "y"]
	return (min(p[0] for p in pts) + max(p[0] for p in pts) + 1) / 2.0, (min(p[1] for p in pts) + max(p[1] for p in pts) + 1) / 2.0


def draw_needle(img, scale, centre, frame):
	px = img.load()
	cx, cy = centre[0] * scale, centre[1] * scale
	angle = 2 * math.pi * frame / 16
	dx, dy = math.sin(angle), -math.cos(angle)

	def put(t, colour):
		x = int(math.floor(cx + dx * t))
		y = int(math.floor(cy + dy * t))
		if SEEKING[y // scale][x // scale] == "y":
			px[x, y] = rgba(colour)

	reach = 2.0 * scale
	for i in range(1, 40):
		put(-reach * 0.5 * i / 40, NEEDLE_DARK)
	for i in range(0, 60):
		put(reach * i / 60, NEEDLE_RED)
	return img


def write(name, img16, img32):
	for n, img in ((16, img16), (32, img32)):
		OUT[n].mkdir(parents=True, exist_ok=True)
		img.save(OUT[n] / (name + ".png"))
	print("wrote", name)


def main():
	plain = [
		("totem_of_keeping", KEEPING, KEEPING_PAL, KEEPING_MAT, "o", {"o": "1"}, 11),
		("totem_of_gathering", GATHERING, GATHERING_PAL, GATHERING_MAT, "o", {"o": "1"}, 12),
		("totem_of_fortification", FORTIFICATION, FORT_PAL, FORT_MAT, "o", {"o": "1"}, 13),
		("totem_of_growth", GROWTH, GROWTH_PAL, GROWTH_MAT, "oL", {"o": "1", "L": "l"}, 14),
		("totem_of_the_beginning", BEGINNING, BEGIN_PAL, BEGIN_MAT, "oG", {"o": "1", "G": "g"}, 16),
		("totem_of_the_end", END, END_PAL, END_MAT, "oP", {"o": "1", "P": "p"}, 17),
		("totem_of_herding", HERDING, HERD_PAL, HERD_MAT, "oK", {"o": "1", "K": "h"}, 18),
		("totem_of_clear_skies", CLEAR_SKIES, SKY_PAL, SKY_MAT, "oA", {"o": "1", "A": "y"}, 19),
		("totem_of_north_wind", NORTH_WIND, NORTH_PAL, NORTH_MAT, "o", {"o": "1"}, 20),
	]
	for name, grid, pal, mat, outline, inner, seed in plain:
		write(name, render(grid, pal), render32(grid, pal, mat, outline=outline, inner=inner, bevel=1, seed=seed, cf=True))
	base16 = render(SEEKING, SEEK_PAL)
	base32 = render32(SEEKING, SEEK_PAL, SEEK_MAT, outline="o", inner={"o": "1"}, bevel=1, seed=15, cf=True)
	centre = dial_centre(SEEKING)
	for frame in range(16):
		write("totem_of_seeking_%02d" % frame, draw_needle(base16.copy(), 1, centre, frame), draw_needle(base32.copy(), 2, centre, frame))


if __name__ == "__main__":
	main()
