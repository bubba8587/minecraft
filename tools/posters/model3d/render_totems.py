#!/usr/bin/env python3
"""Render real 3D Totem Statues (parsed directly from models/block/totem_statue_*.json,
with emissive glowing eyes & chest gems) + real 3D vanilla Beacon, Enchanting Table,
and Smithing Table using strictly 16x base textures and zero blurred drop shadows.
"""
from __future__ import annotations

import base64
import io
import json
import sys
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE))

import vanilla_jar  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402

TA_ASSETS = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts"


def _to_uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def build_totem_statue_spec(statue_id: str) -> dict:
    """Parse models/block/totem_statue_<id>.json into an exact 3D voxel-faced WebGL2 spec
    with emissive glow for eyes & chest gem (light_emission > 0).
    Composite 64x80 atlas:
      y=0..64:  totem_statue_<id>.png (64x64)
      y=64..80: totem_statue_plinth.png (16x16)
    """
    model_json = json.loads((TA_ASSETS / f"models/block/totem_statue_{statue_id}.json").read_text(encoding="utf-8"))
    fig_im = Image.open(TA_ASSETS / f"textures/block/totem_statue_{statue_id}.png").convert("RGBA")
    plinth_im = Image.open(TA_ASSETS / "textures/block/totem_statue_plinth.png").convert("RGBA")

    atlas = Image.new("RGBA", (64, 80), (0, 0, 0, 0))
    atlas.paste(fig_im, (0, 0))
    atlas.paste(plinth_im, (0, 64))

    glow = Image.new("RGBA", (64, 80), (0, 0, 0, 0))
    # Build separate opaque-voxel boxes for every face element in the JSON!
    boxes: list[dict] = []
    glow_boxes: list[dict] = []

    # MC block space: x in [0,16], y in [0,16] UP, z in [0,16]
    # viewer.html entity space (root at y=24): x = bx - 8, y = -by, z = bz - 8
    for el in model_json["elements"]:
        x0, y0, z0 = el["from"]
        x1, y1, z1 = el["to"]
        emit = el.get("light_emission", 0) > 0
        faces = el.get("faces", {})

        # Plinth solid box (nonzero thickness in all 3 axes)
        if (x1 - x0) > 0 and (y1 - y0) > 0 and (z1 - z0) > 0:
            # Plinth: sample plinth texture center
            boxes.append({
                "uv": [4.5, 64 + 8.5],
                "uv_size": [0.0, 0.0, 0.0],
                "origin": [x0 - 8.0, -y1, z0 - 8.0],
                "size": [x1 - x0, y1 - y0, z1 - z0],
            })
            continue

        # Sculpted face quads: subdivide into 1x1x0.35 thin voxel slabs sampled from exact face UV!
        for face_name, fdata in faces.items():
            tex_ref = fdata.get("texture", "#figure")
            uv = fdata["uv"]  # [u0, v0, u1, v1] in 0..16 MC UV units
            u0, v0, u1, v1 = uv
            tex_w, tex_h, v_off = (64, 64, 0) if "figure" in tex_ref else (16, 16, 64)

            if face_name in ("north", "south"):
                nx = max(1, int(round(x1 - x0)))
                ny = max(1, int(round(y1 - y0)))
                thick = 0.45
                dz = 0.0 if face_name == "north" else -thick
                for ix in range(nx):
                    for iy in range(ny):
                        fx = (ix + 0.5) / nx
                        fy = 1.0 - (iy + 0.5) / ny  # MC v=0 is top (y1), v=16 is bottom (y0)
                        pu = (u0 + (u1 - u0) * fx) / 16.0 * tex_w
                        pv = (v0 + (v1 - v0) * fy) / 16.0 * tex_h
                        if emit:
                            px_x = max(0, min(63, int(pu)))
                            px_y = max(0, min(63, int(pv)))
                            glow.putpixel((px_x, px_y), fig_im.getpixel((px_x, px_y)))
                        boxes.append({
                            "uv": [pu, v_off + pv],
                            "uv_size": [0.0, 0.0, 0.0],
                            "origin": [x0 + ix - 8.0, -(y0 + iy + 1.0), z0 - 8.0 + dz],
                            "size": [1.0, 1.0, thick],
                        })
            elif face_name in ("east", "west"):
                nz = max(1, int(round(z1 - z0)))
                ny = max(1, int(round(y1 - y0)))
                thick = 0.45
                dx = -thick if face_name == "east" else 0.0
                for iz in range(nz):
                    for iy in range(ny):
                        fz = (iz + 0.5) / nz
                        fy = 1.0 - (iy + 0.5) / ny
                        pu = (u0 + (u1 - u0) * fz) / 16.0 * tex_w
                        pv = (v0 + (v1 - v0) * fy) / 16.0 * tex_h
                        boxes.append({
                            "uv": [pu, v_off + pv],
                            "uv_size": [0.0, 0.0, 0.0],
                            "origin": [x0 - 8.0 + dx, -(y0 + iy + 1.0), z0 + iz - 8.0],
                            "size": [thick, 1.0, 1.0],
                        })
            elif face_name in ("up", "down"):
                nx = max(1, int(round(x1 - x0)))
                nz = max(1, int(round(z1 - z0)))
                thick = 0.45
                dy = 0.0 if face_name == "up" else -thick
                for ix in range(nx):
                    for iz in range(nz):
                        fx = (ix + 0.5) / nx
                        fz = (iz + 0.5) / nz
                        pu = (u0 + (u1 - u0) * fx) / 16.0 * tex_w
                        pv = (v0 + (v1 - v0) * fz) / 16.0 * tex_h
                        boxes.append({
                            "uv": [pu, v_off + pv],
                            "uv_size": [0.0, 0.0, 0.0],
                            "origin": [x0 + ix - 8.0, -y0 + dy, z0 + iz - 8.0],
                            "size": [1.0, thick, 1.0],
                        })

    return {
        "name": f"totem_statue_{statue_id}",
        "texture_size": [64, 80],
        "parts": {
            "root": {
                "name": "root",
                "parent": None,
                "offset": [0.0, 24.0, 0.0],
                "rotation": [0.0, 0.0, 0.0],
                "boxes": boxes,
            }
        },
        "texture": _to_uri(atlas),
        "glow_texture": _to_uri(glow),
    }


def build_beacon_spec() -> dict:
    """Real 3D vanilla Beacon: obsidian base (14x3x14) + glowing beacon core (10x10x10) + outer glass frame."""
    obs = vanilla_jar.open_image("textures/block/obsidian.png").crop((0, 0, 16, 16))
    core = vanilla_jar.open_image("textures/block/beacon.png").crop((0, 0, 16, 16))
    glass = vanilla_jar.open_image("textures/block/glass.png").crop((0, 0, 16, 16))

    atlas = Image.new("RGBA", (64, 96), (0, 0, 0, 0))
    # y=0..32: glass 16x16x16 cube
    for xy in ((16, 0), (32, 0), (0, 16), (16, 16), (32, 16), (48, 16)):
        atlas.paste(glass, xy)
    # y=32..64: beacon core 10x10x10 (mapped with uv_size [16,16,16] to full 16x16 core tex)
    for xy in ((16, 32), (32, 32), (0, 48), (16, 48), (32, 48), (48, 48)):
        atlas.paste(core, xy)
    # y=64..96: obsidian base
    for xy in ((16, 64), (32, 64), (0, 80), (16, 80), (32, 80), (48, 80)):
        atlas.paste(obs, xy)

    glow = Image.new("RGBA", (64, 96), (0, 0, 0, 0))
    for xy in ((16, 32), (32, 32), (0, 48), (16, 48), (32, 48), (48, 48)):
        glow.paste(core, xy)

    return {
        "name": "beacon_3d",
        "texture_size": [64, 96],
        "parts": {
            "root": {
                "name": "root",
                "parent": None,
                "offset": [0.0, 24.0, 0.0],
                "rotation": [0.0, 0.0, 0.0],
                "boxes": [
                    # Obsidian plinth base
                    {"uv": [0, 64], "uv_size": [16, 16, 16], "origin": [-7.0, -3.0, -7.0], "size": [14.0, 3.0, 14.0]},
                    # Glowing inner Beacon core
                    {"uv": [0, 32], "uv_size": [16, 16, 16], "origin": [-5.0, -13.0, -5.0], "size": [10.0, 10.0, 10.0]},
                    # Outer glass shell (alpha cutout rim)
                    {"uv": [0, 0], "uv_size": [16, 16, 16], "origin": [-8.0, -16.0, -8.0], "size": [16.0, 16.0, 16.0]},
                ],
            }
        },
        "texture": _to_uri(atlas),
        "glow_texture": _to_uri(glow),
    }


def build_station_block_spec(name: str, top: str, bottom: str, front: str, side: str, height: float = 16.0) -> dict:
    atlas = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    t_im = vanilla_jar.open_image(top).crop((0, 0, 16, 16))
    b_im = vanilla_jar.open_image(bottom).crop((0, 0, 16, 16))
    f_im = vanilla_jar.open_image(front).crop((0, 0, 16, 16))
    s_im = vanilla_jar.open_image(side).crop((0, 0, 16, 16))
    atlas.paste(t_im, (16, 0))
    atlas.paste(b_im, (32, 0))
    atlas.paste(s_im, (0, 16))
    atlas.paste(f_im, (16, 16))
    atlas.paste(s_im, (32, 16))
    atlas.paste(s_im, (48, 16))
    return {
        "name": name,
        "texture_size": [64, 32],
        "parts": {
            "root": {
                "name": "root",
                "parent": None,
                "offset": [0.0, 24.0, 0.0],
                "rotation": [0.0, 0.0, 0.0],
                "boxes": [{"uv": [0, 0], "uv_size": [16, 16, 16], "origin": [-8.0, -height, -8.0], "size": [16.0, height, 16.0]}],
            }
        },
        "texture": _to_uri(atlas),
        "glow_texture": _to_uri(Image.new("RGBA", (64, 32), (0, 0, 0, 0))),
    }


def build_brewing_stand_spec() -> dict:
    """Real 3D vanilla Brewing Stand: 3 stone base pads + central blaze rod + 3 hanging brew arms."""
    base_im = vanilla_jar.open_image("textures/block/brewing_stand_base.png").convert("RGBA").crop((0, 0, 16, 16))
    rod_im = vanilla_jar.open_image("textures/block/brewing_stand.png").convert("RGBA").crop((0, 0, 16, 16))

    # Build 64x64 atlas: y=0..32 stone base, y=32..64 rod/arms (sampled from brewing_stand.png)
    atlas = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for xy in ((16, 0), (32, 0), (0, 16), (16, 16), (32, 16), (48, 16)):
        atlas.paste(base_im, xy)
    # Central blaze rod solid yellow-orange patch + dark iron arm patch
    rod_patch = Image.new("RGBA", (16, 16), (242, 198, 56, 255))
    # Sample real pixels from rod_im for the central blaze rod (x=7..9)
    for y in range(16):
        for x in range(16):
            px = rod_im.getpixel((7 + (x % 2), y))
            if px[3] > 20:
                rod_patch.putpixel((x, y), px)
    for xy in ((16, 32), (32, 32), (0, 48), (16, 48), (32, 48), (48, 48)):
        atlas.paste(rod_patch, xy)

    # Extra iron/bottle colors in (0, 0) unused corner of atlas:
    # (2, 2): dark iron bracket, (6, 2): cyan-tinted glass bottle, (10, 2): glowing potion liquid
    iron_im = Image.new("RGBA", (4, 4), (92, 82, 76, 255))
    glass_im = Image.new("RGBA", (4, 4), (170, 224, 240, 255))
    liq_im = Image.new("RGBA", (4, 4), (72, 212, 245, 255))
    atlas.paste(iron_im, (2, 2))
    atlas.paste(glass_im, (6, 2))
    atlas.paste(liq_im, (10, 2))

    glow = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for xy in ((16, 32), (32, 32), (0, 48), (16, 48), (32, 48), (48, 48)):
        glow.paste(rod_patch, xy)
    glow.paste(liq_im, (10, 2))

    boxes = [
        # 3 stone tripod base feet (exact vanilla Brewing Stand geometry!)
        {"uv": [0, 0], "uv_size": [16, 16, 16], "origin": [-7.0, -2.0, -3.0], "size": [6.0, 2.0, 6.0]},
        {"uv": [0, 0], "uv_size": [16, 16, 16], "origin": [1.0, -2.0, -7.0], "size": [6.0, 2.0, 6.0]},
        {"uv": [0, 0], "uv_size": [16, 16, 16], "origin": [1.0, -2.0, 1.0], "size": [6.0, 2.0, 6.0]},
        # Central golden blaze rod
        {"uv": [0, 32], "uv_size": [16, 16, 16], "origin": [-1.2, -14.5, -1.2], "size": [2.4, 14.5, 2.4]},
        # 3 iron arms extending from top of blaze rod over the 3 base pads
        {"uv": [3.5, 3.5], "uv_size": [0, 0, 0], "origin": [-5.5, -12.5, -0.7], "size": [5.5, 1.4, 1.4]},
        {"uv": [3.5, 3.5], "uv_size": [0, 0, 0], "origin": [0.0, -12.5, -4.5], "size": [4.5, 1.4, 1.4]},
        {"uv": [3.5, 3.5], "uv_size": [0, 0, 0], "origin": [0.0, -12.5, 3.1], "size": [4.5, 1.4, 1.4]},
        # 3 glowing potion bottles suspended under the arms
        {"uv": [11.5, 3.5], "uv_size": [0, 0, 0], "origin": [-5.5, -7.5, -1.8], "size": [3.6, 4.5, 3.6]},
        {"uv": [7.5, 3.5], "uv_size": [0, 0, 0], "origin": [-4.8, -10.5, -1.1], "size": [2.2, 3.0, 2.2]},
        {"uv": [11.5, 3.5], "uv_size": [0, 0, 0], "origin": [2.2, -7.5, -5.8], "size": [3.6, 4.5, 3.6]},
        {"uv": [7.5, 3.5], "uv_size": [0, 0, 0], "origin": [2.9, -10.5, -5.1], "size": [2.2, 3.0, 2.2]},
        {"uv": [11.5, 3.5], "uv_size": [0, 0, 0], "origin": [2.2, -7.5, 2.2], "size": [3.6, 4.5, 3.6]},
        {"uv": [7.5, 3.5], "uv_size": [0, 0, 0], "origin": [2.9, -10.5, 2.9], "size": [2.2, 3.0, 2.2]},
    ]
    return {
        "name": "brewing_stand_3d",
        "texture_size": [64, 64],
        "parts": {
            "root": {
                "name": "root",
                "parent": None,
                "offset": [0.0, 24.0, 0.0],
                "rotation": [0.0, 0.0, 0.0],
                "boxes": boxes,
            }
        },
        "texture": _to_uri(atlas),
        "glow_texture": _to_uri(glow),
    }


def main() -> None:
    out_raw = REPO / "build/posters/renders_raw"
    out_tunic = REPO / "build/posters/renders_tunic"
    out_blocks = REPO / "build/posters/blocks_tunic"
    for d in (out_raw, out_tunic, out_blocks):
        d.mkdir(parents=True, exist_ok=True)

    jobs = [
        {
            "name": "statue_warding",
            "modelSpec": build_totem_statue_spec("warding"),
            "pose": {},
            "glow": 1.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 108, "target": [0, 6.5, 0], "fovDeg": 16,
        },
        {
            "name": "statue_growth",
            "modelSpec": build_totem_statue_spec("growth"),
            "pose": {},
            "glow": 1.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 108, "target": [0, 6.5, 0], "fovDeg": 16,
        },
        {
            "name": "statue_north_wind",
            "modelSpec": build_totem_statue_spec("north_wind"),
            "pose": {},
            "glow": 1.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 108, "target": [0, 6.5, 0], "fovDeg": 16,
        },
        {
            "name": "block_beacon",
            "modelSpec": build_beacon_spec(),
            "pose": {},
            "glow": 0.85,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 8.0, 0], "fovDeg": 16,
        },
        {
            "name": "block_enchanting_table",
            "modelSpec": build_station_block_spec(
                "enchanting_table",
                "textures/block/enchanting_table_top.png",
                "textures/block/enchanting_table_bottom.png",
                "textures/block/enchanting_table_side.png",
                "textures/block/enchanting_table_side.png",
                height=12.0,
            ),
            "pose": {},
            "glow": 0.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 6.0, 0], "fovDeg": 16,
        },
        {
            "name": "block_smithing_table",
            "modelSpec": build_station_block_spec(
                "smithing_table",
                "textures/block/smithing_table_top.png",
                "textures/block/smithing_table_bottom.png",
                "textures/block/smithing_table_front.png",
                "textures/block/smithing_table_side.png",
                height=16.0,
            ),
            "pose": {},
            "glow": 0.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 8.0, 0], "fovDeg": 16,
        },
        {
            "name": "block_brewing_stand",
            "modelSpec": build_brewing_stand_spec(),
            "pose": {},
            "glow": 0.55,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 7.5, 0], "fovDeg": 16,
        },
    ]

    render_golem_batch(jobs, out_raw, out_tunic, size=900)

    for name in ("statue_warding", "statue_growth", "statue_north_wind"):
        apply_tunic_filter(out_raw / f"{name}.png", out_tunic / f"{name}.png", outline_size=7, halftone_spacing=7, bloom=True)
        print("Rendered:", out_tunic / f"{name}.png")

    for bname, target in (
        ("block_beacon", "beacon"),
        ("block_enchanting_table", "enchanting_table"),
        ("block_smithing_table", "smithing_table"),
        ("block_brewing_stand", "brewing_stand"),
    ):
        apply_tunic_filter(out_raw / f"{bname}.png", out_blocks / f"{target}.png", outline_size=5, halftone_spacing=7, bloom=(target in ("beacon", "brewing_stand")))
        (out_tunic / f"{bname}.png").unlink(missing_ok=True)
        print("Rendered:", out_blocks / f"{target}.png")


if __name__ == "__main__":
    main()
