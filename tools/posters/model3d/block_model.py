# dte:A3
"""Vanilla block models from the game jar as viewer specs: every element, per-face UV and element rotation, exactly as the
game builds the block (specs/posters.md, "Field guides"). Model space is block space moved to the viewer's convention:
x - 8, -y, z - 8 (MIRROR_X flips x when a render shows text mirrored)."""
from __future__ import annotations

import base64
import io
import json
import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import vanilla_jar  # noqa: E402

MIRROR_X = True

# Corners of each face from outside: top-left, top-right, bottom-right, bottom-left, in block units
_FACES = {
    "north": (lambda a, b: [(b[0], b[1], a[2]), (a[0], b[1], a[2]), (a[0], a[1], a[2]), (b[0], a[1], a[2])], (0, 0, -1)),
    "south": (lambda a, b: [(a[0], b[1], b[2]), (b[0], b[1], b[2]), (b[0], a[1], b[2]), (a[0], a[1], b[2])], (0, 0, 1)),
    "west": (lambda a, b: [(a[0], b[1], a[2]), (a[0], b[1], b[2]), (a[0], a[1], b[2]), (a[0], a[1], a[2])], (-1, 0, 0)),
    "east": (lambda a, b: [(b[0], b[1], b[2]), (b[0], b[1], a[2]), (b[0], a[1], a[2]), (b[0], a[1], b[2])], (1, 0, 0)),
    "up": (lambda a, b: [(a[0], b[1], a[2]), (b[0], b[1], a[2]), (b[0], b[1], b[2]), (a[0], b[1], b[2])], (0, 1, 0)),
    "down": (lambda a, b: [(a[0], a[1], b[2]), (b[0], a[1], b[2]), (b[0], a[1], a[2]), (a[0], a[1], a[2])], (0, -1, 0)),
}


def _load(name: str) -> dict:
    name = name.removeprefix("minecraft:")
    if "/" not in name:
        name = "block/" + name
    return json.loads(vanilla_jar.read_bytes(f"assets/minecraft/models/{name}.json"))


def _resolved(name: str) -> tuple[list[dict], dict]:
    """A model's elements and texture variables, parents included (a child's own entries win)."""
    chain = []
    model = _load(name)
    chain.append(model)
    while "parent" in model and not model["parent"].endswith("builtin/generated"):
        model = _load(model["parent"])
        chain.append(model)
    textures, elements = {}, []
    for m in reversed(chain):
        textures.update(m.get("textures", {}))
        if "elements" in m:
            elements = m["elements"]
    return elements, textures


def _texture_path(ref: str, textures: dict) -> str:
    seen = 0
    while ref.startswith("#") and seen < 10:
        ref = textures.get(ref[1:], "")
        seen += 1
    return "textures/" + ref.removeprefix("minecraft:") + ".png"


def _rotate(p, rot):
    if not rot or not rot.get("angle"):
        return p
    ox, oy, oz = rot["origin"]
    ang = math.radians(rot["angle"])
    c, s = math.cos(ang), math.sin(ang)
    x, y, z = p[0] - ox, p[1] - oy, p[2] - oz
    axis = rot["axis"]
    if axis == "x":
        y, z = y * c - z * s, y * s + z * c
    elif axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + ox, y + oy, z + oz)


def _to_model(p):
    x = p[0] - 8.0
    return [(-x if MIRROR_X else x), -p[1], p[2] - 8.0]


def block_model_spec(name: str, models: list[str]) -> dict:
    """One viewer spec from one or more vanilla block models drawn together (the brewing stand and its bottles)."""
    atlas_slots: dict[str, int] = {}
    images: list[Image.Image] = []
    quads = []
    for model in models:
        elements, textures = _resolved(model)
        for el in elements:
            a, b = el["from"], el["to"]
            for face, info in el.get("faces", {}).items():
                path = _texture_path(info["texture"], textures)
                if path not in atlas_slots:
                    im = vanilla_jar.open_image(path).convert("RGBA")
                    images.append(im.crop((0, 0, im.width, im.width)))  # first animation frame
                    atlas_slots[path] = len(images) - 1
                slot = atlas_slots[path]
                u0, v0, u1, v1 = info.get("uv", _default_uv(face, a, b))
                corners, normal = _FACES[face]
                pts = [_to_model(_rotate(c, el.get("rotation"))) for c in corners(a, b)]
                n = _to_model(_rotate((normal[0] + 8, normal[1], normal[2] + 8), {**el["rotation"], "origin": [8, 0, 8]}
                                      if el.get("rotation") else None))
                n = [n[0], n[1], n[2]]
                off = slot * 16
                if MIRROR_X:  # mirrored space: reverse the winding, same texture corners
                    quads.append({"p": [pts[1], pts[0], pts[3], pts[2]], "n": n, "uv": [off + u1, v0, off + u0, v1]})
                else:
                    quads.append({"p": pts, "n": n, "uv": [off + u0, v0, off + u1, v1]})
    atlas = Image.new("RGBA", (16 * max(1, len(images)), 16), (0, 0, 0, 0))
    for i, im in enumerate(images):
        atlas.paste(im.resize((16, 16), Image.NEAREST), (16 * i, 0))
    return {
        "name": name,
        "texture_size": [atlas.width, atlas.height],
        "parts": {"root": {"name": "root", "parent": None, "offset": [0.0, 24.0, 0.0], "rotation": [0.0, 0.0, 0.0],
                           "boxes": [{"quads": quads}]}},
        "texture": _uri(atlas),
        "glow_texture": _uri(Image.new("RGBA", atlas.size, (0, 0, 0, 0))),
    }


def _default_uv(face, a, b):
    if face in ("up", "down"):
        return [a[0], a[2], b[0], b[2]]
    if face in ("north", "south"):
        return [a[0], 16 - b[1], b[0], 16 - a[1]]
    return [a[2], 16 - b[1], b[2], 16 - a[1]]


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")
