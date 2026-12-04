#!/usr/bin/env python3
"""Generates 16x and 32x textures for Rope and Swinging Vine blocks and items."""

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

VINE_PAL = [
    (30, 82, 24, 255),    # deep shadow
    (48, 118, 36, 255),   # mid vine
    (74, 152, 50, 255),   # bright leaf
    (102, 178, 66, 255),  # highlight bud
]


def make_hanging(size: int, pal: list[tuple[int, int, int, int]], vine: bool) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    scale = size // 16
    for y in range(size):
        for x in range(size):
            # Diagonal braided twist pattern
            twist = ((x // scale) + (y // scale)) % 4
            shade = pal[twist]
            if vine and ((x + y * 3) % (5 * scale) == 0):
                shade = pal[3]
            px[x, y] = shade
    return img


def make_coil_item(size: int, pal: list[tuple[int, int, int, int]], vine: bool) -> Image.Image:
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
                c = pal[min(3, max(0, twist))]
                if r > r_outer - (size / 16.0) * 0.85 or r < r_inner + (size / 16.0) * 0.6:
                    c = pal[0]
                px[x, y] = c
    # Trailing loose end at bottom-right
    s = size // 16
    for i in range(5 * s):
        tx = int(cx + r_outer * 0.55) + (i // 2)
        ty = int(cy + r_outer * 0.55) + i
        if 0 <= tx < size and 0 <= ty < size:
            px[tx, ty] = pal[1 if (i // s) % 2 == 0 else 2]
            if tx + 1 < size:
                px[tx + 1, ty] = pal[0]
    # Small decorative leaf buds for Swinging Vine
    if vine:
        for bx, by in [(3, 4), (12, 3), (4, 12), (11, 11)]:
            for dy in range(2 * s):
                for dx in range(2 * s):
                    gx, gy = bx * s + dx, by * s + dy
                    if 0 <= gx < size and 0 <= gy < size:
                        px[gx, gy] = pal[3 if (dx + dy) < 2 * s else 2]
    return img


def save(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main() -> None:
    for root, size in [(RES16, 16), (RES32, 32)]:
        save(root / "block/hanging_rope.png", make_hanging(size, ROPE_PAL, False))
        save(root / "block/hanging_vine.png", make_hanging(size, VINE_PAL, True))
        save(root / "item/rope.png", make_coil_item(size, ROPE_PAL, False))
        save(root / "item/swinging_vine.png", make_coil_item(size, VINE_PAL, True))
    print("Generated 16x and 32x Rope & Swinging Vine textures.")


if __name__ == "__main__":
    main()
