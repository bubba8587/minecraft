#!/usr/bin/env python3
# dte:A3
"""Spiders and Slime Geodes field-guide renders (specs/posters.md "Field guides"): vanilla's SpiderModel, PigModel and
SlimeModel (26.4 source) posed as specs/spiders/ and specs/slimes.md make them: sleepers upside down in a cave nest's
cobwebs (LivingEntityRenderer's upside-down flip), dropping and reeling head down (PixelStrands.headDown), the thread
and cocoon silk as the mod's pixel strands in cobweb's three colours, the victim hanging below the spider's head; a
giant at 1.75 and a little spider at 0.5 (the scale attribute); a Slime Geode built by SlimeGeodeFeature's own layout
(radius 8, mouth cut 0.22 forward, mud rind, honey, slime lining with Budding Slime, mud seeping into the stone).
Slimes' outer cubes are see-through: drawn in a second pass and laid over the first at their texture's alpha.

  python3 tools/posters/model3d/poses_spiders_slimes.py [name ...]   # -> build/posters/renders_tunic/ss_*.png
"""
from __future__ import annotations

import copy
import math
import random
import sys
import tempfile
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
import poses_undead as pu  # noqa: E402
import poses_creepers_drowned as cd  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402

RAW, TUNIC = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
MOB_TEX = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"
# PixelStrands.PALETTE: vanilla cobweb's colours
SILK = [(255, 255, 255), (228, 233, 233), (196, 206, 210)]
SWAMP_GRASS = (106, 112, 57)   # GrassColor in swamps (the dry noise band), lifted for the top as the creepers' grass is
SWAMP_TOP = tuple(min(255, int(c * 1.9)) for c in SWAMP_GRASS)
OUTER_ALPHA = 0.6   # slime.png's outer cube is 180/255; a little under, so the face reads through print

pu.POSES.update({
    # held below a reeling spider: hanging, arms and legs loose (HeldVictimPoseMixin keeps a standing pose)
    "hang": dict(head=(-0.3, 0.0, 0.0), body=0.0, right_arm=(-0.25, 0.0, 0.25), left_arm=(-0.15, 0.0, -0.3),
                 right_leg=(0.12, 0.0, 0.04), left_leg=(-0.08, 0.0, -0.04)),
    # walking (HumanoidModel walk swing, mid-stride)
    "walk": dict(head=(0.05, 0.0, 0.0), body=0.0, right_arm=(0.45, 0.0, 0.05), left_arm=(-0.45, 0.0, -0.05),
                 right_leg=(-0.5, 0.0, 0.0), left_leg=(0.5, 0.0, 0.0)),
    # looking up at a ceiling
    "lookup": dict(head=(-0.6, 0.0, 0.0), body=0.0, right_arm=(0.0, 0.0, 0.08), left_arm=(0.0, 0.0, -0.08),
                   right_leg=(0.0, 0.0, 0.0), left_leg=(0.0, 0.0, 0.0)),
})
for _p in ("hang", "walk", "lookup"):
    pu.PLACE[_p] = ([0.0, 0.0, 0.0], [0.0, 0.0, 0.0])
pu.PLACE["cocooned"] = ([0.0, 16.0, 0.0], [0.0, 0.0, math.pi])
pu.POSES["cocooned"] = dict(pu.POSES["standing"])

# SpiderModel.createSpiderBodyLayer: (name, uv, box origin, size, pivot, rotation)
_L = math.pi / 4
_M = 0.58119464
SPIDER = [
    ("head", (32, 4), (-4, -4, -8), (8, 8, 8), (0, 15, -3), (0, 0, 0)),
    ("body0", (0, 0), (-3, -3, -3), (6, 6, 6), (0, 15, 0), (0, 0, 0)),
    ("body1", (0, 12), (-5, -4, -6), (10, 8, 12), (0, 15, 9), (0, 0, 0)),
    ("rhl", (18, 0), (-15, -1, -1), (16, 2, 2), (-4, 15, 2), (0, _L, -_L)),
    ("lhl", (18, 0), (-1, -1, -1), (16, 2, 2), (4, 15, 2), (0, -_L, _L)),
    ("rmhl", (18, 0), (-15, -1, -1), (16, 2, 2), (-4, 15, 1), (0, math.pi / 8, -_M)),
    ("lmhl", (18, 0), (-1, -1, -1), (16, 2, 2), (4, 15, 1), (0, -math.pi / 8, _M)),
    ("rmfl", (18, 0), (-15, -1, -1), (16, 2, 2), (-4, 15, 0), (0, -math.pi / 8, -_M)),
    ("lmfl", (18, 0), (-1, -1, -1), (16, 2, 2), (4, 15, 0), (0, math.pi / 8, _M)),
    ("rfl", (18, 0), (-15, -1, -1), (16, 2, 2), (-4, 15, -1), (0, -_L, -_L)),
    ("lfl", (18, 0), (-1, -1, -1), (16, 2, 2), (4, 15, -1), (0, _L, _L)),
]
# PigModel (QuadrupedModel legSize 6)
PIG = [
    ("head", (0, 0), (-4, -4, -8), (8, 8, 8), (0, 12, -6), (0, 0, 0)),
    ("snout", (16, 16), (-2, 0, -9), (4, 3, 1), (0, 12, -6), (0, 0, 0)),
    ("body", (28, 8), (-5, -10, -7), (10, 16, 8), (0, 11, 2), (math.pi / 2, 0, 0)),
    ("rhl", (0, 16), (-2, 0, -2), (4, 6, 4), (-3, 18, 7), (0, 0, 0)),
    ("lhl", (0, 16), (-2, 0, -2), (4, 6, 4), (3, 18, 7), (0, 0, 0)),
    ("rfl", (0, 16), (-2, 0, -2), (4, 6, 4), (-3, 18, -5), (0, 0, 0)),
    ("lfl", (0, 16), (-2, 0, -2), (4, 6, 4), (3, 18, -5), (0, 0, 0)),
]


def flat(rgb) -> Image.Image:
    return Image.new("RGBA", (16, 16), tuple(rgb) + (255,))


def mod_tex(path: str) -> Image.Image:
    return Image.open(MOB_TEX / f"{path}.png").convert("RGBA")


def faces(name: str) -> dict:
    """Six face textures of a full block by name (the creepers scenes' blocks, plus this spread's)."""
    if name in cd.BLOCKS:
        return cd.BLOCKS[name]
    if name == "honey_block":
        f = {"top": cd.tex("honey_block_top"), "bottom": cd.tex("honey_block_bottom"), "side": cd.tex("honey_block_side")}
    elif name == "muddy_mangrove_roots":
        f = {"top": cd.tex("muddy_mangrove_roots_top"), "bottom": cd.tex("muddy_mangrove_roots_top"), "side": cd.tex("muddy_mangrove_roots_side")}
    elif name == "budding_slime":
        t = mod_tex("block/budding_slime")
        f = {"top": t, "bottom": t, "side": t}
    elif name == "swamp_grass":
        side = cd.tex("grass_block_side")
        side.alpha_composite(cd.tex("grass_block_side_overlay", SWAMP_GRASS))
        f = {"top": cd.tex("grass_block_top", SWAMP_TOP), "bottom": cd.tex("dirt"), "side": side}
    elif name == "podzol":
        f = {"top": cd.tex("podzol_top"), "bottom": cd.tex("dirt"), "side": cd.tex("podzol_side")}
    elif name.startswith("silk"):
        t = flat(SILK[int(name[-1])])
        f = {"top": t, "bottom": t, "side": t}
    else:
        return cd.faces(name)
    for k, im in f.items():
        if im.getpixel((0, 0))[3] < 255 and name != "budding_slime":
            px = im.load()
            for y in range(16):
                for x in range(16):
                    r, g, b, a = px[x, y]
                    px[x, y] = (r, g, b, 255)
    cd.BLOCKS[name] = f
    return f


SOLID = {"stone", "deepslate", "mud", "packed_mud", "muddy_mangrove_roots", "honey_block", "honeycomb_block", "slime_block",
         "budding_slime", "podzol", "dirt", "spruce_log", "grass", "coarse_dirt", "tuff"}


class Stage(cd.World):
    """The creepers World with culled solid blocks, cobweb crosses, spiders, pigs, slimes, silk pixels and an overall
    scale (the viewer's far plane is 200 px from the eye)."""

    def __init__(self, name: str, k: float = 1.0):
        super().__init__(name)
        self.k = k
        self.solid: dict[tuple, str] = {}

    def put(self, name: str, cell) -> None:
        self.solid[tuple(cell)] = name

    def flush(self) -> None:
        """Every collected solid block, with only the faces that border a non-solid cell."""
        # outward normal in model space -> the neighbouring cell's offset in world cells
        step = {(0, 0, -1): (0, 0, -1), (0, 0, 1): (0, 0, 1), (1, 0, 0): (-1, 0, 0), (-1, 0, 0): (1, 0, 0),
                (0, -1, 0): (0, 1, 0), (0, 1, 0): (0, -1, 0)}
        quads = []
        for (x, y, z), name in self.solid.items():
            lo = (-16 * x - 8, 24 - 16 * (y + 1), 16 * z - 8)
            hi = (-16 * x + 8, 24 - 16 * y, 16 * z + 8)
            for q in cd.cube_quads(self._atlas, lo, hi, faces(name)):
                d = step[tuple(q["n"])]
                if (x + d[0], y + d[1], z + d[2]) not in self.solid:
                    quads.append(q)
        self.parts["root"]["boxes"].append({"quads": quads})
        self.solid = {}

    def cobweb(self, cell) -> None:
        """Vanilla's cobweb: the cross model, two diagonal planes."""
        im = self.__dict__.setdefault("_web", vanilla_jar.open_image("textures/block/cobweb.png").convert("RGBA"))
        ox, oy = self._atlas(im)
        x, y, z = cell
        cx, cz = -16 * x, 16 * z
        y0, y1 = 24 - 16 * y, 24 - 16 * (y + 1)
        e = 8 * 0.98
        quads = []
        for (ax, az), (bx, bz) in (((-e, -e), (e, e)), ((-e, e), (e, -e))):
            p = [[cx + ax, y1, cz + az], [cx + bx, y1, cz + bz], [cx + bx, y0, cz + bz], [cx + ax, y0, cz + az]]
            n = [az - bz, 0.0, bx - ax]
            ln = math.hypot(n[0], n[2])
            quads.append({"p": p, "n": [n[0] / ln, 0.0, n[2] / ln], "uv": [ox + 0.02, oy + 0.02, ox + 15.98, oy + 15.98]})
        self.parts["root"]["boxes"].append({"quads": quads})

    def _creature(self, rows, sheet: Image.Image, cell, yaw: float, scale: float, mode: str, extra=None) -> str:
        """Model parts under a cell (yaw) and a pose pivot: stand, upside (LivingEntityRenderer's upside-down flip about
        the feet, hung from cell's y), headdown (PixelStrands.headDown about the box's middle, half = 7.2 x scale)."""
        ox, oy = self._atlas(sheet)
        self.n += 1
        k = f"e{self.n}"
        self.parts[f"{k}_cell"] = {"name": f"{k}_cell", "parent": "root", "offset": [-16.0 * cell[0], -16.0 * cell[1], 16.0 * cell[2]],
                                   "rotation": [0.0, yaw, 0.0], "boxes": []}
        half = 24.0 - 7.2 * scale
        if mode == "upside":
            piv, rot = [0.0, 24.0, 0.0], [0.0, 0.0, math.pi]
        elif mode == "headdown":
            piv, rot = [0.0, half, 0.0], [math.pi / 2, 0.0, 0.0]
        else:
            piv, rot = [0.0, 24.0, 0.0], [0.0, 0.0, 0.0]
        self.parts[f"{k}_pose"] = {"name": f"{k}_pose", "parent": f"{k}_cell", "offset": piv, "rotation": rot, "boxes": []}
        for name, uv, origin, size, pivot, r in rows:
            off = [pivot[0] * scale - piv[0], 24 - (24 - pivot[1]) * scale - piv[1], pivot[2] * scale - piv[2]]
            rr = list(r)
            if extra and name in extra:
                rr = [rr[i] + extra[name][i] for i in range(3)]
            self.parts[f"{k}_{name}"] = {"name": f"{k}_{name}", "parent": f"{k}_pose", "offset": off, "rotation": rr,
                                         "boxes": [{"uv": [uv[0] + ox, uv[1] + oy], "origin": [c * scale for c in origin],
                                                    "size": [c * scale for c in size], "uv_size": list(size)}]}
        return k

    def spider(self, cell, yaw: float = 0.0, scale: float = 1.0, mode: str = "stand", head=(0.0, 0.0), step: float = 0.0) -> str:
        """Vanilla spider (spider.png, its eyes layer laid on); step: the walk's leg swing (setupAnim, speed 1)."""
        sheet = vanilla_jar.open_image("textures/entity/spider/spider.png").convert("RGBA")
        sheet.alpha_composite(vanilla_jar.open_image("textures/entity/spider/spider_eyes.png").convert("RGBA"))
        extra = {"head": (head[1], head[0], 0.0)}
        if step:
            p = step * 0.6662
            sw = [-(math.cos(p * 2 + o) * 0.4) for o in (0.0, math.pi, math.pi / 2, math.pi * 1.5)]
            st = [abs(math.sin(p + o) * 0.4) for o in (0.0, math.pi, math.pi / 2, math.pi * 1.5)]
            for i, (r, l) in enumerate((("rhl", "lhl"), ("rmhl", "lmhl"), ("rmfl", "lmfl"), ("rfl", "lfl"))):
                extra[r] = (0.0, sw[i], st[i])
                extra[l] = (0.0, -sw[i], -st[i])
        return self._creature(SPIDER, sheet, cell, yaw, scale, mode, extra)

    def pig(self, cell, yaw: float = 0.0, mode: str = "stand", head=(0.0, 0.0)) -> str:
        sheet = vanilla_jar.open_image("textures/entity/pig/pig_temperate.png").convert("RGBA")
        return self._creature(PIG, sheet, cell, yaw, 1.0, mode, {"head": (head[1], head[0], 0.0), "snout": (head[1], head[0], 0.0)})

    def slime(self, cell, size: int, yaw: float = 0.0) -> None:
        """SlimeModel: inner cube, eyes and mouth; the outer cube as its own part (drawn in the see-through pass).
        AbstractCubeMobRenderer scales the model by size (0.999 x size)."""
        sheet = vanilla_jar.open_image("textures/entity/slime/slime.png").convert("RGBA")
        px = sheet.load()
        for y in range(sheet.height):
            for x in range(sheet.width):
                r, g, b, a = px[x, y]
                if a:
                    px[x, y] = (r, g, b, 255)
        ox, oy = self._atlas(sheet)
        self.n += 1
        k = f"s{self.n}"
        s = 0.999 * size
        self.parts[f"{k}_cell"] = {"name": f"{k}_cell", "parent": "root", "offset": [-16.0 * cell[0], -16.0 * cell[1], 16.0 * cell[2]],
                                   "rotation": [0.0, yaw, 0.0], "boxes": []}

        def box(uv, origin, sz):
            o = [origin[0] * s, 24 - (24 - origin[1]) * s, origin[2] * s]
            return {"uv": [uv[0] + ox, uv[1] + oy], "origin": o, "size": [c * s for c in sz], "uv_size": list(sz)}
        self.parts[f"{k}_inner"] = {"name": f"{k}_inner", "parent": f"{k}_cell", "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0],
                                    "boxes": [box((0, 16), (-3, 17, -3), (6, 6, 6)), box((32, 0), (-3.25, 18, -3.5), (2, 2, 2)),
                                              box((32, 4), (1.25, 18, -3.5), (2, 2, 2)), box((32, 8), (0, 21, -3.5), (1, 1, 1))]}
        self.parts[f"{k}_outer"] = {"name": f"{k}_outer", "parent": f"{k}_cell", "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0],
                                    "boxes": [box((0, 0), (-4, 16, -4), (8, 8, 8))]}

    def silk(self, points: list[tuple[float, float, float]], seed: int = 0) -> None:
        """PixelStrands.trace: points stepped at half a texel, one pixel per 1/16 cell, coloured by a hash into cobweb's
        three greys; each pixel a small cube 1.25 texels across (OVERLAP)."""
        cell = 1 / 16
        quads = []
        last = None
        seen = set()
        for i in range(len(points) - 1):
            a, b = points[i], points[i + 1]
            steps = max(1, math.ceil(math.dist(a, b) / (cell * 0.5)))
            for kk in range(steps + 1):
                w = [a[j] + (b[j] - a[j]) * kk / steps for j in range(3)]
                c = tuple(math.floor(w[j] / cell) for j in range(3))
                if c == last or c in seen:
                    continue
                last = c
                seen.add(c)
                h = ((c[0] * 73856093) ^ (c[1] * 19349663) ^ (c[2] * 83492791) ^ seed) >> 7 & 15
                col = 0 if h < 7 else (1 if h < 13 else 2)
                x, y, z = ((c[j] + 0.5) * cell for j in range(3))
                hh = cell * 0.5 * 1.25 * 16
                vx, vy, vz = -16 * x, 24 - 16 * y, 16 * z
                quads += cd.cube_quads(self._atlas, (vx - hh, vy - hh, vz - hh), (vx + hh, vy + hh, vz + hh), faces(f"silk{col}"))
        self.parts["root"]["boxes"].append({"quads": quads})

    def thread(self, x: float, z: float, y0: float, y1: float) -> None:
        self.silk([(x, y0, z), (x, y1, z)])

    def cocoon(self, centre, length: float, radius: float, horizontal: bool = False, yaw: float = 0.0, seed: int = 7,
               anchor_y: float | None = None) -> None:
        """SilkCocoonRenderer.build at full silk: two spirals wound opposite ways (a turn every 0.22, 12 steps a turn),
        narrower at the ends, four lengthwise strands, and the thread (or a sling's two) up to its anchor."""
        rnd = random.Random(seed)
        if horizontal:
            axis = (-math.sin(yaw), 0.0, math.cos(yaw))
        else:
            axis = (0.0, 1.0, 0.0)
        up = (0.0, 1.0, 0.0)
        side = (1.0, 0.0, 0.0) if abs(axis[1]) > 0.9 else _norm(_cross(axis, up))
        other = _norm(_cross(axis, side))
        turns = max(4, round(length / 0.22))
        steps = turns * 12

        def at(t, a, r):
            return tuple(centre[j] + axis[j] * (t - 0.5) * length + side[j] * math.cos(a) * r + other[j] * math.sin(a) * r for j in range(3))
        for d in (-1, 1):
            ph = rnd.random() * math.pi * 2
            self.silk([at(kk / steps, ph + d * kk / steps * turns * math.pi * 2, radius * (0.55 + 0.45 * math.sin(math.pi * kk / steps)))
                       for kk in range(steps + 1)])
        for m in range(4):
            a = m * math.pi / 2 + rnd.random() * 0.6
            self.silk([at(kk / 8, a, radius * (0.5 + 0.5 * math.sin(math.pi * kk / 8)) + 0.02) for kk in range(9)])
        if anchor_y is not None:
            ties = ([at(0.82, 0, 0), at(0.18, 0, 0)] if horizontal else [at(1.0, 0, 0)])
            for tie in ties:
                top = (tie[0], tie[1] + radius * 0.8, tie[2]) if horizontal else tie
                self.silk([top, (top[0], anchor_y, top[2])])

    def spec(self, mode: str = "dry", frame: list | None = None) -> dict:
        """dry: without slimes' outer cubes; full: with them; anchors: the frame's corner cubes alone. Everything is
        scaled by k, then the frame's cubes (viewer-world points at the view's corners) pin every pass's crop."""
        if self.solid:
            self.flush()
        outers = {n: p for n, p in self.parts.items() if n.endswith("_outer")}
        if mode == "dry":
            for n in outers:
                self.parts[n] = dict(outers[n], boxes=[])
        out = super().spec("dry")
        self.parts.update(outers)
        if self.k != 1.0:
            _scale(out, self.k)
        if frame:
            quads = []
            for wx, wy, wz in frame:
                mx, my, mz = wx, 24 - wy, -wz
                quads += cd.cube_quads(self._atlas, (mx - 1.5, my - 1.5, mz - 1.5), (mx + 1.5, my + 1.5, mz + 1.5), faces("stone"))
            # the atlas grew: rebuild the texture
            tex = super().spec("dry")["texture"]
            out["texture"] = tex
            from PIL import Image as _I
            out["texture_size"] = list(_I.open(__import__("io").BytesIO(__import__("base64").b64decode(tex.split(",", 1)[1]))).size)
            anchors = {"name": "frame", "parent": None, "offset": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0], "boxes": [{"quads": quads}]}
            if mode == "anchors":
                out["parts"] = {"frame": anchors}
            else:
                out["parts"]["frame"] = anchors
        return out


def _cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def _norm(v):
    ln = math.sqrt(sum(c * c for c in v)) or 1.0
    return tuple(c / ln for c in v)


def _scale(spec: dict, k: float) -> None:
    """Shrink a spec about model (0, 24, 0), the ground under the root, so it fits the viewer's depth range."""
    for name, p in spec["parts"].items():
        if p["parent"] is None:
            p["offset"] = [p["offset"][0] * k, 24 + (p["offset"][1] - 24) * k, p["offset"][2] * k]
            base = (0.0, 24.0, 0.0)
        else:
            p["offset"] = [c * k for c in p["offset"]]
            base = (0.0, 0.0, 0.0)
        for b in p["boxes"]:
            if "quads" in b:
                for q in b["quads"]:
                    q["p"] = [[base[0] + (v[0] - base[0]) * k, base[1] + (v[1] - base[1]) * k, base[2] + (v[2] - base[2]) * k] for v in q["p"]]
            else:
                b["origin"] = [c * k for c in b["origin"]]
                b["size"] = [c * k for c in b["size"]]


def target(x: float, y: float, z: float, k: float = 1.0) -> list[float]:
    """The viewer's world point for a block-space point (viewer world = (x, 24 - y_model, -z_model))."""
    return [-16 * x * k, 24 - k * (24 - 16 * y), -16 * z * k]


# ---------- spiders ----------

def spider_card() -> Stage:
    s = Stage("ss_spider")
    s.spider((0, 0, 0), yaw=0.0, head=(0.1, -0.15))
    return s


ROOM_TOP = 13   # ceiling's underside: 13 blocks of air over the floor at y 0 (a tall room: at least 10)


def nest_room(name: str) -> Stage:
    """A tall cave room in section, 3 deep: stone floor and back wall, a ceiling with the nest's cobwebs (9-15 within
    3 of the middle, a few a second block down near it)."""
    s = Stage(name)
    for x in range(-3, 4):
        for z in range(-1, 3):
            s.put("stone", (x, -1, z))
            s.put("stone", (x, ROOM_TOP, z))
            s.put("stone", (x, ROOM_TOP + 1, z))
        for y in range(0, ROOM_TOP):
            s.put("stone", (x, y, 2))
    for c in ((0, 12, 0), (1, 12, 0), (-1, 12, 1), (-2, 12, 0), (2, 12, 1), (0, 12, 1), (1, 12, 1), (-1, 12, 0),
              (0, 11, 0), (0, 11, 1), (-2, 12, 1), (1, 11, 1)):
        s.cobweb(c)
    # the nest's spun web: strands from the cobweb core out to the ceiling and back wall, sagging a little
    for a, b in (((0.5, 11.3, 0.6), (-3.0, 12.9, 0.2)), ((0.5, 11.6, 0.6), (3.4, 12.9, 0.4)), ((0.4, 11.2, 1.0), (-3.4, 9.4, 1.95)),
                 ((0.8, 11.4, 1.0), (3.4, 8.8, 1.95)), ((0.2, 11.0, 0.6), (-1.6, 7.6, 1.95)), ((1.0, 11.2, 0.6), (2.0, 6.9, 1.95)),
                 ((-2.6, 12.9, 0.3), (3.2, 10.2, 1.95)), ((-3.2, 10.6, 1.95), (2.8, 12.9, 0.1))):
        mid = tuple((a[i] + b[i]) / 2 for i in range(3))
        sag = math.dist(a, b) * 0.06
        s.silk([a, (mid[0], mid[1] - sag, mid[2]), b], seed=3)
    return s


def nest(stage: str) -> Stage:
    s = nest_room(f"ss_nest_{stage}")
    sleepers = [(-1.4, 0.6), (1.5, 0.4)]
    drop_x = 0.2
    if stage == "sleep":
        for x, z in sleepers + [(drop_x, 0.1)]:
            s.spider((x, ROOM_TOP, z), yaw=0.4 * x, mode="upside")
        s.mob("steve", "walk", (drop_x, 0, -0.2), yaw=-math.pi / 2)
    elif stage == "drop":
        for x, z in sleepers:
            s.spider((x, ROOM_TOP, z), yaw=0.4 * x, mode="upside")
        y = 4.6
        s.spider((drop_x, y, 0.1), yaw=math.pi / 2, mode="headdown")
        s.thread(drop_x, 0.1, y + 0.9 + 0.3, ROOM_TOP - 0.5)
        s.mob("steve", "lookup", (drop_x, 0, -0.2), yaw=0.0)
    elif stage == "reel":
        for x, z in sleepers:
            s.spider((x, ROOM_TOP, z), yaw=0.4 * x, mode="upside")
        y = 7.2
        s.spider((drop_x, y, 0.1), yaw=math.pi / 2, mode="headdown")
        s.thread(drop_x, 0.1, y + 0.9 + 0.3, ROOM_TOP - 0.5)
        s.mob("steve", "hang", (drop_x, y - 1.8 - 0.05 + 0.15, 0.0), yaw=0.0)
    elif stage == "wrap":
        for x, z in sleepers:
            s.spider((x, ROOM_TOP, z), yaw=0.4 * x, mode="upside")
        # the cocoon tied at the victim's feet under the nest, the spider back up on the ceiling beside it
        base = ROOM_TOP - 0.15 - 2.0
        s.mob("steve", "cocooned", (drop_x, base, 0.1), yaw=0.0)
        s.cocoon((drop_x, base + 1.0, 0.1), 2.0, 0.4, anchor_y=ROOM_TOP - 0.02, seed=11)
        s.spider((-0.3, ROOM_TOP, 0.9), yaw=0.3, mode="upside")
    return s


def miss() -> Stage:
    """A miss: the bottom of the drop, a block over the floor, dangling head down on its thread for a second."""
    s = Stage("ss_miss")
    for x in (-1, 0, 1):
        for z in (0, 1):
            s.put("stone", (x, -1, z))
    s.spider((0, 1.0, 0.5), mode="headdown")
    s.thread(0, 0.5, 1.0 + 1.2, 4.2)
    return s


def cocoon_pig() -> Stage:
    """A pig slung lengthwise in a horizontal cocoon from two threads (SilkCocoon.horizontal)."""
    s = Stage("ss_cocoon_pig")
    s.pig((0, 0, 0), yaw=0.0)
    s.cocoon((0, 0.45, -0.3), 1.2, 0.9 * 0.5 + 0.06, horizontal=True, yaw=0.0, anchor_y=1.8, seed=5)
    return s


def lineup() -> Stage:
    """Little spider (0.5), spider (1), giant (1.75) and a player, on a podzol strip from a lair's glade."""
    s = Stage("ss_lineup")
    for x in range(-3, 6):
        for z in (0, 1):
            s.put("podzol", (x, -1, z))
    s.spider((-2.4, 0, 0.5), yaw=0.35, scale=0.5)
    s.spider((-0.9, 0, 0.5), yaw=0.35, scale=1.0)
    s.spider((1.9, 0, 0.6), yaw=0.35, scale=1.75, head=(0.0, -0.2))
    s.mob("steve", "standing", (4.6, 0, 0.6), yaw=-0.5)
    return s


def giant_card() -> Stage:
    s = Stage("ss_giant")
    s.spider((0, 0, 0), yaw=0.0, scale=1.75, head=(0.05, -0.2), step=1.2)
    return s


def giant_pig() -> Stage:
    """Livestock first: a giant turning from the player to a pig close by."""
    s = Stage("ss_lure")
    for x in range(-3, 4):
        for z in (0, 1):
            s.put("podzol", (x, -1, z))
    s.spider((0.2, 0, 0.6), yaw=math.pi / 2, scale=1.75, head=(0.0, 0.0), step=0.8)
    s.pig((2.9, 0, 0.6), yaw=math.pi / 2 + 0.3)
    return s


# ---------- slimes ----------

def slime_fig(size: int) -> Stage:
    s = Stage(f"ss_slime{size}")
    s.slime((0, 0, 0), size, yaw=0.0)
    e = 0.3 * size + 0.2
    return s


def slime_card() -> Stage:
    s = Stage("ss_slime")
    s.slime((0, 0, 0), 2, yaw=-0.25)
    return s


def bud_block() -> Stage:
    """A Budding Slime block, a Small Slime just spat out of its top face."""
    s = Stage("ss_bud")
    s.put("budding_slime", (0, 0, 0))
    s.slime((0, 1.25, 0), 1, yaw=-0.3)
    return s


GEODE_R = 8


def geode_plan(radius: int = GEODE_R, centre=(8, 20, 8), seed: int = 4) -> dict:
    """SlimeGeodeFeature.buildGeode's layout, the mouth to world -Z, its buds and the seep into the stone round it."""
    rnd = random.Random(seed)
    cx, cy, cz = centre
    inner, mid, outer = radius - 2.6, radius - 1.4, radius
    plan = {}

    def shell(x, y, z):
        d = math.sqrt((x - cx) ** 2 + (y - cy) ** 2 + (z - cz) ** 2)
        wob = ((((x * 73 + y * 19 + z * 37) & 15) / 15.0) - 0.5) * 0.55
        return d + wob
    for x in range(cx - radius, cx + radius + 1):
        for y in range(cy - radius, cy + radius + 1):
            for z in range(cz - radius, cz + radius + 1):
                d = shell(x, y, z)
                if d > outer:
                    continue
                dy = y - cy
                forward = -(z - cz)
                if forward > radius * 0.22 and dy >= -(radius // 3):
                    layer = "air"
                elif d <= inner:
                    layer = "slime_block" if -inner - 0.5 <= dy <= -inner + 1.0 else "air"
                elif d <= mid:
                    layer = "lining"
                elif d <= outer - 0.9:
                    layer = "honey_block" if rnd.random() < 0.65 else "honeycomb_block"
                else:
                    layer = "mud"
                plan[(x, y, z)] = layer

    def mud():
        r = rnd.random()
        return "mud" if r < 0.55 else ("packed_mud" if r < 0.9 else "muddy_mangrove_roots")
    for p, layer in plan.items():
        if layer == "mud":
            plan[p] = mud()
    lining = [p for p, l in plan.items() if l == "lining"]
    for p in lining:
        plan[p] = "slime_block"
    exposed = [p for p in lining if any(plan.get((p[0] + d[0], p[1] + d[1], p[2] + d[2]), "stone") == "air"
                                         for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)))]
    rnd.shuffle(exposed)
    n = min(len(exposed), max(4, min(14, round(len(exposed) * 0.12))))
    for p in exposed[:n]:
        plan[p] = "budding_slime"
    # seep: stone within 4 of the shell, 70 % at the shell thinning to none
    box = radius + 4
    for x in range(cx - box, cx + box + 1):
        for y in range(cy - box, cy + box + 1):
            for z in range(cz - box, cz + box + 1):
                if (x, y, z) in plan:
                    continue
                beyond = shell(x, y, z) - radius
                ch = 0.0 if beyond <= 0 or beyond >= 4 else 0.7 * (1 - beyond / 4)
                plan[(x, y, z)] = "~" + (mud() if rnd.random() < ch else "stone")
    return plan


def _smooth(t: float) -> float:
    t = min(1.0, max(0.0, t))
    return t * t * (3 - 2 * t)


def geode() -> Stage:
    """A swamp geode as SlimeGeodeFeature and SlimeGeodeBlend leave it: centre 2 over the ground's air (groundY + 2),
    the mouth to the front; the earth mound rising to the shell's widest point behind and beside it, easing out 8-12
    past the shell with a ragged edge, down to the mouth's sill in front; mud seeping into the ground within 4 of the
    shell; three slimes on the cavity floor (Large 4 + Medium 2 + Small 1 of 8). A square plot, cut out of the swamp."""
    k = 0.4
    s = Stage("ss_geode", k=k)
    cx, cy, cz = 8, 20, 8
    r = GEODE_R
    plan = geode_plan()
    rnd = random.Random(9)
    shell = {p: b for p, b in plan.items() if not b.startswith("~")}
    ground = cy - 3          # the swamp's top solid block (groundY - 1)
    bottom = cy - r - 2
    half = 13
    phase = 1.3
    solid = {}
    for dx in range(-half, half + 1):
        for dz in range(-half, half + 1):
            dist = math.hypot(dx, dz)
            wave = 0.5 + 0.5 * math.sin(3.0 * math.atan2(dz, dx) + phase)
            reach = 12 * (1.0 - 0.3 * wave)
            rise = 1.0 - _smooth((dist - r) / reach)
            facing = -dz / max(1.0, dist)
            front = _smooth((facing - 0.05) / (0.45 - 0.05))
            top = cy + (0.0 + (-(r // 3) - 1 - 0.0) * front)
            target_y = math.floor(ground + (top - ground) * rise + 0.5) if rise > 0 else ground
            target_y = max(ground, target_y)
            x, z = cx + dx, cz + dz
            for y in range(bottom, target_y + 1):
                if (x, y, z) in shell:
                    continue
                solid[(x, y, z)] = "dirt"
            if (x, target_y, z) in solid and (x, target_y + 1, z) not in shell:
                solid[(x, target_y, z)] = "swamp_grass"
    for p in list(solid):
        x, y, z = p
        d = math.sqrt((x - cx) ** 2 + (y - cy) ** 2 + (z - cz) ** 2) + ((((x * 73 + y * 19 + z * 37) & 15) / 15.0) - 0.5) * 0.55
        beyond = d - r
        ch = 0.0 if beyond <= 0 or beyond >= 4 else 0.7 * (1 - beyond / 4)
        if rnd.random() < ch:
            q = rnd.random()
            solid[p] = "mud" if q < 0.55 else ("packed_mud" if q < 0.9 else "muddy_mangrove_roots")
    for (x, y, z), b in list(shell.items()) + list(solid.items()):
        if b != "air":
            s.put(b, (x - cx, y - cy, z - cz))
    s.flush()
    floor = geode_floor()
    s.slime((-1.8, floor, 0.6), 4, yaw=0.4)
    s.slime((2.0, floor, -0.8), 2, yaw=-0.5)
    s.slime((0.4, floor, -2.4), 1, yaw=0.2)
    return s


def geode_floor() -> int:
    plan = geode_plan()
    col = [y for (x, y, z), b in plan.items() if x == 8 and z == 8 and b in ("slime_block", "budding_slime") and y < 20]
    return max(col) + 1 - 20


# ---------- rendering ----------

def scenes() -> list[tuple[Stage, dict, bool]]:
    """(scene, camera, see-through slimes)."""
    card = dict(yawDeg=-34, pitchDeg=16, distance=92, target=[0, 10, 0], fovDeg=26)
    nest_cam = dict(yawDeg=-14, pitchDeg=6, ortho=True, orthoScale=142, distance=150, target=target(0, 6.6, 0.5))
    fig = dict(yawDeg=-30, pitchDeg=18, ortho=True, orthoScale=80, distance=150, target=[0, 16, 0])
    out = [
        (spider_card(), card, False),
        (giant_card(), dict(card, distance=150, target=[0, 14, 0]), False),
        (lineup(), dict(yawDeg=-24, pitchDeg=12, ortho=True, orthoScale=70, distance=150, target=target(1.2, 1.0, 0.5)), False),
        (giant_pig(), dict(yawDeg=-30, pitchDeg=14, ortho=True, orthoScale=60, distance=150, target=target(1.2, 0.8, 0.6)), False),
        (miss(), dict(yawDeg=-20, pitchDeg=8, ortho=True, orthoScale=48, distance=150, target=target(0, 2.0, 0.5)), False),
        (cocoon_pig(), dict(yawDeg=-70, pitchDeg=10, ortho=True, orthoScale=30, distance=150, target=target(0, 0.9, 0)), False),
    ]
    out += [(nest(st), nest_cam, False) for st in ("sleep", "drop", "reel", "wrap")]
    out += [(slime_fig(n), fig, True) for n in (1, 2, 4, 8)]
    out += [(slime_card(), card, True), (bud_block(), dict(fig, orthoScale=26, target=[0, 4, 0]), True)]
    out.append((geode(), dict(yawDeg=-26, pitchDeg=30, ortho=True, orthoScale=140, distance=100, target=target(0, -3, 0, 0.4)), True))
    return out


def compose(name: str, see_through: bool, anchored: bool) -> Path:
    """The dry pass, the full pass's slime outers laid over it at their alpha, anchors cut out, cropped, printed."""
    dry = Image.open(RAW / f"{name}__dry.png").convert("RGBA")
    full = Image.open(RAW / f"{name}__full.png").convert("RGBA") if see_through else dry
    anc = Image.open(RAW / f"{name}__anchors.png").convert("RGBA") if anchored else None
    if dry.size != full.size or (anc and anc.size != dry.size):
        raise RuntimeError(f"{name}: passes cropped differently")
    pd, pf = dry.load(), full.load()
    pa = anc.load() if anc else None
    out = Image.new("RGBA", dry.size, (0, 0, 0, 0))
    po = out.load()
    for y in range(dry.height):
        for x in range(dry.width):
            if pa and pa[x, y][3] > 0:
                continue
            d, f = pd[x, y], pf[x, y]
            if see_through and f[3] > 128 and f[:3] != d[:3]:
                if d[3] < 128:
                    po[x, y] = f[:3] + (int(255 * OUTER_ALPHA),)
                else:
                    po[x, y] = tuple(int(d[i] * (1 - OUTER_ALPHA) + f[i] * OUTER_ALPHA) for i in range(3)) + (255,)
            else:
                po[x, y] = d
    bbox = out.getbbox()
    pad = 20
    out = out.crop((max(0, bbox[0] - pad), max(0, bbox[1] - pad), min(out.width, bbox[2] + pad), min(out.height, bbox[3] + pad)))
    out.save(RAW / f"{name}.png")
    for k in ("dry", "full", "anchors"):
        (RAW / f"{name}__{k}.png").unlink(missing_ok=True)
    return apply_tunic_filter(RAW / f"{name}.png", TUNIC / f"{name}.png", outline_size=7, halftone_spacing=7, bloom=False)


def frame(cam: dict) -> list[tuple[float, float, float]]:
    """Four points at the view's corners, in the target's plane: off every model, they pin each pass's crop."""
    yaw, pitch = math.radians(cam.get("yawDeg", 32)), math.radians(cam.get("pitchDeg", 18))
    d = cam.get("distance", 44)
    t = cam.get("target", [0, 10.5, 0])
    eye = (t[0] + d * math.cos(pitch) * math.sin(yaw), t[1] + d * math.sin(pitch), t[2] + d * math.cos(pitch) * math.cos(yaw))
    f = _norm(tuple(t[i] - eye[i] for i in range(3)))
    right = _norm(_cross(f, (0.0, 1.0, 0.0)))
    up = _cross(right, f)
    r = cam["orthoScale"] * 0.99 if cam.get("ortho") else d * math.tan(math.radians(cam.get("fovDeg", 30)) / 2) * 0.99
    return [tuple(t[i] + a * r * right[i] + b * r * up[i] for i in range(3)) for a in (-1, 1) for b in (-1, 1)]


def _quads(spec: dict) -> int:
    return sum(len(b["quads"]) if "quads" in b else 6 for p in spec["parts"].values() for b in p["boxes"])


def render(only: set[str] | None = None) -> dict[str, Path]:
    jobs, keep = [], []
    for sc, cam, see in scenes():
        if only and sc.name not in only:
            continue
        anchored = True
        modes = ["dry"] + (["full"] if see else []) + ["anchors"]
        fr = frame(cam)
        for m in modes:
            spec = sc.spec(m, fr)
            n = _quads(spec)
            if n > 16000:
                raise RuntimeError(f"{sc.name}: {n} quads, past the viewer's 16-bit index limit")
            jobs.append({"name": f"{sc.name}__{m}", "modelSpec": spec, "pose": {}, "glow": 0.0, **cam})
        keep.append((sc.name, see, anchored))
    done = {}
    if jobs:
        with tempfile.TemporaryDirectory() as tmp:
            render_golem_batch(jobs, RAW, Path(tmp), size=1600)
        for name, see, anchored in keep:
            done[name] = compose(name, see, anchored)
    return done


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
