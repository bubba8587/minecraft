#!/usr/bin/env python3
# dte:A3
"""Renders for the Beginning's fragments on earlier field-guide pages (specs/field-guide.md "The Beginning"): small,
secretive halves drawn where the reader meets them first.

  fr_weathered_gate   a Weathered Ruined Gate as WeatheredGatePiece builds it: a 5-wide frame keeping 9 of its 14 rune
                      stones (its half up the left side and along the bottom, plus a lintel stone and a lone stone on the
                      right on worn cobblestone; mossy, cracked or plain stone bricks), their Overworld runes carved on
                      the front face only, the bottom keystone standing and the top one fallen, on its stepped dais and
                      paved apron with two broken wall posts before the front
  fr_weathered_gate_lit  the same gate, its runes glowing as they do with the player close
  fr_echo             an Echo: the player model in a copy of its carrier's armour, the Echo Sword in hand (drawn
                      on the Gems page only as a shadow with a gem glint)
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

import poses_creepers_drowned  # noqa: E402,F401  (registers the "steve" kind)
import poses_graveyards as pg  # noqa: E402
from poses_beginning import KEYSTONES, PATTERN, RUNE_SLOTS, Y, BScene, LScene  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

for b in ("end_stone", "blackstone", "polished_blackstone_bricks", "end_stone_bricks"):
    pg.FULL.add(b)

# WeatheredGatePiece with one fixed roll, facing south: its half (7 slots up the left side and along the bottom) plus 2
# strays (the lintel stone beside the corner, a lone stone on the right), a stone per kept slot; the bottom keystone
# standing, the top one fallen
WEATHERED_KEEP = {10: "mossy_stone_bricks", 11: "cracked_stone_bricks", 12: "stone_bricks", 13: "mossy_stone_bricks",
                  0: "stone_bricks", 1: "cracked_stone_bricks", 2: "mossy_stone_bricks", 9: "stone_bricks",
                  5: "cracked_stone_bricks"}
WEATHERED_WORN = {3: "mossy_cobblestone", 4: "cobblestone"}   # WeatheredGateShares.standing: the column under slot 5
WEATHERED_KEYSTONES = {(2, 0): True, (2, 4): False}
APRON_U, APRON_S, DAIS_U, DAIS_S = 4, 5, 1, 2   # WeatheredGatePiece


def _stairs(block: str, facing: str) -> tuple:
    return (block, {"facing": facing, "half": "bottom", "shape": "straight", "waterlogged": "false"})


def weathered_gate(name: str = "fr_weathered_gate", state: str = "carved") -> LScene:
    """WeatheredGatePiece.base, then the frame: the paved apron set into the grass, the stepped dais, two broken wall
    posts before the front, fallen stones; runes on the front (south) face only, the rune zone clear. state "glow": the
    runes as they glow with the camera close (ChiselTuning.GATE_GLOW_NEAR)."""
    rng = random.Random(11)
    cells: dict = {}
    paving = ("stone_bricks",) * 3 + ("cracked_stone_bricks",) * 2 + ("mossy_stone_bricks",) * 2 + (
        "cobblestone", "mossy_cobblestone", "gravel")
    rubble = ("mossy_cobblestone", "cracked_stone_bricks", "cobblestone", "mossy_stone_bricks")
    stairs = ("mossy_stone_brick_stairs", "mossy_cobblestone_stairs", "stone_brick_stairs", "stone_brick_stairs")
    for u in range(-APRON_U, 5 + APRON_U):
        for z in range(-APRON_S, APRON_S + 1):
            du = max(0, -DAIS_U - u, u - (4 + DAIS_U))
            ds = max(0, abs(z) - DAIS_S)
            reach = max(du, ds)
            chance = 0.2 if du > 1 and ds > 1 else 0.92 if reach == 1 else 0.7 if reach == 2 else 0.38
            if ((u - 2) / 6.6) ** 2 + (z / 5.6) ** 2 > 1.0:   # the ground drawn round, a clod lifted from the world
                continue
            cells[(u, Y - 2, z)] = ("dirt", {})
            cells[(u, Y - 1, z)] = (rng.choice(paving), {}) if reach and rng.random() < chance else ("grass_block", {"snowy": "false"})
    for u in range(-DAIS_U, 5 + DAIS_U):
        for z in range(-DAIS_S, DAIS_S + 1):
            end_u, edge_s = u < 0 or u >= 5, abs(z) == DAIS_S
            if end_u and edge_s:
                c = None if rng.random() < 0.35 else (rng.choice(rubble), {})
            elif edge_s:
                c = _stairs(rng.choice(stairs), "north" if z > 0 else "south")
            elif end_u:
                c = _stairs(rng.choice(stairs), "east" if u < 0 else "west")
            elif z == 0:
                c = (rng.choice(("mossy_stone_bricks", "cracked_stone_bricks", "stone_bricks")), {})
            else:
                c = (rng.choice(("stone_brick_slab", "mossy_stone_brick_slab")), {"type": "bottom", "waterlogged": "false"})
            if c:
                cells[(u, Y, z)] = c
                cells[(u, Y - 1, z)] = (rng.choice(("mossy_stone_bricks", "cracked_stone_bricks", "stone_bricks")), {})
    wall = {"north": "none", "south": "none", "east": "none", "west": "none", "up": "true", "waterlogged": "false"}
    for u, height, block in ((-DAIS_U - 1, 2, "mossy_stone_brick_wall"), (5 + DAIS_U, 1, "stone_brick_wall")):
        for y in range(height):
            cells[(u, Y + y, DAIS_S + 1)] = (block, wall)
    for u, z, block in ((-3, 4, "mossy_cobblestone"), (7, -3, "cracked_stone_bricks"), (1, -4, "cobblestone"),
                        (6, 4, "mossy_stone_bricks"), (3, 4, "chiseled_stone_bricks")):   # the last: the fallen keystone
        cells[(u, Y, z)] = (block, {})
    for i, block in WEATHERED_WORN.items():
        u, v = RUNE_SLOTS[i]
        cells[(u, Y + 1 + v, 0)] = (block, {})
    for (u, v), standing in WEATHERED_KEYSTONES.items():
        if standing:
            cells[(u, Y + 1 + v, 0)] = ("chiseled_stone_bricks", {})
    s = LScene(name, cells)
    pattern = PATTERN["north"]
    for i, (u, v) in enumerate(RUNE_SLOTS):
        if i in WEATHERED_KEEP:
            s.rune_block((u, Y + 1 + v, 0), WEATHERED_KEEP[i], {"south": (pattern[i], state)})
    return s


ECHO_SWORD = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item/echo_sword.png"


def echo() -> BScene:
    """An Echo as EchoRenderer draws it: the player model in a copy of its carrier's armour (iron here), holding the
    Echo Sword; the Gems page shows it only as a shadow."""
    s = BScene("fr_echo")
    s.mob("steve", "standing", (0, 0, 0), yaw=0.35, right=str(ECHO_SWORD))
    s.armour("iron", "hclf")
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
        (weathered_gate(), dict(yawDeg=206, pitchDeg=18, distance=160, target=[-32, 30, 0], ortho=True, orthoScale=150), 1.0, 800),
        (weathered_gate("fr_weathered_gate_lit", "glow"),
         dict(yawDeg=206, pitchDeg=18, distance=160, target=[-32, 30, 0], ortho=True, orthoScale=150), 1.0, 800),
        (echo(), dict(yawDeg=-25, pitchDeg=8, distance=120, target=[0, 16, 0], fovDeg=24), 1.0, 900),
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
