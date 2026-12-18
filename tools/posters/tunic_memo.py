#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Memo pages (specs/field-guide.md "Running order": the back; pages from book.pages("memo")).

Ruled pages, as TUNIC's p.52-54, with a few pencil marks in the previous owner's hand (Reenie Beanie, guidebook.py).
Nothing new is claimed: each mark repeats something a page already shows, and carries the spec line that makes it
true (MARKS). A ring of twelve round one, a "38?" beside two of them; a crossed-out "dig" and "carve?".
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidebook as gb  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402

PAGES = book.pages("memo")
LINKS: dict[str, str] = {}
PROPOSED_LINKS: dict = {}
NOTES: list = []
PENCIL = "#5E5C62"
SLATE = "#6E8296"

# (what, why it's true)
MARKS = [
    ("a ring of twelve round one, \"38?\" beside two",
     'specs/field-guide.md "The book is the ring": 12 plinths round the Heart Altar; the totems on Totems & Artifacts p.38'),
    ("\"dig\" crossed out, \"carve?\"", 'specs/wanderings/sites.md rune patterns: solved by carving with the Chisel (Wander p.4)'),
]

T = gk.Theme(
    ink="#3A4656", accent=SLATE, deep=(80, 96, 116), head=SLATE, head2=SLATE, border="#5A6E82",
    card="#FFFFFF", paper="#F4F6F8",
    wash="radial-gradient(ellipse 80% 70% at 50% 50%, rgba(255,255,255,.7), transparent 80%)",
    trim="linear-gradient(to right,#8296AA,#B4C2D0 50%,#8296AA)", corner="#A8B4C2")


def frame(mirror: bool) -> str:
    """The memo heading and its thin deco rule, as the manual's."""
    side = "right" if mirror else "left"
    return f"""
    <div class="abs" style="{side}:118px; top:46px; font:900 62px 'Liberation Sans', sans-serif; letter-spacing:2px; color:{SLATE};">MEMO</div>
    <div class="abs" style="{side}:60px; top:128px; width:780px; border-top:2.5px solid {SLATE};"></div>
    <div class="abs" style="{side}:60px; top:136px; width:600px; border-top:1.2px solid {SLATE};"></div>
    <div class="abs" style="{side}:60px; top:128px; height:900px; border-left:2.5px solid {SLATE};"></div>
    <div class="abs" style="{side}:70px; top:136px; height:760px; border-left:1.2px solid {SLATE};"></div>
    <div class="abs" style="{side}:40px; top:96px; width:62px; height:62px; border:2.5px solid {SLATE}; border-radius:6px;
      background:#fff;"><div style="margin:9px; height:38px; border:1.5px solid {SLATE}; transform:rotate(45deg) scale(.7);"></div></div>"""


def rules() -> str:
    return "".join(f'<div class="abs" style="left:110px; top:{230 + i * 74}px; width:700px; border-top:2px solid #9AAABA;"></div>'
                   for i in range(12))


def pencil(text: str, left: float, top: float, size: int = 34, rotate: float = -2.0) -> str:
    return gb.note(text, left, top, size=size, rotate=rotate, ink=PENCIL)


def ring() -> str:
    """Twelve little o's round one, in pencil."""
    cx, cy, r = 300, 470, 120
    marks = [pencil("O", cx - 12, cy - 40, 48, 0)]
    for i in range(12):
        a = 2 * math.pi * (i + 0.5) / 12 - math.pi / 2
        marks.append(pencil("O", cx + r * math.cos(a) - 12, cy + r * math.sin(a) - 40, 48, 0))
    marks.append(pencil("38?", cx + 96, cy - 176, 46, -6))
    marks.append(pencil("38?", cx + 150, cy + 30, 46, 4))
    return "".join(marks)


def build_html() -> str:
    left = f"""
    {frame(False)}{rules()}
    {ring()}
    """
    right = f"""
    {frame(True)}{rules()}
    {pencil('<s>dig</s>&nbsp; carve?', 520, 470, 56, -3)}
    """
    return gk.spread("Memo", T, PAGES, left, right, NOTES)


def render_memo_poster(out_png: Path = REPO / "build/posters/memo_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_memo_poster()
