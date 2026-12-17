#!/usr/bin/env python3
# dte:A3
"""Renders for the Infused Gems field guide: the brewing stand (empty bottle slots, so it shows no made-up potion; turned so no slot plane is edge-on) and
the enchanting table, both from the game's own block models. Writes gems_* into build/posters/blocks_tunic."""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE))

from block_model import block_model_spec  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402

BLOCKS = {
    "gems_brewing_stand": (["brewing_stand", "brewing_stand_empty0", "brewing_stand_empty1", "brewing_stand_empty2"], 7.5, 0.55, 32),
    "gems_enchanting_table": (["enchanting_table"], 6.0, 0.0, 45),
}


def _keep_largest(path: Path) -> None:
    """Drop stray specks the outline pass draws round the thin bottle-slot planes: keep the largest connected shape."""
    from PIL import Image
    im = Image.open(path).convert("RGBA")
    a = im.getchannel("A").point(lambda v: 255 if v > 24 else 0)
    w, h = im.size
    px = a.load()
    seen = bytearray(w * h)
    best: list[int] = []
    for y0 in range(h):
        for x0 in range(w):
            i0 = y0 * w + x0
            if seen[i0] or not px[x0, y0]:
                continue
            seen[i0] = 1
            stack, comp = [i0], []
            while stack:
                i = stack.pop()
                comp.append(i)
                x, y = i % w, i // w
                for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                    if 0 <= nx < w and 0 <= ny < h:
                        j = ny * w + nx
                        if not seen[j] and px[nx, ny]:
                            seen[j] = 1
                            stack.append(j)
            if len(comp) > len(best):
                best = comp
    keep = bytearray(w * h)
    for i in best:
        keep[i] = 1
    data = im.load()
    for y in range(h):
        for x in range(w):
            if not keep[y * w + x] and data[x, y][3]:
                data[x, y] = (0, 0, 0, 0)
    im.save(path)


def main() -> None:
    out_raw = REPO / "build/posters/renders_raw"
    out_tunic = REPO / "build/posters/renders_tunic"
    out_blocks = REPO / "build/posters/blocks_tunic"
    jobs = [{"name": n, "modelSpec": block_model_spec(n, models), "pose": {}, "glow": glow,
             "yawDeg": yaw, "pitchDeg": 30, "distance": 120, "target": [0, ty, 0], "fovDeg": 16}
            for n, (models, ty, glow, yaw) in BLOCKS.items()]
    render_golem_batch(jobs, out_raw, out_tunic, size=900)
    for n in BLOCKS:
        apply_tunic_filter(out_raw / f"{n}.png", out_blocks / f"{n}.png", outline_size=5, halftone_spacing=7, bloom=False)
        (out_tunic / f"{n}.png").unlink(missing_ok=True)
        if n == "gems_brewing_stand":
            _keep_largest(out_blocks / f"{n}.png")
        print("Rendered:", out_blocks / f"{n}.png")


if __name__ == "__main__":
    main()
