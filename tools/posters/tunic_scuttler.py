#!/usr/bin/env python3
# dte:A3,C8
"""Field guide spread: the Scuttler Golem (specs/posters.md "Field guides"; specs/field-guide.md: a scroll label set
on a scene, the Scuttler at work in a cellar, sinking with a barrel toward somewhere the page doesn't show).

Layers, all true to specs/world-tweaks/scuttler-golem.md, WorldTweaksTuning.SCUTTLER_* and client/golem/scuttler/ScuttlerGolemAnimations:
  pictures   the build (pumpkin before two sculk, lying flat), a patch (4 sculk, a chisel rune on each), a barrel spot
             (a rune under a ceiling block), the route (sinks with the barrel, comes up at the matching patch, brings a
             ready barrel back), a blocked drop-off, adopting a patch;
  details    every pose is the animation's own (model3d/poses_scuttler.py): ribs upright round a barrel, splayed empty;
             both patches carry the same four runes in another order (an address has no order); the barrel goes under
             the same ceiling rune at the far end; 10 hearts, 8 spots, 4 sculk (a spot's exact reach, 2-5 up and
             within 5 of the patch, left to play: "Leave things missing");
  no secrets a helper, so the page teaches warmly and invents no mystery;
  cipher     enchanting-table text that says real things to whoever decodes it;
  links      the Chisel that carves its address, tab to the Relic Vaults' rune panel (LINKS).
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))
sys.path.insert(0, str(HERE))

from tunic_stoker import _sga_img_tag, page_tab, title_css  # noqa: E402
import book  # noqa: E402
import guidekit as gk  # noqa: E402

PAGES = book.pages("scuttler")
LINKS = {"scuttler_runes": "relic_vaults"}

NOTES: list = []  # a helper: its page teaches, it keeps no secrets

T = gk.Theme(
    ink="#1E2A30", accent="#1E96A0", deep=(22, 92, 108), head="#23606E", head2="#4A5A78", border="#1C3C46",
    card="#F9FDFD", paper="#F1F5F5",
    wash=("radial-gradient(ellipse 60% 45% at 24% 30%, rgba(150,224,228,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 70%, rgba(170,196,236,.45), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 68% 14%, rgba(196,236,222,.4), transparent 70%)"),
    trim="linear-gradient(to right,#16707C,#3CC8C8 50%,#4A5A78)", corner="#9CB8C0")
SLATE = (64, 78, 110)
RUNES = ("sculk_rune_h", "sculk_rune_o", "sculk_rune_m", "sculk_rune_e")


def patch(B: dict, left: float, top: float, w: float, order=RUNES, z: int = 3) -> str:
    """A 2x2 sculk patch, one rune carved on each top face, laid along the block renders' own top-face edges
    (right edge 0.543w, 0.183w; left edge -0.402w, 0.25w): back, right, left, front."""
    at = ((0.402, 0.0), (0.945, 0.183), (0.0, 0.25), (0.543, 0.433))
    return "".join(gk.img(B[k][0], left + x * w, top + y * w, w, pixel=True, z=z + i) for i, (k, (x, y)) in enumerate(zip(order, at)))


def on_patch(B: dict, fig: tuple, left: float, top: float, w: float, fig_w: float) -> str:
    """A figure standing on the middle of a patch (where the four top faces meet)."""
    uri, (fw, fh) = fig
    cx, feet = left + 0.972 * w, top + 0.457 * w
    return gk.img(uri, cx - fig_w / 2, feet - fig_w * fh / fw, fig_w, z=9)


def rune_tile(ch: str, s: int = 34) -> str:
    """A ceiling rune seen from below: one glowing chisel glyph."""
    return (f'<div style="width:{s}px; height:{s}px; background:#102A30; border:2.4px solid #3CC8C8; border-radius:6px;'
            f' display:flex; align-items:center; justify-content:center;">{_sga_img_tag(ch, (190, 250, 250), scale=3, opacity=1)}</div>')


def spot(B: dict, left: float, top: float, ch: str, w: float = 64, gap: float = 120, barrel: bool = True) -> str:
    """A barrel spot: a ceiling block with a rune under it, the barrel on the floor below."""
    return (gk.img(B['deepslate_bricks'][0], left, top, w, pixel=True)
            + f'<div class="abs" style="left:{left + w / 2 - 17:.0f}px; top:{top + w * 1.09 + 4:.0f}px;">{rune_tile(ch)}</div>'
            + f'<div class="dash" style="left:{left + w / 2:.0f}px; top:{top + w * 1.09 + 44:.0f}px; height:{gap - 58:.0f}px;"></div>'
            + (gk.img(B['barrel'][0], left, top + w * 1.09 + gap - 10, w, pixel=True) if barrel else ""))


def grid_at(x0: float, y0: float, w: float, i: int, j: int, level: int = 0) -> tuple[float, float]:
    """Where block (i, j) of an iso floor goes, laid along the block renders' own top-face edges
    (right edge 0.543w, 0.183w; left edge -0.402w, 0.25w; a vertical edge 0.61w)."""
    return x0 + i * 0.543 * w - j * 0.402 * w, y0 + i * 0.183 * w + j * 0.25 * w - level * 0.61 * w


def scene(R: dict, B: dict) -> str:
    """A cellar floor of stone with the golem's carved patch in it, two barrel spots under ceiling runes, the golem
    sinking with the barrel it lifted from the empty one, and its road going off the picture's edge."""
    w, x0, y0, ni, nj = 100, 456, 146, 5, 4
    runes = dict(zip(((1, 1), (2, 1), (1, 2), (2, 2)), RUNES))
    out = []
    for layer in (-1, 0):
        for i, j in sorted(((i, j) for i in range(ni) for j in range(nj)), key=lambda c: c[0] + c[1]):
            x, y = grid_at(x0, y0, w, i, j, layer)
            k = runes.get((i, j), "stone") if layer == 0 else "stone"
            out.append(gk.img(B[k][0], x, y, w, pixel=True, z=2 + layer))
    for (i, j), full, ch in (((4, 0), False, "A"), ((0, 3), True, "L")):
        x, y = grid_at(x0, y0, w, i, j, 3)
        fx, fy = grid_at(x0, y0, w, i, j, 1)
        out.append(gk.img(B["deepslate_bricks"][0], x, y, w, pixel=True, z=4))
        out.append(f'<div class="abs" style="left:{x + w / 2 - 17:.0f}px; top:{y + w * 1.05:.0f}px; z-index:5;">{rune_tile(ch)}</div>')
        out.append(f'<div class="abs" style="left:{x + w / 2:.0f}px; top:{y + w * 1.05 + 40:.0f}px; height:{fy - y - w * 0.62:.0f}px;'
                   f' border-left:2px dashed #3CC8C8; opacity:.8; z-index:5;"></div>')
        if full:
            out.append(gk.img(B["barrel"][0], fx, fy, w, pixel=True, z=5))
    px, py = grid_at(x0, y0, w, 1, 1)
    cx, feet = px + 0.57 * w, py + 0.457 * w
    uri, (fw, fh) = R["scuttler_sink"]
    fig_w = 134  # its barrel one block across, as the floor's
    out.append(f'<div class="abs" style="left:{cx - 140:.0f}px; top:{feet - 80:.0f}px; width:280px; height:140px; z-index:3;'
               f' background:radial-gradient(ellipse 50% 50% at 50% 50%, rgba(80,230,230,.45), transparent 70%);"></div>')
    out.append(gk.img(uri, cx - fig_w / 2, feet - fig_w * fh / fw, fig_w, z=8))
    return "".join(out)


def left_page(R: dict, B: dict, I: dict) -> str:
    c = lambda lines, col=T.deep: gk.cipher(lines, col)  # noqa: E731
    line = "".join(gk.img(B[k][0], 40 + i * 0.402 * 96, 150 - i * 0.25 * 96, 96, pixel=True, z=5 - i)
                   for i, k in enumerate(("carved_pumpkin", "sculk", "sculk")))
    return f"""
    <div class="abs" style="left:58px; top:30px; width:470px;">{c(["IT DIGS ONLY THROUGH [SCULK]", "IT LIFTS THE WHOLE [BARREL]", "AND ALL THAT IS IN IT"])}</div>

    <!-- the scene: at work in a cellar -->
    <div class="abs" style="left:40px; top:122px; width:838px; height:470px; overflow:hidden; border:3px solid #0B1A20; border-radius:4px;
      background:radial-gradient(ellipse 45% 40% at 62% 42%, rgba(40,120,128,.45), transparent 75%), linear-gradient(#0E242A, #061012); z-index:1;">
      {scene(R, B)}
      <svg class="abs" style="left:0; top:0; z-index:6;" width="838" height="470" viewBox="0 0 838 470">
        <defs><marker id="road" markerWidth="8" markerHeight="8" refX="4" refY="4" orient="auto"><path d="M0,0 L8,4 L0,8 z" fill="#3CC8C8"/></marker></defs>
        <path d="M527,258 L527,426 C527,474 660,474 828,404" fill="none" stroke="#061012" stroke-width="8" stroke-linecap="round" opacity=".55"/>
        <path d="M527,258 L527,426 C527,474 660,474 828,404" fill="none" stroke="#3CC8C8" stroke-width="4" stroke-dasharray="10,8" marker-end="url(#road)"/>
        <text x="790" y="376" font-family="Oranienbaum,serif" font-size="64" fill="#8FE8E8" stroke="#061012" stroke-width="3" paint-order="stroke">?</text>
      </svg>
      <div class="abs" style="left:30px; top:150px; z-index:7;">{c(["THE LAND BETWEEN", "DOES NOT MATTER", "ANY DISTANCE", "IN ONE WORLD"], (150, 226, 226))}</div>
    </div>
    <!-- its scroll label -->
    <div class="abs" style="left:556px; top:80px; z-index:12;">{scroll("The Barrel Road")}</div>

    {gk.blurb("SCUTTLER GOLEM", "Ant of sculk that carries whole barrels underground.", 56, 434, 392)}

    <div class="strip" style="left:56px; top:652px; width:806px; height:62px;">
      {gk.heart_row(10, T.ink)}
      <div style="display:flex; align-items:center; gap:8px;"><img class="px" src="{B['barrel'][0]}" style="width:34px;" /><span class="num">×8</span></div>
      <div style="display:flex; align-items:center; gap:8px;"><img class="px" src="{B['sculk'][0]}" style="width:34px;" /><span class="num">×4</span></div>
    </div>

    {gk.card(56, 740, 430, 370, "BUILD", overflow=True, body=f'''
      {line}
      <div class="abs" style="left:250px; top:176px;">{gk.arrow(T.accent)}</div>
      {gk.img(R['scuttler_empty'][0], 300, 150, 120, z=8)}
      <div class="abs" style="left:26px; top:250px; width:390px;">{c(["A [CARVED PUMPKIN] BEFORE", "TWO [SCULK] IN A LINE", "ALL LYING ON THE GROUND", "EMPTY ITS RIBS SPREAD WIDE"])}</div>''')}

    {gk.card(506, 740, 356, 370, "ITS PATCH", f'<img class="px" src="{I["lead"]}" style="width:22px;" />', alt=True, body=f'''
      {gk.img(I['lead'], 30, 112, 52, pixel=True)}
      <div class="abs" style="left:92px; top:126px;">{gk.arrow(T.head2, 44)}</div>
      {patch(B, 150, 112, 80)}
      {on_patch(B, R['scuttler_empty'], 150, 112, 80, 110)}
      <div class="abs" style="left:22px; top:236px; width:320px;">{c(["BUILT OR LED NEAR A", "CARVED PATCH IT KEEPS IT", "ONE GOLEM TO A PATCH"], SLATE)}</div>''')}
"""


def scroll(text: str) -> str:
    """A small ribbon label set on a picture, its tails folded behind."""
    tail = ('<svg class="abs" style="top:14px; {side}:-30px;" width="44" height="46" viewBox="0 0 44 46">'
            '<polygon points="{pts}" fill="#C9DCD8" stroke="#1C3C46" stroke-width="2.6" stroke-linejoin="round"/></svg>')
    return (f'<div style="position:relative; padding:10px 30px 12px; background:#F1F2E6; border:2.6px solid #1C3C46; border-radius:3px;'
            f' box-shadow:inset 0 0 0 4px #F1F2E6, inset 0 0 0 5.5px #6A9AA0;">'
            + tail.format(side="left", pts="2,6 40,6 40,40 2,40 14,23") + tail.format(side="right", pts="42,6 4,6 4,40 42,40 30,23")
            + f'<span class="oran" style="position:relative; font-size:34px; color:#1C3C46; letter-spacing:1px;">{text}</span></div>')


def right_page(R: dict, B: dict, I: dict) -> str:
    c = lambda lines, col=T.deep: gk.cipher(lines, col)  # noqa: E731
    chisel = gk.b64(REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item/chisel.png")
    other = (RUNES[3], RUNES[2], RUNES[0], RUNES[1])  # the same four runes in another order
    return f"""
    {gk.card(40, 40, 420, 336, "THE PATCH", f'<img class="px" src="{chisel}" style="width:22px;" />', body=f'''
      <div class="abs" style="left:26px; top:66px; display:flex; align-items:center; gap:10px;">
        <img class="px" src="{B['sculk'][0]}" style="width:54px;" /><span class="num">×4</span>
        <img class="px" src="{chisel}" style="width:44px; margin-left:10px;" /><span class="num">×4</span></div>
      <div class="abs" style="left:150px; top:118px;">{page_tab(book.pages("relic_vaults")[1], T.ink)}</div>
      <div class="abs" style="left:250px; top:80px;">{gk.arrow(T.accent, 46)}</div>
      {patch(B, 290, 50, 56)}
      <div class="abs" style="left:26px; top:160px;">{c(["FOUR [SCULK] FLUSH IN THE FLOOR", "NOTHING ABOVE THEM", "A RUNE ON EACH WITH THE [CHISEL]", "THE FOUR RUNES ARE ITS NAME"])}</div>''')}

    {gk.card(480, 40, 398, 336, "BARREL SPOT", alt=True, body=f'''
      {spot(B, 34, 58, "A")}
      <div class="abs" style="left:122px; top:60px;">{c(["ONE RUNE UNDER", "A [CEILING] BLOCK", "NEAR THE PATCH"], SLATE)}</div>''')}

    {gk.card(40, 404, 838, 466, "THE ROUTE", f'<img class="px" src="{B["barrel"][0]}" style="width:22px;" />', overflow=True, body=f'''
      <div class="abs" style="left:26px; top:54px;">{c(["SAME FOUR RUNES IN ANY ORDER", "MAKE ONE PAIR"])}</div>
      <div class="abs" style="left:476px; top:54px;">{c(["IT COMES UP AT THE OTHER", "UNDER THE SAME RUNE"])}</div>
      {spot(B, 28, 140, "A", w=56, gap=104, barrel=False)}
      {spot(B, 750, 140, "A", w=56, gap=104, barrel=False)}
      {patch(B, 112, 248, 66)}
      {on_patch(B, R['scuttler_sink'], 112, 248, 66, 150)}
      {patch(B, 560, 248, 66, other)}
      {on_patch(B, R['scuttler_carry'], 560, 248, 66, 150)}
      <svg class="abs" style="left:150px; top:300px;" width="520" height="90" viewBox="0 0 520 90">
        <defs><marker id="rt" markerWidth="8" markerHeight="8" refX="4" refY="4" orient="auto"><path d="M0,0 L8,4 L0,8 z" fill="{T.accent}"/></marker></defs>
        <path d="M20,12 C80,92 400,92 470,14" fill="none" stroke="{T.accent}" stroke-width="4" stroke-dasharray="10,7" marker-end="url(#rt)"/>
      </svg>
      <div class="abs" style="left:300px; top:190px;">{c(["IT SINKS WITH IT", "AND RISES THERE"])}</div>
      {gk.img(B['barrel'][0], 760, 304, 56, pixel=True)}
      <div class="abs" style="left:700px; top:310px;">{gk.arrow(T.accent, 50)}</div>
      <div class="abs" style="left:26px; top:388px; display:flex; align-items:center; gap:8px;">
        <img class="px" src="{I['comparator']}" style="width:30px;" /><span class="num" style="font-size:20px;">15</span>
        <span style="font-weight:900;">/</span><img class="px" src="{I['redstone']}" style="width:30px;" />
        <span style="margin-left:6px;">{c(["SENDS IT"])}</span></div>
      <div class="abs" style="left:300px; top:388px;">{c(["FOUR BLOCKS A SECOND BELOW", "A READY ONE RIDES BACK"])}</div>''')}

    {gk.card(40, 898, 420, 210, "NO ROOM", alt=True, body=f'''
      {gk.img(B['barrel'][0], 112, 116, 46, pixel=True)}
      {gk.img(R['scuttler_wait'][0], 8, 56, 104, z=6)}
      <div class="abs" style="left:174px; top:58px;">{c(["A SPOT TAKEN", "IT TAPS AND WAITS", "TWENTY SECONDS", "THEN TAKES IT HOME"], SLATE)}</div>''')}

    {gk.card(480, 898, 380, 180, "GLOW", body=f'''
      {gk.img(B['sculk_rune_h'][0], 22, 64, 70, pixel=True)}
      <div class="abs" style="left:110px; top:48px;">{c(["LIT UNTIL A PAIR", "AND A GOLEM ARE SET", "DIM AS IT RESTS", "LIT WHILE IT DIGS"])}</div>''')}
"""


def render_scuttler_poster(out_png: Path) -> Path:
    R = {k: gk.render(k) for k in ("scuttler_carry", "scuttler_empty", "scuttler_sink", "scuttler_wait")}
    B = {k: gk.block(k) for k in ("carved_pumpkin", "sculk", "barrel", "deepslate_bricks", "stone", *RUNES)}
    I = {k: gk.item(k) for k in ("lead", "comparator", "redstone")}
    html = gk.spread("Scuttler Golem", T, PAGES, left_page(R, B, I), right_page(R, B, I), NOTES)
    return gk.render_spread(html.replace("</head>", title_css() + "</head>", 1), out_png)


if __name__ == "__main__":
    render_scuttler_poster(REPO / "build/posters/scuttler_golem_poster.png")
