#!/usr/bin/env python3
"""Parse a Minecraft Java EntityModel (LayerDefinition / CubeListBuilder) and export:
  1. A Blockbench .bbmodel file (loadable directly in Blockbench)
  2. A clean JSON model spec for the headless 3D poster renderer

Strictly uses base 16x entity textures (never 32x resourcepacks).
"""
from __future__ import annotations

import base64
import json
import re
import uuid
from pathlib import Path
from PIL import Image


def _uid() -> str:
    return str(uuid.uuid4())


def parse_java_entity_model(java_path: Path) -> dict:
    """Parse createBodyLayer() from a Minecraft Java EntityModel source file.

    Supports:
      - MeshDefinition().transformed(p -> p.translated(x, y, z))
      - <parent>.addOrReplaceChild("name", CubeListBuilder.create()..., PartPose.offset(x, y, z))
      - .texOffs(u, v).addBox(x, y, z, dx, dy, dz) (multiple boxes per part)
      - LayerDefinition.create(mesh, texW, texH)
    """
    src = java_path.read_text(encoding="utf-8")

    # Texture size
    m_layer = re.search(r"LayerDefinition\.create\s*\(\s*\w+\s*,\s*(\d+)\s*,\s*(\d+)\s*\)", src)
    tex_w, tex_h = (int(m_layer.group(1)), int(m_layer.group(2))) if m_layer else (64, 64)

    # Root transform (e.g. translated(0.0F, 24.0F, 0.0F))
    root_offset = [0.0, 0.0, 0.0]
    m_trans = re.search(
        r"\.translated\s*\(\s*([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*\)",
        src,
    )
    if m_trans:
        root_offset = [float(m_trans.group(1)), float(m_trans.group(2)), float(m_trans.group(3))]

    # Map Java variable name -> part name (root starts as "root")
    var_to_part = {"root": "root"}
    parts: dict[str, dict] = {
        "root": {
            "name": "root",
            "parent": None,
            "offset": root_offset,
            "rotation": [0.0, 0.0, 0.0],
            "boxes": [],
        }
    }

    # Find each addOrReplaceChild(...) statement
    # Pattern captures optional `PartDefinition <var> = ` and `<parentVar>.addOrReplaceChild("name", ...);`
    stmt_re = re.compile(
        r"(?:PartDefinition\s+(\w+)\s*=\s*)?(\w+)\.addOrReplaceChild\s*\(\s*\"([^\"]+)\"\s*,(.*?)\)\s*;",
        re.DOTALL,
    )
    box_re = re.compile(
        r"\.texOffs\s*\(\s*(\d+)\s*,\s*(\d+)\s*\)\s*\.addBox\s*\(\s*"
        r"([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*,\s*"
        r"([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*\)",
        re.DOTALL,
    )
    pose_off_re = re.compile(
        r"PartPose\.offset\s*\(\s*([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*\)"
    )
    pose_off_rot_re = re.compile(
        r"PartPose\.offsetAndRotation\s*\(\s*"
        r"([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*,\s*"
        r"([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*,\s*([-\d.]+)[fFdD]?\s*\)"
    )

    for m in stmt_re.finditer(src):
        var_name, parent_var, part_name, body = m.groups()
        parent_name = var_to_part.get(parent_var, parent_var)
        if var_name:
            var_to_part[var_name] = part_name

        offset = [0.0, 0.0, 0.0]
        rotation = [0.0, 0.0, 0.0]
        m_or = pose_off_rot_re.search(body)
        if m_or:
            offset = [float(m_or.group(1)), float(m_or.group(2)), float(m_or.group(3))]
            rotation = [float(m_or.group(4)), float(m_or.group(5)), float(m_or.group(6))]
        else:
            m_o = pose_off_re.search(body)
            if m_o:
                offset = [float(m_o.group(1)), float(m_o.group(2)), float(m_o.group(3))]

        boxes = []
        for bm in box_re.finditer(body):
            u, v = int(bm.group(1)), int(bm.group(2))
            x, y, z = float(bm.group(3)), float(bm.group(4)), float(bm.group(5))
            dx, dy, dz = float(bm.group(6)), float(bm.group(7)), float(bm.group(8))
            boxes.append({
                "uv": [u, v],
                "origin": [x, y, z],
                "size": [dx, dy, dz],
            })

        parts[part_name] = {
            "name": part_name,
            "parent": parent_name,
            "offset": offset,
            "rotation": rotation,
            "boxes": boxes,
        }

    return {
        "name": java_path.stem,
        "texture_size": [tex_w, tex_h],
        "parts": parts,
    }


def _png_data_url(path: Path) -> str:
    raw = path.read_bytes()
    return "data:image/png;base64," + base64.b64encode(raw).decode("ascii")


def to_bbmodel(model: dict, texture_path: Path, glow_path: Path | None = None) -> dict:
    """Convert parsed Minecraft Java EntityModel into a Blockbench .bbmodel (modded_entity format).

    Coordinate mapping from Minecraft Java ModelPart (Y-down, floor at y=24) to Blockbench (Y-up, floor at y=0):
      bb_x = mc_x
      bb_y = 24 - mc_y  (for absolute world positions)
      bb_z = mc_z
    """
    parts = model["parts"]
    tex_w, tex_h = model["texture_size"]

    # Compute world pivot of each part in MC space (Y-down, root usually at y=24)
    mc_pivots: dict[str, list[float]] = {}

    def get_mc_pivot(name: str) -> list[float]:
        if name in mc_pivots:
            return mc_pivots[name]
        p = parts[name]
        ox, oy, oz = p["offset"]
        if p["parent"] is None:
            res = [ox, oy, oz]
        else:
            px, py, pz = get_mc_pivot(p["parent"])
            res = [px + ox, py + oy, pz + oz]
        mc_pivots[name] = res
        return res

    for pname in parts:
        get_mc_pivot(pname)

    elements = []
    part_cube_uuids: dict[str, list[str]] = {pname: [] for pname in parts}

    for pname, p in parts.items():
        px, py, pz = mc_pivots[pname]
        for idx, b in enumerate(p["boxes"]):
            bx, by, bz = b["origin"]
            dx, dy, dz = b["size"]
            # MC world min/max
            wx0, wx1 = px + bx, px + bx + dx
            wy0_mc, wy1_mc = py + by, py + by + dy
            wz0, wz1 = pz + bz, pz + bz + dz
            # Convert Y-down (floor=24) to Blockbench Y-up (floor=0)
            bb_from = [wx0, 24.0 - wy1_mc, wz0]
            bb_to = [wx1, 24.0 - wy0_mc, wz1]
            cid = _uid()
            part_cube_uuids[pname].append(cid)
            elements.append({
                "name": f"{pname}_{idx}" if len(p["boxes"]) > 1 else pname,
                "box_uv": True,
                "rescale": False,
                "locked": False,
                "from": bb_from,
                "to": bb_to,
                "autouv": 0,
                "color": 0,
                "origin": [px, 24.0 - py, pz],
                "uv_offset": b["uv"],
                "type": "cube",
                "uuid": cid,
            })

    # Build hierarchical outliner tree
    children_map: dict[str | None, list[str]] = {}
    for pname, p in parts.items():
        children_map.setdefault(p["parent"], []).append(pname)

    def build_group(pname: str) -> dict:
        px, py, pz = mc_pivots[pname]
        children = list(part_cube_uuids[pname])
        for child_name in children_map.get(pname, []):
            children.append(build_group(child_name))
        return {
            "name": pname,
            "origin": [px, 24.0 - py, pz],
            "color": 0,
            "uuid": _uid(),
            "export": True,
            "mirror_uv": False,
            "isOpen": True,
            "locked": False,
            "visibility": True,
            "autouv": 0,
            "children": children,
        }

    outliner = [build_group(r) for r in children_map.get(None, [])]

    textures = [
        {
            "path": str(texture_path),
            "name": texture_path.name,
            "folder": "",
            "namespace": "",
            "id": "0",
            "particle": False,
            "render_mode": "default",
            "visible": True,
            "mode": "bitmap",
            "saved": True,
            "uuid": _uid(),
            "source": _png_data_url(texture_path),
        }
    ]
    if glow_path and glow_path.exists():
        textures.append({
            "path": str(glow_path),
            "name": glow_path.name,
            "folder": "",
            "namespace": "",
            "id": "1",
            "particle": False,
            "render_mode": "emissive",
            "visible": True,
            "mode": "bitmap",
            "saved": True,
            "uuid": _uid(),
            "source": _png_data_url(glow_path),
        })

    return {
        "meta": {
            "format_version": "4.10",
            "model_format": "modded_entity",
            "box_uv": True,
        },
        "name": model["name"],
        "model_identifier": model["name"].lower(),
        "visible_box": [1, 1, 0],
        "variable_placeholders": "",
        "variable_placeholder_buttons": [],
        "timeline_setups": [],
        "unhandled_root_fields": {},
        "resolution": {"width": tex_w, "height": tex_h},
        "elements": elements,
        "outliner": outliner,
        "textures": textures,
    }


def export_stoker_golem(repo_root: Path, out_dir: Path) -> tuple[Path, Path]:
    java_path = (
        repo_root
        / "mods/bubbas_world_tweaks/src/client/java/io/github/bubba8587/bubbas_world_tweaks/client/golem/stoker/StokerGolemModel.java"
    )
    tex_dir = (
        repo_root
        / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures/entity/stoker_golem"
    )
    base_tex = tex_dir / "stoker_golem.png"
    glow_tex = tex_dir / "stoker_golem_glow.png"

    # Guardrail: verify 16x base resolution (64x64), never 32x (128x128)
    with Image.open(base_tex) as im:
        assert im.size == (64, 64), f"Expected 64x64 base texture, got {im.size}"

    model = parse_java_entity_model(java_path)
    out_dir.mkdir(parents=True, exist_ok=True)

    bb_path = out_dir / "stoker_golem.bbmodel"
    bb_data = to_bbmodel(model, base_tex, glow_tex)
    bb_path.write_text(json.dumps(bb_data, indent=2), encoding="utf-8")

    # Also write compact renderer JSON with embedded base64 textures
    render_spec = {
        "name": model["name"],
        "texture_size": model["texture_size"],
        "parts": model["parts"],
        "texture": _png_data_url(base_tex),
        "glow_texture": _png_data_url(glow_tex),
    }
    json_path = out_dir / "stoker_golem.model.json"
    json_path.write_text(json.dumps(render_spec, indent=2), encoding="utf-8")
    return bb_path, json_path


if __name__ == "__main__":
    root = Path(__file__).resolve().parents[3]
    out = root / "build/posters/models"
    bb, js = export_stoker_golem(root, out)
    print("Exported Blockbench model:", bb)
    print("Exported renderer JSON:   ", js)
