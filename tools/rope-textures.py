#!/usr/bin/env python3
"""Textures for Rope and Swinging Vine (specs/world-tweaks/ropes-and-vines.md).

The Rope icon is the vanilla Lead recoloured to hemp; the Swinging Vine icon is Twisting Vines recoloured to jungle green. Vine blocks are the
vanilla Vine cut to one strand. 16x from vanilla's sprites, 32x from Faithful 32x's own (tools/faithful32.py).
The cord textures (hanging_rope, hanging_vine_stem) are drawn on their own grid at each size.
"""

import colorsys
import io
import sys
import zipfile
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import faithful32  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
RES16 = ROOT / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
RES32 = ROOT / "mods/bubbas_world_tweaks/src/main/resources/resourcepacks/bubbas_world_tweaks_32x/assets/bubbas_world_tweaks/textures"

ROPE_PAL = [(98, 70, 38), (142, 106, 60), (178, 140, 86), (208, 172, 114)]
ROPE_KNOT = [(74, 50, 28), (118, 86, 50)]
STEM_PAL = [(28, 66, 22), (44, 96, 30), (62, 126, 38), (84, 148, 48)]
VINE_ICON_HUE = 0.29
CLEAR = (0, 0, 0, 0)

def load_vanilla(suffix: str) -> Image.Image:
    for jar in (ROOT / ".gradle/loom-cache").rglob("minecraft-clientOnly-*.jar"):
        with zipfile.ZipFile(jar) as zf:
            for name in zf.namelist():
                if name.endswith(suffix):
                    return Image.open(io.BytesIO(zf.read(name))).convert("RGBA")
    raise FileNotFoundError(f"Could not find vanilla {suffix} in loom cache")


def load_faithful(rel: str) -> Image.Image:
    img = faithful32.open_image(rel)
    if img is None:
        raise FileNotFoundError(f"Faithful 32x has no {rel}")
    return img.convert("RGBA")


def ramp(pal, t):
    """Colour at t (0 dark .. 1 light) along a palette."""
    t = max(0.0, min(1.0, t)) * (len(pal) - 1)
    i = min(len(pal) - 2, int(t))
    f = t - i
    return tuple(round(pal[i][c] + (pal[i + 1][c] - pal[i][c]) * f) for c in range(3))


def coil(lead: Image.Image) -> Image.Image:
    """The Lead with its loop drawn a second time behind and above the first, so it reads as a coil of rope."""
    scale = lead.width // 16
    out = Image.new("RGBA", lead.size, (0, 0, 0, 0))
    lower = Image.new("RGBA", lead.size, (0, 0, 0, 0))
    lower.paste(lead, (0, scale))
    loop = lead.crop((0, 0, lead.width, 9 * scale))
    out.paste(loop, (-scale, -2 * scale))
    px = out.load()
    low = lower.load()
    for y in range(out.height):
        for x in range(out.width):
            if low[x, y][3]:
                px[x, y] = low[x, y]
            elif px[x, y][3] and any(0 <= x + dx < out.width and 0 <= y + dy < out.height and low[x + dx, y + dy][3]
                                     for dx, dy in ((1, 0), (0, 1), (-1, 0))):
                r, g, b, al = px[x, y]
                px[x, y] = (int(r * 0.62), int(g * 0.62), int(b * 0.62), al)
    return out


def recolor_lead(lead: Image.Image, cord_pal, knot_pal) -> Image.Image:
    """The Lead's shape and shading with its brown cord and grey knot swapped for other palettes."""
    out = lead.copy()
    px = out.load()
    lums = {"cord": [], "knot": []}
    cells = []
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            sat = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)[1]
            kind = "cord" if sat >= 0.3 else "knot"
            lum = 0.299 * r + 0.587 * g + 0.114 * b
            lums[kind].append(lum)
            cells.append((x, y, kind, lum, a))
    for x, y, kind, lum, a in cells:
        lo, hi = min(lums[kind]), max(lums[kind])
        t = (lum - lo) / (hi - lo) if hi > lo else 0.5
        px[x, y] = (*ramp(cord_pal if kind == "cord" else knot_pal, t), a)
    return out


def recolor_twisting(vines: Image.Image) -> Image.Image:
    """Twisting Vines with their teal turned jungle green, shading kept."""
    out = vines.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            hue, sat, val = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            fr, fg, fb = colorsys.hsv_to_rgb(VINE_ICON_HUE, min(1.0, sat * 0.95), val * 0.92)
            px[x, y] = (round(fr * 255), round(fg * 255), round(fb * 255), a)
    return out


def tint_vine(vine_gray: Image.Image) -> Image.Image:
    """Jungle-green foliage shading on the greyscale Vine, every cutout pixel kept."""
    out = vine_gray.copy()
    px = out.load()
    s = out.width // 16
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            warm = (((x // s) * 5 + (y // s) * 3) % 7) * 0.015
            px[x, y] = (min(255, int(r * (0.32 + warm))), min(255, int(g * (0.74 + warm * 0.6))), min(255, int(b * (0.20 + warm * 0.2))), a)
    return out


def single_strand(vine: Image.Image) -> Image.Image:
    """One strand (the left half of the Vine) centred on a clear canvas."""
    s = vine.width // 16
    img = Image.new("RGBA", vine.size, CLEAR)
    img.paste(vine.crop((1 * s, 0, 9 * s, 16 * s)), (4 * s, 0))
    return img


def strand_end(strand: Image.Image) -> Image.Image:
    """The strand tapered to a dangling tip over its lowest 6/16."""
    img = strand.copy()
    px = img.load()
    s = img.width // 16
    mid = (img.width - 1) / 2.0
    for y in range(10 * s, 16 * s):
        half = max(0.7, 3.6 - (y / s - 9) * 0.55) * s
        for x in range(img.width):
            if abs(x - mid) > half:
                px[x, y] = CLEAR
    return img


def drape(vine: Image.Image) -> Image.Image:
    """The Vine hung from its top edge with an uneven lower edge, for the curtain under a span."""
    s = vine.width // 16
    img = Image.new("RGBA", vine.size, CLEAR)
    src, dst = vine.load(), img.load()
    depth = [6, 9, 12, 14, 11, 8, 13, 15, 13, 9, 11, 14, 12, 8, 10, 7]
    for x in range(img.width):
        for y in range(depth[x // s] * s):
            if src[x, y][3] > 0:
                dst[x, y] = src[x, y]
    return img


def cord(size: int, pal) -> Image.Image:
    """A twisted cord, tiling down its length; the models show a 2/16-wide strip of it."""
    img = Image.new("RGBA", (size, size), CLEAR)
    px = img.load()
    if size == 16:
        twist = [3, 2, 1, 0]
    else:
        twist = [3, 3, 2, 2, 1, 0, 1, 2]
    for y in range(size):
        for x in range(size):
            px[x, y] = (*pal[twist[(x + y) % len(twist)]], 255)
    return img


def save(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main() -> None:
    sets = (
        (RES16, 16, load_vanilla("textures/item/lead.png"), load_vanilla("textures/block/vine.png"), load_vanilla("textures/block/twisting_vines.png")),
        (RES32, 32, load_faithful("item/lead.png"), load_faithful("block/vine.png"), load_faithful("block/twisting_vines.png")),
    )
    for res, size, lead, vine_gray, twisting in sets:
        vine = tint_vine(vine_gray)
        strand = single_strand(vine)
        save(res / "item/rope.png", coil(recolor_lead(lead, ROPE_PAL, ROPE_KNOT)))
        save(res / "item/swinging_vine.png", recolor_twisting(twisting))
        save(res / "block/hanging_rope.png", cord(size, ROPE_PAL))
        save(res / "block/hanging_vine_stem.png", cord(size, STEM_PAL))
        save(res / "block/hanging_vine.png", strand)
        save(res / "block/hanging_vine_end.png", strand_end(strand))
        save(res / "block/hanging_vine_drape.png", drape(vine))
    print("Generated Rope and Swinging Vine textures at 16x and 32x.")


if __name__ == "__main__":
    main()
