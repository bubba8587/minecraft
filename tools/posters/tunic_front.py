#!/usr/bin/env python3
# dte:A3
"""Field guide spread: the front pages (specs/field-guide.md "Running order", "The Beginning"; pages from
book.pages("front")).

  p.2 Contents   a banner (a chapter's first page), the chapters and their pages from book.py's running order, as
                 TUNIC's p.2 lists them; an entry not built yet prints "???", and chapter VII prints "???" whole.
  p.3 old book   sepia paper, an engraved picture and IM Fell English, as TUNIC's p.3: the sanctuary from above, as
                 the Beginning's first entry finds it (BeginningSanctuaryBuilder: the plaza, 11 empty plinths at their
                 real spots, the Heart Altar, four bridges to four gates, only the north one open, clouds below).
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

# A subject's line in the contents
TITLES = {
    "wander": "Wander", "camps": "Camps & Trader Posts", "creepers_drowned": "Creepers | Drowned",
    "undead": "The Sleeping Dead", "graveyards": "Graveyards & Crypts", "relic_vaults": "Relic Vaults",
    "spiders_slimes": "Spiders | Slime Geodes", "endermen": "Endermen & Cairns", "fabricators": "Ancient Fabricators",
    "amethyst": "Amethyst Golem", "stoker": "Stoker Golem", "scuttler": "Scuttler Golem", "tether": "Tether Golem",
    "boss_piglin": "Boss Piglin", "wither_captain": "Wither Captain", "soulfire": "Soulfire", "lava_fishing": "Lava Fishing",
    "totems": "Totems & Artifacts", "gems": "Infused Gems", "beacons_mining": "Beacons | Mining",
    "secrets": "Hidden Secrets", "checklists": "Seen It All", "memo": "Memo Pages",
}
HIDDEN_CHAPTER = "VII. The Beginning"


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
    """The chapters and their pages, two columns on a parchment card."""
    chapters: dict[str, list[book.Entry]] = {}
    for e in book.RUNNING:
        if e.subject == "front":
            continue
        chapters.setdefault(e.chapter, []).append(e)

    def line(name: str, page: str, dim: bool = False) -> str:
        col = "#8A8090" if dim else T.ink
        return (f'<div style="display:flex; justify-content:space-between; border-bottom:2px solid #B8AEA0; padding:5px 2px 2px;'
                f' font:700 24px Liberation Sans; color:{col};"><span>{name}</span><span>{page}</span></div>')

    def block(chapter: str, entries: list[book.Entry]) -> str:
        if chapter == HIDDEN_CHAPTER:
            return f'<div style="margin-bottom:18px;"><div class="chap">???</div>{line("???", "??", True)}</div>'
        rows = []
        for e in entries:
            built = e.status == "built"
            rows.append(line(TITLES.get(e.subject, e.left) if built else "???", str(e.pages[0]) if built else "???", not built))
        title = chapter.split(". ", 1)[-1] if chapter != "Back" else "At the Back"
        num = chapter.split(". ", 1)[0] + "." if ". " in chapter else ""
        return f'<div style="margin-bottom:18px;"><div class="chap">{num} {title}</div>{"".join(rows)}</div>'

    items = list(chapters.items())
    split = 4
    col1 = "".join(block(c, es) for c, es in items[:split])
    col2 = "".join(block(c, es) for c, es in items[split:])
    return f"""
    <style>.chap {{ font-family:'Oranienbaum',serif; font-size:30px; color:{T.head}; margin:0 0 4px; letter-spacing:1px; }}</style>
    <div class="abs" style="left:58px; top:150px; width:802px; height:860px; background:#FBF6EA; border:3px solid {T.border};
      border-radius:6px; box-shadow:6px 8px 0 rgba(60,40,60,.18); z-index:5;">
      <div class="abs" style="left:10px; top:10px; right:10px; bottom:10px; border:1.6px solid #C9B88E; border-radius:3px;"></div>
      <div class="abs" style="left:40px; top:34px; width:345px;">{col1}</div>
      <div class="abs" style="left:420px; top:34px; width:345px;">{col2}</div>
    </div>"""


def clouds() -> str:
    """Soft clouds along the bottom of the contents page, as TUNIC's p.2."""
    blobs = [(40, 1010, 220, 90), (200, 1040, 260, 100), (430, 1020, 240, 96), (640, 1040, 260, 110), (-30, 1080, 360, 120),
             (330, 1090, 380, 120), (700, 1090, 300, 110)]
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


def old_book() -> str:
    """p.3: sepia paper, an engraved frame, the sanctuary from above, three cipher lines."""
    eng = engrave(gk.RENDERS / "bg_sanctuary_bird.png", width=760)
    ew, eh = eng.size
    ink = f"rgb{SEPIA_INK}"
    lines = gk.cipher(["ELEVEN STAND IN A [ring]", "ONE STANDS IN THE MIDDLE", "FOUR [doors], ONE OPEN"], SEPIA_INK)
    lines = lines.replace('class="kw"', 'class="kw fell"')
    return f"""
    <style>.fell {{ font-family:'IMFell',serif !important; font-size:30px !important; font-weight:400 !important; letter-spacing:0 !important; }}</style>
    <div class="abs" style="left:0; top:0; width:918px; height:1172px; z-index:25;
      background:radial-gradient(ellipse 90% 80% at 50% 45%, #EDE2C8 40%, #D9C6A0 85%, #B89C70 100%);">
      <div class="abs" style="left:0; top:0; width:918px; height:1172px; opacity:.35;
        background:repeating-linear-gradient(0deg, rgba(120,90,50,.06) 0 2px, transparent 2px 5px);"></div>
      <div class="abs" style="left:52px; top:56px; width:814px; height:1060px; border:3px solid {ink}; outline:1.5px solid {ink};
        outline-offset:8px;"></div>
      {engraved_clouds(ink)}
      <div class="abs" style="left:{459 - ew / 2:.0f}px; top:120px; width:{ew}px; height:{eh}px;">
        <img class="abs" src="{_uri(eng)}" style="left:0; top:0; width:{ew}px;" />
      </div>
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
