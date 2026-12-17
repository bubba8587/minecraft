#!/usr/bin/env python3
"""Render true-isometric (yaw 45, pitch 30, fov 16, distance 120) 3D vanilla blocks
for the Relic Maps & Relic Vaults spread:
  - Trial Chamber Vault (active/lit)
  - Chiseled Quartz Block (vault pedestal)
  - Deepslate Tiles (vault wall & rune panel)
"""
from __future__ import annotations

import base64
import io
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


def _to_uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _cube_spec(name: str, top: str, bottom: str, front: str, side: str) -> dict:
    atlas = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    atlas.paste(vanilla_jar.open_image(top).crop((0, 0, 16, 16)), (16, 0))
    atlas.paste(vanilla_jar.open_image(bottom).crop((0, 0, 16, 16)), (32, 0))
    s_im = vanilla_jar.open_image(side).crop((0, 0, 16, 16))
    f_im = vanilla_jar.open_image(front).crop((0, 0, 16, 16))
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
        "texture": _to_uri(atlas),
        "glow_texture": _to_uri(Image.new("RGBA", (64, 32), (0, 0, 0, 0))),
    }


def main() -> None:
    out_raw = REPO / "build/posters/renders_raw"
    out_tunic = REPO / "build/posters/renders_tunic"
    out_blocks = REPO / "build/posters/blocks_tunic"
    for d in (out_raw, out_tunic, out_blocks):
        d.mkdir(parents=True, exist_ok=True)

    jobs = [
        {
            "name": "block_vault_iso",
            "modelSpec": _cube_spec(
                "vault_iso",
                "textures/block/vault_top.png",
                "textures/block/vault_bottom.png",
                "textures/block/vault_front_on.png",
                "textures/block/vault_side_on.png",
            ),
            "pose": {},
            "glow": 0.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 8.0, 0], "fovDeg": 16,
        },
        {
            "name": "block_chiseled_quartz_iso",
            "modelSpec": _cube_spec(
                "chiseled_quartz_iso",
                "textures/block/chiseled_quartz_block_top.png",
                "textures/block/chiseled_quartz_block_top.png",
                "textures/block/chiseled_quartz_block.png",
                "textures/block/chiseled_quartz_block.png",
            ),
            "pose": {},
            "glow": 0.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 8.0, 0], "fovDeg": 16,
        },
        {
            "name": "block_deepslate_tiles_iso",
            "modelSpec": _cube_spec(
                "deepslate_tiles_iso",
                "textures/block/deepslate_tiles.png",
                "textures/block/deepslate_tiles.png",
                "textures/block/deepslate_tiles.png",
                "textures/block/deepslate_tiles.png",
            ),
            "pose": {},
            "glow": 0.0,
            "yawDeg": 45, "pitchDeg": 30, "distance": 120, "target": [0, 8.0, 0], "fovDeg": 16,
        },
    ]

    render_golem_batch(jobs, out_raw, out_tunic, size=900)
    for bname, target in (
        ("block_vault_iso", "vault_iso"),
        ("block_chiseled_quartz_iso", "chiseled_quartz_iso"),
        ("block_deepslate_tiles_iso", "deepslate_tiles_iso"),
    ):
        apply_tunic_filter(out_raw / f"{bname}.png", out_blocks / f"{target}.png", outline_size=5, halftone_spacing=7, bloom=False)
        (out_tunic / f"{bname}.png").unlink(missing_ok=True)
        print("Rendered:", out_blocks / f"{target}.png")


if __name__ == "__main__":
    main()
