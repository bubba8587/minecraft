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

# --- Keeping: crying obsidian vault keeper — gold vault arch on brow, crisp magenta gem eyes (no bleed),
# indented neck, folded obsidian arms hugging a gold-bound chest with lock, magenta belt gem ---
KEEPING_PAL = {
	**shades((18, 10, 32), (38, 20, 64), (58, 32, 94), (80, 48, 124), (108, 70, 160), (142, 100, 198), (182, 144, 234)),
	"a": (124, 76, 18), "b": (198, 142, 38), "c": (244, 208, 88), "d": (255, 246, 178),
	**gem((244, 146, 255), (160, 46, 224)),
}
KEEPING = check([
	"................",
	".....oooooo.....",
	"....o5bccb4o....",
	"....o654432o....",
	"....o5X33X2o....",
	"....o4Z33Z1o....",
	"....oo3221oo....",
	".....o2111o.....",
	"...ooo4321ooo...",
	"..o651cccc132o..",
	"..o541baab121o..",
	"..o431baab111o..",
	"...oo11XZ11oo...",
	"....o432221o....",
	".....o3221o.....",
	"......oooo......",
])
KEEPING_32 = check([
	"................................",
	"................................",
	"..........oooooooooooo..........",
	".........o555accccb332o.........",
	"........o655bddddddc222o........",
	"........o65544433332211o........",
	"........o55444333322211o........",
	"........o541XX3333XX121o........",
	"........o541XZ3333ZX121o........",
	"........o431ZZ3333ZZ111o........",
	"........o43333222221111o........",
	"........o33322222211111o........",
	".........oo3222221111oo.........",
	"..........o2211111111o..........",
	"..........o2111111111o..........",
	".......ooo443332222111ooo.......",
	"......o65541adddddda13221o......",
	".....o66541cddddddddc12211o.....",
	".....o55441cccccccccc12111o.....",
	".....o54431bbb1aa1bbb11111o.....",
	".....o44331bbb1111bba11111o.....",
	".....o43321bbbaaaabba11111o.....",
	"......o32211aaaaaaaa11111o......",
	".......oo21111XZZX11111oo.......",
	"........o32211ZZZZ11111o........",
	"........o32221111111111o........",
	".........o433222221111o.........",
	".........o332222211111o.........",
	"..........oo32221111oo..........",
	"............oooooooo............",
	"................................",
	"................................",
], 32)
KEEPING_MAT = {**{k: "stone" for k in "123456"}, **{k: "gold" for k in "abcd"}, **GEM_MAT}

# --- Gathering: polished copper idol — patina brow band, raised cupped arms welcoming/pulling items,
# distinct indented neck, round oxidized-copper pull-ring on the chest ---
GATHERING_PAL = {
	**shades((68, 26, 12), (118, 48, 22), (164, 72, 38), (204, 102, 54), (232, 136, 82), (250, 174, 120), (255, 218, 172)),
	"p": (24, 86, 74), "q": (66, 176, 144), "e": (166, 248, 218),
	**gem((132, 240, 200), (26, 118, 94)),
}
GATHERING = check([
	"................",
	".....oooooo.....",
	"....o6qeeq4o....",
	"....o654432o....",
	"....o5X43X2o....",
	".oo.o4Z32Z1o.oo.",
	".o6o.oo22oo.o3o.",
	".o56o.o11o.o32o.",
	".o55oo4321oo21o.",
	"..o441peep121o..",
	"...oo1q11q1oo...",
	"....o1pqqp1o....",
	"....o11XZ11o....",
	".....o4321o.....",
	".....o3211o.....",
	"......oooo......",
])
GATHERING_32 = check([
	"................................",
	"................................",
	"..........oooooooooooo..........",
	".........o665peeeep432o.........",
	"........o6654qqqqqq3321o........",
	"........o65544433332211o........",
	"........o55444333322211o........",
	"........o541XX3333XX121o........",
	"........o541XZ3333ZX121o........",
	"...oo...o431ZZ3333ZZ111o...oo...",
	"..o66o..o43333222221111o..o43o..",
	"..o655o..oo3222221111oo..o432o..",
	"..o554o...o2211111111o...o322o..",
	"..o544o...o2111111111o...o321o..",
	"..o443oo..o3322222111o..oo221o..",
	"...o433ooo4433pqqp2211ooo321o...",
	"...o43322111peeeeeep11222111o...",
	"....oo32211peeqqqqeep12211oo....",
	"......oo211pq111111qp111oo......",
	"........o21pq111111qp11o........",
	"........o21pqq1111qqp11o........",
	"........o211pqqqqqqp111o........",
	"........o2111pppppp1111o........",
	"........o21111XZZX11111o........",
	".........o2111ZZZZ1111o.........",
	".........o433222211111o.........",
	"..........o4332221111o..........",
	"..........o3322211111o..........",
	"...........oo222111oo...........",
	"............oooooooo............",
	"................................",
	"................................",
], 32)
GATHERING_MAT = {**{k: "metal" for k in "123456"}, **{k: "patina" for k in "pqe"}, **GEM_MAT}

# --- Fortification: netherite bastion sentinel — distinct great-helm with gold brow band & recessed
# glowing ember visor, indented neck, broad armored pauldrons & braced arms (no Evoker wings), and a
# gold-rimmed lapis heater shield sealed cleanly on every edge over a sturdy netherite plinth ---
FORT_PAL = {
	**shades((24, 20, 28), (46, 40, 50), (68, 60, 72), (94, 86, 98), (124, 114, 128), (158, 148, 162), (198, 190, 204)),
	"e": (208, 78, 18), "f": (250, 138, 28), "g": (255, 228, 114),
	"r": (24, 48, 132), "s": (44, 86, 198), "S": (104, 156, 252),
	"a": (146, 94, 22), "t": (208, 150, 40), "u": (250, 216, 92), "v": (255, 246, 174),
}
FORTIFICATION = check([
	"................",
	".....oooooo.....",
	"....o6uuut4o....",
	"....o211111o....",
	"....ofg11gfo....",
	"....o543321o....",
	"....oo3221oo....",
	".....o1111o.....",
	"..oooo5432oooo..",
	"..o651uuut132o..",
	"..o541uSst121o..",
	"...o41tsra11o...",
	"....o32ta21o....",
	"....oo2111oo....",
	".....o4321o.....",
	"......oooo......",
])
FORTIFICATION_32 = check([
	"................................",
	"................................",
	"..........oooooooooooo..........",
	".........o666555544332o.........",
	"........o66555444433221o........",
	"........o55444433322211o........",
	"........ovuuuuuuuuutttao........",
	"........ouuuuuuttttttaao........",
	"........o11111111111111o........",
	"........o1efgg1111ggfe1o........",
	"........o11ef111111fe11o........",
	"........o55444333322211o........",
	"........o44313322221211o........",
	".........oo3322222111oo.........",
	"..........o2211111111o..........",
	"..........o1111111111o..........",
	".....ooooo554433322111ooooo.....",
	"....o666541vuuuuuuuut133221o....",
	"....o655431uSSsssssrt122211o....",
	"....o554421uSSsssssrt122111o....",
	"....o443321uSsssssrra121111o....",
	".....o43321tSsssssrra11111o.....",
	".....o332221tssssrra111111o.....",
	"......o322211tssrra111111o......",
	".......o322211ttaa111111o.......",
	"........o222111ta111111o........",
	"........oo222111111111oo........",
	".........o544332221111o.........",
	".........o443322211111o.........",
	"..........oo32221111oo..........",
	"............oooooooo............",
	"................................",
], 32)
FORT_MAT = {**{k: "metal" for k in "123456"}, **{k: "glow" for k in "efg"}, **{k: "shield" for k in "rsSatu"}}

# --- Growth: resin amber dryad idol — organic leafy canopy with pink/gold blossom, distinct amber head
# with emerald eyes, indented neck, gently curved branch-arms, dark-outlined green sprout, rooted foot ---
GROWTH_PAL = {
	**shades((72, 22, 8), (120, 42, 12), (166, 66, 16), (206, 98, 24), (234, 134, 38), (252, 174, 66), (255, 218, 132)),
	"L": (18, 56, 14), "l": (36, 98, 24), "m": (68, 152, 42), "n": (128, 208, 70),
	"k": (248, 132, 180), "K": (204, 78, 132), "y": (255, 234, 122),
	**gem((74, 240, 136), (10, 154, 64)),
}
GROWTH = check([
	"....LLL.LLL.....",
	"...LmnnLkykL....",
	"..LmnnnmkKmmL...",
	"..oLmmllllmLo...",
	"....o654432o....",
	"....o5X33X2o....",
	"....o4Z33Z1o....",
	".....o2111o.....",
	"..ooo43LL21ooo..",
	".o65o3LnnL2o32o.",
	"..ooo3LmLm2ooo..",
	"....o31Ll11o....",
	"....o11XZ11o....",
	"....o432221o....",
	"...oo321121oo...",
	"....oooooooo....",
])
GROWTH_32 = check([
	"................................",
	".........LLLLL..LLLLLL..........",
	".......LLmmnnnLLkkykkLL.........",
	"......LmmnnnnnmkkyykkmmL........",
	".....LmmnnmmnnmkkKKkkmmnL.......",
	".....LmmnmmmmmmllKKllmmmlL......",
	"......oLmmmmllllllllmmmLo.......",
	"........ooLLllllllllLLoo........",
	"........o66554433332211o........",
	"........o55444333322211o........",
	"........o541XX3333XX121o........",
	"........o541XZ3333ZX121o........",
	"........o431ZZ3333ZZ111o........",
	".........oo3222221111oo.........",
	"..........o2211111111o..........",
	"..........o2111111111o..........",
	".....oooo44333222221111oooo.....",
	"...oo665o4332LL22LL2211o332oo...",
	"..o66543o33LnnmLLmnnL21o32211o..",
	"...oo432o32LnnmLLmnnL11o221oo...",
	".....oooo322LmmLLmmL111oooo.....",
	"........o3222LLmmLL1111o........",
	"........o32222LllL11111o........",
	"........o22111XZZX11111o........",
	"........o22111ZZZZ11111o........",
	"........o43322222111111o........",
	".......o4332222211111111o.......",
	"......o432221111111122111o......",
	"......oo3221oo2222oo1121oo......",
	".......ooooo..oooo..ooooo.......",
	"................................",
	"................................",
], 32)
GROWTH_MAT = {**{k: "resin" for k in "123456"}, **{k: "leaf" for k in "lmn"}, "k": "flower", "K": "flower", "y": "flower", **GEM_MAT}

# --- Sifting: the Singer of the Sift (Minecraft Dungeons II) — a frosted teal canopy hood like the Sift's snow-capped
# trees, dripping at the brim; a pale face beneath, eyes closed, mouth open in song; a soul held glowing in cupped hands;
# rooted in a mound of the Sift's red sculk ---
SIFT_PAL = {
	**shades((14, 34, 42), (20, 56, 62), (30, 88, 92), (44, 122, 122), (74, 164, 156), (122, 204, 192), (186, 234, 226)),
	"w": (240, 252, 250),
	"F": (248, 232, 206), "G": (218, 190, 162), "k": (88, 50, 62), "p": (240, 166, 168),
	"S": (150, 208, 238), "T": (228, 248, 255), "U": (92, 156, 206), "V": (36, 82, 130),
	"r": (64, 20, 36), "R": (120, 38, 58), "q": (172, 64, 82), "Q": (214, 108, 118),
}
SIFTING = check([
	"....oooooooo....",
	"..oowwwwwwwwoo..",
	".owwwww6wwww6wo.",
	".o6w665w6656w5o.",
	".o554545545445o.",
	".o322323323223o.",
	".ooo2GkGGkG2ooo.",
	"...o2pFFFFp2o...",
	"...o2GFkkFG2o...",
	"...o22333322o...",
	"...o3STTTTS3o...",
	"...o2SVTTVS2o...",
	"...oFGSUUSGFo...",
	"..oR4qQRRQq4Ro..",
	"..orRqrRRrqRro..",
	"..oooooooooooo..",
])
SIFTING_32 = check([
	"................................",
	"..........oooooooooooo..........",
	".......ooowwwwwwwwwwwwooo.......",
	".....oowwwwwwwwwwwwwwww66oo.....",
	"....owwwwwwwwww6wwwwwwww666o....",
	"...o6wwwwwwwwwwwwwwwwwwww6w6o...",
	"...o5wwww6w5ww66www5w6ww6w55o...",
	"...o45w665w44w56ww54w66w5w54o...",
	"...o4456454434w5445345w54434o...",
	"...o343454344345343443453433o...",
	"...o232332323343232332323222o...",
	"...o121112121122112121121111o...",
	"...ooooo23GGGGGGGGGGGG32ooooo...",
	".......o23GkkkGGGGkkkG32o.......",
	".......o23FFFFFFFFFFFF32o.......",
	".......o23ppFFFFFFFFpp32o.......",
	".......o23FFFFFkkFFFFF32o.......",
	".......o22GFFFFkkFFFFG22o.......",
	".......o2222333333332222o.......",
	".......o2333444444443332o.......",
	".......o33SSTTTTTTTTSS33o.......",
	".......o23STTTTTTTTTTS32o.......",
	".......o2STTVVTTTTVVTSS2o.......",
	".......o2SSTVVTTTTVVSUS2o.......",
	".......oFGSSSSSVVSSSUUGFo.......",
	".......oFFGSUUUUUUUUSGFFo.......",
	".....oQqQqQqQQqQQqQQqQqQqQo.....",
	".....oqq45qRqqQqqRqqQq54qqo.....",
	".....oRqq4qqRqqRrqqRqq4qqRo.....",
	".....orRRRqRrRRrrRRrRqRRRro.....",
	"......oooooooooooooooooooo......",
	"................................",
], 32)
SIFT_MAT = {**{k: "leaf" for k in "123456w"}, **{k: "skin" for k in "FGkp"}, **{k: "soul" for k in "STUV"},
	**{k: "sculk" for k in "rRqQ"}}

# --- Seeking: lapis navigator idol — gold-trimmed explorer's hood, glowing gold eyes in deep shadow,
# indented neck, compact cloaked arms cradling a big gold-bezeled compass dial ('y' rows 9-12, x 6-9) ---
SEEK_PAL = {
	**shades((12, 20, 54), (24, 40, 102), (36, 62, 144), (50, 86, 184), (76, 118, 214), (116, 156, 238), (174, 202, 252)),
	"0": (8, 14, 36),
	"a": (132, 86, 18), "b": (212, 158, 48), "c": (252, 222, 108), "d": (255, 246, 180),
	"w": (162, 162, 174), "y": (236, 232, 218),
}
SEEKING = check([
	"................",
	".....oooooo.....",
	"....o5bccb4o....",
	"....o600003o....",
	"....o5c00c2o....",
	"....o400001o....",
	"....oo2001oo....",
	".....o1111o.....",
	"...oo5ccba2oo...",
	"..o65cyyyya32o..",
	"..o54byyyya21o..",
	"..o43ayyyya11o..",
	"...ooayyyyaoo...",
	"....o2abba1o....",
	".....o3221o.....",
	"......oooo......",
])
SEEKING_32 = check([
	"................................",
	"................................",
	"..........oooooooooooo..........",
	".........o555bccccb332o.........",
	"........o655bddddccb221o........",
	"........o65b00000000b21o........",
	"........o55000000000021o........",
	"........o540cc0000cc021o........",
	"........o540cd0000dc021o........",
	"........o430bb0000bb011o........",
	"........o43000000000011o........",
	".........oo3200000011oo.........",
	"..........o2211111111o..........",
	"..........o2111111111o..........",
	".......ooo554433222111ooo.......",
	"......o665443332222111221o......",
	".....o665431cddddcba112211o.....",
	".....o55441cdccccccba12111o.....",
	".....o54431cyyyyyyyya12111o.....",
	".....o54321cyyyyyyyya11111o.....",
	".....o44321byyyyyyyya11111o.....",
	".....o43321byyyyyyyya11111o.....",
	".....o43221byyyyyyyya11111o.....",
	"......o3221ayyyyyyyya1111o......",
	"......o3221ayyyyyyyya1111o......",
	".......oo21ayyyyyyyya11oo.......",
	"........o31baaaaaaaab11o........",
	".........o32bbbbbbba11o.........",
	"..........oo32221111oo..........",
	"............oooooooo............",
	"................................",
	"................................",
], 32)
SEEK_MAT = {**{k: "stone" for k in "123456"}, **{k: "gold" for k in "abcd"}, "y": "dial", "w": "dial"}
NEEDLE_RED = (218, 38, 38)
NEEDLE_DARK = (70, 72, 82)

# --- Beginning: the Keeper of Layers — a core sample of the world carved into an idol: a seedling on a turf cap,
# then dirt (with glowing emerald eyes), stone (an emerald ore fleck, arms hugging a glowing amethyst cluster)
# and deepslate at the foot. No neck and no arms out: a capsule under an overhanging turf cap ---
BEGIN_PAL = {
	"o": (24, 26, 22),
	"m": (44, 100, 30), "n": (92, 168, 50), "N": (152, 214, 94),
	"G": (54, 94, 30), "g": (80, 132, 44), "h": (108, 166, 60), "H": (146, 200, 90),
	"a": (82, 57, 37), "b": (114, 81, 55), "c": (145, 105, 73),
	"1": (86, 86, 88), "2": (106, 106, 108), "3": (124, 124, 126), "4": (142, 142, 144), "5": (160, 160, 162),
	"6": (182, 182, 184),
	"k": (38, 38, 46), "l": (60, 60, 70), "L": (84, 84, 96),
	"X": (176, 255, 204), "Z": (28, 212, 98),
	"E": (66, 232, 124), "e": (20, 120, 62),
	"u": (90, 48, 148), "v": (150, 92, 214), "w": (220, 180, 255),
}
BEGINNING = check([
	"......oo.oo.....",
	".....onnmnNo....",
	"....oooomooo....",
	"...oHhHHhHHho...",
	"..ohHgHhHHgHho..",
	"..oGgbGgbGbgGo..",
	"...ocbXbbXbao...",
	"...obbZbbZaao...",
	"...oa3bab2a2o...",
	"...o533wv324o...",
	"...o63wwvu35o...",
	"...o56vvvu65o...",
	"...o456uu654o...",
	"...oLlLlklLlo...",
	"...olklkllEko...",
	"....oooooooo....",
])
BEGINNING_32 = check([
	"..........ooo......ooo..........",
	".........onNNo....oNNno.........",
	".........omnnNo..oNnnmo.........",
	"..........ommnnmmnnmmo..........",
	"...........oooommoooo...........",
	".........oooooommoooooo.........",
	"........oHHhHHhmmHhHHhHo........",
	".......ohHhHHhHhhHHhHHho........",
	"......ohHhgHhHHhgHhHhHho........",
	".....ohHhgHhHhgHhHhgHhHhhgo.....",
	".....oGhgGgGhgGgGhgGgGhgGGo.....",
	".....oGgGbGgcbGbcGgbGgGgGGo.....",
	"......oocbGcbbcbGbcbGbaaoo......",
	".......occbbcbbbbcbbbaaao.......",
	".......ocbbXXbbbbXXbbaaao.......",
	".......obcbXZbbbaZXbaaaao.......",
	".......obbbZZbbbaZZbaaaao.......",
	".......oab3bbaab33baa2aao.......",
	".......o6561333wv3321545o.......",
	".......o656133wwvu221545o.......",
	".......o656133wwvu321545o.......",
	".......o6561w3wwvu3u1545o.......",
	".......o5566wuwwvuvu6655o.......",
	".......o45566wwvvuu66554o.......",
	".......o344566uvvu665443o.......",
	".......o2233444444332211o.......",
	".......oLLlLLlLLlkLLlLkko.......",
	".......olllkllllklEelkkko.......",
	".......oLlkkLLlkkLeekkkko.......",
	".......okklkkklkkkkklkkko.......",
	"........oooooooooooooooo........",
	"................................",
], 32)
BEGIN_MAT = {**{k: "stone" for k in "123456"}, **{k: "grass" for k in "GghHmnN"}, **{k: "dirt" for k in "abc"},
	**{k: "deepslate" for k in "klL"}, **{k: "glow" for k in "uvwXZ"}, "E": "gem", "e": "gem"}

# --- End: tall regal amethyst End-idol — sharp 3-spire end-stone crown (harmonious dark outline, no gaps),
# obsidian Enderman face with magenta slit eyes, sleek elongated arms, gleaming framed Ender Pearl ---
END_PAL = {
	**shades((32, 16, 58), (62, 34, 108), (94, 60, 150), (128, 88, 192), (160, 122, 222), (194, 160, 240), (232, 210, 255)),
	"P": (56, 44, 52), "p": (188, 184, 124), "q": (244, 242, 194),
	"k": (16, 10, 22), "m": (208, 16, 252), "M": (254, 186, 255),
	"t": (14, 72, 64), "T": (42, 176, 152), "w": (198, 255, 242),
	**gem((64, 198, 168), (16, 94, 84)),
}
END = check([
	".......PP.......",
	"...PP.PqqP.PP...",
	"...PqPPqqPPqP...",
	"...PpqppppqpP...",
	"....okkkkkko....",
	"....omMkkMmo....",
	"....okkkkkko....",
	".....o2111o.....",
	"...ooo4321ooo...",
	"..o651tTTt132o..",
	"..o541TwTt121o..",
	"..o4o1tTTt1o1o..",
	"..oo.o1XZ1o.oo..",
	".....o4321o.....",
	"......o31o......",
	".......oo.......",
])
END_32 = check([
	"...............PP...............",
	"..............PqqP..............",
	".......PP.....PqqP.....PP.......",
	".......PqP...PqppqP...PqP.......",
	".......PqqP.PPqqqqPP.PqqP.......",
	".......PpqqPPpqqqqpPPqqpP.......",
	".......PppppppppppppppppP.......",
	"........okkkkkkkkkkkkkko........",
	"........okkkkkkkkkkkkkko........",
	"........okmmMMkkkkMMmmko........",
	"........okmmMMkkkkMMmmko........",
	"........okkkkkkkkkkkkkko........",
	".........ookkkkkkkkkkoo.........",
	"..........o2211111111o..........",
	"..........o2111111111o..........",
	"......oooo554433222111oooo......",
	".....o665o4311tttt1121o321o.....",
	".....o654o31ttTTTTtt11o221o.....",
	".....o554o31tTwwTTTt11o211o.....",
	".....o543o21tTwTTTTt11o211o.....",
	".....o443o21tTTTTTTt11o111o.....",
	".....o432o21ttTTTTtt11o111o.....",
	".....o332o2111tttt1111o111o.....",
	".....o321o2211XZZX1111o111o.....",
	"......ooo.o211ZZZZ111o.ooo......",
	"..........o4332221111o..........",
	"..........o3322211111o..........",
	"...........o32221111o...........",
	"............o221111o............",
	".............oo11oo.............",
	"...............oo...............",
	"................................",
], 32)
END_MAT = {**{k: "stone" for k in "123456"}, **{k: "crown" for k in "pq"}, "k": "face", "m": "eye", "M": "eye",
	**{k: "pearl" for k in "tTw"}, **GEM_MAT}

# --- Herding: ruby-red shepherd ram idol — white wool fleece cap, open-curled ridged ivory ram horns,
# cozy tucked arms cradling a flared golden pasture bell with hanging clapper ---
HERD_PAL = {**shades((52, 8, 12), (96, 14, 20), (138, 22, 28), (178, 34, 38), (212, 58, 56), (238, 102, 96), (254, 166, 156)),
	"W": (244, 242, 234), "w": (196, 192, 180), "K": (84, 58, 36), "h": (158, 128, 86), "H": (228, 204, 152),
	"a": (122, 76, 18), "b": (200, 146, 42), "B": (242, 204, 86), "c": (255, 246, 180), **gem((252, 218, 106), (172, 112, 24))}
HERDING = check([
	"......KKKK......",
	"....KKWWWWKK....",
	"..KKHHWWwwHHKK..",
	".KHHKo5654oKHHK.",
	".KhHKoX43XoKHhK.",
	".KhhKoZ43ZoKhhK.",
	"..KK.o3221o.KK..",
	"....oo4aa3oo....",
	"..oo65aBBa32oo..",
	".o65o4bBcb2o21o.",
	".o54oaBBBBao11o.",
	"..oo34aooa21oo..",
	"....o21XZ11o....",
	"....o432221o....",
	".....o3221o.....",
	"......oooo......",
])
HERDING_32 = check([
	"............KKKKKKKK............",
	".........KKKWWWWWWWWKKK.........",
	"......KKKWWWWWWwwWWWWWWKKK......",
	"....KKHHKWWwwwwwwwwwwWWKHHKK....",
	"...KHHhHKooooooooooooooKhHHHK...",
	"..KHHhK.Ko566554433221oK.KhHHK..",
	"..KHhK..Ko565544433211oK..KhHK..",
	"..KhhK..Ko51XX4444XX12oK..KhhK..",
	"..KhhK..Ko41XZ3333ZX11oK..KhhK..",
	"...KhhK.Ko41ZZ3333ZZ11oK.KhhK...",
	"....KKhK.oo3222221111oo.KhKK....",
	".....KK...o3222111111o...KK.....",
	"...........o22111111o...........",
	".......oooo5544332211oooo.......",
	".....oo6654321aaaa1221111oo.....",
	"....o6655o431abBBba121o2211o....",
	"....o6554o31abBccBba11o2111o....",
	"...o65544o31bBBccBBb11o21111o...",
	"...o55443o21bBBcBBBB11o11111o...",
	"...o54433o2abBBBBBBba1o11111o...",
	"...o54332o1abBBBBBBba1o11111o...",
	"....o4332o1aBBBBBBBBa1o1111o....",
	"....oo322o1aaaaaaaaaa1o111oo....",
	"......oooo211ooBBoo111oooo......",
	"........o43211oooo11111o........",
	"........o43221XZZX11111o........",
	"........o43321ZZZZ11111o........",
	".........o433222211111o.........",
	"..........o3322211111o..........",
	"...........oo322211oo...........",
	".............oooooo.............",
	"................................",
], 32)
HERD_MAT = {**{k: "ruby" for k in "123456"}, **{k: "wool" for k in "Ww"}, **{k: "horn" for k in "hH"},
	**{k: "gold" for k in "abBc"}, **GEM_MAT}

# --- Clear Skies: pearlescent quartz sun-idol — continuous golden sunburst crown, sapphire sky-gem eyes,
# outstretched golden-crested feathered sun-wings, gold-framed sky-and-sun medallion ---
SKY_PAL = {**shades((82, 72, 74), (144, 132, 130), (186, 176, 174), (216, 208, 204), (234, 230, 224), (246, 244, 240), (255, 254, 252)),
	"A": (152, 94, 16), "y": (228, 166, 36), "Y": (255, 234, 114), "k": (36, 88, 176), "s": (74, 150, 232), "S": (162, 216, 255),
	**gem((110, 194, 255), (28, 86, 192))}
CLEAR_SKIES = check([
	".......AA.......",
	"...AA.AYYA.AA...",
	"..AyYAAYYAAYyA..",
	"...AyYYYYYYyA...",
	"....o565432o....",
	"....o5X43X2o....",
	"....o4Z33Z1o....",
	".....o2111o.....",
	".AAAo5yYYy2oAAA.",
	"o6554ysYYsy2221o",
	".o543ykSSky121o.",
	"..ooo4yyyy1ooo..",
	"....o21yY11o....",
	".....o4321o.....",
	"......o31o......",
	".......oo.......",
])
CLEAR_SKIES_32 = check([
	"...............AA...............",
	"..............AYYA..............",
	".......AA.....AYYA.....AA.......",
	"......AyYA...AYYYYA...AYyA......",
	"......AyyYA.AAYYYYAA.AYyyA......",
	".......AyyYAAYYYYYYAAYyyA.......",
	"........AyyyyYYYYYYyyyyA........",
	"........o56665544332211o........",
	"........o56555444332211o........",
	"........o551XX4444XX121o........",
	"........o441XZ4433ZX121o........",
	"........o431ZZ3333ZZ111o........",
	".........oo3322221111oo.........",
	"..........o3222111111o..........",
	"...........o22111111o...........",
	"..AAAAAAooo5544332211oooAAAAAA..",
	".AyyyyYYo5541yyyyyy1321oYYyyyyA.",
	"o6665544o431ykssssky121o3322111o",
	"o6554433o41ysSYYYYSsy11o2221111o",
	".o554332o31ykSYYYYSky11o221111o.",
	"..oo4321o31yksSSSSsky11o1111oo..",
	"....oooo.o1ykksssskky1o.oooo....",
	".........o21yyssssyy11o.........",
	"..........o21yyyyyy11o..........",
	"..........o3211yy1111o..........",
	"...........o431YY111o...........",
	"...........o432yy211o...........",
	"............o322111o............",
	".............o2211o.............",
	"..............oooo..............",
	"...............oo...............",
	"................................",
], 32)
SKY_MAT = {**{k: "quartz" for k in "123456"}, **{k: "gold" for k in "yY"}, **{k: "sky" for k in "ksS"}, **GEM_MAT}

# --- North Wind: diamond glacial glider-idol — continuous jagged icicle tiara, cobalt gem eyes,
# swept-up frost-crystal glider pinions, symmetrical white-on-cobalt frost-star emblem ---
NORTH_PAL = {**shades((10, 58, 70), (22, 102, 116), (40, 148, 160), (72, 192, 198), (118, 224, 224), (174, 246, 240), (234, 255, 252)),
	"i": (176, 218, 244), "I": (242, 252, 255), "b": (24, 62, 146), "f": (164, 216, 252), "F": (255, 255, 255),
	"m": (18, 46, 92), **gem((68, 116, 228), (20, 44, 134))}
NORTH_WIND = check([
	".......oo.......",
	"...oo.oIIo.oo...",
	"..oIIooIIooIIo..",
	"...oIiIIIIiIo...",
	"....o565432o....",
	"oo..o5X43X2o..oo",
	"oIo.o4Z33Z1o.oIo",
	"o6Io.o2111o.oI2o",
	".o65ooFbbFoo32o.",
	"..oo51bFFb12oo..",
	"....o1bFFb1o....",
	"....o1FbbF1o....",
	"....o21XZ11o....",
	".....o4321o.....",
	"......o31o......",
	".......oo.......",
])
NORTH_WIND_32 = check([
	"...............oo...............",
	"..............oIIo..............",
	".......oo.....oIIo.....oo.......",
	"......oIIo...oIiiIo...oIIo......",
	"......oIiIo.ooIIIIoo.oIiIo......",
	".......oIiiIIiIIIIiIIiiIo.......",
	"........oiiiiiiiiiiiiiio........",
	"........o56665544332211o........",
	"........o56555444332211o........",
	".oo.....o551XX4444XX121o.....oo.",
	"oIIo....o441XZ4433ZX121o....oIIo",
	"oI6Io...o431ZZ3333ZZ111o...oI3Io",
	"oI65Io...oo3322221111oo...oI21Io",
	".o654Io...o3222111111o...oI211o.",
	".o6543oo...o22111111o...oo2111o.",
	"..o55432ooo5544332211ooo22111o..",
	"..oo5432o41bbbbFFbbbb12o1111oo..",
	"...oo432o31bFbbFFbbFb11o111oo...",
	"....oo32o31bbfFffFfbb11o11oo....",
	".....ooo.o1bFFfFFfFFb1o.ooo.....",
	".........o1bFFfFFfFFb1o.........",
	".........o1bbfFffFfbb1o.........",
	".........o1bFbbFFbbFb1o.........",
	".........o1bbbbFFbbbb1o.........",
	"..........o1111111111o..........",
	"..........o321XZZX111o..........",
	"...........o31ZZZZ11o...........",
	"...........o43222111o...........",
	"............o322111o............",
	".............o2211o.............",
	"..............oooo..............",
	"...............oo...............",
], 32)
NORTH_MAT = {**{k: "ice" for k in "123456"}, **{k: "icicle" for k in "iI"}, **{k: "flake" for k in "bfF"}, **GEM_MAT}


# --- Unending: the Finality angel — pearl-white idol under a floating gold halo, starlight eyes, upswept feathered
# wings, a glowing Far-Shore portal heart on the chest, gold belt, the body tapering to a spectral point ---
UNEND_PAL = {
	"o": (26, 46, 58), "1": (136, 166, 180), "2": (176, 204, 216), "3": (212, 232, 240), "4": (238, 248, 252),
	"5": (255, 255, 255), "g": (212, 178, 92), "h": (248, 228, 152), "t": (58, 178, 188), "c": (136, 236, 242),
}
UNENDING = check([
	"....ogh5hhgo....",
	"................",
	"....oooooooo....",
	"....o544321o....",
	"....o5c22c1o....",
	"....o433211o....",
	".oo..oo21oo..oo.",
	"o54oo432211oo21o",
	"o543o2tcct1o321o",
	"o432o2c55c1o211o",
	".o32o2tcct1o21o.",
	"..ooo1ghhg1ooo..",
	"....o322211o....",
	".....o3221o.....",
	"......o21o......",
	".......oo.......",
])
UNENDING_32 = check([
	".........oooooooooooooo.........",
	".........oghh55hhhhhhgo.........",
	".........ogggghhhhggggo.........",
	".........oooooooooooooo.........",
	"................................",
	"...........oooooooooo...........",
	"..........o5444443322o..........",
	".........o544444333221o.........",
	".........o54c53333c521o.........",
	".........o44cc3333cc11o.........",
	".........o443333322111o.........",
	".........o333222221111o.........",
	"..........oooo2211oooo..........",
	".ooo......oooo2211oooo......ooo.",
	".o5554oooo443333222111oooo3444o.",
	".o555544oo443322221111oo334444o.",
	".o554443oo222tttttt111oo233344o.",
	".o452453oo22tcc55cct11oo243143o.",
	".o342343oo22tc5555ct11oo232132o.",
	"..o32432oo22tc5555ct11oo12312o..",
	"...o2432oo22tcc55cct11oo1231o...",
	"....o212oo222tttttt111oo111o....",
	".....ooo.o11ghhhhhhg11o.ooo.....",
	".........o11ggghhggg11o.........",
	".........o332222221111o.........",
	".........o332222211111o.........",
	"..........oo33222211oo..........",
	"...........o33222211o...........",
	"............oo2211oo............",
	".............o2211o.............",
	"..............oooo..............",
	"................................",
], 32)
UNEND_MAT = {**{k: "pearl" for k in "12345"}, **{k: "gold" for k in "gh"}, **{k: "glow" for k in "tc"}}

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
		("totem_of_keeping", KEEPING, KEEPING_32, KEEPING_PAL, KEEPING_MAT, "o", {"o": "1"}, 11),
		("totem_of_gathering", GATHERING, GATHERING_32, GATHERING_PAL, GATHERING_MAT, "o", {"o": "1"}, 12),
		("totem_of_fortification", FORTIFICATION, FORTIFICATION_32, FORT_PAL, FORT_MAT, "o", {"o": "1"}, 13),
		("totem_of_growth", GROWTH, GROWTH_32, GROWTH_PAL, GROWTH_MAT, "oL", {"o": "1", "L": "l"}, 14),
		("totem_of_the_beginning", BEGINNING, BEGINNING_32, BEGIN_PAL, BEGIN_MAT, "o", {"o": "1"}, 16),
		("totem_of_the_end", END, END_32, END_PAL, END_MAT, "oP", {"o": "1", "P": "p"}, 17),
		("totem_of_herding", HERDING, HERDING_32, HERD_PAL, HERD_MAT, "oK", {"o": "1", "K": "h"}, 18),
		("totem_of_clear_skies", CLEAR_SKIES, CLEAR_SKIES_32, SKY_PAL, SKY_MAT, "oA", {"o": "1", "A": "y"}, 19),
		("totem_of_north_wind", NORTH_WIND, NORTH_WIND_32, NORTH_PAL, NORTH_MAT, "o", {"o": "1"}, 20),
		("totem_of_sifting", SIFTING, SIFTING_32, SIFT_PAL, SIFT_MAT, "o", {"o": "1"}, 21),
		("totem_of_unending", UNENDING, UNENDING_32, UNEND_PAL, UNEND_MAT, "o", {"o": "1"}, 22),
	]
	for name, grid, grid32, pal, mat, outline, inner, seed in plain:
		img32 = render(grid32, pal) if grid32 is not None else render32(grid, pal, mat, outline=outline, inner=inner, bevel=1, seed=seed, cf=True)
		write(name, render(grid, pal), img32)
	base16 = render(SEEKING, SEEK_PAL)
	base32 = render(SEEKING_32, SEEK_PAL)
	centre = dial_centre(SEEKING)
	for frame in range(16):
		write("totem_of_seeking_%02d" % frame, draw_needle(base16.copy(), 1, centre, frame), draw_needle(base32.copy(), 2, centre, frame))


if __name__ == "__main__":
	main()
