#!/usr/bin/env python3
"""Render 3D Sculk blocks with actual glowing Chisel-carved SGA runes on their top faces,
plus a 3D Stone Bricks ceiling block, for the Scuttler Golem mail-system diagram.
"""
from __future__ import annotations

import sys
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
from render_blocks import _blank_glow, _img_to_data_url, _tex16, render_blocks_headless  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402
from browser import chrome  # noqa: E402


def _sga_glyph_mask(ch: str) -> Image.Image:
    """Return an 8x8 L mask of one Minecraft Standard Galactic Alphabet glyph."""
    font = vanilla_jar.open_image("textures/font/ascii_sga.png")
    code = ord(ch.upper())
    g = font.crop(((code % 16) * 8, (code // 16) * 8, (code % 16) * 8 + 8, (code // 16) * 8 + 8))
    return g.getchannel("A")


def _carved_sculk_top(ch: str, glow_color=(215, 252, 255), halo_color=(52, 218, 228)) -> Image.Image:
    """Paint a 16x16 sculk top face with a crisp glowing Chisel-carved SGA rune & cyan halo."""
    base = _tex16("textures/block/sculk.png").copy()
    mask8 = _sga_glyph_mask(ch)
    # Center 8x8 glyph inside 16x16 face (offset 4,4) with 1px bright halo
    px = base.load()
    mpx = mask8.load()
    cut = set()
    for y in range(8):
        for x in range(8):
            if mpx[x, y] > 128:
                cut.add((x + 4, y + 4))
    # Halo on cardinal neighbors
    for (x, y) in list(cut):
        for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in cut:
                r0, g0, b0, _ = px[nx, ny]
                px[nx, ny] = (
                    int(r0 * 0.45 + halo_color[0] * 0.55),
                    int(g0 * 0.45 + halo_color[1] * 0.55),
                    int(b0 * 0.45 + halo_color[2] * 0.55),
                    255,
                )
    # Bright glowing carved groove pixels
    for (x, y) in cut:
        px[x, y] = glow_color + (255,)
    return base


def _carved_sculk_spec(name: str, ch: str) -> dict:
    atlas = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    glow_atlas = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    side = _tex16("textures/block/sculk.png")
    top = _carved_sculk_top(ch)
    atlas.paste(top, (16, 0))
    atlas.paste(side, (32, 0))
    for x0 in (0, 16, 32, 48):
        atlas.paste(side, (x0, 16))

    # Emissive glow layer for the bright white-cyan carved rune groove
    mask8 = _sga_glyph_mask(ch)
    gpx = glow_atlas.load()
    mpx = mask8.load()
    for y in range(8):
        for x in range(8):
            if mpx[x, y] > 128:
                gpx[16 + x + 4, y + 4] = (235, 255, 255, 255)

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
        "glow_texture": _img_to_data_url(glow_atlas),
    }


def _stone_bricks_spec() -> dict:
    atlas = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    sb = _tex16("textures/block/deepslate_bricks.png")
    atlas.paste(sb, (16, 0))
    atlas.paste(sb, (32, 0))
    for x0 in (0, 16, 32, 48):
        atlas.paste(sb, (x0, 16))
    return {
        "name": "deepslate_bricks",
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
        "glow_texture": _blank_glow(64, 32),
    }


def render_carved_blocks() -> dict[str, Path]:
    import base64
    import json
    import subprocess
    import tempfile

    viewer_src = (HERE / "viewer.html").read_text(encoding="utf-8")
    specs = {
        "sculk_rune_h": _carved_sculk_spec("sculk_rune_h", "H"),
        "sculk_rune_o": _carved_sculk_spec("sculk_rune_o", "O"),
        "sculk_rune_m": _carved_sculk_spec("sculk_rune_m", "M"),
        "sculk_rune_e": _carved_sculk_spec("sculk_rune_e", "E"),
        "deepslate_bricks": _stone_bricks_spec(),
    }

    jobs = []
    for name, spec in specs.items():
        jobs.append({
            "name": name,
            "modelSpec": spec,
            "pose": {},
            "glow": 1.0,
            "yawDeg": 36,
            "pitchDeg": 28,
            "distance": 45,
            "target": [0, 8.0, 0],
            "ortho": True,
            "orthoScale": 14.5,
            "width": 512,
            "height": 512,
            "shadowAlpha": 0.0,
        })

    inject = f"""
<script>
window.__BLOCK_JOBS__ = {json.dumps(jobs)};
(async () => {{
  const results = {{}};
  for (const job of window.__BLOCK_JOBS__) {{
    results[job.name] = await window.renderEntityModel(job);
  }}
  const pre = document.createElement('pre');
  pre.id = 'out';
  pre.textContent = JSON.stringify(results);
  document.body.appendChild(pre);
}})();
</script>
"""
    html = viewer_src.replace("</body>", inject + "</body>")
    out_raw = REPO / "build/posters/blocks_raw"
    out_tunic = REPO / "build/posters/blocks_tunic"
    out_raw.mkdir(parents=True, exist_ok=True)
    out_tunic.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory() as tmp:
        hp = Path(tmp) / "run_carved.html"
        hp.write_text(html, encoding="utf-8")
        res = subprocess.run([
            chrome(), "--headless=new", "--no-sandbox", "--disable-gpu-sandbox",
            "--use-gl=angle", "--use-angle=swiftshader", "--enable-webgl", "--ignore-gpu-blocklist",
            "--virtual-time-budget=10000", "--dump-dom", f"file://{hp}",
        ], capture_output=True, text=True, check=True)
        dom = res.stdout

    i = dom.find('<pre id="out">')
    j = dom.find("</pre>", i)
    results = json.loads(dom[i + len('<pre id="out">') : j])
    written = {}
    for name, data_url in results.items():
        raw = base64.b64decode(data_url.split(",", 1)[1])
        rp = out_raw / f"{name}.png"
        rp.write_bytes(raw)
        im = Image.open(rp).convert("RGBA")
        bbox = im.getbbox()
        if bbox:
            pad = 12
            im = im.crop((max(0, bbox[0] - pad), max(0, bbox[1] - pad), min(im.width, bbox[2] + pad), min(im.height, bbox[3] + pad)))
            im.save(rp)
        tp = out_tunic / f"{name}.png"
        apply_tunic_filter(rp, tp, outline_size=5, halftone_spacing=6, bloom=False)
        written[name] = tp
    return written


if __name__ == "__main__":
    render_carved_blocks()
