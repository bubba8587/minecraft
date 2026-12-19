#!/usr/bin/env python3
# dte:A3
"""Renders for the Beginning's field-guide pages and the front old-book page (specs/posters.md "Field guides"): the
sanctuary block for block as the mod lays it (BeginningSanctuaryBuilder.sanctuaryLayout() and finalityLayout(), dumped
by running the mod's own classes, so the pictures follow the layout and can't drift from it): the octagonal quartz core
and its drums, the 12 plinths and their runes, the Sifting statue, the bridges broken by barrier gaps (barriers draw as
nothing, as in game), the natural gate islands, the dissolving south. Rune Gates 5 wide (14 rune slots, two plain
keystones, a 3x3 opening) with the Chisel's real rune faces lit as the Beginning lights them, the portal pane's own
texture, statues from their block models. (The Echo that is Unending's price: poses_fragments fr_echo.)

  python3 tools/posters/model3d/poses_beginning.py [name ...]   # -> build/posters/renders_tunic/bg_*.png
"""
from __future__ import annotations

import functools
import glob
import hashlib
import math
import os
import random
import subprocess
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import poses_fabricators as pf  # noqa: E402
import poses_graveyards as pg  # noqa: E402
from block_model import _FACES  # noqa: E402
from poses_graveyards import GScene, YAW, _decode  # noqa: E402
from poses_treasures import rune_face  # noqa: E402
from poses_undead import _uri  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402
from render_totems import build_totem_statue_spec  # noqa: E402

TA = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts"
Y = 0  # the plaza (PLAZA_Y 64) as cell y 0

# BeginningSanctuaryBuilder.PLINTHS: statue id, plinth (x, z), rune face, accent block, rune id
PLINTHS = [
    ("warding", 3, -8, "south", "iron_block", 22), ("keeping", 6, -6, "south", "crying_obsidian", 10),
    ("gathering", 8, -3, "west", "waxed_oxidized_copper", 6), ("fortification", 8, 3, "west", "polished_blackstone", 5),
    ("growth", 6, 6, "north", "moss_block", 17), ("seeking", 3, 8, "north", "lapis_block", 18),
    ("sifting", -3, 8, "north", "warped_wart_block", 24), ("end", -6, 6, "north", "purpur_block", 4),
    ("herding", -8, 3, "east", "red_wool", 7), ("clear_skies", -8, -3, "east", "quartz_block", 2),
    ("north_wind", -6, -6, "south", "packed_ice", 13), ("undying", -3, -8, "south", "gold_block", 20),
]
SIFTING_STANDS = "sifting"   # BeginningSanctuaryBuilder.siftingStatue: on its plinth from the start, facing south
# BeginningSanctuaryBuilder.GATES: cardinal, origin (x, z) at cell y 1, axis, island centre (x, z)
GATES = {"north": ((-2, -37), "x", (0, -36)), "east": ((37, -2), "z", (36, 0)), "west": ((-37, -2), "z", (-36, 0))}
# BeginningPatterns (5 wide): the 14 rune slots in pattern order, the two keystones, the 3x3 opening
RUNE_SLOTS = [(0, 0), (1, 0), (3, 0), (4, 0), (4, 1), (4, 2), (4, 3), (4, 4), (3, 4), (1, 4), (0, 4), (0, 3), (0, 2), (0, 1)]
KEYSTONES = [(2, 0), (2, 4)]
INTERIOR = [(u, v) for u in (1, 2, 3) for v in (1, 2, 3)]
# one world's patterns (per world in game; any 14 letters stand for one)
PATTERN = {"north": "qhxbmrtekafwzn", "east": "lpgudyocvsjhia", "west": "tkarnebzwqgmyf"}
BEGINNING_LIT = 0.85   # ChiselTuning.BEGINNING_LIT_OPACITY: a lit rune's white layer inside the Beginning


# ---- the layout, from the mod's own classes ----
TA_MOD = REPO / "mods/bubbas_totems_artifacts"
LAYOUT_SRC = TA_MOD / "src/main/java/io/github/bubba8587/bubbas_totems_artifacts/thebeginning"
LAYOUT_CLS = TA_MOD / "build/classes/java/main/io/github/bubba8587/bubbas_totems_artifacts/thebeginning"
LAYOUT_JAVA = r"""
import java.io.PrintWriter;
import java.lang.reflect.Field;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder;

public class BeginningDump {
  public static void main(String[] a) throws Exception {
    net.minecraft.SharedConstants.tryDetectVersion();
    net.minecraft.server.Bootstrap.bootStrap();
    // the mod's blocks register on first use, after vanilla froze the registries (Fabric's loader unfreezes them in game)
    Field frozen = MappedRegistry.class.getDeclaredField("frozen"), holders = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
    frozen.setAccessible(true); holders.setAccessible(true);
    for (var reg : BuiltInRegistries.REGISTRY) {
      if (reg instanceof MappedRegistry<?> m) { frozen.setBoolean(m, false); holders.set(m, new java.util.IdentityHashMap<>()); }
    }
    try (PrintWriter w = new PrintWriter(a[0])) {
      for (var e : BeginningSanctuaryBuilder.sanctuaryLayout().entrySet()) { BlockPos b = e.getKey(); w.println("s " + b.getX() + "," + b.getY() + "," + b.getZ() + " " + BlockStateParser.serialize(e.getValue())); }
      for (var e : BeginningSanctuaryBuilder.finalityLayout().entrySet()) { BlockPos b = e.getKey(); w.println("f " + b.getX() + "," + b.getY() + "," + b.getZ() + " " + BlockStateParser.serialize(e.getValue())); }
    }
  }
}
"""


def _dump() -> Path:
    """The layout dump, keyed by the compiled classes (rebuilt first when a source is newer than its class)."""
    srcs = sorted(LAYOUT_SRC.glob("*.java"))
    stale = not LAYOUT_CLS.exists() or any(not (LAYOUT_CLS / (j.stem + ".class")).exists()
                                           or (LAYOUT_CLS / (j.stem + ".class")).stat().st_mtime < j.stat().st_mtime for j in srcs)
    if stale:
        env = {**os.environ, "JAVA_HOME": "/opt/jdk25"} if Path("/opt/jdk25").exists() else None
        subprocess.run([str(REPO / "gradlew"), "-q", ":bubbas_totems_artifacts:compileJava"], cwd=REPO, check=True, env=env)
    h = hashlib.sha1()
    for c in sorted(LAYOUT_CLS.glob("*.class")):
        h.update(c.read_bytes())
    raw = REPO / "build/posters/blocks_raw"
    out = raw / f"beginning_layout_{h.hexdigest()[:12]}.txt"
    if out.exists():
        return out
    for old in raw.glob("beginning_layout_*.txt"):
        old.unlink()
    work = raw / "beginning_dump"
    work.mkdir(parents=True, exist_ok=True)
    (work / "BeginningDump.java").write_text(LAYOUT_JAVA, encoding="utf-8")
    home = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
    mc = sorted(glob.glob(str(home / "caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/26.4/*-26.4.jar")))
    libs = [j for j in glob.glob(str(home / "caches/modules-2/files-2.1/**/*.jar"), recursive=True)
            if "sources" not in j and any(k in j for k in ("mojang", "guava", "gson", "fastutil", "jspecify", "log4j", "slf4j", "commons",
                                                         "joml", "netty", "jopt", "jtracy", "icu4j", "oshi", "jna", "lz4", "fabric"))]
    cp = os.pathsep.join([mc[0], str(TA_MOD / "build/classes/java/main"), *libs])
    java = Path("/opt/jdk25" if Path("/opt/jdk25").exists() else os.environ.get("JAVA_HOME", "")) / "bin"
    subprocess.run([str(java / "javac"), "-cp", cp, "-d", str(work), str(work / "BeginningDump.java")], check=True, capture_output=True)
    tmp = out.with_suffix(".part")
    subprocess.run([str(java / "java"), "-cp", f"{work}{os.pathsep}{cp}", "BeginningDump", str(tmp)], check=True, capture_output=True)
    tmp.rename(out)
    return out


@functools.lru_cache(maxsize=None)
def layout() -> tuple[dict, dict]:
    """(sanctuary, finality): cell (x, y from the plaza, z) -> (block name, props), as the mod's layouts hold them."""
    sanct, fin = {}, {}
    for line in _dump().read_text(encoding="utf-8").splitlines():
        which, pos, state = line.split(" ", 2)
        name, _, rest = state.partition("[")
        props = dict(kv.split("=") for kv in rest.rstrip("]").split(",")) if rest else {}
        x, y, z = (int(v) for v in pos.split(","))
        (sanct if which == "s" else fin)[(x, y - 64, z)] = (name.split(":", 1)[1] if name.startswith("minecraft:") else name, props)
    return sanct, fin


def plan_extent() -> tuple[int, int, int, int]:
    """(min x, max x, min z, max z) of the sanctuary's layout: the plan render's edges, in blocks."""
    sanct = layout()[0]
    return (min(p[0] for p in sanct), max(p[0] for p in sanct), min(p[2] for p in sanct), max(p[2] for p in sanct))


def bridge_gaps() -> list[tuple[int, int]]:
    """The barrier cells at deck height (x, z): the bridges' invisible walkway (BeginningIsles.isGapStep)."""
    return sorted((p[0], p[2]) for p, c in layout()[0].items() if c[0] == "barrier" and p[1] == 0)


def gate_blocks(card: str) -> tuple[str, str, str, str]:
    """(frame, corner, keystone, deck) of a gate as the layout builds it."""
    sanct = layout()[0]
    (ox, oz), axis, (cx, cz) = GATES[card]
    at = (lambda u, v: (ox + u, 1 + v, oz)) if axis == "x" else (lambda u, v: (ox, 1 + v, oz + u))
    return sanct[at(1, 0)][0], sanct[at(0, 0)][0], sanct[at(2, 0)][0], sanct[(cx + 1, 0, cz + 1)][0]


for b in ("smooth_quartz", "quartz_block", "calcite", "polished_deepslate", "sea_lantern", "emerald_block",
          "amethyst_block", "quartz_bricks", "chiseled_quartz_block", "iron_block", "crying_obsidian", "oxidized_copper",
          "polished_blackstone", "moss_block", "lapis_block", "purpur_block", "red_wool", "packed_ice", "gold_block",
          "polished_blackstone_bricks", "end_stone_bricks", "oxidized_cut_copper", "prismarine_bricks", "gilded_blackstone",
          "brain_coral_block", "deepslate_tiles", "snow_block", "warped_wart_block"):
    pg.FULL.add(b)
for b in ("purpur_pillar", "chiseled_tuff_bricks", "waxed_oxidized_copper"):
    pg.FULL.add(b)


@functools.lru_cache(maxsize=None)
def _tex(block: str) -> Image.Image:
    from vanilla_jar import open_image
    im = open_image(f"textures/block/{block}.png").convert("RGBA")
    return im.crop((0, 0, im.width, im.width)).resize((16, 16), Image.NEAREST)


@functools.lru_cache(maxsize=None)
def _face_tex(block: str, face: str) -> str:
    """The texture name (under textures/block) a full block's model puts on face (cube_all, cube_column, bottom-top)."""
    _, textures = pg._resolved(block)
    keys = {"up": ("up", "top", "end", "all", "side"), "down": ("down", "bottom", "end", "all", "side")}.get(face, (face, "side", "all"))
    for k in keys:
        if k in textures:
            return _sprite_tex("#" + k, textures).split("/", 1)[1]
    return block


def _beginning_lit(block: str, lit: Image.Image) -> Image.Image:
    """A lit rune face as the Beginning draws it: the glyph's texels under BEGINNING_LIT white instead of 45 %."""
    base = vanilla_jar_face(block)
    out = lit.copy()
    bp, lp, op = base.load(), lit.load(), out.load()
    for yy in range(16):
        for xx in range(16):
            if lp[xx, yy][:3] != bp[xx, yy][:3]:
                r, g, b, a = bp[xx, yy]
                op[xx, yy] = tuple(int(v + (255 - v) * BEGINNING_LIT) for v in (r, g, b)) + (a,)
    return out


@functools.lru_cache(maxsize=None)
def vanilla_jar_face(block: str) -> Image.Image:
    from vanilla_jar import open_image
    return open_image(f"textures/block/{block}.png").convert("RGBA").crop((0, 0, 16, 16))


class BScene(GScene):
    """A GScene that also takes cubes with their own face images (rune faces) and a glow layer (lit runes, portal)."""

    def __init__(self, name: str):
        super().__init__(name)
        self.glows: list[tuple[Image.Image, int]] = []

    def _img(self, im: Image.Image, glow: Image.Image | None = None) -> tuple[int, int]:
        ox, oy = self._atlas(im)
        if glow is not None:
            self.glows.append((glow, oy))
        return ox, oy

    def _quads(self, cell, a, b, faces: dict[str, tuple[int, int]]) -> None:
        quads = []
        for face, (ox, oy) in faces.items():
            corners, n = _FACES[face]
            pts = [[-(q[0] - 8.0), -q[1], q[2] - 8.0] for q in corners(a, b)]
            bx, by, bz = cell
            pts = [[-16 * bx + p[0], 24 - 16 * by + p[1], 16 * bz + p[2]] for p in pts]
            quads.append({"p": [pts[1], pts[0], pts[3], pts[2]], "n": [-n[0], -n[1], n[2]], "uv": [ox + 16, oy, ox, oy + 16]})
        self.parts["root"]["boxes"].append({"quads": quads})

    def rune_block(self, cell, block: str, runes: dict[str, tuple[str, str]]) -> None:
        """A full block of block, its faces in runes (face: (letter, blank / carved / lit / glow)) carved as the Chisel does;
        lit is the Beginning's white-lit rune, glow a rune lit anywhere else (a weathered gate's, near)."""
        faces = {}
        for f in ("north", "south", "east", "west", "up", "down"):
            tex = _face_tex(block, f)
            ch, state = runes.get(f, ("", "blank"))
            if not ch or state == "blank":
                faces[f] = self._img(_tex(tex))
                continue
            im = rune_face(tex, ch, "lit" if state == "glow" else state)
            glow = None
            if state in ("lit", "glow"):
                if state == "lit":
                    im = _beginning_lit(tex, im)
                base, lit = _tex(tex).load(), im.load()
                glow = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
                gp = glow.load()
                for yy in range(16):
                    for xx in range(16):
                        if lit[xx, yy][:3] != base[xx, yy][:3]:
                            gp[xx, yy] = lit[xx, yy]
            faces[f] = self._img(im, glow)
        self.add(self._quads, cell, (0, 0, 0), (16, 16, 16), faces)

    def portal(self, cell, axis: str) -> None:
        """A beginning_portal pane (beginning_portal_ns / _ew: a 4 px slab, light 15, its texture's first frame)."""
        im = Image.open(TA / "textures/block/beginning_portal.png").convert("RGBA").crop((0, 0, 16, 16))
        uv = self._img(im, im)
        if axis == "x":
            self.add(self._quads, cell, (0, 0, 6), (16, 16, 10), {"north": uv, "south": uv})
        else:
            self.add(self._quads, cell, (6, 0, 0), (10, 16, 16), {"east": uv, "west": uv})

    def statue_of(self, cell, statue: str, facing: str) -> None:
        """A totem statue block (its model, plinth included) standing in cell."""
        if not (TA / f"models/block/totem_statue_{statue}.json").exists():
            return

        def fn():
            spec = build_totem_statue_spec(statue)
            ox, oy = self._atlas(_decode(spec["texture"]))
            self.n += 1
            boxes = [{**b, "uv": [b["uv"][0] + ox, b["uv"][1] + oy]} for b in spec["parts"]["root"]["boxes"]]
            self.parts[f"st{self.n}"] = {"name": f"st{self.n}", "parent": "root",
                                         "offset": [-16.0 * cell[0], 24.0 - 16.0 * cell[1], 16.0 * cell[2]],
                                         "rotation": [0.0, YAW[facing], 0.0], "boxes": boxes}
        self.add(fn)

    def spec(self, scale: float = 1.0) -> dict:
        out = super().spec(scale)
        w, h = out["texture_size"]
        glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for im, y in self.glows:
            glow.paste(im, (0, y))
        out["glow_texture"] = _uri(glow)
        return out


def gate(s: BScene, origin, axis: str, frame: str, key: str, keystone: str, pattern: str, state: str) -> None:
    """A standing Rune Gate: state dark (blank frame), lit (its pattern glowing, no portal) or open (glowing, portal)."""
    for i, (u, v) in enumerate(RUNE_SLOTS):
        cell = (origin[0] + u, Y + 1 + v, origin[1]) if axis == "x" else (origin[0], Y + 1 + v, origin[1] + u)
        st = "blank" if state == "dark" else "lit"
        faces = ("north", "south") if axis == "x" else ("east", "west")
        corner = u in (0, 4) and v in (0, 4)
        s.rune_block(cell, key if corner else frame, {f: (pattern[i], st) for f in faces})
    for u, v in KEYSTONES:
        cell = (origin[0] + u, Y + 1 + v, origin[1]) if axis == "x" else (origin[0], Y + 1 + v, origin[1] + u)
        s.put(cell, keystone)
    if state == "open":
        for u, v in INTERIOR:
            s.portal((origin[0] + u, Y + 1 + v, origin[1]) if axis == "x" else (origin[0], Y + 1 + v, origin[1] + u), axis)


def _sprite_tex(ref, textures: dict) -> str:
    """poses_graveyards._tex, also reading 26.4's texture objects ({"sprite": ..., "force_translucent": true}: glass)."""
    for _ in range(10):
        if isinstance(ref, dict):
            ref = ref.get("sprite", "")
        if not ref.startswith("#"):
            break
        ref = textures.get(ref[1:], "")
    if isinstance(ref, dict):
        ref = ref.get("sprite", "")
    return ref if ":" in ref else "minecraft:" + ref


pf._tex = _sprite_tex   # the fabricator scene's own resolver, which this scene's glass needs
GRASS_TINTED = ("grass_block_top", "grass_block_side_overlay", "short_grass")


class LScene(pf.FScene):
    """The layout block for block (full blockstates, daylight: the white void lights everything), plus BScene's rune
    faces, portal panes and statues."""

    def __init__(self, name: str, cells: dict):
        super().__init__(name, dict(cells), floor=1.0)
        self.extra: list = []

    _quads = BScene._quads
    rune_block = BScene.rune_block
    portal = BScene.portal
    statue_of = BScene.statue_of

    def _img(self, im, glow=None):
        return self._atlas(im, glow)

    def _atlas(self, im: Image.Image, glow: Image.Image | None = None) -> tuple[int, int]:
        """Each image with a 1 px border of its own edge texels, so a face sampled at its tile's edge never picks up
        the neighbouring tile."""
        def pad(src):
            out = Image.new("RGBA", (src.width + 2, src.height + 2), (0, 0, 0, 0))
            for dx, dy in ((0, 1), (2, 1), (1, 0), (1, 2), (0, 0), (2, 0), (0, 2), (2, 2), (1, 1)):
                out.paste(src, (dx, dy))
            return out
        x, y = super()._atlas(pad(im), pad(glow) if glow is not None else None)
        return x + 1, y + 1

    # vanilla's flat face shading (ModelBlockRenderer: up 1.0, north and south 0.8, east and west 0.6, down 0.5)
    SHADE = {(0, 1, 0): 1.0, (0, -1, 0): 0.5, (0, 0, 1): 0.8, (0, 0, -1): 0.8, (1, 0, 0): 0.6, (-1, 0, 0): 0.6}

    def _face_light(self, p, d, on_edge: bool) -> float:
        return self.SHADE.get(tuple(d), 1.0)

    def add(self, fn, *args, **kw) -> None:
        self.extra.append((fn, args, kw))

    def _tile(self, ref: str, k: float, emissive: bool):
        key = (ref, round(k, 2), emissive)
        if key not in self.tiles and ref.rsplit("/", 1)[-1] in GRASS_TINTED:
            from PIL import ImageChops
            im = ImageChops.multiply(pg._image(ref), Image.new("RGBA", (16, 16), (*(min(255, int(c * 1.1)) for c in pg.GRASS), 255)))
            self.tiles[key] = self._atlas(im)
        return super()._tile(ref, k, emissive)

    def build(self) -> None:
        super().build()
        for fn, args, kw in self.extra:
            fn(*args, **kw)

    def spec(self, scale: float = 1.0) -> dict:
        self.build()
        return pf._scaled(super().spec(), scale)


def sanctuary(name: str, gates: dict[str, str], statues: bool, beginning: bool = False, finality: bool = False) -> LScene:
    """The sanctuary as the layout holds it: the plinths' runes lit (every rune glows in the Beginning), the Sifting
    statue where the layout stands it; each gate dark (blank frame), lit (its pattern glowing) or open (and its pane);
    statues: every other plinth filled, facing the altar; beginning: the Totem of the Beginning on the Heart Altar;
    finality: the fifth bridge and Finality Island too, the Totem of Unending on its pedestal."""
    sanct, fin = layout()
    cells = {p: c for p, c in sanct.items() if c[0] != "barrier"}
    if finality:
        cells.update({p: c for p, c in fin.items() if c[0] != "barrier"})
    standing = [(p, c[1]) for p, c in cells.items() if c[0].endswith(":totem_statue")]
    for p, _ in standing:
        del cells[p]
    runes = {}
    for statue, x, z, face, _accent, rid in PLINTHS:
        runes[(x, Y + 1, z)] = (cells.pop((x, Y + 1, z))[0], {face: (chr(97 + rid), "lit")})
    for card, ((ox, oz), axis, _c) in GATES.items():
        st = gates.get(card, "dark")
        faces = ("north", "south") if axis == "x" else ("east", "west")
        for i, (u, v) in enumerate(RUNE_SLOTS):
            cell = (ox + u, Y + 1 + v, oz) if axis == "x" else (ox, Y + 1 + v, oz + u)
            runes[cell] = (cells.pop(cell)[0], {f: (PATTERN[card][i], "blank" if st == "dark" else "lit") for f in faces})
    s = LScene(name, cells)
    for cell, (block, faces) in runes.items():
        s.rune_block(cell, block, faces)
    for card, ((ox, oz), axis, _c) in GATES.items():
        if gates.get(card) == "open":
            for u, v in INTERIOR:
                s.portal((ox + u, Y + 1 + v, oz) if axis == "x" else (ox, Y + 1 + v, oz + u), axis)
    for p, props in standing:
        s.statue_of(p, props.get("totem", "sifting"), props.get("facing", "south"))
    if statues:
        for statue, x, z, face, *_ in PLINTHS:
            if statue != SIFTING_STANDS:
                s.statue_of((x, Y + 2, z), statue, face)   # looking in toward the altar, as its rune does
    if beginning:
        s.statue_of((0, Y + 3, 0), "beginning", "south")
    if finality:
        s.statue_of((0, 74 - 64 + 2, -74), "unending", "south")
    return s


def plaza_side(name: str = "bg_plaza_side", reach: int = 16) -> LScene:
    """The plaza island alone (the layout within reach blocks of the altar), for a side view from a little below: the
    quartz core, its soffit and the upside-down cairn hanging under it (BeginningIsles.CairnTree)."""
    sanct, _ = layout()
    cells = {p: c for p, c in sanct.items() if c[0] != "barrier" and not c[0].endswith(":totem_statue")
             and abs(p[0]) <= reach and abs(p[2]) <= reach}
    return LScene(name, cells)


def lone_gate(name: str, card: str, state: str, frame: str | None = None, key: str | None = None, keystone: str | None = None,
              floor: str | None = None) -> BScene:
    """One gate, axis X, on a strip of floor; its blocks as the layout builds that gate unless given."""
    s = BScene(name)
    f0, k0, ks0, deck = gate_blocks(card)
    for u in range(-1, 6):
        for z in (-1, 0, 1):
            s.put((u, Y, z), floor or deck)
    gate(s, (0, 0), "x", frame or f0, key or k0, keystone or ks0, PATTERN[card], state)
    return s


def pocket() -> BScene:
    """The Totem of Unending's pocket gate: a 3x3 pane in open air on the ground, no frame."""
    s = BScene("bg_pocket")
    for u in range(-2, 3):
        for z in (-1, 0, 1):
            s.put((u, Y, z), "grass_block")
    for u in (-1, 0, 1):
        for v in (1, 2, 3):
            s.portal((u, Y + v, 0), "x")
    return s


WT_ENTITY = REPO / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures/entity"


def glimmer() -> BScene:
    """A wild Glimmer, hovering: vanilla's AllayModel.createBodyLayer (26.4) under the Glimmer's own texture, wings
    spread as AllayModel holds them flying (x 0.436, y -/+0.611)."""
    s = BScene("bg_glimmer")
    ox, oy = s._atlas(Image.open(WT_ENTITY / "glimmer/glimmer_stage0.png").convert("RGBA"))

    def part(name, parent, offset, rot, boxes):
        s.parts[name] = {"name": name, "parent": parent, "offset": list(offset), "rotation": list(rot), "boxes": boxes}

    def box(uv, origin, size, g=0.0):
        return {"uv": [uv[0] + ox, uv[1] + oy], "origin": [origin[i] - g for i in range(3)],
                "size": [max(0.02, size[i] + 2 * g) for i in range(3)], "uv_size": list(size)}
    part("g_root", "root", (0, 23.5, 0), (0, 0, 0), [])
    part("g_head", "g_root", (0, -3.99, 0), (0, 0, 0), [box((0, 0), (-2.5, -5, -2.5), (5, 5, 5))])
    part("g_body", "g_root", (0, -4, 0), (0, 0, 0), [box((0, 10), (-1.5, 0, -1), (3, 4, 2)), box((0, 16), (-1.5, 0, -1), (3, 5, 2), -0.2)])
    part("g_rarm", "g_body", (-1.75, 0.5, 0), (0, 0, 0), [box((23, 0), (-0.75, -0.5, -1), (1, 4, 2), -0.01)])
    part("g_larm", "g_body", (1.75, 0.5, 0), (0, 0, 0), [box((23, 6), (-0.25, -0.5, -1), (1, 4, 2), -0.01)])
    part("g_rwing", "g_body", (-0.5, 0, 0.6), (0.436, -0.611, 0), [box((16, 14), (0, 1, 0), (0, 5, 8))])
    part("g_lwing", "g_body", (0.5, 0, 0.6), (0.436, 0.611, 0), [box((16, 14), (0, 1, 0), (0, 5, 8))])
    return s


def statue(name: str, which: str) -> BScene:
    s = BScene(name)
    s.statue_of((0, 0, 0), which, "north")
    return s


def scenes():
    first = {"north": "open"}
    top = dict(yawDeg=180, pitchDeg=89.5, distance=120, target=[0, 0, 0], ortho=True, orthoScale=70)
    bird = dict(yawDeg=180, pitchDeg=42, distance=150, target=[0, 0, 0], ortho=True, orthoScale=60)
    ring = dict(yawDeg=180, pitchDeg=36, distance=150, target=[-2, 6, 0], ortho=True, orthoScale=62)
    g = dict(yawDeg=200, pitchDeg=12, distance=150, target=[-40, 48, 0], ortho=True, orthoScale=62)
    return [
        (sanctuary("bg_sanctuary_top", first, False), top, 0.1, 1800),
        (sanctuary("bg_sanctuary_bird", first, False), bird, 0.1, 1800),
        (sanctuary("bg_ring_full", {"north": "open", "east": "open", "west": "open"}, True, True), ring, 0.3, 1600),
                (lone_gate("bg_gate_west_dark", "west", "dark"), g, 1.0, 900),
        (lone_gate("bg_gate_west_lit", "west", "lit"), g, 1.0, 900),
        (lone_gate("bg_gate_copy", "west", "open", frame="end_stone_bricks", key="end_stone_bricks", keystone="end_stone_bricks",
                   floor="end_stone"), g, 1.0, 900),
        (plaza_side(), dict(yawDeg=200, pitchDeg=-4, distance=160, target=[0, -19, 0], ortho=True, orthoScale=84), 0.3, 1000),
        (statue("bg_statue_unending", "unending"), dict(yawDeg=-22, pitchDeg=22, distance=108, target=[0, 6.5, 0], fovDeg=16), 1.0, 900),
        (glimmer(), dict(yawDeg=-30, pitchDeg=10, distance=120, target=[0, 6, 0], fovDeg=9), 1.0, 600),
        (pocket(), dict(yawDeg=200, pitchDeg=12, distance=150, target=[-8, 40, 0], ortho=True, orthoScale=56), 1.0, 900),
    ]


# ---- the engraved sanctuary (front old-book page): the layout's blocks drawn as line and hatching ----
# a material's tone on top faces (0 bare paper .. 4 dense cross-hatch); side faces add 1 or 2
ENGRAVE_TONE = {"quartz": 0, "pillar": 0, "cquartz": 1, "glass": 1, "lamp": 0, "gold": 2, "emerald": 2, "plinth": 3,
                "accent": 2, "frame": 1, "corner": 2, "keystone": 0, "deck": 1, "earth": 2, "stone": 2, "dark": 3,
                "endstone": 1, "obsidian": 4, "statue": 1}
# the layout's blocks by material (first matching word in the block's name)
ENGRAVE_MAT = [("chiseled_quartz", "cquartz"), ("quartz", None), ("glass", "glass"), ("sea_lantern", "lamp"),
               ("froglight", "lamp"), ("shroomlight", "lamp"), ("gold_block", "gold"), ("emerald_block", "emerald"),
               ("chiseled_tuff_bricks", "plinth"), ("obsidian", "obsidian"), ("end_stone", "endstone"), ("purpur", "endstone"),
               ("blackstone", "dark"), ("basalt", "dark"), ("netherrack", "dark"), ("magma", "dark"), ("nether_gold", "dark"),
               ("nylium", "earth"), ("deepslate", "dark"), ("dirt", "earth"), ("grass_block", "earth"), ("moss", "earth"),
               ("stone", "stone"), ("cobblestone", "stone"), ("tuff", "stone"), ("ore", "stone")]
PLANTS = ("short_grass", "roots", "fungus", "cornflower", "lily_of_the_valley", "chorus", "vines", "end_rod", "dripstone",
          "iron_chain", "hanging_roots")
def _engrave_mat(name: str, cell, gate_cells: dict, accents: set) -> str:
    if cell in gate_cells:
        return gate_cells[cell]
    if cell in accents:
        return "accent"
    if "quartz_pillar" in name:
        return "pillar"
    for word, mat in ENGRAVE_MAT:
        if word in name:
            return mat or "quartz"
    return "stone"


def sanctuary_boxes(gates: dict[str, str]) -> list[tuple]:
    """The layout as boxes (x0, y0, z0, x1, y1, z1, material, kind, rune face): kind block, slab, portal (an open
    gate's pane) or void (a dark gate's empty opening, drawn as shadow). Barriers draw as nothing; thin hanging and
    standing details (roots, vines, chains, plants, end rods) are left to the engraver's eye; the statue a small block."""
    sanct = layout()[0]
    gate_cells, faces = {}, {}
    for card, ((ox, oz), axis, _c) in GATES.items():
        at = (lambda u, v: (ox + u, 1 + v, oz)) if axis == "x" else (lambda u, v: (ox, 1 + v, oz + u))
        face = {"north": "south", "east": "west", "west": "east"}[card]
        for u, v in RUNE_SLOTS:
            gate_cells[at(u, v)] = "corner" if u in (0, 4) and v in (0, 4) else "frame"
            if gates.get(card, "dark") != "dark":
                faces[at(u, v)] = face
        for u, v in KEYSTONES:
            gate_cells[at(u, v)] = "keystone"
    for _, x, z, face, _a, _r in PLINTHS:
        faces[(x, 1, z)] = face
    accents = {(x, 0, z) for _, x, z, *_ in PLINTHS}
    out: dict = {}
    extra = []
    for (x, y, z), (name, props) in sanct.items():
        if name == "barrier" or any(w in name for w in PLANTS):
            continue
        if name.endswith(":totem_statue"):
            extra.append((x + 0.2, y, z + 0.2, x + 0.8, y + 0.95, z + 0.8, "statue", "slab", None))
            extra.append((x + 0.3, y + 0.95, z + 0.3, x + 0.7, y + 1.4, z + 0.7, "statue", "slab", None))
            continue
        m = _engrave_mat(name, (x, y, z), gate_cells, accents)
        if name.endswith("_wall"):
            extra.append((x + 0.25, y, z + 0.25, x + 0.75, y + 1, z + 0.75, m, "slab", None))
        elif name.endswith("_slab") and props.get("type") != "double":
            lo = y + (0.5 if props.get("type") == "top" else 0)
            extra.append((x, lo, z, x + 1, lo + 0.5, z + 1, m, "slab", None))
        elif name.endswith("_stairs"):
            top = props.get("half") == "top"
            lo = y + (0.5 if top else 0)
            extra.append((x, lo, z, x + 1, lo + 0.5, z + 1, m, "slab", None))
            hy = y if top else y + 0.5
            f = props.get("facing", "north")
            bx = {"north": (x, z, x + 1, z + 0.5), "south": (x, z + 0.5, x + 1, z + 1),
                  "west": (x, z, x + 0.5, z + 1), "east": (x + 0.5, z, x + 1, z + 1)}[f]
            extra.append((bx[0], hy, bx[1], bx[2], hy + 0.5, bx[3], m, "slab", None))
        else:
            out[(x, y, z)] = (x, y, z, x + 1, y + 1, z + 1, m, "block", faces.get((x, y, z)))
    for card, ((ox, oz), axis, _c) in GATES.items():
        state = gates.get(card, "dark")
        x0, y0, z0 = (ox + 1, 2, oz) if axis == "x" else (ox, 2, oz + 1)
        if axis == "x":
            extra.append((x0, y0, z0 + 0.375, x0 + 3, y0 + 3, z0 + 0.625, card, "portal" if state == "open" else "void", None))
        else:
            extra.append((x0 + 0.375, y0, z0, x0 + 0.625, y0 + 3, z0 + 3, card, "portal" if state == "open" else "void", None))
    return list(out.values()) + extra


EDGE_GROUP: dict = {}   # materials drawn as one surface (none: each material ends in a line)
GATE_MATS = {"frame", "corner", "keystone", "north", "east", "west", "south"}
_NORMALS = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}


def _hatch_defs(ink: str) -> str:
    """Hatch patterns by tone: tops ruled along the page, walls ruled upright, darker tones crossed."""
    out = []
    for kind, ang in (("t", 0), ("s", 90)):
        for tone, (gap, cross) in {1: (4.6, False), 2: (3.2, False), 3: (3.0, True), 4: (2.3, True), 5: (1.7, True)}.items():
            w = 0.75 if tone < 5 else 0.9
            out.append(f'<pattern id="{kind}{tone}" width="{gap}" height="{gap}" patternUnits="userSpaceOnUse" patternTransform="rotate({ang})">'
                       f'<rect width="{gap}" height="{gap}" fill="#fff"/><line x1="0" y1="{gap / 2}" x2="{gap}" y2="{gap / 2}" stroke="{ink}" stroke-width="{w}"/></pattern>')
            if cross:
                out.append(f'<pattern id="{kind}{tone}x" width="{gap * 1.2}" height="{gap * 1.2}" patternUnits="userSpaceOnUse" patternTransform="rotate({ang + 55})">'
                           f'<line x1="0" y1="{gap * 0.6}" x2="{gap * 1.2}" y2="{gap * 0.6}" stroke="{ink}" stroke-width="{w * 0.85}"/></pattern>')
    return "".join(out)


def engraved_sanctuary(gates: dict[str, str] | None = None, yaw: float = 40.0, pitch: float = 28.0, width: float = 790.0,
                       ink: str = "rgb(58,40,26)", out: Path | None = None) -> Path:
    """The sanctuary as an old-book engraving (SVG): an orthographic bird's-eye from the south-west, low enough to show the drums and spire hanging under the core, every visible
    face hatched by its tone and lit side, outlines only where a surface or material ends, lit runes as notches on the
    open gate, the open gate's pane white with rays, the dark gates' openings in shadow; the clouds below are the page's own."""
    gates = gates if gates is not None else {"north": "open"}
    boxes = sanctuary_boxes(gates)
    cells = {(int(b[0]), int(b[1]), int(b[2])): b for b in boxes if b[7] == "block"}
    f, t = math.radians(yaw), math.radians(pitch)
    view = (-math.sin(f) * math.cos(t), math.sin(t), math.cos(f) * math.cos(t))

    def proj(p):
        x, y, z = p
        xr = x * math.cos(f) + z * math.sin(f)
        zr = -x * math.sin(f) + z * math.cos(f)
        return xr, zr * math.sin(t) - y * math.cos(t)

    def depth(p):
        return p[0] * view[0] + p[1] * view[1] + p[2] * view[2]

    faces = []   # (depth, polygon world points, fill, edges [(a, b)], extra svg)
    for b in boxes:
        x0, y0, z0, x1, y1, z1, mat, kind, rune = b
        cell = (int(x0), int(y0), int(z0))
        dz = depth(((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2))
        for name, n in _NORMALS.items():
            if n[0] * view[0] + n[1] * view[1] + n[2] * view[2] <= 0.02:
                continue
            if kind == "block" and (cell[0] + n[0], cell[1] + n[1], cell[2] + n[2]) in cells \
                    and cells[(cell[0] + n[0], cell[1] + n[1], cell[2] + n[2])][7] == "block":
                continue
            ax = [i for i in range(3) if n[i] == 0]
            lo, hi = [x0, y0, z0], [x1, y1, z1]
            base = [hi[i] if n[i] > 0 else lo[i] for i in range(3)]

            def corner(a_hi, b_hi, base=base, ax=ax, lo=lo, hi=hi):
                p = list(base)
                p[ax[0]] = hi[ax[0]] if a_hi else lo[ax[0]]
                p[ax[1]] = hi[ax[1]] if b_hi else lo[ax[1]]
                return tuple(p)
            poly = [corner(0, 0), corner(1, 0), corner(1, 1), corner(0, 1)]
            if kind == "portal":
                fill = "#fff"
            elif kind == "void":
                fill = "url(#s5)|url(#s5x)"
            else:
                tone = ENGRAVE_TONE[mat]
                if name != "up":
                    k = (n[0] * view[0] + n[2] * view[2]) / math.hypot(view[0], view[2])
                    tone += 1 if k > 0.7 else 2
                tone = min(tone, 4)
                kk = "t" if name == "up" else "s"
                fill = "#fff" if tone == 0 else (f"url(#{kk}{tone})" + (f"|url(#{kk}{tone}x)" if tone >= 3 else ""))
            edges = []
            for (ai, side), (pa, pb) in (((0, 0), (poly[0], poly[3])), ((0, 1), (poly[1], poly[2])),
                                          ((1, 0), (poly[0], poly[1])), ((1, 1), (poly[3], poly[2]))):
                if kind == "block":
                    e = [0, 0, 0]
                    e[ax[ai]] = 1 if side else -1
                    nb = (cell[0] + e[0], cell[1] + e[1], cell[2] + e[2])
                    over = (nb[0] + n[0], nb[1] + n[1], nb[2] + n[2])
                    o = cells.get(over)
                    nbb = cells.get(nb)
                    if nbb and EDGE_GROUP.get(nbb[6], nbb[6]) == EDGE_GROUP.get(mat, mat) and not (o and o[7] == "block"):
                        continue
                edges.append((pa, pb))
            extra = ""
            if rune == name:
                c = [sum(p[i] for p in poly) / 4 for i in range(3)]
                notch = [tuple(c[i] + (p[i] - c[i]) * 0.36 for i in range(3)) for p in poly]
                extra = ("notch", notch)
            faces.append((dz + (0.001 if kind in ("portal", "void") else 0), poly, fill, edges, extra, mat))
    faces.sort(key=lambda q: q[0])
    pts = [proj(p) for q in faces for p in q[1]]
    minx, maxx = min(p[0] for p in pts), max(p[0] for p in pts)
    miny, maxy = min(p[1] for p in pts), max(p[1] for p in pts)
    pad = 6.0
    sc = (width - 2 * pad) / (maxx - minx)
    h = (maxy - miny) * sc + 2 * pad
    lo_x, hi_x, lo_y, hi_y = minx - pad / sc, maxx + pad / sc, miny - pad / sc, maxy + pad / sc
    def xy(p):
        u, v = proj(p)
        return (u - minx) * sc + pad, (v - miny) * sc + pad

    def path(poly):
        return "M" + " L".join(f"{a:.1f},{b:.1f}" for a, b in (xy(p) for p in poly)) + "Z"
    body = []
    # the open gate's rays, behind everything
    ox, oy = xy((0.5, Y + 3.5, -36.5))
    rnd = random.Random(7)
    for i in range(46):
        a = math.pi * (0.98 + 1.04 * i / 45)
        r0 = sc * rnd.uniform(3.3, 3.9)
        r1 = r0 + sc * rnd.uniform(2.0, 5.5) * (0.6 if abs(math.sin(a)) < 0.25 else 1.0)
        dash = "" if i % 3 else ' stroke-dasharray="5 3"'
        body.append(f'<line x1="{ox + r0 * math.cos(a):.1f}" y1="{oy + r0 * math.sin(a) * 0.8:.1f}" x2="{ox + r1 * math.cos(a):.1f}"'
                    f' y2="{oy + r1 * math.sin(a) * 0.8:.1f}" stroke="{ink}" stroke-width="1.1"{dash}/>')
    for _, poly, fill, edges, extra, mat in faces:
        d = path(poly)
        for k, fl in enumerate(fill.split("|")):
            stroke = f' stroke="{fl}" stroke-width="0.7"' if k == 0 else ""
            body.append(f'<path d="{d}" fill="{fl}"{stroke}/>')
        for pa, pb in edges:
            (a1, b1), (a2, b2) = xy(pa), xy(pb)
            body.append(f'<line x1="{a1:.1f}" y1="{b1:.1f}" x2="{a2:.1f}" y2="{b2:.1f}" stroke="{ink}" stroke-width="{1.5 if mat in GATE_MATS else 1.1}" stroke-linecap="round"/>')
        if extra:
            body.append(f'<path d="{path(extra[1])}" fill="#fff" stroke="{ink}" stroke-width="0.8"/>')
    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{width:.0f}" height="{h:.0f}" viewBox="0 0 {width:.0f} {h:.0f}">'
           f'<defs>{_hatch_defs(ink)}<clipPath id="eng"><rect width="{width:.0f}" height="{h:.0f}"/></clipPath></defs>'
           f'<g clip-path="url(#eng)">{"".join(body)}</g></svg>')
    out = out or REPO / "build/posters/renders_tunic/bg_sanctuary_engraved.svg"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(svg, encoding="utf-8")
    return out


def render(only: set[str] | None = None) -> dict:
    out_raw, out_tunic = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
    out_raw.mkdir(parents=True, exist_ok=True)
    out_tunic.mkdir(parents=True, exist_ok=True)
    jobs = []
    for sc, cam, scale, size in scenes():
        if only and sc.name not in only:
            continue
        jobs.append(({"name": sc.name, "modelSpec": sc.spec(scale), "pose": {}, "glow": 1.0, **cam}, size))
    done = {}
    for size in sorted({s for _, s in jobs}):
        done |= render_golem_batch([j for j, s in jobs if s == size], out_raw, out_tunic, size=size)
    return done


if __name__ == "__main__":
    random.seed(0)
    names = set(sys.argv[1:])
    if not names or "bg_sanctuary_engraved" in names:
        print("bg_sanctuary_engraved", engraved_sanctuary())
        names.discard("bg_sanctuary_engraved")
        if not names and len(sys.argv) > 1:
            sys.exit(0)
    for k, p in render(names or None).items():
        print(k, p)
