#!/usr/bin/env python3
# dte:A3
"""Graveyards field-guide renders (specs/posters.md "Field guides"): crypt yards and crypts as CryptYardPiece builds
them, from the jar's block models (and the mod's gravestone model), with blockstate turns and biome tints; sleepers on
poses_undead's vanilla meshes, armour on HumanoidModel's armour meshes (outer 1.0, inner 0.5, legs 0.1 less), the
Totem of Warding statue from render_totems.

  python3 tools/posters/model3d/poses_graveyards.py [name ...]   # -> build/posters/renders_tunic/gy_*.png
"""
from __future__ import annotations

import functools
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageChops

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
from block_model import _FACES, _default_uv, _rotate  # noqa: E402
from poses_undead import Scene, _decode  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from render_totems import build_totem_statue_spec  # noqa: E402

RM = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs"
GRASS = (0x91, 0xBD, 0x59)     # plains grass
FOLIAGE = (0x77, 0xAB, 0x2F)   # plains foliage
FULL = {"grass_block", "dirt", "coarse_dirt", "rooted_dirt", "gravel", "moss_block", "mud", "stone", "stone_bricks",
        "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks", "polished_andesite", "smooth_stone",
        "cobblestone", "mossy_cobblestone", "packed_mud", "bone_block", "sand", "snow_block", "oak_log", "andesite"}
DIRS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
# a game facing as a turn of the sleeper's cell (poses_undead.Scene.mob yaw)
YAW = {"north": 0.0, "south": math.pi, "east": math.pi / 2, "west": -math.pi / 2}


@functools.lru_cache(maxsize=None)
def _load(ref: str) -> dict:
    ns, _, path = ref.partition(":") if ":" in ref else ("minecraft", "", ref)
    if "/" not in path:
        path = "block/" + path
    if ns == "minecraft":
        return json.loads(vanilla_jar.read_bytes(f"assets/minecraft/models/{path}.json"))
    return json.loads((RM / f"models/{path}.json").read_text(encoding="utf-8"))


@functools.lru_cache(maxsize=None)
def _resolved(ref: str) -> tuple[list[dict], dict]:
    chain = [_load(ref)]
    while "parent" in chain[-1] and not chain[-1]["parent"].endswith("builtin/generated"):
        chain.append(_load(chain[-1]["parent"]))
    textures, elements = {}, []
    for m in reversed(chain):
        textures.update(m.get("textures", {}))
        if "elements" in m:
            elements = m["elements"]
    return elements, textures


def _tex(ref: str, textures: dict) -> str:
    for _ in range(10):
        if not ref.startswith("#"):
            break
        ref = textures.get(ref[1:], "")
    return ref if ":" in ref else "minecraft:" + ref


@functools.lru_cache(maxsize=None)
def _image(ref: str) -> Image.Image:
    ns, path = ref.split(":", 1)
    if ns == "minecraft":
        im = vanilla_jar.open_image(f"textures/{path}.png").convert("RGBA")
    else:
        im = Image.open(RM / f"textures/{path}.png").convert("RGBA")
    return im.crop((0, 0, im.width, im.width)).resize((16, 16), Image.NEAREST)


def _turn(p, r):
    """A blockstate y turn (clockwise from above, quarter turns) about the block's middle, block space."""
    x, y, z = p
    for _ in range(r % 4):
        x, z = 16 - z, x
    return (x, y, z)


def _turn_dir(d: str, r: int) -> str:
    order = ["north", "east", "south", "west"]
    return order[(order.index(d) + r) % 4] if d in order else d


class GScene(Scene):
    """A Scene of many blocks: one atlas tile per texture (tinted where the model says), hidden faces culled."""

    def __init__(self, name: str):
        super().__init__(name)
        self.tiles: dict[tuple[str, tuple | None], tuple[int, int]] = {}
        self.cells: dict[tuple[int, int, int], list[tuple[str, int, tuple | None]]] = {}
        self.extra: list = []

    def _tile(self, ref: str, tint) -> tuple[int, int]:
        key = (ref, tint)
        if key not in self.tiles:
            im = _image(ref)
            if tint:
                lift = tuple(min(255, int(c * 1.1)) for c in tint)
                im = ImageChops.multiply(im, Image.new("RGBA", im.size, (*lift, 255)))
            self.tiles[key] = self._atlas(im)
        return self.tiles[key]

    def put(self, cell, model: str | None, turn: int = 0, tint=None) -> None:
        """Set a cell's block (None clears it)."""
        if model is None:
            self.cells.pop(tuple(cell), None)
        else:
            self.cells[tuple(cell)] = [(model, turn, tint)]

    def also(self, cell, model: str, turn: int = 0, tint=None) -> None:
        """Another model in the same cell (multipart blocks)."""
        self.cells.setdefault(tuple(cell), []).append((model, turn, tint))

    def get(self, cell) -> str | None:
        c = self.cells.get(tuple(cell))
        return c[0][0] if c else None

    def bars(self, cell, n: bool, e: bool, s_: bool, w: bool) -> None:
        """Iron bars as the multipart blockstate joins them."""
        self.put(cell, "iron_bars_post_ends")
        if not (n or e or s_ or w):
            self.also(cell, "iron_bars_post")
        for on, model, turn in ((n, "iron_bars_side", 0), (e, "iron_bars_side", 1), (s_, "iron_bars_side_alt", 0),
                                (w, "iron_bars_side_alt", 1)):
            if on:
                self.also(cell, model, turn)

    def add(self, fn, *args, **kw) -> None:
        """A mob, statue or chest, drawn after the blocks."""
        self.extra.append((fn, args, kw))

    def _opaque(self, cell) -> bool:
        c = self.cells.get(cell)
        return bool(c) and c[0][0] in FULL

    def _emit(self, cell, model: str, turn: int, tint) -> None:
        elements, textures = _resolved(model)
        quads = []
        for el in elements:
            a, b = el["from"], el["to"]
            for face, info in el.get("faces", {}).items():
                cull = info.get("cullface")
                if cull:
                    d = DIRS[_turn_dir(cull, turn)]
                    if self._opaque((cell[0] + d[0], cell[1] + d[1], cell[2] + d[2])):
                        continue
                ref = _tex(info["texture"], textures)
                t = (tint or GRASS) if "tintindex" in info else None
                if t and "leaves" in ref:
                    t = tint or FOLIAGE
                ox, oy = self._tile(ref, t)
                u0, v0, u1, v1 = info.get("uv", _default_uv(face, a, b))
                corners, _ = _FACES[face]
                pts = []
                for c in corners(a, b):
                    q = _turn(_rotate(c, el.get("rotation")), turn)
                    pts.append([-(q[0] - 8.0), -q[1], q[2] - 8.0])
                n = DIRS[_turn_dir(face, turn)]
                n = [-n[0], -n[1], n[2]]
                bx, by, bz = cell
                pts = [[-16 * bx + p[0], 24 - 16 * by + p[1], 16 * bz + p[2]] for p in pts]
                quads.append({"p": [pts[1], pts[0], pts[3], pts[2]], "n": n, "uv": [ox + u1, oy + v0, ox + u0, oy + v1]})
        self.parts["root"]["boxes"].append({"quads": quads})

    def armour(self, material: str, slots: str = "hclf", dye: tuple | None = None) -> None:
        """Armour on the last mob: HumanoidModel's armour meshes (helmet and chestplate outer 1.0, boots 0.9,
        leggings inner 0.5 / legs 0.4), textures from entity/equipment."""
        k = f"m{self.n}"
        sheets = {}
        for layer in ("humanoid", "humanoid_leggings"):
            im = vanilla_jar.open_image(f"textures/entity/equipment/{layer}/{material}.png").convert("RGBA")
            if dye:
                im = ImageChops.multiply(im, Image.new("RGBA", im.size, (*dye, 255)))
                over = vanilla_jar.open_image(f"textures/entity/equipment/{layer}/{material}_overlay.png").convert("RGBA")
                im.alpha_composite(over)
            sheets[layer] = self._atlas(im)

        def box(layer, uv, origin, size, g, part):
            ox, oy = sheets[layer]
            self.parts[f"{k}_{part}"]["boxes"].append(
                {"uv": [uv[0] + ox, uv[1] + oy], "origin": [origin[i] - g for i in range(3)],
                 "size": [size[i] + 2 * g for i in range(3)], "uv_size": list(size)})
        if "h" in slots:
            box("humanoid", (0, 0), [-4, -8, -4], [8, 8, 8], 1.0, "head")
            box("humanoid", (32, 0), [-4, -8, -4], [8, 8, 8], 1.5, "head")
        if "c" in slots:
            box("humanoid", (16, 16), [-4, 0, -2], [8, 12, 4], 1.0, "body")
            box("humanoid", (40, 16), [-3, -2, -2], [4, 12, 4], 1.0, "right_arm")
            box("humanoid", (40, 16), [-1, -2, -2], [4, 12, 4], 1.0, "left_arm")
        if "l" in slots:
            box("humanoid_leggings", (16, 16), [-4, 0, -2], [8, 12, 4], 0.5, "body")
            box("humanoid_leggings", (0, 16), [-2, 0, -2], [4, 12, 4], 0.4, "right_leg")
            box("humanoid_leggings", (0, 16), [-2, 0, -2], [4, 12, 4], 0.4, "left_leg")
        if "f" in slots:
            box("humanoid", (0, 16), [-2, 0, -2], [4, 12, 4], 0.9, "right_leg")
            box("humanoid", (0, 16), [-2, 0, -2], [4, 12, 4], 0.9, "left_leg")

    def sleeper(self, kind: str, pose: str, cell, facing: str, armour: str | None = None, dye=None, right=None,
                slots: str = "hclf") -> None:
        self.mob(kind, pose, cell, yaw=YAW[facing], right=right)
        if armour:
            self.armour(armour, slots, dye)

    def statue(self, cell, facing: str) -> None:
        """A Totem of Warding statue (render_totems' model), its plinth on the cell's floor."""
        spec = build_totem_statue_spec("warding")
        ox, oy = self._atlas(_decode(spec["texture"]))
        self.n += 1
        boxes = [{**b, "uv": [b["uv"][0] + ox, b["uv"][1] + oy]} for b in spec["parts"]["root"]["boxes"]]
        self.parts[f"st{self.n}"] = {"name": f"st{self.n}", "parent": "root",
                                     "offset": [-16.0 * cell[0], 24.0 - 16.0 * cell[1], 16.0 * cell[2]],
                                     "rotation": [0.0, YAW[facing], 0.0], "boxes": boxes}

    def chest(self, cell, facing: str) -> None:
        """A chest (the entity model render_blocks builds), lid shut."""
        from render_blocks import _chest_model_spec
        spec = _chest_model_spec("chest", "textures/entity/chest/normal.png")
        ox, oy = self._atlas(_decode(spec["texture"]))
        self.n += 1
        boxes = [{**b, "uv": [b["uv"][0] + ox, b["uv"][1] + oy], "uv_size": b.get("uv_size", b["size"])}
                 for b in spec["parts"]["root"]["boxes"]]
        self.parts[f"ch{self.n}"] = {"name": f"ch{self.n}", "parent": "root",
                                     "offset": [-16.0 * cell[0], 24.0 - 16.0 * cell[1], 16.0 * cell[2]],
                                     "rotation": [0.0, YAW[facing], 0.0], "boxes": boxes}

    def spec(self, scale: float = 1.0) -> dict:
        self.parts["root"]["boxes"] = []
        for cell, models in self.cells.items():
            for model, turn, tint in models:
                self._emit(cell, model, turn, tint)
        for fn, args, kw in self.extra:
            fn(*args, **kw)
        self.extra = []
        out = super().spec()
        if scale != 1.0:
            for p in out["parts"].values():
                p["offset"] = [c * scale for c in p["offset"]]
                for b in p["boxes"]:
                    if "quads" in b:
                        for q in b["quads"]:
                            q["p"] = [[c * scale for c in pt] for pt in q["p"]]
                    else:
                        b.setdefault("uv_size", list(b["size"]))
                        b["origin"] = [c * scale for c in b["origin"]]
                        b["size"] = [c * scale for c in b["size"]]
        return out


def render(only: set[str] | None = None) -> dict:
    out_raw, out_tunic = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
    jobs = []
    for sc, cam, scale, size in scenes():  # noqa: B007
        if only and sc.name not in only:
            continue
        jobs.append(({"name": sc.name, "modelSpec": sc.spec(scale), "pose": {}, "glow": 0.0, **cam}, size))
    done = {}
    for size in sorted({s for _, s in jobs}):
        batch = [j for j, s in jobs if s == size]
        done |= render_golem_batch(batch, out_raw, out_tunic, size=size)
    return done


# ---------- the yard (CryptYardPiece: fence, path, graves, tree, stairs) ----------

GM = "bubbas_reworked_mobs:block/gravestone_rot_"
# a gravestone's rotation as (model, blockstate turn): 8 faces north; 7 and 9 are turned a little either way
STONE = {8: (GM + "0", 2), 9: (GM + "1", 2), 7: (GM + "3", 1)}
LEATHER = [(0xA0, 0x65, 0x40), (0x6B, 0x6B, 0x6B), (0x3A, 0x3A, 0x3A), (0x9D, 0x9D, 0x97), (0x3F, 0x51, 0x33),
           (0x3C, 0x4A, 0x63), (0x1D, 0x1D, 0x21), (0xC8, 0xBB, 0xA0)]
FLOWERS = ["poppy", "dandelion", "oxeye_daisy", "cornflower"]


def stone(s: GScene, cell, rotation: int = 8) -> None:
    model, turn = STONE[rotation]
    s.put(cell, model, turn)


def ground(s: GScene, x0, x1, z0, z1, depth: int = 3, top: str = "grass_block") -> None:
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            s.put((x, 0, z), top)
            for y in range(1, depth):
                s.put((x, -y, z), "dirt")


def fence(s: GScene, x0, x1, z0, z1, gate: int, look: dict, lantern: int | None) -> None:
    """Posts at the corners and two either side of the gate, bars between (look: cell -> 'gone' / 'low' / 'mossy' /
    'broken' / 'post_gone'), the lantern on one gate post."""
    posts = {(x0, z0), (x1, z0), (x0, z1), (x1, z1), (gate - 2, z0), (gate + 2, z0)}
    edge = {(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if x in (x0, x1) or z in (z0, z1)}
    edge -= {(x, z0) for x in range(gate - 1, gate + 2)}
    bars = edge - posts
    for (x, z) in posts & edge:
        k = look.get((x, z), "")
        if k == "post_gone":
            continue
        brick = "mossy_stone_bricks" if k == "mossy" else "cracked_stone_bricks" if k == "broken" else "stone_bricks"
        s.put((x, 1, z), brick)
        if k != "broken":
            s.put((x, 2, z), brick)
            if lantern is not None and (x, z) == (lantern, z0):
                s.put((x, 3, z), "soul_lantern")
    standing = {c for c in bars if look.get(c) != "gone"}
    joined = standing | {c for c in posts & edge if look.get(c) != "post_gone"}
    for (x, z) in standing:
        n, e, so, w = ((x, z - 1) in joined, (x + 1, z) in joined, (x, z + 1) in joined, (x - 1, z) in joined)
        s.bars((x, 1, z), n, e, so, w)
        if look.get((x, z)) != "low":
            s.bars((x, 2, z), n, e, so, w)


def grave(s: GScene, x: int, head: int, kind: str = "standing", plot=("coarse_dirt", "rooted_dirt"), plants=(None, None),
          sleeper: tuple | None = None, rotation: int = 8, sunken: bool = False, grassed: bool = False) -> None:
    """A stone at (x, head) over its two-block plot north of it; the resting dead one under the plot, head at the stone."""
    s.put((x, 0, head), "grass_block")
    if kind in ("standing", "open"):
        stone(s, (x, 1, head), rotation)
    elif kind == "fallen":
        s.put((x, 1, head), "stone_brick_slab")
    for i, z in enumerate((head - 2, head - 1)):
        if grassed:
            s.put((x, 0, z), "grass_block")
        elif kind == "open":
            s.put((x, 0, z), None)
        elif sunken:
            s.put((x, 0, z), None)
            s.put((x, -1, z), plot[i])
        else:
            s.put((x, 0, z), plot[i])
            if plants[i]:
                s.put((x, 1, z), plants[i])
    if sleeper:
        kind_, dye, pose = sleeper
        y = -2 if sunken else -1
        s.put((x, y, head - 1), None)
        if dye:
            s.add(s.sleeper, kind_, pose, (x, y, head - 1), "north", armour="leather", dye=dye, slots="hcl")
        else:
            s.add(s.sleeper, kind_, pose, (x, y, head - 1), "north")


def tree(s: GScene, x: int, z: int, height: int, rnd: random.Random) -> None:
    """YardTrees.OAK: a trunk from the ground, leaves radius 2 below the top and 1 at and above it."""
    s.put((x, 0, z), "dirt")
    for y in range(1, 1 + height):
        s.put((x, y, z), "oak_log")
    top = 1 + height
    for dy in range(-2, 2):
        r = 1 if dy >= 0 else 2
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                corner = abs(dx) == r and abs(dz) == r and r > 0
                if (dx == 0 and dz == 0 and dy < 0) or (corner and rnd.random() < 0.7) or rnd.random() < 0.08:
                    continue
                if s.get((x + dx, top + dy, z + dz)) is None:
                    s.put((x + dx, top + dy, z + dz), "oak_leaves")


def stairs_down(s: GScene, gate: int, top: int, g: int, floor: int, roof: bool = True, torches: bool = True) -> None:
    """CryptYardPiece.vault: 5 wide, stone brick stairs facing north one step per block, brick walls (a parapet round
    the top two steps), a brick roof once below ground, soul torches on the walls at the top."""
    for i in range(g - floor + 1):
        z, y = top + i, g - i
        for x in range(gate - 2, gate + 3):
            if abs(x - gate) == 2:
                for yy in range(y - 1, (g + 1 if i <= 1 else g) + 1):
                    s.put((x, yy, z), ("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks")[(x * 7 + yy * 3 + z) % 5 % 3])
                continue
            s.put((x, y - 1, z), "stone_bricks")
            s.put((x, y, z), "stone_brick_stairs", 3)
            for yy in range(y + 1, y + 4):
                s.put((x, yy, z), None)
            if roof and y + 4 <= g:
                s.put((x, y + 4, z), "stone_bricks")
    if torches:
        s.put((gate - 2, g + 2, top), "soul_torch")
        s.put((gate + 2, g + 2, top), "soul_torch")


def yard() -> GScene:
    """A medium yard, overgrown (the commonest state), 19 square, a family crypt's stairs: graves every 4 rows and every
    other column, 2 clear of the path; one oak in a grave's spot."""
    s = GScene("gy_yard")
    rnd = random.Random(20261217)
    W = D = 19
    gate, stairs_z = W // 2, D - 5
    ground(s, -1, W, -1, D + 2)
    for z in range(0, stairs_z):
        for x in range(gate - 1, gate + 2):
            if x != gate and rnd.random() < 0.5:
                continue
            r = rnd.random()
            s.put((x, 0, z), "coarse_dirt" if r < 0.55 else "gravel" if r < 0.75 else "moss_block" if r < 0.9 else "grass_block")
    look = {(0, 0): "mossy", (12, 0): "gone", (18, 6): "gone", (5, 0): "low", (0, 9): "low", (18, 13): "low",
            (W - 1, D - 1): "mossy", (7, 0): "mossy"}
    fence(s, 0, W - 1, 0, D - 1, gate, look, lantern=gate + 2)
    slots = [(x, h) for h in range(4, stairs_z, 4) for x in range(2, W - 2, 2) if abs(x - gate) > 2]
    tree_slot = (2, 12)
    plots = ["coarse_dirt", "rooted_dirt"]
    for (x, h) in slots:
        if (x, h) == tree_slot:
            tree(s, x, h - 1, 5, rnd)
            continue
        kind = "fallen" if (x, h) in ((4, 8), (14, 4)) else "standing"
        rot = 9 if (x, h) == (12, 8) else 8
        pl = [plots[rnd.random() < 0.35] for _ in range(2)]
        plants = []
        for _ in range(2):
            r = rnd.random()
            plants.append(rnd.choice(FLOWERS) if r < 0.15 else ("short_grass" if rnd.random() < 0.5 else "fern") if r < 0.4 else None)
        grave(s, x, h, kind, tuple(pl), tuple(plants), rotation=rot)
    stairs_down(s, gate, stairs_z, 0, -5)
    return s


def one_grave() -> GScene:
    """One grave cut open along its side: the stone, the plot, and the resting dead lying under both plot blocks,
    head at the stone, in burial leather; dirt two below."""
    s = GScene("gy_grave")
    ground(s, -1, 0, -1, 3, depth=3)
    grave(s, 0, 2, "standing", ("coarse_dirt", "rooted_dirt"), ("poppy", None), sleeper=("skeleton", LEATHER[5], "lying"))
    s.put((0, -1, 0), None)  # the cut: the body overhangs half a block each way
    s.put((0, -1, 2), None)
    return s


STATES = {
    # each a corner of a yard by its gate: what the state's numbers make typical (YardKinds.State)
    "kept": dict(look={}, path="kept", graves=[("standing", 8, ("poppy", None), False, False), ("standing", 8, (None, "cornflower"), False, False)], lantern=True),
    "overgrown": dict(look={(0, 0): "mossy", (3, 0): "gone", (0, 3): "low"}, path="overgrown",
                      graves=[("standing", 8, ("short_grass", "fern"), False, False), ("fallen", 8, (None, "short_grass"), False, False)], lantern=True),
    "sunken": dict(look={(0, 0): "mossy", (2, 0): "gone", (4, 0): "low", (0, 2): "low", (6, 0): "mossy", (0, 5): "low"}, path="sunken",
                   graves=[("standing", 9, (None, None), True, False), ("standing", 7, (None, None), True, False)], lantern=True),
    "collapsed": dict(look={(0, 0): "broken", (1, 0): "gone", (3, 0): "gone", (5, 0): "gone", (0, 2): "gone", (0, 4): "gone",
                            (2, 0): "low", (0, 3): "low", (6, 0): "broken"}, path="collapsed",
                      graves=[("open", 8, (None, None), False, False), ("fallen", 8, (None, None), False, False)], lantern=False),
    "nearly_gone": dict(look={(0, 0): "post_gone", (1, 0): "gone", (2, 0): "gone", (3, 0): "gone", (5, 0): "gone", (0, 1): "gone",
                              (0, 2): "gone", (0, 4): "gone", (0, 5): "gone", (6, 0): "broken", (10, 0): "post_gone"}, path=None,
                        graves=[("gone", 8, (None, None), False, True), ("standing", 9, (None, None), False, True)], lantern=False),
}


def state(name: str) -> GScene:
    """A yard's corner by the gate in one state of breakdown: two graves, the fence, the path."""
    st = STATES[name]
    s = GScene(f"gy_state_{name}")
    rnd = random.Random(name)
    W, D, gate = 8, 7, 8
    ground(s, 0, W - 1, 0, D - 1, depth=3)
    for z in range(0, D):
        for x in range(gate - 1, min(gate + 2, W)):
            p = st["path"]
            r = rnd.random()
            if p is None or (p == "collapsed" and r < 0.5) or (p in ("overgrown", "sunken") and x != gate and rnd.random() < 0.5):
                continue
            block = {"kept": "gravel" if x == gate else "coarse_dirt",
                     "sunken": "mud" if r < 0.5 else "coarse_dirt" if r < 0.8 else "moss_block",
                     "collapsed": "gravel" if r < 0.85 else "cobblestone",
                     "overgrown": "coarse_dirt" if r < 0.55 else "gravel" if r < 0.75 else "moss_block" if r < 0.9 else "grass_block"}[p]
            s.put((x, 0, z), block)
    # the fence: north side and west side of the corner (the far sides are off the picture)
    look = st["look"]
    posts = [(0, 0), (gate - 2, 0)]
    for (x, z) in posts:
        k = look.get((x, z), "")
        if k == "post_gone":
            continue
        brick = "mossy_stone_bricks" if k == "mossy" else "cracked_stone_bricks" if k == "broken" else "stone_bricks"
        s.put((x, 1, z), brick)
        if k != "broken":
            s.put((x, 2, z), brick)
            if st["lantern"] and x == gate - 2:
                s.put((x, 3, z), "soul_lantern")
    bars = [(x, 0) for x in range(1, gate - 2)] + [(0, z) for z in range(1, D)]
    standing = {c for c in bars if look.get(c) != "gone"}
    joined = standing | {c for c in posts if look.get(c, "") != "post_gone"}
    for (x, z) in standing:
        n, e, so, w = ((x, z - 1) in joined, (x + 1, z) in joined, (x, z + 1) in joined or z == D - 1 and x == 0, (x - 1, z) in joined)
        s.bars((x, 1, z), n, e, so, w)
        if look.get((x, z)) != "low":
            s.bars((x, 2, z), n, e, so, w)
    for (x, (kind, rot, plants, sunken, grassed)) in zip((2, 4), st["graves"]):
        sleeper = ("skeleton", None, "lying") if kind == "open" else None
        grave(s, x, 4, kind, ("coarse_dirt", "rooted_dirt"), plants, sleeper=sleeper, rotation=rot, sunken=sunken, grassed=grassed)
    return s


# ---------- the noble crypt (CryptYardPiece.noble) ----------

def noble() -> GScene:
    """The noble crypt from its stairs to its far wall, roof and upper walls cut away (two high kept, pillars whole):
    entry hall 3 wide and 4 long, the 9 x 9 chamber, side halls 3 wide to 10 out with niches every other block, the
    sarcophagus, the two chests and the altar at the far wall, Warding statues on their three spots."""
    s = GScene("gy_noble")
    rnd = random.Random(1335)
    gate, floor, g = 0, 0, 5
    top = 0
    start = top + (g - floor) + 2
    chamber, end = start + 4, start + 4 + 8
    mid = chamber + 4
    CUT = floor + 1

    def wall() -> str:
        r = rnd.random()
        return "polished_andesite" if r < 0.55 else "stone_bricks" if r < 0.8 else "cracked_stone_bricks" if r < 0.92 else "chiseled_stone_bricks"

    for z in range(start - 1, end + 2):
        for x in range(gate - 12, gate + 13):
            in_hall = abs(z - mid) <= 2 and abs(x - gate) > 4
            in_body = z < chamber and abs(x - gate) <= 2 or z >= chamber and abs(x - gate) <= 5
            if not (in_hall or in_body):
                continue
            s.put((x, floor - 1, z), "polished_andesite" if rnd.random() < 0.8 else "smooth_stone")
            for y in range(floor, CUT + 1):
                s.put((x, y, z), wall())
    for z in range(start - 1, end + 1):
        half = 1 if z < chamber else 4
        for x in range(gate - half, gate + half + 1):
            for y in range(floor, CUT + 1):
                s.put((x, y, z), None)
    for x in range(gate - 10, gate + 11):
        if abs(x - gate) <= 4:
            continue
        for z in range(mid - 1, mid + 2):
            for y in range(floor, CUT + 1):
                s.put((x, y, z), None)
    for dx in (-3, 3):
        for z in (chamber + 1, end - 1):
            for y in range(floor, floor + 2):
                s.put((gate + dx, y, z), "chiseled_stone_bricks" if y == floor else "polished_andesite")
            s.put((gate + dx + (1 if dx < 0 else -1), floor, z), rnd.choice(["candle_two_candles_lit", "candle_three_candles_lit", "candle_four_candles"]))
    for z in range(mid - 1, mid + 2):
        s.put((gate - 1, floor, z), "polished_andesite")
        s.put((gate + 1, floor, z), "polished_andesite")
    s.put((gate, floor + 1, mid - 1), "smooth_stone_slab_top")
    s.put((gate, floor + 1, mid), "smooth_stone_slab_top")
    s.put((gate, floor + 1, mid + 1), "smooth_stone_slab_top")
    s.put((gate, floor, mid - 1), "chiseled_stone_bricks")
    s.put((gate, floor, mid + 1), "polished_andesite")
    s.put((gate, floor + 2, mid - 1), "candle_three_candles_lit")
    for side in (-1, 1):
        s.add(s.chest, (gate + side * 2, floor, end), "north")
    s.put((gate, floor, end), "chiseled_stone_bricks")
    s.put((gate, floor + 1, end), "candle_four_candles_lit")
    dressed = {(-6, mid - 2): ("zombie", "iron"), (-6, mid + 2): ("skeleton", None), (-8, mid + 2): ("zombie", "chainmail"),
               (-10, mid - 2): ("skeleton", "gold"), (-10, mid + 2): ("zombie", None), (6, mid + 2): ("skeleton", "iron"),
               (6, mid - 2): ("zombie", None), (8, mid - 2): ("skeleton", "chainmail"), (10, mid + 2): ("zombie", "iron"),
               (10, mid - 2): ("zombie", None), (8, mid + 2): None}
    for side in (-1, 1):
        for k in range(6, 11, 2):
            x = gate + side * k
            for wz in (mid - 2, mid + 2):
                back = wz - 1 if wz < mid else wz + 1
                for y in (floor, floor + 1):
                    s.put((x, y, wz), None)
                    s.put((x, y, back), None)
                who = dressed.get((x, wz), ("skeleton", None))
                if who:
                    s.add(s.sleeper, who[0], "lying", (x, floor, wz), "south" if wz < mid else "north", armour=who[1],
                          right="bow" if who[0] == "skeleton" and (x + wz) % 3 == 0 else None)
        s.put((gate + side * 10, floor, mid), "candle_one_candle_lit" if side < 0 else "candle_two_candles")
    s.add(s.statue, (gate, floor, chamber + 1), "north")
    s.add(s.statue, (gate - 8, floor, mid), "east")
    s.add(s.statue, (gate + 8, floor, mid), "west")
    # the way in: the foot of the stairs from the yard and the doorway landing, cut at the same height
    for i in (g - floor - 1, g - floor):
        z = top + i
        for x in range(gate - 2, gate + 3):
            s.put((x, floor - 1, z), "stone_bricks")
            s.put((x, g - i, z), ("stone_bricks" if (x + z) % 3 else "mossy_stone_bricks") if abs(x - gate) == 2 else "stone_brick_stairs", 3)
    for x in range(gate - 1, gate + 2):
        s.put((x, floor - 1, start - 1), "stone_bricks")
    return s


def hall() -> GScene:
    """A noble crypt's west side hall from the chamber: 3 wide, niches every other block in both long walls (two deep,
    a polished andesite slab over each), armoured dead lying feet to the aisle, a Warding statue in the middle facing
    the chamber, a candle at the far end. The roof is cut away."""
    s = GScene("gy_hall")
    rnd = random.Random(88)

    def wall() -> str:
        r = rnd.random()
        return "polished_andesite" if r < 0.55 else "stone_bricks" if r < 0.8 else "cracked_stone_bricks" if r < 0.92 else "chiseled_stone_bricks"

    for x in range(-12, -1):
        for z in range(-4, 5):
            s.put((x, -1, z), "polished_andesite" if rnd.random() < 0.8 else "smooth_stone")
    for x in range(-11, -1):
        for z in (-3, -2, 2, 3):
            for y in range(0, 3):
                s.put((x, y, z), wall())
    for z in range(-1, 2):
        for y in range(0, 3):
            s.put((-11, y, z), wall())
    who = {(-6, -2): ("zombie", "iron"), (-8, -2): ("skeleton", "chainmail"), (-10, -2): ("zombie", None),
           (-6, 2): ("skeleton", "gold"), (-8, 2): ("zombie", "iron"), (-10, 2): ("skeleton", None)}
    for (x, wz), (kind, arm) in who.items():
        back = wz - 1 if wz < 0 else wz + 1
        s.put((x, 0, wz), None)
        s.put((x, 0, back), None)
        s.put((x, 1, wz), "polished_andesite_slab")
        s.put((x, 1, back), "polished_andesite_slab")
        s.add(s.sleeper, kind, "lying", (x, 0, wz), "south" if wz < 0 else "north", armour=arm,
              right="bow" if kind == "skeleton" and arm is None else "iron_sword" if kind == "zombie" and arm else None)
    s.add(s.statue, (-8, 0, 0), "east")
    s.put((-10, 0, 0), "candle_two_candles_lit")
    return s


def noble_dead() -> GScene:
    s = GScene("gy_noble_dead")
    s.sleeper("zombie", "lying", (0, 0, 0), "north", armour="iron")
    return s


def side(name: str) -> GScene:
    """Side-on pieces for the crypt's cross-section (north to the left): the noble in iron, the statue, a chest."""
    s = GScene(f"gy_side_{name}")
    if name == "noble":
        s.sleeper("zombie", "lying", (0, 0, 0), "north", armour="iron")
    elif name == "statue":
        s.statue((0, 0, 0), "north")
    else:
        s.chest((0, 0, 0), "north")
    return s


def scenes():
    lying_cam = dict(yawDeg=-60, pitchDeg=30, distance=110, target=[0, 4, 0], fovDeg=26)
    small = dict(yawDeg=-35, pitchDeg=42, distance=110, target=[-32, 20, -24], ortho=True, orthoScale=40)
    out = [
        (yard(), dict(yawDeg=-30, pitchDeg=48, distance=110, target=[-43, 18, -48], ortho=True, orthoScale=60), 0.3, 1700),
        (one_grave(), dict(yawDeg=-70, pitchDeg=18, distance=150, target=[0, 2, -16], fovDeg=30), 1.0, 900),
        (noble(), dict(yawDeg=90, pitchDeg=50, distance=110, target=[0, 14, -48], ortho=True, orthoScale=56), 0.3, 1800),
        (noble_dead(), lying_cam, 1.0, 1024),
        (hall(), dict(yawDeg=-90, pitchDeg=24, distance=92, target=[62, 13, 0], fovDeg=44), 0.5, 1800),
    ]
    side_cam = dict(yawDeg=90, pitchDeg=0, distance=100, target=[0, 12, 0], ortho=True, orthoScale=20)
    for name in ("noble", "statue", "chest"):
        out.append((side(name), side_cam, 1.0, 512))
    for name in STATES:
        out.append((state(name), small, 0.55, 800))
    return out


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
