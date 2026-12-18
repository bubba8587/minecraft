#!/usr/bin/env python3
# dte:A3
"""Renders for the Beginning's field-guide pages and the front old-book page (specs/posters.md "Field guides"): the
sanctuary as BeginningSanctuaryBuilder lays it (plaza, the 11 plinths at their real spots, the Heart Altar, bridges,
platforms, gates), Rune Gates 5 wide (14 rune slots, two plain keystones, a 3x3 opening) with the Chisel's real rune
faces (poses_treasures.rune_face) and the portal pane's own texture, statues from their block models, an Apparition
on the vanilla skeleton mesh in armour.

  python3 tools/posters/model3d/poses_beginning.py [name ...]   # -> build/posters/renders_tunic/bg_*.png
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import poses_graveyards as pg  # noqa: E402
from block_model import _FACES  # noqa: E402
from poses_graveyards import GScene, YAW, _decode  # noqa: E402
from poses_treasures import rune_face  # noqa: E402
from poses_undead import _uri  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from render_totems import build_totem_statue_spec  # noqa: E402

TA = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts"
Y = 0  # the plaza (PLAZA_Y 64) as cell y 0

# BeginningSanctuaryBuilder.PLINTHS: statue id, plinth (x, z), rune face, accent block, rune id
PLINTHS = [
    ("warding", 4, -7, "south", "iron_block", 22), ("keeping", 6, -5, "west", "crying_obsidian", 10),
    ("gathering", 7, -3, "west", "oxidized_copper", 6), ("fortification", 7, 3, "west", "polished_blackstone", 5),
    ("growth", 6, 5, "west", "moss_block", 17), ("seeking", 4, 7, "north", "lapis_block", 18),
    ("end", -4, 7, "north", "purpur_block", 4), ("herding", -6, 5, "east", "red_wool", 7),
    ("clear_skies", -7, 3, "east", "quartz_block", 2), ("north_wind", -7, -3, "east", "packed_ice", 13),
    ("undying", -5, -6, "south", "gold_block", 20),
]
# BeginningSanctuaryBuilder.GATES: cardinal, origin (x, z), axis, frame, keystone/accent, deck, trim
GATES = {
    "north": ((-2, -37), "x", "mossy_stone_bricks", "emerald_block", "stone_bricks", "mossy_stone_bricks"),
    "east": ((37, -2), "z", "polished_blackstone", "gilded_blackstone", "polished_blackstone_bricks", "polished_blackstone"),
    "west": ((-37, -2), "z", "purpur_block", "amethyst_block", "end_stone_bricks", "purpur_block"),
    "south": ((-2, 37), "x", "prismarine_bricks", "brain_coral_block", "oxidized_cut_copper", "prismarine_bricks"),
}
# BeginningSanctuaryBuilder.GATES: the accent block's corners and each gate's plain keystone
KEYSTONE_FOR = {"emerald_block": "chiseled_stone_bricks", "gilded_blackstone": "chiseled_polished_blackstone",
                "amethyst_block": "end_stone_bricks", "brain_coral_block": "dark_prismarine"}
# BeginningPatterns (5 wide): the 14 rune slots in pattern order, the two keystones, the 3x3 opening
RUNE_SLOTS = [(0, 0), (1, 0), (3, 0), (4, 0), (4, 1), (4, 2), (4, 3), (4, 4), (3, 4), (1, 4), (0, 4), (0, 3), (0, 2), (0, 1)]
KEYSTONES = [(2, 0), (2, 4)]
INTERIOR = [(u, v) for u in (1, 2, 3) for v in (1, 2, 3)]
# one world's patterns (per world in game; any 14 letters stand for one)
PATTERN = {"north": "qhxbmrtekafwzn", "east": "lpgudyocvsjhia", "west": "tkarnebzwqgmyf", "south": "dwohuxczibrlpe"}

for b in ("smooth_quartz", "quartz_block", "calcite", "polished_deepslate", "sea_lantern", "emerald_block",
          "amethyst_block", "quartz_bricks", "chiseled_quartz_block", "iron_block", "crying_obsidian", "oxidized_copper",
          "polished_blackstone", "moss_block", "lapis_block", "purpur_block", "red_wool", "packed_ice", "gold_block",
          "polished_blackstone_bricks", "end_stone_bricks", "oxidized_cut_copper", "prismarine_bricks", "gilded_blackstone",
          "brain_coral_block", "deepslate_tiles", "snow_block"):
    pg.FULL.add(b)


def _tex(block: str) -> Image.Image:
    from vanilla_jar import open_image
    im = open_image(f"textures/block/{block}.png").convert("RGBA")
    return im.crop((0, 0, im.width, im.width)).resize((16, 16), Image.NEAREST)


class BScene(GScene):
    """A GScene that also takes cubes with their own face images (rune faces) and a glow layer (lit runes, portal)."""

    def __init__(self, name: str):
        super().__init__(name)
        self.glows: list[tuple[Image.Image, int]] = []

    def _img(self, im: Image.Image, glow: Image.Image | None = None) -> tuple[int, int]:
        ox, oy = self._atlas(im)
        if glow is not None:
            self.glows.append((glow, oy))
        return ox, oy

    def _quads(self, cell, a, b, faces: dict[str, tuple[int, int]]) -> None:
        quads = []
        for face, (ox, oy) in faces.items():
            corners, n = _FACES[face]
            pts = [[-(q[0] - 8.0), -q[1], q[2] - 8.0] for q in corners(a, b)]
            bx, by, bz = cell
            pts = [[-16 * bx + p[0], 24 - 16 * by + p[1], 16 * bz + p[2]] for p in pts]
            quads.append({"p": [pts[1], pts[0], pts[3], pts[2]], "n": [-n[0], -n[1], n[2]], "uv": [ox + 16, oy, ox, oy + 16]})
        self.parts["root"]["boxes"].append({"quads": quads})

    def rune_block(self, cell, block: str, runes: dict[str, tuple[str, str]]) -> None:
        """A full block of block, its faces in runes (face: (letter, blank / carved / lit)) carved as the Chisel does."""
        plain = self._img(_tex(block))
        faces = {}
        for f in ("north", "south", "east", "west", "up", "down"):
            ch, state = runes.get(f, ("", "blank"))
            if not ch or state == "blank":
                faces[f] = plain
                continue
            im = rune_face(block, ch, state)
            glow = None
            if state == "lit":
                base, lit = _tex(block).load(), im.load()
                glow = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
                gp = glow.load()
                for yy in range(16):
                    for xx in range(16):
                        if lit[xx, yy][:3] != base[xx, yy][:3]:
                            gp[xx, yy] = lit[xx, yy]
            faces[f] = self._img(im, glow)
        self.add(self._quads, cell, (0, 0, 0), (16, 16, 16), faces)

    def portal(self, cell, axis: str) -> None:
        """A beginning_portal pane (beginning_portal_ns / _ew: a 4 px slab, light 15, its texture's first frame)."""
        im = Image.open(TA / "textures/block/beginning_portal.png").convert("RGBA").crop((0, 0, 16, 16))
        uv = self._img(im, im)
        if axis == "x":
            self.add(self._quads, cell, (0, 0, 6), (16, 16, 10), {"north": uv, "south": uv})
        else:
            self.add(self._quads, cell, (6, 0, 0), (10, 16, 16), {"east": uv, "west": uv})

    def statue_of(self, cell, statue: str, facing: str) -> None:
        """A totem statue block (its model, plinth included) standing in cell."""
        def fn():
            spec = build_totem_statue_spec(statue)
            ox, oy = self._atlas(_decode(spec["texture"]))
            self.n += 1
            boxes = [{**b, "uv": [b["uv"][0] + ox, b["uv"][1] + oy]} for b in spec["parts"]["root"]["boxes"]]
            self.parts[f"st{self.n}"] = {"name": f"st{self.n}", "parent": "root",
                                         "offset": [-16.0 * cell[0], 24.0 - 16.0 * cell[1], 16.0 * cell[2]],
                                         "rotation": [0.0, YAW[facing], 0.0], "boxes": boxes}
        self.add(fn)

    def spec(self, scale: float = 1.0) -> dict:
        out = super().spec(scale)
        w, h = out["texture_size"]
        glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for im, y in self.glows:
            glow.paste(im, (0, y))
        out["glow_texture"] = _uri(glow)
        return out


def gate(s: BScene, origin, axis: str, frame: str, key: str, pattern: str, state: str) -> None:
    """A standing Rune Gate: state dark (blank frame), lit (its pattern glowing, no portal) or open (glowing, portal)."""
    for i, (u, v) in enumerate(RUNE_SLOTS):
        cell = (origin[0] + u, Y + 1 + v, origin[1]) if axis == "x" else (origin[0], Y + 1 + v, origin[1] + u)
        st = "blank" if state == "dark" else "lit"
        faces = ("north", "south") if axis == "x" else ("east", "west")
        corner = u in (0, 4) and v in (0, 4)
        s.rune_block(cell, key if corner else frame, {f: (pattern[i], st) for f in faces})
    for u, v in KEYSTONES:
        cell = (origin[0] + u, Y + 1 + v, origin[1]) if axis == "x" else (origin[0], Y + 1 + v, origin[1] + u)
        s.put(cell, KEYSTONE_FOR.get(key, key))
    if state == "open":
        for u, v in INTERIOR:
            s.portal((origin[0] + u, Y + 1 + v, origin[1]) if axis == "x" else (origin[0], Y + 1 + v, origin[1] + u), axis)


def sanctuary(name: str, gates: dict[str, str], statues: bool, beginning: bool = False) -> BScene:
    """BeginningSanctuaryBuilder.buildSanctuary, top layer: plaza, altar, plinths, bridges, platforms, gates."""
    s = BScene(name)
    r = 11
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            d = math.hypot(dx, dz)
            if d > r + 0.35:
                continue
            if d >= r - 0.8:
                f = "polished_deepslate"
            elif dx == 0 or dz == 0:
                f = "sea_lantern" if 5 in (abs(dx), abs(dz)) else "smooth_quartz"
            elif abs(d - 8.0) < 0.75:
                f = "calcite"
            else:
                f = "smooth_quartz" if (dx + dz) % 2 == 0 else "quartz_block"
            s.put((dx, Y, dz), f)
            s.put((dx, Y - 1, dz), "polished_deepslate")
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            corner = abs(dx) == 1 and abs(dz) == 1
            s.put((dx, Y + 1, dz), "amethyst_block" if corner else ("emerald_block" if dx == dz == 0 else "quartz_bricks"))
    s.put((0, Y + 2, 0), "chiseled_quartz_block")
    for x, z in ((2, 0), (-2, 0), (0, 2), (0, -2)):
        s.put((x, Y, z), "emerald_block")
    if beginning:
        s.statue_of((0, Y + 3, 0), "beginning", "south")
    for statue, x, z, face, accent, rid in PLINTHS:
        s.put((x, Y, z), accent)
        s.rune_block((x, Y + 1, z), "chiseled_stone_bricks", {face: (chr(97 + rid), "lit")})
        if statues:
            s.statue_of((x, Y + 2, z), statue, "north")
    for step in range(11, 33):
        lamp = (step - 11) % 7 == 3
        for side in (-1, 0, 1):
            f = ("sea_lantern" if lamp else "smooth_quartz") if side == 0 else "polished_deepslate"
            for cx, cz in ((side, -step), (side, step), (step, side), (-step, side)):
                s.put((cx, Y, cz), f)
    for card, (origin, axis, frame, key, deck, trim) in GATES.items():
        sx, sz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[card]
        cx, cz = 36 * sx, 36 * sz
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                edge, corner = 4 in (abs(dx), abs(dz)), abs(dx) == 4 and abs(dz) == 4
                f = key if corner else (trim if edge else ("sea_lantern" if dx == dz == 0 else deck))
                s.put((cx + dx, Y, cz + dz), f)
        gate(s, origin, axis, frame, key, PATTERN[card], gates.get(card, "dark"))
    return s


def lone_gate(name: str, card: str, state: str, frame: str | None = None, key: str | None = None, floor: str = "stone") -> BScene:
    """One gate, axis X, on a strip of floor."""
    s = BScene(name)
    _, _, f0, k0, deck, _ = GATES[card]
    for u in range(-1, 6):
        for z in (-1, 0, 1):
            s.put((u, Y, z), floor if floor else deck)
    gate(s, (0, 0), "x", frame or f0, key or k0, PATTERN[card], state)
    return s


def apparition() -> BScene:
    """An Apparition: a skeleton in diamond armour (ApparitionSpawner.equipGemArmor tier 1) with a diamond sword."""
    s = BScene("bg_apparition")
    s.mob("skeleton", "standing", (0, 0, 0), yaw=0.35, right="diamond_sword")
    s.armour("diamond", "hclf")
    return s


def pocket() -> BScene:
    """The Totem of Unending's pocket gate: a 3x3 pane in open air on the ground, no frame."""
    s = BScene("bg_pocket")
    for u in range(-2, 3):
        for z in (-1, 0, 1):
            s.put((u, Y, z), "grass_block")
    for u in (-1, 0, 1):
        for v in (1, 2, 3):
            s.portal((u, Y + v, 0), "x")
    return s


def statue(name: str, which: str) -> BScene:
    s = BScene(name)
    s.statue_of((0, 0, 0), which, "north")
    return s


def scenes():
    first = {"north": "open"}
    top = dict(yawDeg=180, pitchDeg=89.5, distance=120, target=[0, 0, 0], ortho=True, orthoScale=70)
    bird = dict(yawDeg=180, pitchDeg=42, distance=150, target=[0, 0, 0], ortho=True, orthoScale=60)
    ring = dict(yawDeg=180, pitchDeg=36, distance=150, target=[-2, 6, 0], ortho=True, orthoScale=62)
    g = dict(yawDeg=200, pitchDeg=12, distance=150, target=[-40, 48, 0], ortho=True, orthoScale=62)
    return [
        (sanctuary("bg_sanctuary_top", first, False), top, 0.1, 1800),
        (sanctuary("bg_sanctuary_bird", first, False), bird, 0.1, 1800),
        (sanctuary("bg_ring_full", {"north": "open", "east": "open", "west": "open"}, True, True), ring, 0.3, 1600),
        (lone_gate("bg_gate_north_open", "north", "open", floor="stone_bricks"), g, 1.0, 900),
        (lone_gate("bg_gate_west_dark", "west", "dark", floor="end_stone_bricks"), g, 1.0, 900),
        (lone_gate("bg_gate_west_lit", "west", "lit", floor="end_stone_bricks"), g, 1.0, 900),
        (lone_gate("bg_gate_copy", "west", "open", frame="end_stone_bricks", key="end_stone_bricks", floor="end_stone"), g, 1.0, 900),
        (apparition(), dict(yawDeg=-25, pitchDeg=8, distance=120, target=[0, 16, 0], fovDeg=24), 1.0, 900),
        (statue("bg_statue_unending", "unending"), dict(yawDeg=45, pitchDeg=30, distance=108, target=[0, 6.5, 0], fovDeg=16), 1.0, 900),
        (pocket(), dict(yawDeg=200, pitchDeg=12, distance=150, target=[-8, 40, 0], ortho=True, orthoScale=56), 1.0, 900),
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
