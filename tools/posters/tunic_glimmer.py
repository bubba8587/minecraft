#!/usr/bin/env python3
# dte:A3,C8
"""Field guide spread: the Glimmer (specs/posters.md "Field guides"; specs/field-guide.md: a splash, the left page a dark
cave with a pale title on it, the right page light).

Layers, all true to specs/world-tweaks/glimmer.md and WorldTweaksTuning.GLIMMER_*:
  pictures   a cave lit only by a settled Glimmer, its owner standing still under it (model3d/poses_glimmer.py: one light
             level lost a block, vanilla's lightmap); the change (sneak + Glowstone Dust on an Allay); its orders
             (right-click: stay and keep the light, again: follow); in the dark, step by step: the owner still 2 s in
             light 7 or less, an open dark spot within 6, the search there, the light in three steps 5 / 10 / 15;
             open beats a corner; two Glimmers never closer than 4, their light between them; walking off past 12
             puts the light out and it follows, but one told to stay keeps it;
  details    textures are the four stages (pale while moving, brighter each step); 10 hearts; 2 s; 15 ticks a step;
             the light row between two neighbours is the light's own falloff (15 14 13 14 15);
  blurb      "Golden allay that follows its owner into dark places. Settles where they stop and becomes a light."
             (the spec's own first line);
  split      left (its first unlock, a Glimmer made): the cave, the blurb, how to make one, its orders; right (its
             first light set): the search and light in three numbered steps, where it settles, neighbours, walking off;
  no secrets a helper, so the page teaches warmly and carries no note (wild Glimmers belong to the Beginning's pages).
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
from tunic_stoker import title_css  # noqa: E402
from tunic_tether import steve_face  # noqa: E402

PAGES = book.pages("glimmer")
LINKS: dict = {}

NOTES: list = []

T = gk.Theme(
    ink="#2A2418", accent="#D69A1E", deep=(132, 92, 14), head="#B88418", head2="#5A5470", border="#4A3A1C",
    card="#FFFCF2", paper="#F8F4E8",
    wash=("radial-gradient(ellipse 60% 45% at 30% 26%, rgba(250,220,130,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 76% 74%, rgba(206,200,232,.42), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 72% 12%, rgba(255,236,170,.4), transparent 70%)"),
    trim="linear-gradient(to right,#B88418,#F2D060 50%,#5A5470)", corner="#B8AE96")
SLATE = (84, 76, 104)
PALE = (246, 222, 140)     # cipher on the dark page
GOLD = "#F4CC4A"


def fig(R: dict, name: str, left: float, top: float, width: float, z: int = 6) -> str:
    return gk.img(R[name][0], left, top, width, z=z)


def inline(R: dict, name: str, width: float) -> str:
    return f'<img src="{R[name][0]}" style="width:{width}px; vertical-align:middle;" />'


def px(uri: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{uri}" style="width:{w}px; vertical-align:middle; {extra}" />'


def num(t: str, size: int = 26, color: str = "") -> str:
    return f'<span class="num" style="font-size:{size}px;{f" color:{color};" if color else ""}">{t}</span>'


def row(*parts: str, gap: int = 10) -> str:
    return f'<div style="display:flex; align-items:center; gap:{gap}px;">{"".join(parts)}</div>'


def left_page(R: dict, I: dict) -> str:
    import poses_glimmer as pg
    cave_w = 918
    sx = cave_w / pg.CAMERAS["gl_cave"]["size"][0]
    gx, gy = pg.project("gl_cave", (-1.0, 2.45, -5.0))
    gx, gy = gx * sx, gy * sx
    c = lambda lines, col=PALE: gk.cipher(lines, col)  # noqa: E731
    sm = gk.mouse(T, sneak=True)
    m = gk.mouse(T)
    return f"""
    <!-- the dark: the page is the cave -->
    <div class="abs" style="left:0; top:0; width:918px; height:1172px; z-index:0; background:
      radial-gradient(circle 300px at {gx:.0f}px {gy:.0f}px, rgba(255,214,110,.16), transparent 70%), linear-gradient(#0E0D12, #0A0A0E 60%, #121018);"></div>
    <div class="abs" style="left:0; top:0; width:{cave_w}px; height:760px; overflow:hidden; z-index:1;
      -webkit-mask-image:linear-gradient(to bottom, #000 78%, transparent 100%);">
      <img src="{R['gl_cave'][0]}" style="position:absolute; left:0; top:0; width:{cave_w}px;" /></div>
    <div class="abs" style="left:0; top:0; width:{cave_w}px; height:760px; z-index:2;
      background:radial-gradient(circle 520px at {gx:.0f}px {gy:.0f}px, transparent 30%, rgba(8,6,12,.5) 100%);"></div>
    <div class="abs" style="left:{gx - 70:.0f}px; top:{gy - 70:.0f}px; width:140px; height:140px; z-index:2; border-radius:50%;
      background:radial-gradient(circle, rgba(255,226,120,.42), rgba(255,210,90,.12) 45%, transparent 70%);"></div>

    <!-- splash title, pale on the dark -->
    <div class="abs oran" style="left:56px; top:52px; z-index:7; color:#F6E6B4; text-shadow:0 0 18px rgba(0,0,0,.9);">
      <div style="font-size:34px; letter-spacing:2px; margin-left:3px;">THE</div>
      <div style="font-size:92px; letter-spacing:2px; margin-top:-4px;">GLIMMER</div></div>

    {gk.blurb("GLIMMER", "Golden allay that follows its owner into dark places. Settles where they stop and becomes a light.", 470, 560, 400)}

    <div class="strip" style="left:56px; top:770px; width:470px; height:62px; z-index:5;">
      {gk.heart_row(10, T.ink)}
      {row(px(I["light_15"], 34), num("15"), gap=8)}
    </div>

    {gk.card(56, 858, 470, 270, "BUILD", overflow=True, body=f'''
      {fig(R, "gl_allay", 26, 60, 96)}
      <div class="abs" style="left:134px; top:96px;">{row(sm, px(I["glowstone_dust"], 38), gap=6)}</div>
      <div class="abs" style="left:166px; top:144px;">{gk.arrow(T.accent, 80)}</div>
      {fig(R, "gl_stage0", 300, 60, 96)}
      <div class="abs" style="left:24px; top:178px; width:430px;">{gk.cipher(["SNEAK AND USE [GLOWSTONE DUST] ON AN", "[ALLAY] IT DROPS WHAT IT CARRIED"], T.deep)}</div>''')}

    {gk.card(546, 858, 316, 270, "ORDERS", alt=True, body=f'''
      <div class="abs" style="left:20px; top:62px;">{row(m, inline(R, "gl_stage3", 52), gk.cipher(["IT STAYS", "LIT"], SLATE), gap=10)}</div>
      <div class="abs" style="left:20px; top:150px;">{row(m, inline(R, "gl_fly", 62), gk.cipher(["IT FOLLOWS"], SLATE), gap=10)}</div>''')}
"""


def light_row(values: list[int], cell: int = 46, hi: int = 15) -> str:
    """A row of light levels, each cell shaded by vanilla's lightmap at that level."""
    import poses_fabricators as pf
    s = pf.FScene("x", {}, floor=0.05)
    out = []
    for v in values:
        k = s.bright(v)
        r, g, b = (int(c * k) for c in (255, 226, 150))
        ink = "#2A2418" if k > 0.55 else "#F6E6B4"
        out.append(f'<div style="width:{cell}px; height:{cell}px; background:rgb({r},{g},{b}); border:2px solid {T.ink}; display:flex;'
                   f' align-items:center; justify-content:center; font:900 19px Liberation Sans; color:{ink};">{v}</div>')
    return f'<div style="display:flex; gap:0;">{"".join(out)}</div>'


def spot_map() -> str:
    """From above: a cave room, its owner, the 6-block reach, an open spot taken and a corner passed over."""
    cell = 22
    walls = set()
    for x in range(-7, 8):
        for z in range(-6, 7):
            if (x / 6.6) ** 2 + (z / 5.6) ** 2 > 1.0:
                walls.add((x, z))
    walls |= {(4, -3), (5, -3), (5, -2), (-5, 3), (-4, 3)}
    sq = []
    for x in range(-7, 8):
        for z in range(-6, 7):
            fill = "#3A3A44" if (x, z) in walls else "#E8E2D0"
            sq.append(f'<rect x="{(x + 7) * cell}" y="{(z + 6) * cell}" width="{cell}" height="{cell}" fill="{fill}" stroke="#B8B0A0" stroke-width=".6"/>')
    ox, oy = 7 * cell + cell / 2, 6 * cell + cell / 2
    good = ((-1 + 7) * cell + cell / 2, (-1 + 6) * cell + cell / 2)
    bad = ((4 + 7) * cell + cell / 2, (-2 + 6) * cell + cell / 2)
    return (f'<svg width="{15 * cell}" height="{13 * cell}" viewBox="0 0 {15 * cell} {13 * cell}">{"".join(sq)}'
            f'<circle cx="{ox}" cy="{oy}" r="{6 * cell}" fill="none" stroke="{T.accent}" stroke-width="2.4" stroke-dasharray="8,6"/>'
            f'<circle cx="{ox}" cy="{oy}" r="7" fill="#3C7AC8" stroke="{T.ink}" stroke-width="2"/>'
            f'<line x1="{ox}" y1="{oy}" x2="{good[0]}" y2="{good[1]}" stroke="{T.accent}" stroke-width="3" stroke-dasharray="4,4"/>'
            f'<circle cx="{good[0]}" cy="{good[1]}" r="9" fill="{GOLD}" stroke="{T.ink}" stroke-width="2.2"/>'
            f'<circle cx="{bad[0]}" cy="{bad[1]}" r="9" fill="none" stroke="#C4344C" stroke-width="2.6" stroke-dasharray="3,3"/></svg>')


def step_badge(n: int) -> str:
    """A numbered step, the manual's white-on-ink circle."""
    return (f'<span style="display:inline-flex; width:40px; height:40px; border-radius:50%; background:{T.ink}; color:#FFF6DC;'
            f' align-items:center; justify-content:center; font:900 24px Liberation Sans; box-shadow:2px 2px 0 rgba(0,0,0,.18);">{n}</span>')


def right_page(R: dict, I: dict) -> str:
    c = lambda lines, col=T.deep: gk.cipher(lines, col)  # noqa: E731
    steve = I["steve"]
    stepfig = lambda name, lv, w: (f'<div style="display:flex; flex-direction:column; align-items:center; gap:2px;">'  # noqa: E731
                                   f'{inline(R, name, w)}{num(str(lv), 28)}</div>')
    tick = f'<span style="font:700 16px Liberation Sans; color:{T.ink}; opacity:.75; margin-bottom:34px;">¾ s</span>'
    divider = lambda left: (f'<div class="abs" style="left:{left}px; top:64px; width:0; height:250px;'  # noqa: E731
                            f' border-left:2.4px dashed {T.border}; opacity:.35;"></div>')
    return f"""
    {gk.card(40, 40, 838, 392, "IN THE DARK", overflow=True, body=f'''
      <div class="abs" style="left:18px; top:62px;">{step_badge(1)}</div>
      <div class="abs" style="left:66px; top:108px; display:flex; flex-direction:column; align-items:center; gap:12px;">
        {px(steve, 64, f"border:2.4px solid {T.ink};")}
        {row(px(I["clock_00"], 30), num("2 s", 24), gap=6)}
        {row(px(I["light_07"], 28), num("≤ 7", 24), gap=6)}</div>
      {divider(214)}
      <div class="abs" style="left:228px; top:62px;">{step_badge(2)}</div>
      {fig(R, "gl_fly", 254, 84, 118)}
      <svg class="abs" style="left:300px; top:96px; z-index:5;" width="170" height="210" viewBox="0 0 170 210">
        <path d="M40,90 C60,150 90,170 112,150" fill="none" stroke="{T.accent}" stroke-width="3.4" stroke-dasharray="9,7"/>
        <polygon points="104,138 126,148 108,164" fill="{T.accent}"/>
        <path d="M128,176 C160,150 168,196 140,202 C112,208 96,188 112,170 C128,152 156,166 146,190"
          fill="none" stroke="#9A8A60" stroke-width="2.4" stroke-dasharray="3,5"/>
        <circle cx="130" cy="184" r="7" fill="{GOLD}" stroke="{T.ink}" stroke-width="1.8"/></svg>
      <div class="abs" style="left:250px; top:262px;">{row(px(steve, 26, f"border:2px solid {T.ink};"), num("≤ 6", 24), gap=6)}</div>
      {divider(478)}
      <div class="abs" style="left:492px; top:62px;">{step_badge(3)}</div>
      <div class="abs" style="left:500px; top:146px; display:flex; align-items:flex-end; gap:4px;">
        {stepfig("gl_stage1", 5, 70)}{tick}{stepfig("gl_stage2", 10, 82)}{tick}{stepfig("gl_stage3", 15, 96)}</div>
      <div class="abs" style="left:24px; top:328px;">{c(["STAND STILL IN THE DARK AND IT FINDS AN OPEN SPOT NEAR YOU"])}</div>
      <div class="abs" style="left:24px; top:356px;">{c(["IT SEARCHES THERE A WHILE THEN LIGHTS IT IN THREE STEPS"], SLATE)}</div>''')}

    {gk.card(40, 458, 400, 432, "A SPOT", alt=True, body=f'''
      <div class="abs" style="left:35px; top:66px;">{spot_map()}</div>
      <div class="abs" style="left:22px; top:376px;">{c(["OPEN AND DARK BEATS A CORNER"], SLATE)}</div>''')}

    {gk.card(460, 458, 418, 432, "MORE THAN ONE", body=f'''
      <div class="abs" style="left:30px; top:72px; width:358px; display:flex; justify-content:space-between;">
        {inline(R, "gl_stage3", 84)}{inline(R, "gl_stage3", 84)}</div>
      <div class="abs" style="left:94px; top:184px;">{light_row([15, 14, 13, 14, 15])}</div>
      <svg class="abs" style="left:94px; top:244px;" width="240" height="36" viewBox="0 0 240 36">
        <path d="M23,6 L23,22 L207,22 L207,6" fill="none" stroke="{T.ink}" stroke-width="2.4"/></svg>
      <div class="abs" style="left:186px; top:274px;">{num("4", 28)}</div>
      <div class="abs" style="left:24px; top:350px;">{c(["NEVER A SPOT WITHIN [4]", "OF ANOTHER GLIMMERS"])}</div>''')}

    {gk.card(40, 916, 838, 210, "WALK AWAY", body=f'''
      <div class="abs" style="left:24px; top:62px;">{row(inline(R, "gl_stage3", 54), gk.arrow(T.accent, 40), num("12", 26),
                                                          gk.arrow(T.accent, 40), px(steve, 36, f"border:2px solid {T.ink};"), gk.arrow(T.ink, 30),
                                                          inline(R, "gl_fly", 58), gap=8)}</div>
      <div class="abs" style="left:24px; top:136px;">{c(["IT PUTS ITS LIGHT OUT AND FOLLOWS"], SLATE)}</div>
      {divider(450).replace("top:64px; width:0; height:250px;", "top:58px; width:0; height:120px;")}
      <div class="abs" style="left:476px; top:62px;">{row(gk.mouse(T), inline(R, "gl_stage3", 54), gk.arrow(T.accent, 40), px(steve, 36, f"border:2px solid {T.ink};"), gap=10)}</div>
      <div class="abs" style="left:476px; top:136px;">{c(["TOLD TO STAY IT KEEPS IT"], SLATE)}</div>''')}
"""


def render_glimmer_poster(out_png: Path = REPO / "build/posters/glimmer_poster.png") -> Path:
    R = {k: gk.render(k) for k in ("gl_cave", "gl_allay", "gl_stage0", "gl_stage1", "gl_stage2", "gl_stage3", "gl_fly")}
    I = {k: gk.item(k) for k in ("light_15", "light_07", "clock_00", "glowstone_dust")}
    I["steve"] = steve_face()
    html = gk.spread("The Glimmer", T, PAGES, left_page(R, I), right_page(R, I), NOTES)
    return gk.render_spread(html.replace("</head>", title_css() + "</head>", 1), out_png)


if __name__ == "__main__":
    render_glimmer_poster()
