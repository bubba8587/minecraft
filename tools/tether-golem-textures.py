#!/usr/bin/env python3
"""Generate native 16x and 32x textures for the Tether Golem (Lodestone cube + glow + spawn egg)."""

from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES16 = ROOT / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
RES32 = ROOT / "mods/bubbas_world_tweaks/src/main/resources/resourcepacks/bubbas_world_tweaks_32x/assets/bubbas_world_tweaks/textures"

STONE_DARK = (74, 76, 84, 255)
STONE_MID = (108, 111, 120, 255)
STONE_LIGHT = (146, 150, 160, 255)
STONE_EDGE = (52, 54, 62, 255)
IRON_MID = (168, 174, 184, 255)
IRON_BRIGHT = (212, 218, 226, 255)
IRON_DARK = (92, 96, 108, 255)
CORE_DIM = (110, 195, 210, 255)
CORE_GLOW = (225, 252, 255, 255)
CORE_RING = (150, 228, 238, 255)
CLEAR = (0, 0, 0, 0)


def draw_box_faces(img, glow, scale, ox, oy, w, h, d, is_band=False):
    px = img.load()
    gx = glow.load()

    def fill_rect(x0, y0, rw, rh, fn):
        for dy in range(rh * scale):
            for dx in range(rw * scale):
                cx = x0 * scale + dx
                cy = y0 * scale + dy
                col, gcol = fn(dx, dy, rw * scale, rh * scale)
                px[cx, cy] = col
                if gcol is not None:
                    gx[cx, cy] = gcol

    def stone_face(dx, dy, fw, fh, glowing_side=False, is_top=False):
        if dx == 0 or dy == 0 or dx == fw - 1 or dy == fh - 1:
            return STONE_EDGE, None
        if scale == 2 and (dx == 1 or dy == 1 or dx == fw - 2 or dy == fh - 2):
            return STONE_DARK, None
        mx, my = fw // 2, fh // 2
        dist = max(abs(dx - mx), abs(dy - my))
        if glowing_side and dist <= scale:
            if dist == 0 or (scale == 2 and dist == 1):
                return CORE_GLOW, CORE_GLOW
            return CORE_DIM, CORE_RING
        if is_top and (abs(dx - mx) == 0 or abs(dy - my) == 0) and dist <= 2 * scale:
            return (CORE_GLOW, CORE_GLOW) if dist == 0 else (IRON_BRIGHT, CORE_RING)
        if dist == 2 * scale:
            return STONE_DARK, None
        if (dx + dy) % (2 * scale) == 0:
            return STONE_LIGHT, None
        return STONE_MID, None

    def band_face(dx, dy, fw, fh):
        if dx == 0 or dy == 0 or dx == fw - 1 or dy == fh - 1:
            return IRON_DARK, None
        if (dx + dy) % (2 * scale) == 0:
            return IRON_BRIGHT, CORE_RING if (dx % (4 * scale) == 0) else None
        return IRON_MID, None

    faces = [
        (ox + d, oy, w, d, False, True),
        (ox + d + w, oy, w, d, False, False),
        (ox, oy + d, d, h, True, False),
        (ox + d, oy + d, w, h, True, False),
        (ox + d + w, oy + d, d, h, True, False),
        (ox + d + w + d, oy + d, w, h, True, False),
    ]
    for fx, fy, fw, fh, glow_side, is_top in faces:
        if is_band:
            fill_rect(fx, fy, fw, fh, band_face)
        else:
            fill_rect(fx, fy, fw, fh, lambda dx, dy, rw, rh, gs=glow_side, tp=is_top: stone_face(dx, dy, rw, rh, gs, tp))


def make_entity(scale):
    img = Image.new("RGBA", (64 * scale, 32 * scale), CLEAR)
    glow = Image.new("RGBA", (64 * scale, 32 * scale), CLEAR)
    draw_box_faces(img, glow, scale, 0, 0, 7, 7, 7, is_band=False)
    draw_box_faces(img, glow, scale, 0, 14, 9, 2, 9, is_band=True)
    draw_box_faces(img, glow, scale, 40, 14, 2, 9, 9, is_band=True)
    return img, glow


def make_spawn_egg(scale):
    """A Lodestone egg lit from the top left, an iron gyroscope band round its middle with the compass core on it."""
    size = 16 * scale
    img = Image.new("RGBA", (size, size), CLEAR)
    px = img.load()

    def inside(x, y):
        u, v = (x + 0.5) / scale, (y + 0.5) / scale
        t = (v - 8.3) / 6.7
        if abs(t) >= 1.0:
            return False
        half = 5.6 * (1.0 - t * t) ** 0.5 * (1.0 + 0.2 * min(0.0, t))
        return abs(u - 8.0) < half

    for y in range(size):
        for x in range(size):
            if not inside(x, y):
                continue
            u, v = (x + 0.5) / scale, (y + 0.5) / scale
            lit_edge = not inside(x - 1, y) or not inside(x, y - 1)
            dark_edge = not inside(x + 1, y) or not inside(x, y + 1)
            if dark_edge:
                px[x, y] = STONE_EDGE
            elif lit_edge:
                px[x, y] = STONE_DARK
            else:
                shade = (8.0 - u) * 0.5 + (8.3 - v) * 0.5
                speck = (x * 7 + y * 13) % 5 == 0
                if shade > 1.6:
                    px[x, y] = STONE_MID if speck else STONE_LIGHT
                elif shade > -2.2:
                    px[x, y] = STONE_DARK if speck and shade < 0 else STONE_MID
                else:
                    px[x, y] = STONE_DARK
    band_top, band_bottom = 8 * scale, 10 * scale
    for y in range(band_top, band_bottom):
        xs = [x for x in range(size) if inside(x, y)]
        left, right = min(xs) - scale, max(xs) + scale
        for x in range(left, right + 1):
            edge = x < left + scale or x > right - scale
            if edge:
                px[x, y] = IRON_DARK
            elif y == band_top or (scale == 2 and y == band_top + 1 and (x // 2) % 2 == 0):
                px[x, y] = IRON_BRIGHT
            else:
                px[x, y] = IRON_MID if y < band_bottom - 1 else IRON_DARK
    for y in range(7 * scale, 11 * scale):
        for x in range(6 * scale, 10 * scale):
            core = 7 * scale <= x < 9 * scale and 8 * scale <= y < 10 * scale
            corner = (x < 6 * scale + scale or x >= 10 * scale - scale) and (y < 8 * scale or y >= 10 * scale)
            if core:
                px[x, y] = CORE_GLOW
            elif not corner:
                px[x, y] = CORE_RING if (y < 8 * scale or x < 7 * scale) else CORE_DIM
    return img


def main():
    for scale, base in ((1, RES16), (2, RES32)):
        ent_dir = base / "entity/tether_golem"
        ent_dir.mkdir(parents=True, exist_ok=True)
        img, glow = make_entity(scale)
        img.save(ent_dir / "tether_golem.png")
        glow.save(ent_dir / "tether_golem_glow.png")
        item_dir = base / "item"
        item_dir.mkdir(parents=True, exist_ok=True)
        make_spawn_egg(scale).save(item_dir / "tether_golem_spawn_egg.png")
    print("Generated Tether Golem 16x and 32x textures.")


if __name__ == "__main__":
    main()
