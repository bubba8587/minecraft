#!/usr/bin/env python3
"""Render poses of a parsed Minecraft Java EntityModel using headless Chrome + WebGL2.

Outputs crisp transparent-background PNGs under build/posters/renders/.
"""
from __future__ import annotations

import base64
import json
import subprocess
import tempfile
from pathlib import Path
from PIL import Image, ImageFilter

from java_to_bbmodel import export_stoker_golem
from browser import chrome  # noqa: E402

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
VIEWER_HTML = HERE / "viewer.html"


# Exact poses derived from StokerGolemAnimations.java
STOKER_POSES = {
    "hero_lit": {
        "pose": {
            "head": {"xRot": -0.04, "yRot": 0.14},
            "body": {"xRot": 0.02, "yRot": 0.0},
            "right_arm": {"xRot": -0.18, "zRot": 0.09},
            "left_arm": {"xRot": 0.12, "zRot": -0.09},
            "right_leg": {"xRot": 0.10},
            "left_leg": {"xRot": -0.10},
        },
        "glow": 1.0,
        "yawDeg": 30,
        "pitchDeg": 19,
        "distance": 58,
        "target": [0, 11.2, 0],
        "fovDeg": 28,
        "shadowAlpha": 0.0,
    },
    "stoking": {
        # Furnace door swung open (DOOR_OPEN = 1.4 rad), arms heaving upward into firebox
        "pose": {
            "body": {"xRot": 0.08},
            "head": {"xRot": 0.10, "yRot": 0.10},
            "belly": {"xRot": 1.40},
            "right_arm": {"xRot": -1.18, "yRot": -0.30, "zRot": 0.0},
            "left_arm": {"xRot": -1.18, "yRot": 0.30, "zRot": 0.0},
            "right_leg": {"xRot": -0.15},
            "left_leg": {"xRot": 0.12},
        },
        "glow": 1.0,
        "yawDeg": 35,
        "pitchDeg": 18,
        "distance": 59,
        "target": [0, 11.0, 0.8],
        "fovDeg": 28,
        "shadowAlpha": 0.0,
    },
    "carrying": {
        # CARRY_ARMS = -1.2, CARRY_IN = 0.42, mid-stride walk
        "pose": {
            "body": {"yRot": 0.10, "zRot": 0.05},
            "head": {"yRot": -0.08, "zRot": -0.05},
            "right_arm": {"xRot": -1.20, "yRot": -0.42, "zRot": 0.0},
            "left_arm": {"xRot": -1.20, "yRot": 0.42, "zRot": 0.0},
            "right_leg": {"xRot": 0.55},
            "left_leg": {"xRot": -0.55},
        },
        "glow": 0.85,
        "yawDeg": -34,
        "pitchDeg": 19,
        "distance": 58,
        "target": [0, 11.2, 0.5],
        "fovDeg": 28,
        "shadowAlpha": 0.0,
    },
    "back_quarter": {
        # Rear 3/4 view showing chiseled back plate & gilded blackstone veins
        "pose": {
            "head": {"yRot": -0.18},
            "right_arm": {"zRot": 0.07},
            "left_arm": {"zRot": -0.07},
        },
        "glow": 0.9,
        "yawDeg": 146,
        "pitchDeg": 21,
        "distance": 58,
        "target": [0, 11.2, 0],
        "fovDeg": 28,
        "shadowAlpha": 0.20,
    },
}


def render_poses_headless(model_json_path: Path, poses: dict, out_dir: Path, size: int = 1024) -> dict[str, Path]:
    """Launch headless Chrome once to render all poses into PNG files."""
    model_spec = json.loads(model_json_path.read_text(encoding="utf-8"))
    viewer_src = VIEWER_HTML.read_text(encoding="utf-8")

    # Build a runner HTML that renders every pose and writes base64 results into a DOM element
    jobs = []
    for name, cfg in poses.items():
        job = dict(cfg)
        job["name"] = name
        job["width"] = size
        job["height"] = size
        jobs.append(job)

    inject = f"""
<script>
window.__MODEL_SPEC__ = {json.dumps(model_spec)};
window.__JOBS__ = {json.dumps(jobs)};
(async () => {{
  const results = {{}};
  try {{
    for (const job of window.__JOBS__) {{
      const cfg = Object.assign({{}}, job, {{ modelSpec: window.__MODEL_SPEC__ }});
      results[job.name] = await window.renderEntityModel(cfg);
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

    out_dir.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        html_path = Path(tmp) / "run.html"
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
            "--virtual-time-budget=8000",
            "--dump-dom",
            f"file://{html_path}",
        ]
        res = subprocess.run(cmd, capture_output=True, text=True, check=True)
        dom = res.stdout

    marker = '<pre id="out">'
    i = dom.find(marker)
    if i < 0:
        raise RuntimeError(f"Renderer did not produce output. stderr:\n{res.stderr[:800]}")
    j = dom.find("</pre>", i)
    payload = dom[i + len(marker) : j]
    if payload.startswith("ERR:"):
        raise RuntimeError(f"WebGL renderer error: {payload}")

    results = json.loads(payload)
    written: dict[str, Path] = {}
    for name, data_url in results.items():
        b64 = data_url.split(",", 1)[1]
        raw = base64.b64decode(b64)
        p = out_dir / f"stoker_golem_{name}.png"
        p.write_bytes(raw)
        # Trim empty transparent padding while keeping a small balanced margin
        im = Image.open(p).convert("RGBA")
        bbox = im.getbbox()
        if bbox:
            pad = 24
            x0 = max(0, bbox[0] - pad)
            y0 = max(0, bbox[1] - pad)
            x1 = min(im.width, bbox[2] + pad)
            y1 = min(im.height, bbox[3] + pad)
            im = im.crop((x0, y0, x1, y1))
            im.save(p)
        written[name] = p
        print("Rendered:", p, im.size)
    return written


if __name__ == "__main__":
    models_dir = REPO / "build/posters/models"
    renders_dir = REPO / "build/posters/renders"
    _, json_path = export_stoker_golem(REPO, models_dir)
    render_poses_headless(json_path, STOKER_POSES, renders_dir, size=1024)
