#!/usr/bin/env python3
# dte:A3
"""Ancient Fabricator field-guide renders (specs/posters.md "Field guides"; specs/mob-factory/): the real build, block
for block, as FactoryDesign.design(seed, mob) makes it (dumped by running the mod's own class), drawn from the jar's
blockstates and block models, lit by a block-light flood from its own light sources (vanilla's emission levels, one
level lost a block) so it is dark like an ancient city; the limp mob on the pad (head hanging 60 degrees, zombie arms
forward as AbstractZombieModel holds them), the Warden in its office window (26.4 WardenModel, its bioluminescent
layer glowing). Vanilla's ancient-city sculk patches, grown at placement, are stood in for by a hash-spread patch
round each of the design's seed spots (pad and lamps cleared, as placement clears them).

  python3 tools/posters/model3d/poses_fabricators.py [name ...]   # -> build/posters/renders_tunic/fab_*.png
"""
from __future__ import annotations

import functools
import glob
import json
import math
import os
import subprocess
import sys
from collections import deque
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))

import vanilla_jar  # noqa: E402
import block_model as bm  # noqa: E402
import poses_undead as pu  # noqa: E402
from poses_graveyards import _resolved, _tex, _image  # noqa: E402
from render_golems import render_golem_batch  # noqa: E402

RAW = REPO / "build/posters/blocks_raw"
SEED, MOB = 1000, "zombie"   # the zombie Fabricator the mod's own tests and light report use

# ---------- the design, from the mod's own class ----------

JAVA = r"""
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.io.PrintWriter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import io.github.bubba8587.bubbas_reworked_mobs.factory.FactoryDesign;

public class FabricatorDump {
  static String p(BlockPos b) { return b == null ? "null" : b.getX() + "," + b.getY() + "," + b.getZ(); }
  public static void main(String[] a) throws Exception {
    net.minecraft.SharedConstants.tryDetectVersion();
    net.minecraft.server.Bootstrap.bootStrap();
    FactoryDesign d = FactoryDesign.design(Long.parseLong(a[0]), FactoryDesign.Mob.byId(a[1]), null);
    try (PrintWriter w = new PrintWriter(a[2])) {
      for (String name : new String[]{"blocks", "attached"}) {
        Field f = FactoryDesign.class.getDeclaredField(name); f.setAccessible(true);
        @SuppressWarnings("unchecked") Map<BlockPos, BlockState> m = (Map<BlockPos, BlockState>) f.get(d);
        for (var e : m.entrySet()) { w.println(p(e.getKey()) + " " + BlockStateParser.serialize(e.getValue())); }
      }
      Field s = FactoryDesign.class.getDeclaredField("sculkSeeds"); s.setAccessible(true);
      @SuppressWarnings("unchecked") List<BlockPos> seeds = (List<BlockPos>) s.get(d);
      StringBuilder sb = new StringBuilder();
      for (BlockPos b : seeds) sb.append(p(b)).append(";");
      w.println("#seeds " + sb);
      w.println("#pad " + p(d.pad())); w.println("#tip " + p(d.dripperTip())); w.println("#spawner " + p(d.spawner()));
      w.println("#floor_beacon " + p(d.floorBeacon())); w.println("#ceiling_beacon " + p(d.ceilingBeacon()));
      w.println("#jukebox " + p(d.jukebox())); w.println("#warden " + p(d.wardenSpot())); w.println("#tell " + p(d.rejectTell()));
      w.println("#throat " + p(d.throat())); w.println("#intake " + p(d.intakeFloor())); w.println("#hut " + p(d.hut()));
      sb = new StringBuilder(); for (BlockPos b : d.timerLamps()) sb.append(p(b)).append(";"); w.println("#lamps " + sb);
      sb = new StringBuilder(); for (BlockPos b : d.buriedChests()) sb.append(p(b)).append(";"); w.println("#buried " + sb);
      sb = new StringBuilder(); for (BlockPos b : d.rejectChests()) sb.append(p(b)).append(";"); w.println("#rejects " + sb);
    }
  }
}
"""


def _classpath() -> str:
    """The mod's compiled classes, the deobfuscated 26.4 jar and its libraries from the Gradle cache."""
    home = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
    mc = sorted(glob.glob(str(home / "caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/26.4/*-26.4.jar")))
    mod = REPO / "mods/bubbas_reworked_mobs/build/classes/java/main"
    if not mc or not mod.exists():
        raise SystemExit("poses_fabricators: build Reworked Mobs first (./gradlew :bubbas_reworked_mobs:compileJava)")
    libs = [j for j in glob.glob(str(home / "caches/modules-2/files-2.1/**/*.jar"), recursive=True)
            if "sources" not in j and any(k in j for k in ("mojang", "guava", "gson", "fastutil", "jspecify", "log4j", "slf4j",
                                                         "commons", "joml", "netty", "jopt", "jtracy", "icu4j", "oshi", "jna", "lz4"))]
    return os.pathsep.join([mc[0], str(mod), *libs])


def dump(seed: int = SEED, mob: str = MOB) -> Path:
    out = RAW / f"fabricator_{mob}_{seed}.txt"
    if out.exists():
        return out
    RAW.mkdir(parents=True, exist_ok=True)
    work = RAW / "fabricator_dump"
    work.mkdir(exist_ok=True)
    (work / "FabricatorDump.java").write_text(JAVA, encoding="utf-8")
    java = Path("/opt/jdk25" if Path("/opt/jdk25").exists() else os.environ.get("JAVA_HOME", "")) / "bin"  # Java 25 (CLAUDE.md)
    cp = _classpath()
    subprocess.run([str(java / "javac"), "-cp", cp, "-d", str(work), str(work / "FabricatorDump.java")], check=True, capture_output=True)
    subprocess.run([str(java / "java"), "-cp", f"{work}{os.pathsep}{cp}", "FabricatorDump", str(seed), mob, str(out)],
                   check=True, capture_output=True)
    return out


def _pos(s: str):
    return tuple(int(v) for v in s.split(","))


def design(seed: int = SEED, mob: str = MOB):
    """(cells: pos -> (block name, props), meta: name -> pos or list of pos)."""
    cells, meta = {}, {}
    for line in dump(seed, mob).read_text(encoding="utf-8").splitlines():
        if line.startswith("#"):
            k, _, v = line[1:].partition(" ")
            meta[k] = [_pos(p) for p in v.split(";") if p] if ";" in v or k in ("seeds", "lamps", "buried", "rejects") else (
                None if v == "null" else _pos(v))
            continue
        pos, state = line.split(" ", 1)
        name, _, rest = state.partition("[")
        props = dict(kv.split("=") for kv in rest.rstrip("]").split(",")) if rest else {}
        name = name.split(":", 1)[1]
        p = _pos(pos)
        if name == "air":
            cells.pop(p, None)
        else:
            cells[p] = (name, props)
    return cells, meta


# ---------- grown sculk, standing in for vanilla's sculk_patch_ancient_city ----------

def _h(x, y, z, salt=0) -> float:
    n = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    n = (n ^ (n >> 13)) * 1274126177
    return ((n ^ (n >> 16)) & 0xFFFFFF) / float(0x1000000)


SCULKABLE = {"deepslate", "cobbled_deepslate", "tuff", "deepslate_tiles", "cracked_deepslate_tiles", "deepslate_bricks",
             "cracked_deepslate_bricks", "polished_deepslate", "chiseled_deepslate", "soul_soil", "basalt"}


def grow_sculk(cells: dict, meta: dict) -> None:
    keep = set(meta.get("lamps", [])) | {(meta["pad"][0] + dx, meta["pad"][1] - 1, meta["pad"][2] + dz)
                                          for dx in range(-1, 2) for dz in range(-1, 2)}
    for i, (sx, sy, sz) in enumerate(meta.get("seeds", [])):
        r = 4.5 + 1.5 * _h(sx, sy, sz, 3)
        for dx in range(-7, 8):
            for dz in range(-7, 8):
                for dy in range(-3, 3):
                    x, y, z = sx + dx, sy - 1 + dy, sz + dz
                    c = cells.get((x, y, z))
                    if not c or c[0] not in SCULKABLE or (x, y, z) in keep or (x, y + 1, z) in cells:
                        continue
                    d = math.sqrt(dx * dx + dz * dz + 2 * dy * dy) + 1.6 * _h(x, y, z, i)
                    if d < r:
                        cells[(x, y, z)] = ("sculk", {})
                    elif d < r + 1.4 and _h(x, y, z, 7) < 0.6:
                        cells[(x, y + 1, z)] = ("sculk_vein", {"down": "true"})


# ---------- blockstates and models ----------

@functools.lru_cache(maxsize=None)
def _blockstate(name: str) -> dict:
    return json.loads(vanilla_jar.read_bytes(f"assets/minecraft/blockstates/{name}.json"))


def _matches(when: dict, props: dict) -> bool:
    if "OR" in when:
        return any(_matches(w, props) for w in when["OR"])
    if "AND" in when:
        return all(_matches(w, props) for w in when["AND"])
    return all(props.get(k, "") in str(v).split("|") for k, v in when.items())


def models_for(name: str, props: dict, pos) -> list[tuple[str, int, int]]:
    """(model, x, y) for a block state: the variant whose keys match (a weighted list picks by position), or every
    multipart part whose condition holds."""
    bs = _blockstate(name)
    pick = lambda v: v[int(_h(*pos, 11) * len(v))] if isinstance(v, list) else v  # noqa: E731
    if "variants" in bs:
        chosen = None
        for key, v in bs["variants"].items():
            pairs = [kv.split("=") for kv in key.split(",") if kv]
            if all(props.get(k, None) in (None, val) for k, val in pairs) and all(k in props for k, _ in pairs):
                chosen = v
                break
        if chosen is None:
            chosen = next(iter(bs["variants"].values()))
        v = pick(chosen)
        return [(v["model"], v.get("x", 0), v.get("y", 0))]
    out = []
    for part in bs["multipart"]:
        if "when" not in part or _matches(part["when"], props):
            v = pick(part["apply"])
            out.append((v["model"], v.get("x", 0), v.get("y", 0)))
    return out


def _rot_x(p, k):
    x, y, z = p
    for _ in range(k % 4):
        y, z = 16 - z, y
    return (x, y, z)


def _rot_y(p, k):
    x, y, z = p
    for _ in range(k % 4):
        x, z = 16 - z, x
    return (x, y, z)


DIRS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def _rot_dir(d, rx, ry):
    p = _rot_y(_rot_x((8 + d[0], 8 + d[1], 8 + d[2]), rx), ry)
    return (round(p[0] - 8), round(p[1] - 8), round(p[2] - 8))


@functools.lru_cache(maxsize=None)
def _full(model: str) -> bool:
    elements, _ = _resolved(model)
    return len(elements) == 1 and elements[0]["from"] == [0, 0, 0] and elements[0]["to"] == [16, 16, 16]


SEE_THROUGH = ("glass", "beacon", "spawner", "leaves")
# block light each block gives (vanilla's luminance)
EMIT = {"shroomlight": 15, "beacon": 15, "crying_obsidian": 10, "soul_lantern": 10, "soul_fire": 10, "sculk_catalyst": 6,
        "magma_block": 3, "sculk_sensor": 1, "calibrated_sculk_sensor": 1}


def emission(name: str, props: dict) -> int:
    if name == "redstone_lamp":
        return 15 if props.get("lit") == "true" else 0
    if name.endswith("candle"):
        return 3 * int(props.get("candles", "1")) if props.get("lit") == "true" else 0
    return EMIT.get(name, 0)


# ---------- the scene ----------

class FScene(pu.Scene):
    """Blocks with baked block light on a 2D-packed atlas (base and glow), plus posed mobs from poses_undead."""

    W = 2048

    def __init__(self, name: str, cells: dict, floor: float = 0.1, cut=None, section: float = 0.55):
        super().__init__(name)
        self.cells = cells
        self.floor, self.cut, self.section = floor, cut, section
        self.cx = self.cy = self.row = 0
        self.glows: list[tuple[Image.Image, int, int]] = []
        self.tiles: dict = {}
        self.light: dict = {}

    # 2D shelf packing (the undead Scene stacks vertically)
    def _atlas(self, im: Image.Image, glow: Image.Image | None = None) -> tuple[int, int]:
        if self.cx + im.width > self.W:
            self.cx, self.cy, self.row = 0, self.cy + self.row, 0
        x, y = self.cx, self.cy
        self.images.append((im, (x, y)))
        if glow is not None:
            self.glows.append((glow, x, y))
        self.cx += im.width
        self.row = max(self.row, im.height)
        return x, y

    def spec(self) -> dict:
        h = self.cy + self.row
        atlas = Image.new("RGBA", (self.W, max(1, h)), (0, 0, 0, 0))
        glow = Image.new("RGBA", atlas.size, (0, 0, 0, 0))
        for im, (x, y) in self.images:
            atlas.paste(im, (x, y))
        for im, x, y in self.glows:
            glow.paste(im, (x, y))
        return {"name": self.name, "texture_size": list(atlas.size), "parts": self.parts,
                "texture": pu._uri(atlas), "glow_texture": pu._uri(glow)}

    # ---- light ----
    def _opaque(self, p) -> bool:
        c = self.cells.get(p)
        if not c or any(s in c[0] for s in SEE_THROUGH):
            return False
        ms = models_for(c[0], c[1], p)
        return len(ms) == 1 and _full(ms[0][0])

    def flood(self) -> None:
        q = deque()
        for p, (name, props) in self.cells.items():
            e = emission(name, props)
            if e:
                self.light[p] = e
                q.append(p)
        while q:
            p = q.popleft()
            l = self.light[p] - 1
            if l <= 0:
                continue
            for d in DIRS.values():
                n = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
                if self.light.get(n, 0) >= l or self._opaque(n):
                    continue
                if abs(n[0]) > 60 or n[1] < -30 or n[1] > 60 or abs(n[2]) > 70:
                    continue
                self.light[n] = l
                q.append(n)

    def bright(self, level: int) -> float:
        """Vanilla's lightmap curve at half gamma, over a floor so the dark still reads in print."""
        f = level / 15
        b = f / (4 - 3 * f)
        b = 0.5 * b + 0.5 * (1 - (1 - b) ** 4)
        return self.floor + (1 - self.floor) * b

    def _tile(self, ref: str, k: float, emissive: bool):
        key = (ref, round(k, 2), emissive)
        if key not in self.tiles:
            im = _image(ref)
            if emissive:
                self.tiles[key] = self._atlas(im, im)
            else:
                r, g, b, a = im.split()
                r, g, b = (ch.point(lambda v: int(v * k)) for ch in (r, g, b))
                self.tiles[key] = self._atlas(Image.merge("RGBA", (r, g, b, a)))
        return self.tiles[key]

    def _visible(self, p) -> bool:
        return self.cut is None or not self.cut(*p)

    def build(self) -> None:
        self.flood()
        quads = []
        for p, (name, props) in self.cells.items():
            if not self._visible(p) or name in ("chest", "zombie_head", "skeleton_skull", "beacon_beam"):
                continue
            emissive = emission(name, props) >= 6
            for model, rx, ry in models_for(name, props, p):
                quads += self._emit(p, model, rx // 90, ry // 90, emissive)
        self.parts["root"]["boxes"].append({"quads": quads})
        for p, (name, props) in self.cells.items():
            if not self._visible(p):
                continue
            if name == "chest":
                self.chest(p, props.get("facing", "north"))
            elif name in ("zombie_head", "skeleton_skull"):
                self.skull(p, name, int(props.get("rotation", "0")))

    def _face_light(self, p, d, on_edge: bool) -> float:
        n = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
        if self.cut is not None and on_edge and self.cut(*n) and self._opaque(p):
            return self.section
        lv = self.light.get(n, 0) if on_edge else max(self.light.get(p, 0), self.light.get(n, 0))
        return self.bright(lv)

    def _emit(self, p, model: str, rx: int, ry: int, emissive: bool) -> list:
        elements, textures = _resolved(model)
        out = []
        for el in elements:
            a, b = el["from"], el["to"]
            for face, info in el.get("faces", {}).items():
                d = _rot_dir(DIRS[face], rx, ry)
                cull = info.get("cullface")
                if cull:
                    cd = _rot_dir(DIRS[cull], rx, ry)
                    nb = (p[0] + cd[0], p[1] + cd[1], p[2] + cd[2])
                    if self._opaque(nb) and self._visible(nb):
                        continue
                ref = _tex(info["texture"], textures)
                if "#" in ref:
                    continue
                on_edge = bool(cull) or (face == "up" and b[1] == 16) or (face == "down" and a[1] == 0)
                k = 1.0 if emissive else self._face_light(p, d, on_edge)
                ox, oy = self._tile(ref, k, emissive)
                u0, v0, u1, v1 = info.get("uv", bm._default_uv(face, a, b))
                corners, _ = bm._FACES[face]
                pts = []
                for c in corners(a, b):
                    q = _rot_y(_rot_x(bm._rotate(c, el.get("rotation")), rx), ry)
                    pts.append([-(q[0] - 8.0), -q[1], q[2] - 8.0])
                rot = (info.get("rotation", 0) // 90) % 4
                pts = pts[rot:] + pts[:rot]
                bx, by, bz = p
                pts = [[-16 * bx + v[0], 24 - 16 * by + v[1], 16 * bz + v[2]] for v in pts]
                cg = [sum(c[i] for c in corners(a, b)) / 4.0 for i in range(3)]
                cg = _rot_y(_rot_x(cg, rx), ry)
                out.append({"p": [pts[1], pts[0], pts[3], pts[2]], "n": [-d[0], -d[1], d[2]],
                            "uv": [ox + u1, oy + v0, ox + u0, oy + v1],
                            "c": [p[0] + cg[0] / 16.0 - 0.5, p[1] + cg[1] / 16.0, p[2] + cg[2] / 16.0 - 0.5], "d": list(d)})
        return out

    # ---- block entities and mobs ----
    def _sheet(self, path: str, k: float, glow_path: str | None = None):
        im = vanilla_jar.open_image(path).convert("RGBA")
        r, g, b, a = im.split()
        r, g, b = (ch.point(lambda v: int(v * k)) for ch in (r, g, b))
        dim = Image.merge("RGBA", (r, g, b, a))
        glow = vanilla_jar.open_image(glow_path).convert("RGBA") if glow_path else None
        return self._atlas(dim, glow)

    def _part(self, name, parent, offset, rotation, boxes):
        self.parts[name] = {"name": name, "parent": parent, "offset": offset, "rotation": rotation, "boxes": boxes}

    def chest(self, p, facing: str) -> None:
        from render_blocks import _chest_model_spec
        spec = _chest_model_spec("chest", "textures/entity/chest/normal.png")
        k = self.bright(self.light.get(p, 0))
        im = pu._decode(spec["texture"])
        r, g, b, a = im.split()
        ox, oy = self._atlas(Image.merge("RGBA", (*(ch.point(lambda v: int(v * k)) for ch in (r, g, b)), a)))
        self.n += 1
        boxes = [{**bx, "uv": [bx["uv"][0] + ox, bx["uv"][1] + oy], "uv_size": bx.get("uv_size", bx["size"])}
                 for bx in spec["parts"]["root"]["boxes"]]
        yaw = {"north": 0.0, "south": math.pi, "east": math.pi / 2, "west": -math.pi / 2}[facing]
        self._part(f"ch{self.n}", "root", [-16.0 * p[0], 24.0 - 16.0 * p[1], 16.0 * p[2]], [0.0, yaw, 0.0], boxes)

    def skull(self, p, name: str, rotation: int) -> None:
        tex = "textures/entity/zombie/zombie.png" if name == "zombie_head" else "textures/entity/skeleton/skeleton.png"
        ox, oy = self._sheet(tex, self.bright(self.light.get(p, 0)))
        self.n += 1
        self._part(f"sk{self.n}", "root", [-16.0 * p[0], 24.0 - 16.0 * p[1], 16.0 * p[2]], [0.0, -rotation * math.pi / 8, 0.0],
                   [{"uv": [ox, oy], "origin": [-4.0, -8.0, -4.0], "size": [8.0, 8.0, 8.0], "uv_size": [8.0, 8.0, 8.0]}])

    def warden(self, p, yaw: float) -> None:
        """26.4 WardenModel.createBodyLayer, standing, its bioluminescent layer as glow."""
        ox, oy = self._sheet("textures/entity/warden/warden.png", self.bright(self.light.get(p, 0)),
                             "textures/entity/warden/warden_bioluminescent_layer.png")
        self.n += 1
        k = f"w{self.n}"

        def box(uv, o, s):
            return {"uv": [uv[0] + ox, uv[1] + oy], "origin": list(o), "size": list(s), "uv_size": list(s)}
        self._part(f"{k}_cell", "root", [-16.0 * p[0], -16.0 * p[1], 16.0 * p[2]], [0.0, yaw, 0.0], [])
        self._part(f"{k}_bone", f"{k}_cell", [0.0, 24.0, 0.0], [0.0, 0.0, 0.0], [])
        self._part(f"{k}_body", f"{k}_bone", [0.0, -21.0, 0.0], [0.0, 0.0, 0.0], [box((0, 0), (-9, -13, -4), (18, 21, 11))])
        self._part(f"{k}_rrib", f"{k}_body", [-7.0, -2.0, -4.0], [0.0, 0.0, 0.0], [box((90, 11), (-2, -11, -0.1), (9, 21, 0))])
        self._part(f"{k}_lrib", f"{k}_body", [7.0, -2.0, -4.0], [0.0, 0.0, 0.0], [box((90, 11), (-7, -11, -0.1), (9, 21, 0))])
        self._part(f"{k}_head", f"{k}_body", [0.0, -13.0, 0.0], [0.0, 0.0, 0.0], [box((0, 32), (-8, -16, -5), (16, 16, 10))])
        self._part(f"{k}_rt", f"{k}_head", [-8.0, -12.0, 0.0], [0.0, 0.0, 0.0], [box((52, 32), (-16, -13, 0), (16, 16, 0))])
        self._part(f"{k}_lt", f"{k}_head", [8.0, -12.0, 0.0], [0.0, 0.0, 0.0], [box((58, 0), (0, -13, 0), (16, 16, 0))])
        self._part(f"{k}_ra", f"{k}_body", [-13.0, -13.0, 1.0], [0.0, 0.0, 0.0], [box((44, 50), (-4, 0, -4), (8, 28, 8))])
        self._part(f"{k}_la", f"{k}_body", [13.0, -13.0, 1.0], [0.0, 0.0, 0.0], [box((0, 58), (-4, 0, -4), (8, 28, 8))])
        self._part(f"{k}_rl", f"{k}_bone", [-5.9, -13.0, 0.0], [0.0, 0.0, 0.0], [box((76, 48), (-3.1, 0, -3), (6, 13, 6))])
        self._part(f"{k}_ll", f"{k}_bone", [5.9, -13.0, 0.0], [0.0, 0.0, 0.0], [box((76, 76), (-2.9, 0, -3), (6, 13, 6))])

    def beam(self, x: int, z: int, y0: int, y1: int) -> None:
        """The paired beacons' beam between them (BeaconRenderer's inner beam, white, unlit)."""
        beam = vanilla_jar.open_image("textures/entity/beacon/beacon_beam.png").convert("RGBA").crop((0, 0, 16, 16))
        beam.putalpha(255)
        ox, oy = self._atlas(beam, beam)
        quads = []
        w = 3.0
        cx, cz = -16 * x, 16 * z
        top, bot = 24 - 16 * y1, 24 - 16 * y0
        for (ax, az), (bx_, bz) in (((-w, -w), (w, -w)), ((w, -w), (w, w)), ((w, w), (-w, w)), ((-w, w), (-w, -w))):
            pts = [[cx + ax, top, cz + az], [cx + bx_, top, cz + bz], [cx + bx_, bot, cz + bz], [cx + ax, bot, cz + az]]
            quads.append({"p": pts, "n": [0, 0, 1], "uv": [ox + 0.5, oy + 0.5, ox + 15.5, oy + 15.5]})
        self.parts["root"]["boxes"].append({"quads": quads})


# the deactivated mob: head hanging (pitch 60), arms as AbstractZombieModel holds them when not aggressive (-pi/2.25)
pu.POSES["limp"] = dict(head=(math.radians(60), 0.0, 0.0), body=0.0, right_arm=(-math.pi / 2.25, -0.1, 0.0),
                        left_arm=(-math.pi / 2.25, 0.1, 0.0), right_leg=(0.0, 0.0, 0.0), left_leg=(0.0, 0.0, 0.0))
pu.PLACE["limp"] = ([0.0, 0.0, 0.0], [0.0, 0.0, 0.0])


def _lit_count(cells: dict, meta: dict, lit: int) -> None:
    """The timer ring mid-count: the first `lit` lamps lit, in the order they light."""
    for i, p in enumerate(meta["lamps"]):
        cells[p] = ("redstone_lamp", {"lit": "true" if i < lit else "false"})


def splash() -> FScene:
    cells, meta = design()
    grow_sculk(cells, meta)
    _lit_count(cells, meta, 5)
    s = FScene("fab_splash", cells, floor=0.24)
    s.build()
    fb, cb = meta["floor_beacon"], meta["ceiling_beacon"]
    s.beam(fb[0], fb[2], fb[1] + 1, cb[1])
    pad = meta["pad"]
    s.mob("zombie", "limp", (pad[0], pad[1], pad[2]), yaw=math.pi / 2)
    w = meta["warden"]
    s.warden(w, -math.pi / 2)
    return s


def section() -> FScene:
    """The build cut open from the front: through the pad, the dripper and the hidden spawner; deeper under the deck
    to open the reject vault, and at the office's chests."""
    cells, meta = design()
    grow_sculk(cells, meta)
    sp = meta["spawner"]

    def cut(x, y, z) -> bool:
        if 1 <= x <= 8 and -8 <= y <= -1:
            return z > -3
        if x >= 13:
            return z > 2
        return z > sp[2]
    s = FScene("fab_section", cells, floor=0.5, cut=cut, section=0.78)
    s.build()
    fb, cb = meta["floor_beacon"], meta["ceiling_beacon"]
    s.beam(fb[0], fb[2], fb[1] + 1, cb[1])
    w = meta["warden"]
    s.warden(w, -math.pi / 2)
    return s


# cameras in game blocks: eye and target (perspective), or a view direction (ortho); width x height in pixels
CAMERAS = {
    "fab_splash": dict(eye=(-10.0, 3.6, 12.5), target=(4.0, 7.5, -4.0), fov=74, size=(1500, 1900), scale=0.25),
    "fab_section": dict(eye=(-3.5, 10.5, 12.0), target=(1.0, 8.0, 0.0), ortho=25.0, size=(1800, 1800), scale=0.25),
}
SCENES = {"fab_splash": splash, "fab_section": section}


def _world(pt, s: float):
    x, y, z = pt
    return [-16 * s * x, 24 - s * (24 - 16 * y), -16 * s * z]


def _layers(spec: dict, eye, look, ortho: bool, per: int = 15000) -> list[dict]:
    """Back faces dropped, then the quads split by depth into layers small enough for 16-bit indices, far first."""
    quads = spec["parts"]["root"]["boxes"][0]["quads"]
    keep = []
    for q in quads:
        c, d = q["c"], q["d"]
        to_eye = [-look[i] for i in range(3)] if ortho else [eye[i] - c[i] for i in range(3)]
        if d[0] * to_eye[0] + d[1] * to_eye[1] + d[2] * to_eye[2] <= 0:
            continue
        depth = sum((c[i] - eye[i]) * look[i] for i in range(3))
        keep.append((depth, q))
    keep.sort(key=lambda t: -t[0])
    others = {k: v for k, v in spec["parts"].items() if k != "root"}
    chunks = [keep[i:i + per] for i in range(0, len(keep), per)] or [[]]
    out = []
    for n, chunk in enumerate(chunks):
        root = {**spec["parts"]["root"], "boxes": [{"quads": [{k: v for k, v in q.items() if k in ("p", "n", "uv")} for _, q in chunk]}]}
        if n == len(chunks) - 1:
            root["boxes"] += spec["parts"]["root"]["boxes"][1:]
        parts = {"root": root, **(others if n == len(chunks) - 1 else {})}
        out.append({**spec, "parts": parts})
    return out


def _scaled(spec: dict, scale: float) -> dict:
    for p in spec["parts"].values():
        p["offset"] = [c * scale for c in p["offset"]]
        for b in p["boxes"]:
            if "quads" in b:
                for q in b["quads"]:
                    q["p"] = [[c * scale for c in pt] for pt in q["p"]]
            else:
                b["origin"] = [c * scale for c in b["origin"]]
                b["size"] = [c * scale for c in b["size"]]
    return spec


def _browser(jobs: list[dict]) -> dict:
    """The renderer's own viewer, uncropped (render_golem_batch crops each render to its bounding box)."""
    import base64
    import io
    import tempfile
    from browser import chrome
    src = (HERE / "viewer.html").read_text(encoding="utf-8")
    inject = ("<script>window.__JOBS__ = " + json.dumps(jobs) + ";(async () => { const r = {}; try {"
              " for (const j of window.__JOBS__) r[j.name] = await window.renderEntityModel(j);"
              " const pre = document.createElement('pre'); pre.id = 'out'; pre.textContent = JSON.stringify(r); document.body.appendChild(pre);"
              " } catch (e) { const pre = document.createElement('pre'); pre.id = 'out'; pre.textContent = 'ERR: ' + (e.stack || e);"
              " document.body.appendChild(pre); } })();</script>")
    with tempfile.TemporaryDirectory() as tmp:
        page = Path(tmp) / "fab.html"
        page.write_text(src.replace("</body>", inject + "</body>"), encoding="utf-8")
        res = subprocess.run([chrome(), "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--use-gl=angle",
                              "--use-angle=swiftshader", "--enable-webgl", "--ignore-gpu-blocklist", "--virtual-time-budget=60000",
                              "--dump-dom", f"file://{page}"], capture_output=True, text=True, check=True)
    dom = res.stdout
    i = dom.find('<pre id="out">')
    payload = dom[i + 14: dom.find("</pre>", i)]
    if i < 0 or payload.startswith("ERR"):
        raise RuntimeError(f"fabricator render failed: {payload[:400] or res.stderr[:400]}")
    return {k: Image.open(io.BytesIO(base64.b64decode(v.split(",", 1)[1]))).convert("RGBA") for k, v in json.loads(payload).items()}


def project(name: str, pt) -> tuple[float, float]:
    """Where a game point lands in a render (pixels of its uncropped image)."""
    cam = CAMERAS[name]
    s, (w, h) = cam["scale"], cam["size"]
    e, t, p = _world(cam["eye"], s), _world(cam["target"], s), _world(pt, s)
    f = [e[i] - t[i] for i in range(3)]
    ln = math.sqrt(sum(v * v for v in f))
    f = [v / ln for v in f]
    r = [f[2], 0.0, -f[0]]
    ln = math.sqrt(sum(v * v for v in r))
    r = [v / ln for v in r]
    u = [f[1] * r[2] - f[2] * r[1], f[2] * r[0] - f[0] * r[2], f[0] * r[1] - f[1] * r[0]]
    d = [p[i] - e[i] for i in range(3)]
    x, y, z = (sum(d[i] * v[i] for i in range(3)) for v in (r, u, f))
    if "ortho" in cam:
        half = cam["ortho"] * 16 * s
        nx, ny = x / (half * w / h), y / half
    else:
        k = 1 / math.tan(math.radians(cam["fov"]) / 2)
        nx, ny = k * x / (-z) / (w / h), k * y / (-z)
    return (nx + 1) / 2 * w, (1 - ny) / 2 * h


def render(only: set[str] | None = None) -> dict:
    from tunic_filter import apply_tunic_filter
    out_raw, out_tunic = REPO / "build/posters/renders_raw", REPO / "build/posters/renders_tunic"
    out_raw.mkdir(parents=True, exist_ok=True)
    done = {}
    for name, cam in CAMERAS.items():
        if only and name not in only:
            continue
        sc = SCENES[name]()
        spec = sc.spec()
        s = cam["scale"]
        eye_g, tgt_g = cam["eye"], cam["target"]
        look = [tgt_g[i] - eye_g[i] for i in range(3)]
        ln = math.sqrt(sum(v * v for v in look))
        look = [v / ln for v in look]
        layers = _layers(spec, eye_g, look, "ortho" in cam)
        e, t = _world(eye_g, s), _world(tgt_g, s)
        d = [e[i] - t[i] for i in range(3)]
        dist = math.sqrt(sum(v * v for v in d))
        view = dict(yawDeg=math.degrees(math.atan2(d[0], d[2])), pitchDeg=math.degrees(math.asin(d[1] / dist)), distance=dist,
                    target=t, width=cam["size"][0], height=cam["size"][1], shadowAlpha=0.0, glow=1.0, pose={})
        if "ortho" in cam:
            view.update(ortho=True, orthoScale=cam["ortho"] * 16 * s)
        else:
            view.update(fovDeg=cam["fov"])
        jobs = [{"name": f"{name}_{n}", "modelSpec": _scaled(layer, s), **view} for n, layer in enumerate(layers)]
        ims = _browser(jobs)
        im = Image.new("RGBA", tuple(cam["size"]), (0, 0, 0, 0))
        for n in range(len(jobs)):
            im.alpha_composite(ims[f"{name}_{n}"])
        raw = out_raw / f"{name}.png"
        im.save(raw)
        apply_tunic_filter(raw, out_tunic / f"{name}.png", outline_size=3, halftone_spacing=5, bloom=False)
        done[name] = out_tunic / f"{name}.png"
    return done


if __name__ == "__main__":
    for k, p in render(set(sys.argv[1:]) or None).items():
        print(k, p)
