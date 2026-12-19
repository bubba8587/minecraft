#!/usr/bin/env python3
# dte:A3
"""Field guide spread: the front pages (specs/field-guide.md "Running order", "The Beginning"; pages from
book.pages("front")).

  p.2 Contents   a banner (a chapter's first page), the chapters and their pages from book.py's running order, as
                 TUNIC's p.2 lists them; an entry not built yet prints "???", and chapter VII prints "???" whole.
  p.3 old book   sepia paper, an engraved picture and IM Fell English, as TUNIC's p.3: the sanctuary from high up at an
                 angle, as the Beginning's first entry finds it, block for block from the mod's own layout
                 (poses_beginning.layout: the octagonal core with its drums and spire hanging below, the empty plinths, the
                 Heart Altar, bridges in floating pieces to three natural gate islands with only the north gate open, the
                 south dissolving into the void), drawn as line and hatching by poses_beginning.engraved_sanctuary, an
                 engraver's clouds below.
                 Cipher only, no lore, no page tab: the reader can't get there yet. Its partner half is the plan on the
                 Beginning's own page (link sanctuary_seen_first).
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageOps

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402

PAGES = book.pages("front")
LINKS = {"sanctuary_seen_first": "beginning"}
PROPOSED_LINKS: dict = {}
NOTES: list = []

FELL = HERE / "assets/fonts/IMFellEnglish-Regular.ttf"   # IM Fell English, SIL OFL 1.1, IMFellEnglish-OFL.txt beside it
ORAN = HERE / "assets/fonts/Oranienbaum-Regular.ttf"
SEPIA_INK = (58, 40, 26)

T = gk.Theme(
    ink="#2A2230", accent="#C0484E", deep=(70, 60, 110), head="#B03A44", head2="#6A6A92", border="#3A2A3A",
    card="#FBF6EA", paper="#EAF0F6",
    wash=("radial-gradient(ellipse 70% 30% at 20% 96%, rgba(255,255,255,.95), transparent 70%),"
          " radial-gradient(ellipse 60% 26% at 86% 90%, rgba(255,255,255,.9), transparent 70%),"
          " radial-gradient(ellipse 80% 40% at 50% 100%, rgba(170,198,226,.55), transparent 75%)"),
    trim="linear-gradient(to right,#B03A44,#D8A64A 50%,#B03A44)", corner="#A8B4C8")

# The contents, as TUNIC's p.2: a short board of things, a "MAPS" board of places, two loose lines; not every page is
# listed, and a line given as None prints only in cipher. (title or None, cipher word, subject whose first page it gives)
THINGS = [("Creepers & Drowned", "", "creepers_drowned"), ("The Sleeping Dead", "", "undead"), (None, "WEBS", "spiders_slimes"),
          ("Helpers", "", "amethyst"), (None, "FIRE", "soulfire"), ("Totems & Artifacts", "", "totems"),
          ("Infused Gems", "", "gems"), ("Beacons & Mining", "", "beacons_mining")]
PLACES = [("The Wide World", "", "wander"), ("Graveyards", "", "graveyards"), ("Relic Vaults", "", "relic_vaults"),
          ("Ancient Fabricator", "", "fabricators"), ("The Nether", "", "boss_piglin"), (None, "START", "beginning")]
LOOSE = [("Hidden Secrets", "", "secrets"), ("Memo Pages", "", "memo")]
HIDDEN = {"beginning"}   # listed in cipher with "??" for its page: the reader can't get there yet


def fonts_css() -> str:
    fell = base64.b64encode(FELL.read_bytes()).decode("ascii")
    oran = base64.b64encode(ORAN.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'IMFell'; src:url(data:font/ttf;base64," + fell + ") format('truetype'); }"
            "@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + oran + ") format('truetype'); }</style>")


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def engrave(render: Path, width: int = 900, spacing: int = 5) -> Image.Image:
    """A render as an engraving: the outline from its own edges, then 45-degree hatching for the mid tones and a
    cross-hatch for the darks, in sepia ink on nothing (the page's paper shows through)."""
    src = Image.open(render).convert("RGBA")
    src = src.crop(src.getbbox())
    src = src.resize((width, round(src.height * width / src.width)), Image.LANCZOS)
    alpha = src.getchannel("A").point(lambda v: 255 if v > 100 else 0)
    lum = ImageOps.grayscale(src.convert("RGB"))
    lum = ImageOps.autocontrast(lum, cutoff=2)
    edges = lum.filter(ImageFilter.FIND_EDGES).point(lambda v: 255 if v > 38 else 0)
    rim = alpha.filter(ImageFilter.FIND_EDGES).filter(ImageFilter.MaxFilter(3))
    w, h = src.size
    ink = Image.new("L", (w, h), 0)
    lp, ip, ap = lum.load(), ink.load(), alpha.load()
    for y in range(h):
        for x in range(w):
            if not ap[x, y]:
                continue
            v = lp[x, y]
            a = (x + y) % spacing == 0
            b = (x - y) % spacing == 0
            c = (x + y) % 3 == 0
            if (v < 200 and a) or (v < 120 and b) or (v < 60 and c):
                ip[x, y] = 255
    ink = ImageChops.lighter(ink, ImageChops.multiply(edges, alpha))
    ink = ImageChops.lighter(ink, rim)
    out = Image.new("RGBA", (w, h), (*SEPIA_INK, 0))
    out.putalpha(ink.filter(ImageFilter.GaussianBlur(0.5)))
    return out


def contents() -> str:
    """Two boards on a parchment card, as TUNIC's p.2: things on the left, places under a MAPS ribbon on the right."""
    entries = {e.subject: e for e in book.RUNNING}
    ink = (42, 34, 48)

    def line(item, rule: str = "#B8AEA0") -> str:
        title, word, subject = item
        e = entries[subject]
        built = e.status == "built"
        page = "??" if subject in HIDDEN else (str(e.pages[0]) if built else "???")
        name = (f'<span style="display:flex; align-items:center; height:26px;">{gk._sga_img_tag(word, ink, scale=3, opacity=0.9)}</span>'
                if title is None else f"<span>{title if built else '???'}</span>")
        goto = "" if subject in HIDDEN or not built else f' data-goto="{e.pages[0]}"'
        return (f'<div{goto} style="display:flex; justify-content:space-between; align-items:flex-end; border-bottom:2px solid {rule};'
                f' padding:6px 2px 2px; font:700 24px Liberation Sans; color:{T.ink};">{name}<span>{page}</span></div>')

    things = "".join(line(i) for i in THINGS)
    places = "".join(line(i, "#A89A78") for i in PLACES)
    loose = "".join(f'<div data-goto="{entries[s].pages[0]}" style="display:flex; justify-content:space-between; padding:3px 6px; font:700 24px Liberation Sans;'
                    f' color:{T.ink};"><span>{t}</span><span>{entries[s].pages[0]}</span></div>' for t, _, s in LOOSE)
    maps = (f'<svg width="330" height="62" viewBox="0 0 330 62"><polygon points="286,14 328,14 314,31 328,48 286,48" fill="{T.border}"'
            f' stroke="#221830" stroke-width="2.6" stroke-linejoin="round"/><rect x="4" y="4" width="296" height="46" rx="6" fill="{T.accent}"'
            f' stroke="#221830" stroke-width="2.8"/><text x="152" y="38" text-anchor="middle" font-family="Bitstream Charter, Liberation Serif, Georgia, serif"'
            f' font-size="28" font-weight="900" letter-spacing="3" fill="#FFFFFF" stroke="#221830" stroke-width="4" paint-order="stroke">MAPS</text></svg>')
    return f"""
    <div class="abs" style="left:58px; top:170px; width:802px; height:540px; background:#FBF6EA; border:3px solid {T.border};
      border-radius:6px; box-shadow:6px 8px 0 rgba(60,40,60,.18); z-index:5;">
      <div class="abs" style="left:10px; top:10px; right:10px; bottom:10px; border:1.6px solid #C9B88E; border-radius:3px;"></div>
      <div class="abs" style="left:44px; top:96px; width:330px;">{things}</div>
      <div class="abs" style="left:420px; top:46px; width:340px;">{maps}</div>
      <div class="abs" style="left:430px; top:112px; width:300px; padding:10px 16px 14px; background:#EFE4C6; border:2.5px solid {T.border};
        box-shadow:inset 0 0 0 4px #EFE4C6, inset 0 0 0 5.5px #9A8A68;">{places}</div>
      <div class="abs" style="left:430px; top:{112 + 34 + 36 * len(PLACES) + 22}px; width:330px;">{loose}</div>
    </div>"""


def clouds() -> str:
    """Soft clouds along the bottom of the contents page, as TUNIC's p.2."""
    blobs = [(-20, 700, 240, 110), (690, 690, 260, 120), (40, 880, 260, 100), (250, 920, 300, 110), (520, 890, 280, 110),
             (-30, 1000, 360, 140), (330, 1030, 380, 140), (680, 1000, 300, 140), (120, 1090, 420, 120), (560, 1090, 400, 120)]
    out = []
    for x, y, w, h in blobs:
        out.append(f'<div class="abs" style="left:{x}px; top:{y}px; width:{w}px; height:{h}px; border-radius:50%; z-index:2;'
                   f' background:radial-gradient(ellipse at 50% 40%, #FFFFFF 55%, #DCE8F4 80%, rgba(190,210,232,0) 100%);'
                   f' border-top:3px solid rgba(120,150,190,.55);"></div>')
    return "".join(out)


def engraved_clouds(ink: str) -> str:
    """The cloud layer below the sanctuary (CLOUD_Y 44, twenty blocks under the plaza), engraved: outlines and hatching."""
    puffs = [(150, 800, 70), (240, 770, 90), (340, 795, 70), (560, 805, 60), (650, 775, 92), (760, 800, 68),
             (110, 850, 50), (430, 840, 64), (520, 850, 56), (810, 850, 50)]
    outer = "".join(f'<circle cx="{x}" cy="{y}" r="{r + 2.5}"/>' for x, y, r in puffs)
    inner = "".join(f'<circle cx="{x}" cy="{y}" r="{r}"/>' for x, y, r in puffs)
    lower = "".join(f'<circle cx="{x}" cy="{y + r * 0.45:.0f}" r="{r * 0.8:.0f}"/>' for x, y, r in puffs)
    return (f'<svg class="abs" style="left:0; top:0;" width="918" height="1172" viewBox="0 0 918 1172">'
            f'<defs><pattern id="hatch" width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">'
            f'<line x1="0" y1="0" x2="0" y2="6" stroke="{ink}" stroke-width="1.3"/></pattern>'
            f'<clipPath id="cl"><rect x="66" y="660" width="786" height="250" rx="0"/></clipPath>'
            f'<clipPath id="in">{inner}</clipPath></defs>'
            f'<g clip-path="url(#cl)"><g fill="{ink}">{outer}</g><g fill="#E8DCC0">{inner}</g>'
            f'<g fill="url(#hatch)" clip-path="url(#in)" opacity=".7">{lower}</g></g></svg>')


RING_COUNT = "TWELVE"   # the plinths in the ring, spelled for the cipher (poses_beginning.PLINTHS has one per statue)
DOOR_COUNT = "THREE"    # the sanctuary's gates (BeginningSanctuaryBuilder.GATES; the south side is a broken stub)


def old_book() -> str:
    """p.3: sepia paper, an engraved frame, the sanctuary from high up at an angle, three cipher lines."""
    svg = (gk.RENDERS / "bg_sanctuary_engraved.svg").read_text(encoding="utf-8")
    ew = float(svg.split('width="', 1)[1].split('"', 1)[0])
    eh = float(svg.split('height="', 1)[1].split('"', 1)[0])
    ink = f"rgb{SEPIA_INK}"
    lines = gk.cipher([f"{RING_COUNT} STAND IN A [ring]", "ONE STANDS IN THE MIDDLE", f"{DOOR_COUNT} [doors], ONE OPEN"], SEPIA_INK)
    lines = lines.replace('class="kw"', 'class="kw fell"')
    top = max(140, 660 - eh)
    return f"""
    <style>.fell {{ font-family:'IMFell',serif !important; font-size:30px !important; font-weight:400 !important; letter-spacing:0 !important; }}</style>
    <div class="abs" style="left:0; top:0; width:918px; height:1172px; z-index:25;
      background:radial-gradient(ellipse 90% 80% at 50% 45%, #EDE2C8 40%, #D9C6A0 85%, #B89C70 100%);">
      <div class="abs" style="left:0; top:0; width:918px; height:1172px; opacity:.35;
        background:repeating-linear-gradient(0deg, rgba(120,90,50,.06) 0 2px, transparent 2px 5px);"></div>
      <div class="abs" style="left:52px; top:56px; width:814px; height:1060px; border:3px solid {ink}; outline:1.5px solid {ink};
        outline-offset:8px;"></div>
      {engraved_clouds(ink)}
      <div class="abs" style="left:{459 - ew / 2:.0f}px; top:{top:.0f}px; width:{ew:.0f}px; height:{eh:.0f}px; mix-blend-mode:multiply;">{svg}</div>
      <div class="abs" style="left:150px; top:{930}px; width:640px; display:flex; flex-direction:column; align-items:center;">{lines}</div>
      <div class="abs" style="left:300px; top:1074px; width:318px; border-top:2px solid {ink};"></div>
    </div>"""


def build_html() -> str:
    left = f"""
    {fonts_css()}
    {clouds()}
    {gk.ribbon("CONTENTS", T, left=154, top=42)}
    {contents()}
    """
    right = old_book()
    return gk.spread("Contents", T, PAGES, left, right, NOTES)


def render_front_poster(out_png: Path = REPO / "build/posters/front_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_front_poster()
