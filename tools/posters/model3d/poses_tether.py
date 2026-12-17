#!/usr/bin/env python3
# dte:C8
"""Tether Golem field guide renders: each pose is TetherGolemModel.setupAnim's own numbers at one moment.

setupAnim: speed = following ? 0.14 : 0.045; core.yRot = t * speed * 0.4; band_h.yRot = t * speed,
band_h.xRot = sin(t * 0.08) * 0.2; band_v.xRot = -t * speed * 0.85, band_v.zRot = cos(t * 0.07) * 0.25.

  tether_follow_a  following, t 25
  tether_follow_b  following, t 40 (the bands further round: the same golem a moment later)
  tether_park      parked, t 40 (the bands barely turned)

Writes build/posters/renders_tunic/tether_*.png (raw in build/posters/renders/).
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

from render_golems import render_golem_batch  # noqa: E402
from render_tether import build_tether_spec  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402


def tether_pose(t: float, following: bool) -> dict:
    speed = 0.14 if following else 0.045
    return {"core": {"yRot": t * speed * 0.4},
            "band_h": {"yRot": t * speed, "xRot": math.sin(t * 0.08) * 0.2},
            "band_v": {"xRot": -t * speed * 0.85, "zRot": math.cos(t * 0.07) * 0.25}}


TETHER_GUIDE_POSES = {
    "tether_follow_a": tether_pose(25, True),
    "tether_follow_b": tether_pose(40, True),
    "tether_park": tether_pose(40, False),
}


def render_tether_guide() -> dict[str, Path]:
    spec, _, _ = build_tether_spec()
    jobs = [{"name": name, "modelSpec": spec, "pose": pose, "glow": 1.0,
             "yawDeg": 45, "pitchDeg": 30, "distance": 110, "target": [0, 4.5, 0], "fovDeg": 11}
            for name, pose in TETHER_GUIDE_POSES.items()]
    raw, tunic = REPO / "build/posters/renders", REPO / "build/posters/renders_tunic"
    out = render_golem_batch(jobs, raw, tunic, size=1024)
    for name in out:  # glowing core: bloom on
        apply_tunic_filter(raw / f"{name}.png", tunic / f"{name}.png", outline_size=7, halftone_spacing=7, bloom=True)
    return out


if __name__ == "__main__":
    for n, p in render_tether_guide().items():
        print("Rendered:", p)
