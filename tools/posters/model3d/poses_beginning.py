#!/usr/bin/env python3
# dte:A3
"""Renders for the Beginning's field-guide pages and the front old-book page (specs/posters.md "Field guides"): the
sanctuary as BeginningSanctuaryBuilder lays it (plaza, the 12 plinths at their real spots, the Heart Altar, bridges,
platforms, three gates, the dissolving south), Rune Gates 5 wide (14 rune slots, two plain keystones, a 3x3 opening) with the Chisel's real rune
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
    ("warding", 3, -8, "south", "iron_block", 22), ("keeping", 6, -6, "south", "crying_obsidian", 10),
    ("gathering", 8, -3, "west", "oxidized_copper", 6), ("fortification", 8, 3, "west", "polished_blackstone", 5),
    ("growth", 6, 6, "north", "moss_block", 17), ("seeking", 3, 8, "north", "lapis_block", 18),
    ("sifting", -3, 8, "north", "warped_wart_block", 24), ("end", -6, 6, "north", "purpur_block", 4),
    ("herding", -8, 3, "east", "red_wool", 7), ("clear_skies", -8, -3, "east", "quartz_block", 2),
    ("north_wind", -6, -6, "south", "packed_ice", 13), ("undying", -3, -8, "south", "gold_block", 20),
]
SIFTING_STANDS = "sifting"   # BeginningSanctuaryBuilder.siftingStatue: on its plinth from the start, facing south
SOUTH_STUB_END = 26          # BeginningTuning.SOUTH_STUB_END
# buildDissolvingSouth's loose fragments: x, y from the plaza, z
FRAGMENTS = [(2, 1, 16), (-2, -1, 18), (1, -2, 20), (-3, 1, 21), (3, -1, 23), (0, 2, 24), (-1, -3, 25), (2, 3, 27),
             (-2, 1, 28), (1, -2, 30)]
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
          "brain_coral_block", "deepslate_tiles", "snow_block", "warped_wart_block"):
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
        if not (TA / f"models/block/totem_statue_{statue}.json").exists():
            return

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


def crumble(x: int, y: int, z: int, salt: int) -> float:
    """BeginningSanctuaryBuilder.crumble: a fixed 0..1 value per block (Java long arithmetic)."""
    m = (1 << 64) - 1
    h = ((x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)) & m
    h ^= h >> 13
    h = (h * 0x5bd1e995) & m
    h ^= h >> 15
    return ((h >> 8) & 0xFFFF) / 65536.0


def dissolving_south() -> tuple[set, list[tuple[int, int, int, str, str]]]:
    """BeginningSanctuaryBuilder.buildDissolvingSouth: (plaza rim cells it removes, blocks it puts as (x, y from the
    plaza, z, block, shape full / bottom / top / stairs_east / stairs_west)); rim slabs replace their rim block."""
    r, removed, out = 11, set(), []
    for dx in range(-7, 8):
        for dz in range(6, r + 1):
            d = math.hypot(dx, dz)
            if abs(dx) <= 1 or d < r - 0.8 or d > r + 0.35:
                continue
            c = crumble(dx, 64, dz, 1)
            if c < 0.28:
                removed.add((dx, dz))
            elif c < 0.55:
                out.append((dx, 0, dz, "polished_deepslate", "bottom"))
    for z in range(r, SOUTH_STUB_END + 1):
        t = max(0, z - (r + 2)) / (SOUTH_STUB_END - (r + 2))
        for side in (-1, 0, 1):
            centre = side == 0
            keep = 1.0 - 0.85 * t if centre else 1.0 - 1.35 * t
            if crumble(side, 64, z, 2) >= keep:
                continue
            slab = crumble(side, 64, z, 3) < t * 0.9
            lamp = (z - r) % 7 == 3
            if centre:
                out.append((side, 0, z, "sea_lantern" if lamp and not slab else "smooth_quartz", "bottom" if slab else "full"))
                if not slab and crumble(0, 63, z, 4) < 1.0 - t:
                    out.append((side, -1, z, "polished_deepslate", "top"))
            else:
                out.append((side, 0, z, "polished_deepslate", "bottom" if slab else "full"))
    for i, (x, y, z) in enumerate(FRAGMENTS):
        k = i % 4
        if k == 0:
            out.append((x, y, z, "polished_deepslate", "full" if i < 5 else "bottom"))
        elif k == 1:
            out.append((x, y, z, "smooth_quartz", "bottom"))
        elif k == 2:
            out.append((x, y, z, "smooth_quartz", "full") if i < 5 else (x, y, z, "polished_deepslate", "top"))
        else:
            out.append((x, y, z, "smooth_quartz", "stairs_east" if i % 8 == 3 else "stairs_west"))
    return removed, out


def sanctuary(name: str, gates: dict[str, str], statues: bool, beginning: bool = False, south: str = "stub") -> BScene:
    """BeginningSanctuaryBuilder.buildSanctuary, top layer: plaza, altar, plinths (the Sifting statue always standing),
    bridges, platforms, gates; south "stub" (no gate: the south quadrant dissolving into the void, dissolving_south) or
    "gate" (the old layout-1 Sift gate on its platform)."""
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
        if statue == SIFTING_STANDS:
            s.statue_of((x, Y + 2, z), statue, "south")
        elif statues:
            s.statue_of((x, Y + 2, z), statue, "north")
    for step in range(11, 33):
        lamp = (step - 11) % 7 == 3
        for side in (-1, 0, 1):
            f = ("sea_lantern" if lamp else "smooth_quartz") if side == 0 else "polished_deepslate"
            arms = ((side, -step), (side, step), (step, side), (-step, side)) if south == "gate" else ((side, -step), (step, side), (-step, side))
            for cx, cz in arms:
                s.put((cx, Y, cz), f)
    if south != "gate":
        removed, pieces = dissolving_south()
        for x, z in removed:
            s.put((x, Y, z), None)
        models = {"full": "{b}", "bottom": "{b}_slab", "top": "{b}_slab_top", "stairs_east": "{b}_stairs", "stairs_west": "{b}_stairs"}
        for x, y, z, block, shape in pieces:
            model = models[shape].format(b=block) if block != "sea_lantern" else block
            s.put((x, Y + y, z), model, turn=2 if shape == "stairs_west" else 0)
    for card, (origin, axis, frame, key, deck, trim) in GATES.items():
        if card == "south" and south != "gate":
            continue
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


# ---- the engraved sanctuary (front old-book page): BeginningSanctuaryBuilder's blocks drawn as line and hatching ----
CLOUDS = [(-22, -20, -18, 5, 3), (20, -21, -22, 6, 3), (-24, -19, 16, 5, 4), (22, -20, 20, 6, 3), (0, -22, -24, 5, 3),
          (0, -22, 24, 5, 3), (-26, -21, 0, 4, 5), (26, -21, 0, 4, 5), (-14, -22, -46, 5, 4), (14, -22, -46, 5, 4),
          (-10, -19, -68, 5, 3), (10, -19, -68, 5, 3)]   # buildClouds clusters: x, y (CLOUD_Y 44 from the plaza), z, rx, rz
# a material's tone on top faces (0 bare paper .. 4 dense cross-hatch); side faces add 1 or 2
ENGRAVE_TONE = {"quartz": 0, "calcite": 1, "deep": 3, "lamp": 0, "emerald": 2, "amethyst": 2, "qbrick": 0, "cquartz": 1,
                "accent": 2, "plinth": 1, "frame": 1, "corner": 2, "keystone": 0, "deck": 1, "trim": 2, "pcorner": 3,
                "cloud": 0, "tiles": 3, "statue": 1}


def sanctuary_boxes(gates: dict[str, str], south: str = "stub") -> list[tuple]:
    """computeSanctuaryLayout as boxes (x0, y0, z0, x1, y1, z1, material, kind, rune face): kind block, slab, portal
    (an open gate's pane) or void (a dark gate's empty opening, drawn as shadow)."""
    out: dict = {}

    def put(x, y, z, m, rune=None):
        out[(x, y, z)] = (x, y, z, x + 1, y + 1, z + 1, m, "block", rune)
    r = 11
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            d = math.hypot(dx, dz)
            if d > r + 0.35:
                continue
            if d >= r - 0.8:
                m = "deep"
            elif dx == 0 or dz == 0:
                m = "lamp" if 5 in (abs(dx), abs(dz)) else "quartz"
            elif abs(d - 8.0) < 0.75:
                m = "calcite"
            else:
                m = "quartz"
            put(dx, Y, dz, m)
            if d <= r - 1.5:
                put(dx, Y - 1, dz, "deep")
            if d <= 5.2:
                put(dx, Y - 2, dz, "tiles")
    put(0, Y - 3, 0, "amethyst")
    put(0, Y - 4, 0, "lamp")
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            corner = abs(dx) == 1 and abs(dz) == 1
            put(dx, Y + 1, dz, "amethyst" if corner else ("emerald" if dx == dz == 0 else "qbrick"))
    put(0, Y + 2, 0, "cquartz")
    for x, z in ((2, 0), (-2, 0), (0, 2), (0, -2)):
        put(x, Y, z, "emerald")
    for _, x, z, face, _, _ in PLINTHS:
        put(x, Y, z, "accent")
        put(x, Y + 1, z, "plinth", face)
    extra = []
    for step in range(11, 33):
        lamp = (step - 11) % 7 == 3
        for side in (-1, 0, 1):
            m = ("lamp" if lamp else "quartz") if side == 0 else "deep"
            arms = ((side, -step), (side, step), (step, side), (-step, side)) if south == "gate" else ((side, -step), (step, side), (-step, side))
            for cx, cz in arms:
                put(cx, Y, cz, m)
                if side == 0:
                    extra.append((cx, Y - 0.5, cz, cx + 1, Y, cz + 1, "deep", "slab", None))
    if south != "gate":
        removed, pieces = dissolving_south()
        for x, z in removed:
            out.pop((x, Y, z), None)
        for x, y, z, block, shape in pieces:
            m = {"polished_deepslate": "deep", "smooth_quartz": "quartz", "sea_lantern": "lamp"}[block]
            yy = Y + y
            if shape == "full":
                put(x, yy, z, m)
                continue
            out.pop((x, yy, z), None)
            if shape == "top":
                extra.append((x, yy + 0.5, z, x + 1, yy + 1, z + 1, m, "slab", None))
            else:
                extra.append((x, yy, z, x + 1, yy + 0.5, z + 1, m, "slab", None))
            if shape == "stairs_east":
                extra.append((x + 0.5, yy + 0.5, z, x + 1, yy + 1, z + 1, m, "slab", None))
            elif shape == "stairs_west":
                extra.append((x, yy + 0.5, z, x + 0.5, yy + 1, z + 1, m, "slab", None))
        for statue, x, z, *_ in PLINTHS:
            if statue == SIFTING_STANDS:
                extra.append((x + 0.2, Y + 2, z + 0.2, x + 0.8, Y + 2.95, z + 0.8, "statue", "slab", None))
                extra.append((x + 0.3, Y + 2.95, z + 0.3, x + 0.7, Y + 3.4, z + 0.7, "statue", "slab", None))
    for card, (origin, axis, frame, key, deck, trim) in GATES.items():
        if card == "south" and south != "gate":
            continue
        sx, sz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[card]
        cx, cz = 36 * sx, 36 * sz
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                edge, corner = 4 in (abs(dx), abs(dz)), abs(dx) == 4 and abs(dz) == 4
                put(cx + dx, Y, cz + dz, "pcorner" if corner else ("trim" if edge else ("lamp" if dx == dz == 0 else "deck")))
                if abs(dx) <= 3 and abs(dz) <= 3:
                    put(cx + dx, Y - 1, cz + dz, "deep")
        state = gates.get(card, "dark")
        face = {"north": "south", "south": "north", "east": "west", "west": "east"}[card]
        at = (lambda u, v: (origin[0] + u, Y + 1 + v, origin[1])) if axis == "x" else (lambda u, v: (origin[0], Y + 1 + v, origin[1] + u))
        for u, v in RUNE_SLOTS:
            corner = u in (0, 4) and v in (0, 4)
            put(*at(u, v), "corner" if corner else "frame", face if state != "dark" else None)
        for u, v in KEYSTONES:
            put(*at(u, v), "keystone")
        x0, y0, z0 = at(1, 1)
        if axis == "x":
            extra.append((x0, y0, z0 + 0.375, x0 + 3, y0 + 3, z0 + 0.625, card, "portal" if state == "open" else "void", None))
        else:
            extra.append((x0 + 0.375, y0, z0, x0 + 0.625, y0 + 3, z0 + 3, card, "portal" if state == "open" else "void", None))
    for cx, cy, cz, rx, rz in CLOUDS:
        for dx in range(-rx, rx + 1):
            for dz in range(-rz, rz + 1):
                n = dx * dx / (rx * rx) + dz * dz / (rz * rz)
                if n <= 1.0:
                    put(cx + dx, cy, cz + dz, "cloud")
                    if n <= 0.35:
                        put(cx + dx, cy + 1, cz + dz, "cloud")
    return list(out.values()) + extra


EDGE_GROUP = {"calcite": "quartz"}   # materials drawn as one surface (the calcite ring is hatched, not outlined)
GATE_MATS = {"frame", "corner", "keystone", "north", "east", "west", "south"}
_NORMALS = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}


def _hatch_defs(ink: str) -> str:
    """Hatch patterns by tone: tops ruled along the page, walls ruled upright, darker tones crossed."""
    out = []
    for kind, ang in (("t", 0), ("s", 90)):
        for tone, (gap, cross) in {1: (4.6, False), 2: (3.2, False), 3: (3.0, True), 4: (2.3, True), 5: (1.7, True)}.items():
            w = 0.75 if tone < 5 else 0.9
            out.append(f'<pattern id="{kind}{tone}" width="{gap}" height="{gap}" patternUnits="userSpaceOnUse" patternTransform="rotate({ang})">'
                       f'<rect width="{gap}" height="{gap}" fill="#fff"/><line x1="0" y1="{gap / 2}" x2="{gap}" y2="{gap / 2}" stroke="{ink}" stroke-width="{w}"/></pattern>')
            if cross:
                out.append(f'<pattern id="{kind}{tone}x" width="{gap * 1.2}" height="{gap * 1.2}" patternUnits="userSpaceOnUse" patternTransform="rotate({ang + 55})">'
                           f'<line x1="0" y1="{gap * 0.6}" x2="{gap * 1.2}" y2="{gap * 0.6}" stroke="{ink}" stroke-width="{w * 0.85}"/></pattern>')
    return "".join(out)


def engraved_sanctuary(gates: dict[str, str] | None = None, south: str = "stub", yaw: float = 40.0, pitch: float = 38.0, width: float = 790.0,
                       ink: str = "rgb(58,40,26)", out: Path | None = None) -> Path:
    """The sanctuary as an old-book engraving (SVG): an orthographic bird's-eye from the south-south-west, every visible
    face hatched by its tone and lit side, outlines only where a surface or material ends, lit runes as notches on the
    open gate, the open gate's pane white with rays, the dark gates' openings in shadow, the real clouds below."""
    gates = gates if gates is not None else {"north": "open"}
    boxes = sanctuary_boxes(gates, south)
    cells = {(int(b[0]), int(b[1]), int(b[2])): b for b in boxes if b[7] == "block"}
    f, t = math.radians(yaw), math.radians(pitch)
    view = (-math.sin(f) * math.cos(t), math.sin(t), math.cos(f) * math.cos(t))

    def proj(p):
        x, y, z = p
        xr = x * math.cos(f) + z * math.sin(f)
        zr = -x * math.sin(f) + z * math.cos(f)
        return xr, zr * math.sin(t) - y * math.cos(t)

    def depth(p):
        return p[0] * view[0] + p[1] * view[1] + p[2] * view[2]

    faces = []   # (depth, polygon world points, fill, edges [(a, b)], extra svg)
    for b in boxes:
        x0, y0, z0, x1, y1, z1, mat, kind, rune = b
        cell = (int(x0), int(y0), int(z0))
        dz = depth(((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2))
        for name, n in _NORMALS.items():
            if n[0] * view[0] + n[1] * view[1] + n[2] * view[2] <= 0.02:
                continue
            if kind == "block" and (cell[0] + n[0], cell[1] + n[1], cell[2] + n[2]) in cells \
                    and cells[(cell[0] + n[0], cell[1] + n[1], cell[2] + n[2])][7] == "block":
                continue
            ax = [i for i in range(3) if n[i] == 0]
            lo, hi = [x0, y0, z0], [x1, y1, z1]
            base = [hi[i] if n[i] > 0 else lo[i] for i in range(3)]

            def corner(a_hi, b_hi, base=base, ax=ax, lo=lo, hi=hi):
                p = list(base)
                p[ax[0]] = hi[ax[0]] if a_hi else lo[ax[0]]
                p[ax[1]] = hi[ax[1]] if b_hi else lo[ax[1]]
                return tuple(p)
            poly = [corner(0, 0), corner(1, 0), corner(1, 1), corner(0, 1)]
            if kind == "portal":
                fill = "#fff"
            elif kind == "void":
                fill = "url(#s5)|url(#s5x)"
            else:
                tone = ENGRAVE_TONE[mat]
                if name != "up":
                    k = (n[0] * view[0] + n[2] * view[2]) / math.hypot(view[0], view[2])
                    tone += 1 if k > 0.7 else 2
                tone = min(tone, 1 if mat == "cloud" else 4)
                kk = "t" if name == "up" else "s"
                fill = "#fff" if tone == 0 else (f"url(#{kk}{tone})" + (f"|url(#{kk}{tone}x)" if tone >= 3 else ""))
            edges = []
            for (ai, side), (pa, pb) in (((0, 0), (poly[0], poly[3])), ((0, 1), (poly[1], poly[2])),
                                          ((1, 0), (poly[0], poly[1])), ((1, 1), (poly[3], poly[2]))):
                if kind == "block":
                    e = [0, 0, 0]
                    e[ax[ai]] = 1 if side else -1
                    nb = (cell[0] + e[0], cell[1] + e[1], cell[2] + e[2])
                    over = (nb[0] + n[0], nb[1] + n[1], nb[2] + n[2])
                    o = cells.get(over)
                    nbb = cells.get(nb)
                    if nbb and EDGE_GROUP.get(nbb[6], nbb[6]) == EDGE_GROUP.get(mat, mat) and not (o and o[7] == "block"):
                        continue
                edges.append((pa, pb))
            extra = ""
            if rune == name:
                c = [sum(p[i] for p in poly) / 4 for i in range(3)]
                notch = [tuple(c[i] + (p[i] - c[i]) * 0.36 for i in range(3)) for p in poly]
                extra = ("notch", notch)
            faces.append((dz + (0.001 if kind in ("portal", "void") else 0), poly, fill, edges, extra, mat))
    faces.sort(key=lambda q: q[0])
    pts = [proj(p) for q in faces if q[5] != "cloud" for p in q[1]]
    minx, maxx = min(p[0] for p in pts), max(p[0] for p in pts)
    miny, maxy = min(p[1] for p in pts), max(p[1] for p in pts)
    pad = 6.0
    sc = (width - 2 * pad) / (maxx - minx)
    h = (maxy - miny) * sc + 2 * pad
    lo_x, hi_x, lo_y, hi_y = minx - pad / sc, maxx + pad / sc, miny - pad / sc, maxy + pad / sc
    cut = set()
    for i, (cx, cy, cz, rx, rz) in enumerate(CLOUDS):
        ends = [proj((cx + a, cy + b, cz + c)) for a in (-rx, rx + 1) for b in (0, 2) for c in (-rz, rz + 1)]
        if min(e[0] for e in ends) < lo_x or max(e[0] for e in ends) > hi_x or min(e[1] for e in ends) < lo_y or max(e[1] for e in ends) > hi_y:
            cut.add(i)

    def in_cut(poly):
        x, y, z = (sum(p[k] for p in poly) / 4 for k in range(3))
        return any(abs(x - cx) <= rx + 1 and abs(z - cz) <= rz + 1 and cy <= y <= cy + 2 for i, (cx, cy, cz, rx, rz) in enumerate(CLOUDS) if i in cut)
    faces = [q for q in faces if q[5] != "cloud" or not in_cut(q[1])]

    def xy(p):
        u, v = proj(p)
        return (u - minx) * sc + pad, (v - miny) * sc + pad

    def path(poly):
        return "M" + " L".join(f"{a:.1f},{b:.1f}" for a, b in (xy(p) for p in poly)) + "Z"
    body = []
    # the open gate's rays, behind everything
    ox, oy = xy((0.5, Y + 3.5, -36.5))
    rnd = random.Random(7)
    for i in range(46):
        a = math.pi * (0.98 + 1.04 * i / 45)
        r0 = sc * rnd.uniform(3.3, 3.9)
        r1 = r0 + sc * rnd.uniform(2.0, 5.5) * (0.6 if abs(math.sin(a)) < 0.25 else 1.0)
        dash = "" if i % 3 else ' stroke-dasharray="5 3"'
        body.append(f'<line x1="{ox + r0 * math.cos(a):.1f}" y1="{oy + r0 * math.sin(a) * 0.8:.1f}" x2="{ox + r1 * math.cos(a):.1f}"'
                    f' y2="{oy + r1 * math.sin(a) * 0.8:.1f}" stroke="{ink}" stroke-width="1.1"{dash}/>')
    for _, poly, fill, edges, extra, mat in faces:
        d = path(poly)
        for k, fl in enumerate(fill.split("|")):
            stroke = f' stroke="{fl}" stroke-width="0.7"' if k == 0 else ""
            body.append(f'<path d="{d}" fill="{fl}"{stroke}/>')
        for pa, pb in edges:
            (a1, b1), (a2, b2) = xy(pa), xy(pb)
            body.append(f'<line x1="{a1:.1f}" y1="{b1:.1f}" x2="{a2:.1f}" y2="{b2:.1f}" stroke="{ink}" stroke-width="{1.5 if mat in GATE_MATS else (0.8 if mat == "cloud" else 1.1)}" stroke-linecap="round"/>')
        if extra:
            body.append(f'<path d="{path(extra[1])}" fill="#fff" stroke="{ink}" stroke-width="0.8"/>')
    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{width:.0f}" height="{h:.0f}" viewBox="0 0 {width:.0f} {h:.0f}" style="overflow:visible">'
           f'<defs>{_hatch_defs(ink)}</defs>{"".join(body)}</svg>')
    out = out or REPO / "build/posters/renders_tunic/bg_sanctuary_engraved.svg"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(svg, encoding="utf-8")
    return out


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
    names = set(sys.argv[1:])
    if not names or "bg_sanctuary_engraved" in names:
        print("bg_sanctuary_engraved", engraved_sanctuary())
        names.discard("bg_sanctuary_engraved")
        if not names and len(sys.argv) > 1:
            sys.exit(0)
    for k, p in render(names or None).items():
        print(k, p)
