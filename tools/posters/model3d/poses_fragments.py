#!/usr/bin/env python3
# dte:A3
"""Renders for the Beginning's fragments on earlier field-guide pages (specs/field-guide.md "The Beginning"): small,
secretive halves drawn where the reader meets them first.

  fr_weathered_gate   a Weathered Ruined Gate as WeatheredGatePiece builds it: a 5-wide frame with 6 of its 14 rune
                      stones standing (a band of 4 up the left side plus 2 scattered; mossy, cracked or plain stone bricks), their
                      Overworld runes carved on both faces, one keystone standing and one fallen, on its mossy pad
  fr_dark_gate_nether a dark uncarved 5-wide frame of polished blackstone bricks (a pure hint, nothing said)
  fr_dark_gate_end    the same of end stone bricks

  python3 tools/posters/model3d/poses_fragments.py [name ...]   # -> build/posters/renders_tunic/fr_*.png
"""
from __future__ import annotations

import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import poses_graveyards as pg  # noqa: E402
from poses_beginning import KEYSTONES, PATTERN, RUNE_SLOTS, Y, BScene  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

for b in ("end_stone", "blackstone", "polished_blackstone_bricks", "end_stone_bricks"):
    pg.FULL.add(b)

# WeatheredGatePiece with one fixed roll: kept rune slots (band 11..0 plus 2 and 3), stone per slot, keystones
WEATHERED_KEEP = {11: "mossy_stone_bricks", 12: "cracked_stone_bricks", 13: "stone_bricks", 0: "mossy_stone_bricks",
                  2: "stone_bricks", 3: "cracked_stone_bricks"}
WEATHERED_KEYSTONES = {(2, 0): True, (2, 4): False}   # bottom standing, top fallen


def weathered_gate() -> BScene:
    s = BScene("fr_weathered_gate")
    rng = random.Random(7)
    for u in range(-1, 6):
        for z in (-1, 0, 1):
            s.put((u, Y - 1, z), "grass_block")
    for u in range(-1, 6):
        for z in (-1, 0, 1):
            if z == 0 and 0 <= u < 5:
                s.put((u, Y, z), "mossy_stone_bricks" if rng.random() < 0.5 else "stone_bricks")
            elif rng.random() < 0.45:
                s.put((u, Y, z), ("mossy_cobblestone", "cracked_stone_bricks", "mossy_stone_bricks")[rng.randrange(3)])
    pattern = PATTERN["north"]
    for i, (u, v) in enumerate(RUNE_SLOTS):
        if i in WEATHERED_KEEP:
            s.rune_block((u, Y + 1 + v, 0), WEATHERED_KEEP[i], {f: (pattern[i], "carved") for f in ("north", "south")})
    for (u, v), standing in WEATHERED_KEYSTONES.items():
        if standing:
            s.put((u, Y + 1 + v, 0), "chiseled_stone_bricks")
    return s


def dark_gate(name: str, frame: str, floor: str) -> BScene:
    """A frame of plain blocks, nothing carved, no portal."""
    s = BScene(name)
    for u in range(-1, 6):
        for z in (-1, 0, 1):
            s.put((u, Y, z), floor)
    for u, v in RUNE_SLOTS + KEYSTONES:
        s.put((u, Y + 1 + v, 0), frame)
    return s


def scenes():
    g = dict(yawDeg=200, pitchDeg=12, distance=150, target=[-40, 48, 0], ortho=True, orthoScale=62)
    return [
        (weathered_gate(), dict(yawDeg=208, pitchDeg=14, distance=150, target=[-40, 40, 0], ortho=True, orthoScale=74), 1.0, 700),
        (dark_gate("fr_dark_gate_nether", "polished_blackstone_bricks", "blackstone"), g, 1.0, 500),
        (dark_gate("fr_dark_gate_end", "end_stone_bricks", "end_stone"), g, 1.0, 500),
    ]


def render(only: set[str] | None = None) -> dict:
    out_raw, out_tunic = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
    out_raw.mkdir(parents=True, exist_ok=True)
    out_tunic.mkdir(parents=True, exist_ok=True)
    jobs = []
    for sc, cam, scale, size in scenes():
        if only and sc.name not in only:
            continue
        jobs.append(({"name": sc.name, "modelSpec": sc.spec(scale), "pose": {}, "glow": 1.0, **cam}, size))
    done = {}
    for size in sorted({s for _, s in jobs}):
        done |= render_golem_batch([j for j, s in jobs if s == size], out_raw, out_tunic, size=size)
    return done


if __name__ == "__main__":
    random.seed(0)
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
