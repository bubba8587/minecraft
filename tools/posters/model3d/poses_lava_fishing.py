#!/usr/bin/env python3
# dte:A3
"""Lava fishing field-guide renders (specs/posters.md "Field guides"; specs/world-tweaks/lava-fishing.md,
soulfire-lava.md): a player fishing a Nether lava sea from a netherrack ledge (HumanoidModel's player mesh, the right
arm in its ITEM pose, the cast rod by ItemInHandLayer and handheld_rod's display transform; the bobber and line as
FishingHookRenderer draws them, the line from getPlayerHandPos), a Soulfire Lava pool in soul sand with its bubbles,
and the dripstone that turns a lava cauldron into a Soulfire Lava cauldron.

  python3 tools/posters/model3d/poses_lava_fishing.py     # -> build/posters/renders_tunic/lf_*.png
"""
from __future__ import annotations

import base64
import io
import json
import math
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
from browser import chrome  # noqa: E402
from poses_soulfire import Atlas, _cam, _frame, _merge_block, _part, cube, humanoid_parts  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402

TWEAKS = REPO / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
OUT_RAW = REPO / "build/posters/renders_raw"
OUT_TUNIC = REPO / "build/posters/renders_tunic"
VIEWER = HERE / "viewer.html"
SURFACE = 16 * (1 - 8 / 9)   # a source block's fluid surface, below the block top (px)
HOOK = "textures/entity/fishing/fishing_hook.png"


# ---------- geometry helpers ----------

def quad(atlas: Atlas, key: str, im: Image.Image, pts, n, glow: bool = False, uv=None) -> dict:
    du, dv = atlas.add(key, im, glow=glow)
    u0, v0, u1, v1 = uv or (0, 0, im.width, im.height)
    return {"p": [list(p) for p in pts], "n": list(n), "uv": [du + u0, dv + v0, du + u1, dv + v1]}


def fluid(atlas: Atlas, key: str, tex: Image.Image, cells: set, y: int, sides: bool = True) -> list[dict]:
    """A fluid's surface over cells (x, z) in block layer y (y up), with its side faces where the diorama is cut."""
    top = 8 - 16 * y + SURFACE
    bot = 24 - 16 * y
    out = []
    for x, z in cells:
        x0, x1, z0, z1 = 16 * x - 8, 16 * x + 8, 16 * z - 8, 16 * z + 8
        out.append(quad(atlas, key, tex, [(x0, top, z1), (x1, top, z1), (x1, top, z0), (x0, top, z0)], (0, -1, 0), glow=True))
        if not sides:
            continue
        for (dx, dz), pts, n in (((0, -1), [(x1, top, z0), (x0, top, z0), (x0, bot, z0), (x1, bot, z0)], (0, 0, -1)),
                                 ((0, 1), [(x0, top, z1), (x1, top, z1), (x1, bot, z1), (x0, bot, z1)], (0, 0, 1)),
                                 ((-1, 0), [(x0, top, z0), (x0, top, z1), (x0, bot, z1), (x0, bot, z0)], (-1, 0, 0)),
                                 ((1, 0), [(x1, top, z1), (x1, top, z0), (x1, bot, z0), (x1, bot, z1)], (1, 0, 0))):
            if (x + dx, z + dz) not in cells:
                out.append(quad(atlas, key + "_side", tex, pts, n, glow=False, uv=(0, SURFACE, 16, 16)))
    return out


def billboard(atlas: Atlas, key: str, im: Image.Image, at, size: float, yaw: float, pitch: float, glow: bool) -> dict:
    """A camera-facing sprite centred at `at` (model px), size px wide, as particles and the bobber are drawn."""
    _, r, u = _cam(yaw, pitch)
    h = size / 2
    pt = lambda a, b: [at[i] + h * (r[i] * a + u[i] * b) for i in range(3)]  # noqa: E731
    fwd, _, _ = _cam(yaw, pitch)
    return quad(atlas, key, im, [pt(-1, 1), pt(1, 1), pt(1, -1), pt(-1, -1)], [-c for c in fwd], glow=glow)


def held_rod(atlas: Atlas, cast: bool = True) -> list[dict]:
    """The rod in the right hand: ItemInHandLayer (Rx -90, Ry 180, (1/16, 2/16, -10/16)), handheld_rod's
    thirdperson_righthand (rotation 0 90 55, translation 0 4 2.5, scale 0.85), the generated model's pixel cubes."""
    im = vanilla_jar.open_image(f"textures/item/fishing_rod{'_cast' if cast else ''}.png").convert("RGBA").crop((0, 0, 16, 16))
    du, dv = atlas.add("rod_cast" if cast else "rod", im)
    m = _mul(_rx(math.radians(-90)), _ry(math.radians(180)))
    m = _mul(m, _t(1 / 16, 2 / 16, -10 / 16))
    m = _mul(m, _t(0, 4 / 16, 2.5 / 16))
    m = _mul(m, _mul(_rx(0), _mul(_ry(math.radians(90)), _rz(math.radians(55)))))
    m = _mul(m, _s(0.85))
    m = _mul(m, _t(-0.5, -0.5, -0.5))
    m = _mul(_s(16), m)
    px = im.load()
    out = []
    for j in range(16):
        for i in range(16):
            if px[i, j][3] < 128:
                continue
            x0, x1, y0, y1, z0, z1 = i / 16, (i + 1) / 16, 1 - (j + 1) / 16, 1 - j / 16, 7.5 / 16, 8.5 / 16
            for f in ([(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)], [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
                      [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)], [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
                      [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]):
                pts = [_ap(m, p) for p in f]
                a = [pts[1][c] - pts[0][c] for c in range(3)]
                b = [pts[3][c] - pts[0][c] for c in range(3)]
                n = [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
                ln = math.sqrt(sum(c * c for c in n)) or 1.0
                out.append({"p": pts, "n": [c / ln for c in n], "uv": [du + i + 0.2, dv + j + 0.2, du + i + 0.8, dv + j + 0.8]})
    return out


def _mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def _t(x, y, z):
    return [[1, 0, 0, x], [0, 1, 0, y], [0, 0, 1, z], [0, 0, 0, 1]]


def _s(k):
    return [[k, 0, 0, 0], [0, k, 0, 0], [0, 0, k, 0], [0, 0, 0, 1]]


def _rx(a):
    c, s = math.cos(a), math.sin(a)
    return [[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]]


def _ry(a):
    c, s = math.cos(a), math.sin(a)
    return [[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]]


def _rz(a):
    c, s = math.cos(a), math.sin(a)
    return [[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]


def _ap(m, p):
    return [sum(m[i][k] * (p[k] if k < 3 else 1.0) for k in range(4)) for i in range(3)]


def line_points(hand, hook, steps: int = 16) -> list[tuple[float, float, float]]:
    """FishingHookRenderer's string: from 0.25 above the hook to the hand, y sagging as ya (a^2 + a) / 2 (model px)."""
    start = (hook[0], hook[1] - 4.0, hook[2])
    xa, ya, za = (hand[i] - start[i] for i in range(3))
    return [(start[0] + xa * a, start[1] + ya * (a * a + a) / 2, start[2] + za * a) for a in (k / steps for k in range(steps + 1))]


# ---------- the scenes ----------

def lava_sea(yaw: float, pitch: float) -> tuple[dict, list]:
    """A netherrack ledge one block over a lava sea, a player on it casting; the bobber afloat five blocks out with a
    fish's flame wake coming in (the lava's own particles in place of the water wake, lava-fishing.md)."""
    a = Atlas()
    rack = _frame("textures/block/netherrack.png")
    lava = _frame("textures/block/lava_still.png")
    quads: list[dict] = []
    xs, zs = range(-2, 3), range(-7, 2)
    for x in xs:
        for z in zs:
            quads += cube(a, "rack", rack, x, -3, z)
            if z >= 0:
                quads += cube(a, "rack", rack, x, -2, z)
                quads += cube(a, "rack", rack, x, -1, z)
    quads += fluid(a, "lava", lava, {(x, z) for x in xs for z in zs if z < 0}, -2)
    hook = (0.0, 40 + SURFACE, -5 * 16.0)
    quads.append(billboard(a, "hook", vanilla_jar.open_image(HOOK).convert("RGBA"), hook, 8, yaw, pitch, glow=False))
    flame = vanilla_jar.open_image("textures/particle/flame.png").convert("RGBA")
    ember = vanilla_jar.open_image("textures/particle/lava.png").convert("RGBA")
    for i, d in enumerate((14, 22, 30, 38)):
        ang = math.radians(-35)
        p = (hook[0] + d * math.sin(ang), hook[1] - 1, hook[2] - d * math.cos(ang))
        quads.append(billboard(a, "flame", flame, p, 7 - i * 0.7, yaw, pitch, glow=True))
        if i % 2 == 0:
            quads.append(billboard(a, "ember", ember, (p[0] + 3, p[1] - 3, p[2] + 2), 3.5, yaw, pitch, glow=True))
    parts = {"world": _part("world", None, (0, 0, 0), quads)}
    parts.update(humanoid_parts(a, "steve", "textures/entity/player/wide/steve.png", "p_", player=True))
    parts["p_right_arm"]["boxes"].append({"quads": held_rod(a)})
    hand = (-0.35 * 16, 24 - (1.62 - 0.45) * 16, -0.8 * 16)
    return a.spec("lf_lava_sea", parts), line_points(hand, hook)


ITEM_ARM = {"p_right_arm": {"xRot": -math.pi / 10}, "p_left_arm": {"xRot": 0.0}, "p_head": {"xRot": 0.42}}


def soul_pool(yaw: float, pitch: float) -> tuple[dict, list]:
    """A radius 3 Soulfire Lava pool in soul sand, cut through its middle: one deep at the edge, two in the middle,
    soul soil about it (SoulfireLavaPoolFeature); it bubbles over the soul sand, a soul rising from a pop, and a bobber
    floats at its centre with the soul wake coming in."""
    a = Atlas()
    sand = _frame("textures/block/soul_sand.png")
    soil = _frame("textures/block/soul_soil.png")
    lava = Image.open(TWEAKS / "block/soulfire_lava_still.png").convert("RGBA").crop((0, 0, 16, 16))
    quads: list[dict] = []
    R = 4
    cells = [(x, z) for x in range(-R, R + 1) for z in range(-R, 1)]
    pool = {(x, z) for x, z in cells if x * x + z * z <= 3.2 ** 2}
    deep = {(x, z) for x, z in pool if x * x + z * z <= 1.6 ** 2}
    for x, z in cells:
        quads += cube(a, "sand", sand, x, -3, z)
        if (x, z) not in deep:
            quads += cube(a, "sand", sand, x, -2, z)
        if (x, z) not in pool:
            quads += cube(a, "soil" if (x * 5 + z * 3) % 4 else "sand", soil if (x * 5 + z * 3) % 4 else sand, x, -1, z)
    quads += fluid(a, "soul_lava", lava, pool, -1)
    quads += fluid(a, "soul_lava", lava, deep, -2)
    hook = (0.0, 24 + SURFACE, 0.0)
    quads.append(billboard(a, "hook", vanilla_jar.open_image(HOOK).convert("RGBA"), hook, 8, yaw, pitch, glow=False))
    for k, (bx, bz) in enumerate(((-26, -10), (22, -30), (-6, -44))):
        bub = Image.open(TWEAKS / f"particle/soul_lava_bubble_{2 + 2 * k}.png").convert("RGBA")
        quads.append(billboard(a, f"bub{k}", bub, (bx, 24 + SURFACE - 3, bz), 9, yaw, pitch, glow=True))
    soul = vanilla_jar.open_image("textures/particle/soul_6.png").convert("RGBA")
    quads.append(billboard(a, "soul", soul, (-26, 24 + SURFACE - 10, -10), 12, yaw, pitch, glow=True))
    # the line rises toward an angler out of the picture, up and to the camera's side
    hand = (-150.0, -330.0, 150.0)
    return a.spec("lf_soul_pool", {"world": _part("world", None, (0, 0, 0), quads)}), line_points(hand, hook)


def drip(yaw: float, pitch: float) -> tuple[dict, list]:
    """Soulfire Lava above a block, pointed dripstone under it, a full lava cauldron below catching the drip."""
    a = Atlas()
    lava = Image.open(TWEAKS / "block/soulfire_lava_still.png").convert("RGBA").crop((0, 0, 16, 16))
    world = fluid(a, "soul_lava", lava, {(0, 0)}, 4)
    blocks = _merge_block(a, "dripstone_block", ["dripstone_block"], dy=3)
    blocks += _merge_block(a, "tip", ["pointed_dripstone_down_tip"], dy=2)
    blocks += _merge_block(a, "cauldron", ["lava_cauldron"], dy=0, glow=False)
    flame = vanilla_jar.open_image("textures/particle/soul_fire_flame.png").convert("RGBA")
    world.append(billboard(a, "drop", flame, (0, 8 - 16 * 1 + 4, 0), 5, yaw, pitch, glow=True))
    return a.spec("lf_drip", {"world": _part("world", None, (0, 0, 0), world), "blocks": _part("blocks", None, (0, 24, 0), blocks)}), []


def cauldron(soul: bool) -> dict:
    a = Atlas()
    quads = _merge_block(a, "cauldron", ["lava_cauldron"])
    spec = a.spec("lf_cauldron_soul" if soul else "lf_cauldron", {"root": _part("root", None, (0, 24, 0), quads)})
    if soul:
        spec = _swap_lava(spec)
    return spec


def _swap_lava(spec: dict) -> dict:
    """The lava cauldron's lava_still slot repainted with Soulfire Lava (soulfire_lava_cauldron.json's only change)."""
    tex = Image.open(io.BytesIO(base64.b64decode(spec["texture"].split(",", 1)[1]))).convert("RGBA")
    lava = vanilla_jar.open_image("textures/block/lava_still.png").convert("RGBA").crop((0, 0, 16, 16)).resize((16, 16))
    soul = Image.open(TWEAKS / "block/soulfire_lava_still.png").convert("RGBA").crop((0, 0, 16, 16))
    glow = Image.new("RGBA", tex.size, (0, 0, 0, 0))
    for x0 in range(0, tex.width, 16):
        for y0 in range(0, tex.height, 16):
            if tex.crop((x0, y0, x0 + 16, y0 + 16)).tobytes() == lava.tobytes():
                tex.paste(soul, (x0, y0))
                glow.paste(soul, (x0, y0))
    return {**spec, "texture": _uri(tex), "glow_texture": _uri(glow)}


def shrink(spec: dict, line: list, k: float = 0.5) -> tuple[dict, list]:
    """The whole scene scaled by k about the origin (the viewer's far plane is 200 px away), line and all."""
    parts = {}
    for n, p in spec["parts"].items():
        boxes = [{"quads": [{**q, "p": [[c * k for c in pt] for pt in q["p"]]} for q in b["quads"]]} for b in p["boxes"]]
        parts[n] = {**p, "offset": [c * k for c in p["offset"]], "boxes": boxes}
    return {**spec, "parts": parts}, [tuple(c * k for c in pt) for pt in line]


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


# ---------- rendering, with the camera kept so the line can be inked after ----------

def project(cam: dict, size: int, p) -> tuple[float, float]:
    """viewer.html's camera: model -> world (x, 24 - y, -z), lookAt, perspective; to pixels."""
    w = (p[0], 24 - p[1], -p[2])
    yaw, pitch = math.radians(cam["yawDeg"]), math.radians(cam["pitchDeg"])
    t, d = cam["target"], cam["distance"]
    eye = (t[0] + d * math.cos(pitch) * math.sin(yaw), t[1] + d * math.sin(pitch), t[2] + d * math.cos(pitch) * math.cos(yaw))
    zf = [eye[i] - t[i] for i in range(3)]
    zl = math.sqrt(sum(c * c for c in zf))
    zf = [c / zl for c in zf]
    xf = [zf[2], 0.0, -zf[0]]
    xl = math.sqrt(sum(c * c for c in xf))
    xf = [c / xl for c in xf]
    yf = [zf[1] * xf[2] - zf[2] * xf[1], zf[2] * xf[0] - zf[0] * xf[2], zf[0] * xf[1] - zf[1] * xf[0]]
    rel = [w[i] - eye[i] for i in range(3)]
    vx, vy, vz = (sum(rel[i] * v[i] for i in range(3)) for v in (xf, yf, zf))
    f = 1 / math.tan(math.radians(cam["fovDeg"]) / 2)
    nx, ny = f * vx / -vz, f * vy / -vz
    return (nx + 1) / 2 * size, (1 - ny) / 2 * size


def jobs() -> list[tuple[dict, dict, list]]:
    out = []
    cam = dict(yawDeg=-72, pitchDeg=30, distance=190, target=[0, 14, 22], fovDeg=34)
    spec, line = shrink(*lava_sea(cam["yawDeg"], cam["pitchDeg"]))
    out.append((spec, {**cam, "pose": ITEM_ARM}, line))
    cam = dict(yawDeg=152, pitchDeg=30, distance=190, target=[0, 8, 16], fovDeg=34)
    spec, line = shrink(*soul_pool(cam["yawDeg"], cam["pitchDeg"]))
    out.append((spec, {**cam, "pose": {}}, line))
    cam = dict(yawDeg=35, pitchDeg=14, distance=190, target=[0, 28, 0], fovDeg=34)
    spec, _ = drip(cam["yawDeg"], cam["pitchDeg"])
    out.append((spec, {**cam, "pose": {}}, []))
    blk = dict(yawDeg=35, pitchDeg=30, distance=120, target=[0, 8, 0], fovDeg=16, pose={})
    out.append((cauldron(False), blk, []))
    out.append((cauldron(True), blk, []))
    return out


def _run(batch: list[dict], size: int) -> dict[str, Image.Image]:
    src = VIEWER.read_text(encoding="utf-8")
    inject = ("<script>window.__JOBS__ = " + json.dumps(batch) + ";(async () => { const r = {}; try { for (const j of window.__JOBS__)"
              " { r[j.name] = await window.renderEntityModel(j); } document.title='DONE'; const pre=document.createElement('pre');"
              " pre.id='out'; pre.textContent=JSON.stringify(r); document.body.appendChild(pre); } catch (e) {"
              " const pre=document.createElement('pre'); pre.id='out'; pre.textContent='ERR: '+(e && e.stack ? e.stack : String(e));"
              " document.body.appendChild(pre); } })();</script>")
    with tempfile.TemporaryDirectory() as tmp:
        page = Path(tmp) / "lava.html"
        page.write_text(src.replace("</body>", inject + "</body>"), encoding="utf-8")
        res = subprocess.run([chrome(), "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--use-gl=angle",
                              "--use-angle=swiftshader", "--enable-webgl", "--ignore-gpu-blocklist", "--virtual-time-budget=20000",
                              "--dump-dom", f"file://{page}"], capture_output=True, text=True, check=True)
    dom = res.stdout
    i = dom.find('<pre id="out">')
    payload = dom[i + 14: dom.find("</pre>", i)]
    if i < 0 or payload.startswith("ERR:"):
        raise RuntimeError(f"render failed: {payload[:400] or res.stderr[:400]}")
    return {k: Image.open(io.BytesIO(base64.b64decode(v.split(",", 1)[1]))).convert("RGBA") for k, v in json.loads(payload).items()}


def render(only: set[str] | None = None, size: int = 1400) -> dict[str, Path]:
    OUT_RAW.mkdir(parents=True, exist_ok=True)
    OUT_TUNIC.mkdir(parents=True, exist_ok=True)
    todo = [(s, c, ln) for s, c, ln in jobs() if not only or s["name"] in only]
    batch = [{"name": s["name"], "modelSpec": s, "glow": 1.0, "width": size, "height": size, "shadowAlpha": 0.0, **c} for s, c, _ in todo]
    images = _run(batch, size)
    out = {}
    for spec, cam, line in todo:
        name = spec["name"]
        im = images[name]
        bbox = im.getbbox()
        pts = [project(cam, size, p) for p in line]
        if pts:
            bbox = (min(bbox[0], *(x for x, _ in pts)), min(bbox[1], *(y for _, y in pts)),
                    max(bbox[2], *(x for x, _ in pts)), max(bbox[3], *(y for _, y in pts)))
        pad = 24
        box = (int(max(0, bbox[0] - pad)), int(max(0, bbox[1] - pad)), int(min(size, bbox[2] + pad)), int(min(size, bbox[3] + pad)))
        raw = OUT_RAW / f"{name}.png"
        im.crop(box).save(raw)
        dst = OUT_TUNIC / f"{name}.png"
        apply_tunic_filter(raw, dst, outline_size=7, halftone_spacing=7, bloom=True)
        if line:
            fin = Image.open(dst).convert("RGBA")
            d = ImageDraw.Draw(fin)
            d.line([(x - box[0], y - box[1]) for x, y in pts], fill=(24, 18, 22, 255), width=3, joint="curve")
            fin.save(dst)
        out[name] = dst
    return out


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
