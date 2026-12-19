#!/usr/bin/env python3
# dte:A3
"""Field guide page: the weathered gates (specs/field-guide.md "After Finality", "The Beginning"; pages from
book.pages("gates"): the left page only, a scroll label on its picture; the right page is missing on purpose, the page
a fourth gate would have).

True to specs/totems-artifacts/the-beginning.md "Weathered Ruined Gates" (WeatheredGatePiece, WeatheredGateShares,
ChiselTuning.GATE_GLOW_FAR / GATE_GLOW_NEAR):
  left (unlocks on Half the Story, the first weathered gate found): the gate as WeatheredGatePiece builds it (a
       half-crumbled 5-wide frame on its stepped dais and paved apron, its runes on the front face only); its front as a
       diagram, the 9 stones it keeps carved, the worn blank ones under them, the fallen ones dashed, beside a second
       frame of dashed slots with a "?" where the first has nothing (the other half is on another gate: never said), a
       tab to the Beginning's gate strip; the runes dark far off and glowing near (24 and 8 blocks); dry land, never
       water, with a tab back to Wander where one is seen far off in fog. One note.
Kept out: how rare they are, the checkerboard, how far apart the halves stand, the pattern itself (it is per world).
Halves of links (LINKS): the gate whole here, fogged on Wander (weathered_gates); its runes the Overworld gate's pattern,
a tab beside the Beginning's Overworld edge sign (overworld_pattern).
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image, ImageChops

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE / "model3d"))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
import vanilla_jar  # noqa: E402
from guidebook import Note  # noqa: E402
from guidekit import REPO  # noqa: E402
from poses_beginning import KEYSTONES, PATTERN, RUNE_SLOTS  # noqa: E402
from poses_fragments import WEATHERED_KEEP, WEATHERED_KEYSTONES, WEATHERED_WORN  # noqa: E402
from poses_treasures import rune_face  # noqa: E402
from tunic_creepers_drowned import crossed  # noqa: E402

PAGES = book.pages("gates")
LINKS = {"weathered_gates": "wander", "overworld_pattern": "beginning"}
PROPOSED_LINKS: dict = {}
NOTES = [
    Note("and the rest...?", 560, 700,
         'specs/totems-artifacts/the-beginning.md "Weathered Ruined Gates": each shows one half of the 14-rune Overworld '
         'pattern and a few stones of the other, so the nearest gate of each half together show it all',
         size=28, rotate=-6),
]
ORAN = HERE / "assets/fonts/Oranienbaum-Regular.ttf"

T = gk.Theme(
    ink="#26282A", accent="#5E7A4E", deep=(52, 70, 56), head="#55704A", head2="#6A6458", border="#2E3A30",
    card="#F7F6EE", paper="#ECEDE4",
    wash=("radial-gradient(ellipse 70% 40% at 40% 22%, rgba(196,222,236,.55), transparent 72%),"
          " radial-gradient(ellipse 60% 46% at 70% 80%, rgba(206,212,180,.42), transparent 72%)"),
    trim="linear-gradient(to right,#55704A,#A8A088 50%,#55704A)", corner="#A6AE9C")


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def tex(block: str, tint: tuple[int, int, int] | None = None) -> str:
    im = vanilla_jar.open_image(f"textures/block/{block}.png").convert("RGBA").crop((0, 0, 16, 16))
    if tint:
        im = ImageChops.multiply(im, Image.new("RGBA", im.size, (*tint, 255)))
    return _uri(im)


def page_tab(n, ink: str = T.ink) -> str:
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:#FFF8E6; color:{T.ink};">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def scroll(text: str) -> str:
    """A small ribbon label set on a picture, its tails folded behind."""
    tail = ('<svg class="abs" style="top:14px; {side}:-30px;" width="44" height="46" viewBox="0 0 44 46">'
            '<polygon points="{pts}" fill="#C8D2BC" stroke="#2E3A30" stroke-width="2.6" stroke-linejoin="round"/></svg>')
    return (f'<div style="position:relative; padding:10px 30px 12px; background:#F3F2E6; border:2.6px solid #2E3A30; border-radius:3px;'
            f' box-shadow:inset 0 0 0 4px #F3F2E6, inset 0 0 0 5.5px #7E9A70;">'
            + tail.format(side="left", pts="2,6 40,6 40,40 2,40 14,23") + tail.format(side="right", pts="42,6 4,6 4,40 42,40 30,23")
            + f'<span style="position:relative; font:400 34px Oranienbaum, Georgia, serif; color:#2E3A30; letter-spacing:1px;">{text}</span></div>')


def frame(cell: int, mine: bool) -> str:
    """The gate's front as the frame's 5 x 5 slots, top row first. mine: this gate's stones (carved, worn blank, fallen
    dashed); else the slots it lacks as dashed "?" boxes and the rest faint."""
    pattern = PATTERN["north"]
    out = []
    slots = {uv: i for i, uv in enumerate(RUNE_SLOTS)}
    for (u, v) in [(u, v) for v in range(5) for u in range(5)]:
        x, y = u * cell, (4 - v) * cell
        box = f"left:{x}px; top:{y}px; width:{cell - 2}px; height:{cell - 2}px;"
        dashed = (f'<div class="abs" style="{box} border:2px dashed {T.border}; opacity:{{o}}; box-sizing:border-box;'
                  f' display:flex; align-items:center; justify-content:center; font:900 {cell // 2}px Liberation Sans; color:{T.ink};">{{t}}</div>')
        if (u, v) in slots:
            i = slots[(u, v)]
            if not mine:
                out.append(dashed.format(o=".9", t="?") if i not in WEATHERED_KEEP else dashed.format(o=".25", t=""))
            elif i in WEATHERED_KEEP:
                out.append(f'<img class="abs px" src="{_uri(rune_face(WEATHERED_KEEP[i], pattern[i], "carved"))}" style="{box}" />')
            elif i in WEATHERED_WORN:
                out.append(f'<img class="abs px" src="{tex(WEATHERED_WORN[i])}" style="{box}" />')
            else:
                out.append(dashed.format(o=".55", t=""))
        elif (u, v) in KEYSTONES:
            if mine and WEATHERED_KEYSTONES[(u, v)]:
                out.append(f'<img class="abs px" src="{tex("chiseled_stone_bricks")}" style="{box}" />')
            else:
                out.append(dashed.format(o=".25" if not mine else ".55", t=""))
    return f'<div style="position:relative; width:{5 * cell}px; height:{5 * cell}px;">{"".join(out)}</div>'


def frame_crop(name: str) -> str:
    """The gate's frame cut out of its render (the same camera for both), so its runes read at a small size."""
    im = Image.open(gk.RENDERS / f"{name}.png").convert("RGBA")
    l, t, r, b = im.getbbox()
    w, h = r - l, b - t
    return _uri(im.crop((l + round(w * .22), t, l + round(w * .64), t + round(h * .58))))


def eye(size: int = 30) -> str:
    return (f'<svg width="{size}" height="{size * 0.6:.0f}" viewBox="0 0 40 24"><path d="M2,12 Q20,-4 38,12 Q20,28 2,12 Z" fill="#fff"'
            f' stroke="{T.ink}" stroke-width="2.6"/><circle cx="20" cy="12" r="5.5" fill="{T.ink}"/></svg>')


def left_page() -> str:
    hero, (hw, hh) = gk.render("fr_weathered_gate")
    far, near = (frame_crop(n) for n in ("fr_weathered_gate", "fr_weathered_gate_lit"))
    oran = base64.b64encode(ORAN.read_bytes()).decode("ascii")
    gw = 690
    gh = gw * hh / hw
    beginning = book.page("beginning")
    return f"""
    <style>@font-face {{ font-family:'Oranienbaum'; src:url(data:font/ttf;base64,{oran}) format('truetype'); }}</style>
    <div class="abs" style="left:56px; top:48px; width:806px; height:{min(560, gh + 70):.0f}px; z-index:2; border-radius:10px; border:3px solid {T.border};
      background:radial-gradient(ellipse 80% 70% at 50% 40%, #F4F7F2 30%, #D9E4DE 75%, #C7D4C2 100%);"></div>
    {gk.img(hero, 459 - gw / 2, 70, gw, z=4)}
    <div class="abs" style="left:96px; top:74px; z-index:9;">{scroll("The Weathered Gate")}</div>

    {gk.card(56, 640, 806, 250, "HALF", f'<img class="px" src="{tex("mossy_stone_bricks")}" style="width:22px;" />', body=f'''
      <div class="abs" style="left:34px; top:58px;">{frame(34, True)}</div>
      <div class="abs" style="left:224px; top:124px; font:900 40px Liberation Sans; color:{T.ink};">+</div>
      <div class="abs" style="left:272px; top:58px;">{frame(34, False)}</div>
      <div class="abs" style="left:472px; top:120px;">{gk.arrow(T.accent, 56)}</div>
      <div class="abs" style="left:540px; top:112px; display:flex; align-items:center; gap:8px;">
        <span class="num" style="font-size:30px;">14</span>{page_tab(beginning)}</div>
      <div class="abs" style="left:540px; top:166px;">{gk.cipher(["FEW RUNES SURVIVE", "ON EACH RUIN"], T.deep)}</div>''')}

    {gk.card(56, 910, 520, 206, "NEAR", alt=True, body=f'''
      <div class="abs" style="left:20px; top:50px; display:flex; align-items:center; gap:10px;">
        <img src="{far}" style="height:146px;" />
        <div style="display:flex; flex-direction:column; align-items:center; gap:2px;">{eye()}<span class="num" style="font-size:22px;">24</span></div>
        {gk.arrow(T.head2, 36)}
        <img src="{near}" style="height:146px; filter:drop-shadow(0 0 6px #FFFFFF);" />
        <div style="display:flex; flex-direction:column; align-items:center; gap:2px;">{eye()}<span class="num" style="font-size:22px;">8</span></div>
      </div>''')}

    {gk.card(596, 910, 266, 206, "WHERE", body=f'''
      <div class="abs" style="left:24px; top:62px; display:flex; align-items:center; gap:12px;">
        <img class="px" src="{tex("grass_block_side")}" style="width:40px; border:2px solid {T.ink};" />
        {crossed(f'<img class="px" src="{tex("water_still", (63, 118, 228))}" style="width:40px; border:2px solid {T.ink};" />', 30)}
        {page_tab(book.page("wander"))}</div>
      <div class="abs" style="left:24px; top:130px;">{gk.cipher(["ON DRY LAND"], T.deep)}</div>''')}
    """


def build_html() -> str:
    return gk.spread("The weathered gates", T, PAGES, left_page(), "", NOTES)


def render_gates_poster(out_png: Path = REPO / "build/posters/weathered_gates_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_gates_poster()
