#!/usr/bin/env python3
"""Render actual 3D Minecraft block models from vanilla 16x textures via headless WebGL2,
then apply the flat TUNIC manual art-style filter.

Uses tools/vanilla_jar.py (26.4 client jar, strictly 16x vanilla textures — no 32x).
"""
from __future__ import annotations

import base64
import io
import json
import subprocess
import sys
import tempfile
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402
from browser import chrome  # noqa: E402

VIEWER_HTML = HERE / "viewer.html"


def _tex16(suffix: str) -> Image.Image:
    """Load a vanilla 16x16 texture (cropping frame 0 if animated)."""
    im = vanilla_jar.open_image(suffix)
    if im.height > 16 and im.width == 16:
        im = im.crop((0, 0, 16, 16))
    return im


def _img_to_data_url(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _blank_glow(w: int, h: int) -> str:
    return _img_to_data_url(Image.new("RGBA", (w, h), (0, 0, 0, 0)))


def _cube_model_spec(name: str, top: str, bottom: str, front: str, back: str, left: str, right: str) -> dict:
    """Build a 64x32 Minecraft box-UV atlas and model spec for a 16x16x16 cube block."""
    atlas = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    # Minecraft box-UV layout for w=16, h=16, d=16 at u=0, v=0:
    # top=(16,0), bottom=(32,0), right=(0,16), front=(16,16), left=(32,16), back=(48,16)
    atlas.paste(_tex16(top), (16, 0))
    atlas.paste(_tex16(bottom), (32, 0))
    atlas.paste(_tex16(right), (0, 16))
    atlas.paste(_tex16(front), (16, 16))
    atlas.paste(_tex16(left), (32, 16))
    atlas.paste(_tex16(back), (48, 16))

    return {
        "name": name,
        "texture_size": [64, 32],
        "parts": {
            "root": {
                "name": "root",
                "parent": None,
                "offset": [0.0, 24.0, 0.0],
                "rotation": [0.0, 0.0, 0.0],
                "boxes": [
                    {"uv": [0, 0], "origin": [-8.0, -16.0, -8.0], "size": [16.0, 16.0, 16.0]}
                ],
            }
        },
        "texture": _img_to_data_url(atlas),
        "glow_texture": _blank_glow(64, 32),
    }


def _chest_model_spec(name: str, tex_suffix: str) -> dict:
    """Build the actual Minecraft 3D Chest model (14x10x14 base + 14x5x14 lid + 2x4x1 latch)."""
    # Minecraft's chest entity texture (64x64) is authored upside-down relative to standard entity Y-down,
    # so we flip each face band cleanly or map via vanilla chest boxes:
    # Base: 14x10x14 at uv (0, 19); Lid: 14x5x14 at uv (0, 0); Lock: 2x4x1 at uv (0, 0).
    im = vanilla_jar.open_image(tex_suffix)
    # In modern MC (1.15+), chest UVs are flipped vertically on the side strips compared to standard box-UV.
    # Let's flip the side strips (y=14..19 and y=33..43) vertically so the latch/rim sit right-side-up!
    fixed = im.copy()
    for y0, y1 in ((14, 19), (33, 43)):
        band = im.crop((0, y0, 56, y1)).transpose(Image.FLIP_TOP_BOTTOM)
        fixed.paste(band, (0, y0))

    return {
        "name": name,
        "texture_size": [64, 64],
        "parts": {
            "root": {
                "name": "root",
                "parent": None,
                "offset": [0.0, 24.0, 0.0],
                "rotation": [0.0, 0.0, 0.0],
                "boxes": [
                    # Base: 14x10x14 resting on y=0 (MC y = -10..0)
                    {"uv": [0, 19], "origin": [-7.0, -10.0, -7.0], "size": [14.0, 10.0, 14.0]},
                    # Lid: 14x5x14 sitting on top of base (MC y = -14..-9, slight 1px overlap like vanilla)
                    {"uv": [0, 0], "origin": [-7.0, -14.0, -7.0], "size": [14.0, 5.0, 14.0]},
                    # Latch protruding from front (-Z)
                    {"uv": [0, 0], "origin": [-1.0, -11.0, -8.0], "size": [2.0, 4.0, 1.0]},
                ],
            }
        },
        "texture": _img_to_data_url(fixed),
        "glow_texture": _blank_glow(64, 64),
    }


def _hopper_model_spec() -> dict:
    """Build the actual 3D Minecraft Hopper model (top basin + middle funnel + bottom spout)."""
    top_tex = _tex16("textures/block/hopper_top.png")
    out_tex = _tex16("textures/block/hopper_outside.png")
    in_tex = _tex16("textures/block/hopper_inside.png")

    atlas = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    # Box 1 (basin 16x6x16 at uv 0,0): top=(16,0,16,16), sides=(0..64,16,16,6)
    atlas.paste(top_tex, (16, 0))
    atlas.paste(out_tex, (32, 0))
    for x0 in (0, 16, 32, 48):
        atlas.paste(out_tex.crop((0, 0, 16, 6)), (x0, 16))
    # Box 2 (middle 8x6x8 at uv 0,24): top=(8,24,8,8), sides=(0..32,32,8,6)
    atlas.paste(in_tex.crop((4, 4, 12, 12)), (8, 24))
    atlas.paste(out_tex.crop((4, 4, 12, 12)), (16, 24))
    for x0 in (0, 8, 16, 24):
        atlas.paste(out_tex.crop((4, 6, 12, 12)), (x0, 32))
    # Box 3 (spout 4x4x4 at uv 0,42): top=(4,42,4,4), sides=(0..16,46,4,4)
    atlas.paste(out_tex.crop((6, 6, 10, 10)), (4, 42))
    atlas.paste(out_tex.crop((6, 6, 10, 10)), (8, 42))
    for x0 in (0, 4, 8, 12):
        atlas.paste(out_tex.crop((6, 10, 10, 14)), (x0, 46))

    return {
        "name": "hopper",
        "texture_size": [64, 64],
        "parts": {
            "root": {
                "name": "root",
                "parent": None,
                "offset": [0.0, 24.0, 0.0],
                "rotation": [0.0, 0.0, 0.0],
                "boxes": [
                    {"uv": [0, 0], "origin": [-8.0, -16.0, -8.0], "size": [16.0, 6.0, 16.0]},
                    {"uv": [0, 24], "origin": [-4.0, -10.0, -4.0], "size": [8.0, 6.0, 8.0]},
                    {"uv": [0, 42], "origin": [-2.0, -4.0, -2.0], "size": [4.0, 4.0, 4.0]},
                ],
            }
        },
        "texture": _img_to_data_url(atlas),
        "glow_texture": _blank_glow(64, 64),
    }


def build_all_block_specs() -> dict[str, dict]:
    b = lambda n: f"textures/block/{n}.png"
    specs = {
        "carved_pumpkin": _cube_model_spec("carved_pumpkin", b("pumpkin_top"), b("pumpkin_top"), b("carved_pumpkin"), b("pumpkin_side"), b("pumpkin_side"), b("pumpkin_side")),
        "jack_o_lantern": _cube_model_spec("jack_o_lantern", b("pumpkin_top"), b("pumpkin_top"), b("jack_o_lantern"), b("pumpkin_side"), b("pumpkin_side"), b("pumpkin_side")),
        "chiseled_polished_blackstone": _cube_model_spec("chiseled_polished_blackstone", *[b("chiseled_polished_blackstone")] * 6),
        "dispenser": _cube_model_spec("dispenser", b("furnace_top"), b("furnace_top"), b("dispenser_front"), b("furnace_side"), b("furnace_side"), b("furnace_side")),
        "furnace_on": _cube_model_spec("furnace_on", b("furnace_top"), b("furnace_top"), b("furnace_front_on"), b("furnace_side"), b("furnace_side"), b("furnace_side")),
        "smoker_on": _cube_model_spec("smoker_on", b("smoker_top"), b("smoker_bottom"), b("smoker_front_on"), b("smoker_side"), b("smoker_side"), b("smoker_side")),
        "blast_furnace_on": _cube_model_spec("blast_furnace_on", b("blast_furnace_top"), b("blast_furnace_top"), b("blast_furnace_front_on"), b("blast_furnace_side"), b("blast_furnace_side"), b("blast_furnace_side")),
        "cobblestone": _cube_model_spec("cobblestone", *[b("cobblestone")] * 6),
        "stone": _cube_model_spec("stone", *[b("stone")] * 6),
        "smooth_stone": _cube_model_spec("smooth_stone", *[b("smooth_stone")] * 6),
        "oak_log": _cube_model_spec("oak_log", b("oak_log_top"), b("oak_log_top"), b("oak_log"), b("oak_log"), b("oak_log"), b("oak_log")),
        "barrel": _cube_model_spec("barrel", b("barrel_top"), b("barrel_bottom"), b("barrel_side"), b("barrel_side"), b("barrel_side"), b("barrel_side")),
        "chest": _chest_model_spec("chest", "textures/entity/chest/normal.png"),
        "copper_chest": _chest_model_spec("copper_chest", "textures/entity/chest/copper.png"),
        "hopper": _hopper_model_spec(),
        "amethyst_block": _cube_model_spec("amethyst_block", *[b("amethyst_block")] * 6),
        "note_block": _cube_model_spec("note_block", *[b("note_block")] * 6),
        "jukebox": _cube_model_spec("jukebox", b("jukebox_top"), b("jukebox_side"), b("jukebox_side"), b("jukebox_side"), b("jukebox_side"), b("jukebox_side")),
        "sculk": _cube_model_spec("sculk", *[b("sculk")] * 6),
    }
    return specs


def render_blocks_headless(out_raw: Path, out_tunic: Path, size: int = 512, specs: dict[str, dict] | None = None) -> dict[str, Path]:
    specs = specs if specs is not None else build_all_block_specs()
    viewer_src = VIEWER_HTML.read_text(encoding="utf-8")

    jobs = []
    for name, spec in specs.items():
        jobs.append({
            "name": name,
            "modelSpec": spec,
            "pose": {},
            "glow": 0.0,
            "yawDeg": 36,
            "pitchDeg": 28,
            "distance": 45,
            "target": [0, 8.0, 0],
            "ortho": True,
            "orthoScale": 14.5,
            "width": size,
            "height": size,
            "shadowAlpha": 0.0,
        })

    inject = f"""
<script>
window.__BLOCK_JOBS__ = {json.dumps(jobs)};
(async () => {{
  const results = {{}};
  try {{
    for (const job of window.__BLOCK_JOBS__) {{
      results[job.name] = await window.renderEntityModel(job);
    }}
    document.title = 'DONE';
    const pre = document.createElement('pre');
    pre.id = 'out';
    pre.textContent = JSON.stringify(results);
    document.body.appendChild(pre);
  }} catch (e) {{
    document.title = 'ERROR';
    const pre = document.createElement('pre');
    pre.id = 'out';
    pre.textContent = 'ERR: ' + (e && e.stack ? e.stack : String(e));
    document.body.appendChild(pre);
  }}
}})();
</script>
"""
    html = viewer_src.replace("</body>", inject + "</body>")

    out_raw.mkdir(parents=True, exist_ok=True)
    out_tunic.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory() as tmp:
        html_path = Path(tmp) / "run_blocks.html"
        html_path.write_text(html, encoding="utf-8")
        cmd = [
            chrome(),
            "--headless=new",
            "--no-sandbox",
            "--disable-gpu-sandbox",
            "--use-gl=angle",
            "--use-angle=swiftshader",
            "--enable-webgl",
            "--ignore-gpu-blocklist",
            "--virtual-time-budget=12000",
            "--dump-dom",
            f"file://{html_path}",
        ]
        res = subprocess.run(cmd, capture_output=True, text=True, check=True)
        dom = res.stdout

    marker = '<pre id="out">'
    i = dom.find(marker)
    if i < 0:
        raise RuntimeError(f"Block renderer failed. stderr:\n{res.stderr[:800]}")
    j = dom.find("</pre>", i)
    payload = dom[i + len(marker) : j]
    if payload.startswith("ERR:"):
        raise RuntimeError(f"Block WebGL error: {payload}")

    results = json.loads(payload)
    written: dict[str, Path] = {}
    for name, data_url in results.items():
        raw = base64.b64decode(data_url.split(",", 1)[1])
        rp = out_raw / f"{name}.png"
        rp.write_bytes(raw)
        im = Image.open(rp).convert("RGBA")
        bbox = im.getbbox()
        if bbox:
            pad = 12
            im = im.crop((
                max(0, bbox[0] - pad),
                max(0, bbox[1] - pad),
                min(im.width, bbox[2] + pad),
                min(im.height, bbox[3] + pad),
            ))
            im.save(rp)
        tp = out_tunic / f"{name}.png"
        apply_tunic_filter(rp, tp, outline_size=5, halftone_spacing=6, bloom=False)
        written[name] = tp
    return written


if __name__ == "__main__":
    render_blocks_headless(REPO / "build/posters/blocks_raw", REPO / "build/posters/blocks_tunic", size=512)
