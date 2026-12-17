#!/usr/bin/env python3
# dte:A3
"""Renders for the treasure field guides (Totems & Artifacts, Relic Vaults): every totem statue from its real block
model, and rune panels of polished tuff carved with the Chisel's runes (dark when carved, white when solved).
Writes tr_* renders into build/posters/renders_tunic and build/posters/blocks_tunic."""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE))

import vanilla_jar  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from render_totems import build_totem_statue_spec  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402

STATUES = ["warding", "keeping", "gathering", "fortification", "growth", "seeking", "beginning", "end", "herding",
           "clear_skies", "north_wind"]


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _glyph(ch: str) -> Image.Image:
    font = vanilla_jar.open_image("textures/font/ascii_sga.png")
    c = ord(ch.upper())
    return font.crop(((c % 16) * 8, (c // 16) * 8, (c % 16) * 8 + 8, (c // 16) * 8 + 8)).getchannel("A")


def _cell(ch: str, state: str) -> tuple[Image.Image, Image.Image]:
    """One polished tuff face with a rune: state blank, carved (darker, the block's own colours) or lit (white)."""
    tex = "deepslate_tiles" if state == "tile" else "polished_tuff"
    face = vanilla_jar.open_image(f"textures/block/{tex}.png").convert("RGBA").crop((0, 0, 16, 16))
    glow = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    if state in ("blank", "tile"):
        return face, glow
    m = _glyph(ch).resize((16, 16), Image.Resampling.NEAREST)
    px, gp, mp = face.load(), glow.load(), m.load()
    for y in range(16):
        for x in range(16):
            if mp[x, y] > 128:
                X, Y = min(15, x + 2), min(15, y + 1)
                if state == "lit":
                    px[X, Y] = (246, 250, 255, 255)
                    gp[X, Y] = (255, 255, 255, 255)
                else:
                    r, g, b, _ = px[X, Y]
                    px[X, Y] = (int(r * 0.42), int(g * 0.42), int(b * 0.46), 255)
    return face, glow


def _panel_spec(name: str, cells: list[list[tuple[str, str]]]) -> dict:
    """A wall of polished tuff blocks, rows top to bottom; each block's front (-Z) face carries its cell."""
    rows, cols = len(cells), len(cells[0])
    n = rows * cols
    atlas = Image.new("RGBA", (64, 32 * n), (0, 0, 0, 0))
    glow = Image.new("RGBA", (64, 32 * n), (0, 0, 0, 0))
    boxes = []
    for r in range(rows):
        for c in range(cols):
            i = r * cols + c
            v = 32 * i
            plain, _ = _cell("", "tile" if cells[r][c][1] == "tile" else "blank")
            for x0 in (16, 32):
                atlas.paste(plain, (x0, v))
            for x0 in (0, 32, 48):
                atlas.paste(plain, (x0, v + 16))
            f, g = _cell(*cells[r][c])
            atlas.paste(f, (16, v + 16))
            glow.paste(g, (16, v + 16))
            boxes.append({"uv": [0, v], "origin": [-8.0 * cols + 16 * c, -16.0 * rows + 16 * r, -8.0], "size": [16.0, 16.0, 16.0]})
    return {"name": name, "texture_size": [64, 32 * n],
            "parts": {"root": {"name": "root", "parent": None, "offset": [0.0, 24.0, 0.0], "rotation": [0.0, 0.0, 0.0], "boxes": boxes}},
            "texture": _uri(atlas), "glow_texture": _uri(glow)}


def _small(states: str) -> list[list[tuple[str, str]]]:
    """A small vault's 2x2 panel: the corners of a 3x3, deepslate tiles between. Its code V K / R E, as on its map."""
    code = "VKRE"
    st = {"b": "blank", "c": "carved", "l": "lit"}
    cell = [(code[i], st[states[i]]) for i in range(4)]
    t = ("", "tile")
    return [[cell[0], t, cell[1]], [t, t, t], [cell[2], t, cell[3]]]


PANELS = {
    "tr_panel_found": _small("bcbb"),      # as found: one rune already carved (0 to 3 are)
    "tr_panel_solved": _small("llll"),     # every rune right: all light
}


def main() -> None:
    out_raw = REPO / "build/posters/renders_raw"
    out_tunic = REPO / "build/posters/renders_tunic"
    out_blocks = REPO / "build/posters/blocks_tunic"
    for d in (out_raw, out_tunic, out_blocks):
        d.mkdir(parents=True, exist_ok=True)
    only = set(sys.argv[1:])
    jobs = []
    for s in STATUES:
        jobs.append({"name": f"tr_statue_{s}", "modelSpec": build_totem_statue_spec(s), "pose": {}, "glow": 1.0,
                     "yawDeg": 45, "pitchDeg": 30, "distance": 108, "target": [0, 6.5, 0], "fovDeg": 16})
    for name, cells in PANELS.items():
        jobs.append({"name": name, "modelSpec": _panel_spec(name, cells), "pose": {}, "glow": 1.0,
                     "yawDeg": 24, "pitchDeg": 14, "distance": 190, "target": [0, 8.0 * len(cells), 0], "fovDeg": 21})
    if only:
        jobs = [j for j in jobs if j["name"] in only]
    render_golem_batch(jobs, out_raw, out_tunic, size=900)
    for j in jobs:
        n = j["name"]
        if n.startswith("tr_panel"):
            apply_tunic_filter(out_raw / f"{n}.png", out_blocks / f"{n}.png", outline_size=5, halftone_spacing=7, bloom=True)
            (out_tunic / f"{n}.png").unlink(missing_ok=True)
            print("Rendered:", out_blocks / f"{n}.png")
        else:
            apply_tunic_filter(out_raw / f"{n}.png", out_tunic / f"{n}.png", outline_size=7, halftone_spacing=7, bloom=True)
            print("Rendered:", out_tunic / f"{n}.png")


if __name__ == "__main__":
    main()
