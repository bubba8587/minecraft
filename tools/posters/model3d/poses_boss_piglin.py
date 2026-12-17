#!/usr/bin/env python3
# dte:A3
"""Boss Piglin field-guide renders (specs/posters.md "Field guides"): every pose is BossPiglinModel.setupAnim's own
numbers at one moment, part positions included (the seat drop and the body's turn carrying head and arms), the cape is
BossPiglinCapeLayer's, and the throne is ThroneDesign's blocks and cushions at the boss's render scale.

  python3 tools/posters/model3d/poses_boss_piglin.py     # -> build/posters/renders_tunic/boss_piglin_*.png
"""
from __future__ import annotations

import base64
import copy
import io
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
from render_bosses import build_boss_piglin_spec  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

# BossPiglinModel / BossPiglinCapeLayer / ThroneDesign constants
HIP_Y = 17.0
SEAT_DROP = 3.0
ARM_OUT, STANCE_Z, STEP_SCALE = 0.14, 0.06, 0.5
SCALE = 1.4                      # BossPiglinRenderer render scale
S = 16.0 / SCALE                 # model pixels per block
SEAT = (1.0, 0.75, 0.98)         # ThroneDesign.seat(NORTH): the boss's feet, from the origin cell's corner
CUSHION_SEAT = (1.0, 0.25, 0.98)  # a player's 2x2 cushion square on the floor: the same sit, on top of the cushions
MIXED = ["red", "white", "yellow", "light_blue"]  # any vanilla cushions make a square


def _rot_zyx(v, x, y, z):
    """JOML Quaternionf.rotationZYX(z, y, x) applied to v: Rz * Ry * Rx."""
    px, py, pz = v
    py, pz = py * math.cos(x) - pz * math.sin(x), py * math.sin(x) + pz * math.cos(x)
    px, pz = px * math.cos(y) + pz * math.sin(y), -px * math.sin(y) + pz * math.cos(y)
    px, py = px * math.cos(z) - py * math.sin(z), px * math.sin(z) + py * math.cos(z)
    return [px, py, pz]


def anim(seat=0.0, flee=0.0, urge=0.0, cheer=0.0, t=0.0, phase=0.0, walk=0.0, head_yaw=0.0):
    """BossPiglinModel.setupAnim at one moment: (pose rotations, part offsets). Vanilla's idle arm bob is left out."""
    rot = {k: [0.0, 0.0, 0.0] for k in ("head", "body", "right_arm", "left_arm", "right_leg", "left_leg")}
    pos = {"head": [0.0, 3.0, -1.5], "body": [0.0, HIP_Y, 0.0], "right_arm": [-12.0, 4.0, 0.0], "left_arm": [12.0, 4.0, 0.0],
           "right_leg": [-5.0, HIP_Y, 0.0], "left_leg": [5.0, HIP_Y, 0.0]}
    rot["head"][1] = head_yaw
    # HumanoidModel walk swing
    rot["right_leg"][0] = math.cos(phase) * 1.4 * walk
    rot["left_leg"][0] = math.cos(phase + math.pi) * 1.4 * walk
    rot["right_arm"][0] = math.cos(phase + math.pi) * 2.0 * walk * 0.5
    rot["left_arm"][0] = math.cos(phase) * 2.0 * walk * 0.5
    walk *= 1.0 - seat
    rot["right_leg"][0] *= STEP_SCALE
    rot["left_leg"][0] *= STEP_SCALE
    rot["right_leg"][2] += STANCE_Z
    rot["left_leg"][2] -= STANCE_Z
    rot["right_arm"][0] *= 0.6
    rot["left_arm"][0] *= 0.6
    rot["right_arm"][2] += ARM_OUT + 0.12 * walk
    rot["left_arm"][2] -= ARM_OUT + 0.12 * walk
    bx = 0.1 * flee
    by = math.cos(phase) * 0.08 * walk
    bz = math.sin(phase) * 0.13 * walk
    lift = -abs(math.sin(phase)) * 0.6 * walk
    if flee > 0:
        for arm, side, off in (("right_arm", 1.0, 0.0), ("left_arm", -1.0, math.pi)):
            rot[arm] = [-1.3 + 0.45 * math.sin(phase + off), 0.0, side * (0.55 + 0.2 * math.cos(phase + off))]
        rot["head"][2] += 0.1 * math.sin(phase) * flee
    if seat > 0:
        bx = -0.08
        rot["right_leg"] = [-1.5, 0.28, 0.05]
        rot["left_leg"] = [-1.5, -0.28, -0.05]
        rot["right_arm"] = [-0.45 + 0.03 * math.sin(t * 0.05), 0.0, 0.15]
        rot["left_arm"] = [-0.45 + 0.03 * math.sin(t * 0.05), 0.0, -0.15]
        rot["head"][0] += -0.08
    if urge > 0:
        bx = 0.18
        rot["right_arm"] = [-1.55 + 0.3 * math.sin(t * 0.9), max(-0.5, min(0.5, head_yaw)), ARM_OUT]
    if cheer > 0:
        lift -= abs(math.sin(t * 0.8)) * 1.6
        wave = math.sin(t * 1.6) * 0.25
        rot["right_arm"] = [-2.7 + wave, 0.0, 0.45]
        rot["left_arm"] = [-2.7 - wave, 0.0, -0.45]
    rot["body"] = [bx, by, bz]
    pos["body"][1] += lift
    for part in ("head", "right_arm", "left_arm"):
        p = pos[part]
        r = _rot_zyx([p[0], p[1] - HIP_Y, p[2]], bx, by, bz)
        pos[part] = [r[0], HIP_Y + lift + r[1], r[2]]
        rot[part] = [rot[part][0] + bx, rot[part][1] + by, rot[part][2] + bz]
    if seat > 0:
        for part in pos:
            pos[part][1] += SEAT_DROP * seat
    # the cape: tilt back from the body, flat on the backrest when seated (and 0.8 long)
    tilt = 0.15 + 0.35 * walk + flee * (0.25 + 0.08 * math.sin(phase * 2.0))
    tilt = tilt + (0.08 - tilt) * seat
    cape = [-tilt, math.pi, 0.02 * math.sin(t * 0.1) - bz * 0.3]
    pose = {k: {"xRot": v[0], "yRot": v[1], "zRot": v[2]} for k, v in rot.items()}
    return pose, pos, cape, (0.8 if seat else 1.0)


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def piglin_spec(pos: dict, cape: list, cape_len: float, throne: bool = False, alone_cushions: bool = False,
                throne_seat: tuple[float, float, float] | None = None) -> dict:
    """The boss with the game's part positions and cape; with the throne (or a bare 2x2 cushion square) under him."""
    spec = copy.deepcopy(build_boss_piglin_spec())
    for part, p in pos.items():
        spec["parts"][part]["offset"] = p
    spec["parts"]["cape"] = {
        "name": "cape", "parent": "body", "offset": [0.0, -16.0, 9.25], "rotation": cape,
        "boxes": [{"uv": [0, 160], "origin": [-10.0, 0.0, -1.0], "size": [20.0, 20.0 * cape_len, 1.0], "uv_size": [20.0, 20.0, 1.0]}],
    }
    if throne or alone_cushions:
        _add_throne(spec, full=throne, seat=throne_seat)
    return spec


def _throne_blocks():
    """ThroneDesign.blocks(NORTH): (block model names, shelf/fence y rotation, MC cell corner)."""
    out = []
    for d in range(2):
        for a in range(2):
            out.append((["polished_blackstone_brick_slab"], 0, (a, 0, d)))
        out.append((["crimson_shelf", "crimson_shelf_unpowered"], 270, (-1, 0, d)))
        out.append((["crimson_shelf", "crimson_shelf_unpowered"], 90, (2, 0, d)))
    for y in range(3):
        out.append((["stripped_crimson_stem"], 0, (-1, y, 2)))
        out.append((["stripped_crimson_stem"], 0, (2, y, 2)))
    # fence tops, their sides rejoined to the gold blocks beside them (CampPiece.rejoinFence)
    out.append((["crimson_fence_post"], 0, (-1, 3, 2)))
    out.append((["crimson_fence_side"], 90, (-1, 3, 2)))
    out.append((["crimson_fence_post"], 0, (2, 3, 2)))
    out.append((["crimson_fence_side"], 270, (2, 3, 2)))
    for y, name in enumerate(("stripped_crimson_hyphae", "gilded_blackstone", "chiseled_polished_blackstone", "gold_block")):
        for a in range(2):
            out.append(([name], 0, (a, y, 2)))
    return out


def _yrot(p, deg):
    """A blockstate y rotation in mirrored model space."""
    x, y, z = p
    if deg == 90:
        return [z, y, -x]
    if deg == 180:
        return [-x, y, -z]
    if deg == 270:
        return [-z, y, x]
    return [x, y, z]


def _place(p, cell, seat=SEAT):
    """A block-local model point (x -8..8 mirrored, y -16..0, z -8..8) into the boss's model space."""
    cx, cy, cz = cell
    ex, ey, ez = seat
    k = 1.0 / SCALE
    return [-(cx + 0.5 - ex) * S + p[0] * k, 24.0 - (cy - ey) * S + p[1] * k, (cz + 0.5 - ez) * S + p[2] * k]


def _add_throne(spec: dict, full: bool, seat: tuple[float, float, float] | None = None) -> None:
    base = Image.open(io.BytesIO(base64.b64decode(spec["texture"].split(",", 1)[1]))).convert("RGBA")
    bw, bh = base.size
    colours = ["purple"] * 4 if full else MIXED
    seat = seat or (SEAT if full else CUSHION_SEAT)
    cushions = [vanilla_jar.open_image(f"textures/entity/cushion/{c}_cushion.png") for c in colours]
    quads, slots = [], []
    if full:
        for models, deg, cell in _throne_blocks():
            bspec = block_model_spec("throne", models)
            tex = Image.open(io.BytesIO(base64.b64decode(bspec["texture"].split(",", 1)[1]))).convert("RGBA")
            slots.append(tex)
            for q in bspec["parts"]["root"]["boxes"][0]["quads"]:
                quads.append((len(slots) - 1, q, deg, cell))
    strip_w = sum(t.width for t in slots)
    atlas = Image.new("RGBA", (bw + max(256, strip_w), max(bh, 64 + 16)), (0, 0, 0, 0))
    atlas.paste(base, (0, 0))
    for i, c in enumerate(cushions):
        atlas.paste(c, (bw + 64 * i, 0))
    offs, x = [], bw
    for t in slots:
        atlas.paste(t, (x, 64))
        offs.append(x)
        x += t.width
    boxes = []
    if quads:
        placed = []
        for slot, q, deg, cell in quads:
            pts = [_place(_yrot(p, deg), cell, seat) for p in q["p"]]
            n = _yrot(q["n"], deg)
            u0, v0, u1, v1 = q["uv"]
            placed.append({"p": pts, "n": n, "uv": [u0 + offs[slot], v0 + 64, u1 + offs[slot], v1 + 64]})
        boxes.append({"quads": placed})
    # four cushions (vanilla CushionModel: 16x4x16 on a 64x64 skin), at the boss's scale
    k = 1.0 / SCALE
    for i, (d, a) in enumerate(((0, 0), (0, 1), (1, 0), (1, 1))):
        c = _place([0.0, 0.0, 0.0], (a, 0.5 if full else 0.0, d), seat)  # the slab top (or the floor) under its middle
        boxes.append({"uv": [bw + 64 * i, 0], "origin": [c[0] - 8 * k, c[1] - 4 * k, c[2] - 8 * k],
                      "size": [16 * k, 4 * k, 16 * k], "uv_size": [16.0, 4.0, 16.0]})
    spec["parts"]["throne"] = {"name": "throne", "parent": "root", "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0],
                               "boxes": boxes}
    spec["texture_size"] = [atlas.width, atlas.height]
    spec["texture"] = _uri(atlas)
    spec["glow_texture"] = _uri(Image.new("RGBA", atlas.size, (0, 0, 0, 0)))


# The moments: seated at rest (t 0); urging with the jab level (sin 0) and his head turned 0.3 toward the fight;
# cheering at the top of a bounce (t 2); fleeing mid-stride (walk phase pi/4, full speed)
MOMENTS = {
    "boss_piglin_throne": dict(seat=1.0, t=0.0),
    "boss_piglin_urging": dict(seat=1.0, urge=1.0, t=0.0, head_yaw=0.3),
    "boss_piglin_cheering": dict(seat=1.0, cheer=1.0, t=2.0),
    "boss_piglin_fleeing": dict(flee=1.0, walk=1.0, phase=math.pi / 4),
    "boss_piglin_cushions": dict(seat=1.0, t=0.0),
    "boss_piglin_warded": dict(flee=1.0, walk=1.0, phase=math.pi / 4),
}
# warded: he has backed off his throne, which stands empty behind him (WARDED in specs/boss-piglin.md)
WARDED_SEAT = (-1.4, 0.0, -1.0)


def jobs() -> list[dict]:
    out = []
    for name, m in MOMENTS.items():
        pose, pos, cape, cape_len = anim(**m)
        seated = m.get("seat", 0) > 0
        warded = name == "boss_piglin_warded"
        spec = piglin_spec(pos, cape, cape_len, throne=(name != "boss_piglin_cushions" and seated) or warded,
                           alone_cushions=(name == "boss_piglin_cushions"), throne_seat=WARDED_SEAT if warded else None)
        cam = {"yawDeg": 30, "pitchDeg": 14, "distance": 150 if seated else 96, "target": [0, 8.0 if seated else 13.5, 4.0 if seated else 0],
               "fovDeg": 28}
        if name in ("boss_piglin_urging", "boss_piglin_cheering"):
            cam.update(distance=130, target=[0, 10.0, 3.0])
        if name == "boss_piglin_cushions":
            cam.update(distance=120, target=[0, 14.0, 4.0], pitchDeg=24)
        if warded:
            cam.update(yawDeg=-40, pitchDeg=14, distance=170, target=[-13.0, 14.0, -14.0], fovDeg=32)
        if name == "boss_piglin_fleeing":
            cam.update(yawDeg=-52, pitchDeg=8, distance=108)
        out.append({"name": name, "modelSpec": spec, "pose": pose, "glow": 0.0, **cam})
    return out


def render() -> dict[str, Path]:
    return render_golem_batch(jobs(), REPO / "build/posters/renders", REPO / "build/posters/renders_tunic", size=1024)


if __name__ == "__main__":
    for k, p in render().items():
        print(k, p)
