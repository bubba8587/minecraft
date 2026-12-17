#!/usr/bin/env python3
# dte:A3
"""Field guide spread: The Beginning, Finality & Totem of Unending (specs/totems-artifacts/the-beginning.md)."""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402

PAGES = book.pages("beginning")
LINKS: dict[str, str] = {}
NOTES: list = []

TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"

T = gk.Theme(
    ink="#1E282C", accent="#2B7A8C", deep=(26, 78, 102), head="#256D7E", head2="#B58932", border="#224D59",
    card="#F9FBF9", paper="#EEF4F2",
    wash=("radial-gradient(ellipse 65% 48% at 24% 24%, rgba(120,202,216,.45), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 76%, rgba(236,208,142,.42), transparent 70%),"
          " radial-gradient(ellipse 42% 32% at 72% 16%, rgba(182,226,232,.40), transparent 70%)"),
    trim="linear-gradient(to right,#256D7E,#D4A84A 50%,#256D7E)", corner="#96BCC4")


def ta(name: str) -> str:
    return gk.b64(TA_TEX / f"{name}.png")


def rune_gate_svg(lit: bool) -> str:
    """4x5 frame (14 blocks) with either weathered partial stones or complete glowing white portal."""
    cells = [
        (0, 0), (1, 0), (2, 0), (3, 0),
        (0, 1), (0, 2), (0, 3),
        (3, 1), (3, 2), (3, 3),
        (0, 4), (1, 4), (2, 4), (3, 4),
    ]
    intact = {(0, 0), (1, 0), (0, 1), (0, 2), (3, 3), (2, 4)}
    out = ['<svg width="164" height="204" viewBox="0 0 164 204">']
    if lit:
        out.append('<rect x="42" y="42" width="80" height="120" fill="#FFFFFF" stroke="#D4A84A" stroke-width="3" />')
        out.append('<rect x="48" y="48" width="68" height="108" fill="#F2FBFC" opacity="0.85" />')
    for u, v in cells:
        x = 2 + u * 40
        y = 2 + (4 - v) * 40
        if not lit and (u, v) not in intact:
            out.append(f'<rect x="{x}" y="{y}" width="38" height="38" rx="4" fill="none" stroke="#96BCC4" stroke-width="2" stroke-dasharray="5 4" />')
            continue
        is_corner = u in (0, 3) and v in (0, 4)
        fill = "#388E68" if (lit and is_corner) else ("#5E6A68" if lit else "#7A827E")
        out.append(f'<rect x="{x}" y="{y}" width="38" height="38" rx="4" fill="{fill}" stroke="#1E282C" stroke-width="2.4" />')
        # Stylized glowing white rune mark on each carved block
        stroke = "#FFFFFF" if lit else "#DCE4E2"
        out.append(f'<path d="M{x+12},{y+12} L{x+26},{y+12} M{x+19},{y+12} L{x+19},{y+26} M{x+13},{y+24} L{x+25},{y+24}" stroke="{stroke}" stroke-width="2.6" stroke-linecap="round" />')
    out.append("</svg>")
    return "".join(out)


def nexus_map_svg() -> str:
    """Top-down TUNIC-style map of The Beginning: 4 cardinal dimension gates over clouds."""
    return """
    <svg width="360" height="310" viewBox="0 0 360 310">
      <ellipse cx="74" cy="70" rx="44" ry="20" fill="#FFFFFF" opacity="0.65" />
      <ellipse cx="290" cy="76" rx="48" ry="20" fill="#FFFFFF" opacity="0.65" />
      <ellipse cx="82" cy="246" rx="48" ry="22" fill="#FFFFFF" opacity="0.65" />
      <ellipse cx="284" cy="244" rx="44" ry="20" fill="#FFFFFF" opacity="0.65" />
      <rect x="168" y="48" width="24" height="214" fill="#E8E4D8" stroke="#224D59" stroke-width="2.5" />
      <rect x="60" y="143" width="240" height="24" fill="#E8E4D8" stroke="#224D59" stroke-width="2.5" />
      <circle cx="180" cy="155" r="52" fill="#F2EFE4" stroke="#B58932" stroke-width="4" />
      <rect x="166" y="141" width="28" height="28" rx="4" fill="#46A678" stroke="#1E282C" stroke-width="2.5" />
      <circle cx="180" cy="155" r="6" fill="#B678E6" />
      <rect x="150" y="14" width="60" height="36" rx="6" fill="#4E9664" stroke="#1E282C" stroke-width="2.5" />
      <rect x="168" y="20" width="24" height="24" fill="#FFFFFF" stroke="#B58932" stroke-width="2" />
      <rect x="296" y="125" width="48" height="60" rx="6" fill="#322C34" stroke="#1E282C" stroke-width="2.5" />
      <rect x="308" y="143" width="24" height="24" fill="#FFFFFF" stroke="#D4A84A" stroke-width="2" />
      <rect x="16" y="125" width="48" height="60" rx="6" fill="#9E6AA8" stroke="#1E282C" stroke-width="2.5" />
      <rect x="28" y="143" width="24" height="24" fill="#FFFFFF" stroke="#D8B6F0" stroke-width="2" />
      <rect x="150" y="260" width="60" height="36" rx="6" fill="#488A8E" stroke="#1E282C" stroke-width="2.5" stroke-dasharray="5 3" />
      <text x="180" y="285" text-anchor="middle" font-family="Liberation Sans" font-weight="900" font-size="22" fill="#FFFFFF">?</text>
      <text x="180" y="10" text-anchor="middle" font-family="Liberation Sans" font-weight="900" font-size="13" fill="#1E282C">OVERWORLD</text>
      <text x="320" y="118" text-anchor="middle" font-family="Liberation Sans" font-weight="900" font-size="13" fill="#1E282C">NETHER</text>
      <text x="40" y="118" text-anchor="middle" font-family="Liberation Sans" font-weight="900" font-size="13" fill="#1E282C">THE END</text>
    </svg>
    """


def finality_ring_svg() -> str:
    """Diagram of the 11 outer statue plinths, central gated Heart Altar, and 5th bridge rising north."""
    import math
    out = ['<svg width="310" height="300" viewBox="0 0 310 300">']
    # 5th ascending bridge north
    out.append('<rect x="141" y="54" width="28" height="72" fill="#E8E4D8" stroke="#B58932" stroke-width="2.5" />')
    for y in range(62, 118, 12):
        out.append(f'<line x1="143" y1="{y}" x2="167" y2="{y}" stroke="#B58932" stroke-width="2" />')
    out.append('<circle cx="155" cy="34" r="24" fill="#F9FBF9" stroke="#D4A84A" stroke-width="3.5" />')
    out.append('<circle cx="155" cy="34" r="8" fill="#88F0FF" stroke="#B58932" stroke-width="2" />')
    # Outer ring & 11 plinths
    out.append('<circle cx="155" cy="196" r="86" fill="#EEF4F2" stroke="#224D59" stroke-width="3.5" />')
    for i in range(11):
        ang = (i / 11.0) * math.pi * 2.0 - math.pi / 2.0 + 0.28
        px = 155 + math.cos(ang) * 64
        py = 196 + math.sin(ang) * 64
        out.append(f'<circle cx="{px:.1f}" cy="{py:.1f}" r="9" fill="#5E6A68" stroke="#1E282C" stroke-width="2" />')
        out.append(f'<circle cx="{px:.1f}" cy="{py:.1f}" r="3.5" fill="#FFFFFF" />')
    # Central Heart Altar
    out.append('<rect x="135" y="176" width="40" height="40" rx="6" fill="#3E9A7A" stroke="#1E282C" stroke-width="3" />')
    out.append('<circle cx="155" cy="196" r="9" fill="#B874EA" stroke="#FFFFFF" stroke-width="2" />')
    out.append("</svg>")
    return "".join(out)


def build_html() -> str:
    ink, deep = T.ink, T.deep

    left = f"""
    <div class="abs" style="left:56px; top:38px;">
      <div style="font:900 18px Liberation Sans; letter-spacing:4px; color:{T.head};">THE</div>
      <div style="font:900 56px Oranienbaum, Georgia, serif; letter-spacing:2px; line-height:0.95; color:{ink};">BEGINNING</div>
      <div style="margin-top:6px;">{gk.cipher(["THE SPACE BEFORE THE WORLD"], deep)}</div>
    </div>

    {gk.card(56, 178, 806, 360, "FOURTEEN RUNES", f'<img class="px" src="{ta("chisel")}" style="width:22px;" />', body=f'''
      <div class="abs" style="left:28px; top:66px;">{rune_gate_svg(False)}</div>
      <div class="abs" style="left:212px; top:146px;">{gk.arrow(T.accent, 64)}</div>
      <img class="abs px" src="{ta("chisel")}" style="left:222px; top:96px; width:44px;" />
      <div class="abs" style="left:294px; top:66px;">{rune_gate_svg(True)}</div>
      <div class="abs" style="left:486px; top:76px; width:300px;">
        {gk.cipher(["WEATHERED GATES IN RUIN", "FIND TWO OR THREE", "TO READ ALL FOURTEEN", "ANY FULL STONE WORKS", "CARVE ALL FOURTEEN", "TO OPEN THE WHITE DOOR"], deep)}
      </div>
      <div class="abs" style="left:486px; top:286px; background:#FFFFFF; border:2px solid {T.border}; border-radius:6px; padding:8px 12px;">
        <div style="font:900 16px Liberation Sans; color:{ink};">ALL RUNES GLOW INSIDE</div>
      </div>''')}

    {gk.card(56, 566, 806, 558, "ACROSS EVERY WORLD", f'<img class="px" src="{ta("totem_of_the_beginning")}" style="width:22px;" />', alt=True, body=f'''
      <div class="abs" style="left:22px; top:70px;">{nexus_map_svg()}</div>
      <div class="abs" style="left:404px; top:76px; width:380px;">
        {gk.cipher(["FOUR GATES ABOVE CLOUDS", "ENTER THE NETHER OR END", "ITS FOURTEEN RUNES APPEAR", "ON ITS DARK FRAME", "DOUBLE BACK AND CARVE", "A COPY TO LINK BOTH"], (112, 80, 26))}
      </div>
      <div class="abs" style="left:404px; top:366px; width:372px; background:{T.card}; border:2.4px solid {T.border}; border-radius:8px; padding:12px 14px;">
        <div style="font:900 18px Liberation Sans; color:{ink}; margin-bottom:6px;">UNTOUCHABLE GROUND</div>
        {gk.cipher(["PLACED BLOCKS RETURN", "BROKEN STONE HEALS", "ONLY STATUES ENDURE"], deep)}
      </div>''')}
    """

    right = f"""
    {gk.card(56, 40, 806, 456, "FINALITY", f'<img class="px" src="{ta("totem_of_the_beginning")}" style="width:22px;" />', body=f'''
      <div class="abs" style="left:28px; top:68px;">{finality_ring_svg()}</div>
      <div class="abs" style="left:368px; top:76px; width:414px;">
        {gk.cipher(["SET ALL ELEVEN STATUES", "ROUND THE RING", "LINK EVERY WORLD", "THEN CROWN THE HEART", "WITH THE BEGINNING", "A FIFTH WAY RISES NORTH"], deep)}
      </div>
      <img class="abs px" src="{ta("totem_of_the_beginning")}" style="left:372px; top:320px; width:64px;" />
      <div class="abs" style="left:452px; top:340px;">{gk.arrow(T.head2, 54)}</div>
      <img class="abs px" src="{ta("totem_of_unending")}" style="left:520px; top:320px; width:64px;" />
      <div class="abs" style="left:600px; top:332px; width:180px;">
        <div style="font:900 16px Liberation Sans; color:{ink};">YOU MAY TAKE THE ELEVEN BACK</div>
      </div>''')}

    {gk.card(56, 524, 806, 600, "TOTEM OF UNENDING", f'<img class="px" src="{ta("totem_of_unending")}" style="width:22px;" />', alt=True, body=f'''
      <img class="abs px" src="{ta("totem_of_unending")}" style="left:44px; top:74px; width:116px;" />
      <div class="abs" style="left:188px; top:76px; width:590px;">
        <div style="font:900 22px Liberation Sans; color:{ink}; margin-bottom:8px;">POCKET WHITE GATE</div>
        {gk.cipher(["USE IT TO OPEN A WHITE DOOR FOR TWENTY SECONDS", "STEP BACK OUT WHERE YOU CALLED IT"], deep)}
      </div>
      <div class="abs" style="left:188px; top:216px; width:590px;">
        <div style="font:900 22px Liberation Sans; color:{ink}; margin-bottom:8px;">THE FAR SHORE</div>
        {gk.cipher(["A FATAL BLOW BLINKS YOU TO THE BEGINNING", "THE TOTEM IS NEVER SPENT"], deep)}
      </div>
      <div class="abs" style="left:44px; top:370px; width:718px; background:#232C30; border:3px solid #D4A84A; border-radius:8px; padding:16px 20px;">
        <div style="font:900 20px Liberation Sans; letter-spacing:1.5px; color:#F6E6B4; margin-bottom:8px;">APPARITIONS WHILE CARRIED</div>
        <div style="font:700 16px Liberation Sans; color:#E4F2F4; line-height:1.45;">
          Carrying the Totem of Unending draws gem-armored Apparitions out of the spaces between.
          They dissolve in light on death and drop nothing. Stash it or set it down as a statue for peace.
        </div>
      </div>''')}
    """
    return gk.spread("The Beginning", T, PAGES, left, right, NOTES)


def render_beginning_poster(out_png: Path = REPO / "build/posters/the_beginning_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_beginning_poster()
