#!/usr/bin/env python3
# dte:A3,C8
"""Field guide spread: the Tether Golem (specs/posters.md "Field guides"; specs/field-guide.md: a corner title).

Layers, all true to specs/world-tweaks/tether-golem.md, WorldTweaksTuning.TETHER_*, TetherGolem.mobInteract and
client/golem/tether/TetherGolemModel.setupAnim:
  pictures   the build (the Lodestone stays), its orders (click: follow / stay; sneak-click: show the line, or add a
             Lodestone), the tidy line home (a dead-end loop cut, a zig-zag pulled straight), a lead trip (3 s, then it
             carries you, a mob or a boat), a cycle of up to 4 Lodestones, a covered Lodestone;
  details    every pose is setupAnim's own (model3d/poses_tether.py): bands spin fast following, slow parked;
             it hovers, never sits on its Lodestone; 10 hearts, 4 Lodestones, 3 s; 4.8 a second to your 4.3 walking;
  blurb      "Golem of lodestone that always knows the way home. Carries you back along its line." (its tidy line
             home, and the lead trip that carries a player along it);
  no secrets a helper, so the page teaches warmly and invents no mystery;
  cipher     enchanting-table text that says real things to whoever decodes it.
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))
sys.path.insert(0, str(HERE))

import vanilla_jar  # noqa: E402
import book  # noqa: E402
import guidekit as gk  # noqa: E402
from tunic_stoker import title_css  # noqa: E402

PAGES = book.pages("tether")
LINKS: dict = {}

NOTES: list = []  # a helper: its page teaches, it keeps no secrets

T = gk.Theme(
    ink="#1E2430", accent="#2AA0C4", deep=(28, 86, 120), head="#3A5A80", head2="#6A6480", border="#28364C",
    card="#FAFCFE", paper="#F1F3F7",
    wash=("radial-gradient(ellipse 60% 45% at 24% 30%, rgba(168,214,240,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 72%, rgba(196,190,230,.45), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 70% 14%, rgba(206,236,244,.4), transparent 70%)"),
    trim="linear-gradient(to right,#3A5A80,#5CD0E8 50%,#6A6480)", corner="#A8B4C8")
SLATE = (84, 78, 112)
GLOW = "#5CD0E8"
EDGE = 0.629  # a block's vertical edge, as a share of the iso block render's width (lodestone.png: 419 of 666 px)


def steve_face() -> str:
    """The default player's face (skin front plus hat layer), 8x8."""
    skin = vanilla_jar.open_image("textures/entity/player/wide/steve.png").convert("RGBA")
    face = skin.crop((8, 8, 16, 16))
    face.alpha_composite(skin.crop((40, 8, 48, 16)))
    buf = io.BytesIO()
    face.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def stack(B: dict, top_block: str, left: float, top: float, w: float) -> str:
    """One block on another, both iso renders of the same projection."""
    lode = gk.img(B["lodestone"][0], left, top + EDGE * w, w, pixel=True, z=3)
    return lode + gk.img(B[top_block][0], left, top, w, pixel=True, z=4)


def hover(B: dict, fig: tuple, left: float, top: float, block_w: float, fig_w: float, gap: float) -> str:
    """A Lodestone with the golem hovering over the middle of its top face (gap px of air between)."""
    uri, (fw, fh) = fig
    bw, bh = B["lodestone"][1]
    face = top + block_w * bh / bw * 0.206
    return (gk.img(B["lodestone"][0], left, top, block_w, pixel=True, z=4)
            + gk.img(uri, left + block_w / 2 - fig_w / 2, face - gap - fig_w * fh / fw, fig_w, z=6))


def dots(points: list[tuple[float, float]], color: str = GLOW, r: float = 3.4, step: float = 16) -> str:
    """End Rod particles along a polyline, drawn sparse as the game draws them."""
    import math
    out = []
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        n = max(1, int(math.hypot(x1 - x0, y1 - y0) / step))
        out += [f'<circle cx="{x0 + (x1 - x0) * i / n:.1f}" cy="{y0 + (y1 - y0) * i / n:.1f}" r="{r}" fill="{color}" stroke="{T.ink}" stroke-width="1"/>'
                for i in range(n)]
    return "".join(out)


def left_page(R: dict, B: dict, I: dict) -> str:
    c = lambda lines, col=T.deep: gk.cipher(lines, col)  # noqa: E731
    m = gk.mouse(T)
    sm = gk.mouse(T, sneak=True)
    return f"""
    {gk.blurb("TETHER GOLEM", "Golem of lodestone that always knows the way home. Carries you back along its line.", 56, 84, 410)}
    <div class="abs" style="left:60px; top:282px; width:440px;">
      {c(["BEHIND IT A LINE OF LIGHT", "RUNS BACK TO ITS [LODESTONE]"])}
    </div>
    <div class="abs" style="left:60px; top:380px; width:440px;">
      {c(["IT FLOATS AND NEVER FALLS", "ITS BANDS SPIN FAST AS IT FOLLOWS"], SLATE)}
    </div>

    <svg class="abs" style="left:0; top:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <circle cx="676" cy="336" r="196" fill="#E4F0F8" stroke="{T.accent}" stroke-width="2.2" stroke-dasharray="10,7"/>
    </svg>
    {hover(B, R['tether_follow_a'], 604, 360, 144, 180, 24)}

    <!-- corner title -->
    <div class="abs oran" style="left:58px; top:460px; color:{T.ink};">
      <div style="font-size:34px; letter-spacing:2px; margin-left:3px;">THE</div>
      <div style="font-size:80px; letter-spacing:1px; margin-top:-2px;">TETHER GOLEM</div></div>

    <div class="strip" style="left:56px; top:640px; width:806px; height:62px;">
      {gk.heart_row(10, T.ink)}
      <div style="display:flex; align-items:center; gap:8px;"><img class="px" src="{B['lodestone'][0]}" style="width:34px;" /><span class="num">×4</span></div>
      <div style="display:flex; align-items:center; gap:6px;"><img class="px" src="{I['clock_00']}" style="width:32px;" /><span class="num">3 s</span></div>
    </div>

    {gk.card(56, 730, 400, 370, "BUILD", overflow=True, body=f'''
      {stack(B, "carved_pumpkin_iso", 52, 60, 100)}
      <div class="abs" style="left:176px; top:150px;">{gk.arrow(T.accent)}</div>
      {hover(B, R['tether_park'], 252, 156, 100, 92, 22)}
      <div class="abs" style="left:26px; top:280px; width:360px;">{c(["A [CARVED PUMPKIN] ON A", "[LODESTONE] THAT STAYS AS HOME"])}</div>''')}

    {gk.card(476, 730, 386, 370, "ORDERS", alt=True, body=f'''
      <div class="abs" style="left:22px; top:58px; display:flex; align-items:center; gap:10px;">{m}{gk.img(R['tether_follow_b'][0], 0, 0, 52).replace('class="abs" ', '').replace('left:0px; top:0px; ', 'position:relative; ')}
        <span>{c(["IT FOLLOWS"], SLATE)}</span></div>
      <div class="abs" style="left:22px; top:122px; display:flex; align-items:center; gap:10px;">{m}{gk.img(R['tether_park'][0], 0, 0, 48).replace('class="abs" ', '').replace('left:0px; top:0px; ', 'position:relative; ')}
        <span>{c(["IT STAYS"], SLATE)}</span></div>
      <div class="abs" style="left:22px; top:190px; display:flex; align-items:center; gap:10px;">{sm}<span>{c(["IT SHOWS ITS LINE"], SLATE)}</span></div>
      <div class="abs" style="left:22px; top:248px; display:flex; align-items:center; gap:10px;">{sm}<img class="px" src="{B['lodestone'][0]}" style="width:34px;" />
        <span>{c(["BY ANOTHER", "IT LEARNS IT"], SLATE)}</span></div>''')}
"""


def right_page(R: dict, B: dict, I: dict) -> str:
    c = lambda lines, col=T.deep: gk.cipher(lines, col)  # noqa: E731
    walked = [(70, 290), (70, 200), (200, 200), (200, 120), (300, 120), (300, 200), (230, 200), (230, 250), (330, 250),
              (330, 180), (420, 180), (420, 250), (520, 250), (520, 170), (600, 170)]
    tidy = [(70, 290), (70, 250), (520, 250), (520, 170), (600, 170)]
    walk_path = " ".join(f"{x},{y}" for x, y in walked)
    cycle = [(140, 50), (228, 160), (52, 160)]
    return f"""
    {gk.card(40, 40, 838, 410, "THE WAY HOME", overflow=True, body=f'''
      <svg class="abs" style="left:20px; top:20px;" width="700" height="330" viewBox="0 0 700 330">
        <polyline points="{walk_path}" fill="none" stroke="#B4BCCC" stroke-width="4" stroke-dasharray="3,7" stroke-linecap="round"/>
        {dots(tidy)}
      </svg>
      {gk.img(B['lodestone'][0], 56, 286, 72, pixel=True, z=5)}
      {gk.img(R['tether_follow_b'][0], 588, 124, 84, z=6)}
      <div class="abs" style="left:250px; top:96px;">{c(["A LOOP IS CUT"], SLATE)}</div>
      <div class="abs" style="left:540px; top:54px;">{c(["WHERE IT WENT"], SLATE)}</div>
      <div class="abs" style="left:190px; top:296px;">{c(["THE STRAIGHTEST WAY BACK", "A PULSE RUNS TOWARD HOME"])}</div>
      <div class="abs" style="left:640px; top:262px; display:flex; flex-direction:column; gap:8px; background:#EEF2F8; border:2.4px solid {T.ink}; border-radius:10px; padding:8px 14px;">
        <div style="display:flex; align-items:center; gap:8px;"><img src="{R['tether_park'][0]}" style="width:30px;" /><span class="num" style="font-size:22px;">4.8</span></div>
        <div style="display:flex; align-items:center; gap:8px;"><img class="px" src="{I['steve']}" style="width:26px; border:2px solid {T.ink};" /><span class="num" style="font-size:22px;">4.3</span></div></div>''')}

    {gk.card(40, 478, 540, 340, "BY LEAD", f'<img class="px" src="{I["lead"]}" style="width:22px;" />', overflow=True, body=f'''
      {gk.img(R['tether_follow_a'][0], 40, 66, 92, z=6)}
      <svg class="abs" style="left:60px; top:140px;" width="80" height="120" viewBox="0 0 80 120">
        <path d="M26,4 C14,40 40,70 34,112" fill="none" stroke="#7A5634" stroke-width="4" stroke-linecap="round"/></svg>
      <div class="abs" style="left:72px; top:250px; display:flex; gap:8px; align-items:center;">
        <img class="px" src="{I['steve']}" style="width:34px; border:2px solid {T.ink};" /><span style="font-weight:900;">/</span>
        <img class="px" src="{I['oak_boat']}" style="width:38px;" /></div>
      <div class="abs" style="left:186px; top:58px;">{c(["TIE A [LEAD] TO IT", "IT WAITS THREE SECONDS", "THEN GLIDES ALONG ITS LINE", "BACK TO ITS [LODESTONE]",
                                                            "OR ON TO THE NEXT ONE", "WITH YOU A MOB OR A [BOAT]", "YOU HANG AS ON A ROPE"])}</div>''')}

    {gk.card(600, 478, 278, 340, "LODESTONES", alt=True, body=f'''
      <svg class="abs" style="left:0; top:40px;" width="278" height="250" viewBox="0 0 278 250">
        <defs><marker id="cy" markerWidth="8" markerHeight="8" refX="4" refY="4" orient="auto"><path d="M0,0 L8,4 L0,8 z" fill="{T.accent}"/></marker></defs>
        {"".join(f'<line x1="{a[0] + (b[0] - a[0]) * 0.22:.0f}" y1="{a[1] + (b[1] - a[1]) * 0.22:.0f}" x2="{a[0] + (b[0] - a[0]) * 0.74:.0f}" y2="{a[1] + (b[1] - a[1]) * 0.74:.0f}" stroke="{T.accent}" stroke-width="4" marker-end="url(#cy)"/>' for a, b in zip(cycle, cycle[1:] + cycle[:1]))}
      </svg>
      {"".join(gk.img(B['lodestone'][0], x - 26, 40 + y - 26, 52, pixel=True) for x, y in cycle)}
      <div class="abs" style="left:20px; top:244px;">{c(["UP TO FOUR", "ADD ONE FROM FOUR", "ROUND AND ROUND"], SLATE)}</div>''')}

    {gk.card(40, 846, 440, 256, "COVERED", body=f'''
      {stack(B, "stone_iso", 30, 58, 74)}
      <svg class="abs" style="left:118px; top:120px;" width="110" height="40" viewBox="0 0 110 40">{dots([(6, 20), (104, 20)], "#FF4B2B")}</svg>
      <div class="abs" style="left:236px; top:58px;">{c(["A BLOCK ON ITS", "[LODESTONE]", "TURNS THE LINE", "RED AND IT", "WILL NOT GO"])}</div>''')}

    {gk.card(500, 846, 360, 230, "LAVA", alt=True, body=f'''
      <div class="abs" style="left:24px; top:66px; display:flex; align-items:center; gap:12px;">
        <img class="px" src="{I['lava_bucket']}" style="width:52px;" />
        <svg width="34" height="34" viewBox="0 0 30 30"><circle cx="15" cy="15" r="13" fill="#C4344C" stroke="{T.ink}" stroke-width="2.2"/><path d="M10,10 L20,20 M20,10 L10,20" stroke="#fff" stroke-width="3.6" stroke-linecap="round"/></svg>
        <img class="px" src="{I['water_bucket']}" style="width:52px; margin-left:16px;" />
        <svg width="34" height="34" viewBox="0 0 30 30"><circle cx="15" cy="15" r="13" fill="#5E9E4A" stroke="{T.ink}" stroke-width="2.2"/><polyline points="8,15.5 13,20.5 22,10" fill="none" stroke="#fff" stroke-width="3.6" stroke-linecap="round" stroke-linejoin="round"/></svg></div>
      <div class="abs" style="left:24px; top:136px;">{c(["ITS LINE NEVER CROSSES [LAVA]", "SO NEITHER DO YOU", "[WATER] IS NO TROUBLE"], SLATE)}</div>''')}
"""


def render_tether_poster(out_png: Path = REPO / "build/posters/tether_golem_poster.png") -> Path:
    R = {k: gk.render(k) for k in ("tether_follow_a", "tether_follow_b", "tether_park")}
    B = {k: gk.block(k) for k in ("lodestone", "carved_pumpkin_iso", "stone_iso")}
    I = {k: gk.item(k) for k in ("clock_00", "lead", "oak_boat", "lava_bucket", "water_bucket")}
    I["steve"] = steve_face()
    html = gk.spread("Tether Golem", T, PAGES, left_page(R, B, I), right_page(R, B, I), NOTES)
    return gk.render_spread(html.replace("</head>", title_css() + "</head>", 1), out_png)


if __name__ == "__main__":
    render_tether_poster(REPO / "build/posters/tether_golem_poster.png")
