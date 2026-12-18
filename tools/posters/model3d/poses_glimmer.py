#!/usr/bin/env python3
# dte:A3,C8
"""The Glimmer's field-guide renders (specs/posters.md "Field guides"; specs/world-tweaks/glimmer.md): vanilla's
AllayModel.createBodyLayer (26.4) under the Glimmer's four stage textures (pale while moving, brighter with each light
step) and under the vanilla Allay's own, posed as AllayModel.setupAnim holds them (hovering: wings tipped 0.436 and
swept pi/4, arms out 0.436; flying: body forward pi/4, wings flat); a cave lit only by a settled Glimmer's light block
(level 15, one level lost a block, vanilla's lightmap curve: poses_fabricators.FScene), the owner standing still in it.

  python3 tools/posters/model3d/poses_glimmer.py [name ...]   # -> build/posters/renders_tunic/gl_*.png
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
import poses_creepers_drowned  # noqa: E402,F401  (registers the "steve" kind and the "stand" pose)
import poses_fabricators as pf  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

GLIMMER_TEX = REPO / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures/entity/glimmer"
pf.EMIT["light"] = 15   # the Glimmer's Blocks.LIGHT at its third step

# AllayModel.setupAnim: (body xRot, wing xRot, wing sweep, arm zRot)
HOVER = (0.0, 0.43633232, math.pi / 4 - 0.14, 0.43633232)
FLY = (math.pi / 4, 0.0, math.pi / 4 - 0.30, 0.43633232)


def allay_parts(s: pf.FScene, key: str, tex: Image.Image, offset, yaw: float, pose=HOVER, head_pitch: float = 0.0,
                head_yaw: float = 0.0) -> None:
    """AllayModel.createBodyLayer at offset (model space), turned yaw, in pose (HOVER or FLY)."""
    ox, oy = s._atlas(tex)
    body_x, wing_x, sweep, arm_z = pose

    def box(uv, origin, size, g=0.0):
        return {"uv": [uv[0] + ox, uv[1] + oy], "origin": [origin[i] - g for i in range(3)],
                "size": [max(0.02, size[i] + 2 * g) for i in range(3)], "uv_size": list(size)}
    s._part(f"{key}_at", "root", list(offset), [0.0, yaw, 0.0], [])
    s._part(f"{key}_root", f"{key}_at", [0.0, 23.5, 0.0], [0.0, 0.0, 0.0], [])
    s._part(f"{key}_head", f"{key}_root", [0.0, -3.99, 0.0], [head_pitch, head_yaw, 0.0], [box((0, 0), (-2.5, -5, -2.5), (5, 5, 5))])
    s._part(f"{key}_body", f"{key}_root", [0.0, -4.0, 0.0], [body_x, 0.0, 0.0],
            [box((0, 10), (-1.5, 0, -1), (3, 4, 2)), box((0, 16), (-1.5, 0, -1), (3, 5, 2), -0.2)])
    s._part(f"{key}_rarm", f"{key}_body", [-1.75, 0.5, 0.0], [0.0, 0.0, arm_z], [box((23, 0), (-0.75, -0.5, -1), (1, 4, 2), -0.01)])
    s._part(f"{key}_larm", f"{key}_body", [1.75, 0.5, 0.0], [0.0, 0.0, -arm_z], [box((23, 6), (-0.25, -0.5, -1), (1, 4, 2), -0.01)])
    s._part(f"{key}_rwing", f"{key}_body", [-0.5, 0.0, 0.6], [wing_x, -sweep, 0.0], [box((16, 14), (0, 1, 0), (0, 5, 8))])
    s._part(f"{key}_lwing", f"{key}_body", [0.5, 0.0, 0.6], [wing_x, sweep, 0.0], [box((16, 14), (0, 1, 0), (0, 5, 8))])


def stage(n: int) -> Image.Image:
    return Image.open(GLIMMER_TEX / f"glimmer_stage{n}.png").convert("RGBA")


def lone(name: str, tex: Image.Image, pose=HOVER, yaw: float = 0.0) -> pf.FScene:
    s = pf.FScene(name, {})
    allay_parts(s, "g", tex, (0.0, 0.0, 0.0), yaw, pose)
    return s


def _h(x, y, z, salt=0) -> float:
    return pf._h(x, y, z, salt)


def cave_cells() -> tuple[dict, tuple, tuple]:
    """A natural stone cave room, cut open at the front: (cells, the Glimmer's spot, the owner's cell). Only rock within
    two blocks of the air is kept, so the cut edge reads as a ragged cave wall."""
    spot, owner = (-1, 2, -5), (1, 0, -3)

    def floor(x, z):
        if abs(x - owner[0]) <= 1 and abs(z - owner[2]) <= 1:
            return 0
        n = math.sin(x * 0.7 + 1.3) + math.cos(z * 0.9 - 0.4) + 0.6 * math.sin((x + z) * 0.5)
        return -1 if n < -1.1 else (1 if n > 1.5 and z < -6 else 0)

    def air(x, y, z):
        room = ((x + 0.5) / 11.0) ** 2 + ((y - 0.6) / 4.6) ** 2 + ((z + 4.5) / 8.0) ** 2 < 1.0 and y >= floor(x, z)
        tunnel = -17 <= x <= -9 and 0 <= y <= 2 and abs((z + 11.0) - 0.45 * (x + 11)) < 1.4
        return room or tunnel

    open_ = {(x, y, z) for x in range(-18, 13) for y in range(-3, 9) for z in range(-16, 3) if air(x, y, z)}
    cells = {}
    for x in range(-19, 14):
        for z in range(-17, 3):
            for y in range(-3, 9):
                if (x, y, z) in open_:
                    continue
                if not any((x + dx, y + dy, z + dz) in open_ for dx in (-2, -1, 0, 1, 2) for dy in (-2, -1, 0, 1, 2)
                           for dz in (-2, -1, 0, 1, 2)):
                    continue
                r = _h(x, y, z, 1)
                if y < -1:
                    name = "deepslate"
                elif r < 0.05:
                    name = "coal_ore"
                elif r < 0.075:
                    name = "iron_ore"
                elif r < 0.20:
                    name = "andesite"
                elif r < 0.27:
                    name = "tuff"
                elif r < 0.31:
                    name = "diorite"
                elif r < 0.40 and (x, y + 1, z) in open_:
                    name = "gravel"
                else:
                    name = "stone"
                cells[(x, y, z)] = (name, {})
    cells[spot] = ("light", {"level": "15", "waterlogged": "false"})
    return cells, spot, owner


def cave() -> pf.FScene:
    cells, spot, owner = cave_cells()
    # cut away: the front rows and the ceiling over the near half, so the room reads from outside; cut faces stay dark
    s = pf.FScene("gl_cave", cells, floor=0.04, cut=lambda x, y, z: z > 0 or (y >= 4 and z > -8), section=0.07)
    s.build()
    # the owner, standing still in the light it gives (an entity's light is its own block's: the brighter of feet and head)
    level = max(s.light.get(owner, 0), s.light.get((owner[0], owner[1] + 1, owner[2]), 0))
    k = s.bright(level)
    s.mob("steve", "stand", owner, yaw=math.radians(-35))
    im, at = s.images[-1]
    r, g, b, a = im.split()
    s.images[-1] = (Image.merge("RGBA", (*(ch.point(lambda v: int(v * k)) for ch in (r, g, b)), a)), at)
    # settled on its spot: centred in the light block, looking at its owner (a full-bright entity, as the renderer draws it)
    x, y, z = spot
    allay_parts(s, "gl", stage(3), (-16.0 * x, -16.0 * y - 5.0, 16.0 * z), math.radians(150), HOVER, head_pitch=0.2)
    return s


CAMERAS = {
    "gl_cave": dict(eye=(2.2, 2.9, 1.6), target=(-0.6, 1.5, -4.6), fov=56, size=(1800, 1500), scale=0.25),
}
SCENES = {"gl_cave": cave}

LONE = {
    "gl_allay": (lambda: lone("gl_allay", vanilla_jar.open_image("textures/entity/allay/allay.png").convert("RGBA"), HOVER, math.radians(-30)), -30),
    "gl_stage0": (lambda: lone("gl_stage0", stage(0), HOVER, math.radians(-30)), -30),
    "gl_stage1": (lambda: lone("gl_stage1", stage(1), HOVER, math.radians(-30)), -30),
    "gl_stage2": (lambda: lone("gl_stage2", stage(2), HOVER, math.radians(-30)), -30),
    "gl_stage3": (lambda: lone("gl_stage3", stage(3), HOVER, math.radians(-30)), -30),
    "gl_fly": (lambda: lone("gl_fly", stage(0), FLY, math.radians(-75)), 0),
}


def project(name: str, pt) -> tuple[float, float]:
    """Where a game point lands in an uncropped cave render (its pixels)."""
    saved = pf.CAMERAS.get(name)
    pf.CAMERAS[name] = CAMERAS[name]
    try:
        return pf.project(name, pt)
    finally:
        if saved is None:
            pf.CAMERAS.pop(name)
        else:
            pf.CAMERAS[name] = saved


def render(only: set[str] | None = None) -> dict:
    from tunic_filter import apply_tunic_filter
    out_raw, out_tunic = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
    out_raw.mkdir(parents=True, exist_ok=True)
    out_tunic.mkdir(parents=True, exist_ok=True)
    done = {}
    for name, cam in CAMERAS.items():
        if only and name not in only:
            continue
        spec = SCENES[name]().spec()
        s = cam["scale"]
        look = [cam["target"][i] - cam["eye"][i] for i in range(3)]
        ln = math.sqrt(sum(v * v for v in look))
        look = [v / ln for v in look]
        layers = pf._layers(spec, cam["eye"], look, False)
        e, t = pf._world(cam["eye"], s), pf._world(cam["target"], s)
        d = [e[i] - t[i] for i in range(3)]
        dist = math.sqrt(sum(v * v for v in d))
        view = dict(yawDeg=math.degrees(math.atan2(d[0], d[2])), pitchDeg=math.degrees(math.asin(d[1] / dist)), distance=dist,
                    target=t, width=cam["size"][0], height=cam["size"][1], shadowAlpha=0.0, glow=1.0, pose={}, fovDeg=cam["fov"])
        jobs = [{"name": f"{name}_{n}", "modelSpec": pf._scaled(layer, s), **view} for n, layer in enumerate(layers)]
        ims = pf._browser(jobs)
        im = Image.new("RGBA", tuple(cam["size"]), (0, 0, 0, 0))
        for n in range(len(jobs)):
            im.alpha_composite(ims[f"{name}_{n}"])
        raw = out_raw / f"{name}.png"
        im.save(raw)
        apply_tunic_filter(raw, out_tunic / f"{name}.png", outline_size=3, halftone_spacing=5, bloom=False)
        done[name] = out_tunic / f"{name}.png"
    jobs = []
    for name, (make, yaw) in LONE.items():
        if only and name not in only:
            continue
        jobs.append({"name": name, "modelSpec": make().spec(), "pose": {}, "glow": 1.0, "yawDeg": 0, "pitchDeg": 12,
                     "distance": 120, "target": [0, 5.5, 0], "fovDeg": 9})
    if jobs:
        done |= render_golem_batch(jobs, out_raw, out_tunic, size=700)
    return done


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
