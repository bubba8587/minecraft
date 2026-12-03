#!/usr/bin/env python3
# dte:B16,C6
"""Item textures for the totems of Bubba's Totems & Artifacts other than Warding (tools/warding-textures.py), 16x and
their 32x twins, each drawn as its own 32x grid in Faithful 32x's style (specs/textures.md, "No scripted upscales").
Agent-made, listed in docs/art-todo.md for the owner to redo or tweak; never AI-generated.

  python3 tools/totems-textures.py
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pixelart import check, render, rgba  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "mods" / "bubbas_totems_artifacts" / "src" / "main" / "resources"
OUT = {16: RES / "assets" / "bubbas_totems_artifacts" / "textures" / "item",
	32: RES / "resourcepacks" / "bubbas_totems_artifacts_32x" / "assets" / "bubbas_totems_artifacts" / "textures" / "item"}


def shades(*cols):
	"""Outline 'o' then '1'..'6', darkest to lightest."""
	return {k: c for k, c in zip("o123456", cols)}


def gem(light, dark, shine):
	"""Gem shades; shine is the 32x-only highlight '*'."""
	return {"X": light, "Z": dark, "*": shine}

# --- Keeping: crying obsidian vault keeper — gold vault arch on brow, crisp magenta gem eyes (no bleed),
# indented neck, folded obsidian arms hugging a gold-bound chest with lock, magenta belt gem ---
KEEPING_PAL = {
	**shades((18, 10, 32), (38, 20, 64), (58, 32, 94), (80, 48, 124), (108, 70, 160), (142, 100, 198), (182, 144, 234)),
	"a": (124, 76, 18), "b": (198, 142, 38), "c": (244, 208, 88), "d": (255, 246, 178),
	**gem((244, 146, 255), (160, 46, 224), (255, 214, 255)),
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
	".........o6654bccb4443o.........",
	"........o664bccddccb433o........",
	"........o664abbccbba332o........",
	"........o654aa2222aa221o........",
	"........o55555554432211o........",
	"........o654*X4432*X442o........",
	"........o553XX4432XX321o........",
	"........o543XZ4331XZ221o........",
	"........o442ZZ3321ZZ221o........",
	"........o33344322232111o........",
	"........oo222221111111oo........",
	"..........o2221111111o..........",
	"..........o4443333221o..........",
	".......ooo433322221111ooo.......",
	".....oo655432221111111113oo.....",
	"....o6654432bcddddcb2223232o....",
	"....o5554431abccccba2222221o....",
	"....o5544331aaacdaaa2222211o....",
	"....o5444321bcbcobcb2222111o....",
	"....o4443321bcbbabcb1121111o....",
	"....oo343321abbbbbba111111oo....",
	"......o33322332X*XZ311111o......",
	"......oo2222221ZXZZ21111oo......",
	"........o22233233331111o........",
	"........oo223322222111oo........",
	"..........o2332222111o..........",
	"..........oo23222211oo..........",
	"............o221111o............",
	"............oooooooo............",
], 32)

# --- Gathering: polished copper idol — patina brow band, raised cupped arms welcoming/pulling items,
# distinct indented neck, round oxidized-copper pull-ring on the chest ---
GATHERING_PAL = {
	**shades((68, 26, 12), (118, 48, 22), (164, 72, 38), (204, 102, 54), (232, 136, 82), (250, 174, 120), (255, 218, 172)),
	"p": (24, 86, 74), "q": (66, 176, 144), "e": (166, 248, 218),
	**gem((132, 240, 200), (26, 118, 94), (230, 255, 244)),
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
	".........o666655443343o.........",
	"........o665pqeeeeqp433o........",
	"........o664ppqqqqpp432o........",
	"........o65566655444221o........",
	"........o55544444322221o........",
	"........o654*X4432*X321o........",
	"........o553XX4432XX321o........",
	"...oo...o553XZ4331XZ221o...oo...",
	"..o66o..o443ZZ3321ZZ211o..o43o..",
	"..o666o...o3333222211o...o432o..",
	"..o6665o..oooo2221oooo..o4321o..",
	"..o66655o....o2221o....o43221o..",
	"..o555555o...o2221o...o322221o..",
	"..o4555544oo43222121oo3222211o..",
	"..oo4555433o32111111o3222211oo..",
	"....o45443331peeeep12222111o....",
	"....oo433321pe1111qp222111oo....",
	"......oo2321qe1221qp2111oo......",
	"........o221qq1221pp211o........",
	"........o211pq1111pp111o........",
	"........o1111pqqqqp2111o........",
	"........o11222X*XZ31111o........",
	"........oo1221ZXZZ2111oo........",
	"..........o2234333111o..........",
	"..........o2333222111o..........",
	"..........o3333222111o..........",
	"..........o2332221111o..........",
	"...........o22211111o...........",
	"............oooooooo............",
], 32)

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
	".........o554332222232o.........",
	"........o542vvvuuuut333o........",
	"........o331atttttta221o........",
	"........o21111111111111o........",
	"........o21111111111111o........",
	"........o2efgg1111ggfe1o........",
	"........o21eff1111ffe11o........",
	"........o55444433332221o........",
	"........o44333322222111o........",
	"........o33333322221111o........",
	"........oo233332222111oo........",
	"..........o3333222111o..........",
	"..........o2332222111o..........",
	".....ooooooo33322211ooooooo.....",
	"....o6665554222221113333322o....",
	"....o6554432uvvvvvut2222221o....",
	"....o5554432vSSSssst2222221o....",
	"....o5544331uSSsssrt2222211o....",
	"....o4544331uSssssrt2222111o....",
	".....o444321tsssrrra211111o.....",
	"......o333322tssrra311111o......",
	"........o33222tsra32111o........",
	"........o232222ta322111o........",
	"........oo222223321111oo........",
	"..........o3222222111o..........",
	"..........o3332222111o..........",
	"..........o2332222111o..........",
	"...........o22221111o...........",
	"............oooooooo............",
], 32)

# --- Growth: resin amber dryad idol — organic leafy canopy with pink/gold blossom, distinct amber head
# with emerald eyes, indented neck, gently curved branch-arms, dark-outlined green sprout, rooted foot ---
GROWTH_PAL = {
	**shades((72, 22, 8), (120, 42, 12), (166, 66, 16), (206, 98, 24), (234, 134, 38), (252, 174, 66), (255, 218, 132)),
	"L": (18, 56, 14), "l": (36, 98, 24), "m": (68, 152, 42), "n": (128, 208, 70),
	"k": (248, 132, 180), "K": (204, 78, 132), "y": (255, 234, 122),
	**gem((74, 240, 136), (10, 154, 64), (200, 255, 220)),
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
	".........LLLL....LLLL...........",
	"........LmnmnL..LkkkkL..........",
	".......LmnnmnnLLkkyykKL.........",
	"......LmnnnlnnmLkKyyKKmL........",
	"....LmnnmnnnmmlmkKKmmnmlmL......",
	"....LmnlnmnmnmmlmmnmmmlmlL......",
	"....oLmllmmllmllllmlmmmmLo......",
	"....oLLLllllllllllllllLLLo......",
	"........o66666655544332o........",
	"........o65544444322221o........",
	"........o654*X4432*X321o........",
	"........o553XX4332XX321o........",
	"........o543XZ3331XZ221o........",
	"........o433ZZ3321ZZ211o........",
	".........oo4443222321oo.........",
	"..........o3322221111o..........",
	".....ooooo531LL21LL122ooooo.....",
	"...o66664o42LnnLLnmL21o34432o...",
	"..o666553o42LmnnmmlL21o233322o..",
	"..o555442o433LmnmlL321o222211o..",
	"...ooooooo4333LmlL3221ooooooo...",
	"........o433322Ll322212o........",
	"........o332221Ll222111o........",
	"........o322221Ll122111o........",
	"........o32221X*XZ22111o........",
	"........o33221ZXZZ22111o........",
	"........o32222333311111o........",
	"........o33322222211111o........",
	".......o4333222222111111o.......",
	"......o433332222221111111o......",
	"......oo2222221111111111oo......",
	"........oooooooooooooooo........",
], 32)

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
	".........o666665444443o.........",
	"........o664bccddccb443o........",
	"........o664abbccbba442o........",
	"........o66400000000332o........",
	"........o65400000000332o........",
	"........o554dc0000dc321o........",
	"........o554cb0000cb221o........",
	"........o54300000000221o........",
	"........o44200000000211o........",
	"........o33321000013111o........",
	"........oo231100001211oo........",
	"..........o2233222211o..........",
	"..........o3111111111o..........",
	".......ooo51bccccccb12ooo.......",
	".....oo6662bwyyyyyyya2332oo.....",
	"....o66554bwyyyyyyyyya32232o....",
	"....o55554cwyyyyyyyyya22221o....",
	"....o55543cyyyyyyyyyya22221o....",
	"....o55543cyyyyyyyyyya22211o....",
	"....o54443cyyyyyyyyyya22111o....",
	"....o43442byyyyyyyyyya21111o....",
	".....oo332byyyyyyyyyya111oo.....",
	".......o32ayyyyyyyyyya11o.......",
	"........o33ayyyyyyyya31o........",
	"........o222aabbbbaa311o........",
	"..........o3443333221o..........",
	"..........o2332222111o..........",
	"...........o22211111o...........",
	"............oooooooo............",
], 32)
NEEDLE_RED = (218, 38, 38)
NEEDLE_DARK = (70, 72, 82)

# --- Beginning: emerald Overworld monolith idol — lush overhanging grass-turf cap, amethyst eyes,
# architectural blocky shoulders/arms along its sides, framed Overworld grass-block chest emblem ---
BEGIN_PAL = {
	**shades((6, 44, 22), (10, 80, 40), (16, 118, 58), (24, 156, 76), (42, 192, 100), (92, 228, 146), (182, 252, 210)),
	"G": (30, 58, 12), "g": (64, 106, 22), "h": (110, 160, 44), "H": (162, 210, 80),
	"d": (86, 56, 30), "D": (146, 104, 62),
	**gem((216, 160, 255), (124, 60, 198), (246, 226, 255)),
}
BEGINNING = check([
	"...GGGGGGGGGG...",
	"..GhHHHHHHHHhG..",
	"..GghhHhhHhhgG..",
	"..oGgghgghggGo..",
	"....o654432o....",
	"....o5X33X2o....",
	"....o4Z33Z1o....",
	".....o2111o.....",
	"..oooo5432oooo..",
	"..o651HhhH132o..",
	"..o541hggh121o..",
	"..o431dDDd111o..",
	"..oo21dddd12oo..",
	"....o11XZ11o....",
	"....o432221o....",
	".....oooooo.....",
])
BEGINNING_32 = check([
	".......GGGGGGGGGGGGGGGGGG.......",
	".....GGHHHHHHHHHHHHHHHHHHGG.....",
	"....GhHHhHHHHhHHHhHHHHhHHHhG....",
	"....GghhHhhhHhhHhhhHhhhHhhgG....",
	"....GgghhHhhhhHhhhhHhhhhhggG....",
	"....GggghhghhhhghhhhghhggggG....",
	"....oGgggghgggghggggghggggGo....",
	"....ooGGGGGGGGGGGGGGGGGGGGoo....",
	"........o66666555544332o........",
	"........o65544444322221o........",
	"........o654*X4432*X321o........",
	"........o553XX4332XX321o........",
	"........o543XZ3331XZ221o........",
	"........o432ZZ3321ZZ211o........",
	".........oo3443322321oo.........",
	"..........o3333322211o..........",
	"....oooooooo33332221oooooooo....",
	"....o6665555222221113333332o....",
	"....o6554432HHhHHHhH2222221o....",
	"....o5554432hHhhgHhh2222221o....",
	"....o5544331hgHhggHg2222211o....",
	"....o5444321gDgdgDgg2222211o....",
	"....o4443321dDDdDDdd2222111o....",
	"....o4433221DdddDdDd1221111o....",
	"....o3323221ddDdddDd1121111o....",
	"....oooo2221dddddddd2111oooo....",
	"........o22232X*XZ33111o........",
	"........o22221ZXZZ22111o........",
	"........o22222333321111o........",
	"........o22233322211111o........",
	".........o222222111111o.........",
	"..........oooooooooooo..........",
], 32)

# --- End: tall regal amethyst End-idol — sharp 3-spire end-stone crown (harmonious dark outline, no gaps),
# obsidian Enderman face with magenta slit eyes, sleek elongated arms, gleaming framed Ender Pearl ---
END_PAL = {
	**shades((32, 16, 58), (62, 34, 108), (94, 60, 150), (128, 88, 192), (160, 122, 222), (194, 160, 240), (232, 210, 255)),
	"P": (56, 44, 52), "p": (188, 184, 124), "q": (244, 242, 194),
	"k": (16, 10, 22), "m": (208, 16, 252), "M": (254, 186, 255),
	"t": (14, 72, 64), "T": (42, 176, 152), "w": (198, 255, 242),
	**gem((64, 198, 168), (16, 94, 84), (176, 255, 236)),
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
	".......PP....PqqqqP....PP.......",
	"......PqqP...PqqqqP...PqqP......",
	"......PqqqP.PqqqqqqP.PqqqP......",
	"......PqqqqPqqqqqqqqPqqqqP......",
	"......PppqppppppppppppqppP......",
	"......PPppppppppppppppppPP......",
	"........okkkkkkkkkkkkkko........",
	"........okkkkkkkkkkkkkko........",
	"........okmmMMkkkkMMmmko........",
	"........okkmmkkkkkkmmkko........",
	"........okkkkkkkkkkkkkko........",
	"........ookkkkkkkkkkkkoo........",
	"..........o4433332221o..........",
	"..........o2332222111o..........",
	".......ooooo33222111ooooo.......",
	".....oo655443321111122222oo.....",
	"....o665443321tTTt122222232o....",
	"....o55544321tTwwTt22222221o....",
	"....o55443321TwwTTt22222211o....",
	"....o55432321TwTTTt12211111o....",
	"....o543oo321tTTTtt211oo221o....",
	"....o542oo2222tttt3111oo111o....",
	"....o42o..o221X*XZ211o..o11o....",
	".....oo...o221ZXZZ211o...oo.....",
	"..........o2334433111o..........",
	"..........oo23332211oo..........",
	"............o233221o............",
	"............oo2321oo............",
	"..............o21o..............",
	"...............oo...............",
], 32)

# --- Herding: ruby-red shepherd ram idol — white wool fleece cap, open-curled ridged ivory ram horns,
# cozy tucked arms cradling a flared golden pasture bell with hanging clapper ---
HERD_PAL = {**shades((52, 8, 12), (96, 14, 20), (138, 22, 28), (178, 34, 38), (212, 58, 56), (238, 102, 96), (254, 166, 156)),
	"W": (244, 242, 234), "w": (196, 192, 180), "K": (84, 58, 36), "h": (158, 128, 86), "H": (228, 204, 152),
	"a": (122, 76, 18), "b": (200, 146, 42), "B": (242, 204, 86), "c": (255, 246, 180), **gem((252, 218, 106), (172, 112, 24), (255, 250, 200))}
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
	".............KKKKKK.............",
	"...........KKWWWWWWKK...........",
	".........KKWWWWWWWWwwKK.........",
	"....KKKK.KWWWWWWWWWwwwK.KKKK....",
	"...KHHHHKKWwWWWWWWwwwwKKHHHHK...",
	"..KHHhhHHKwWWwWWwWWwwwKHHhhHHK..",
	"..KHhKKhHKo6666666554oKHhKKhHK..",
	"..KHhKKKhKo5445554333oKhKKKhHK..",
	"..KhhKKhhKo5*X5543*X4oKhhKKhhK..",
	"..KhhhhhK.o4XX4442XX3o.KhhhhhK..",
	"...KhhhK..o4XZ4432XZ2o..KhhhK...",
	"....KKK...o3ZZ4332ZZ2o...KKK....",
	"..........o3443332331o..........",
	"..........o3442222221o..........",
	".........ooo42abba31ooo.........",
	".......oo666432aa323432oo.......",
	".....ooo65552aBccBa23322ooo.....",
	"...oo6665453abBccBba3321321oo...",
	"..o66654oo54bBccBBba31oo22221o..",
	"..o66554oo43bBcBBBba21oo22211o..",
	"..o55553ooabBcBBBBBBbaoo21111o..",
	"..o54443ooaBBBBBBBbbbaoo21111o..",
	"....ooo44543aaooooaa33311ooo....",
	"........o433431cb233211o........",
	"........o33331X*XZ22211o........",
	"........o33331ZXZZ22211o........",
	"........o23333433321111o........",
	"........oo233332221111oo........",
	"..........o2333222111o..........",
	"..........oo23322211oo..........",
	"............o222111o............",
	"............oooooooo............",
], 32)

# --- Clear Skies: pearlescent quartz sun-idol — continuous golden sunburst crown, sapphire sky-gem eyes,
# outstretched golden-crested feathered sun-wings, gold-framed sky-and-sun medallion ---
SKY_PAL = {**shades((82, 72, 74), (144, 132, 130), (186, 176, 174), (216, 208, 204), (234, 230, 224), (246, 244, 240), (255, 254, 252)),
	"A": (152, 94, 16), "y": (228, 166, 36), "Y": (255, 234, 114), "k": (36, 88, 176), "s": (74, 150, 232), "S": (162, 216, 255),
	**gem((110, 194, 255), (28, 86, 192), (230, 246, 255))}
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
	"......AA.....AYYYYA.....AA......",
	".....AyYA....AYYYYA....AYyA.....",
	".....AyYYA..AYYYYYYA..AYYyA.....",
	"......AyYYAAYYYYYYYYAAYYyA......",
	"......AyYYYYYYYYYYYYYYYYyA......",
	"......AAyyyyyyyyyyyyyyyyAA......",
	"........o66666665544332o........",
	"........o55544554422221o........",
	"........o554*X5442*X321o........",
	"........o553XX4432XX321o........",
	"........o543XZ4331XZ221o........",
	"........o433ZZ3321ZZ211o........",
	".........oo4443222321oo.........",
	"..........o3222111111o..........",
	"..AAAAAAoo62AyYYYYyA12ooAAAAAA..",
	".AyYYYYyAo3AYsSSSSsyA1oAyyyyyyA.",
	"o666666554AYsSSYYSSsyA333333221o",
	"o566555443AysSYYYYSsyA222222111o",
	".o55555443AysSYYYYSkyA22222111o.",
	"..oo445442AykSSYYSSkyA222211oo..",
	"....oo43323AykkkkkkyA31111oo....",
	"......oooo43AyyyyyyA31oooo......",
	"........o33342yYYy32111o........",
	"........oo2332AyyA2211oo........",
	"..........o2334433111o..........",
	"..........oo23332211oo..........",
	"............o233221o............",
	"............oo2321oo............",
	"..............o21o..............",
	"...............oo...............",
], 32)

# --- North Wind: diamond glacial glider-idol — continuous jagged icicle tiara, cobalt gem eyes,
# swept-up frost-crystal glider pinions, symmetrical white-on-cobalt frost-star emblem ---
NORTH_PAL = {**shades((10, 58, 70), (22, 102, 116), (40, 148, 160), (72, 192, 198), (118, 224, 224), (174, 246, 240), (234, 255, 252)),
	"i": (176, 218, 244), "I": (242, 252, 255), "b": (24, 62, 146), "f": (164, 216, 252), "F": (255, 255, 255),
	"m": (18, 46, 92), **gem((68, 116, 228), (20, 44, 134), (200, 230, 255))}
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
	"......oo.....oIIIIo.....oo......",
	".....oIIo....oIIIIo....oIIo.....",
	".....oIIIo..oIIiiIIo..oIIIo.....",
	"......oIIIooIIiiiiIIooIIIo......",
	"......oIiIIIIIIiiIIIIIIiIo......",
	"......ooiiiiiiiiiiiiiiiioo......",
	"........o66666665544332o........",
	"........o55544554422221o........",
	"oo......o654*X5442*X321o......oo",
	"oIo.....o554XX4432XX321o.....oIo",
	"oIIo....o543XZ4331XZ321o....oIIo",
	"o6IIo...o433ZZ3321ZZ211o...oII3o",
	"o66IIo....o3442222321o....oII41o",
	"o656Iio...o3221111111o...oiI421o",
	"..o666IIoo52FbbffbbF22ooII441o..",
	"...o5564oo42bFbffbFb21oo3321o...",
	"....oooo4531bbFffFbb2231oooo....",
	"........o331fffFFfff221o........",
	"........o321fffFFfff221o........",
	"........o221bbFffFbb211o........",
	"........o221bFbffbFb211o........",
	"........o221FbbffbbF111o........",
	"........o12232X*XZ33111o........",
	"........oo2221ZXZZ2211oo........",
	"..........o2334433111o..........",
	"..........oo23332211oo..........",
	"............o233221o............",
	"............oo2321oo............",
	"..............o21o..............",
	"...............oo...............",
], 32)


DIAL = "yw"


def dial_centre(grid):
	pts = [(x, y) for y, row in enumerate(grid) for x, ch in enumerate(row) if ch in DIAL]
	return (min(p[0] for p in pts) + max(p[0] for p in pts) + 1) / 2.0, (min(p[1] for p in pts) + max(p[1] for p in pts) + 1) / 2.0


def draw_needle(img, grid, frame, dy=0):
	"""The compass needle for one frame, clipped to the dial of grid (16x or 32x); dy shifts it down."""
	px = img.load()
	scale = len(grid) // 16
	cx, cy = dial_centre(grid)
	angle = 2 * math.pi * frame / 16
	dx, dyv = math.sin(angle), -math.cos(angle)

	def put(t, colour):
		x = int(math.floor(cx + dx * t))
		y = int(math.floor(cy + dyv * t))
		if 0 <= y < len(grid) and 0 <= x < len(grid[0]) and grid[y][x] in DIAL and 0 <= y + dy < img.height:
			px[x, y + dy] = rgba(colour)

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
		("totem_of_keeping", KEEPING, KEEPING_32, KEEPING_PAL),
		("totem_of_gathering", GATHERING, GATHERING_32, GATHERING_PAL),
		("totem_of_fortification", FORTIFICATION, FORTIFICATION_32, FORT_PAL),
		("totem_of_growth", GROWTH, GROWTH_32, GROWTH_PAL),
		("totem_of_the_beginning", BEGINNING, BEGINNING_32, BEGIN_PAL),
		("totem_of_the_end", END, END_32, END_PAL),
		("totem_of_herding", HERDING, HERDING_32, HERD_PAL),
		("totem_of_clear_skies", CLEAR_SKIES, CLEAR_SKIES_32, SKY_PAL),
		("totem_of_north_wind", NORTH_WIND, NORTH_WIND_32, NORTH_PAL),
	]
	for name, grid, grid32, pal in plain:
		write(name, render(grid, pal), render(grid32, pal))
	base16 = render(SEEKING, SEEK_PAL)
	base32 = render(SEEKING_32, SEEK_PAL)
	for frame in range(16):
		write("totem_of_seeking_%02d" % frame, draw_needle(base16.copy(), SEEKING, frame), draw_needle(base32.copy(), SEEKING_32, frame))


if __name__ == "__main__":
	main()
