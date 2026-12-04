#!/usr/bin/env python3
"""Generates 16x and 32x textures for Rope (braided hemp) and Swinging Vine (built from actual vanilla vine.png)."""

import io
import zipfile
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES16 = ROOT / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
RES32 = ROOT / "mods/bubbas_world_tweaks/src/main/resources/resourcepacks/bubbas_world_tweaks_32x/assets/bubbas_world_tweaks/textures"

ROPE_PAL = [
    (98, 70, 38, 255),    # deep twist seam
    (142, 106, 60, 255),  # mid hemp
    (178, 140, 86, 255),  # warm hemp
    (208, 172, 114, 255), # bright strand highlight
]

STEM_PAL = [
    (28, 66, 22, 255),    # dark barky vine groove
    (44, 96, 30, 255),    # mid vine stalk
    (62, 126, 38, 255),   # fresh green stalk
    (84, 148, 48, 255),   # sunlit stalk ridge
]


def load_vanilla_vine() -> Image.Image:
    for jar in (ROOT / ".gradle/loom-cache").rglob("minecraft-clientOnly-*.jar"):
        with zipfile.ZipFile(jar) as zf:
            for name in zf.namelist():
                if name.endswith("textures/block/vine.png"):
                    return Image.open(io.BytesIO(zf.read(name))).convert("RGBA")
    raise FileNotFoundError("Could not find vanilla textures/block/vine.png in loom cache")


def tint_vanilla_vine(vine_gray: Image.Image) -> Image.Image:
    """Applies rich jungle foliage shading to actual vanilla vine.png, preserving every cutout pixel."""
    out = vine_gray.copy()
    px = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            # Slight organic warm/cool leaf variation across clusters
            warm = ((x * 5 + y * 3) % 7) * 0.015
            nr = min(255, int(r * (0.32 + warm)))
            ng = min(255, int(g * (0.74 + warm * 0.6)))
            nb = min(255, int(b * (0.20 + warm * 0.2)))
            px[x, y] = (nr, ng, nb, a)
    return out


def make_vine_stem(size: int) -> Image.Image:
    """Twisted woody-green organic vine stalk texture for 3D stem cores and catenary tubes."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    s = size // 16
    for y in range(size):
        for x in range(size):
            gx, gy = x // s, y // s
            twist = (gx + (gy // 2)) % 4
            if (gx * 3 + gy * 7) % 11 == 0:
                twist = 3
            px[x, y] = STEM_PAL[twist]
    return img


def extract_single_vine_strand(vanilla_tinted: Image.Image) -> Image.Image:
    """Extracts ONE single vine strand (one half of vanilla vine.png) centered on a transparent 16x16 canvas."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    src = vanilla_tinted.load()
    dst = img.load()
    # Left half of vanilla vine.png (columns 1..8) holds one clean organic vine strand; center it at 4..11
    for y in range(16):
        for sx in range(1, 9):
            r, g, b, a = src[sx, y]
            if a > 0:
                dst[sx + 3, y] = (r, g, b, a)
    return img


def make_hanging_vine_end(single_strand: Image.Image) -> Image.Image:
    """Tapers the lower portion of the single vine strand into a delicate dangling tendril tip."""
    img = single_strand.copy()
    px = img.load()
    for y in range(10, 16):
        for x in range(16):
            dist = abs(x - 7.5)
            max_w = max(0.7, 3.6 - (y - 9) * 0.55)
            if dist > max_w:
                px[x, y] = (0, 0, 0, 0)
    for (tx, ty, c) in [
        (7, 13, (64, 142, 42, 255)),
        (8, 14, (50, 118, 34, 255)),
        (8, 15, (78, 162, 50, 255)),
    ]:
        px[tx, ty] = c
    return img


def make_vine_drape(vanilla_tinted: Image.Image) -> Image.Image:
    """Top-anchored hanging vine leaf curtain derived from vanilla vine.png for draping under catenary spans."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    src = vanilla_tinted.load()
    dst = img.load()
    # Scalloped bottom edge so the curtain hangs in natural uneven vine tassels
    col_depth = [6, 9, 12, 14, 11, 8, 13, 15, 13, 9, 11, 14, 12, 8, 10, 7]
    for x in range(16):
        max_y = col_depth[x]
        for y in range(max_y):
            r, g, b, a = src[x, y]
            if a > 0:
                dst[x, y] = (r, g, b, a)
        # Ensure top attachment row stays connected to the vine stalk
        if dst[x, 0][3] == 0 and x % 2 == 0:
            dst[x, 0] = STEM_PAL[1]
    return img


def make_hanging_rope(size: int) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    scale = size // 16
    for y in range(size):
        for x in range(size):
            gx, gy = x // scale, y // scale
            twist = (gx + gy) % 4
            px[x, y] = ROPE_PAL[twist]
    return img


def make_rope_item(size: int) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    cx = (size - 1) / 2.0
    cy = (size - 1) / 2.0
    r_outer = size * 0.40
    r_inner = size * 0.19
    for y in range(size):
        for x in range(size):
            dx = (x - cx) / 1.05
            dy = (y - cy) / 0.88
            r = (dx * dx + dy * dy) ** 0.5
            if r_inner <= r <= r_outer:
                ring = int((r - r_inner) / (r_outer - r_inner) * 3.0)
                twist = (x + y + ring) % 4
                c = ROPE_PAL[min(3, max(0, twist))]
                if r > r_outer - (size / 16.0) * 0.85 or r < r_inner + (size / 16.0) * 0.6:
                    c = ROPE_PAL[0]
                px[x, y] = c
    s = size // 16
    for i in range(5 * s):
        tx = int(cx + r_outer * 0.55) + (i // 2)
        ty = int(cy + r_outer * 0.55) + i
        if 0 <= tx < size and 0 <= ty < size:
            px[tx, ty] = ROPE_PAL[1 if (i // s) % 2 == 0 else 2]
            if tx + 1 < size:
                px[tx + 1, ty] = ROPE_PAL[0]
    return img


def make_vine_item(vanilla_tinted: Image.Image) -> Image.Image:
    img = vanilla_tinted.copy()
    px = img.load()
    curve = [(7, 1), (8, 2), (8, 3), (9, 4), (9, 5), (8, 6), (7, 7), (6, 8), (6, 9), (7, 10), (8, 11), (8, 12), (7, 13), (7, 14)]
    for x, y in curve:
        px[x, y] = STEM_PAL[1]
        if x + 1 < 16:
            px[x + 1, y] = STEM_PAL[3]
    return img


def save(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main() -> None:
    vanilla_vine = tint_vanilla_vine(load_vanilla_vine())
    single_vine = extract_single_vine_strand(vanilla_vine)
    vine_end16 = make_hanging_vine_end(single_vine)
    vine_drape16 = make_vine_drape(vanilla_vine)
    vine_item16 = make_vine_item(vanilla_vine)

    save(RES16 / "block/hanging_rope.png", make_hanging_rope(16))
    save(RES32 / "block/hanging_rope.png", make_hanging_rope(32))
    save(RES16 / "item/rope.png", make_rope_item(16))
    save(RES32 / "item/rope.png", make_rope_item(32))

    save(RES16 / "block/hanging_vine_stem.png", make_vine_stem(16))
    save(RES32 / "block/hanging_vine_stem.png", make_vine_stem(32))
    save(RES16 / "block/hanging_vine.png", single_vine)
    save(RES32 / "block/hanging_vine.png", single_vine.resize((32, 32), Image.Resampling.NEAREST))
    save(RES16 / "block/hanging_vine_end.png", vine_end16)
    save(RES32 / "block/hanging_vine_end.png", vine_end16.resize((32, 32), Image.Resampling.NEAREST))
    save(RES16 / "block/hanging_vine_drape.png", vine_drape16)
    save(RES32 / "block/hanging_vine_drape.png", vine_drape16.resize((32, 32), Image.Resampling.NEAREST))
    save(RES16 / "item/swinging_vine.png", vine_item16)
    save(RES32 / "item/swinging_vine.png", vine_item16.resize((32, 32), Image.Resampling.NEAREST))
    print("Generated detailed Rope & vanilla-vine Swinging Vine 16x & 32x textures.")


if __name__ == "__main__":
    main()
