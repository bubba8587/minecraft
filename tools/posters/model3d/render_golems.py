#!/usr/bin/env python3
"""Export Blockbench .bbmodel files and render flat TUNIC-filtered 3D poses for:
  - Amethyst Golem (parsed directly from AmethystGolemModel.java, 64x64 16x base texture)
  - Scuttler Golem (exact geometry from ScuttlerGolemModel.java, 128x128 16x base texture,
    plus an optional 3D Barrel mounted directly on its cargo tray!)

Strictly skips all 32x resourcepacks; zero blurred drop shadows.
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
from java_to_bbmodel import _png_data_url, parse_java_entity_model, to_bbmodel  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402
from browser import chrome  # noqa: E402

VIEWER_HTML = HERE / "viewer.html"


def _blank_png_uri(w: int, h: int) -> str:
    buf = io.BytesIO()
    Image.new("RGBA", (w, h), (0, 0, 0, 0)).save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def build_amethyst_spec() -> tuple[dict, Path]:
    java_path = (
        REPO
        / "mods/bubbas_world_tweaks/src/client/java/io/github/bubba8587/bubbas_world_tweaks/client/golem/AmethystGolemModel.java"
    )
    tex = (
        REPO
        / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures/entity/amethyst_golem/amethyst_golem.png"
    )
    with Image.open(tex) as im:
        assert im.size == (64, 64), f"Expected 64x64 base texture, got {im.size}"

    parsed = parse_java_entity_model(java_path)
    spec = {
        "name": parsed["name"],
        "texture_size": parsed["texture_size"],
        "parts": parsed["parts"],
        "texture": _png_data_url(tex),
        "glow_texture": _blank_png_uri(64, 64),
    }
    return spec, tex


def build_scuttler_spec(with_barrel: bool = False) -> tuple[dict, Path, Path]:
    """Exact geometry matching ScuttlerGolemModel.createBodyLayer()."""
    tex_dir = (
        REPO
        / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures/entity/scuttler_golem"
    )
    tex = tex_dir / "scuttler_golem.png"
    glow = tex_dir / "scuttler_golem_glow.png"
    with Image.open(tex) as im:
        assert im.size == (128, 128), f"Expected 128x128 base texture, got {im.size}"

    HIP_Z = [-5.0, 0.0, 5.0]
    SPLAY = [0.45, 0.0, -0.45]
    LEG_TILT = 0.55
    ANTENNA_ELBOW = 1.0
    RIB_FLARE = 0.0 if with_barrel else 0.22
    GASTER_DROOP = -0.25

    parts: dict[str, dict] = {
        "root": {"name": "root", "parent": None, "offset": [0.0, 24.0, 0.0], "rotation": [0.0, 0.0, 0.0], "boxes": []},
        "body": {
            "name": "body",
            "parent": "root",
            "offset": [0.0, -6.0, 0.0],
            "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [0, 0], "origin": [-9.0, -2.0, -9.0], "size": [18.0, 3.0, 18.0]},
                {"uv": [0, 21], "origin": [-7.0, 1.0, -6.0], "size": [14.0, 2.0, 12.0]},
                {"uv": [72, 0], "origin": [-9.0, -3.0, -9.0], "size": [18.0, 1.0, 1.0]},
                {"uv": [72, 2], "origin": [-9.0, -3.0, 8.0], "size": [18.0, 1.0, 1.0]},
                {"uv": [72, 4], "origin": [8.0, -3.0, -8.0], "size": [1.0, 1.0, 16.0]},
                {"uv": [52, 21], "origin": [-9.0, -3.0, -8.0], "size": [1.0, 1.0, 16.0]},
            ],
        },
        "petiole": {
            "name": "petiole",
            "parent": "body",
            "offset": [0.0, -1.0, 8.0],
            "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [56, 80], "origin": [-2.0, -1.5, 0.0], "size": [4.0, 3.0, 3.0]},
                {"uv": [72, 80], "origin": [-1.0, -2.5, 0.5], "size": [2.0, 1.0, 2.0]},
            ],
        },
        "gaster": {
            "name": "gaster",
            "parent": "petiole",
            "offset": [0.0, -1.0, 2.0],
            "rotation": [GASTER_DROOP, 0.0, 0.0],
            "boxes": [
                {"uv": [0, 64], "origin": [-6.0, -4.0, 2.0], "size": [12.0, 8.0, 8.0]},
                {"uv": [44, 64], "origin": [-7.0, -3.0, 3.0], "size": [14.0, 6.0, 6.0]},
                {"uv": [88, 64], "origin": [-4.0, -5.0, 3.0], "size": [8.0, 10.0, 6.0]},
                {"uv": [0, 80], "origin": [-3.0, -3.0, 0.0], "size": [6.0, 6.0, 3.0]},
                {"uv": [22, 80], "origin": [-3.0, -3.0, 9.0], "size": [6.0, 6.0, 2.0]},
                {"uv": [44, 80], "origin": [-2.0, -2.0, 11.0], "size": [4.0, 3.0, 1.0]},
            ],
        },
        "head": {
            "name": "head",
            "parent": "body",
            "offset": [0.0, 0.0, -9.0],
            "rotation": [0.0, 0.0, 0.0],
            "boxes": [
                {"uv": [86, 21], "origin": [-5.0, -3.0, -5.0], "size": [10.0, 5.0, 5.0]},
            ],
        },
    }

    for i in range(2):
        z = -4.0 if i == 0 else 4.0
        parts[f"left_rib_{i}"] = {
            "name": f"left_rib_{i}", "parent": "body",
            "offset": [8.0, -3.0, z], "rotation": [0.0, 0.0, RIB_FLARE],
            "boxes": [
                {"uv": [106, 5], "origin": [0.0, -4.0, -1.0], "size": [2.0, 4.0, 2.0]},
                {"uv": [114, 5], "origin": [0.0, -7.0, -1.0], "size": [1.0, 3.0, 2.0]},
            ],
        }
        parts[f"right_rib_{i}"] = {
            "name": f"right_rib_{i}", "parent": "body",
            "offset": [-8.0, -3.0, z], "rotation": [0.0, 0.0, -RIB_FLARE],
            "boxes": [
                {"uv": [106, 5], "origin": [-2.0, -4.0, -1.0], "size": [2.0, 4.0, 2.0]},
                {"uv": [114, 5], "origin": [-1.0, -7.0, -1.0], "size": [1.0, 3.0, 2.0]},
            ],
        }
        parts[f"back_rib_{i}"] = {
            "name": f"back_rib_{i}", "parent": "body",
            "offset": [4.0 if i == 0 else -4.0, -3.0, 8.0], "rotation": [-RIB_FLARE, 0.0, 0.0],
            "boxes": [
                {"uv": [106, 11], "origin": [-1.0, -4.0, 0.0], "size": [2.0, 4.0, 2.0]},
                {"uv": [114, 11], "origin": [-1.0, -7.0, 0.0], "size": [2.0, 3.0, 1.0]},
            ],
        }

    for side in (-1, 1):
        sname = "left" if side > 0 else "right"
        parts[f"{sname}_antenna"] = {
            "name": f"{sname}_antenna", "parent": "head",
            "offset": [3.0 * side, -3.0, -2.5], "rotation": [-0.2, 0.0, 0.4 * side],
            "boxes": [
                {"uv": [22, 35], "origin": [-2.0, -4.0, -0.05], "size": [4.0, 4.0, 0.1]},
                {"uv": [30, 35], "origin": [-0.05, -4.0, -2.0], "size": [0.1, 4.0, 4.0]},
            ],
        }
        parts[f"{sname}_antenna_tip"] = {
            "name": f"{sname}_antenna_tip", "parent": f"{sname}_antenna",
            "offset": [0.0, -4.0, 0.0], "rotation": [ANTENNA_ELBOW, 0.0, 0.0],
            "boxes": [
                {"uv": [40, 35], "origin": [-2.0, -4.0, -0.05], "size": [4.0, 4.0, 0.1]},
                {"uv": [48, 35], "origin": [-0.05, -4.0, -2.0], "size": [0.1, 4.0, 4.0]},
            ],
        }
        parts[f"{sname}_mandible"] = {
            "name": f"{sname}_mandible", "parent": "head",
            "offset": [2.0 * side, 1.0, -5.0], "rotation": [0.3, 0.45 * side, 0.0],
            "boxes": [{"uv": [110, 0], "origin": [-0.5, -1.0, -3.0], "size": [1.0, 2.0, 3.0]}],
        }

    for i, hz in enumerate(HIP_Z):
        parts[f"left_leg_{i}"] = {
            "name": f"left_leg_{i}", "parent": "root",
            "offset": [8.5, -4.8, hz], "rotation": [0.0, SPLAY[i], -LEG_TILT],
            "boxes": [{"uv": [0, 35], "origin": [-1.0, 0.0, -1.5], "size": [3.0, 5.0, 3.0]}],
        }
        parts[f"right_leg_{i}"] = {
            "name": f"right_leg_{i}", "parent": "root",
            "offset": [-8.5, -4.8, hz], "rotation": [0.0, -SPLAY[i], LEG_TILT],
            "boxes": [{"uv": [0, 35], "origin": [-2.0, 0.0, -1.5], "size": [3.0, 5.0, 3.0]}],
        }

    tex_im = Image.open(tex).convert("RGBA")
    glow_im = Image.open(glow).convert("RGBA")
    tex_w, tex_h = 128, 128

    if with_barrel:
        # Expand atlas vertically to 128x160 and stitch vanilla 16x barrel textures at (0, 128)!
        big_tex = Image.new("RGBA", (128, 160), (0, 0, 0, 0))
        big_tex.paste(tex_im, (0, 0))
        b_top = vanilla_jar.open_image("textures/block/barrel_top.png")
        b_bot = vanilla_jar.open_image("textures/block/barrel_bottom.png")
        b_side = vanilla_jar.open_image("textures/block/barrel_side.png")
        big_tex.paste(b_top, (16, 128))
        big_tex.paste(b_bot, (32, 128))
        for x0 in (0, 16, 32, 48):
            big_tex.paste(b_side, (x0, 144))
        tex_im = big_tex

        big_glow = Image.new("RGBA", (128, 160), (0, 0, 0, 0))
        big_glow.paste(glow_im, (0, 0))
        glow_im = big_glow
        tex_h = 160

        # Mount the 16x16x16 barrel directly on the cargo tray!
        parts["cargo_barrel"] = {
            "name": "cargo_barrel", "parent": "body",
            "offset": [0.0, -2.0, 0.0], "rotation": [0.0, 0.0, 0.0],
            "boxes": [{"uv": [0, 128], "origin": [-8.0, -16.0, -8.0], "size": [16.0, 16.0, 16.0]}],
        }

    def to_uri(im: Image.Image) -> str:
        buf = io.BytesIO()
        im.save(buf, format="PNG")
        return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")

    spec = {
        "name": "ScuttlerGolemModel",
        "texture_size": [tex_w, tex_h],
        "parts": parts,
        "texture": to_uri(tex_im),
        "glow_texture": to_uri(glow_im),
    }
    return spec, tex, glow


def render_golem_batch(jobs: list[dict], out_raw: Path, out_tunic: Path, size: int = 1024) -> dict[str, Path]:
    viewer_src = VIEWER_HTML.read_text(encoding="utf-8")
    for j in jobs:
        j["width"] = size
        j["height"] = size
        j["shadowAlpha"] = 0.0

    inject = f"""
<script>
window.__JOBS__ = {json.dumps(jobs)};
(async () => {{
  const results = {{}};
  try {{
    for (const job of window.__JOBS__) {{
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
        html_path = Path(tmp) / "run_golems.html"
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
        raise RuntimeError(f"Golem renderer failed. stderr:\n{res.stderr[:800]}")
    j = dom.find("</pre>", i)
    payload = dom[i + len(marker) : j]
    if payload.startswith("ERR:"):
        raise RuntimeError(f"WebGL error: {payload}")

    results = json.loads(payload)
    written: dict[str, Path] = {}
    for name, data_url in results.items():
        raw = base64.b64decode(data_url.split(",", 1)[1])
        rp = out_raw / f"{name}.png"
        rp.write_bytes(raw)
        im = Image.open(rp).convert("RGBA")
        bbox = im.getbbox()
        if bbox:
            pad = 20
            im = im.crop((
                max(0, bbox[0] - pad),
                max(0, bbox[1] - pad),
                min(im.width, bbox[2] + pad),
                min(im.height, bbox[3] + pad),
            ))
            im.save(rp)
        tp = out_tunic / f"{name}.png"
        apply_tunic_filter(rp, tp, outline_size=7, halftone_spacing=7, bloom="scuttler" in name)
        written[name] = tp
    return written


# Amethyst Golem poses (radians), each the animation's own numbers at one moment:
# waitForBeat (amount 1, breath 0); listen (t at sin 0); sing (pitch 0.5, end of a note's 1.5 tick attack, sway 0.69);
# dance (beat at the top of the sway); chime (a wind-chime note with no song: jaw and crystal flick only)
_NOTE_FLICK = {"jaw": {"xRot": 0.55}, "crystal_center": {"xRot": 0.022}, "crystal_left": {"zRot": -0.082},
               "crystal_right": {"zRot": 0.101}, "crystal_back": {"xRot": 0.029}}
AMETHYST_POSES = {
    "amethyst_waiting": {
        "head": {"xRot": 0.2, "yRot": 0.04}, "body": {"xRot": 0.04},
        "right_arm": {"xRot": -0.75, "yRot": -0.55, "zRot": -0.1}, "left_arm": {"xRot": -0.75, "yRot": 0.55, "zRot": 0.1},
    },
    "amethyst_listening": {
        "head": {"xRot": 0.12, "zRot": 0.32}, "right_arm": {"xRot": -2.5, "zRot": 0.55}, "left_arm": {"xRot": -0.25},
    },
    "amethyst_singing": {
        **_NOTE_FLICK,
        "head": {"xRot": -0.43, "zRot": 0.083}, "body": {"zRot": 0.069},
        "right_arm": {"xRot": -0.25, "zRot": 0.419}, "left_arm": {"xRot": -0.25, "zRot": -0.281},
    },
    "amethyst_dancing": {
        "head": {"xRot": 0.25, "zRot": -0.2}, "body": {"zRot": 0.18}, "crystals": {"yRot": 0.15},
        "right_arm": {"zRot": 2.3}, "left_arm": {"zRot": -2.3}, "right_leg": {"xRot": -0.4},
    },
    "amethyst_chime": {**_NOTE_FLICK, "head": {"yRot": 0.3}},
}


def render_amethyst_and_scuttler() -> dict[str, Path]:
    models_dir = REPO / "build/posters/models"
    models_dir.mkdir(parents=True, exist_ok=True)

    am_spec, am_tex = build_amethyst_spec()
    (models_dir / "amethyst_golem.bbmodel").write_text(
        json.dumps(to_bbmodel(am_spec, am_tex), indent=2), encoding="utf-8"
    )

    sc_empty_spec, sc_tex, sc_glow = build_scuttler_spec(with_barrel=False)
    sc_barrel_spec, _, _ = build_scuttler_spec(with_barrel=True)
    (models_dir / "scuttler_golem.bbmodel").write_text(
        json.dumps(to_bbmodel(sc_empty_spec, sc_tex, sc_glow), indent=2), encoding="utf-8"
    )

    jobs = [
        # --- Amethyst Golem poses, from client/golem/AmethystGolemAnimations at one moment each ---
        *[{"name": name, "modelSpec": am_spec, "pose": pose, "glow": 0.0,
           "yawDeg": 30, "pitchDeg": 18, "distance": 74, "target": [0, 11.5, 0], "fovDeg": 28}
          for name, pose in AMETHYST_POSES.items()],
        # --- Scuttler Golem poses ---
        {
            "name": "scuttler_hero",
            "modelSpec": sc_barrel_spec,
            "pose": {
                "head": {"yRot": 0.12, "xRot": -0.06},
            },
            "glow": 1.0,
            "yawDeg": 36, "pitchDeg": 22, "distance": 74, "target": [0, 12.5, -2.0], "fovDeg": 28,
        },
        {
            "name": "scuttler_empty",
            "modelSpec": sc_empty_spec,
            "pose": {
                "head": {"yRot": -0.14},
            },
            "glow": 1.0,
            "yawDeg": -38, "pitchDeg": 24, "distance": 70, "target": [0, 8.0, -1.5], "fovDeg": 28,
        },
        {
            "name": "scuttler_burrow",
            "modelSpec": sc_barrel_spec,
            "pose": {
                "body": {"xRot": 0.45},
                "head": {"xRot": 0.18},
            },
            "glow": 1.0,
            "yawDeg": 38, "pitchDeg": 22, "distance": 76, "target": [0, 11.5, -1.0], "fovDeg": 28,
        },
    ]

    return render_golem_batch(jobs, REPO / "build/posters/renders", REPO / "build/posters/renders_tunic", size=1024)


if __name__ == "__main__":
    render_amethyst_and_scuttler()
