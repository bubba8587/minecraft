#!/usr/bin/env python3
# dte:A3
"""Wither Captain field-guide renders (specs/posters.md "Field guides"): the poses are the game's own numbers at one
moment (vanilla HumanoidModel at rest with his sword; CaptainPose's summoning pose), and the summoning scene puts the
Soulfire Blazes where CaptainTuning puts them, at the captain's 1.1 scale.

  python3 tools/posters/model3d/poses_wither_captain.py     # -> build/posters/renders_tunic/wither_captain_*.png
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

from render_bosses import build_soulfire_blaze_spec, build_wither_captain_spec  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

SCALE = 1.1                     # the captain's scale attribute
S = 16.0 / SCALE                # captain model pixels per block


def idle_pose(t: float = 0.0) -> dict:
    """HumanoidModel at rest holding his sword (ArmPose.ITEM: xRot * 0.5 - pi/10), vanilla's arm bob at ageInTicks t."""
    bob_z = math.cos(t * 0.09) * 0.05 + 0.05
    bob_x = math.sin(t * 0.067) * 0.05
    return {
        "head": {"xRot": 0.06, "yRot": 0.22},
        "right_arm": {"xRot": -math.pi / 10 + bob_x, "zRot": bob_z},
        "left_arm": {"xRot": -bob_x, "zRot": -bob_z},
        "right_leg": {}, "left_leg": {},
    }


def summoning_pose(t: float = 0.0) -> dict:
    """CaptainPose.apply at summoning 1."""
    return {
        "head": {"xRot": -0.55 + 0.04 * math.sin(t * 0.05)},
        "right_arm": {"xRot": 0.05 + 0.04 * math.sin(t * 0.07 + 0.8), "yRot": 1.55, "zRot": 1.25 + 0.15 * math.sin(t * 0.12 + 0.8)},
        "left_arm": {"xRot": 0.05 + 0.04 * math.sin(t * 0.07), "zRot": -(1.25 + 0.15 * math.sin(t * 0.12))},
        "right_leg": {}, "left_leg": {},
    }


def _img(uri: str) -> Image.Image:
    return Image.open(io.BytesIO(base64.b64decode(uri.split(",", 1)[1]))).convert("RGBA")


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def summoning_scene(blazes: list[tuple[float, float, float]]) -> dict:
    """The captain with Soulfire Blazes at (out, up, around-angle) blocks from his feet."""
    spec = copy.deepcopy(build_wither_captain_spec())
    blaze = build_soulfire_blaze_spec()
    cap = _img(spec["texture"])
    btex = _img(blaze["texture"])
    atlas = Image.new("RGBA", (cap.width + btex.width, max(cap.height, btex.height)), (0, 0, 0, 0))
    glow = Image.new("RGBA", atlas.size, (0, 0, 0, 0))
    atlas.paste(cap, (0, 0))
    bx0 = cap.width
    atlas.paste(btex, (bx0, 0))
    glow.paste(btex, (bx0, 0))
    k = 1.0 / SCALE
    for i, (out, up, ang) in enumerate(blazes):
        pos = [math.sin(ang) * out * S, 24.0 - up * S, -math.cos(ang) * out * S]
        for name, part in blaze["parts"].items():
            p = copy.deepcopy(part)
            p["name"] = f"blaze{i}_{name}"
            p["parent"] = f"blaze{i}_{part['parent']}" if part["parent"] else "root"
            off = part["offset"]
            if part["parent"] is None:
                p["offset"] = pos
            else:
                p["offset"] = [off[0] * k, (off[1] - 24.0) * k if part["parent"] == "root" else off[1] * k, off[2] * k]
            for b in p["boxes"]:
                b["uv_size"] = list(b.get("uv_size", b["size"]))
                b["origin"] = [v * k for v in b["origin"]]
                b["size"] = [v * k for v in b["size"]]
                b["uv"] = [b["uv"][0] + bx0, b["uv"][1]]
            spec["parts"][p["name"]] = p
    spec["texture_size"] = [atlas.width, atlas.height]
    spec["texture"] = _uri(atlas)
    spec["glow_texture"] = _uri(glow)
    return spec


def jobs() -> list[dict]:
    cap = build_wither_captain_spec()
    # blazes appear 2-3.5 blocks out and 1.5 up (CaptainTuning SUMMON_RADIUS_MIN/MAX, SUMMON_HEIGHT), here two of a beat's
    scene = summoning_scene([(2.4, 1.5, math.radians(-104)), (3.0, 1.5, math.radians(112))])
    return [
        {"name": "wither_captain_idle", "modelSpec": cap, "pose": idle_pose(), "glow": 0.0,
         "yawDeg": 28, "pitchDeg": 8, "distance": 118, "target": [0, 14.0, 0], "fovDeg": 28},
        {"name": "wither_captain_summoning", "modelSpec": scene, "pose": summoning_pose(), "glow": 0.72,
         "yawDeg": 24, "pitchDeg": 14, "distance": 172, "target": [0, 4.0, 0], "fovDeg": 40},
        {"name": "wither_captain_alone", "modelSpec": cap, "pose": summoning_pose(), "glow": 0.0,
         "yawDeg": 24, "pitchDeg": 12, "distance": 116, "target": [0, 14.0, 0], "fovDeg": 28},
    ]


def render() -> dict[str, Path]:
    return render_golem_batch(jobs(), REPO / "build/posters/renders", REPO / "build/posters/renders_tunic", size=1024)


if __name__ == "__main__":
    for k, p in render().items():
        print(k, p)
