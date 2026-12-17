#!/usr/bin/env python3
# dte:C8
"""Scuttler Golem field guide renders: each pose is ScuttlerGolemAnimations' own numbers at one moment (deltas on the rest pose).

  scuttler_carry  barrel held, ribs upright (0); mid-stride, gait speed 1 at pos pi/2 (legs -+0.55, body zRot 0.07,
                  gaster yRot -0.116 zRot 0.05 xRot 0.05, petiole yRot -0.08, feelers xRot 0.15)
  scuttler_empty  no barrel: ribs splay to EMPTY_RIB_FLARE 0.62 (0.40 past the model's 0.22); head turned 0.15
  scuttler_sink   digging in with its barrel, sunk 0.5 (churn 1) at t 0: body 0.15, head 0.2, fangs +-0.3, feelers 0.5,
                  gaster -0.3, petiole -0.1, ribs grip 0.12, legs paddling at phase i * 2.1
  scuttler_wait   at a blocked drop-off: the front left leg at the top of its tap (zRot -0.5, xRot -0.35)

Writes build/posters/renders_tunic/scuttler_*.png (raw in build/posters/renders/).
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

from render_golems import build_scuttler_spec, render_golem_batch  # noqa: E402


def _sink_legs() -> dict:
    out = {}
    for i in range(3):
        ph = i * 2.1
        out[f"left_leg_{i}"] = {"xRot": -math.sin(ph) * 0.7, "zRot": -max(0.0, math.cos(ph)) * 0.5}
        out[f"right_leg_{i}"] = {"xRot": -math.sin(ph + math.pi) * 0.7, "zRot": max(0.0, math.cos(ph + math.pi)) * 0.5}
    return out


def _ribs(z: float, back: float) -> dict:
    return {**{f"left_rib_{i}": {"zRot": z} for i in range(2)}, **{f"right_rib_{i}": {"zRot": -z} for i in range(2)},
            **{f"back_rib_{i}": {"xRot": back} for i in range(2)}}


SCUTTLER_GUIDE_POSES = {
    "scuttler_carry": (True, {
        "left_leg_0": {"xRot": -0.55}, "left_leg_1": {"xRot": 0.55}, "left_leg_2": {"xRot": -0.55},
        "right_leg_0": {"xRot": 0.55}, "right_leg_1": {"xRot": -0.55}, "right_leg_2": {"xRot": 0.55},
        "body": {"zRot": 0.07}, "head": {"zRot": -0.05, "yRot": 0.1}, "petiole": {"yRot": -0.08},
        "gaster": {"yRot": -0.116, "zRot": 0.05, "xRot": 0.05},
        "left_antenna": {"xRot": 0.15}, "right_antenna": {"xRot": 0.15},
    }, 36),
    "scuttler_empty": (False, {**_ribs(0.40, -0.40), "head": {"yRot": -0.15}}, -38),
    "scuttler_sink": (True, {
        **_sink_legs(), **_ribs(-0.12, 0.12),
        "body": {"xRot": 0.15}, "head": {"xRot": 0.2}, "gaster": {"xRot": -0.3}, "petiole": {"xRot": -0.1},
        "left_mandible": {"yRot": 0.3}, "right_mandible": {"yRot": -0.3},
        "left_antenna": {"xRot": 0.5}, "right_antenna": {"xRot": 0.5},
    }, 36),
    "scuttler_wait": (True, {"left_leg_0": {"zRot": -0.5, "xRot": -0.35}, "head": {"zRot": 0.08}}, -36),
}


def render_scuttler_guide() -> dict[str, Path]:
    specs = {b: build_scuttler_spec(with_barrel=b)[0] for b in (False, True)}
    jobs = [{"name": name, "modelSpec": specs[barrel], "pose": pose, "glow": 1.0,
             "yawDeg": yaw, "pitchDeg": 22, "distance": 74, "target": [0, 11.0, -2.0], "fovDeg": 28}
            for name, (barrel, pose, yaw) in SCUTTLER_GUIDE_POSES.items()]
    return render_golem_batch(jobs, REPO / "build/posters/renders", REPO / "build/posters/renders_tunic", size=1024)


if __name__ == "__main__":
    for n, p in render_scuttler_guide().items():
        print("Rendered:", p)
