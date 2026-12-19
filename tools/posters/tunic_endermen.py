#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Endermen and cairns (specs/posters.md "Field guides"; its place in the book: specs/field-guide.md,
pages from book.pages("endermen")). Opens with corner titles, as TUNIC's p.27 and p.40: THE CAIRNS over a finished cairn
with a numbered key (the Cathedral's way) on the left, THE ENDERMEN on the right; each page reads alone.

Layers, all true to specs/endermen/ and EndermanTuning / CairnDesign / CairnTrades (renders: model3d/poses_endermen.py,
whose cairns are CairnDesign ported line for line and checked block for block against the game's own code):
  pictures   a finished chorus cairn (the commonest form) with its offerings, trade pad and a vigil ring staring at it;
             the seven forms, unevenly known (three rendered and named, two pencil-traced with quoted nicknames, two
             faint and unnamed); one cairn growing (its later stages traced) night by night with builders carrying its blocks; the trade at the pad
             in four steps; a dug hole and an enderman bringing the grass that was taken; farmland jumped back to dirt;
             an angry enderman and a busy one;
  numbers    sites few and far apart (one per 384 x 384, 128 apart, drawn as a scatter, not printed); the cap 2 to 8 as it grows; 1-2 blocks a night at first, ~32
             nights for this 64-block one; the stare 2-4 s, back in 4-10 s, nobody within 16; holes within 48, 12 deep;
             anger within 24; a vigil of 8 refilling ~4 a minute, a vanilla enderman 0-1 pearl;
  secrets    the tallest rod lies on its side pointing to the stronghold (the note); 3 in 10 finished cairns leave an
             offering once (the note); what comes back from the pad (a few answers and blank slots, no odds);
  links      the Totem of the Beginning offering (totems; its silhouette also tabs to the Beginning: the Heart Altar's key),
             the Totem of the End's kin (totems), a shred beside an answer (relic vaults), a chorus cairn traced upside
             down with a "?" and a tab to the Beginning, whose plaza hangs one (cairn_inverted) (LINKS); a small dark uncarved
             5-wide frame by the island, no tab, nothing said (a hint at the Beginning's gates).
"""
from __future__ import annotations

import base64
import io
import sys
from functools import lru_cache
from pathlib import Path

from PIL import Image, ImageChops

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidebook as gb  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402
import vanilla_jar  # noqa: E402

LINKS = {"cairn_beginning": "totems", "end_kin": "totems", "cairn_shreds": "relic_vaults", "heart_offering": "beginning", "cairn_inverted": "beginning"}

NOTES = [
    gb.Note("why does this one<br>lie on its side?", 600, 58, size=30, rotate=-4.0,
            source='specs/endermen/design.md "Cairns point to the stronghold": the tallest end rod lies on its side at the '
                   'top, pointing toward the nearest stronghold, so observant players can follow cairns there'),
    gb.Note("something left<br>at its foot...?", 1690, 750, size=28, rotate=-5.0,
            source='specs/endermen/ripple-and-pulse.md "Cairn offerings": 0.30 of complete cairns (OFFERING_SHARE) leave a '
                   'Totem of the Beginning lying 2 outside the footprint, once ever'),
]

T = gk.Theme(
    ink="#211B2B", accent="#9A62B4", deep=(84, 50, 112), head="#6A4C86", head2="#8E8150", border="#2C2238",
    card="#FAF8F2", paper="#EFEBE2",
    wash=("radial-gradient(ellipse 60% 45% at 30% 24%, rgba(214,190,230,.55), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 74% 78%, rgba(232,226,176,.5), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 82% 14%, rgba(206,196,232,.4), transparent 70%)"),
    trim="linear-gradient(to right,#4A3462,#9A62B4 50%,#C8BC7A)", corner="#B4A6C4")
DEEP = T.deep
EARTH = (104, 92, 44)
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"
TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
# the seven forms as the previous owner knew them: three seen up close (the common ones), two glimpsed and nicknamed,
# two only half seen (specs/posters.md "Somebody put this book together")
FORMS = [("chorus", "CHORUS", "seen"), ("grove", "GROVE", "seen"), ("spire", "SPIRE", "seen"),
         ("canopy", '"CANOPY"?', "glimpsed"), ("arch", "", "faint"), ("henge", '"HENGE"?', "glimpsed"),
         ("leaning", "", "faint")]


# ---------- small pieces ----------

def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


@lru_cache(maxsize=None)
def tile(path: str, tint: tuple | None = None) -> str:
    """A vanilla texture's first square frame, tinted like the game tints it where asked."""
    im = vanilla_jar.open_image(f"textures/{path}.png").convert("RGBA")
    im = im.crop((0, 0, im.width, im.width))
    if tint:
        im = ImageChops.multiply(im, Image.new("RGBA", im.size, (*tint, 255)))
    return _uri(im)


def ta(name: str) -> str:
    return gk.b64(TA_TEX / f"{name}.png")


@lru_cache(maxsize=None)
def ender_face() -> str:
    tex = vanilla_jar.open_image("textures/entity/enderman/enderman.png").convert("RGBA")
    tex.alpha_composite(vanilla_jar.open_image("textures/entity/enderman/enderman_eyes.png").convert("RGBA"))
    return _uri(tex.crop((8, 8, 16, 16)))


@lru_cache(maxsize=None)
def steve() -> str:
    return _uri(vanilla_jar.open_image("textures/entity/player/wide/steve.png").convert("RGBA").crop((8, 8, 16, 16)))


def px(src: str, w: float, extra: str = "") -> str:
    return f'<img class="px" src="{src}" style="width:{w}px; {extra}" />'


def num(text: str, size: int = 22, color: str = T.ink) -> str:
    return f'<span class="num" style="color:{color}; font-size:{size}px;">{text}</span>'


def kw(text: str, size: int = 15, color: str = T.ink) -> str:
    return f'<span class="kw" style="font-size:{size}px; color:{color};">{text}</span>'


def row(*parts: str, gap: int = 8) -> str:
    return f'<div style="display:flex; align-items:center; gap:{gap}px;">{"".join(parts)}</div>'


def face(uri: str, w: float = 26) -> str:
    return px(uri, w, f"border:2px solid {T.ink};")


def page_tab(subject: str, late: bool = False) -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    n = book.pages(subject)[1 if late else 0]
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{T.ink};">'
            f'<span style="border:2px solid {T.ink}; border-radius:3px; padding:0 4px; background:#fff;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{T.ink}"/></svg></span>')


def mid_click() -> str:
    """Sneak + the middle mouse button (the wheel pressed)."""
    m = (f'<svg width="26" height="34" viewBox="0 0 26 34"><rect x="2" y="2" width="22" height="30" rx="10" fill="#fff" stroke="{T.ink}" stroke-width="2.2"/>'
         f'<line x1="2" y1="14" x2="24" y2="14" stroke="{T.ink}" stroke-width="2"/><line x1="13" y1="2" x2="13" y2="14" stroke="{T.ink}" stroke-width="2"/>'
         f'<rect x="10" y="5" width="6" height="8" rx="3" fill="{T.accent}" stroke="{T.ink}" stroke-width="1.6"/></svg>')
    return (f'<span style="display:inline-flex; align-items:center; gap:4px;"><span style="font:700 15px Liberation Sans; border:2px solid {T.ink};'
            f' border-radius:5px; padding:1px 6px; background:#fff;">⇧</span><b>+</b>{m}</span>')


def circled(n: int, size: int = 26) -> str:
    return (f'<span style="flex-shrink:0; display:inline-flex; align-items:center; justify-content:center; width:{size}px; height:{size}px; border-radius:50%;'
            f' background:{T.ink}; color:#fff; font:900 {size * .58:.0f}px Liberation Sans; border:2px solid #F4EFE4;">{n}</span>')


@lru_cache(maxsize=None)
def portal_mote(k: int) -> str:
    """A portal particle (generic_k, tinted purple as the game colours it)."""
    return tile(f"particle/generic_{k}", (190, 110, 230))


def glitter(k: int, w: float, x: float, y: float, z: int = 7) -> str:
    return (f'<img class="abs px" src="{tile(f"particle/glitter_{k}")}" style="left:{x}px; top:{y}px; width:{w}px; z-index:{z};'
            f' filter:drop-shadow(0 0 4px #FFF6D0);" />')


def motes(spots: list[tuple[float, float, int, float]], z: int = 7) -> str:
    return "".join(f'<img class="abs px" src="{portal_mote(k)}" style="left:{x}px; top:{y}px; width:{w}px; z-index:{z}; opacity:.9;" />'
                   for x, y, k, w in spots)


def font_css() -> str:
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return "<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }</style>"


def corner_title(word: str, sub: str, left: float | None, top: float, right: float | None = None, size: int = 84,
                 cipher_sub: bool = False) -> str:
    """TUNIC's corner title: a small THE, the name in a condensed serif, a plain or cipher line under it."""
    side = f"left:{left}px;" if left is not None else f"right:{right}px; text-align:right;"
    under = (gk.cipher([sub], DEEP) if cipher_sub else
             f'<div style="font:700 21px Liberation Serif; letter-spacing:5px; color:{T.head};">{sub}</div>')
    return (f'<div class="abs" style="{side} top:{top}px; z-index:12;">'
            f'<div style="font-family:Oranienbaum,serif; font-size:30px; letter-spacing:4px; color:{T.ink}; line-height:1;">THE</div>'
            f'<div style="font-family:Oranienbaum,serif; font-size:{size}px; line-height:.92; color:{T.ink}; letter-spacing:2px;'
            f' -webkit-text-stroke:1.5px #FAF8F2; paint-order:stroke fill; text-shadow:0 3px 0 rgba(154,98,180,.45);">{word}</div>'
            f'<div style="margin-top:6px; display:inline-block;">{under}</div></div>')


# ---------- left page: the cairn ----------

HERO_W = 600
# callouts in the hero render's own pixels (1800 wide): number, x, y
CALLOUTS = [(1, 930, 800), (2, 700, 690), (3, 965, 515), (4, 1010, 330), (5, 1085, 560), (6, 905, 78), (7, 1250, 470),
            (8, 360, 610), (9, 300, 300)]


def hero(left: float, top: float) -> str:
    """The finished cairn on its patch of ground, numbered as the key reads, shimmering."""
    uri, (w, h) = gk.render("en_hero")
    k = HERO_W / w
    H = h * k
    nums = "".join(f'<div class="abs" style="left:{x * k - 13:.0f}px; top:{y * k - 13:.0f}px; z-index:9;">{circled(n)}</div>'
                   for n, x, y in CALLOUTS)
    sparkle = (glitter(7, 18, 870 * k, 0, 8) + glitter(5, 12, 835 * k, 46 * k, 8) + glitter(3, 10, 905 * k, -38, 8)
               + motes([(760 * k, 300 * k, 2, 12), (1060 * k, 420 * k, 5, 10), (690 * k, 520 * k, 0, 9), (980 * k, 180 * k, 4, 11),
                        (820 * k, 610 * k, 6, 9), (1130 * k, 640 * k, 3, 10)], 8))
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{HERO_W}px; height:{H:.0f}px;">'
            f'<img class="abs" src="{uri}" style="left:0; top:0; width:{HERO_W}px; z-index:5;" />{sparkle}{nums}</div>')


def key_card(left: float, top: float, w: float, h: float) -> str:
    """The numbered key, as TUNIC's Cathedral page reads its map."""
    lines = [
        "[FOOTING] OF END STONE SUNK INTO THE GROUND",
        "[PURPUR] TRUNKS STEP SIDEWAYS AS THEY CLIMB",
        "UPSIDE DOWN [STAIRS] AT EVERY STEP",
        "[END ROD] FLOWERS ON SHORT ARMS",
        "A PANE OF [GLASS] MAY HANG UNDER AN ARM",
        "THE TALLEST ROD LIES ON ITS SIDE",
        "[OFFERINGS] OF THE LOCAL FLOWERS",
        "A PURPUR [PLINTH] STANDS APART",
        "[ENDERMEN] STAND IN A RING AND STARE",
    ]
    body = "".join(f'<div style="display:flex; align-items:center; gap:10px; height:37px;">{circled(i + 1, 24)}'
                   f'{gk.cipher([ln], DEEP)}</div>' for i, ln in enumerate(lines))
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{w}px; height:{h}px; z-index:6;">'
            f'<div style="border-top:2.4px solid {T.ink}; border-bottom:2.4px solid {T.ink}; padding:8px 0;">{body}</div></div>')


def sites_card(left: float, top: float, w: float, h: float) -> str:
    """Where cairns are: few and far apart (the grid's real spacing, at most one per 384 x 384 and 128 apart, is drawn,
    not printed: "Leave things missing"), on dry flat ground; a finished one shimmers far off."""
    cell = 26
    grid = "".join(f'<div class="abs" style="left:{i * cell}px; top:{j * cell}px; width:{cell}px; height:{cell}px; border:1.4px solid rgba(33,27,43,.35);"></div>'
                   for i in range(3) for j in range(3))
    dots = "".join(f'<div class="abs" style="left:{x}px; top:{y}px; width:9px; height:9px; border-radius:50%; background:{T.accent}; border:1.6px solid {T.ink};"></div>'
                   for x, y in ((8, 10), (40, 14), (62, 6), (12, 36), (36, 60), (64, 44)))
    return gk.card(left, top, w, h, "WHERE THEY STAND", px(tile("block/purpur_block"), 20), alt=True, body=f'''
      <div class="abs" style="left:18px; top:54px; width:{3 * cell}px; height:{3 * cell}px;">{grid}{dots}</div>
      <div class="abs" style="left:112px; top:48px;">{gk.cipher(["FEW AND", "FAR APART"], EARTH)}</div>
      <div class="abs" style="left:112px; top:108px;">{row(px(tile("block/grass_block_top", (0x79, 0xC0, 0x5A)), 20, "border:1.4px solid " + T.ink + ";"), kw("DRY, FLAT"))}</div>
      <div class="abs" style="left:16px; top:146px;">{row(px(tile("item/clock_32"), 24), glitter_inline(), num("≤96", 18), gap=6)}</div>
      <div class="abs" style="left:16px; top:{h - 44}px;">{gk.cipher(["[SHIMMERS] WHEN DONE"], EARTH)}</div>''')


def glitter_inline() -> str:
    return px(tile("particle/glitter_6"), 18, "filter:drop-shadow(0 0 3px #E8D8FF);")


def forms_strip(left: float, top: float, w: float) -> str:
    """The seven forms, unevenly known: rendered and named, pencil-traced with a quoted nickname, or a faint trace and "?"."""
    cw = (w - 20) / 7
    out = []
    for i, (key, name, known) in enumerate(FORMS):
        uri, (iw, ih) = gk.render(f"en_form_{key}") if known == "seen" else gk.sketch(f"en_form_{key}", faint=known == "faint", seed=i)
        x = 10 + i * cw
        scale = (cw + 12) / 458
        iw_ = iw * scale
        label = kw(name, 13) if name else num("?", 22, "#9A8EA8")
        if known == "glimpsed":
            label = kw(name, 13, "#6A6474")
        out.append(f'<img class="abs" src="{uri}" style="left:{x + (cw - iw_) / 2:.0f}px; top:{222 - ih * scale:.0f}px; width:{iw_:.0f}px; z-index:5;" />'
                   f'<div class="abs" style="left:{x}px; top:228px; width:{cw}px; text-align:center;">{label}</div>')
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{w}px; height:280px;">'
            f'<div class="abs" style="left:0; top:-8px; background:{T.head}; border:2.6px solid {T.border}; border-radius:8px; padding:6px 14px; z-index:8;">'
            f'{gk.head("SEVEN FORMS")}</div>{"".join(out)}</div>')


# ---------- right page: the endermen ----------

def trade_card(left: float, top: float, w: float, h: float) -> str:
    """The trade at the pad in four steps: lay anything, go away, one comes and stares then takes it, an answer comes back."""
    fw = (w - 52) / 2
    fh = 186
    frames = [("en_pad_item", row(circled(1, 22), mid_click(), face(steve(), 20), gk.arrow(T.ink, 30), num("≥16", 16), gap=5)),
              ("en_pad_stare", row(circled(2, 22), face(ender_face(), 20), px(tile("item/clock_32"), 20), num("2-4s", 16), gap=5)),
              ("en_pad_gone", row(circled(3, 22), px(tile("item/clock_32"), 20), num("4-10s", 16), gap=5)),
              ("en_pad_answer", row(circled(4, 22), num("?", 22, T.accent), gap=5))]
    out = []
    for i, (name, under) in enumerate(frames):
        uri, _ = gk.render(name)
        x = 16 + (i % 2) * (fw + 20)
        y = 48 + (i // 2) * (fh + 22)
        out.append(f'<img class="abs" src="{uri}" style="left:{x + 4}px; top:{y - 4}px; width:{fw - 26}px; z-index:5;" />'
                   f'<div class="abs" style="left:{x}px; top:{y + 132}px;">{under}</div>')
        if i % 2 == 0:
            out.append(f'<div class="abs" style="left:{x + fw - 18}px; top:{y + 70}px; z-index:6;">{gk.arrow(T.accent, 30)}</div>')
    gx, gy = 16 + fw / 2 - 110 + fw * 0 + 0, 48 + fh + 22
    gone = motes([(16 + fw * .40, gy + 34, 1, 13), (16 + fw * .55, gy + 20, 4, 11), (16 + fw * .66, gy + 44, 6, 12),
                  (16 + fw * .48, gy + 54, 3, 10), (16 + fw * .30, gy + 26, 2, 9), (16 + fw * .58, gy + 68, 5, 10)])
    return gk.card(left, top, w, h, "THE TRADE", px(tile("block/purpur_block"), 20), body="".join(out) + gone + f'''
      <div class="abs" style="left:16px; top:{h - 38}px;">{gk.cipher(["LAY [ANYTHING] DOWN AND WALK AWAY"], DEEP)}</div>''')


def answers_card(left: float, top: float, w: float, h: float) -> str:
    """What comes back (gameplay/enderman_trade): a few good, a disc, a few weird, and the rest left to find out."""
    def icons(names):
        return "".join(px(tile("block/" + n) if n in ("dirt", "poppy") else gk.item(n), 26) for n in names)
    unknown = (f'<span style="display:inline-flex; width:26px; height:26px; border:2px dashed {T.border}; border-radius:4px;'
               f' align-items:center; justify-content:center; font:900 17px Liberation Sans; color:{T.border};">?</span>')
    return gk.card(left, top, w, h, "ANSWERS", num("?", 20, "#fff"), alt=True, body=f'''
      <div class="abs" style="left:14px; top:54px;">{row(icons(["ender_pearl", "emerald", "golden_apple"]), unknown, unknown, gap=6)}</div>
      <div class="abs" style="left:14px; top:100px;">{row(px(gk.item("music_disc_pigstep"), 26), unknown, gap=6)}</div>
      <div class="abs" style="left:150px; top:100px;">{row(num("+", 18), px(ta("relic_map_shred_4"), 26), page_tab("relic_vaults"), gap=6)}</div>
      <div class="abs" style="left:14px; top:146px;">{row(icons(["dirt", "poisonous_potato"]), unknown, unknown, unknown, gap=6)}</div>
      <div class="abs" style="left:14px; top:212px;">{gk.cipher(["SOMETIMES GOOD", "SOMETIMES WEIRD"], EARTH)}</div>''')


def grows_card(left: float, top: float, w: float, h: float) -> str:
    """One cairn going up: the stub of offerings, the footing, then half up and finished as glimpsed (pencil traces); the
    site's cap of endermen rises as it grows; then the offering a few cairns leave, once."""
    cw = (w - 150) / 4
    labels = [("0", "2"), ("", "2"), ("", "4"), ("~32", "8")]
    out = []
    for i in range(4):
        uri, (iw, ih) = gk.render(f"en_grow_{i}") if i < 2 else gk.sketch(f"en_grow_{i}", seed=10 + i, weight=2.2)
        x = 14 + i * cw
        sc = (cw + 14) / iw
        out.append(f'<img class="abs" src="{uri}" style="left:{x - 9}px; top:{184 - ih * sc:.0f}px; width:{cw + 14:.0f}px; z-index:5;" />')
        nights, cap = labels[i]
        night = px(tile("item/clock_32"), 20)
        top_line = (row(night, num(nights, 16)) if i in (0, 3) else row(night, num("1-2", 16), px(tile("block/end_stone_bricks"), 16), gap=4) if i == 1 else "")
        out.append(f'<div class="abs" style="left:{x}px; top:186px; width:{cw}px; display:flex; flex-direction:column; align-items:center; gap:3px;">'
                   f'{top_line}{row(face(ender_face(), 18), num("≤" + cap, 15, T.head2), gap=5)}</div>')
        if i < 3:
            out.append(f'<div class="abs" style="left:{x + cw - 20}px; top:112px; z-index:6;">{gk.arrow("#A99BB8", 28)}</div>')
    gift = (f'<div class="abs" style="left:{w - 132}px; top:52px; width:118px; height:{h - 64}px; border-left:2px dashed {T.border};'
            f' display:flex; flex-direction:column; align-items:center; gap:8px; padding-top:18px;">'
            f'<div style="position:relative; width:54px; height:54px;">{px(ta("totem_of_the_beginning"), 54, "filter:grayscale(1) brightness(.25);")}'
            f'<span style="position:absolute; left:0; right:0; top:6px; text-align:center; font:900 30px Liberation Serif; color:#F3F0E6;">?</span>'
            f'<span style="position:absolute; left:52px; top:34px;">{page_tab("beginning")}</span></div>'
            f'{row(num("3/10", 17), gap=2)}{row(num("×1", 17), page_tab("totems"), gap=6)}</div>')
    return gk.card(left, top, w, h, "A CAIRN GROWS", px(tile("block/end_stone_bricks"), 20), body="".join(out) + gift + f'''
      <div class="abs" style="left:14px; top:{h - 36}px;">{gk.cipher(["THE MORE IT STANDS, THE MORE COME TO BUILD"], DEEP)}</div>''')


def mend_card(left: float, top: float, w: float, h: float) -> str:
    """Mending: a dug hole near a cairn filled with the block that was taken; farmland jumped back to dirt; builds kept."""
    mend, _ = gk.render("en_mend")
    tr, _ = gk.render("en_trample")
    grass = tile("block/grass_block_side")
    return gk.card(left, top, w, h, "MENDING", px(tile("block/grass_block_side"), 20), body=f'''
      <img class="abs" src="{mend}" style="left:16px; top:46px; width:150px; z-index:5;" />
      <img class="abs" src="{tr}" style="left:{w - 172}px; top:46px; width:146px; z-index:5;" />
      <div class="abs" style="left:16px; top:192px;">{row(px(grass, 20), num("≤48", 16), kw("FROM A CAIRN"), gap=5)}</div>
      <div class="abs" style="left:16px; top:216px;">{row(num("≤12", 16), kw("DEEP"), gap=5)}</div>
      <div class="abs" style="left:{w - 176}px; top:192px;">{row(px(tile("block/farmland"), 20), gk.arrow(T.accent, 28), px(tile("block/dirt"), 20), gap=4)}</div>
      <div class="abs" style="left:{w - 176}px; top:216px;">{row(px(tile("block/oak_planks"), 18), px(tile("block/glass"), 18), px(tile("block/bricks"), 18), num("✓", 16, T.head), gap=3)}</div>
      <div class="abs" style="left:14px; top:{h - 72}px;">{gk.cipher(["DIG NEAR A CAIRN, AND BY NIGHT", "THE SAME [GRASS] COMES BACK"], DEEP)}</div>''')


def vigil_card(left: float, top: float, w: float, h: float) -> str:
    """The vigil: idle endermen take your gaze badly, busy ones ignore it; breaking a cairn block or hitting one angers all
    within 24; the ring is the overworld's pearl source."""
    angry, _ = gk.render("en_angry")
    busy, _ = gk.render("en_busy")
    eye = (f'<svg width="30" height="20" viewBox="0 0 30 20"><path d="M1,10 Q15,-4 29,10 Q15,24 1,10 Z" fill="#fff" stroke="{T.ink}" stroke-width="2.2"/>'
           f'<circle cx="15" cy="10" r="4.5" fill="{T.ink}"/></svg>')
    slash = (f'<span style="position:relative; display:inline-block; width:30px; height:20px;">{eye}'
             f'<svg style="position:absolute; left:0; top:0;" width="30" height="20"><line x1="3" y1="19" x2="27" y2="1" stroke="#C4344C" stroke-width="3"/></svg></span>')
    return gk.card(left, top, w, h, "THE VIGIL", px(gk.item("ender_pearl"), 22), alt=True, body=f'''
      <img class="abs" src="{angry}" style="left:30px; top:50px; height:128px; z-index:5;" />
      <img class="abs" src="{busy}" style="left:132px; top:50px; height:128px; z-index:5;" />
      <div class="abs" style="left:14px; top:186px;">{row(eye, gk.arrow("#C4344C", 26), gap=2)}</div>
      <div class="abs" style="left:132px; top:186px;">{row(slash, gap=2)}</div>
      <div class="abs" style="left:222px; top:56px; display:flex; flex-direction:column; gap:10px;">
        {row(px(tile("block/purpur_block"), 20), kw("✕"), face(ender_face(), 18), num("≤24", 16), gap=5)}
        {row(face(ender_face(), 18), num("≤8", 17), gap=6)}
        {row(px(gk.item("ender_pearl"), 22), num("~4/min", 16), gap=5)}
        {row(kw("VANILLA", 12), px(gk.item("ender_pearl"), 18), num("0-1", 15, T.head), gap=5)}
        {row(px(ta("totem_of_the_end"), 24), face(ender_face(), 18), num("✓", 16, T.head), page_tab("totems"), gap=4)}</div>
      <div class="abs" style="left:14px; top:{h - 72}px;">{gk.cipher(["A BUSY ONE IGNORES YOUR [GAZE]", "BREAK THEIR WORK AND ALL TURN"], EARTH)}</div>''')


def build_html() -> str:
    left = f"""
    {corner_title("CAIRNS", "OF THE ENDERMEN", 44, 36)}
    {hero(272, 40)}
    {key_card(44, 486, 520, 360)}
    {sites_card(590, 500, 288, 230)}
    {forms_strip(40, 872, 838)}
    <img class="abs" src="{gk.sketch("en_form_chorus", seed=9, weight=2.6, line="#3A3240")[0]}" style="left:640px; top:744px; height:112px; z-index:4; transform:scaleY(-1);" />
    <div class="abs" style="left:726px; top:770px; z-index:5; display:flex; align-items:center; gap:8px;">
      <span style="font:400 34px/1 Georgia, serif; color:{T.ink};">?</span>{page_tab("beginning")}</div>
    <img class="abs" src="{gk.render("fr_dark_gate_end")[0]}" style="left:92px; top:372px; width:58px; z-index:4; filter:brightness(.5) saturate(.5); opacity:.8;" />
    """
    right = f"""
    {corner_title("ENDERMEN", "CARETAKERS OF THE LAND", None, 36, right=44, size=66, cipher_sub=True)}
    {trade_card(40, 40, 460, 474)}
    {answers_card(518, 196, 360, 278)}
    {grows_card(40, 530, 838, 280)}
    {mend_card(40, 826, 410, 306)}
    {vigil_card(468, 826, 410, 306)}
    """
    html = gk.spread("Endermen and Cairns", T, book.pages("endermen"), left, right, NOTES)
    return html.replace("</head>", font_css() + "</head>", 1)


def render_endermen_poster(out_png: Path = REPO / "build/posters/endermen_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_endermen_poster()
