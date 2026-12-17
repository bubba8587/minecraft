#!/usr/bin/env python3
# dte:A3
"""Monster camp and trader post field-guide renders (specs/posters.md "Field guides"; specs/monster-camps/): scenes
built block by block as CampPiece and TraderPostPiece build them (fire, lean-to, stilt tower, room, hall, stall, pen),
from the jar's block models with blockstate rotations; camp banners from vanilla's banner model and pattern masks in
CampKind's colours; mobs from poses_undead's humanoids, the wandering trader from VillagerModel and llamas from
LlamaModel (26.4 source).

  python3 tools/posters/model3d/poses_camps.py [name ...]     # -> build/posters/renders_tunic/camp_*.png, post_*.png
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
import block_model as bm  # noqa: E402
import poses_undead as pu  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

# CommonColors.TEXTURE_TINT_COLORS, in DyeColor order
_DYES = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
         "blue", "brown", "green", "red", "black"]
_TINTS = [-393218, -425955, -3715395, -12930086, -75715, -8337633, -816214, -12103854, -6447721, -15295332, -7785800,
          -12827478, -8170446, -10585066, -5231066, -14869215]
DYE = {n: ((t & 0xFFFFFF) >> 16, (t >> 8) & 0xFF, t & 0xFF) for n, t in zip(_DYES, _TINTS)}

# CampKind: banner base and layers (pattern, colour)
BANNERS = {
    "skeleton": ("black", [("skull", "white"), ("stripe_bottom", "white")]),
    "zombie": ("green", [("skull", "black"), ("triangles_bottom", "black")]),
    "husk": ("brown", [("skull", "yellow"), ("triangles_bottom", "yellow")]),
    "stray": ("light_blue", [("skull", "white"), ("triangles_top", "white")]),
    "bogged": ("gray", [("gradient_up", "green"), ("skull", "lime")]),
    "frostbite": ("cyan", [("skull", "white"), ("triangles_bottom", "light_blue")]),
    # TraderPostPiece.traderPattern: a gold diamond, a zigzag hem in the other colour, and a zigzag top on red
    "piglin": ("black", [("piglin", "yellow"), ("triangles_bottom", "orange")]),
    "trader_red": ("red", [("rhombus", "yellow"), ("triangles_bottom", "blue"), ("triangles_top", "blue")]),
    "trader_blue": ("blue", [("rhombus", "yellow"), ("triangles_bottom", "red")]),
}

GRASS = (145, 189, 89)
FOLIAGE = (119, 171, 47)


def _tint(im: Image.Image, rgb) -> Image.Image:
    px = im.copy()
    r, g, b = rgb
    rr, gg, bb, aa = px.split()
    rr = rr.point(lambda v: v * r // 255)
    gg = gg.point(lambda v: v * g // 255)
    bb = bb.point(lambda v: v * b // 255)
    return Image.merge("RGBA", (rr, gg, bb, aa))


def banner_texture(kind: str) -> Image.Image:
    """The banner's 64x64 sheet as BannerRenderer layers it: the base sprite, the base colour, then each pattern."""
    base, layers = BANNERS[kind]
    sheet = vanilla_jar.open_image("textures/entity/banner/banner_base.png").convert("RGBA")
    for name, colour in [("base", base)] + layers:
        mask = vanilla_jar.open_image(f"textures/entity/banner/{name}.png").convert("RGBA")
        sheet.alpha_composite(_tint(mask, DYE[colour]))
    return sheet


def banner_flag(kind: str) -> Image.Image:
    """The flag's front face (20 x 40), for flat pictures."""
    return banner_texture(kind).crop((1, 1, 21, 41))


# ---------- block models with blockstate rotation ----------

def _rot_y(p, k):
    x, y, z = p
    for _ in range(k % 4):
        x, z = 16 - z, x
    return (x, y, z)


def _rot_x(p, k):
    x, y, z = p
    for _ in range(k % 4):
        y, z = 16 - z, y
    return (x, y, z)


_DIRS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def _rot_dir(d, rx, ry):
    p = (8 + d[0], 8 + d[1], 8 + d[2])
    p = _rot_y(_rot_x(p, rx), ry)
    return (round(p[0] - 8), round(p[1] - 8), round(p[2] - 8))


_MODEL_CACHE: dict = {}


def model_faces(model: str):
    """A block model's faces: (corners in block px, normal, texture path, uv, cullface dir, tinted)."""
    if model in _MODEL_CACHE:
        return _MODEL_CACHE[model]
    elements, textures = bm._resolved(model)
    out = []
    for el in elements:
        a, b = el["from"], el["to"]
        for face, info in el.get("faces", {}).items():
            if info["texture"] == "#overlay":
                continue
            path = bm._texture_path(info["texture"], textures)
            corners, normal = bm._FACES[face]
            pts = [bm._rotate(c, el.get("rotation")) for c in corners(a, b)]
            n = bm._rotate((normal[0] + 8, normal[1], normal[2] + 8), {**el["rotation"], "origin": [8, 0, 8]}) if el.get("rotation") else (normal[0] + 8, normal[1], normal[2] + 8)
            n = (n[0] - 8, n[1], n[2] - 8)
            if path.startswith("textures/#"):
                continue
            uv = info.get("uv", bm._default_uv(face, a, b))
            k = (info.get("rotation", 0) // 90) % 4
            pts = pts[k:] + pts[:k]
            cull = _DIRS.get(info.get("cullface", ""), None)
            out.append((pts, n, path, uv, cull, "tintindex" in info))
    full = len(elements) == 1 and elements[0]["from"] == [0, 0, 0] and elements[0]["to"] == [16, 16, 16]
    _MODEL_CACHE[model] = (out, full)
    return out, full


TRANSLUCENT = ("leaves", "glass", "ice", "cobweb")


class Camp(pu.Scene):
    """A scene of blocks (with rotations and neighbour culling), posed mobs and block entities."""

    def __init__(self, name: str):
        super().__init__(name)
        self.blocks: dict[tuple[int, int, int], tuple[list[str], int, int, tuple | None]] = {}
        self.slots: dict[tuple, tuple[int, int]] = {}

    def put(self, x: int, y: int, z: int, models, rx: int = 0, ry: int = 0, tint=None) -> None:
        self.blocks[(x, y, z)] = ([models] if isinstance(models, str) else list(models), rx, ry, tint)

    def clear(self, x: int, y: int, z: int) -> None:
        self.blocks.pop((x, y, z), None)

    def _slot(self, path: str, tint) -> tuple[int, int]:
        key = (path, tint)
        if key not in self.slots:
            im = vanilla_jar.open_image(path).convert("RGBA")
            im = im.crop((0, 0, im.width, im.width)).resize((16, 16), Image.NEAREST)
            if tint:
                im = _tint(im, tint)
            self.slots[key] = self._atlas(im)
        return self.slots[key]

    def _opaque(self, cell) -> bool:
        b = self.blocks.get(cell)
        if not b or len(b[0]) != 1:
            return False
        if any(t in b[0][0] for t in TRANSLUCENT):
            return False
        return model_faces(b[0][0])[1]

    def _build_blocks(self) -> None:
        quads = []
        for (cx, cy, cz), (models, rx, ry, tint) in self.blocks.items():
            for model in models:
                mry = ry
                if "@" in model:
                    model, extra = model.split("@")
                    mry = ry + int(extra)
                faces, _ = model_faces(model)
                for pts, n, path, uv, cull, tinted in faces:
                    if cull is not None:
                        d = _rot_dir(cull, rx, mry)
                        if self._opaque((cx + d[0], cy + d[1], cz + d[2])):
                            continue
                    t = None
                    if tinted:
                        t = tint or (FOLIAGE if "leaves" in path else GRASS)
                    ox, oy = self._slot(path, t)
                    rp = [_rot_y(_rot_x(p, rx), mry) for p in pts]
                    rn = _rot_y(_rot_x((n[0] + 8, n[1] + 8, n[2] + 8), rx), mry)
                    rn = (rn[0] - 8, rn[1] - 8, rn[2] - 8)
                    mp = [[-(16 * cx + p[0] - 8), 24 - (16 * cy + p[1]), 16 * cz + p[2] - 8] for p in rp]
                    u0, v0, u1, v1 = uv
                    quads.append({"p": [mp[1], mp[0], mp[3], mp[2]], "n": [-rn[0], -rn[1], rn[2]],
                                  "uv": [ox + u1, oy + v0, ox + u0, oy + v1]})
        self.parts["root"]["boxes"].append({"quads": quads})

    # ---------- entities ----------

    def part(self, key: str, offset, rotation, boxes, parent: str = "root") -> None:
        self.parts[key] = {"name": key, "parent": parent, "offset": list(offset), "rotation": list(rotation), "boxes": boxes}

    def at(self, x: float, y: float, z: float) -> list[float]:
        """A point in world blocks (x east, y up, z south) as model space."""
        return [-(16 * x - 8), 24 - 16 * y, 16 * z - 8]

    def feet(self, x: float, y: float, z: float) -> list[float]:
        """Where an entity model (feet at its y 24) stands, for a point in world blocks."""
        p = self.at(x, y, z)
        return [p[0], p[1] - 24, p[2]]

    def banner(self, kind: str, x: float, y: float, z: float, yaw_deg: float = 0.0, wall: bool = False) -> None:
        """A camp banner: BannerModel and BannerFlagModel at 2/3 scale, standing on (x, y, z)'s floor or on its wall."""
        ox, oy = self._atlas(banner_texture(kind))
        self.n += 1
        k = f"banner{self.n}"
        s = 2 / 3

        def bx(uv, origin, size):
            return {"uv": [uv[0] + ox, uv[1] + oy], "origin": [c * s for c in origin], "size": [c * s for c in size], "uv_size": list(size)}

        boxes = []
        if not wall:
            boxes.append(bx((44, 0), (-1, -42, -1), (2, 42, 2)))
            boxes.append(bx((0, 42), (-10, -44, -1), (20, 2, 2)))
            boxes.append(bx((0, 0), (-10, -44, -2), (20, 40, 1)))
        else:
            boxes.append(bx((0, 42), (-10, -20.5, 9.5), (20, 2, 2)))
            boxes.append(bx((0, 0), (-10, -20.5, 10.5), (20, 40, 1)))
        base = self.at(x + 0.5, y, z + 0.5)
        self.part(k, base, (0.0, math.radians(yaw_deg), 0.0), boxes)

    def skull(self, tex: str, x: float, y: float, z: float, yaw_deg: float = 0.0) -> None:
        """A mob head block (SkullModel's 8x8x8 head) on the floor of (x, y, z)."""
        im = vanilla_jar.open_image(f"textures/entity/{tex}.png").convert("RGBA")
        ox, oy = self._atlas(im)
        self.n += 1
        self.part(f"skull{self.n}", self.at(x + 0.5, y, z + 0.5), (0.0, math.radians(yaw_deg), 0.0),
                  [{"uv": [ox, oy], "origin": [-4, -8, -4], "size": [8, 8, 8]}])

    def chest(self, x: int, y: int, z: int, yaw_deg: float = 0.0, tex: str = "normal", shadow: bool = False) -> None:
        """A chest (ChestModel: base, lid, lock) in the cell, its lock toward yaw; shadow: a dark silhouette."""
        im = vanilla_jar.open_image(f"textures/entity/chest/{tex}.png").convert("RGBA")
        if shadow:
            im = _tint(im, (120, 112, 104))
        fixed = im.copy()
        for y0, y1 in ((14, 19), (33, 43)):
            fixed.paste(im.crop((0, y0, 56, y1)).transpose(Image.FLIP_TOP_BOTTOM), (0, y0))
        ox, oy = self._atlas(fixed)
        self.n += 1
        self.part(f"chest{self.n}", self.at(x + 0.5, y, z + 0.5), (0.0, math.radians(yaw_deg), 0.0), [
            {"uv": [ox, oy + 19], "origin": [-7, -10, -7], "size": [14, 10, 14]},
            {"uv": [ox, oy], "origin": [-7, -14, -7], "size": [14, 5, 14]},
            {"uv": [ox, oy], "origin": [-1, -11, -8], "size": [2, 4, 1]},
        ])

    def humanoid(self, kind: str, x: float, y: float, z: float, yaw_deg: float = 0.0, pose: str = "standing",
                 right: str | None = None, scale: float | None = None, armor: tuple[str, ...] = (), arms=None) -> str:
        """A camp mob standing on (x, y, z)'s floor (poses_undead's humanoid), with optional iron armour layers."""
        key = kind
        if scale and scale != pu.KINDS[kind][4]:
            key = f"{kind}@{scale}"
            pu.KINDS[key] = pu.KINDS[kind][:4] + (scale,)
        if arms:
            pu.POSES[f"{pose}@{self.n}"] = {**pu.POSES[pose], **arms}
            pose = f"{pose}@{self.n}"
        pu.PLACE.setdefault(pose, pu.PLACE.get(pose.split("@")[0]))
        self.mob(key, pose, cell=(x, y, z), yaw=math.radians(yaw_deg), right=right)
        k = f"m{self.n}"
        if armor:
            sc = scale or pu.KINDS[kind][4]
            iron = vanilla_jar.open_image("textures/entity/equipment/humanoid/iron.png").convert("RGBA")
            ox, oy = self._atlas(iron)

            def box(uv, origin, size, g):
                o = [origin[i] - g for i in range(3)]
                s = [size[i] + 2 * g for i in range(3)]
                return {"uv": [uv[0] + ox, uv[1] + oy], "origin": [c * sc for c in o], "size": [c * sc for c in s], "uv_size": list(size)}

            if "helmet" in armor:
                self.parts[f"{k}_head"]["boxes"].append(box((0, 0), [-4, -8, -4], [8, 8, 8], 1.0))
            if "chestplate" in armor:
                self.parts[f"{k}_body"]["boxes"].append(box((16, 16), [-4, 0, -2], [8, 12, 4], 1.0))
                self.parts[f"{k}_right_arm"]["boxes"].append(box((40, 16), [-3, -2, -2], [4, 12, 4], 1.0))
                self.parts[f"{k}_left_arm"]["boxes"].append(box((40, 16), [-1, -2, -2], [4, 12, 4], 1.0))
        return k

    def spec(self, k: float = 0.5) -> dict:
        """The viewer spec, every length scaled by k (the viewer's far plane is 200 model px)."""
        self._build_blocks()
        out = super().spec()
        for part in out["parts"].values():
            part["offset"] = [c * k for c in part["offset"]]
            for b in part["boxes"]:
                if "quads" in b:
                    for q in b["quads"]:
                        q["p"] = [[c * k for c in pt] for pt in q["p"]]
                else:
                    b.setdefault("uv_size", list(b["size"]))
                    b["origin"] = [c * k for c in b["origin"]]
                    b["size"] = [c * k for c in b["size"]]
        return out


# ---------- the camera ----------

def job(scene: Camp, **cam) -> dict:
    return {"name": scene.name, "modelSpec": scene.spec(), "pose": {}, "glow": 0.0, **cam}


STAIRS_RY = {"east": 0, "south": 1, "west": 2, "north": 3}


def _ground(s: Camp, rnd, x0, x1, z0, z1, bottom: int, trodden=lambda x, z: math.hypot(x, z) <= 6.5) -> None:
    """Grass, a camp's trodden clearing (CampKind.SKELETON: coarse dirt, gravel, packed mud), dirt, then stone."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            r = rnd.random()
            if trodden(x, z):
                top = "coarse_dirt" if r < 0.45 else "gravel" if r < 0.75 else "packed_mud"
            else:
                top = "grass_block"
                if rnd.random() < 0.22:
                    s.put(x, 0, z, "short_grass" if rnd.random() < 0.6 else "fern")
            s.put(x, -1, z, top)
            for y in (-2, -3):
                s.put(x, y, z, "dirt")
            for y in range(bottom, -3):
                rr = rnd.random()
                s.put(x, y, z, "stone" if rr < 0.78 else "andesite" if rr < 0.9 else "gravel" if rr < 0.95 else "coal_ore")


def _rock(rnd) -> str:
    """CampKind.SKELETON.rock: stone, andesite, cobblestone."""
    r = rnd.random()
    return "stone" if r < 0.4 else "andesite" if r < 0.7 else "cobblestone"


def camp_hero() -> Camp:
    """A small skeleton camp at night, cut away in front of the fire (CampPiece, CampKind.SKELETON; the ground block is
    y -1, CampStructure's centre): the cold soul campfire on its hearth, log seats and the fire chest, a stilt tower with
    the camp banner on a corner post and a lookout, a lean-to, a skull pike; under the fire room 1 (floor 5 down, rock
    walls, beamed plank ceiling, cobwebs, bedrolls, its banner and chest, two guards), the stair tunnel up to the
    surface, and the doorway down in its back wall."""
    s = Camp("camp_hero")
    rnd = random.Random(20261229)
    _ground(s, rnd, -10, 9, -1, 6, -7, trodden=lambda x, z: math.hypot(x, z - 1) <= 6.6)
    # room 1 (CampPiece.room): interior x -2..2, z -1..1 (the cut opens its front row), floor block -6, air -5..-3,
    # ceiling -2 of spruce log beams (along z, every other row) and planks; rock walls
    for x in range(-3, 4):
        for z in range(-1, 3):
            wall = abs(x) == 3 or z == 2
            r = rnd.random()
            s.put(x, -6, z, _rock(rnd) if wall else ("coarse_dirt" if r < 0.45 else "gravel" if r < 0.75 else "packed_mud"))
            for y in (-5, -4, -3):
                if wall:
                    s.put(x, y, z, _rock(rnd))
                else:
                    s.clear(x, y, z)
            if wall:
                s.put(x, -2, z, _rock(rnd))
            else:
                s.put(x, -2, z, "spruce_log" if x % 2 == 0 else "spruce_planks", rx=1 if x % 2 == 0 else 0)
    s.put(-2, -3, 1, "cobweb")
    s.put(2, -3, 1, "cobweb")
    s.put(-2, -5, 1, "brown_carpet")
    s.put(-1, -5, 1, "brown_carpet")
    s.put(-1, -5, 0, "bone_block")
    s.banner("skeleton", 2, -3, 0, yaw_deg=90, wall=True)
    s.chest(2, -5, -1, yaw_deg=90)
    # the doorway down in the back wall (CampDungeon: a side-wall option), its top landing and flight A going south
    for x in (0, 1):
        s.put(x, -6, 2, "stone")
        for y in (-5, -4, -3):
            s.clear(x, y, 2)
        s.put(x, -6, 3, "stone")
        for y in (-5, -4, -3):
            s.clear(x, y, 3)
        for i, z in enumerate(range(4, 6)):
            s.put(x, -7 - i, z, "cobblestone_stairs", ry=STAIRS_RY["north"])
            for y in range(-6 - i, -3):
                s.clear(x, y, z)
    # the stair tunnel up to the surface, west: doorway x -3, steps x -4..-8 (the last flush with the ground)
    for z in (-1, 0):
        for y in (-5, -4, -3, -2, -1):
            s.clear(-3, y, z)
        s.put(-3, -6, z, "stone")
        for i, x in enumerate(range(-4, -9, -1)):
            step = -5 + i
            s.put(x, step, z, "cobblestone_stairs", ry=STAIRS_RY["west"])
            for y in range(step + 1, 1):
                s.clear(x, y, z)
    for x in range(-8, -2):
        s.put(x, -1, 1, _rock(rnd))
        s.clear(x, 0, 1)
    # the fire (CampPiece.fire): hearth, the cold soul campfire, seats east, west and south, the chest on the south side
    for x, z in ((0, 1), (1, 1), (-1, 1), (0, 2), (0, 0)):
        s.put(x, -1, z, "cobblestone")
        s.clear(x, 0, z)
    s.put(0, 0, 1, "campfire_off", ry=2)
    for z in (0, 1):
        s.put(2, 0, z, "spruce_log", rx=1)
        s.put(-2, 0, z, "spruce_log", rx=1)
    for x in (-1, 0):
        s.put(x, 0, 3, "spruce_log", rx=1, ry=1)
    s.chest(-2, 0, 3, 0)
    # a lean-to opening east toward the fire (CampPiece.leanTo): rows x -5 (front) .. -7 (back wall), roof slab at 4
    for z in (3, 4, 5):
        k = z - 4
        for row, x in enumerate((-5, -6, -7)):
            if row == 2:
                for y in range(0, 4):
                    s.put(x, y, z, "spruce_planks")
            elif row == 0 and k != 0:
                for y in range(0, 4):
                    s.put(x, y, z, "spruce_fence_post")
            elif row == 1:
                s.put(x, 0, z, "gray_carpet")
            s.put(x, 4, z, "spruce_slab")
    # a stilt tower (CampPiece.tower), height 5: cells x 4..7, z 2..5; the banner on the front-left corner post,
    # rails only at the corners (archers shoot from it), roof posts, a full slab roof 4 over the platform, a ladder
    top = 5
    corners = [(4, 2), (7, 2), (7, 5), (4, 5)]
    banner_c, ladder_c = (7, 2), (4, 5)
    for cx, cz in corners:
        for y in range(0, top + 1):
            s.put(cx, y, cz, "spruce_log")
        s.put(cx, top + 4, cz, "spruce_slab")
    for x in range(4, 8):
        for z in range(2, 6):
            if (x, z) in corners:
                continue
            s.put(x, top, z, "spruce_slab_top" if (x, z) == (5, 4) else "spruce_planks")
            s.put(x, top + 4, z, "spruce_slab")
    for cx, cz in corners:
        if (cx, cz) == banner_c:
            s.put(cx, top + 1, cz, "spruce_fence_post")
        elif (cx, cz) != ladder_c:
            for y in (top + 1, top + 2, top + 3):
                s.put(cx, y, cz, "spruce_fence_post")
    s.banner("skeleton", 7, top + 2, 2, yaw_deg=-20)
    for x in (5, 6):
        s.put(x, 2, 5, ["spruce_fence_post", "spruce_fence_side@1", "spruce_fence_side@3"])
    for y in range(0, top + 1):
        s.put(3, y, 5, "ladder", ry=3)
    s.humanoid("skeleton", 5.4, top + 1, 2.6, yaw_deg=-25, right="bow")
    # a skull pike (CampPiece.pike)
    for y in (0, 1):
        s.put(4, y, -1, "spruce_fence_post")
    s.skull("skeleton/skeleton", 4, 2, -1, yaw_deg=-25)
    # the roster by night: one by the fire, two guards in room 1
    s.humanoid("skeleton", 1.2, 0, -0.4, yaw_deg=-30, right="bow")
    s.humanoid("skeleton", -1.9, -5, 0.4, yaw_deg=30, right="bow")
    s.humanoid("skeleton", -0.4, -5, -0.7, yaw_deg=10, right="bow")
    return s


def camp_hall() -> Camp:
    """The leader's hall of a small skeleton camp, its near wall cut away (CampDungeon, CampKind.SKELETON): 5 wide,
    7 deep, 4 high; ancient rock walls (stone bricks, cracked, chiseled, a tenth bone), polished andesite and stone
    brick floor, bone pillars in the corners the chest doesn't use, the dais of three slabs under the far wall's banner
    with a skeleton skull on it, the hoard chest in the banner wall's other corner; the leader and one guard."""
    s = Camp("camp_hall")
    rnd = random.Random(7)

    def ancient():
        r = rnd.random()
        if r >= 0.9:
            return "bone_block"
        r /= 0.9
        return "stone_bricks" if r < 0.5 else "cracked_stone_bricks" if r < 0.83 else "chiseled_stone_bricks" if r < 0.89 else "cobblestone"

    for x in range(-3, 4):
        for z in range(0, 8):
            wall = abs(x) == 3 or z == 7
            r = rnd.random()
            s.put(x, -1, z, ancient() if wall else "polished_andesite" if r < 0.5 else "stone_bricks" if r < 0.8 else "cracked_stone_bricks")
            for y in range(0, 4):
                if wall:
                    s.put(x, y, z, ancient())
    for x, z in ((-2, 6), (-2, 0), (2, 0)):
        for y in range(0, 4):
            s.put(x, y, z, "bone_block")
    s.put(-1, 0, 6, "stone_brick_slab")
    s.put(0, 0, 6, "stone_bricks")
    s.put(1, 0, 6, "stone_brick_slab")
    s.skull("skeleton/skeleton", 0, 1, 6, yaw_deg=0)
    s.banner("skeleton", 0, 3, 6, yaw_deg=0, wall=True)
    s.chest(2, 0, 6, yaw_deg=0)
    s.put(1, 3, 0, "cobweb")
    s.humanoid("skeleton", -0.4, 0, 3.9, yaw_deg=8, right="bow", scale=1.25, armor=("helmet", "chestplate"))
    s.humanoid("skeleton", 1.4, 0, 1.8, yaw_deg=-15, right="bow")
    return s


def villager(s: Camp, tex: str, x: float, y: float, z: float, yaw_deg: float = 0.0) -> None:
    """VillagerModel (26.4 createBodyModel), arms folded as it stands, on (x, y, z)'s floor."""
    ox, oy = s._atlas(vanilla_jar.open_image(f"textures/entity/{tex}.png").convert("RGBA"))
    s.n += 1
    k = f"v{s.n}"

    def bx(uv, origin, size, g=0.0):
        return {"uv": [uv[0] + ox, uv[1] + oy], "origin": [c - g for c in origin], "size": [c + 2 * g for c in size], "uv_size": list(size)}

    s.part(k, s.feet(x + 0.5, y, z + 0.5), (0.0, math.radians(yaw_deg), 0.0), [])
    s.part(f"{k}_head", (0, 0, 0), (0, 0, 0), [bx((0, 0), (-4, -10, -4), (8, 10, 8)), bx((32, 0), (-4, -10, -4), (8, 10, 8), 0.51)], parent=k)
    s.part(f"{k}_rim", (0, 0, 0), (-math.pi / 2, 0, 0), [bx((30, 47), (-8, -8, -6), (16, 16, 1))], parent=f"{k}_head")
    s.part(f"{k}_nose", (0, -2, 0), (0, 0, 0), [bx((24, 0), (-1, -1, -6), (2, 4, 2))], parent=f"{k}_head")
    s.part(f"{k}_body", (0, 0, 0), (0, 0, 0), [bx((16, 20), (-4, 0, -3), (8, 12, 6)), bx((0, 38), (-4, 0, -3), (8, 20, 6), 0.5)], parent=k)
    s.part(f"{k}_arms", (0, 3, -1), (-0.75, 0, 0), [bx((44, 22), (-8, -2, -2), (4, 8, 4)), bx((44, 22), (4, -2, -2), (4, 8, 4)),
                                                    bx((40, 38), (-4, 2, -2), (8, 4, 4))], parent=k)
    s.part(f"{k}_rleg", (-2, 12, 0), (0, 0, 0), [bx((0, 22), (-2, 0, -2), (4, 12, 4))], parent=k)
    s.part(f"{k}_lleg", (2, 12, 0), (0, 0, 0), [bx((0, 22), (-2, 0, -2), (4, 12, 4))], parent=k)


def llama(s: Camp, coat: str, x: float, y: float, z: float, yaw_deg: float = 0.0, decor: str | None = "trader_llama",
          head_yaw: float = 0.0) -> tuple[float, float, float]:
    """LlamaModel (26.4 createBodyLayer, 128 x 64) with the trader llama's body decor (the same mesh, inflated 0.5);
    returns its neck's front top, in world blocks, for a lead."""
    sheet = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    sheet.paste(vanilla_jar.open_image(f"textures/entity/llama/llama_{coat}.png").convert("RGBA"), (0, 0))
    if decor:
        sheet.paste(vanilla_jar.open_image(f"textures/entity/equipment/llama_body/{decor}.png").convert("RGBA"), (0, 64))
    ox, oy = s._atlas(sheet)
    s.n += 1
    k = f"l{s.n}"

    def bx(uv, origin, size, g=0.0, layer=0):
        return {"uv": [uv[0] + ox, uv[1] + oy + 64 * layer], "origin": [c - g for c in origin], "size": [c + 2 * g for c in size],
                "uv_size": list(size)}

    def both(uv, origin, size):
        out = [bx(uv, origin, size)]
        if decor:
            out.append(bx(uv, origin, size, 0.5, 1))
        return out

    s.part(k, s.feet(x + 0.5, y, z + 0.5), (0.0, math.radians(yaw_deg), 0.0), [])
    s.part(f"{k}_head", (0, 7, -6), (0, math.radians(head_yaw), 0), both((0, 0), (-2, -14, -10), (4, 4, 9)) + both((0, 14), (-4, -16, -6), (8, 18, 6))
           + both((17, 0), (-4, -19, -4), (3, 3, 2)) + both((17, 0), (1, -19, -4), (3, 3, 2)), parent=k)
    s.part(f"{k}_body", (0, 5, 2), (math.pi / 2, 0, 0), both((29, 0), (-6, -10, -7), (12, 18, 10)), parent=k)
    for i, (lx, lz) in enumerate(((-3.5, 6), (3.5, 6), (-3.5, -5), (3.5, -5))):
        s.part(f"{k}_leg{i}", (lx, 10, lz), (0, 0, 0), [bx((29, 29), (-2, 0, -2), (4, 14, 4))], parent=k)
    a = math.radians(yaw_deg)
    reach = 0.55  # the neck's front, ahead of the middle
    return (x + 0.5 + reach * math.sin(a), y + 1.45, z + 0.5 - reach * math.cos(a))


def lead(s: Camp, a: tuple[float, float, float], b: tuple[float, float, float], sag: float = 0.6) -> None:
    """A lead between two points (world blocks): a sagging chain of small cubes in the lead's colour (LeashRenderer)."""
    ox, oy = s._atlas(vanilla_jar.open_image("textures/entity/lead_knot/lead_knot.png").convert("RGBA"))
    n = 26
    for i in range(n + 1):
        t = i / n
        p = [a[c] + (b[c] - a[c]) * t for c in range(3)]
        p[1] -= sag * 4 * t * (1 - t)
        s.n += 1
        s.part(f"lead{s.n}", s.at(*p), (0, 0, 0), [{"uv": [ox + 2, oy + 2], "origin": [-1.1, -1.1, -1.1], "size": [2.2, 2.2, 2.2], "uv_size": [1, 1, 1]}])


def knot(s: Camp, x: int, y: int, z: int) -> tuple[float, float, float]:
    """LeashKnotModel's knot round a fence post's top (x, y, z); returns where the lead leaves it."""
    ox, oy = s._atlas(vanilla_jar.open_image("textures/entity/lead_knot/lead_knot.png").convert("RGBA"))
    s.n += 1
    s.part(f"knot{s.n}", s.at(x + 0.5, y + 0.25, z + 0.5), (0, 0, 0), [{"uv": [ox, oy], "origin": [-3, -8, -3], "size": [6, 8, 6]}])
    return (x + 0.5, y + 0.55, z + 0.5)


def trader_post() -> Camp:
    """A trader post with one pen, after a trader's arrival (TraderPostPiece, front toward the camera, w = -z): the
    striped wool stall (red, white, blue, white), its counter of barrels and logs with the orchid, carpets, candles and
    lantern, the rug, the back row of barrels and hay, the trader's banners; the trader behind the counter; the lit
    campfire with log benches; the pen with hay, water cauldrons, lanterns by its gate and two trader llamas tied to a
    knot on its back fence; the cargo pile where a second pen would be."""
    s = Camp("post_hero")
    rnd = random.Random(31)
    for x in range(-10, 9):
        for z in range(-4, 9):
            near = math.hypot(x, z - 5) < 4.5 or math.hypot(x, z + 2) < 2.5
            pen = -9 <= x <= -5 and -3 <= z <= 3
            r = rnd.random()
            top = "coarse_dirt" if (r < (0.55 if near else 0.22) or (pen and r < 0.45)) else "grass_block"
            s.put(x, -1, z, top)
    stripe = ["red", "white", "blue", "white"]
    col = lambda u: stripe[u % 4]  # noqa: E731
    for u in (-3, 3):
        for zz in (7, 4):
            for y in range(0, 3):
                s.put(u, y, zz, "spruce_fence_post")
    for u in range(-3, 4):
        c = col(u)
        s.put(u, 3, 7, f"{c}_wool_stairs", ry=STAIRS_RY["north"])
        s.put(u, 4, 6, f"{c}_wool")
        s.put(u, 4, 5, f"{c}_wool")
        s.put(u, 3, 4, f"{c}_wool_stairs", ry=STAIRS_RY["south"])
        s.put(u, 2, 3, f"{c}_wool_stairs", ry=STAIRS_RY["south"])
        if abs(u) == 3:
            s.put(u, 3, 6, f"{c}_wool")
            s.put(u, 3, 5, f"{c}_wool")
    for u in range(-2, 3):
        s.put(u, 1, 7, f"{col(u)}_wool")
        s.put(u, 2, 7, f"{col(u)}_wool")
    s.put(-2, 0, 7, "barrel", rx=1, ry=2)
    s.put(-1, 0, 7, "barrel", rx=1, ry=2)
    s.put(0, 0, 7, "hay_block", rx=1, ry=1)
    s.put(1, 0, 7, "barrel")
    s.put(2, 0, 7, "barrel", rx=1, ry=2)
    s.put(-2, 0, 4, "barrel")
    for u in (-1, 0, 1):
        s.put(u, 0, 4, "stripped_spruce_log", rx=1, ry=1)
    s.put(2, 0, 4, "barrel")
    s.put(-2, 1, 4, "potted_blue_orchid")
    s.put(-1, 1, 4, "blue_carpet")
    s.put(0, 1, 4, "red_carpet")
    s.put(1, 1, 4, "red_candle_three_candles_lit")
    s.put(2, 1, 4, "lantern")
    for u in range(-2, 3):
        s.put(u, 0, 6, "red_carpet" if u % 2 == 0 else "blue_carpet")
    s.put(0, 3, 5, "lantern_hanging")
    s.banner("trader_red", -3, 1, 3, yaw_deg=0, wall=True)
    s.banner("trader_blue", 3, 1, 3, yaw_deg=0, wall=True)
    villager(s, "wandering_trader/wandering_trader", 0, 0, 5, yaw_deg=0)
    # the lit campfire and two log benches
    s.put(0, 0, -2, "campfire", ry=0)
    s.put(-2, 0, -2, "stripped_spruce_log", rx=1)
    s.put(2, 0, -2, "stripped_spruce_log", rx=1)
    # the pen (s = -1): fence ring x -5..-9, z -3..3, the gate toward the plaza with lanterns either side
    for x in range(-9, -4):
        for z in range(-3, 4):
            if x in (-5, -9) or abs(z) == 3:
                if x == -5 and z == 0:
                    s.put(x, 0, z, "spruce_fence_gate", ry=1)
                else:
                    sides = []
                    for dx, dz, r in ((1, 0, 1), (-1, 0, 3), (0, 1, 2), (0, -1, 0)):
                        nx, nz = x + dx, z + dz
                        if -9 <= nx <= -5 and -3 <= nz <= 3 and (nx in (-5, -9) or abs(nz) == 3) and not (nx == -5 and nz == 0):
                            sides.append(f"spruce_fence_side@{r}")
                    s.put(x, 0, z, ["spruce_fence_post"] + sides)
    s.put(-5, 1, -1, "lantern")
    s.put(-5, 1, 1, "lantern")
    s.put(-8, 0, 2, "hay_block")
    s.put(-8, 1, 2, "hay_block")
    s.put(-7, 0, 2, "hay_block", rx=1, ry=1)
    s.put(-8, 0, -2, "water_cauldron_full")
    s.put(-7, 0, -2, "water_cauldron_full")
    k = knot(s, -9, 0, 0)
    n1 = llama(s, "creamy", -6.6, 0, -0.6, yaw_deg=-25)
    n2 = llama(s, "brown", -7.9, 0, 0.9, yaw_deg=20)
    lead(s, k, n1, 0.5)
    lead(s, k, n2, 0.5)
    # the cargo pile where a second pen would be
    s.put(5, 0, 2, "hay_block", rx=1)
    s.put(6, 0, 2, "hay_block")
    s.put(6, 1, 2, "hay_block")
    s.put(7, 0, 1, "barrel")
    s.put(7, 0, 0, "barrel", rx=1, ry=1)
    s.put(6, 0, 0, "potted_red_tulip")
    return s


def fire(lit: bool) -> Camp:
    """A camp's soul campfire on its cobblestone hearth: unlit as the camp builds it (campfire_off), or lit."""
    s = Camp("camp_fire_lit" if lit else "camp_fire_off")
    for x, z in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        s.put(x, -1, z, "cobblestone")
    s.put(0, 0, 0, "soul_campfire" if lit else "campfire_off", ry=2)
    return s


def trader_alone() -> Camp:
    """The wandering trader as it arrives behind the counter (VillagerModel, arms folded)."""
    s = Camp("post_trader")
    s.put(0, -1, 0, "coarse_dirt")
    villager(s, "wandering_trader/wandering_trader", 0, 0, 0, yaw_deg=-15)
    return s


def cache(shadow: bool = True) -> Camp:
    """The trader's cache, cut away (TraderPostPiece.cache): the stall's rug of red and blue carpets on the floor, and
    one under the floor beneath it an oxidized copper chest, with no tell (drawn as a dark shape: the page hints)."""
    s = Camp("post_cache")
    rnd = random.Random(5)
    for x in range(-2, 3):
        for z in (0, 1, 2):
            s.put(x, -1, z, "coarse_dirt" if rnd.random() < 0.5 else "grass_block")
            s.put(x, -2, z, "dirt")
            s.put(x, -3, z, "dirt")
        s.put(x, 0, 1, "red_carpet" if x % 2 == 0 else "blue_carpet")
    s.clear(0, -2, 1)
    s.chest(0, -2, 1, yaw_deg=0, tex="copper_oxidized", shadow=shadow)
    for x in range(-2, 3):
        s.clear(x, -2, 0)
        s.clear(x, -3, 0)
        s.clear(x, -1, 0)
    return s


def scenes() -> list[dict]:
    hero = camp_hero()
    return [job(hero, yawDeg=24, pitchDeg=22, distance=120, ortho=True, orthoScale=96, target=[0, 30, 0]),
            job(trader_post(), yawDeg=-16, pitchDeg=13, distance=120, ortho=True, orthoScale=76, target=[2, 18, 0]),
            job(fire(False), yawDeg=30, pitchDeg=30, distance=120, ortho=True, orthoScale=26, target=[0, 4, 0]),
            job(fire(True), yawDeg=30, pitchDeg=30, distance=120, ortho=True, orthoScale=26, target=[0, 4, 0]),
            job(trader_alone(), yawDeg=10, pitchDeg=12, distance=120, ortho=True, orthoScale=21, target=[0, 6, 0]),
            job(cache(), yawDeg=18, pitchDeg=24, distance=120, ortho=True, orthoScale=30, target=[0, 8, 0]),
            job(camp_hall(), yawDeg=20, pitchDeg=38, distance=120, ortho=True, orthoScale=52, target=[0, 10, -40])]


def render(only: set[str] | None = None) -> dict:
    out_raw, out_tunic = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
    jobs = [j for j in scenes() if not only or j["name"] in only]
    return render_golem_batch(jobs, out_raw, out_tunic, size=1600)


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
