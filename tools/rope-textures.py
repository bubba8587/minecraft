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
    (112, 82, 46, 255),   # dark twist
    (152, 116, 68, 255),  # mid hemp
    (186, 148, 92, 255),  # light hemp
    (210, 174, 118, 255), # highlight
]

# Lush jungle foliage tint applied to vanilla grayscale vine.png
JUNGLE_TINT = (0.38, 0.78, 0.24)


def load_vanilla_vine() -> Image.Image:
    for jar in (ROOT / ".gradle/loom-cache").rglob("minecraft-clientOnly-*.jar"):
        with zipfile.ZipFile(jar) as zf:
            for name in zf.namelist():
                if name.endswith("textures/block/vine.png"):
                    return Image.open(io.BytesIO(zf.read(name))).convert("RGBA")
    raise FileNotFoundError("Could not find vanilla textures/block/vine.png in loom cache")


def tint_vanilla_vine(vine_gray: Image.Image) -> Image.Image:
    out = vine_gray.copy()
    px = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            nr = min(255, int(r * JUNGLE_TINT[0]))
            ng = min(255, int(g * JUNGLE_TINT[1]))
            nb = min(255, int(b * JUNGLE_TINT[2]))
            px[x, y] = (nr, ng, nb, a)
    return out


def make_hanging_vine_shaft(vanilla_tinted: Image.Image) -> Image.Image:
    """Combines actual vanilla vine.png foliage with a twisted central vine stalk for crossed-plane rendering."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    src = vanilla_tinted.load()
    dst = img.load()
    # Keep the middle 10px of vanilla vine.png for lush side leaves & tendrils
    for y in range(16):
        for x in range(3, 13):
            r, g, b, a = src[x, y]
            if a > 0:
                dst[x, y] = (r, g, b, a)
    # Reinforce a continuous organic twisted woody-green stem through columns 7..8
    for y in range(16):
        cx = 7 + (1 if (y // 4) % 2 == 0 else 0)
        dst[cx, y] = (46, 108, 32, 255)
        if dst[cx - 1, y][3] == 0 and y % 3 == 0:
            dst[cx - 1, y] = (68, 146, 44, 255)
        if dst[cx + 1, y][3] == 0 and y % 3 == 1:
            dst[cx + 1, y] = (58, 130, 38, 255)
    return img


def make_hanging_vine_end(shaft: Image.Image) -> Image.Image:
    """Tapers the bottom 5px of the vine into organic dangling leaf tendrils."""
    img = shaft.copy()
    px = img.load()
    for y in range(11, 16):
        for x in range(16):
            dist = abs(x - 7.5)
            max_w = max(0.5, 4.5 - (y - 10) * 0.9)
            if dist > max_w:
                px[x, y] = (0, 0, 0, 0)
    # Bright leaf-bud tip at bottom center
    px[7, 13] = (86, 168, 54, 255)
    px[8, 14] = (74, 152, 46, 255)
    px[7, 15] = (54, 120, 36, 255)
    return img


def make_hanging_rope(size: int) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    scale = size // 16
    for y in range(size):
        for x in range(size):
            twist = ((x // scale) + (y // scale)) % 4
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
    """Item icon built directly from tinted vanilla vine.png with a thicker twisted swinging stalk."""
    img = vanilla_tinted.copy()
    px = img.load()
    # Add a clear S-curve vine cord across the vanilla vine cluster so it reads as a swinging vine
    curve = [(7, 1), (8, 2), (8, 3), (9, 4), (9, 5), (8, 6), (7, 7), (6, 8), (6, 9), (7, 10), (8, 11), (8, 12), (7, 13), (7, 14)]
    for x, y in curve:
        px[x, y] = (46, 108, 32, 255)
        if x + 1 < 16:
            px[x + 1, y] = (78, 158, 48, 255)
    return img


def save(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main() -> None:
    vanilla_vine = tint_vanilla_vine(load_vanilla_vine())
    vine_shaft16 = make_hanging_vine_shaft(vanilla_vine)
    vine_end16 = make_hanging_vine_end(vine_shaft16)
    vine_item16 = make_vine_item(vanilla_vine)

    save(RES16 / "block/hanging_rope.png", make_hanging_rope(16))
    save(RES32 / "block/hanging_rope.png", make_hanging_rope(32))
    save(RES16 / "item/rope.png", make_rope_item(16))
    save(RES32 / "item/rope.png", make_rope_item(32))

    save(RES16 / "block/hanging_vine.png", vine_shaft16)
    save(RES32 / "block/hanging_vine.png", vine_shaft16.resize((32, 32), Image.Resampling.NEAREST))
    save(RES16 / "block/hanging_vine_end.png", vine_end16)
    save(RES32 / "block/hanging_vine_end.png", vine_end16.resize((32, 32), Image.Resampling.NEAREST))
    save(RES16 / "item/swinging_vine.png", vine_item16)
    save(RES32 / "item/swinging_vine.png", vine_item16.resize((32, 32), Image.Resampling.NEAREST))
    print("Generated Rope and vanilla-vine-derived Swinging Vine 16x & 32x textures.")


if __name__ == "__main__":
    main()
