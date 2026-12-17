#!/usr/bin/env python3
# dte:A3
"""Endermen and cairns field-guide renders (specs/posters.md "Field guides"): cairns exactly as CairnDesign lays them
out (a line-for-line port on the same random sources, so a seed gives the game's own cairn), drawn from the jar's
blockstates and block models; endermen on EndermanModel's mesh (26.4), the carried block where CarriedBlockLayer puts
it, items lying on the ground as loot displays do.

  python3 tools/posters/model3d/poses_endermen.py [name ...]   # -> build/posters/renders_tunic/en_*.png
"""
from __future__ import annotations

import functools
import json
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
from block_model import _FACES, _default_uv, _rotate  # noqa: E402
from poses_graveyards import GScene, _resolved  # noqa: E402
from poses_graveyards import _tex as _gtex  # noqa: E402
from poses_undead import _ap, _mul, _rx, _ry, _s, _t  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

F32 = np.float32
M64 = (1 << 64) - 1


def _s64(v: int) -> int:
    v &= M64
    return v - (1 << 64) if v >> 63 else v


# ---------- the game's random sources ----------

def _tex(ref, textures: dict) -> str:
    """A face's texture, following #variables (26.4 model textures may be {"sprite": ...} objects)."""
    textures = {k: (v["sprite"] if isinstance(v, dict) else v) for k, v in textures.items()}
    if isinstance(ref, dict):
        ref = ref["sprite"]
    return _gtex(ref, textures)


def mix_stafford13(z: int) -> int:
    z &= M64
    z = ((z ^ (z >> 30)) * 0xBF58476D1CE4E5B9) & M64
    z = ((z ^ (z >> 27)) * 0x94D049BB133111EB) & M64
    return z ^ (z >> 31)


class Legacy:
    """LegacyRandomSource (BitRandomSource's nextInt / nextFloat / nextDouble)."""

    def __init__(self, seed: int):
        self.seed = (seed ^ 0x5DEECE66D) & ((1 << 48) - 1)

    def next(self, bits: int) -> int:
        self.seed = (self.seed * 0x5DEECE66D + 0xB) & ((1 << 48) - 1)
        v = self.seed >> (48 - bits)
        return v - (1 << 32) if v >= (1 << 31) else v

    def next_int(self, bound: int) -> int:
        if bound & (bound - 1) == 0:
            return (bound * self.next(31)) >> 31
        while True:
            sample = self.next(31)
            mod = sample % bound
            if sample - mod + (bound - 1) < (1 << 31):
                return mod

    def next_float(self) -> np.float32:
        return F32(self.next(24)) * F32(5.9604645e-8)

    def next_double(self) -> float:
        return float(((self.next(26) << 27) + self.next(27)) * float(F32(1.110223e-16)))

    def next_bool(self) -> bool:
        return self.next(1) != 0


class Xoro:
    """XoroshiroRandomSource(seed): upgradeSeedTo128bit, then Xoroshiro128++."""

    def __init__(self, seed: int):
        lo = (seed ^ 7640891576956012809) & M64
        hi = (lo + (-7046029254386353131 & M64)) & M64
        self.lo, self.hi = mix_stafford13(lo), mix_stafford13(hi)

    def next_long(self) -> int:
        rotl = lambda x, k: ((x << k) | (x >> (64 - k))) & M64  # noqa: E731
        s0, s1 = self.lo, self.hi
        r = (rotl((s0 + s1) & M64, 17) + s0) & M64
        s1 ^= s0
        self.lo = rotl(s0, 49) ^ s1 ^ ((s1 << 21) & M64)
        self.hi = rotl(s1, 28)
        return r

    def next_int(self, bound: int) -> int:
        bits = self.next_long() & 0xFFFFFFFF
        m = bits * bound
        frac = m & 0xFFFFFFFF
        if frac < bound:
            start = ((~bound + 1) & 0xFFFFFFFF) % bound
            while frac < start:
                bits = self.next_long() & 0xFFFFFFFF
                m = bits * bound
                frac = m & 0xFFFFFFFF
        return m >> 32

    def next_double(self) -> float:
        return float((self.next_long() >> 11) * float(F32(1.110223e-16)))


# ---------- CairnDesign, ported ----------

H = [(0, -1), (1, 0), (0, 1), (-1, 0)]  # NORTH EAST SOUTH WEST (step x, z)
HN = ["north", "east", "south", "west"]
FORMS = ["chorus", "grove", "spire", "arch", "canopy", "henge", "leaning"]
FORM_WEIGHTS = [F32(v) for v in (0.26, 0.40, 0.54, 0.66, 0.78, 0.89, 1.0)]
PAD_SALT = 0x7EADE0AD5A1E


def _opp(d: int) -> int:
    return (d + 2) % 4


def _rel(p, d: int, n: int = 1):
    return (p[0] + H[d][0] * n, p[1], p[2] + H[d][1] * n)


class Design:
    """CairnDesign on flat ground (groundAt -1): blocks as {(x, y, z): (block, props)}, relative to the origin."""

    def __init__(self, seed: int, offerings: str = "TEMPERATE", pointer: int = 0):
        self.seed = seed
        self.r = Legacy(_s64(mix_stafford13(seed)))
        self.blocks: dict = {}
        self.pointer_rod = None
        self.trade_spot = None
        self.form = self.pick_form()
        self._build(offerings, pointer)

    @staticmethod
    def form_of(seed: int) -> str:
        return FORMS[Design._pick(Legacy(_s64(mix_stafford13(seed))))]

    @staticmethod
    def _pick(r: Legacy) -> int:
        roll = r.next_float()
        for i, w in enumerate(FORM_WEIGHTS):
            if roll < w:
                return i
        return 0

    def pick_form(self) -> str:
        return FORMS[self._pick(self.r)]

    def put(self, p, b, **props):
        self.blocks[p] = (b, props)

    def free(self, p, b, **props) -> bool:
        if p in self.blocks:
            return False
        self.blocks[p] = (b, props)
        return True

    def pick(self, *opts):
        return opts[self.r.next_int(len(opts))]

    def rod(self, p):
        if p[1] <= self.rod_ceiling:
            self.free(p, "end_rod", facing="up")

    def _build(self, offerings: str, pointer: int) -> None:
        r = self.r
        form = self.form
        self.glass = self.pick("magenta_stained_glass", "purple_stained_glass", "pink_stained_glass")
        height = 8 + r.next_int(14 - 8 + 1)
        self.rod_ceiling = height - 2
        footing = {"chorus": lambda: 2 if r.next_float() < F32(0.45) else 1, "grove": lambda: 2 + r.next_int(2),
                   "arch": lambda: 2 + r.next_int(2), "spire": lambda: 1, "henge": lambda: 1, "canopy": lambda: 2,
                   "leaning": lambda: 1 + r.next_int(2)}[form]()
        self.reach = footing
        self.footing_r = footing
        self.footing(footing)
        if form == "chorus":
            a = 1 if r.next_float() < F32(0.55) else 0
            b = 1 if r.next_float() < F32(0.2) else 0
            self.chorus(height, footing, pointer, 1 + a + b, 2)
        elif form == "grove":
            self.chorus(max(7, height - 4), footing, pointer, 3 + r.next_int(3), 1)
        elif form == "spire":
            self.spire(height + 3 + r.next_int(4), pointer)
        elif form == "arch":
            self.arch(max(6, height - 3 - r.next_int(3)), footing, pointer)
        elif form == "canopy":
            self.canopy(max(6, height - 4), pointer)
        elif form == "henge":
            self.henge(max(7, height - 3), pointer)
        else:
            self.leaning(height, footing, pointer)
        if self.pointer_rod is not None:
            top = self.pointer_rod[1]
            for p in [p for p, (b, _) in self.blocks.items() if b == "end_rod" and p[1] >= top and p != self.pointer_rod]:
                del self.blocks[p]
        for p in self.blocks:
            self.reach = max(self.reach, max(abs(p[0]), abs(p[2])))
        self.rim(footing)
        self.offerings(offerings, self.reach)
        self.trade_pad(self.reach)

    # forms
    def chorus(self, height, footing, pointer, trunks, wander):
        r = self.r
        glass_used = False
        starts = [(0, 0, 0)]
        for _ in range(1, trunks):
            for _t in range(8):
                s = (r.next_int(2 * footing + 1) - footing, 0, r.next_int(2 * footing + 1) - footing)
                if all(abs(o[0] - s[0]) + abs(o[2] - s[2]) >= 2 for o in starts):
                    starts.append(s)
                    break
        for i, s in enumerate(starts):
            main = i == 0
            h = height if main else max(4, int(F32(height) * (F32(0.4) + r.next_float() * F32(0.35))))
            glass_used |= self.trunk(s, h, main, pointer, not glass_used, wander, None)

    def spire(self, height, pointer):
        r = self.r
        self.rod_ceiling = height - 2
        for d in range(4):
            self.free((H[d][0] * 2, -1, H[d][1] * 2), "end_stone_brick_stairs", facing=HN[_opp(d)], half="bottom")
        tier = 3 + r.next_int(2)
        y = 0
        while y < height - 1:
            if y > 1 and y % tier == 0:
                self.put((0, y, 0), "purpur_block")
                arms = 2 + r.next_int(3)
                off = r.next_int(4)
                for a in range(arms):
                    d = (off + a) % 4
                    arm = (H[d][0], y, H[d][1])
                    self.free(arm, "purpur_stairs", facing=HN[_opp(d)], half="top")
                    self.rod((arm[0], y + 1, arm[2]))
            else:
                self.put((0, y, 0), "purpur_pillar", axis="y")
            y += 1
        top = (0, y, 0)
        self.put(top, "purpur_block")
        self.place_pointer(top, pointer)

    def arch(self, height, half, pointer):
        r = self.r
        along_x = r.next_bool()
        neg = 3 if along_x else 0          # WEST or NORTH
        a, b = _rel((0, 0, 0), neg, half), _rel((0, 0, 0), _opp(neg), half)
        axis = "x" if along_x else "z"
        for leg in (a, b):
            for y in range(height):
                self.put((leg[0], y, leg[2]), "purpur_pillar", axis="y")
            self.put((leg[0], height, leg[2]), "purpur_block")
        for i in range(-half + 1, half):
            at = _rel((0, height, 0), _opp(neg), i)
            end = abs(i) == half - 1 and half > 1
            toward = neg if i < 0 else _opp(neg)
            if end:
                self.put(at, "purpur_stairs", facing=HN[toward], half="top")
            else:
                self.put(at, "purpur_pillar", axis=axis)
        if r.next_float() < F32(0.6):
            self.put((0, height - 1, 0), self.glass)
        stalk = 2 + r.next_int(2)
        for y in range(height + 1, height + stalk):
            self.put((0, y, 0), "purpur_pillar", axis="y")
        top = (0, height + stalk, 0)
        self.put(top, "purpur_block")
        self.rod_ceiling = top[1] - 1
        self.rod((a[0], height + 1, a[2]))
        self.rod((b[0], height + 1, b[2]))
        self.place_pointer(top, pointer)

    def canopy(self, height, pointer):
        r = self.r
        for y in range(height):
            for dx in (0, 1):
                for dz in (0, 1):
                    self.put((dx, y, dz), "purpur_pillar", axis="y")
        for dx in (0, 1):
            for dz in (0, 1):
                self.put((dx, height, dz), "purpur_block")
        top = (0, height + 2, 0)
        self.rod_ceiling = top[1] - 1
        glass_used = False
        off = r.next_int(8)
        branches = 5 + r.next_int(4)
        dirs = [(1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1)]
        for i in range(branches):
            d = dirs[(off + i) % 8]
            at = (1 if d[0] > 0 else 0, height, 1 if d[1] > 0 else 0)
            length = 2 + r.next_int(2)
            for li in range(length):
                at = (at[0] + d[0], at[1], at[2] + d[1])
                if not self.free(at, "purpur_block" if li == length - 1 else "purpur_slab", type="bottom"):
                    break
            self.rod((at[0], at[1] + 1, at[2]))
            below = (at[0], at[1] - 1, at[2])
            if not glass_used and r.next_float() < F32(0.35) and below not in self.blocks:
                self.put(below, self.glass)
                glass_used = True
        self.put((0, top[1] - 1, 0), "purpur_pillar", axis="y")
        self.put(top, "purpur_block")
        self.place_pointer(top, pointer)

    def henge(self, height, pointer):
        r = self.r
        radius = 3 + r.next_int(2)
        posts = 5 + r.next_int(4)
        start = r.next_double() * math.pi * 2.0
        for i in range(posts):
            a = start + math.pi * 2.0 * i / posts
            x = int(math.floor(math.cos(a) * radius + 0.5))
            z = int(math.floor(math.sin(a) * radius + 0.5))
            tall = 2 + r.next_int(2)
            slab = r.next_bool()
            with_rod = r.next_float() < F32(0.4)
            for y in range(tall):
                self.free((x, y, z), "end_stone_bricks" if y == 0 else "end_stone_brick_wall")
            cap = (x, tall, z)
            self.free(cap, "purpur_slab" if slab else "purpur_block", type="bottom")
            if with_rod:
                self.rod((x, tall + 1, z))
        self.trunk((0, 0, 0), height, True, pointer, True, 1, None)

    def leaning(self, height, footing, pointer):
        lean = self.r.next_int(4)
        self.trunk((0, 0, 0), height, True, pointer, True, 4, lean)
        self.trunk(_rel((0, 0, 0), _opp(lean), footing), max(4, height // 2), False, pointer, False, 2, _opp(lean))

    def place_pointer(self, top, pointer):
        p = _rel(top, pointer)
        if self.free(p, "end_rod", facing=HN[pointer]):
            self.pointer_rod = p
        elif self.free((top[0], top[1] + 1, top[2]), "end_rod", facing=HN[pointer]):
            self.pointer_rod = (top[0], top[1] + 1, top[2])

    def footing(self, radius):
        r = self.r
        shape = r.next_int(4)
        purpur = F32(0.15) if r.next_float() < F32(0.3) else F32(0.0)
        for dx in range(-radius, radius + 1):
            for dz in range(-radius, radius + 1):
                if shape == 0:
                    inside = dx * dx + dz * dz <= radius * radius + 1
                elif shape == 1:
                    inside = True
                elif shape == 2:
                    inside = dx == 0 or dz == 0 or abs(dx) + abs(dz) <= max(1, radius - 1)
                else:
                    inside = abs(dx) + abs(dz) <= radius + 1
                if not inside:
                    continue
                roll = r.next_float()
                self.put((dx, -1, dz), "purpur_block" if roll < purpur else "end_stone" if roll < purpur + F32(0.25) else "end_stone_bricks")

    def rim(self, radius):
        r = self.r
        for d in range(4):
            if r.next_float() < F32(0.55):
                along = r.next_int(2 * radius + 1) - radius
                sx, sz = H[d]
                at = (sx * (radius + 1) + (along if sz != 0 else 0), 0, sz * (radius + 1) + (along if sx != 0 else 0))
                self.free(at, "purpur_slab" if r.next_bool() else "end_stone_brick_slab", type="bottom")

    def trunk(self, start, height, main, pointer, may_glass, wander, lean) -> bool:
        r = self.r
        hung = False
        col = start
        last = None
        y = 0
        while True:
            run = 2 + r.next_int(2)
            i = 0
            while i < run and y < height - 1:
                if not self.free((col[0], y, col[2]), "purpur_pillar", axis="y"):
                    return hung
                i += 1
                y += 1
            knuckle = (col[0], y, col[2])
            if not self.free(knuckle, "purpur_block"):
                return hung
            step = None if y >= height - 1 else self.pick_step(knuckle, last, start, wander, lean)
            if step is None:
                if main:
                    self.rod_ceiling = min(self.rod_ceiling, y - 1)
                    self.place_pointer(knuckle, pointer)
                else:
                    self.rod((knuckle[0], knuckle[1] + 1, knuckle[2]))
                return hung
            if y > 2 and r.next_float() < F32(0.6):
                hung |= self.branch(knuckle, step, may_glass and not hung)
            nxt = _rel(knuckle, step)
            if not self.free(nxt, "purpur_stairs", facing=HN[_opp(step)], half="top"):
                return hung
            col = nxt
            last = step
            y += 1

    def pick_step(self, knuckle, last, start, wander, lean):
        r = self.r
        off = r.next_int(4)
        if lean is not None and r.next_float() < F32(0.7):
            off = lean
        for i in range(4):
            d = (off + i) % 4
            if last is not None and d == _opp(last):
                continue
            n = _rel(knuckle, d)
            if abs(n[0] - start[0]) > wander or abs(n[2] - start[2]) > wander:
                continue
            if n not in self.blocks and (n[0], n[1] + 1, n[2]) not in self.blocks and (n[0], n[1] + 2, n[2]) not in self.blocks:
                return d
        return None

    def branch(self, knuckle, step, may_glass) -> bool:
        r = self.r
        off = r.next_int(4)
        for i in range(4):
            d = (off + i) % 4
            if d == step:
                continue
            length = 1 + r.next_int(2)
            arm = _rel(knuckle, d)
            end = _rel(knuckle, d, length)
            up = lambda p, k=1: (p[0], p[1] + k, p[2])  # noqa: E731
            if arm in self.blocks or end in self.blocks or up(end) in self.blocks or up(end, 2) in self.blocks:
                continue
            if length == 2:
                self.put(arm, "purpur_pillar", axis="x" if H[d][0] else "z")
            self.put(end, "purpur_block")
            top = end
            rise = r.next_int(3)
            k = 0
            while k < rise and up(top) not in self.blocks:
                top = up(top)
                self.put(top, "purpur_pillar", axis="y")
                k += 1
            self.rod(up(top))
            below = (end[0], end[1] - 1, end[2])
            if may_glass and r.next_float() < F32(0.5) and below not in self.blocks:
                self.put(below, self.glass)
                return True
            return False
        return False

    def offerings(self, palette, reach_out):
        r = self.r
        count = 3 + r.next_int(5)
        layout = r.next_int(3)
        angle = r.next_double() * math.pi * 2.0
        spread = math.pi * 0.7 if layout == 1 else math.pi * 2.0
        chance = F32(0.34) if palette in ("SANDY", "BADLANDS") else F32(0.16)
        tnt_at = r.next_int(count) if r.next_float() < chance else -1
        used = []
        for i in range(count):
            if layout == 2:
                distance = reach_out + 1.6 + i * 1.6
            else:
                angle += spread / count * (0.7 + r.next_double() * 0.6)
                distance = reach_out + 1.6 + r.next_double() * 1.4
            x = int(math.floor(math.cos(angle) * distance + 0.5))
            z = int(math.floor(math.sin(angle) * distance + 0.5))
            if any(abs(u[0] - x) <= 1 and abs(u[2] - z) <= 1 for u in used):
                continue
            base = (x, 0, z)
            if (x, -1, z) in self.blocks or base in self.blocks or (x, 1, z) in self.blocks:
                continue
            used.append(base)
            if i == tnt_at:
                self.put(base, "tnt")
                continue
            yrot = math.degrees(angle) - 90.0
            outward = [2, 3, 0, 1][math.floor(yrot / 90.0 + 0.5) & 3]  # from2DDataValue: S W N E
            self.offering(palette, base, outward)
        if not used:
            for d in range(4):
                base = _rel((0, 0, 0), d, reach_out + 2)
                if (base[0], -1, base[2]) not in self.blocks and base not in self.blocks and (base[0], 1, base[2]) not in self.blocks:
                    self.offering(palette, base, d)
                    return

    def trade_pad(self, reach_out):
        pr = Xoro(_s64(self.seed ^ PAD_SALT))
        start = pr.next_double() * math.pi * 2.0
        first = pr.next_int(3)
        for k in range(3):
            ring = 3 + (first + k) % 3
            for i in range(16):
                a = start + math.pi * 2.0 * i / 16.0
                x = int(math.floor(math.cos(a) * (reach_out + ring) + 0.5))
                z = int(math.floor(math.sin(a) * (reach_out + ring) + 0.5))
                if not self.pad_fits(x, z):
                    continue
                self.put((x, 0, z), "purpur_block")
                for d in range(4):
                    self.put((x + H[d][0], 0, z + H[d][1]), "end_stone_brick_slab", type="bottom")
                self.trade_spot = (x, 1, z)
                return

    def pad_fits(self, x, z) -> bool:
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if abs(dx) + abs(dz) > 2:
                    continue
                for dy in range(-2, 3):
                    if (x + dx, dy, z + dz) in self.blocks:
                        return False
        return True

    def offering(self, palette, base, outward):
        r = self.r
        roll = r.next_float()
        sink = lambda g: self.put((base[0], -1, base[2]), g)  # noqa: E731

        def plant(soil, p):
            sink(soil)
            self.put(base, p)
        if palette == "TEMPERATE":
            if roll < F32(0.65):
                plant("grass_block", self.pick("poppy", "dandelion", "cornflower", "azure_bluet", "oxeye_daisy", "red_tulip"))
            elif roll < F32(0.8):
                self.put(base, "pumpkin")
            elif roll < F32(0.92):
                self.put(base, "carved_pumpkin", facing=HN[outward])
            else:
                sink("clay")
        elif palette == "FLOWERY":
            plant("grass_block", self.pick("allium", "lily_of_the_valley", "pink_tulip", "cornflower", "oxeye_daisy"))
        elif palette == "TAIGA":
            if roll < F32(0.5):
                plant("podzol", self.pick("red_mushroom", "brown_mushroom"))
            elif roll < F32(0.75):
                plant("grass_block", "lily_of_the_valley")
            else:
                self.put(base, "pumpkin")
        else:
            raise ValueError(palette)

    def end_blocks(self) -> int:
        return sum(1 for p, (b, _) in self.blocks.items() if b not in HOLDABLE)

    def ordered(self) -> list:
        """Bottom up, insertion order within a layer (Comparator.comparingInt on y, a stable sort)."""
        return sorted(self.blocks.items(), key=lambda e: e[0][1])


HOLDABLE = {"grass_block", "podzol", "clay", "poppy", "dandelion", "cornflower", "azure_bluet", "oxeye_daisy", "red_tulip",
            "pumpkin", "carved_pumpkin", "tnt", "allium", "lily_of_the_valley", "pink_tulip", "red_mushroom", "brown_mushroom"}


def stats(n: int = 2000) -> None:
    """The spec's table (specs/endermen/cairns.md "Numbers"): seeds 31337 x 1..2000, temperate, pointer north."""
    by: dict[str, list[int]] = {}
    for s in range(1, n + 1):
        d = Design(s * 31337, "TEMPERATE", 0)
        by.setdefault(d.form, []).append(d.end_blocks())
    for f in FORMS:
        v = by.get(f, [])
        print(f"{f:8s} {100 * len(v) / n:5.1f}%  avg {sum(v) / max(1, len(v)):5.1f}  max {max(v) if v else 0}")




# ---------- blockstates and the scene ----------

DEFAULTS = {"shape": "straight", "type": "bottom", "snowy": "false", "waterlogged": "false", "up": "true", "north": "none",
            "east": "none", "south": "none", "west": "none", "half": "bottom", "moisture": "0", "lit": "false"}
GLASSY = ("glass", "leaves")


@functools.lru_cache(maxsize=None)
def _blockstate(block: str) -> dict:
    return json.loads(vanilla_jar.read_bytes(f"assets/minecraft/blockstates/{block}.json"))


def models_for(block: str, props: dict) -> list[tuple[str, int, int]]:
    """The jar's blockstate: (model, x, y) for a block with these properties (defaults filled in)."""
    st = {**DEFAULTS, **{k: str(v) for k, v in props.items()}}
    if block in ("end_rod",):
        st.setdefault("facing", "up")
    bs = _blockstate(block)
    out = []
    if "variants" in bs:
        for key, v in bs["variants"].items():
            if all(st.get(k) == val for k, val in (kv.split("=") for kv in key.split(",") if kv)):
                v = v[0] if isinstance(v, list) else v
                return [(v["model"], v.get("x", 0), v.get("y", 0))]
        raise KeyError(f"{block} {st}")
    for part in bs["multipart"]:
        when = part.get("when", {})
        if all(st.get(k) in str(val).split("|") for k, val in when.items() if k != "OR"):
            a = part["apply"]
            a = a[0] if isinstance(a, list) else a
            out.append((a["model"], a.get("x", 0), a.get("y", 0)))
    return out


def _xy(p, x: int, y: int):
    """A blockstate's turn of a point in block pixels: x first (up toward north), then y (north toward east)."""
    px_, py, pz = p
    for _ in range((x // 90) % 4):
        py, pz = 8 + (pz - 8), 8 - (py - 8)
    for _ in range((y // 90) % 4):
        px_, pz = 16 - pz, px_
    return (px_, py, pz)


def _xy_dir(d, x: int, y: int):
    dx, dy, dz = d
    for _ in range((x // 90) % 4):
        dy, dz = dz, -dy
    for _ in range((y // 90) % 4):
        dx, dz = -dz, dx
    return (dx, dy, dz)


@functools.lru_cache(maxsize=None)
def _full(model: str) -> bool:
    if any(g in model for g in GLASSY):
        return False
    els, _ = _resolved(model)
    return len(els) == 1 and els[0]["from"] == [0, 0, 0] and els[0]["to"] == [16, 16, 16]


GRASS_T = (0x79, 0xC0, 0x5A)   # forest-ish grass: a temperate cairn site
ENDER = vanilla_jar.open_image("textures/entity/enderman/enderman.png").convert("RGBA")
_eyes = vanilla_jar.open_image("textures/entity/enderman/enderman_eyes.png").convert("RGBA")
ENDER.alpha_composite(_eyes)
TA_ITEMS = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"


class EScene(GScene):
    """GScene with full blockstates (x and y turns), endermen, carried blocks and items lying on the ground."""

    def block(self, cell, block: str, **props) -> None:
        ms = models_for(block, props)
        self.cells[tuple(cell)] = [(m, (x, y), GRASS_T if block in ("grass_block",) else None) for m, x, y in ms]

    def _opaque(self, cell) -> bool:
        c = self.cells.get(cell)
        return bool(c) and len(c) == 1 and _full(c[0][0]) and c[0][1] == (0, 0) or bool(c) and _full(c[0][0])

    def _emit(self, cell, model: str, turn, tint) -> None:
        rx, ry = turn if isinstance(turn, tuple) else (0, turn * 90)
        elements, textures = _resolved(model)
        quads = []
        for el in elements:
            a, b = el["from"], el["to"]
            for face, info in el.get("faces", {}).items():
                cull = info.get("cullface")
                nd = _xy_dir({"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}[face], rx, ry)
                if cull:
                    cd = _xy_dir({"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}[cull], rx, ry)
                    if self._opaque((cell[0] + cd[0], cell[1] + cd[1], cell[2] + cd[2])):
                        continue
                ref = _tex(info["texture"], textures)
                t = (tint or GRASS_T) if "tintindex" in info else None
                ox, oy = self._tile(ref, t)
                u0, v0, u1, v1 = info.get("uv", _default_uv(face, a, b))
                corners, _ = _FACES[face]
                pts = []
                for c in corners(a, b):
                    q = _xy(_rotate(c, el.get("rotation")), rx, ry)
                    pts.append([-(q[0] - 8.0), -q[1], q[2] - 8.0])
                n = [-nd[0], -nd[1], nd[2]]
                bx, by, bz = cell
                pts = [[-16 * bx + p[0], 24 - 16 * by + p[1], 16 * bz + p[2]] for p in pts]
                quads.append({"p": [pts[1], pts[0], pts[3], pts[2]], "n": n, "uv": [ox + u1, oy + v0, ox + u0, oy + v1]})
        self.parts["root"]["boxes"].append({"quads": quads})

    def ground(self, x0, x1, z0, z1, y: int = -1, depth: int = 2, top: str = "grass_block") -> None:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if (x, y, z) not in self.cells:
                    self.block((x, y, z), top)
                for d in range(1, depth):
                    if (x, y - d, z) not in self.cells:
                        self.block((x, y - d, z), "dirt")

    def cairn(self, d: "Design", only: set | None = None, origin=(0, 0, 0)) -> None:
        for p, (b, props) in d.blocks.items():
            if only is not None and p not in only:
                continue
            self.block((p[0] + origin[0], p[1] + origin[1], p[2] + origin[2]), b, **props)

    # endermen
    def enderman(self, at, face, look=None, carry: str | None = None, creepy: bool = False, arms: float = 0.0,
                 legs: float = 0.0, held: str | None = None) -> None:
        """EndermanModel at `at` (blocks; feet on y), facing the world point `face` (x, z); `look`: the world point
        (x, y, z) its head turns to; carry: CarriedBlockLayer's block; creepy: the jaw open as when angry."""
        ox, oy = self._atlas(ENDER)
        self.n += 1
        k = f"e{self.n}"
        dx, dz = face[0] - at[0], face[1] - at[2]
        yaw = math.atan2(dx, -dz)
        self.parts[f"{k}_cell"] = {"name": f"{k}_cell", "parent": "root", "offset": [-16.0 * at[0], -16.0 * at[1], 16.0 * at[2]],
                                   "rotation": [0.0, yaw, 0.0], "boxes": []}
        hp, hy = 0.0, 0.0
        if look is not None:
            lx, ly, lz = look[0] - at[0], look[1] - (at[1] + 2.55), look[2] - at[2]
            hy = math.atan2(lx, -lz) - yaw
            hy = (hy + math.pi) % (2 * math.pi) - math.pi
            hy = max(-0.9, min(0.9, hy))
            hp = -math.atan2(ly, math.hypot(lx, lz))

        def box(uv, origin, size, g=0.0):
            return {"uv": [uv[0] + ox, uv[1] + oy], "origin": [origin[i] - g for i in range(3)],
                    "size": [size[i] + 2 * g for i in range(3)], "uv_size": list(size)}

        def part(name, pivot, rot, boxes, parent=None):
            self.parts[f"{k}_{name}"] = {"name": f"{k}_{name}", "parent": parent or f"{k}_cell", "offset": list(pivot),
                                         "rotation": list(rot), "boxes": boxes}
        head_y = -13.0 - (5.0 if creepy else 0.0)
        part("head", (0, head_y, 0), (hp, -hy, 0.0), [box((0, 0), (-4, -8, -4), (8, 8, 8))])
        part("hat", (0, 5.0 if creepy else 0.0, 0), (0, 0, 0), [box((0, 16), (-4, -8, -4), (8, 8, 8), -0.5)], parent=f"{k}_head")
        part("body", (0, -14, 0), (0, 0, 0), [box((32, 16), (-4, 0, -2), (8, 12, 4))])
        ax = -0.5 if carry else arms
        az = 0.05 if carry else 0.0
        part("right_arm", (-5, -12, 0), (ax, 0, az), [box((56, 0), (-1, -2, -1), (2, 30, 2))])
        part("left_arm", (5, -12, 0), (ax if carry else -arms, 0, -az), [box((56, 0), (-1, -2, -1), (2, 30, 2))])
        part("right_leg", (-2, -5, 0), (legs, 0, 0), [box((56, 0), (-1, 0, -1), (2, 30, 2))])
        part("left_leg", (2, -5, 0), (-legs, 0, 0), [box((56, 0), (-1, 0, -1), (2, 30, 2))])
        # the model's root sits 24 px above the feet
        self.parts[f"{k}_cell"]["offset"][1] += 0.0
        if carry:
            m = _mul(_s(16), _mul(_t(0, 0.6875, -0.75), _mul(_rx(math.radians(20)), _mul(_ry(math.radians(45)),
                     _mul(_t(0.25, 0.1875, 0.25), _mul(_s3(-0.5, -0.5, 0.5), _ry(math.radians(90))))))))
            self.parts[f"{k}_cell"]["boxes"].append({"quads": self._block_quads(carry, m)})
        if held:
            self._hand_item(f"{k}_right_arm", held)

    def _block_quads(self, block: str, m) -> list:
        quads = []
        for model, rx, ry in models_for(block, {}):
            elements, textures = _resolved(model)
            for el in elements:
                a, b = el["from"], el["to"]
                for face, info in el.get("faces", {}).items():
                    ref = _tex(info["texture"], textures)
                    t = GRASS_T if "tintindex" in info else None
                    ox, oy = self._tile(ref, t)
                    u0, v0, u1, v1 = info.get("uv", _default_uv(face, a, b))
                    corners, _ = _FACES[face]
                    pts = [_ap(m, [c[0] / 16, c[1] / 16, c[2] / 16]) for c in corners(a, b)]
                    e1 = [pts[1][i] - pts[0][i] for i in range(3)]
                    e2 = [pts[3][i] - pts[0][i] for i in range(3)]
                    n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]]
                    ln = math.sqrt(sum(c * c for c in n)) or 1.0
                    quads.append({"p": [pts[1], pts[0], pts[3], pts[2]], "n": [-c / ln for c in n],
                                  "uv": [ox + u1, oy + v0, ox + u0, oy + v1]})
        return quads

    def _hand_item(self, part: str, item: str) -> None:
        from poses_undead import Scene
        Scene._held(self, part, item, False)

    def lay(self, cell, tex: Image.Image, turn_deg: float = 0.0, size: float = 13.0, lift: float = 0.0) -> None:
        """An item lying flat on the block below `cell`, as a ground loot display: one pixel cube per texel."""
        self.add(self._lay, cell, tex, turn_deg, size, lift)

    def _lay(self, cell, tex: Image.Image, turn_deg: float, size: float, lift: float) -> None:
        im = tex.convert("RGBA").crop((0, 0, 16, 16))
        ox, oy = self._atlas(im)
        k = size / 16
        th = 1.0
        c, s_ = math.cos(math.radians(turn_deg)), math.sin(math.radians(turn_deg))
        bx, by, bz = cell
        pix = im.load()

        def P(x, y, z):  # item pixel space (x right, z down the texture) -> viewer
            x, z = (x - 8) * k, (z - 8) * k
            x, z = x * c - z * s_, x * s_ + z * c
            return [-16 * bx - x, 24 - 16 * by - (y + lift), 16 * bz + z]
        quads = []
        for j in range(16):
            for i in range(16):
                if pix[i, j][3] < 128:
                    continue
                uv = [ox + i + 0.2, oy + j + 0.2, ox + i + 0.8, oy + j + 0.8]
                quads.append({"p": [P(i, th, j), P(i + 1, th, j), P(i + 1, th, j + 1), P(i, th, j + 1)], "n": [0, -1, 0], "uv": uv})
                for (di, dj), pts in (((0, -1), [P(i, th, j), P(i + 1, th, j), P(i + 1, 0, j), P(i, 0, j)]),
                                      ((0, 1), [P(i + 1, th, j + 1), P(i, th, j + 1), P(i, 0, j + 1), P(i + 1, 0, j + 1)]),
                                      ((-1, 0), [P(i, th, j + 1), P(i, th, j), P(i, 0, j), P(i, 0, j + 1)]),
                                      ((1, 0), [P(i + 1, th, j), P(i + 1, th, j + 1), P(i + 1, 0, j + 1), P(i + 1, 0, j)])):
                    ni, nj = i + di, j + dj
                    if 0 <= ni < 16 and 0 <= nj < 16 and pix[ni, nj][3] >= 128:
                        continue
                    e1 = [pts[1][q] - pts[0][q] for q in range(3)]
                    e2 = [pts[3][q] - pts[0][q] for q in range(3)]
                    n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]]
                    ln = math.sqrt(sum(v * v for v in n)) or 1.0
                    quads.append({"p": pts, "n": [v / ln for v in n], "uv": uv})
        self.parts["root"]["boxes"].append({"quads": quads})


def _s3(x, y, z):
    return [[x, 0, 0, 0], [0, y, 0, 0], [0, 0, z, 0], [0, 0, 0, 1]]


def item_tex(name: str) -> Image.Image:
    p = TA_ITEMS / f"{name}.png"
    return Image.open(p) if p.exists() else vanilla_jar.open_image(f"textures/item/{name}.png")


def render(only: set[str] | None = None) -> dict:
    out_raw, out_tunic = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
    jobs = []
    for sc, cam, scale, size in scenes():
        if only and sc.name not in only:
            continue
        jobs.append(({"name": sc.name, "modelSpec": sc.spec(scale), "pose": {}, "glow": 0.0, **cam}, size))
    done = {}
    for size in sorted({s for _, s in jobs}):
        batch = [j for j, s in jobs if s == size]
        done |= render_golem_batch(batch, out_raw, out_tunic, size=size)
    return done


# ---------- the scenes ----------

HERO = 38854476          # a chorus cairn, the commonest form: two trunks, a purple pane, temperate offerings
GOLDEN = 2.399963        # vigilPlace: an enderman's place on the ring turns by the golden angle with its id


def box_radius(d: Design) -> int:
    """CairnSite.radius(): the design box's farthest extent from the origin (pad and offerings included)."""
    xs = [p[0] for p in d.blocks]
    zs = [p[2] for p in d.blocks]
    return max(-min(xs), max(xs), -min(zs), max(zs))


def vigil_places(d: Design, ids) -> list[tuple[int, int]]:
    r = box_radius(d) + 3 + 0.5
    out = []
    for i in ids:
        a = i * GOLDEN
        out.append((math.floor(0.5 + math.cos(a) * r), math.floor(0.5 + math.sin(a) * r)))
    return out


def top_of(d: Design) -> int:
    return max(p[1] for p in d.blocks)


STRUCT = lambda b: b not in HOLDABLE  # noqa: E731
FORM_SEEDS = {"chorus": 641442, "grove": 12939649, "spire": 15841, "arch": 1758021, "canopy": 324682, "henge": 2945871,
              "leaning": 3262631}     # each near its form's average End-block count, with glass where the form hangs it
NATURAL_STUB = {"grass_block", "podzol", "clay", "poppy", "dandelion", "cornflower", "azure_bluet", "oxeye_daisy",
                "red_tulip", "pumpkin", "allium", "lily_of_the_valley", "pink_tulip", "red_mushroom", "brown_mushroom"}


def disc(s: EScene, R: float, depth: int = 2) -> None:
    """A round patch of ground, so a wide ring stays compact on the page."""
    n = int(math.ceil(R))
    for x in range(-n, n + 1):
        for z in range(-n, n + 1):
            if x * x + z * z <= R * R:
                s.ground(x, x, z, z, depth=depth)


def hero(seed: int = HERO, name: str = "en_hero", ids=range(11, 17), only=None, folk=None) -> EScene:
    """A finished cairn with its offerings and trade pad, and a vigil ring staring at it."""
    s = EScene(name)
    d = Design(seed)
    disc(s, box_radius(d) + 4.6)
    s.cairn(d, only=only)
    gaze = (0, top_of(d) / 2, 0)
    for x, z in vigil_places(d, ids):
        s.enderman((x, 0, z), (0, 0), look=gaze)
    return s


def form(name: str) -> EScene:
    """One form alone: structure, footing and rim on a little ground, no offerings or pad."""
    d = Design(FORM_SEEDS[name])
    s = EScene(f"en_form_{name}")
    keep = {p for p, (b, _) in d.blocks.items() if STRUCT(b)}
    pad = d.trade_spot
    keep -= {(pad[0] + dx, 0, pad[2] + dz) for dx, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))}
    r = max(max(abs(p[0]), abs(p[2])) for p in keep) + 1
    s.ground(-r, r, -r, r, depth=1)
    s.cairn(d, only=keep)
    return s


def stage(k: int) -> EScene:
    """The hero cairn growing: a too-neat patch of flowers, the footing going in, half up, finished."""
    d = Design(HERO)
    s = EScene(f"en_grow_{k}")
    order = [p for p, (b, _) in d.ordered() if STRUCT(b) or b not in NATURAL_STUB]
    stub = {p for p, (b, _) in d.blocks.items() if b in NATURAL_STUB}
    n = [0, 7, len(order) // 2, len(order)][k]
    disc(s, box_radius(d) + 1.2, depth=1)
    s.cairn(d, only=stub | set(order[:n]))
    if k == 1:        # a builder carries the next end stone in; another clears grass where the footing sinks
        s.enderman((3, 0, 3), (0, 0), look=(0, 0, 0), carry="end_stone_bricks")
        s.enderman((-3, 0, -1), (0, 0), look=(-1, -1, 1))
    elif k == 2:
        nxt = order[n]
        s.enderman((3, 0, 2), (0, 0), look=(nxt[0], nxt[1], nxt[2]), carry=d.blocks[nxt][0] if d.blocks[nxt][0] != "end_rod" else "purpur_block")
        s.enderman((-3, 0, 2), (0, 0), look=(0, 3, 0), carry="purpur_pillar")
        s.enderman((-2, 0, -4), (0, 0), look=(0, 2, 0), carry="purpur_block")
    elif k == 3:
        for x, z in [(4, 3), (-4, 3), (-3, -4), (4, -3)]:
            s.enderman((x, 0, z), (0, 0), look=(0, top_of(d) / 2, 0))
    return s


def pad(name: str, item: str | None, who: str | None = None) -> EScene:
    """A trade pad: a purpur plinth skirted by four end stone brick slabs; an item lying on it; an enderman 2 out."""
    s = EScene(name)
    s.ground(-3, 3, -3, 3, depth=1)
    s.block((0, 0, 0), "purpur_block")
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        s.block((dx, 0, dz), "end_stone_brick_slab")
    if item:
        s.lay((0, 1, 0), item_tex(item), 18)
    if who == "stare":
        s.enderman((2, 0, -1), (0, 0), look=(0, 1.1, 0))
    elif who == "courier":
        s.enderman((-1, 0, -2), (0, 0), look=(0, 1.1, 0), arms=-0.3)
    return s


def mend() -> EScene:
    """A dug hole in the grass, and an enderman come with the very block that was taken."""
    s = EScene("en_mend")
    s.ground(-3, 3, -2, 2, depth=3)
    for c in ((0, -1, 0), (1, -1, 0), (1, -1, -1)):
        s.put(c, None)
    s.enderman((-2, 0, 1), (0, 0), look=(0.5, -0.5, 0), carry="grass_block")
    return s


def trample() -> EScene:
    """Farmland on what was dirt: an enderman jumps on it till it breaks back to dirt."""
    s = EScene("en_trample")
    s.ground(-2, 2, -2, 2, depth=2)
    for x in (-1, 0, 1):
        for z in (-1, 0, 1):
            s.block((x, -1, z), "farmland")
    s.enderman((0, 0.45, 0), (0, 3), legs=0.35)
    return s


def one(name: str, **kw) -> EScene:
    s = EScene(name)
    s.ground(0, 0, 0, 0, depth=1)
    s.enderman((0, 0, 0), (0, 3), **kw)
    return s


def offering() -> EScene:
    """A finished cairn's foot (its footing's edge) and the offering lying in the grass two blocks out."""
    s = EScene("en_offer")
    s.ground(-1, 4, -2, 2, depth=1)
    for z in (-2, -1, 0, 1, 2):
        s.block((-1, -1, z), "end_stone_bricks" if z % 3 else "end_stone")
    s.block((-1, 0, 0), "purpur_pillar", axis="y")
    s.lay((2, 0, 0), item_tex("totem_of_the_beginning"), -25, size=14)
    return s


def scenes():
    big = dict(yawDeg=-35, pitchDeg=32, distance=110, target=[0, 22, 0], ortho=True, orthoScale=62)
    formcam = dict(yawDeg=-35, pitchDeg=24, distance=110, target=[0, 30, 0], ortho=True, orthoScale=52)
    growcam = dict(yawDeg=-35, pitchDeg=30, distance=110, target=[0, 20, 0], ortho=True, orthoScale=40)
    padcam = dict(yawDeg=-35, pitchDeg=34, distance=110, target=[0, 12, 0], ortho=True, orthoScale=22)
    small = dict(yawDeg=-35, pitchDeg=26, distance=110, target=[0, 10, 0], ortho=True, orthoScale=26)
    figure = dict(yawDeg=-25, pitchDeg=10, distance=110, target=[0, -4, 0], ortho=True, orthoScale=26)
    out = [(hero(), big, 0.5, 1800)]
    out += [(form(f), formcam, 0.5, 700) for f in FORMS]
    out += [(stage(k), growcam, 0.5, 800) for k in range(4)]
    out += [(pad("en_pad_item", "rotten_flesh"), padcam, 1.0, 700), (pad("en_pad_stare", "rotten_flesh", "stare"), padcam, 1.0, 700),
            (pad("en_pad_gone", None), padcam, 1.0, 700), (pad("en_pad_answer", "ender_pearl", "courier"), padcam, 1.0, 700)]
    out += [(mend(), small, 1.0, 800), (trample(), small, 1.0, 800), (offering(), small, 1.0, 700)]
    out += [(one("en_angry", creepy=True), figure, 1.0, 700), (one("en_busy", carry="purpur_pillar"), figure, 1.0, 700),
            (one("en_calm"), figure, 1.0, 700)]
    return out


if __name__ == "__main__":
    if sys.argv[1:2] == ["stats"]:
        stats()
        sys.exit(0)
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
