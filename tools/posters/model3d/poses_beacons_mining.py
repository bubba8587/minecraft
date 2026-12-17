#!/usr/bin/env python3
# dte:A3
"""Beacons and Mining field-guide renders (specs/posters.md "Field guides"; specs/reworked-beacons.md,
specs/reworked-mining.md): a sky beacon on a full 4-layer iron pyramid with its beam (vanilla's beacon model and
beacon_beam texture), a paired beacon underground (a floor beacon on its pyramid, an upside-down beacon under the roof
on a pyramid built upside down, vanilla's model turned x 180 as HangingBeacon's blockstate does, the beam between),
and a beacon hung under a single block; gold ore and stone as single blocks.

  python3 tools/posters/model3d/poses_beacons_mining.py [name ...]   # -> build/posters/renders_tunic/bm_*.png
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
from block_model import block_model_spec  # noqa: E402
from poses_lava_fishing import _run, project, quad, shrink  # noqa: E402
from poses_soulfire import Atlas, _frame, _part, cube, humanoid_parts  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402

OUT_RAW = REPO / "build/posters/renders_raw"
OUT_TUNIC = REPO / "build/posters/renders_tunic"


# ---------- blocks ----------

def model_block(atlas: Atlas, key: str, models: list[str], x: int, y: int, z: int, hanging: bool = False) -> list[dict]:
    """A vanilla block model at block (x, y, z) (y up); hanging: turned x 180 about its centre (beacon.json, upside_down)."""
    spec = block_model_spec(key, models)
    im = Image.open(io.BytesIO(base64.b64decode(spec["texture"].split(",", 1)[1]))).convert("RGBA")
    du, dv = atlas.add(key, im)
    out = []
    for q in spec["parts"]["root"]["boxes"][0]["quads"]:
        pts, n = q["p"], q["n"]
        if hanging:
            pts = [[p[0], -16 - p[1], -p[2]] for p in pts]
            n = [n[0], -n[1], -n[2]]
        pts = [[p[0] + 16 * x, p[1] + 24 - 16 * y, p[2] + 16 * z] for p in pts]
        out.append({"p": pts, "n": n, "uv": [q["uv"][0] + du, q["uv"][1] + dv, q["uv"][2] + du, q["uv"][3] + dv]})
    return out


def beam(atlas: Atlas, x: int, z: int, y0: float, y1: float, r: float = 0.2) -> list[dict]:
    """The beacon beam's inner column (BeaconRenderer: radius 0.2, beacon_beam.png), full-bright, from y0 to y1 (blocks)."""
    tex = vanilla_jar.open_image("textures/entity/beacon/beacon_beam.png").convert("RGBA")
    tex = tex.crop((0, 0, tex.width, tex.width)).resize((16, 16), Image.NEAREST)
    cx, cz, s = 16 * x, 16 * z, 16 * r
    top, bot = 24 - 16 * y1, 24 - 16 * y0
    out = []
    for (ax, az), (bx, bz), n in (((-s, -s), (s, -s), (0, 0, -1)), ((s, s), (-s, s), (0, 0, 1)),
                                  ((-s, s), (-s, -s), (-1, 0, 0)), ((s, -s), (s, s), (1, 0, 0))):
        out.append(quad(atlas, "beam", tex, [(cx + ax, top, cz + az), (cx + bx, top, cz + bz), (cx + bx, bot, cz + bz),
                                              (cx + ax, bot, cz + az)], n, glow=True, uv=(0, 0, 16, 16)))
    return out


def pyramid(atlas: Atlas, block: str, layers: int, top_y: int, down: bool = True) -> list[dict]:
    """A beacon pyramid of full blocks under (down) or over a beacon at top_y: layer k is (2k+1) square."""
    tex = _frame(f"textures/block/{block}.png")
    out = []
    for k in range(1, layers + 1):
        y = top_y - k if down else top_y + k
        for x in range(-k, k + 1):
            for z in range(-k, k + 1):
                out += cube(atlas, block, tex, x, y, z)
    return out


# ---------- the scenes ----------

def sky() -> tuple[dict, list]:
    """A full 4-layer iron pyramid, the beacon on top, its beam going up."""
    a = Atlas()
    q = pyramid(a, "iron_block", 4, 4)
    q += model_block(a, "beacon", ["beacon"], 0, 4, 0)
    q += beam(a, 0, 0, 5, 16)
    marks = [(16 * (4.5 - j), 24 - 16 * j - 8, -16 * (4.5 - j)) for j in range(4)]
    return a.spec("bm_sky", {"world": _part("world", None, (0, 0, 0), q)}), marks


def pair() -> tuple[dict, list]:
    """A paired beacon in a dug-out room, cut open at the front: a 2-layer pyramid on the floor with its beacon, an
    upside-down beacon under a 2-layer pyramid hung from the roof, the beam between them; a player for scale."""
    a = Atlas()
    deep = _frame("textures/block/deepslate.png")
    stone = _frame("textures/block/stone.png")
    q: list[dict] = []
    xs, zs = range(-7, 8), range(-2, 4)
    roof = 11
    for x in xs:
        for z in zs:
            q += cube(a, "deep", deep, x, -1, z)
            q += cube(a, "stone", stone, x, roof, z)
        for y in range(0, roof):
            q += cube(a, "deep" if y < 4 else "stone", deep if y < 4 else stone, x, y, 3)
    q += pyramid(a, "iron_block", 2, 2)
    q += model_block(a, "beacon", ["beacon"], 0, 2, 0)
    q += pyramid(a, "iron_block", 2, 8, down=False)
    q += model_block(a, "beacon_up", ["beacon"], 0, 8, 0, hanging=True)
    q += beam(a, 0, 0, 3, 8)
    parts = {"world": _part("world", None, (0, 0, 0), q)}
    parts.update(humanoid_parts(a, "steve", "textures/entity/player/wide/steve.png", "p_", player=True, at=(16 * 4.5, 0, -16)))
    parts["p_root"]["rotation"] = [0.0, -0.5, 0.0]
    marks = [(16 * 7.5, 24 - 16 * y, -16 * 2.5) for y in (-1, 0, 2, 3, 8, 9, 11, 12)]
    return a.spec("bm_pair", parts), marks


def hang() -> tuple[dict, list]:
    """A beacon placed against the underside of a block: it hangs upside down."""
    a = Atlas()
    q = cube(a, "stone", _frame("textures/block/stone.png"), 0, 1, 0)
    q += model_block(a, "beacon_up", ["beacon"], 0, 0, 0, hanging=True)
    return a.spec("bm_hang", {"world": _part("world", None, (0, 0, 0), q)}), []


def solid(name: str, block: str) -> tuple[dict, list]:
    """One full block."""
    a = Atlas()
    return a.spec(name, {"world": _part("world", None, (0, 0, 0), cube(a, block, _frame(f"textures/block/{block}.png"), 0, 0, 0))}), []


def jobs() -> list[tuple[dict, dict, list]]:
    out = []
    spec, marks = shrink(*sky(), k=0.45)
    out.append((spec, dict(yawDeg=-32, pitchDeg=22, distance=190, target=[0, 12, 0], fovDeg=34, pose={}), marks))
    spec, marks = shrink(*pair(), k=0.3)
    out.append((spec, dict(yawDeg=-24, pitchDeg=8, distance=170, target=[0, 43, 0], fovDeg=44,
                           pose={"p_head": {"xRot": -0.15}}), marks))
    blk = dict(yawDeg=35, pitchDeg=24, distance=120, target=[0, 8, 0], fovDeg=22, pose={})
    out.append((hang()[0], {**blk, "target": [0, 8, 0]}, []))
    one = dict(yawDeg=35, pitchDeg=28, distance=120, target=[0, 16, 0], fovDeg=14, pose={})
    for b in ("gold_ore", "stone"):
        out.append((solid(f"bm_{b}", b)[0], one, []))
    return out


def render(only: set[str] | None = None, size: int = 1400) -> dict[str, Path]:
    """Render, crop and filter; each scene's marks (model points) are projected and saved beside it as bm_*.json."""
    import json
    OUT_RAW.mkdir(parents=True, exist_ok=True)
    OUT_TUNIC.mkdir(parents=True, exist_ok=True)
    todo = [(s, c, m) for s, c, m in jobs() if not only or s["name"] in only]
    batch = [{"name": s["name"], "modelSpec": s, "glow": 1.0, "width": size, "height": size, "shadowAlpha": 0.0, **c} for s, c, _ in todo]
    images = _run(batch, size)
    out = {}
    for spec, cam, marks in todo:
        name = spec["name"]
        im = images[name]
        bbox = im.getbbox()
        pad = 24
        box = (max(0, bbox[0] - pad), max(0, bbox[1] - pad), min(size, bbox[2] + pad), min(size, bbox[3] + pad))
        raw = OUT_RAW / f"{name}.png"
        im.crop(box).save(raw)
        dst = OUT_TUNIC / f"{name}.png"
        apply_tunic_filter(raw, dst, outline_size=7, halftone_spacing=7, bloom=True)
        pts = [project(cam, size, p) for p in marks]
        (OUT_TUNIC / f"{name}.json").write_text(json.dumps({"size": [box[2] - box[0], box[3] - box[1]],
                                                             "marks": [[x - box[0], y - box[1]] for x, y in pts]}))
        out[name] = dst
    return out


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
