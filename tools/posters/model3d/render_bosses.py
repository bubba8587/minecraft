#!/usr/bin/env python3
"""Render flat TUNIC-filtered 3D poses for Wither Captain (+ horned helm + Soulfire Blaze)
and Boss Piglin (+ gold armor + crimson cape), using strictly 16x base textures.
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
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
from java_to_bbmodel import to_bbmodel  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

RM_TEX = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"


def _to_uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def build_wither_captain_spec() -> dict:
    """Wither Skeleton + Captain's Helm + 3-segment curved horns (CaptainsHelmHorns.java).
    Composite 64x96 atlas:
      y=0..32:  vanilla wither_skeleton.png (64x32)
      y=32..64: captains_helm.png (64x32)
      y=64..80: captains_helm_horns.png (16x16)
    """
    skel = vanilla_jar.open_image("textures/entity/skeleton/wither_skeleton.png")
    helm = Image.open(RM_TEX / "entity/equipment/humanoid/captains_helm.png").convert("RGBA")
    horns = Image.open(RM_TEX / "entity/captains_helm_horns.png").convert("RGBA")

    atlas = Image.new("RGBA", (64, 96), (0, 0, 0, 0))
    atlas.paste(skel, (0, 0))
    atlas.paste(helm, (0, 32))
    atlas.paste(horns, (0, 64))
    sword_tex = vanilla_jar.open_image("textures/item/stone_sword.png").convert("RGBA")
    atlas.paste(sword_tex, (32, 64))
    glow = Image.new("RGBA", (64, 96), (0, 0, 0, 0))

    # Vanilla SkeletonModel pivots (root at y=0, feet at y=24)
    parts: dict[str, dict] = {
        "root": {"name": "root", "parent": None, "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0], "boxes": []},
        "body": {
            "name": "body", "parent": "root",
            "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [{"uv": [16, 16], "origin": [-4.0, 0.0, -2.0], "size": [8.0, 12.0, 4.0]}],
        },
        "head": {
            "name": "head", "parent": "root",
            "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [0, 0], "origin": [-4.0, -8.0, -4.0], "size": [8.0, 8.0, 8.0]},
                # Captain's Helm shell (CubeDeformation +0.8 over skull, exact 8x8x8 UV)
                {"uv": [0, 32], "origin": [-4.8, -8.8, -4.8], "size": [9.6, 9.6, 9.6], "uv_size": [8.0, 8.0, 8.0]},
                {"uv": [32, 32], "origin": [-5.1, -9.1, -5.1], "size": [10.2, 10.2, 10.2], "uv_size": [8.0, 8.0, 8.0]},
            ],
        },
        "right_arm": {
            "name": "right_arm", "parent": "root",
            "offset": [-5.0, 2.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [{"uv": [40, 16], "origin": [-1.0, -2.0, -1.0], "size": [2.0, 12.0, 2.0]}],
        },
        "left_arm": {
            "name": "left_arm", "parent": "root",
            "offset": [5.0, 2.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [{"uv": [40, 16], "origin": [-1.0, -2.0, -1.0], "size": [2.0, 12.0, 2.0]}],
        },
        "right_leg": {
            "name": "right_leg", "parent": "root",
            "offset": [-2.0, 12.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [{"uv": [0, 16], "origin": [-1.0, 0.0, -1.0], "size": [2.0, 12.0, 2.0]}],
        },
        "left_leg": {
            "name": "left_leg", "parent": "root",
            "offset": [2.0, 12.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [{"uv": [0, 16], "origin": [-1.0, 0.0, -1.0], "size": [2.0, 12.0, 2.0]}],
        },
    }

    # Pixel-extruded 3D vanilla 16x Stone Sword held in right_arm!
    sword_boxes = []
    s = 0.85
    for py in range(16):
        for px in range(16):
            r, g, b, a = sword_tex.getpixel((px, py))
            if a > 128:
                # Grip at (px=3, py=12); blade extends forward (-Z) and upward (-Y)
                z0 = -(px - 3) * s - s
                y0 = (py - 12) * s
                sword_boxes.append({
                    "uv": [32 + px + 0.5, 64 + py + 0.5],
                    "uv_size": [0.0, 0.0, 0.0],
                    "origin": [-0.5 * s, y0, z0],
                    "size": [s, s, s],
                })
    parts["sword"] = {
        "name": "sword",
        "parent": "right_arm",
        "offset": [0.0, 9.2, -1.2],
        "rotation": [0.22, 0.0, 0.0],
        "boxes": sword_boxes,
    }

    # Exact CaptainsHelmHorns.java 3-segment curved horns parented to head!
    ROOT_X, ROOT_Y = 4.6, -6.0
    SEG, JOINT = 3.0, 2.6
    BEND_BASE, BEND_MID, BEND_TIP = 0.15, 0.75, 0.65
    for side, name in ((-1.0, "right_horn"), (1.0, "left_horn")):
        x0 = 0.0 if side > 0 else -SEG
        parts[name] = {
            "name": name, "parent": "head",
            "offset": [side * ROOT_X, ROOT_Y, 0.0],
            "rotation": [0.0, 0.0, -side * BEND_BASE],
            "boxes": [{"uv": [0, 64], "origin": [x0, -1.0, -1.0], "size": [SEG, 2.0, 2.0]}],
        }
        parts[f"{name}_mid"] = {
            "name": f"{name}_mid", "parent": name,
            "offset": [side * JOINT, 0.0, 0.0],
            "rotation": [0.0, 0.0, -side * BEND_MID],
            "boxes": [{"uv": [0, 68], "origin": [x0, -0.85, -0.85], "size": [SEG, 1.7, 1.7]}],
        }
        parts[f"{name}_tip"] = {
            "name": f"{name}_tip", "parent": f"{name}_mid",
            "offset": [side * JOINT, 0.0, 0.0],
            "rotation": [0.0, 0.0, -side * BEND_TIP],
            "boxes": [{"uv": [0, 72], "origin": [x0, -0.5, -0.5], "size": [SEG, 1.0, 1.0]}],
        }

    return {
        "name": "WitherCaptainModel",
        "texture_size": [64, 96],
        "parts": parts,
        "texture": _to_uri(atlas),
        "glow_texture": _to_uri(glow),
    }


def build_soulfire_blaze_spec() -> dict:
    """Vanilla BlazeModel geometry with soulfire_blaze.png (64x32)."""
    tex = Image.open(RM_TEX / "entity/soulfire_blaze.png").convert("RGBA")
    parts: dict[str, dict] = {
        "root": {"name": "root", "parent": None, "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0], "boxes": []},
        "head": {
            "name": "head", "parent": "root",
            "offset": [0.0, 4.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [{"uv": [0, 0], "origin": [-4.0, -4.0, -4.0], "size": [8.0, 8.0, 8.0]}],
        },
    }
    # Upper ring (4 rods, radius 9, y=4), mid ring (4 rods, radius 7, y=10), lower ring (4 rods, radius 5, y=15)
    rings = [(4, 9.0, 4.0, 0.2), (4, 7.0, 10.0, 0.8), (4, 5.0, 15.0, 1.3)]
    idx = 0
    for count, rad, ry, ph in rings:
        for i in range(count):
            ang = ph + i * (math.tau / count)
            parts[f"rod_{idx}"] = {
                "name": f"rod_{idx}", "parent": "root",
                "offset": [math.cos(ang) * rad, ry + math.sin(ang * 2) * 1.2, math.sin(ang) * rad],
                "rotation": [0.0, 0.0, 0.0],
                "boxes": [{"uv": [0, 16], "origin": [-1.0, 0.0, -1.0], "size": [2.0, 8.0, 2.0]}],
            }
            idx += 1

    # Soulfire Blaze is fullbright/emissive!
    return {
        "name": "SoulfireBlazeModel",
        "texture_size": [64, 32],
        "parts": parts,
        "texture": _to_uri(tex),
        "glow_texture": _to_uri(tex),
    }


def build_boss_piglin_spec() -> dict:
    """Exact BossPiglinModel.java body + gold armor + crimson cape.
    Composite 128x192 atlas:
      y=0..128:   boss_piglin.png (128x128)
      y=128..160: vanilla gold.png armor (64x32)
      y=160..192: boss_piglin_cape.png (64x32)
    """
    body_tex = Image.open(RM_TEX / "entity/boss_piglin.png").convert("RGBA")
    gold_tex = vanilla_jar.open_image("textures/entity/equipment/humanoid/gold.png")
    cape_tex = Image.open(RM_TEX / "entity/boss_piglin_cape.png").convert("RGBA")

    atlas = Image.new("RGBA", (128, 192), (0, 0, 0, 0))
    atlas.paste(body_tex, (0, 0))
    atlas.paste(gold_tex, (0, 128))
    atlas.paste(cape_tex, (0, 160))
    glow = Image.new("RGBA", (128, 192), (0, 0, 0, 0))

    HIP_Y = 17.0
    EAR_ANGLE = math.radians(20.0)

    parts: dict[str, dict] = {
        "root": {"name": "root", "parent": None, "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0], "boxes": []},
        "head": {
            "name": "head", "parent": "root",
            "offset": [0.0, 3.0, -1.5], "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [0, 0], "origin": [-5.0, -8.0, -4.0], "size": [10.0, 8.0, 8.0]},
                {"uv": [36, 0], "origin": [-3.5, -4.0, -6.0], "size": [7.0, 4.0, 2.0]},
                {"uv": [61, 12], "origin": [-4.0, -6.0, -5.0], "size": [8.0, 1.0, 1.0]},
                {"uv": [58, 0], "origin": [-4.5, -3.0, -6.0], "size": [1.0, 3.0, 1.0]},
                {"uv": [54, 0], "origin": [3.5, -3.0, -6.0], "size": [1.0, 3.0, 1.0]},
                # Gold helmet over head (uv offset +128, exact 8x8x8 UV)
                {"uv": [0, 128], "origin": [-5.4, -9.0, -4.6], "size": [10.8, 9.2, 9.2], "uv_size": [8.0, 8.0, 8.0]},
            ],
        },
        "left_ear": {
            "name": "left_ear", "parent": "head",
            "offset": [4.5, -6.0, 0.0], "rotation": [0.0, 0.0, -EAR_ANGLE],
            "boxes": [{"uv": [51, 6], "origin": [0.0, 0.0, -2.0], "size": [1.0, 5.0, 4.0]}],
        },
        "right_ear": {
            "name": "right_ear", "parent": "head",
            "offset": [-4.5, -6.0, 0.0], "rotation": [0.0, 0.0, EAR_ANGLE],
            "boxes": [{"uv": [39, 6], "origin": [-1.0, 0.0, -2.0], "size": [1.0, 5.0, 4.0]}],
        },
        "body": {
            "name": "body", "parent": "root",
            "offset": [0.0, HIP_Y, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [0, 16], "origin": [-10.0, -15.0, -7.0], "size": [20.0, 15.0, 14.0]},
                {"uv": [0, 45], "origin": [-11.0, -11.0, -8.0], "size": [22.0, 9.0, 16.0]},
                {"uv": [68, 16], "origin": [-9.0, -12.0, -10.0], "size": [18.0, 11.0, 3.0]},
                {"uv": [68, 30], "origin": [-7.0, -10.5, -12.0], "size": [14.0, 8.0, 2.0]},
                {"uv": [0, 70], "origin": [-8.0, -6.0, 8.0], "size": [16.0, 6.0, 2.0]},
                {"uv": [36, 70], "origin": [-8.0, -14.0, 7.0], "size": [16.0, 9.0, 2.0]},
                {"uv": [64, 0], "origin": [-10.0, -16.0, -4.5], "size": [6.0, 3.0, 9.0]},
                {"uv": [94, 0], "origin": [4.0, -16.0, -4.5], "size": [6.0, 3.0, 9.0]},
                # Fitted gold chestplate over torso & protruding belly (exact 8x12x4 armor UV at y+128)
                {"uv": [16, 144], "origin": [-11.6, -15.8, -8.6], "size": [23.2, 14.2, 17.2], "uv_size": [8.0, 12.0, 4.0]},
                {"uv": [16, 144], "origin": [-9.6, -12.4, -12.8], "size": [19.2, 11.0, 5.2], "uv_size": [8.0, 12.0, 4.0]},
            ],
        },
        "cape": {
            "name": "cape", "parent": "body",
            "offset": [0.0, -14.5, 9.0], "rotation": [0.22, 0.0, 0.0],
            "boxes": [{"uv": [0, 160], "origin": [-8.0, 0.0, 0.0], "size": [16.0, 18.0, 1.2], "uv_size": [10.0, 16.0, 1.0]}],
        },
        "right_arm": {
            "name": "right_arm", "parent": "root",
            "offset": [-12.0, 4.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [0, 81], "origin": [-4.0, -2.0, -3.0], "size": [6.0, 12.0, 6.0]},
                {"uv": [40, 144], "origin": [-4.7, -2.6, -3.7], "size": [7.4, 9.6, 7.4], "uv_size": [4.0, 12.0, 4.0]},
            ],
        },
        "left_arm": {
            "name": "left_arm", "parent": "root",
            "offset": [12.0, 4.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [24, 81], "origin": [-2.0, -2.0, -3.0], "size": [6.0, 12.0, 6.0]},
                {"uv": [40, 144], "origin": [-2.7, -2.6, -3.7], "size": [7.4, 9.6, 7.4], "uv_size": [4.0, 12.0, 4.0]},
            ],
        },
        "right_leg": {
            "name": "right_leg", "parent": "root",
            "offset": [-5.0, HIP_Y, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [48, 81], "origin": [-3.5, 0.0, -3.5], "size": [7.0, 7.0, 7.0]},
                {"uv": [0, 144], "origin": [-4.1, 0.4, -4.1], "size": [8.2, 7.0, 8.2], "uv_size": [4.0, 12.0, 4.0]},
            ],
        },
        "left_leg": {
            "name": "left_leg", "parent": "root",
            "offset": [5.0, HIP_Y, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [76, 81], "origin": [-3.5, 0.0, -3.5], "size": [7.0, 7.0, 7.0]},
                {"uv": [0, 144], "origin": [-4.1, 0.4, -4.1], "size": [8.2, 7.0, 8.2], "uv_size": [4.0, 12.0, 4.0]},
            ],
        },
    }

    return {
        "name": "BossPiglinModel",
        "texture_size": [128, 192],
        "parts": parts,
        "texture": _to_uri(atlas),
        "glow_texture": _to_uri(glow),
    }


def render_bosses() -> dict[str, Path]:
    cap_spec = build_wither_captain_spec()
    blaze_spec = build_soulfire_blaze_spec()
    pig_spec = build_boss_piglin_spec()

    jobs = [
        # --- Wither Captain ---
        {
            "name": "wither_captain_hero",
            "modelSpec": cap_spec,
            "pose": {
                "head": {"xRot": 0.06, "yRot": 0.14},
                "right_arm": {"xRot": -0.65, "zRot": 0.12},
                "left_arm": {"xRot": 0.18, "zRot": -0.10},
                "right_leg": {"xRot": -0.14},
                "left_leg": {"xRot": 0.14},
            },
            "glow": 0.0,
            "yawDeg": 32, "pitchDeg": 14, "distance": 110, "target": [0, 16.0, -1.5], "fovDeg": 28,
        },
        {
            "name": "wither_captain_summon",
            "modelSpec": cap_spec,
            "pose": {
                # Exact CaptainPose.java summoning pose!
                "head": {"xRot": -0.55, "yRot": 0.0},
                "right_arm": {"xRot": 0.08, "yRot": 1.2, "zRot": 1.28},
                "left_arm": {"xRot": 0.08, "zRot": -1.28},
            },
            "glow": 0.0,
            "yawDeg": 22, "pitchDeg": 12, "distance": 116, "target": [0, 16.5, 0], "fovDeg": 28,
        },
        {
            "name": "soulfire_blaze",
            "modelSpec": blaze_spec,
            "pose": {"head": {"yRot": 0.15}},
            "glow": 0.72,
            "yawDeg": 30, "pitchDeg": 16, "distance": 62, "target": [0, 13.0, 0], "fovDeg": 28,
        },
        # --- Boss Piglin ---
        {
            "name": "boss_piglin_throne",
            "modelSpec": pig_spec,
            "pose": {
                "head": {"xRot": -0.08, "yRot": 0.12},
                "body": {"xRot": -0.08},
                "right_arm": {"xRot": -2.45, "zRot": 0.42},
                "left_arm": {"xRot": -2.45, "zRot": -0.42},
                "right_leg": {"xRot": -1.45, "yRot": 0.26},
                "left_leg": {"xRot": -1.45, "yRot": -0.26},
            },
            "glow": 0.0,
            "yawDeg": 28, "pitchDeg": 16, "distance": 96, "target": [0, 14.5, 0], "fovDeg": 28,
        },
        {
            "name": "boss_piglin_urge",
            "modelSpec": pig_spec,
            "pose": {
                "head": {"xRot": 0.05, "yRot": 0.18},
                "body": {"xRot": 0.16},
                "right_arm": {"xRot": -1.55, "yRot": 0.18, "zRot": 0.14},
                "left_arm": {"xRot": -0.45, "zRot": -0.18},
                "right_leg": {"xRot": -1.45, "yRot": 0.25},
                "left_leg": {"xRot": -1.45, "yRot": -0.25},
            },
            "glow": 0.0,
            "yawDeg": 32, "pitchDeg": 16, "distance": 94, "target": [0, 14.0, 0], "fovDeg": 28,
        },
        {
            "name": "boss_piglin_flee",
            "modelSpec": pig_spec,
            "pose": {
                "head": {"xRot": 0.06, "yRot": -0.22, "zRot": 0.10},
                "body": {"xRot": 0.12, "zRot": 0.08},
                "cape": {"xRot": 0.55},
                "right_arm": {"xRot": -1.35, "zRot": 0.58},
                "left_arm": {"xRot": -1.15, "zRot": -0.58},
                "right_leg": {"xRot": 0.52},
                "left_leg": {"xRot": -0.52},
            },
            "glow": 0.0,
            "yawDeg": -32, "pitchDeg": 15, "distance": 92, "target": [0, 13.5, 0], "fovDeg": 28,
        },
    ]

    return render_golem_batch(jobs, REPO / "build/posters/renders", REPO / "build/posters/renders_tunic", size=1024)


if __name__ == "__main__":
    render_bosses()
