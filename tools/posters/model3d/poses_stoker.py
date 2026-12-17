#!/usr/bin/env python3
# dte:C8
"""Stoker Golem field guide renders: each pose is StokerGolemAnimations' own numbers at one moment.

  stoker_idle     lit, standing: idle breath at 0 (arms zRot +-0.06), head turned 0.3 by its look
  stoker_carry    carrying mid-stride: walk speed 0.5 at phase 0 (legs +-0.475, body yRot 0.09), CARRY_ARMS -1.2, CARRY_IN 0.42
  stoker_rummage  in a chest, w 1, dig 1: body 0.12, head 0.15, arms -1.35 +- 0.3, yRot -+0.15
  stoker_stoke    heave peak (lift 1): body 0.03, head 0.1, arms -1.5, yRot -+0.3, DOOR_OPEN 1.4, legs 0

Writes build/posters/renders_tunic/stoker_*.png (raw in build/posters/renders/).
"""
from __future__ import annotations

import json
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

from java_to_bbmodel import export_stoker_golem  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402

STOKER_GUIDE_POSES = {
    "stoker_idle": ({
        "head": {"yRot": 0.3},
        "right_arm": {"zRot": 0.06}, "left_arm": {"zRot": -0.06},
    }, 1.0, 30),
    "stoker_carry": ({
        "body": {"yRot": 0.09},
        "right_leg": {"xRot": 0.475}, "left_leg": {"xRot": -0.475},
        "right_arm": {"xRot": -1.2, "yRot": -0.42}, "left_arm": {"xRot": -1.2, "yRot": 0.42},
    }, 1.0, -62),
    "stoker_rummage": ({
        "body": {"xRot": 0.12}, "head": {"xRot": 0.15},
        "right_arm": {"xRot": -1.05, "yRot": -0.15, "zRot": 0.06},
        "left_arm": {"xRot": -1.65, "yRot": 0.15, "zRot": -0.06},
    }, 1.0, 55),
    "stoker_stoke": ({
        "body": {"xRot": 0.03}, "head": {"xRot": 0.1}, "belly": {"xRot": 1.4},
        "right_arm": {"xRot": -1.5, "yRot": -0.3}, "left_arm": {"xRot": -1.5, "yRot": 0.3},
    }, 1.0, -58),
}


def render_stoker_guide() -> dict[str, Path]:
    with tempfile.TemporaryDirectory() as tmp:
        _, json_path = export_stoker_golem(REPO, Path(tmp))
        spec = json.loads(json_path.read_text(encoding="utf-8"))
    jobs = [{"name": name, "modelSpec": spec, "pose": pose, "glow": glow,
             "yawDeg": yaw, "pitchDeg": 19, "distance": 60, "target": [0, 11.2, 0], "fovDeg": 28}
            for name, (pose, glow, yaw) in STOKER_GUIDE_POSES.items()]
    raw, tunic = REPO / "build/posters/renders", REPO / "build/posters/renders_tunic"
    out = render_golem_batch(jobs, raw, tunic, size=1024)
    for name in out:  # lit firebox: bloom on
        apply_tunic_filter(raw / f"{name}.png", tunic / f"{name}.png", outline_size=7, halftone_spacing=7, bloom=True)
    return out


if __name__ == "__main__":
    for n, p in render_stoker_guide().items():
        print("Rendered:", p)
