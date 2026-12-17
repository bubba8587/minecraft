#!/usr/bin/env python3
"""Export Blockbench .bbmodel and render flat TUNIC-filtered 3D poses for:
  - Tether Golem (parsed directly from TetherGolemModel.java, 64x32 16x base + glow texture)
  - Vanilla 3D Lodestone block (from 26.4 client jar 16x textures)

Strictly skips all 32x resourcepacks; zero blurred drop shadows.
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
from java_to_bbmodel import _png_data_url, parse_java_entity_model, to_bbmodel  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402


def _img_to_data_url(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def build_tether_spec() -> tuple[dict, Path, Path]:
    java_path = (
        REPO
        / "mods/bubbas_world_tweaks/src/client/java/io/github/bubba8587/bubbas_world_tweaks/client/golem/tether/TetherGolemModel.java"
    )
    tex_dir = (
        REPO
        / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures/entity/tether_golem"
    )
    tex = tex_dir / "tether_golem.png"
    glow = tex_dir / "tether_golem_glow.png"
    with Image.open(tex) as im:
        assert im.size == (64, 32), f"Expected 64x32 base texture, got {im.size}"

    parsed = parse_java_entity_model(java_path)
    spec = {
        "name": parsed["name"],
        "texture_size": parsed["texture_size"],
        "parts": parsed["parts"],
        "texture": _png_data_url(tex),
        "glow_texture": _png_data_url(glow),
    }
    return spec, tex, glow


def build_lodestone_spec() -> dict:
    top = vanilla_jar.open_image("textures/block/lodestone_top.png").crop((0, 0, 16, 16))
    side = vanilla_jar.open_image("textures/block/lodestone_side.png").crop((0, 0, 16, 16))
    atlas = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    atlas.paste(top, (16, 0))
    atlas.paste(top, (32, 0))
    atlas.paste(side, (0, 16))
    atlas.paste(side, (16, 16))
    atlas.paste(side, (32, 16))
    atlas.paste(side, (48, 16))
    return {
        "name": "lodestone",
        "texture_size": [64, 32],
        "parts": {
            "root": {
                "name": "root",
                "parent": None,
                "offset": [0.0, 24.0, 0.0],
                "rotation": [0.0, 0.0, 0.0],
                "boxes": [{"uv": [0, 0], "origin": [-8.0, -16.0, -8.0], "size": [16.0, 16.0, 16.0]}],
            }
        },
        "texture": _img_to_data_url(atlas),
        "glow_texture": _img_to_data_url(Image.new("RGBA", (64, 32), (0, 0, 0, 0))),
    }


def main() -> None:
    out_raw = REPO / "build/posters/renders_raw"
    out_tunic = REPO / "build/posters/renders_tunic"
    out_models = REPO / "build/posters/models"
    out_blocks = REPO / "build/posters/blocks_tunic"
    for d in (out_raw, out_tunic, out_models, out_blocks):
        d.mkdir(parents=True, exist_ok=True)

    spec, tex, glow = build_tether_spec()
    (out_models / "tether_golem.bbmodel").write_text(
        json.dumps(to_bbmodel(spec, tex, glow), indent=2), encoding="utf-8"
    )
    print("Exported:", out_models / "tether_golem.bbmodel")

    def _cube_spec(name: str, top: str, bottom: str, front: str, side: str) -> dict:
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
                    "boxes": [{"uv": [0, 0], "origin": [-8.0, -16.0, -8.0], "size": [16.0, 16.0, 16.0]}],
                }
            },
            "texture": _img_to_data_url(atlas),
            "glow_texture": _img_to_data_url(Image.new("RGBA", (64, 32), (0, 0, 0, 0))),
        }

    lode_spec = build_lodestone_spec()
    stone_spec = _cube_spec(
        "stone_iso",
        "textures/block/stone.png", "textures/block/stone.png",
        "textures/block/stone.png", "textures/block/stone.png",
    )
    pumpkin_spec = _cube_spec(
        "carved_pumpkin_iso",
        "textures/block/pumpkin_top.png", "textures/block/pumpkin_top.png",
        "textures/block/carved_pumpkin.png", "textures/block/pumpkin_side.png",
    )
    jack_spec = _cube_spec(
        "jack_o_lantern_iso",
        "textures/block/pumpkin_top.png", "textures/block/pumpkin_top.png",
        "textures/block/jack_o_lantern.png", "textures/block/pumpkin_side.png",
    )

    jobs = [
        {
            "name": "tether_hero",
            "modelSpec": spec,
            "pose": {
                "core": {"xRot": 0.04, "yRot": 0.18, "zRot": -0.04},
                "band_h": {"xRot": 0.22, "yRot": 0.65, "zRot": 0.08},
                "band_v": {"xRot": -0.45, "zRot": 0.24},
            },
            "glow": 1.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 110, "target": [0, 4.5, 0], "fovDeg": 11,
        },
        {
            "name": "tether_following",
            "modelSpec": spec,
            "pose": {
                "core": {"xRot": 0.12, "yRot": -0.25, "zRot": 0.06},
                "band_h": {"xRot": -0.26, "yRot": 1.15, "zRot": -0.14},
                "band_v": {"xRot": 0.62, "zRot": -0.28},
            },
            "glow": 1.0,
            "yawDeg": -45, "pitchDeg": 30, "distance": 112, "target": [0, 4.5, 0], "fovDeg": 11,
        },
        {
            "name": "tether_parked",
            "modelSpec": spec,
            "pose": {
                "core": {"xRot": 0.0, "yRot": 0.0, "zRot": 0.0},
                "band_h": {"xRot": 0.06, "yRot": 0.15, "zRot": 0.0},
                "band_v": {"xRot": -0.08, "zRot": 0.06},
            },
            "glow": 0.45,
            "yawDeg": 45, "pitchDeg": 30, "distance": 112, "target": [0, 4.5, 0], "fovDeg": 11,
        },
        {
            "name": "block_lodestone",
            "modelSpec": lode_spec,
            "pose": {},
            "glow": 0.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 8.0, 0], "fovDeg": 16,
        },
        {
            "name": "block_stone_iso",
            "modelSpec": stone_spec,
            "pose": {},
            "glow": 0.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 8.0, 0], "fovDeg": 16,
        },
        {
            "name": "block_carved_pumpkin_iso",
            "modelSpec": pumpkin_spec,
            "pose": {},
            "glow": 0.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 8.0, 0], "fovDeg": 16,
        },
        {
            "name": "block_jack_o_lantern_iso",
            "modelSpec": jack_spec,
            "pose": {},
            "glow": 0.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 8.0, 0], "fovDeg": 16,
        },
    ]

    render_golem_batch(jobs, out_raw, out_tunic, size=900)

    # Re-filter tether poses with bloom=True and move blocks to blocks_tunic/
    for name in ("tether_hero", "tether_following", "tether_parked"):
        apply_tunic_filter(out_raw / f"{name}.png", out_tunic / f"{name}.png", outline_size=7, halftone_spacing=7, bloom=True)
        print("Rendered:", out_tunic / f"{name}.png")

    for bname, target in (
        ("block_lodestone", "lodestone"),
        ("block_stone_iso", "stone_iso"),
        ("block_carved_pumpkin_iso", "carved_pumpkin_iso"),
        ("block_jack_o_lantern_iso", "jack_o_lantern_iso"),
    ):
        apply_tunic_filter(out_raw / f"{bname}.png", out_blocks / f"{target}.png", outline_size=5, halftone_spacing=7, bloom=False)
        (out_tunic / f"{bname}.png").unlink(missing_ok=True)
        print("Rendered:", out_blocks / f"{target}.png")


if __name__ == "__main__":
    main()
