#!/usr/bin/env python3
# dte:A3
"""Soulfire field-guide renders (specs/posters.md "Field guides"): vanilla's pig, zombie and player from the game's own
model numbers (PigModel, HumanoidModel), burning as FlameFeatureRenderer draws it (camera-facing fire sprite layers,
soul_fire_0/1 for Soulfire, fire_0/1 for ordinary fire); the blaze before and after Soulfire Lava; soul fire, the lit
soul campfire and soul sand from the jar's block models; and a phasing player half through a stone wall over bedrock.

  python3 tools/posters/model3d/poses_soulfire.py     # -> build/posters/renders_tunic/sf_*.png, blocks_tunic/sf_*.png
"""
from __future__ import annotations

import base64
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
from render_bosses import build_soulfire_blaze_spec  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from poses_gems import _keep_largest  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402

TWEAKS = REPO / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
OUT_RAW = REPO / "build/posters/renders_raw"
OUT_TUNIC = REPO / "build/posters/renders_tunic"
OUT_BLOCKS = REPO / "build/posters/blocks_tunic"


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _frame(path: str) -> Image.Image:
    im = vanilla_jar.open_image(path).convert("RGBA")
    return im.crop((0, 0, im.width, im.width))


# ---------- atlas ----------

class Atlas:
    """Textures stacked top to bottom; glow marks the ones drawn full-bright (fire, blazes)."""

    def __init__(self) -> None:
        self.images: list[tuple[Image.Image, bool]] = []
        self.at: dict[str, tuple[int, int]] = {}
        self.h = 0

    def add(self, key: str, im: Image.Image, glow: bool = False) -> tuple[int, int]:
        if key not in self.at:
            self.at[key] = (0, self.h)
            self.images.append((im, glow))
            self.h += im.height
        return self.at[key]

    def spec(self, name: str, parts: dict) -> dict:
        w = max(im.width for im, _ in self.images)
        base = Image.new("RGBA", (w, self.h), (0, 0, 0, 0))
        glow = Image.new("RGBA", (w, self.h), (0, 0, 0, 0))
        y = 0
        for im, g in self.images:
            base.paste(im, (0, y))
            if g:
                glow.paste(im, (0, y))
            y += im.height
        return {"name": name, "texture_size": [w, self.h], "parts": parts, "texture": _uri(base), "glow_texture": _uri(glow)}


# ---------- entity boxes (CubeListBuilder box UV, mirror and inflation) ----------

def box(u: float, v: float, origin, size, g: float = 0.0, mirror: bool = False) -> list[dict]:
    """One model cube as quads, with the viewer's own box-UV layout; mirror swaps the side rects and flips u."""
    w, h, d = size
    x0, y0, z0 = (o - g for o in origin)
    x1, y1, z1 = x0 + w + 2 * g, y0 + h + 2 * g, z0 + d + 2 * g
    rects = {
        "front": (u + d, v + d, u + d + w, v + d + h), "back": (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
        "right": (u, v + d, u + d, v + d + h), "left": (u + d + w, v + d, u + 2 * d + w, v + d + h),
        "top": (u + d, v, u + d + w, v + d), "bottom": (u + d + w, v, u + d + 2 * w, v + d),
    }
    if mirror:
        rects["right"], rects["left"] = rects["left"], rects["right"]
        rects = {k: (r[2], r[1], r[0], r[3]) for k, r in rects.items()}
    faces = [
        ("front", [[x0, y0, z0], [x1, y0, z0], [x1, y1, z0], [x0, y1, z0]], [0, 0, -1]),
        ("back", [[x1, y0, z1], [x0, y0, z1], [x0, y1, z1], [x1, y1, z1]], [0, 0, 1]),
        ("right", [[x0, y0, z1], [x0, y0, z0], [x0, y1, z0], [x0, y1, z1]], [-1, 0, 0]),
        ("left", [[x1, y0, z0], [x1, y0, z1], [x1, y1, z1], [x1, y1, z0]], [1, 0, 0]),
        ("top", [[x0, y0, z1], [x1, y0, z1], [x1, y0, z0], [x0, y0, z0]], [0, -1, 0]),
        ("bottom", [[x0, y1, z0], [x1, y1, z0], [x1, y1, z1], [x0, y1, z1]], [0, 1, 0]),
    ]
    return [{"p": p, "n": n, "uv": list(rects[k])} for k, p, n in faces]


def _part(name, parent, offset, quads, rotation=(0.0, 0.0, 0.0)) -> dict:
    return {"name": name, "parent": parent, "offset": list(offset), "rotation": list(rotation), "boxes": [{"quads": quads}]}


def _shift(quads: list[dict], du: float, dv: float) -> list[dict]:
    return [{**q, "uv": [q["uv"][0] + du, q["uv"][1] + dv, q["uv"][2] + du, q["uv"][3] + dv]} for q in quads]


def pig_parts(atlas: Atlas, at: tuple[float, float, float] = (0, 0, 0)) -> dict:
    """PigModel: QuadrupedModel.createBodyMesh(6, ...) and the pig's head with its snout (64x64 pig_temperate)."""
    du, dv = atlas.add("pig", vanilla_jar.open_image("textures/entity/pig/pig_temperate.png").convert("RGBA"))
    x, y, z = at
    leg = lambda: box(0, 16, (-2, 0, -2), (4, 6, 4))  # noqa: E731
    p = {
        "pig_root": _part("pig_root", None, (x, y, z), []),
        "pig_head": _part("pig_head", "pig_root", (0, 12, -6), _shift(box(0, 0, (-4, -4, -8), (8, 8, 8)) + box(16, 16, (-2, 0, -9), (4, 3, 1)), du, dv)),
        "pig_body": _part("pig_body", "pig_root", (0, 11, 2), _shift(box(28, 8, (-5, -10, -7), (10, 16, 8)), du, dv), (math.pi / 2, 0, 0)),
    }
    for n, (lx, lz) in {"rh": (-3, 7), "lh": (3, 7), "rf": (-3, -5), "lf": (3, -5)}.items():
        p[f"pig_{n}"] = _part(f"pig_{n}", "pig_root", (lx, 18, lz), _shift(leg(), du, dv))
    return p


def humanoid_parts(atlas: Atlas, key: str, tex: str, prefix: str, player: bool, at=(0, 0, 0)) -> dict:
    """HumanoidModel.createMesh (zombie: mirrored left limbs) or the player's own left limbs and outer layers (64x64)."""
    du, dv = atlas.add(key, vanilla_jar.open_image(tex).convert("RGBA"))
    x, y, z = at
    S = lambda qs: _shift(qs, du, dv)  # noqa: E731
    head = box(0, 0, (-4, -8, -4), (8, 8, 8)) + box(32, 0, (-4, -8, -4), (8, 8, 8), 0.5)
    body = box(16, 16, (-4, 0, -2), (8, 12, 4))
    rarm = box(40, 16, (-3, -2, -2), (4, 12, 4))
    rleg = box(0, 16, (-2, 0, -2), (4, 12, 4))
    if player:
        larm = box(32, 48, (-1, -2, -2), (4, 12, 4))
        lleg = box(16, 48, (-2, 0, -2), (4, 12, 4))
        body += box(16, 32, (-4, 0, -2), (8, 12, 4), 0.25)
        rarm += box(40, 32, (-3, -2, -2), (4, 12, 4), 0.25)
        larm += box(48, 48, (-1, -2, -2), (4, 12, 4), 0.25)
        rleg += box(0, 32, (-2, 0, -2), (4, 12, 4), 0.25)
        lleg += box(0, 48, (-2, 0, -2), (4, 12, 4), 0.25)
    else:
        larm = box(40, 16, (-1, -2, -2), (4, 12, 4), mirror=True)
        lleg = box(0, 16, (-2, 0, -2), (4, 12, 4), mirror=True)
    r = f"{prefix}root"
    return {
        r: _part(r, None, (x, y, z), []),
        f"{prefix}head": _part(f"{prefix}head", r, (0, 0, 0), S(head)),
        f"{prefix}body": _part(f"{prefix}body", r, (0, 0, 0), S(body)),
        f"{prefix}right_arm": _part(f"{prefix}right_arm", r, (-5, 2, 0), S(rarm)),
        f"{prefix}left_arm": _part(f"{prefix}left_arm", r, (5, 2, 0), S(larm)),
        f"{prefix}right_leg": _part(f"{prefix}right_leg", r, (-1.9, 12, 0), S(rleg)),
        f"{prefix}left_leg": _part(f"{prefix}left_leg", r, (1.9, 12, 0), S(lleg)),
    }


# ---------- flames: FlameFeatureRenderer ----------

def _cam(yaw_deg: float, pitch_deg: float):
    """The camera's facing, right and up, in model (MC) space: world (x, y, z) is model (x, -y, -z)."""
    y, p = math.radians(yaw_deg), math.radians(pitch_deg)
    f = (math.cos(p) * math.sin(y), math.sin(p), math.cos(p) * math.cos(y))
    r = (math.cos(y), 0.0, -math.sin(y))
    u = (f[1] * r[2] - f[2] * r[1], f[2] * r[0] - f[0] * r[2], f[0] * r[1] - f[1] * r[0])
    mc = lambda v: (v[0], -v[1], -v[2])  # noqa: E731
    return mc(f), mc(r), mc(u)


def flames(atlas: Atlas, soul: bool, width: float, height: float, at, yaw: float, pitch: float, name: str) -> dict:
    """The burning layers exactly as vanilla stacks them: s = width x 1.4; quads 1.4 s tall, rising 0.45 s, each 0.9 as
    wide, alternating fire_0/fire_1 and flipping every second pair, 0.3 s toward the camera (blocks; at in model px)."""
    k = "soul_fire" if soul else "fire"
    f0 = atlas.add(f"{k}_0", _frame(f"textures/block/{k}_0.png"), glow=True)
    f1 = atlas.add(f"{k}_1", _frame(f"textures/block/{k}_1.png"), glow=True)
    fwd, right, up = _cam(yaw, pitch)
    s = width * 1.4
    h = height / s
    r, yo, zo, ss = 0.5, 0.0, 0.3 - int(h) * 0.02, 0
    feet = (at[0], at[1] + 24.0, at[2])
    quads = []
    while h > 0.0:
        du, dv = f0 if ss % 2 == 0 else f1
        u0, u1 = (du + 16, du) if (ss // 2) % 2 == 0 else (du, du + 16)

        def pt(a: float, b: float) -> list[float]:
            return [feet[i] + 16 * s * (right[i] * a + up[i] * b + fwd[i] * zo) for i in range(3)]

        quads.append({"p": [pt(-r, 1.4 - yo), pt(r, 1.4 - yo), pt(r, -yo), pt(-r, -yo)], "n": [-c for c in fwd],
                      "uv": [u0, dv, u1, dv + 16]})
        h -= 0.45
        yo -= 0.45
        r *= 0.9
        zo -= 0.03
        ss += 1
    return {name: _part(name, None, (0, 0, 0), quads)}


# ---------- blocks ----------

def _merge_block(atlas: Atlas, key: str, models: list[str], dy: float = 0.0, dx: float = 0.0, dz: float = 0.0,
                 glow: bool = False) -> list[dict]:
    """A vanilla block model (block_model.py) moved into this atlas, dx/dy/dz blocks from the origin block (up is +dy)."""
    spec = block_model_spec(key, models)
    im = Image.open(io.BytesIO(base64.b64decode(spec["texture"].split(",", 1)[1]))).convert("RGBA")
    du, dv = atlas.add(key, im, glow=glow)
    out = []
    for q in spec["parts"]["root"]["boxes"][0]["quads"]:
        p = [[c[0] + 16 * dx, c[1] - 16 * dy, c[2] + 16 * dz] for c in q["p"]]
        out.append({"p": p, "n": q["n"], "uv": [q["uv"][0] + du, q["uv"][1] + dv, q["uv"][2] + du, q["uv"][3] + dv]})
    return out


def cube(atlas: Atlas, key: str, tex: Image.Image, x: int, y: int, z: int) -> list[dict]:
    """A full block of one texture at block (x, y, z) (y up), in model space with the root at 24."""
    du, dv = atlas.add(key, tex)
    q = box(0, 0, (16 * x - 8, 8 - 16 * y, 16 * z - 8), (16, 16, 16))
    return [{"p": [f["p"][1], f["p"][0], f["p"][3], f["p"][2]], "n": f["n"], "uv": [du + 16, dv, du, dv + 16]} for f in q]


# ---------- the scenes ----------

def burning_mob(kind: str, soul: bool, yaw: float, pitch: float) -> dict:
    a = Atlas()
    if kind == "pig":
        parts = pig_parts(a)
        w, h = 0.9, 0.9
    else:
        parts = humanoid_parts(a, "zombie", "textures/entity/zombie/zombie.png", "z_", player=False)
        w, h = 0.6, 1.95
    parts.update(flames(a, soul, w, h, (0, 0, 0), yaw, pitch, "flames"))
    return a.spec(f"sf_{kind}", parts)


ZOMBIE_POSE = {  # AnimationUtils.animateZombieArms, not aggressive: xRot -pi/2.25, yRot +-0.1
    "z_right_arm": {"xRot": -math.pi / 2.25, "yRot": -0.1}, "z_left_arm": {"xRot": -math.pi / 2.25, "yRot": 0.1},
    "z_head": {"yRot": 0.25, "xRot": 0.05},
}


def blaze_spec(soul: bool) -> dict:
    spec = build_soulfire_blaze_spec()
    if not soul:
        tex = vanilla_jar.open_image("textures/entity/blaze/blaze.png").convert("RGBA")
        spec = {**spec, "name": "BlazeModel", "texture": _uri(tex), "glow_texture": _uri(tex)}
    return spec


def phasing_scene(yaw: float, pitch: float) -> dict:
    """A phasing player sinking through a stone floor, burning with Soulfire; the bedrock under it holds."""
    a = Atlas()
    stone = _frame("textures/block/stone.png")
    bedrock = _frame("textures/block/bedrock.png")
    quads: list[dict] = []
    for x in (-1, 0, 1):
        for z in (-1, 0, 1):
            quads += cube(a, "stone", stone, x, -1, z)
            quads += cube(a, "bedrock", bedrock, x, -2, z)
    parts = {"blocks": _part("blocks", None, (0, 0, 0), quads)}
    at = (0.0, 13.0, 0.0)   # feet 13 px down in the stone, 3 above the bedrock
    parts.update(humanoid_parts(a, "steve", "textures/entity/player/wide/steve.png", "p_", player=True, at=at))
    parts["p_root"]["rotation"] = [0.0, -math.radians(yaw), 0.0]
    parts.update(flames(a, True, 0.6, 1.8, at, yaw, 0.0, "flames"))  # as seen from eye level
    return a.spec("sf_phasing", parts)


SINK = {"p_right_arm": {"xRot": -0.2, "zRot": 0.12}, "p_left_arm": {"xRot": -0.2, "zRot": -0.12}, "p_head": {"xRot": 0.15}}


def soul_fire_block() -> dict:
    a = Atlas()
    quads = _merge_block(a, "soul_sand", ["soul_sand"])
    quads += _merge_block(a, "soul_fire", ["soul_fire_floor0", "soul_fire_floor1", "soul_fire_side0", "soul_fire_side_alt0"], dy=1, glow=True)
    return a.spec("sf_soul_fire", {"root": _part("root", None, (0, 24, 0), quads)})


def soul_lava_cube() -> dict:
    a = Atlas()
    lava = Image.open(TWEAKS / "block/soulfire_lava_still.png").convert("RGBA").crop((0, 0, 16, 16))
    return a.spec("sf_soul_lava", {"root": _part("root", None, (0, 0, 0), cube(a, "lava", lava, 0, 0, 0))}) | {
        "glow_texture": _uri(lava)}


def jobs() -> list[dict]:
    zy, zp = 30, 10
    py, pp = 150, 12
    blk = {"pitchDeg": 30, "distance": 120, "fovDeg": 16, "pose": {}}
    return [
        {"name": "sf_zombie_soul", "modelSpec": burning_mob("zombie", True, zy, zp), "pose": ZOMBIE_POSE, "glow": 1.0,
         "yawDeg": zy, "pitchDeg": zp, "distance": 118, "target": [0, 16.0, 0], "fovDeg": 28},
        {"name": "sf_pig_soul", "modelSpec": burning_mob("pig", True, 64, 4), "pose": {}, "glow": 1.0,
         "yawDeg": 64, "pitchDeg": 4, "distance": 90, "target": [0, 10.0, 0], "fovDeg": 24},
        {"name": "sf_pig_fire", "modelSpec": burning_mob("pig", False, 64, 4), "pose": {}, "glow": 1.0,
         "yawDeg": 64, "pitchDeg": 4, "distance": 90, "target": [0, 10.0, 0], "fovDeg": 24},
        {"name": "sf_blaze", "modelSpec": blaze_spec(False), "pose": {}, "glow": 0.72,
         "yawDeg": 24, "pitchDeg": 10, "distance": 100, "target": [0, 12.0, 0], "fovDeg": 26},
        {"name": "sf_soulfire_blaze", "modelSpec": blaze_spec(True), "pose": {}, "glow": 0.72,
         "yawDeg": 24, "pitchDeg": 10, "distance": 100, "target": [0, 12.0, 0], "fovDeg": 26},
        {"name": "sf_phasing", "modelSpec": phasing_scene(py, pp), "pose": SINK, "glow": 1.0,
         "yawDeg": py, "pitchDeg": pp, "distance": 150, "target": [0, 0.0, 0], "fovDeg": 30},
        {"name": "sf_soul_fire", "modelSpec": soul_fire_block(), "glow": 1.0, "yawDeg": 35, "target": [0, 14.0, 0], **blk,
         "distance": 150},
        {"name": "sf_soul_campfire", "modelSpec": block_model_spec("sf_soul_campfire", ["soul_campfire"]), "glow": 0.5,
         "yawDeg": 35, "target": [0, 5.0, 0], **blk},
        {"name": "sf_soul_sand", "modelSpec": block_model_spec("sf_soul_sand", ["soul_sand"]), "glow": 0.0,
         "yawDeg": 45, "target": [0, 8.0, 0], **blk},
        {"name": "sf_soul_lava", "modelSpec": soul_lava_cube(), "glow": 1.0, "yawDeg": 45, "target": [0, 8.0, 0], **blk},
    ]


BLOCK_JOBS = {"sf_soul_fire", "sf_soul_campfire", "sf_soul_sand", "sf_soul_lava"}


def render() -> dict[str, Path]:
    js = jobs()
    only = set(sys.argv[1:])
    if only:
        js = [j for j in js if j["name"] in only]
    for d in (OUT_RAW, OUT_TUNIC, OUT_BLOCKS):
        d.mkdir(parents=True, exist_ok=True)
    out = render_golem_batch(js, OUT_RAW, OUT_TUNIC, size=900)
    for n in list(out):
        if n in BLOCK_JOBS:
            apply_tunic_filter(OUT_RAW / f"{n}.png", OUT_BLOCKS / f"{n}.png", outline_size=5, halftone_spacing=7, bloom=n != "sf_soul_sand")
            (OUT_TUNIC / f"{n}.png").unlink(missing_ok=True)
            if n == "sf_soul_campfire":
                _keep_largest(OUT_BLOCKS / f"{n}.png")
            out[n] = OUT_BLOCKS / f"{n}.png"
    return out


if __name__ == "__main__":
    for k, p in render().items():
        print(k, p)
