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


def note(text: str, left: float, top: float, size: int = 30, rotate: float = -3.0, width: int | None = None, ink: str = INK) -> str:
    """A ballpoint note at (left, top) on the spread (px)."""
    w = f"width:{width}px;" if width else "white-space:nowrap;"
    out = (f'<div class="pen-note" style="left:{left}px; top:{top}px; font-size:{size}px; color:{ink}; {w}'
           f' transform:rotate({rotate}deg); transform-origin:left top;">{text}</div>')
    return out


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


def print_finish(png: Path, strength: float = 0.35, period: float = 3.2) -> None:
    """Finish a rendered spread like a printed page (TUNIC's manual up close): soften the edges a touch, screen every
    colour as CMYK halftone dots at the usual angles (C 15, M 75, Y 0, K 45 degrees), blend that with the image so
    pixel art keeps its detail, then lay on a warm paper cast, a faint canvas weave and grain. Overwrites png."""
    import numpy as np
    from PIL import Image, ImageFilter

    im = Image.open(png).convert("RGB").filter(ImageFilter.GaussianBlur(0.45))
    rgb = np.asarray(im, dtype=np.float32) / 255.0
    h, w, _ = rgb.shape
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)

    c, m, y = 1 - rgb[..., 0], 1 - rgb[..., 1], 1 - rgb[..., 2]
    k = np.minimum(np.minimum(c, m), y)
    scale = np.where(k < 0.999, 1 - k, 1)
    inks = {"c": ((c - k) / scale, 15), "m": ((m - k) / scale, 75), "y": ((y - k) / scale, 0), "k": (k, 45)}
    screened = {}
    for name, (amount, angle) in inks.items():
        a = math.radians(angle)
        u = xx * math.cos(a) + yy * math.sin(a)
        v = -xx * math.sin(a) + yy * math.cos(a)
        cell = (np.cos(2 * math.pi * u / period) + np.cos(2 * math.pi * v / period)) / 4 + 0.5  # 1 at dot centres
        screened[name] = np.clip((amount - (1 - cell)) * 4.0, 0, 1)  # no ink where there's no colour
        del u, v, cell
    ks = screened["k"]
    half = np.stack([(1 - screened["c"]) * (1 - ks), (1 - screened["m"]) * (1 - ks), (1 - screened["y"]) * (1 - ks)], axis=-1)
    out = rgb * (1 - strength) + half * strength
    del half, screened

    rnd = np.random.default_rng(7)
    weave = 1 - 0.018 * (0.5 + 0.5 * np.sin(2 * math.pi * xx / 7.0)) * (0.5 + 0.5 * np.sin(2 * math.pi * yy / 7.0))
    grain = 1 - rnd.random((h, w), dtype=np.float32) * 0.03
    paper = np.array([0.985, 0.968, 0.93], dtype=np.float32)
    out = out * (weave * grain)[..., None] * paper
    Image.fromarray((np.clip(out, 0, 1) * 255).astype(np.uint8)).save(png)
