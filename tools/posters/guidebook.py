# dte:A3
"""A previous owner's pen notes in the field guides' margins (specs/posters.md, "Field guides"): at most one or two a
spread, and mostly questions, pointing at something true in the mod without spelling it out. Each spread lists its
notes as NOTES = [Note(...)], every one with the spec line that makes it true; `guides.py --notes` prints them."""
from __future__ import annotations

import base64
import math
import random
from dataclasses import dataclass
from pathlib import Path

FONT = Path(__file__).resolve().parent / "assets" / "fonts" / "ReenieBeanie.ttf"  # Reenie Beanie, SIL OFL 1.1, OFL.txt beside it
INK = "#2346B0"  # ballpoint blue
GEL = "#A9CBFF"  # pale gel pen, for dark pages

# Page numbers of each spread, so notes can send the reader to another page
PAGES = {"stoker": 14, "scuttler": 16, "tether": 18, "totems": 20, "gems": 22, "relic_vaults": 24, "wander": 26,
         "amethyst": 12, "wither_captain": 36, "boss_piglin": 38}


@dataclass(frozen=True)
class Note:
    """One margin note: its text (HTML), where on the spread (px from the booklet's top left), and why it's true."""
    text: str
    left: float
    top: float
    source: str  # the spec (and line) that makes it true, e.g. 'specs/boss-piglin.md "Too fat for the tunnel"'
    size: int = 30
    rotate: float = -3.0
    dark: bool = False  # pale gel ink for dark pages


def render_notes(notes: list[Note]) -> str:
    """The notes layer, over the booklet (1836 x 1172 at 42, 34 on the 1920 x 1240 desk)."""
    for n in notes:
        if not n.source.strip():
            raise ValueError(f"note {n.text!r} has no source: every note says why it's true")
    body = "".join(note(n.text, n.left, n.top, size=n.size, rotate=n.rotate, ink=GEL if n.dark else INK) for n in notes)
    return ('<div style="position:absolute; left:42px; top:34px; width:1836px; height:1172px; pointer-events:none;">'
            + pen_defs() + body + "</div>")


def font_css() -> str:
    """The handwriting font, embedded so a spread renders the same on any machine; put inside the page's <style>."""
    data = base64.b64encode(FONT.read_bytes()).decode("ascii")
    return ("@font-face { font-family: 'Ballpoint'; src: url(data:font/ttf;base64," + data + ") format('truetype'); }\n"
            ".pen-note { position:absolute; z-index:60; font-family:'Ballpoint', cursive; color:" + INK + "; line-height:1.05;"
            " pointer-events:none; opacity:0.92; -webkit-text-stroke:0.5px currentColor; filter:url(#penWobble); }\n"
            ".pen-svg { position:absolute; z-index:59; pointer-events:none; overflow:visible; opacity:0.85; filter:url(#penWobble); }\n")


def pen_defs() -> str:
    """The SVG filter that makes text and lines waver like ink on paper; put once anywhere in the body."""
    return ('<svg width="0" height="0" style="position:absolute"><filter id="penWobble"><feTurbulence type="fractalNoise"'
            ' baseFrequency="0.035" numOctaves="2" seed="7"/><feDisplacementMap in="SourceGraphic" scale="2.2"/></filter></svg>')


def _jitter(seed: str):
    rnd = random.Random(seed)
    return lambda amount: rnd.uniform(-amount, amount)


def note(text: str, left: float, top: float, size: int = 30, rotate: float = -3.0, width: int | None = None,
         arrow_to: tuple[float, float] | None = None, ink: str = INK) -> str:
    """A ballpoint note at (left, top) on the spread (px); arrow_to draws a hand-drawn arrow from it to that point."""
    w = f"width:{width}px;" if width else "white-space:nowrap;"
    out = (f'<div class="pen-note" style="left:{left}px; top:{top}px; font-size:{size}px; color:{ink}; {w}'
           f' transform:rotate({rotate}deg); transform-origin:left top;">{text}</div>')
    if arrow_to:
        out += arrow((left + 10, top + size * 1.25), arrow_to, seed=text, ink=ink)
    return out


def arrow(start: tuple[float, float], end: tuple[float, float], seed: str = "a", ink: str = INK) -> str:
    """A loose curved ballpoint arrow from start to end (spread px)."""
    j = _jitter(seed)
    (x0, y0), (x1, y1) = start, end
    mx, my = (x0 + x1) / 2 + (y1 - y0) * 0.18 + j(6), (y0 + y1) / 2 - (x1 - x0) * 0.18 + j(6)
    ang = math.atan2(y1 - my, x1 - mx)
    h1 = (x1 - 16 * math.cos(ang - 0.45), y1 - 16 * math.sin(ang - 0.45))
    h2 = (x1 - 16 * math.cos(ang + 0.42), y1 - 16 * math.sin(ang + 0.42))
    return (f'<svg class="pen-svg" style="left:0; top:0;" width="1" height="1">'
            f'<path d="M{x0:.0f},{y0:.0f} Q{mx:.0f},{my:.0f} {x1:.0f},{y1:.0f} M{h1[0]:.0f},{h1[1]:.0f} L{x1:.0f},{y1:.0f}'
            f' L{h2[0]:.0f},{h2[1]:.0f}" fill="none" stroke="{ink}" stroke-width="2.6" stroke-linecap="round"'
            f' stroke-linejoin="round"/></svg>')


def circle(cx: float, cy: float, rx: float, ry: float, seed: str = "c", ink: str = INK) -> str:
    """A quick hand-drawn ring round something (overshoots its start, as a pen does)."""
    j = _jitter(seed)
    pts = []
    for i in range(27):
        t = i / 24 * 2 * math.pi + 0.3
        pts.append((cx + (rx + j(rx * 0.06)) * math.cos(t), cy + (ry + j(ry * 0.06)) * math.sin(t)))
    d = "M" + " L".join(f"{x:.0f},{y:.0f}" for x, y in pts)
    return (f'<svg class="pen-svg" style="left:0; top:0;" width="1" height="1"><path d="{d}" fill="none" stroke="{ink}"'
            f' stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/></svg>')


def page_ref(spread: str) -> str:
    """'see p.24' for another spread, in the note's own hand."""
    return f"see p.{PAGES[spread]}"


def print_layer() -> str:
    """Printed-booklet texture over a spread: paper grain, a faint warm cast and darker worn edges, as a scanned page."""
    return ('<svg style="position:absolute; left:42px; top:34px; width:1836px; height:1172px; pointer-events:none; z-index:80;'
            ' mix-blend-mode:multiply; opacity:0.55" viewBox="0 0 1836 1172">'
            '<filter id="grain"><feTurbulence type="fractalNoise" baseFrequency="0.9" numOctaves="2" seed="3"/>'
            '<feColorMatrix values="0 0 0 0 0.55  0 0 0 0 0.5  0 0 0 0 0.45  0 0 0 0.35 0"/></filter>'
            '<radialGradient id="wear" cx="50%" cy="50%" r="75%"><stop offset="70%" stop-color="#fff" stop-opacity="0"/>'
            '<stop offset="100%" stop-color="#C9BFA8" stop-opacity="0.8"/></radialGradient>'
            '<rect width="1836" height="1172" filter="url(#grain)"/><rect width="1836" height="1172" fill="url(#wear)"/>'
            '<rect width="1836" height="1172" fill="#F3E9D2" opacity="0.18"/></svg>')
