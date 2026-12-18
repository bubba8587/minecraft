#!/usr/bin/env python3
# dte:A3
"""Sleeping Undead field-guide renders (specs/posters.md "Field guides"): sleepers as the mod draws them, the vanilla
mob model (26.4 HumanoidModel / SkeletonModel meshes, outer layers included) posed by SleeperPoses' own numbers and
placed in the block by SleeperPoses.placeInBlock; held items by ItemInHandLayer and the item models' display transforms;
floors and walls from the jar's block models.

  python3 tools/posters/model3d/poses_undead.py     # -> build/posters/renders_tunic/undead_*.png
"""
from __future__ import annotations

import base64
import io
import json
import math
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
from block_model import block_model_spec  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

# SleeperPoses.apply: head, body x, right arm, left arm, right leg, left leg (radians)
POSES = {
    "sitting": dict(head=(0.45, 0.1, 0.08), body=0.0, right_arm=(-0.55, 0.12, 0.05), left_arm=(-0.45, -0.12, -0.05),
                    right_leg=(-1.47, 0.2, 0.05), left_leg=(-1.47, -0.2, -0.05)),
    "lying": dict(head=(0.0, 0.35, 0.0), body=0.0, right_arm=(0.0, 0.0, 0.08), left_arm=(0.0, 0.0, -0.08),
                  right_leg=(0.0, 0.02, 0.03), left_leg=(0.0, -0.02, -0.03)),
    "prone": dict(head=(0.0, -0.5, 0.0), body=0.0, right_arm=(0.0, 1.57, 0.1), left_arm=(0.0, 0.0, -0.1),
                  right_leg=(0.0, 0.0, 0.08), left_leg=(0.0, 0.0, -0.06)),
    # a woken zombie at the end of its step (specs/undead/tuning.md "Zombie shamble"): the good leg landed in front,
    # the dragged leg behind, torso pitched +0.10, arms swung forward 0.35 with the fall, the head nodding after it
    "shamble": dict(head=(0.12, 0.0, 0.05), body=0.10, right_arm=(-0.35, 0.0, 0.05), left_arm=(-0.25, 0.0, -0.05),
                    right_leg=(-0.45, 0.0, 0.02), left_leg=(0.55, 0.0, -0.12)),
    "standing": dict(head=(0.0, 0.0, 0.0), body=0.0, right_arm=(0.0, 0.0, 0.05), left_arm=(0.0, 0.0, -0.05),
                     right_leg=(0.0, 0.0, 0.0), left_leg=(0.0, 0.0, 0.0)),
}

# SleeperPoses.placeInBlock in viewer model space (px, y down, feet at 24): (offset, rotation)
PLACE = {
    "sitting": ([0.0, 9.6, 1.92], [0.0, 0.0, 0.0]),
    "lying": ([0.0, 20.0, 8.0], [-math.pi / 2, 0.0, 0.0]),
    "prone": ([0.0, 20.0, 8.0], [math.pi / 2, math.pi, 0.0]),
    "shamble": ([0.0, 0.0, 0.0], [0.0, 0.0, 0.0]),
    "standing": ([0.0, 0.0, 0.0], [0.0, 0.0, 0.0]),
}

# kind: (texture, outer texture, thin limbs (skeleton mesh), custom left limbs (32,48 / 16,48), scale)
KINDS = {
    "zombie": ("zombie/zombie", None, False, False, 1.0),
    "husk": ("zombie/husk", None, False, False, 1.0625),
    "drowned": ("zombie/drowned", "zombie/drowned_outer_layer", False, True, 1.0),
    "frostbite": ("zombie/frostbite", "zombie/frostbite_outer_layer", False, True, 1.0),
    "skeleton": ("skeleton/skeleton", None, True, False, 1.0),
    "stray": ("skeleton/stray", "skeleton/stray_overlay", True, False, 1.0),
}

# item model display transforms (thirdperson_righthand): handheld, and the bow's own
HANDHELD = ([0, -90, 55], [0, 4.0, 0.5], 0.85)
BOW = ([-80, 260, -40], [-1, -2, 2.5], 0.9)


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _decode(uri: str) -> Image.Image:
    return Image.open(io.BytesIO(base64.b64decode(uri.split(",", 1)[1]))).convert("RGBA")


# ---------- 4x4 matrices (row-major, column vectors) ----------

def _mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def _t(x, y, z):
    return [[1, 0, 0, x], [0, 1, 0, y], [0, 0, 1, z], [0, 0, 0, 1]]


def _s(k):
    return [[k, 0, 0, 0], [0, k, 0, 0], [0, 0, k, 0], [0, 0, 0, 1]]


def _rx(a):
    c, s = math.cos(a), math.sin(a)
    return [[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]]


def _ry(a):
    c, s = math.cos(a), math.sin(a)
    return [[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]]


def _rz(a):
    c, s = math.cos(a), math.sin(a)
    return [[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]


def _ap(m, p):
    return [sum(m[i][k] * (p[k] if k < 3 else 1.0) for k in range(4)) for i in range(3)]


class Scene:
    """One viewer spec: block-model quads, posed humanoids and held items, on one atlas."""

    def __init__(self, name: str):
        self.name = name
        self.images: list[tuple[Image.Image, int]] = []
        self.y = 0
        self.parts: dict[str, dict] = {"root": {"name": "root", "parent": None, "offset": [0.0, 0.0, 0.0],
                                                 "rotation": [0.0, 0.0, 0.0], "boxes": []}}
        self.n = 0

    def _atlas(self, im: Image.Image) -> tuple[int, int]:
        y = self.y
        self.images.append((im, y))
        self.y += im.height
        return 0, y

    def block(self, models: list[str], cell: tuple[int, int, int]) -> None:
        """A vanilla block model in the cell whose min corner is cell - (0.5, 0, 0.5) (the sleeper's cell is 0,0,0)."""
        spec = block_model_spec("b", models)
        ox, oy = self._atlas(_decode(spec["texture"]))
        bx, by, bz = cell[0] - 0.5, cell[1], cell[2] - 0.5
        quads = []
        for q in spec["parts"]["root"]["boxes"][0]["quads"]:
            pts = [[-16 * bx - 8 + p[0], 24 - 16 * by + p[1], 16 * bz + 8 + p[2]] for p in q["p"]]
            u0, v0, u1, v1 = q["uv"]
            quads.append({"p": pts, "n": q["n"], "uv": [u0 + ox, v0 + oy, u1 + ox, v1 + oy]})
        self.parts["root"]["boxes"].append({"quads": quads})

    def mob(self, kind: str, pose: str, cell=(0, 0, 0), yaw: float = 0.0, right: str | None = None,
            left: str | None = None) -> None:
        """A sleeper (or woken mob) of kind in pose, in its cell, turned yaw radians, holding items by name."""
        tex, outer, thin, custom_left, scale = KINDS[kind]
        base = vanilla_jar.open_image(f"textures/entity/{tex}.png").convert("RGBA")
        bw, bh = base.size
        sheet = Image.new("RGBA", (bw, bh * 2), (0, 0, 0, 0))
        sheet.paste(base, (0, 0))
        if outer:
            sheet.paste(vanilla_jar.open_image(f"textures/entity/{outer}.png").convert("RGBA"), (0, bh))
        ox, oy = self._atlas(sheet)
        self.n += 1
        k = f"m{self.n}"
        off, rot = PLACE[pose]
        self.parts[f"{k}_cell"] = {"name": f"{k}_cell", "parent": "root", "offset": [-16.0 * cell[0], -16.0 * cell[1], 16.0 * cell[2]],
                                   "rotation": [0.0, yaw, 0.0], "boxes": []}
        self.parts[f"{k}_pose"] = {"name": f"{k}_pose", "parent": f"{k}_cell", "offset": off, "rotation": rot, "boxes": []}
        P = POSES[pose]
        lx, ly = (1.0, 1.0) if thin else (2.0, 2.0)

        def box(uv, origin, size, g=0.0, layer=0):
            o = [origin[i] - g for i in range(3)]
            s = [size[i] + 2 * g for i in range(3)]
            return {"uv": [uv[0] + ox, uv[1] + oy + layer * bh], "origin": [c * scale for c in o], "size": [c * scale for c in s],
                    "uv_size": list(size)}

        def layers(uv, origin, size, outer_uv=None, hat=None):
            out = [box(uv, origin, size)]
            if hat:
                out.append(box(hat, origin, size, 0.5))
            if outer:
                g = 0.25
                out.append(box(outer_uv or uv, origin, size, g, layer=1))
                if hat:
                    out.append(box(hat, origin, size, g + 0.5, layer=1))
            return out

        limb = [2.0, 12.0, 2.0] if thin else [4.0, 12.0, 4.0]
        arm_o = {"right": [-1.0, -2.0, -1.0] if thin else [-3.0, -2.0, -2.0], "left": [-1.0, -2.0, -1.0] if thin else [-1.0, -2.0, -2.0]}
        leg_o = [-1.0, 0.0, -1.0] if thin else [-2.0, 0.0, -2.0]
        left_arm_uv = (32, 48) if custom_left else (40, 16)
        left_leg_uv = (16, 48) if custom_left else (0, 16)
        # outer layers use the humanoid (thick) mesh
        geo = {
            "head": ([0.0, 0.0, 0.0], layers((0, 0), [-4.0, -8.0, -4.0], [8.0, 8.0, 8.0], hat=(32, 0))),
            "body": ([0.0, 0.0, 0.0], layers((16, 16), [-4.0, 0.0, -2.0], [8.0, 12.0, 4.0])),
            "right_arm": ([-5.0, 2.0, 0.0], [box((40, 16), arm_o["right"], limb)]),
            "left_arm": ([5.0, 2.0, 0.0], [box(left_arm_uv, arm_o["left"], limb)]),
            "right_leg": ([-2.0 if thin else -1.9, 12.0, 0.0], [box((0, 16), leg_o, limb)]),
            "left_leg": ([2.0 if thin else 1.9, 12.0, 0.0], [box(left_leg_uv, leg_o, limb)]),
        }
        if outer:
            geo["right_arm"][1].append(box((40, 16), [-3.0, -2.0, -2.0], [4.0, 12.0, 4.0], 0.25, layer=1))
            geo["left_arm"][1].append(box(left_arm_uv, [-1.0, -2.0, -2.0], [4.0, 12.0, 4.0], 0.25, layer=1))
            geo["right_leg"][1].append(box((0, 16), [-2.0, 0.0, -2.0], [4.0, 12.0, 4.0], 0.25, layer=1))
            geo["left_leg"][1].append(box(left_leg_uv, [-2.0, 0.0, -2.0], [4.0, 12.0, 4.0], 0.25, layer=1))
        for part, (pivot, boxes) in geo.items():
            r = P[part]
            rotation = [r, 0.0, 0.0] if part == "body" else list(r)
            off = [pivot[0] * scale, pivot[1] * scale + 24.0 * (1 - scale), pivot[2] * scale]
            self.parts[f"{k}_{part}"] = {"name": f"{k}_{part}", "parent": f"{k}_pose", "offset": off,
                                         "rotation": rotation, "boxes": boxes}
        for arm, item in (("right_arm", right), ("left_arm", left)):
            if item:
                self._held(f"{k}_{arm}", item, arm == "left_arm")

    def _held(self, part: str, item: str, left_hand: bool) -> None:
        """An item in hand: ItemInHandLayer's turn and offset, then the item model's thirdperson transform, as the
        generated item model's pixel cubes."""
        src = Path(item) if item.endswith(".png") else None   # a mod's own item texture, by path
        im = (Image.open(src) if src else vanilla_jar.open_image(f"textures/item/{item}.png")).convert("RGBA").crop((0, 0, 16, 16))
        ox, oy = self._atlas(im)
        rot, tr, sc = BOW if item.startswith("bow") else HANDHELD
        rx, ry, rz = (math.radians(a) for a in rot)
        tx = tr[0] / 16
        if left_hand:
            tx, ry, rz = -tx, -ry, -rz
        m = _mul(_rx(math.radians(-90)), _ry(math.radians(180)))
        m = _mul(m, _t((-1 if left_hand else 1) / 16, 2 / 16, -10 / 16))
        m = _mul(m, _t(tx, tr[1] / 16, tr[2] / 16))
        m = _mul(m, _mul(_rx(rx), _mul(_ry(ry), _rz(rz))))
        m = _mul(m, _s(sc))
        m = _mul(m, _t(-0.5, -0.5, -0.5))
        m = _mul(_s(16), m)
        quads = []
        px = im.load()
        for j in range(16):
            for i in range(16):
                if px[i, j][3] < 128:
                    continue
                x0, x1 = i / 16, (i + 1) / 16
                y0, y1 = 1 - (j + 1) / 16, 1 - j / 16
                z0, z1 = 7.5 / 16, 8.5 / 16
                faces = [
                    ([(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)]),
                    ([(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)]),
                    ([(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)]),
                    ([(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)]),
                    ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)]),
                    ([(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]),
                ]
                for f in faces:
                    pts = [_ap(m, p) for p in f]
                    a = [pts[1][c] - pts[0][c] for c in range(3)]
                    b = [pts[3][c] - pts[0][c] for c in range(3)]
                    n = [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
                    ln = math.sqrt(sum(c * c for c in n)) or 1.0
                    quads.append({"p": pts, "n": [c / ln for c in n],
                                  "uv": [ox + i + 0.2, oy + j + 0.2, ox + i + 0.8, oy + j + 0.8]})
        self.parts[part]["boxes"].append({"quads": quads})

    def spec(self) -> dict:
        w = max(im.width for im, _ in self.images)
        atlas = Image.new("RGBA", (w, max(1, self.y)), (0, 0, 0, 0))
        for im, y in self.images:
            atlas.paste(im, (0, y))
        return {"name": self.name, "texture_size": [atlas.width, atlas.height], "parts": self.parts,
                "texture": _uri(atlas), "glow_texture": _uri(Image.new("RGBA", atlas.size, (0, 0, 0, 0)))}


# ---------- the scenes ----------

# the near half of the right wall and the roof are drawn cut away above the niches, so the dead inside show
CUT_FROM_Z = -3


def splash() -> Scene:
    """A crypt hall: niches two deep in both walls with the dead lying in them (a second row above on one side),
    candles along the aisle, and the family
    vault's altar at the far end (chiseled stone bricks, three lit candles; specs/graveyards.md)."""
    s = Scene("undead_splash")
    walls = ["stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "stone_bricks", "chiseled_stone_bricks"]
    lower = {0: ("skeleton", "lying"), -2: ("zombie", "lying"), -4: ("skeleton", "prone"), -6: ("zombie", "lying")}
    lower_l = {0: ("zombie", "lying"), -2: ("skeleton", "prone"), -4: ("zombie", "prone"), -6: ("skeleton", "lying")}
    upper = {-1: ("skeleton", "lying"), -3: ("skeleton", "prone"), -5: ("zombie", "lying")}
    for z in range(-8, 2):
        for x in range(-3, 4):
            s.block(["stone_bricks" if (x * 3 + z) % 4 else "cracked_stone_bricks"], (x, -1, z))
        for side in (-1, 1):
            for y in range(0, 4):
                niche = (y == 0 and z in lower) or (side == 1 and y == 2 and z in upper)
                cut = side == 1 and y >= 1 and z >= CUT_FROM_Z
                for x in (2 * side, 3 * side):
                    if not niche and not cut:
                        s.block([walls[(x * 7 + y * 3 + z * 5) % 5]], (x, y, z))
    for x in range(-1, 2):
        for y in range(0, 4):
            s.block([walls[(x + y * 2) % 5]], (x, y, -8))
        for z in range(-8, CUT_FROM_Z):
            s.block(["stone_bricks"], (x, 4, z))
    for side, table in ((1, lower), (-1, lower_l)):
        for z, (kind, pose) in table.items():
            s.mob(kind, pose, (2 * side, 0, z), yaw=-side * math.pi / 2)
    for z, (kind, pose) in upper.items():
        if z < CUT_FROM_Z:
            s.mob(kind, pose, (2, 2, z), yaw=-math.pi / 2)
    s.block(["chiseled_stone_bricks"], (0, 0, -7))
    s.block(["candle_three_candles_lit"], (0, 1, -7))
    for x, z, n in ((-1, -1, "candle_three_candles_lit"), (1, -3, "candle_two_candles_lit"), (-1, -5, "candle_one_candle_lit"),
                    (1, -6, "candle_three_candles"), (-1, -7, "candle_two_candles_lit")):
        s.block([n], (x, 0, z))
    return s


def single(name: str, kind: str, pose: str, right: str | None = None, floor: str | None = None) -> Scene:
    s = Scene(name)
    if floor:
        s.block([floor], (0, -1, 0))
    s.mob(kind, pose, right=right)
    return s


def scenes() -> list[tuple[Scene, dict]]:
    out = []
    lying_cam = dict(yawDeg=-60, pitchDeg=30, distance=110, target=[0, 4, 0], fovDeg=26)
    out.append((single("undead_lying_skeleton", "skeleton", "lying", right="bow"), lying_cam))
    out.append((single("undead_lying_zombie", "zombie", "lying"), lying_cam))
    out.append((single("undead_prone_zombie", "zombie", "prone"), lying_cam))
    out.append((single("undead_lying_husk", "husk", "lying"), lying_cam))
    out.append((single("undead_lying_stray", "stray", "lying", right="bow"), lying_cam))
    out.append((single("undead_lying_frostbite", "frostbite", "lying"), lying_cam))
    out.append((single("undead_sitting_drowned", "drowned", "sitting", right="trident"),
                dict(yawDeg=-30, pitchDeg=16, distance=100, target=[0, 6, 0], fovDeg=26)))
    out.append((single("undead_sitting_zombie", "zombie", "sitting"),
                dict(yawDeg=-30, pitchDeg=16, distance=100, target=[0, 6, 0], fovDeg=26)))
    out.append((single("undead_woken_zombie", "zombie", "shamble"),
                dict(yawDeg=-52, pitchDeg=8, distance=110, target=[0, 15, 0], fovDeg=26)))
    out.append((single("undead_woken_husk", "husk", "shamble"),
                dict(yawDeg=-52, pitchDeg=8, distance=110, target=[0, 15, 0], fovDeg=26)))
    return out


SPLASH_CAM = dict(yawDeg=128, pitchDeg=56, distance=150, target=[-26, 4, 52], fovDeg=50)


def render(only: set[str] | None = None) -> dict[str, Path]:
    out_raw, out_tunic = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
    done = {}
    if not only or "undead_splash" in only:
        sc = splash()
        done |= render_golem_batch([{"name": sc.name, "modelSpec": sc.spec(), "pose": {}, "glow": 0.0, **SPLASH_CAM}],
                                   out_raw, out_tunic, size=1800)
    jobs = []
    for sc, cam in scenes():
        if only and sc.name not in only:
            continue
        jobs.append({"name": sc.name, "modelSpec": sc.spec(), "pose": {}, "glow": 0.0, **cam})
    if jobs:
        done |= render_golem_batch(jobs, out_raw, out_tunic, size=1024)
    return done


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
