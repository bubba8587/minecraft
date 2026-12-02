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

# --- Keeping: crying obsidian, magenta gem eyes, clutching a small gold-bound chest -----------------
KEEPING_PAL = {**shades((18, 10, 32), (38, 20, 64), (58, 32, 94), (80, 48, 124), (106, 68, 158), (138, 96, 194), (176, 138, 228)),
	"a": (122, 76, 18), "b": (200, 146, 42), "c": (240, 202, 84), "d": (255, 244, 176), **gem((244, 146, 255), (160, 46, 224))}
KEEPING = check([
	"................",
	"................",
	".....oooooo.....",
	"....o566654o....",
	"...o56544432o...",
	"...o56X446X2o...",
	"...o5XZ54XZ2o...",
	"....o443321o....",
	".oooo5abba1oooo.",
	"o56655bccb22221o",
	"o54544adda32211o",
	".oooo4aaaa1oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
KEEPING_MAT = {**{k: "stone" for k in "123456"}, **{k: "gold" for k in "abcd"}, **GEM_MAT}

# --- Gathering: polished copper, upturned hands, oxidized-copper ring, verdigris gem eyes ----------
GATHERING_PAL = {**shades((72, 28, 14), (124, 52, 26), (168, 76, 42), (206, 104, 58), (232, 136, 84), (248, 172, 120), (255, 214, 168)),
	"p": (24, 86, 74), "q": (66, 172, 142), "e": (162, 246, 216), **gem((126, 236, 196), (26, 114, 92))}
GATHERING = check([
	"................",
	"................",
	".....oooooo.....",
	"....o566543o....",
	"...o56654332o...",
	"...o56X436X2o...",
	"...o5XZ43XZ2o...",
	"oo..o443321o..oo",
	"o5ooo54pp21ooo2o",
	"o56654qeeq32221o",
	"o54544q11q22211o",
	".oooo4pqqp1oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
GATHERING_MAT = {**{k: "metal" for k in "123456"}, **{k: "patina" for k in "pqe"}, **GEM_MAT}

# --- Fortification: netherite, gold-banded helm with glowing visor slit, gold/lapis shield ---------
FORT_PAL = {**shades((32, 26, 30), (58, 50, 54), (82, 72, 75), (106, 95, 97), (130, 119, 120), (158, 148, 146), (192, 182, 178)),
	"f": (244, 126, 32), "g": (255, 224, 126), "s": (34, 62, 162), "S": (68, 106, 214), "t": (196, 140, 38), "u": (252, 216, 104)}
FORTIFICATION = check([
	"................",
	"...oooooooooo...",
	"...o66655443o...",
	"...otuuuuuuto...",
	"...o1gf11fg1o...",
	"...o54433221o...",
	"...o44332211o...",
	"....oo4321oo....",
	".oooo5tuut1oooo.",
	"o56655tSst22221o",
	"o54544tsst32211o",
	".oooo43tt31oooo.",
	"....o542221o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
FORT_MAT = {**{k: "metal" for k in "123456"}, **{k: "glow" for k in "fg"}, **{k: "shield" for k in "sStu"}}

# --- Growth: resin amber, leafy crown with pink blossom, emerald eyes, chest sprout ----------------
GROWTH_PAL = {**shades((76, 24, 8), (124, 44, 12), (168, 68, 16), (208, 100, 24), (234, 134, 38), (250, 172, 64), (255, 214, 128)),
	"L": (20, 62, 16), "l": (36, 96, 24), "m": (66, 148, 42), "n": (122, 202, 68), "k": (246, 132, 178), "y": (255, 232, 124),
	**gem((72, 236, 134), (8, 152, 62))}
GROWTH = check([
	".....LLLLLL.....",
	"...LLmnnnmmLL...",
	"..LmnnkynmmmlL..",
	"...oLmmllmmlo...",
	"...o56544332o...",
	"...o56X436X2o...",
	"...o5XZ43XZ2o...",
	"....o443321o....",
	".oooo54LnL1oooo.",
	"o56654nmlmn2221o",
	"o545443LlL32211o",
	".oooo431L31oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
GROWTH_MAT = {**{k: "resin" for k in "123456"}, **{k: "leaf" for k in "lmn"}, "k": "flower", "y": "flower", **GEM_MAT}

# --- Seeking: lapis, gold hood & compass dial (dial stays on 'y' rows 9-12, x 6-9) -----------------
SEEK_PAL = {**shades((12, 20, 56), (24, 40, 104), (36, 60, 142), (50, 84, 180), (74, 114, 210), (112, 150, 234), (168, 196, 250)),
	"a": (132, 86, 18), "b": (212, 158, 48), "c": (252, 218, 106), "w": (156, 156, 166), "y": (232, 228, 214)}
SEEKING = check([
	"................",
	"................",
	".....oooooo.....",
	"....o566543o....",
	"...o5bbbbbb2o...",
	"...o5cb11cb2o...",
	"...o5ba11ba2o...",
	"....o443321o....",
	".oooo5abba1oooo.",
	"o5665ayyyyb2221o",
	"o5454ayyyyb2211o",
	".ooooayyyyboooo.",
	"....oayyyybo....",
	".....oabbbo.....",
	".....o4321o.....",
	"......oooo......",
])
SEEK_MAT = {**{k: "stone" for k in "123456"}, **{k: "gold" for k in "abc"}, "y": "dial", "w": "dial"}
NEEDLE_RED = (218, 38, 38)
NEEDLE_DARK = (70, 72, 82)

# --- Beginning: emerald wearing a grass cap, amethyst eyes, grass block chest emblem ---------------
BEGIN_PAL = {**shades((6, 46, 24), (10, 82, 42), (16, 118, 58), (24, 154, 76), (40, 188, 98), (90, 224, 144), (180, 250, 208)),
	"G": (36, 66, 14), "g": (68, 108, 24), "h": (110, 156, 44), "H": (158, 204, 76),
	"d": (92, 60, 34), "D": (146, 104, 62),
	**gem((212, 156, 255), (124, 60, 198))}
BEGINNING = check([
	".....GGGGGG.....",
	"...GGhHHHHhGG...",
	"..GghHhhhhHhgG..",
	"...oGghgghggo...",
	"...o5g544g43o...",
	"...o56X436X2o...",
	"...o5XZ43XZ2o...",
	"....o443321o....",
	".oooo5HhhH1oooo.",
	"o56654hggh32221o",
	"o54544dDDd32211o",
	".oooo4dddd1oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
BEGIN_MAT = {**{k: "stone" for k in "123456"}, **{k: "grass" for k in "ghH"}, **{k: "dirt" for k in "dD"}, **GEM_MAT}

# --- End: amethyst, pale end-stone crown, enderman black face & magenta eyes, ender pearl ----------
END_PAL = {**shades((36, 18, 64), (66, 38, 112), (96, 62, 152), (128, 90, 192), (160, 122, 220), (192, 158, 238), (228, 206, 255)),
	"P": (118, 112, 72), "p": (188, 184, 124), "q": (240, 238, 188), "k": (18, 10, 24), "m": (208, 16, 252), "M": (252, 164, 255),
	"t": (16, 76, 68), "T": (42, 164, 144), "w": (186, 252, 234), **gem((64, 196, 166), (16, 92, 82))}
END = check([
	"...PP.PPPP.PP...",
	"...PpPPqqPPpP...",
	"...PpqqqqqqpP...",
	"....okkkkkko....",
	"...okkkkkkkko...",
	"...okmMkkmMko...",
	"...okkkkkkkko...",
	"....o443321o....",
	".oooo5tTTt1oooo.",
	"o56654TwTt32221o",
	"o54544tTTt32211o",
	".oooo4tttt1oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
END_MAT = {**{k: "stone" for k in "123456"}, **{k: "crown" for k in "pq"}, "k": "face", "m": "eye", "M": "eye",
	**{k: "pearl" for k in "tTw"}, **GEM_MAT}

# --- Herding: ruby-red redstone, woolly ram's head with outlined ivory horns, gold bell ------------
HERD_PAL = {**shades((52, 8, 12), (96, 14, 20), (138, 22, 28), (178, 34, 38), (212, 58, 56), (238, 102, 96), (254, 166, 156)),
	"W": (244, 242, 234), "w": (200, 196, 184), "K": (92, 70, 48), "h": (156, 132, 98), "H": (222, 206, 168),
	"a": (122, 76, 18), "b": (200, 146, 42), "B": (242, 204, 86), "c": (255, 246, 180), **gem((252, 218, 106), (172, 112, 24))}
HERDING = check([
	"................",
	"...KK.KKKK.KK...",
	"..KHHKWWWWKHHK..",
	".KhHWWwwwwWWHhK.",
	".KhHoWWWWWWoHhK.",
	"..KKo5XZ4XZoKK..",
	"....o544332o....",
	"....o443321o....",
	".oooo5aBBa1oooo.",
	"o56654bBcb32221o",
	"o54544bbbb32211o",
	".oooo4aBBa1oooo.",
	"....o11XZ11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
HERD_MAT = {**{k: "ruby" for k in "123456"}, **{k: "wool" for k in "Ww"}, **{k: "horn" for k in "hH"},
	**{k: "gold" for k in "abBc"}, **GEM_MAT}

# --- Clear Skies: quartz, outlined gold sun crown, sky-blue gem eyes, sun-in-sky chest emblem ------
SKY_PAL = {**shades((82, 68, 66), (136, 118, 112), (178, 162, 156), (208, 196, 188), (228, 222, 214), (243, 240, 234), (254, 253, 250)),
	"A": (172, 112, 22), "y": (230, 168, 38), "Y": (255, 230, 108), "k": (42, 98, 186), "s": (74, 148, 228), "S": (152, 208, 252),
	**gem((110, 194, 255), (28, 86, 192))}
CLEAR_SKIES = check([
	".......AA.......",
	"...AA.AYYA.AA...",
	"..AyYAyYYyAYyA..",
	"...Ao566543oA...",
	"...o56654332o...",
	"...o56X446X2o...",
	"...o5XZ54XZ2o...",
	"....o443321o....",
	".oooo5kSsk1oooo.",
	"o56654sYYs32221o",
	"o54544sYYs32211o",
	".oooo4kssk1oooo.",
	"....o11yY11o....",
	".....o5432o.....",
	".....o4321o.....",
	"......oooo......",
])
SKY_MAT = {**{k: "quartz" for k in "123456"}, **{k: "gold" for k in "yY"}, **{k: "sky" for k in "ksS"}, **GEM_MAT}

# --- North Wind: diamond, outlined icicle crown, deep-blue gem eyes, crisp snowflake emblem --------
NORTH_PAL = {**shades((10, 58, 70), (22, 102, 116), (40, 148, 160), (72, 192, 198), (118, 224, 224), (174, 246, 240), (234, 255, 252)),
	"i": (176, 218, 244), "I": (242, 252, 255), "b": (26, 66, 148), "f": (182, 224, 252), "F": (255, 255, 255),
	"m": (18, 46, 92), **gem((68, 116, 228), (20, 44, 134))}
NORTH_WIND = check([
	"...oo..oo..oo...",
	"...oIo.oIo.oIo..",
	"...oIioIiiIoIo..",
	"....o566543o....",
	"...o56654332o...",
	"...o56X446X2o...",
	"...o5XZ44XZ2o...",
	"....o443321o....",
	".oooo5bFFb1oooo.",
	"o56654FbfF32221o",
	"o54544FfbF32211o",
	".oooo4bFFb1oooo.",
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
