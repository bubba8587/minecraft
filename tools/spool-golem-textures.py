#!/usr/bin/env python3
"""Generate native 16x and 32x textures for the Spool Golem (Lodestone cube + glow + spawn egg)."""

from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES16 = ROOT / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
RES32 = ROOT / "mods/bubbas_world_tweaks/src/main/resources/resourcepacks/bubbas_world_tweaks_32x/assets/bubbas_world_tweaks/textures"

# Lodestone stone + iron + warm compass core palette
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
    """Draw Minecraft cube UV layout at (ox, oy) scaled by scale (1 for 32x32, 2 for 64x64)."""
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

    # Top, Bottom, Right, Front, Left, Back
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
    # Core 7x7x7 at (0, 0)
    draw_box_faces(img, glow, scale, 0, 0, 7, 7, 7, is_band=False)
    # Band 9x2x9 at (0, 14)
    draw_box_faces(img, glow, scale, 0, 14, 9, 2, 9, is_band=True)
    return img, glow


def make_spawn_egg(scale):
    size = 16 * scale
    img = Image.new("RGBA", (size, size), CLEAR)
    px = img.load()
    cx = size / 2.0
    cy = size * 0.54
    for y in range(size):
        for x in range(size):
            # Egg silhouette (slightly narrower at top)
            ry = (y - cy) / (size * 0.40)
            width_factor = 0.28 + 0.08 * max(-1.0, min(1.0, ry))
            rx = (x - cx) / (size * width_factor)
            d2 = rx * rx + ry * ry
            if d2 > 1.0:
                continue
            if d2 > 0.78:
                px[x, y] = STONE_EDGE
            elif abs(x - cx) < 1.5 * scale and abs(y - cy) < 1.5 * scale:
                px[x, y] = CORE_GLOW
            elif abs(x - cx) < 2.6 * scale and abs(y - cy) < 2.6 * scale:
                px[x, y] = CORE_DIM
            elif abs(y - cy) < 1.2 * scale:
                px[x, y] = IRON_BRIGHT if (x + y) % 2 == 0 else IRON_MID
            else:
                px[x, y] = STONE_LIGHT if (x + y) % 3 == 0 else STONE_MID
    return img


def main():
    for scale, base in ((1, RES16), (2, RES32)):
        ent_dir = base / "entity/spool_golem"
        ent_dir.mkdir(parents=True, exist_ok=True)
        img, glow = make_entity(scale)
        img.save(ent_dir / "spool_golem.png")
        glow.save(ent_dir / "spool_golem_glow.png")
        item_dir = base / "item"
        item_dir.mkdir(parents=True, exist_ok=True)
        make_spawn_egg(scale).save(item_dir / "spool_golem_spawn_egg.png")
    print("Generated Spool Golem 16x and 32x textures.")


if __name__ == "__main__":
    main()
