#!/usr/bin/env python3
# dte:A3,C8
"""Renders for the two-fortresses and Glider field-guide pages (specs/posters.md "Field guides").

  fg_nether_bridge   vanilla's NetherFortressPieces.BridgeStraight (26.4) block for block: deck, parapets, the two
                     arches, the fence inlays on its sides, its pillar ends filled down to the ground;
  fg_sea_bridge      the same piece as a Deep-Sea Fortress builds it (specs/world-tweaks/deepsea-fortresses.md,
                     FortressBlocks and FortressTrim): stone bricks mossy 20 % and cracked 10 % by position, fences as
                     waterlogged prismarine walls, a prismarine brick parapet with a sea lantern where (x + z) % 12 == 3,
                     a prismarine brick band at the top of each pillar fill, sand piled round the pillars' feet;
  fg_glide           a player gliding level on the Glider: HumanoidModel's flight pose (head -pi/4, limbs still), the
                     body tipped -90 - pitch and rolled by flyingYRot in a gentle turn as AvatarRenderer turns it,
                     vanilla's ElytraModel wings (box UV at 22,0, wind deformation 1, the right one mirrored) spread as
                     ElytraAnimationState holds them in level flight (x pi/9, z -pi/2) in the Glider's own wing texture;
                     seen from behind, a little to one side and above, as the third-person camera trails flight; lit
                     from above (camNormals).

  python3 tools/posters/model3d/poses_fortresses_glider.py [name ...]   # -> build/posters/renders_tunic/fg_*.png
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import poses_creepers_drowned  # noqa: E402,F401  (registers the "steve" kind)
import poses_fabricators as pf  # noqa: E402
import poses_undead as pu  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

GLIDER_WINGS = REPO / "mods/bubbas_extra_recipes/src/main/resources/assets/bubbas_extra_recipes/textures/entity/equipment/wings/glider.png"
GROUND = -5   # the ground the pillar ends are filled down to


def bridge_straight() -> dict:
    """BridgeStraight.postProcess as (x, y, z) -> kind: brick, air or fence (with its fence sides), plus pillar fill."""
    cells: dict = {}

    def box(x0, y0, z0, x1, y1, z1, kind):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    cells[(x, y, z)] = kind
    box(0, 3, 0, 4, 4, 18, ("brick",))
    box(1, 5, 0, 3, 7, 18, ("air",))
    box(0, 5, 0, 0, 5, 18, ("brick",))
    box(4, 5, 0, 4, 5, 18, ("brick",))
    box(0, 2, 0, 4, 2, 5, ("brick",))
    box(0, 2, 13, 4, 2, 18, ("brick",))
    box(0, 0, 0, 4, 1, 3, ("brick",))
    box(0, 0, 15, 4, 1, 18, ("brick",))
    for x in range(5):
        for z in (0, 1, 2, 16, 17, 18):
            for y in range(-1, GROUND, -1):
                cells[(x, y, z)] = ("pillar",)
    nse, nsw = ("fence", "north", "south", "east"), ("fence", "north", "south", "west")
    for z, y0 in ((1, 1), (4, 3), (14, 3), (17, 1)):
        box(0, y0, z, 0, 4, z, nse)
        box(4, y0, z, 4, 4, z, nsw)
    return {k: v for k, v in cells.items() if v[0] != "air"}


def _fence_props(kind: tuple, wall: bool) -> dict:
    sides = {"north", "south", "east", "west"}
    if wall:
        return {**{s: ("low" if s in kind else "none") for s in sides}, "up": "true", "waterlogged": "true"}
    return {**{s: ("true" if s in kind else "false") for s in sides}, "waterlogged": "false"}


def nether_cells() -> dict:
    out = {}
    for p, kind in bridge_straight().items():
        if kind[0] == "fence":
            out[p] = ("nether_brick_fence", _fence_props(kind, False))
        else:
            out[p] = ("nether_bricks", {})
    for x in range(-2, 7):
        for z in list(range(-2, 5)) + list(range(14, 21)):
            out[(x, GROUND, z)] = ("netherrack", {})
    return out


def sea_cells() -> dict:
    out = {}
    for (x, y, z), kind in bridge_straight().items():
        if kind[0] == "fence":
            out[(x, y, z)] = ("prismarine_wall", _fence_props(kind, True))
        elif y == 5:
            out[(x, y, z)] = ("sea_lantern" if (x + z) % 12 == 3 else "prismarine_bricks", {})
        elif y == -1:
            out[(x, y, z)] = ("prismarine_bricks", {})
        else:
            r = pf._h(x, y, z, 7)
            out[(x, y, z)] = ("mossy_stone_bricks" if r < 0.2 else "cracked_stone_bricks" if r < 0.3 else "stone_bricks", {})
    feet = [(x, z) for x in range(5) for z in (0, 1, 2, 16, 17, 18)]
    for x in range(-2, 7):
        for z in list(range(-2, 5)) + list(range(14, 21)):
            out[(x, GROUND, z)] = ("sand", {})
            if (x, z) in feet:
                continue
            near = min(max(abs(x - fx), abs(z - fz)) for fx, fz in feet)
            if near == 1 and pf._h(x, GROUND + 1, z, 9) < 0.85 or near == 2 and pf._h(x, GROUND + 1, z, 9) < 0.35:
                out[(x, GROUND + 1, z)] = ("sand", {})
    return out


def bridge(name: str, cells: dict) -> pf.FScene:
    s = pf.FScene(name, cells, floor=1.0)
    s.build()
    return s


# ---------- the Glider in flight ----------

pu.POSES["glide"] = dict(head=(-math.pi / 4, 0.0, 0.0), body=0.0, right_arm=(0.0, 0.0, 0.06), left_arm=(0.0, 0.0, -0.06),
                         right_leg=(0.0, 0.005, 0.005), left_leg=(0.0, -0.005, -0.005))
PITCH = 8.0   # looking a little down, as level gliding does
pu.PLACE["glide"] = ([0.0, 0.0, 0.0], [math.radians(90.0 + PITCH), 0.0, 0.0])


def box_quads(uv, origin, size, uv_size, mirror: bool = False) -> dict:
    """A CubeListBuilder box as explicit quads with the viewer's box UV; mirror() as CubeListBuilder does it: every
    vertex reflected across the box in x, so each face shows its texture flipped and the two x faces trade places."""
    u, v = uv
    x0, y0, z0 = origin
    x1, y1, z1 = x0 + size[0], y0 + size[1], z0 + size[2]
    uw, uh, ud = uv_size
    faces = [
        ([[x0, y0, z0], [x1, y0, z0], [x1, y1, z0], [x0, y1, z0]], [0, 0, -1], (u + ud, v + ud, u + ud + uw, v + ud + uh)),
        ([[x1, y0, z1], [x0, y0, z1], [x0, y1, z1], [x1, y1, z1]], [0, 0, 1], (u + 2 * ud + uw, v + ud, u + 2 * ud + 2 * uw, v + ud + uh)),
        ([[x0, y0, z1], [x0, y0, z0], [x0, y1, z0], [x0, y1, z1]], [-1, 0, 0], (u, v + ud, u + ud, v + ud + uh)),
        ([[x1, y0, z0], [x1, y0, z1], [x1, y1, z1], [x1, y1, z0]], [1, 0, 0], (u + ud + uw, v + ud, u + 2 * ud + uw, v + ud + uh)),
        ([[x0, y0, z1], [x1, y0, z1], [x1, y0, z0], [x0, y0, z0]], [0, -1, 0], (u + ud, v, u + ud + uw, v + ud)),
        ([[x0, y1, z0], [x1, y1, z0], [x1, y1, z1], [x0, y1, z1]], [0, 1, 0], (u + ud + uw, v, u + ud + 2 * uw, v + ud)),
    ]
    quads = []
    for pts, n, rect in faces:
        if mirror:   # reflected, then wound the other way so the same side still faces out
            pts = [[x0 + x1 - p[0], p[1], p[2]] for p in pts]
            pts = [pts[1], pts[0], pts[3], pts[2]]
            n = [-n[0], n[1], n[2]]
            rect = (rect[2], rect[1], rect[0], rect[3])
        quads.append({"p": pts, "n": n, "uv": list(rect)})
    return {"quads": quads}


BANK = -0.2   # AvatarRenderer's flyingYRot: the roll in a gentle turn, the angle between look and travel (radians)


def glide() -> pf.FScene:
    s = pf.FScene("fg_glide", {})
    s.mob("steve", "glide", (0, 0, 0))
    k = f"m{s.n}"
    # setupRotations: X tip, then the Y roll about the body's own long axis
    s._part(f"{k}_roll", f"{k}_pose", [0.0, 0.0, 0.0], [0.0, BANK, 0.0], [])
    for part in ("head", "body", "right_arm", "left_arm", "right_leg", "left_leg"):
        s.parts[f"{k}_{part}"]["parent"] = f"{k}_roll"
    ox, oy = s._atlas(Image.open(GLIDER_WINGS).convert("RGBA"))
    rot_x, rot_z = math.pi / 9, -math.pi / 2   # ElytraAnimationState, level flight (ratio 1)
    g = 1.0                                     # ElytraModel's wind deformation

    def wing(origin, mirror: bool):
        o = [origin[0] - g, origin[1] - g, origin[2] - g]
        size = [10 + 2 * g, 20 + 2 * g, 2 + 2 * g]
        return box_quads([22 + ox, 0 + oy], o, size, [10.0, 20.0, 2.0], mirror)
    # WingsLayer: 2 px behind the body
    s._part(f"{k}_lwing", f"{k}_roll", [5.0, 0.0, 2.0], [rot_x, 0.0, rot_z], [wing([-10.0, 0.0, 0.0], False)])
    s._part(f"{k}_rwing", f"{k}_roll", [-5.0, 0.0, 2.0], [rot_x, 0.0, -rot_z], [wing([0.0, 0.0, 0.0], True)])
    return s


GLIDE_VIEW = (215, 34)   # camera: behind, to one side and above, as the third-person camera trails a turn

CAMERAS = {
    "fg_nether_bridge": dict(eye=(-9.5, 7.5, 21.0), target=(2.0, 0.6, 9.0), ortho=11.5, size=(1300, 1000), scale=0.25),
    "fg_sea_bridge": dict(eye=(-9.5, 7.5, 21.0), target=(2.0, 0.6, 9.0), ortho=11.5, size=(1300, 1000), scale=0.25),
}
SCENES = {"fg_nether_bridge": lambda: bridge("fg_nether_bridge", nether_cells()),
          "fg_sea_bridge": lambda: bridge("fg_sea_bridge", sea_cells())}


def render(only: set[str] | None = None) -> dict:
    from tunic_filter import apply_tunic_filter
    out_raw, out_tunic = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
    out_raw.mkdir(parents=True, exist_ok=True)
    out_tunic.mkdir(parents=True, exist_ok=True)
    done = {}
    for name, cam in CAMERAS.items():
        if only and name not in only:
            continue
        spec = SCENES[name]().spec()
        s = cam["scale"]
        look = [cam["target"][i] - cam["eye"][i] for i in range(3)]
        ln = math.sqrt(sum(v * v for v in look))
        look = [v / ln for v in look]
        layers = pf._layers(spec, cam["eye"], look, True)
        e, t = pf._world(cam["eye"], s), pf._world(cam["target"], s)
        d = [e[i] - t[i] for i in range(3)]
        dist = math.sqrt(sum(v * v for v in d))
        view = dict(yawDeg=math.degrees(math.atan2(d[0], d[2])), pitchDeg=math.degrees(math.asin(d[1] / dist)), distance=dist,
                    target=t, width=cam["size"][0], height=cam["size"][1], shadowAlpha=0.0, glow=1.0, pose={},
                    ortho=True, orthoScale=cam["ortho"] * 16 * s)
        jobs = [{"name": f"{name}_{n}", "modelSpec": pf._scaled(layer, s), **view} for n, layer in enumerate(layers)]
        ims = pf._browser(jobs)
        im = Image.new("RGBA", tuple(cam["size"]), (0, 0, 0, 0))
        for n in range(len(jobs)):
            im.alpha_composite(ims[f"{name}_{n}"])
        im = im.crop(im.getbbox())
        raw = out_raw / f"{name}.png"
        im.save(raw)
        apply_tunic_filter(raw, out_tunic / f"{name}.png", outline_size=3, halftone_spacing=5, bloom=False)
        done[name] = out_tunic / f"{name}.png"
    if not only or "fg_glide" in only:
        job = {"name": "fg_glide", "modelSpec": glide().spec(), "pose": {}, "glow": 0.0, "camNormals": True, "yawDeg": GLIDE_VIEW[0], "pitchDeg": GLIDE_VIEW[1],
               "distance": 160, "target": [0, 22, -4], "fovDeg": 22}
        done |= render_golem_batch([job], out_raw, out_tunic, size=1000)
        im = Image.open(done["fg_glide"])
        im.crop(im.getbbox()).save(done["fg_glide"])
    return done


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
