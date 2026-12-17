#!/usr/bin/env python3
# dte:A3
"""Creepers and Drowned field-guide renders (specs/posters.md "Field guides"): vanilla's CreeperModel (26.4 source) in
the mod's biome skins (specs/creepers/biome-skins.md), its carried block where CreeperCarriedBlockLayer puts it, and
the drowned (vanilla humanoid mesh, outer layer) in the poses specs/drowned/ gives it: lurking upright with its eyes
0.12 above the surface, sunk and crouched when stared at, dragging a player held by the ankles (HOLD_FORWARD 0.72,
HOLD_UP 1.2), swimming flat at a boat's hull. Water is drawn see-through over a second render of the same scene.

  python3 tools/posters/model3d/poses_creepers_drowned.py [name ...]   # -> build/posters/renders_tunic/cd_*.png
"""
from __future__ import annotations

import copy
import math
import sys
import tempfile
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
import poses_undead as pu  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402

SKINS = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures/entity/creeper/biome"
RAW, TUNIC = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"

# vanilla tints: plains grass (colormap 0.8/0.4), default foliage, default water
GRASS = (145, 189, 89)
FOLIAGE = (72, 181, 24)
WATER = (63, 118, 228)
KEY = (255, 0, 255)

# drowned arms: AnimationUtils.animateZombieArms, not aggressive (-PI / 2.25, yRot 0.1)
ARMS = -math.pi / 2.25
pu.KINDS["steve"] = ("player/wide/steve", None, False, True, 1.0)
pu.POSES.update({
    "lurk": dict(head=(0.0, 0.0, 0.0), body=0.0, right_arm=(ARMS, -0.1, 0.0), left_arm=(ARMS, 0.1, 0.0),
                 right_leg=(0.12, 0.0, 0.0), left_leg=(-0.12, 0.0, 0.0)),
    # walking backwards into deep water: legs mid-stride
    "drag": dict(head=(0.1, 0.0, 0.0), body=0.0, right_arm=(ARMS - 0.08, -0.1, 0.0), left_arm=(ARMS - 0.08, 0.1, 0.0),
                 right_leg=(0.42, 0.0, 0.0), left_leg=(-0.42, 0.0, 0.0)),
    # HumanoidModel crouching (body 0.5, legs back 4, head down 4.2, body and arms down 3.2); zombie arms set after it
    "crouch": dict(head=(0.2, 0.0, 0.0), body=0.5, right_arm=(ARMS, -0.1, 0.0), left_arm=(ARMS, 0.1, 0.0),
                   right_leg=(0.0, 0.0, 0.0), left_leg=(0.0, 0.0, 0.0)),
    # a held victim keeps a standing pose (HeldVictimPoseMixin: not drawn sitting)
    "held": dict(head=(-0.25, 0.0, 0.0), body=0.0, right_arm=(-0.35, 0.0, 0.35), left_arm=(-0.2, 0.0, -0.4),
                 right_leg=(0.1, 0.0, 0.03), left_leg=(-0.1, 0.0, -0.03)),
    # a sneaking player (HumanoidModel crouching: body 0.5, arms +0.4)
    "sneak": dict(head=(0.25, 0.0, 0.0), body=0.5, right_arm=(0.4, 0.0, 0.05), left_arm=(0.4, 0.0, -0.05),
                  right_leg=(0.0, 0.0, 0.0), left_leg=(0.0, 0.0, 0.0)),
    # the player standing at the edge, back turned to the water
    "stand": dict(head=(0.15, 0.0, 0.0), body=0.0, right_arm=(0.1, 0.0, 0.05), left_arm=(-0.1, 0.0, -0.05),
                  right_leg=(0.0, 0.0, 0.0), left_leg=(0.0, 0.0, 0.0)),
    # HumanoidModel isPassenger: arms -PI/5, legs -1.4137 splayed PI/10
    "riding": dict(head=(0.0, 0.0, 0.0), body=0.0, right_arm=(-math.pi / 5, 0.0, 0.05), left_arm=(-math.pi / 5, 0.0, -0.05),
                   right_leg=(-1.4137, math.pi / 10, 0.0785), left_leg=(-1.4137, -math.pi / 10, -0.0785)),
    # swimming at a victim: DrownedModel swim arms (-PI*4/5, zRot 0.15), head looking ahead (DrownedPoses -0.9)
    "swim": dict(head=(-0.9, 0.0, 0.0), body=0.0, right_arm=(-math.pi * 0.8 + 0.12, 0.0, -0.15), left_arm=(-math.pi * 0.8 - 0.12, 0.0, 0.15),
                 right_leg=(0.2, 0.0, 0.0), left_leg=(-0.2, 0.0, 0.0)),
})
for name in ("lurk", "drag", "crouch", "held", "stand", "riding", "sneak"):
    pu.PLACE[name] = ([0.0, 0.0, 0.0], [0.0, 0.0, 0.0])
# DrownedPoses.lieDown in water: tipped 85 degrees forward, the body at the bottom of its box
pu.PLACE["swim"] = ([0.0, 16.0, 4.8], [math.radians(85.0), 0.0, 0.0])


def tex(name: str, tint: tuple[int, int, int] | None = None) -> Image.Image:
    """A vanilla block texture's first frame, tinted like the game's colormaps."""
    im = vanilla_jar.open_image(f"textures/block/{name}.png").convert("RGBA")
    im = im.crop((0, 0, im.width, im.width)).resize((16, 16), Image.NEAREST)
    if tint:
        px = im.load()
        for y in range(16):
            for x in range(16):
                r, g, b, a = px[x, y]
                px[x, y] = (r * tint[0] // 255, g * tint[1] // 255, b * tint[2] // 255, a)
    return im


def grass_side() -> Image.Image:
    side = tex("grass_block_side")
    side.alpha_composite(tex("grass_block_side_overlay", GRASS))
    return side


def flat(rgb) -> Image.Image:
    return Image.new("RGBA", (16, 16), rgb + (255,))


BLOCKS = {}


def faces(name: str) -> dict:
    """Six face textures of a full block by name."""
    if name in BLOCKS:
        return BLOCKS[name]
    if name == "grass":
        f = {"top": tex("grass_block_top", tuple(min(255, int(c * 1.45)) for c in GRASS)), "bottom": tex("dirt"), "side": grass_side()}
    elif name.endswith("_log"):
        f = {"top": tex(name + "_top"), "bottom": tex(name + "_top"), "side": tex(name)}
    elif name.endswith("_leaves"):
        t = tex(name, None if name.startswith("birch") else FOLIAGE)
        if name.startswith("birch"):
            t = tex(name, (128, 167, 85))
        f = {"top": t, "bottom": t, "side": t}
    elif name == "water":
        f = {k: flat(KEY) for k in ("top", "bottom", "side")}
    else:
        t = tex(name)
        f = {"top": t, "bottom": t, "side": t}
    BLOCKS[name] = f
    return f


def cube_quads(atlas, lo, hi, f: dict, top_frac: float = 1.0) -> list[dict]:
    """A box (viewer space: x, y down, z; lo/hi corners) with block textures on its six faces."""
    (x0, y0, z0), (x1, y1, z1) = lo, hi
    c = [(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2]
    e = [(x1 - x0) / 2, (y1 - y0) / 2, (z1 - z0) / 2]
    out = []
    # (normal, right, up, which texture)
    spec = [((0, 0, -1), (1, 0, 0), (0, -1, 0), "side"), ((0, 0, 1), (-1, 0, 0), (0, -1, 0), "side"),
            ((1, 0, 0), (0, 0, 1), (0, -1, 0), "side"), ((-1, 0, 0), (0, 0, -1), (0, -1, 0), "side"),
            ((0, -1, 0), (-1, 0, 0), (0, 0, -1), "top"), ((0, 1, 0), (1, 0, 0), (0, 0, -1), "bottom")]
    for n, r, u, which in spec:
        ox, oy = atlas(f[which])
        fc = [c[i] + n[i] * e[i] for i in range(3)]
        hr = sum(abs(r[i]) * e[i] for i in range(3))
        hu = sum(abs(u[i]) * e[i] for i in range(3))
        p = lambda sr, su: [fc[i] + sr * r[i] * hr + su * u[i] * hu for i in range(3)]  # noqa: E731
        v0 = 16 * (1 - top_frac) if which == "side" else 0
        out.append({"p": [p(-1, 1), p(1, 1), p(1, -1), p(-1, -1)], "n": list(n),
                    "uv": [ox + 0.02, oy + v0 + 0.02, ox + 15.98, oy + 15.98]})
    return out


class World(pu.Scene):
    """A Scene with full blocks by name (tinted like the game), creepers and fluid-height water."""

    def _atlas(self, im: Image.Image) -> tuple[int, int]:
        slots = self.__dict__.setdefault("_slots", {})
        if id(im) not in slots:
            slots[id(im)] = super()._atlas(im)
        return slots[id(im)]

    def cube(self, name: str, cell, height: float = 1.0) -> None:
        if name == "water":  # gathered, then drawn last as one see-through volume over whatever is in it
            self.__dict__.setdefault("_water", {})[tuple(cell)] = height
            return
        cx, cy, cz = cell
        lo = (-16 * cx - 8, 24 - 16 * (cy + height), 16 * cz - 8)
        hi = (-16 * cx + 8, 24 - 16 * cy, 16 * cz + 8)
        self.parts["root"]["boxes"].append({"quads": cube_quads(self._atlas, lo, hi, faces(name), height)})

    def water(self, x: float, z: float, y0: int, surface: int = 3) -> None:
        """Water from y0 up to its surface block's 8/9 height (a source block's fluid height)."""
        for y in range(y0, surface):
            self.cube("water", (x, y, z), 8 / 9 if y == surface - 1 else 1.0)

    def anchors(self, lo, hi) -> None:
        """Small cubes at the corners of a box round the scene, so every pass of it crops to the same frame."""
        self.__dict__["_box"] = (lo, hi)

    def _anchor_quads(self) -> list[dict]:
        (x0, y0, z0), (x1, y1, z1) = self._box
        out = []
        for x in (x0, x1):
            for y in (y0, y1):
                for z in (z0, z1):
                    vx, vy, vz = -16 * x, 24 - 16 * y, 16 * z
                    out += cube_quads(self._atlas, (vx - 1.5, vy - 1.5, vz - 1.5), (vx + 1.5, vy + 1.5, vz + 1.5), faces("stone"))
        return out

    def spec(self, mode: str = "dry") -> dict:
        """dry: the scene; wet: with its water as key-coloured blocks; anchors: the corner cubes alone."""
        if "_box" in self.__dict__:
            self.parts["anchors"] = {"name": "anchors", "parent": None, "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0],
                                     "boxes": [{"quads": self._anchor_quads()}]}
        if mode == "anchors":
            keep = {"root": dict(self.parts["root"], boxes=[]), "anchors": self.parts["anchors"]}
            full = self.parts
            self.parts = keep
            out = copy.deepcopy(super().spec())
            self.parts = full
            return out
        self.parts.pop("water", None)
        cells = self.__dict__.get("_water", {})
        if cells and mode == "wet":
            quads = []
            # outward normal in viewer space -> the neighbouring cell's offset in world cells
            step = {(0, 0, -1): (0, 0, -1), (0, 0, 1): (0, 0, 1), (1, 0, 0): (-1, 0, 0), (-1, 0, 0): (1, 0, 0),
                    (0, -1, 0): (0, 1, 0), (0, 1, 0): (0, -1, 0)}
            for (cx, cy, cz), h in cells.items():
                lo = (-16 * cx - 8, 24 - 16 * (cy + h), 16 * cz - 8)
                hi = (-16 * cx + 8, 24 - 16 * cy, 16 * cz + 8)
                for q in cube_quads(self._atlas, lo, hi, faces("water"), h):
                    d = step[tuple(q["n"])]
                    if (cx + d[0], cy + d[1], cz + d[2]) not in cells:
                        quads.append(q)
            self.parts["water"] = {"name": "water", "parent": None, "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0],
                                   "boxes": [{"quads": quads}]}
        return copy.deepcopy(super().spec())

    def column(self, name: str, x: float, z: float, y0: int, y1: int) -> None:
        for y in range(y0, y1):
            self.cube(name, (x, y, z))

    def creeper(self, skin: str, cell=(0, 0, 0), yaw: float = 0.0, head=(0.0, 0.0), legs: float = 0.0,
                carry: str | None = None, swell: float = 0.0) -> None:
        """CreeperModel: head and body pivots at 6, legs at 18; the walk swing as setupAnim's (1.4 x speed);
        carry: CreeperCarriedBlockLayer's block, 0.55 scale, 0.08 above the head's top, turning with the head."""
        path = SKINS / f"{skin}.png" if skin != "vanilla" else None
        sheet = (Image.open(path) if path else vanilla_jar.open_image("textures/entity/creeper/creeper.png")).convert("RGBA")
        ox, oy = self._atlas(sheet)
        self.n += 1
        k = f"c{self.n}"
        sx = 1.0 + swell * 0.4
        sy = 1.0 + swell * 0.1
        self.parts[f"{k}_cell"] = {"name": f"{k}_cell", "parent": "root", "offset": [-16.0 * cell[0], -16.0 * cell[1], 16.0 * cell[2]],
                                   "rotation": [0.0, yaw, 0.0], "boxes": []}

        def box(uv, origin, size):
            return {"uv": [uv[0] + ox, uv[1] + oy], "origin": [origin[0] * sx, origin[1] * sy, origin[2] * sx],
                    "size": [size[0] * sx, size[1] * sy, size[2] * sx], "uv_size": list(size)}

        def part(name, pivot, rot, boxes):
            self.parts[f"{k}_{name}"] = {"name": f"{k}_{name}", "parent": f"{k}_cell",
                                         "offset": [pivot[0] * sx, 24 - (24 - pivot[1]) * sy, pivot[2] * sx], "rotation": list(rot),
                                         "boxes": boxes}
        part("head", (0, 6, 0), (head[1], head[0], 0.0), [box((0, 0), (-4, -8, -4), (8, 8, 8))])
        part("body", (0, 6, 0), (0, 0, 0), [box((16, 16), (-4, 0, -2), (8, 12, 4))])
        swing = 1.4 * legs
        for name, pv, s in (("rhl", (-2, 18, 4), 1), ("lhl", (2, 18, 4), -1), ("rfl", (-2, 18, -4), -1), ("lfl", (2, 18, -4), 1)):
            part(name, pv, (s * swing, 0, 0), [box((0, 16), (-2, 0, -2), (4, 6, 4))])
        if carry:
            s = 0.55 * 16
            top = -8 - 0.08 * 16
            q = cube_quads(self._atlas, (-s / 2, top - s, -s / 2), (s / 2, top, s / 2), faces(carry))
            self.parts[f"{k}_head"]["boxes"].append({"quads": q})


BOAT_PARTS = [  # BoatModel.addCommonParts: (uv, box origin, size, pivot, rotation)
    ((0, 0), (-14, -9, -3), (28, 16, 3), (0, 3, 1), (math.pi / 2, 0, 0)),
    ((0, 19), (-13, -7, -1), (18, 6, 2), (-15, 4, 4), (0, math.pi * 1.5, 0)),
    ((0, 27), (-8, -7, -1), (16, 6, 2), (15, 4, 0), (0, math.pi / 2, 0)),
    ((0, 35), (-14, -7, -1), (28, 6, 2), (0, 4, -9), (0, math.pi, 0)),
    ((0, 43), (-14, -7, -1), (28, 6, 2), (0, 4, 9), (0, 0, 0)),
]


def add_boat(s: "World", cell, yaw: float = 0.0) -> None:
    """An oak boat (BoatModel, entity/boat/oak.png): AbstractBoatRenderer lifts the model 0.375 and turns it 90 degrees."""
    ox, oy = s._atlas(vanilla_jar.open_image("textures/entity/boat/oak.png").convert("RGBA"))
    s.n += 1
    k = f"b{s.n}"
    s.parts[f"{k}_cell"] = {"name": f"{k}_cell", "parent": "root", "offset": [-16.0 * cell[0], -16.0 * cell[1], 16.0 * cell[2]],
                            "rotation": [0.0, yaw + math.pi / 2, 0.0], "boxes": []}
    for i, (uv, o, size, pv, rot) in enumerate(BOAT_PARTS):
        s.parts[f"{k}_{i}"] = {"name": f"{k}_{i}", "parent": f"{k}_cell", "offset": [pv[0], 18 + pv[1], pv[2]], "rotation": list(rot),
                               "boxes": [{"uv": [uv[0] + ox, uv[1] + oy], "origin": list(o), "size": list(size)}]}


def boat() -> World:
    """A player rowing over deep water, a drowned swimming flat at the hull (the hunt's posture: lying in water)."""
    s = World("cd_boat")
    s.anchors((-1.6, -3.0, -4.6), (2.6, 5.0, 4.6))
    for z in range(-3, 4):
        for x in (0, 1):
            top = -1 + (1 if abs(z) == 3 else 0)
            s.column("sand" if abs(z) > 2 else "gravel", x, z, -2, top)
            s.water(x, z, top)
    add_boat(s, (0, 2.78, 0), yaw=0.0)
    s.mob("steve", "riding", (0, 2.45, 0.1), yaw=0.0)
    s.mob("drowned", "swim", (0, 1.15, 1.25), yaw=0.0)
    return s


# ---------- the scenes ----------

def creeper_card() -> World:
    s = World("cd_creeper")
    s.creeper("plains", head=(-0.35, 0.05))
    return s


def peek(hidden: bool) -> World:
    """A birch trunk, a birch creeper behind it: half-hidden, its middle 0.12 past the trunk's edge (HALF_HIDE_INSET),
    or hidden, 0.27 behind it (HIDDEN_DEPTH); seen from the player's eyes straight down the line."""
    s = World("cd_hidden" if hidden else "cd_peek")
    for x in (-1, 0, 1):
        for z in (0, 1, 2):
            s.cube("grass", (x, -1, z))
    s.column("birch_log", 0, 0, 0, 4)
    edge = -0.5  # screen right of the trunk is world -X
    mid = edge - 0.12 if not hidden else edge + 0.27
    s.creeper("birch", cell=(mid, 0, 1.6), yaw=0.0, head=(0.0, 0.0))
    return s


def carry() -> World:
    s = World("cd_carry")
    s.creeper("plains", yaw=0.0, head=(0.15, 0.1), legs=0.5, carry="grass")
    return s


def pillar() -> World:
    """Open ground: a 2-high pillar of two grass blocks dug from the far side (the two dents behind it), the creeper
    peeking from its stand cell 1.4 behind."""
    s = World("cd_pillar")
    dents = {(-1, 3), (1, 3)}
    for x in range(-2, 3):
        for z in range(-1, 5):
            if (x, z) in dents:
                s.cube("dirt", (x, -2, z))
            else:
                s.cube("grass", (x, -1, z))
    s.cube("grass", (0, 0, 0))
    s.cube("grass", (0, 1, 0))
    s.creeper("plains", cell=(-0.62, 0, 1.4), yaw=0.0, head=(0.0, 0.0))
    return s


def shore(sunk: bool) -> World:
    """A beach in cross-section, along +Z out to sea: sand bank (top at y 3), a 1-deep step, the 2-deep lurk spot,
    then deep water. The player at the edge, back to the water; the drowned upright in the lurk spot, eyes 0.12 above
    the surface (2.89: water's 8/9 height), or sunk and crouched with its head 0.1 under."""
    s = World("cd_sunk" if sunk else "cd_lurk")
    s.anchors((-1.6, -4.0, -5.6), (2.6, 6.0, 6.6))
    floor = {-4: 3, -3: 3, -2: 3, -1: 2, 0: 1, 1: 1, 2: -1, 3: -1, 4: -2, 5: -2}
    for z, top in floor.items():
        for x in (0, 1):
            s.column("sand", x, z, -3, top)
            if top < 3:
                s.water(x, z, top)
    s.mob("steve", "stand", (0, 3, -2.6), yaw=math.pi)
    if sunk:
        s.mob("drowned", "crouch", (0, 1.1, 0.6), yaw=0.0)
        _crouch(s)
    else:
        s.mob("drowned", "lurk", (0, 2.889 + 0.12 - 1.74, 0.6), yaw=0.0)
    return s


def _crouch(s: World) -> None:
    k = f"m{s.n}"
    s.parts[f"{k}_head"]["offset"][1] += 4.2
    for p in ("body", "right_arm", "left_arm"):
        s.parts[f"{k}_{p}"]["offset"][1] += 3.2
    for p in ("right_leg", "left_leg"):
        s.parts[f"{k}_{p}"]["offset"][2] += 4.0


def drag() -> World:
    """Dragging: the drowned upright on the sloping floor, facing the shore, stepping backwards to deep water; the
    player held by the ankles, soles at its hands (0.72 in front, 1.2 above its feet), still standing."""
    s = World("cd_drag")
    s.anchors((-1.6, -5.0, -5.6), (2.6, 4.0, 4.6))
    floor = {-4: 3, -3: 1, -2: 0, -1: -1, 0: -2, 1: -2, 2: -3, 3: -3}
    for z, top in floor.items():
        for x in (0, 1):
            s.column("sand" if top > -2 else "gravel", x, z, -4, top)
            s.water(x, z, top)
    dz, dy = 0.7, -2.0
    s.mob("drowned", "drag", (0, dy, dz), yaw=0.0)
    s.mob("steve", "held", (0, dy + 1.2, dz - 0.72), yaw=0.0)
    return s


SECTION_CAM = dict(yawDeg=64, pitchDeg=10, ortho=True, orthoScale=110, target=[0, 16, 0])


def scenes() -> list[tuple[World, dict]]:
    card = dict(yawDeg=-32, pitchDeg=12, distance=78, target=[0, 12, 0], fovDeg=26)
    out = [
        (creeper_card(), card),
        (carry(), dict(yawDeg=-58, pitchDeg=10, distance=86, target=[0, 16, 0], fovDeg=26)),
        (pillar(), dict(yawDeg=-50, pitchDeg=34, distance=140, target=[0, 4, -22], fovDeg=60)),
    ]
    peek_cam = dict(yawDeg=0, pitchDeg=3, ortho=True, orthoScale=40, target=[0, 30, 10])
    out += [(peek(False), peek_cam), (peek(True), peek_cam)]
    out.append((single_drowned(), card))
    out.append((sneaker(), card))
    out.append((hiss(), card))
    return out


def sneaker() -> World:
    s = World("cd_sneak")
    s.mob("steve", "sneak", yaw=0.0)
    _crouch(s)
    return s


def hiss() -> World:
    """Swelling: CreeperRenderer.scale at most of the way through the hiss (x 1 + 0.4f wide, 1 + 0.1f tall)."""
    s = World("cd_hiss")
    s.creeper("plains", head=(0.0, 0.0), swell=0.8)
    return s


def single_drowned() -> World:
    s = World("cd_drowned")
    s.mob("drowned", "lurk", yaw=0.0)
    return s


SECTIONS = [(lambda: shore(False), SECTION_CAM), (lambda: shore(True), SECTION_CAM),
            (boat, dict(SECTION_CAM, target=[0, 16, 0])), (drag, dict(SECTION_CAM, target=[0, 0, 0]))]


def compose(name: str) -> Path:
    """The dry pass with the wet pass's water laid over it (see-through over things, deep blue over nothing), the
    anchors cut out, cropped, then printed like every render (tunic_filter)."""
    dry = Image.open(RAW / f"{name}.png").convert("RGBA")
    wet = Image.open(RAW / f"{name}__wet.png").convert("RGBA")
    anc = Image.open(RAW / f"{name}__anchors.png").convert("RGBA")
    if not (dry.size == wet.size == anc.size):
        raise RuntimeError(f"{name}: passes cropped differently ({dry.size}, {wet.size}, {anc.size})")
    pd, pw, pa = dry.load(), wet.load(), anc.load()
    for y in range(dry.height):
        for x in range(dry.width):
            if pa[x, y][3] > 0:
                pd[x, y] = (0, 0, 0, 0)
                continue
            r, g, b, a = pw[x, y]
            if a < 128 or not (r > g * 1.5 + 30 and b > g * 1.5 + 30):
                continue
            k = min(1.0, (r + b) / 2 / 255)
            wr, wg, wb = (min(255, int(c * (0.45 + 0.6 * k))) for c in WATER)
            cr, cg, cb, ca = pd[x, y]
            if ca < 128:
                pd[x, y] = (wr, wg, wb, 255)
            else:
                pd[x, y] = (int(cr * 0.55 + wr * 0.45), int(cg * 0.55 + wg * 0.45), int(cb * 0.55 + wb * 0.45), 255)
    bbox = dry.getbbox()
    pad = 20
    dry = dry.crop((max(0, bbox[0] - pad), max(0, bbox[1] - pad), min(dry.width, bbox[2] + pad), min(dry.height, bbox[3] + pad)))
    dry.save(RAW / f"{name}.png")
    for k in ("wet", "anchors"):
        (RAW / f"{name}__{k}.png").unlink()
    return apply_tunic_filter(RAW / f"{name}.png", TUNIC / f"{name}.png", outline_size=7, halftone_spacing=7, bloom=False)


def render(only: set[str] | None = None) -> dict[str, Path]:
    done = {}
    jobs = []
    for sc, cam in scenes():
        if not only or sc.name in only:
            jobs.append({"name": sc.name, "modelSpec": sc.spec(), "pose": {}, "glow": 0.0, **cam})
    if jobs:
        done |= render_golem_batch(jobs, RAW, TUNIC, size=1024)
    sections = [(b(), c) for b, c in SECTIONS]
    sections = [(sc, c) for sc, c in sections if not only or sc.name in only]
    jobs = [{"name": sc.name + suffix, "modelSpec": sc.spec(mode), "pose": {}, "glow": 0.0, **cam}
            for sc, cam in sections for suffix, mode in (("", "dry"), ("__wet", "wet"), ("__anchors", "anchors"))]
    if jobs:
        with tempfile.TemporaryDirectory() as tmp:
            render_golem_batch(jobs, RAW, Path(tmp), size=2000)
        for sc, _ in sections:
            done[sc.name] = compose(sc.name)
    return done


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
