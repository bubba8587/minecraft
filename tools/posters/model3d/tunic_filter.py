#!/usr/bin/env python3
"""TUNIC instruction-manual art style filter for 3D Minecraft model renders.

Transforms crisp WebGL2 3D renders into vintage printed-manual illustrations:
  - Warm offset-lithograph color grade (lifted indigo-charcoal blacks, warm sunlit highlights)
  - Hand-inked silhouette contour + subtle internal crease ink lines
  - Warm additive bloom on glowing firebox, slit eyes, and chimney flue
  - Classic 45-degree halftone dot shading in midtones/shadows
  - Subtle 1-2px vintage CMYK print registration shift
"""
from __future__ import annotations

import math
from pathlib import Path
from PIL import Image, ImageChops, ImageEnhance, ImageFilter, ImageOps


def _halftone_mask(size: tuple[int, int], spacing: int = 7) -> Image.Image:
    """Create a 45-degree rotated halftone dot pattern (L mode, 0..255)."""
    w, h = size
    # Tile a small rotated-grid cell for speed
    cell = spacing * 2
    tile = Image.new("L", (cell, cell), 255)
    px = tile.load()
    r_max = spacing * 0.44
    centers = [(spacing * 0.5, spacing * 0.5), (spacing * 1.5, spacing * 1.5)]
    for y in range(cell):
        for x in range(cell):
            d = min(math.hypot(x - cx, y - cy) for cx, cy in centers)
            # Soft dot profile: 0 at dot center, 255 outside
            t = max(0.0, min(1.0, (d - r_max * 0.45) / max(0.001, r_max * 0.75)))
            px[x, y] = int(175 + 80 * t)
    out = Image.new("L", (w, h), 255)
    for y in range(0, h, cell):
        for x in range(0, w, cell):
            out.paste(tile, (x, y))
    return out


def apply_tunic_filter(src_path: Path, dst_path: Path, outline_size: int = 7, halftone_spacing: int = 7, bloom: bool = True) -> Path:
    im = Image.open(src_path).convert("RGBA")
    w, h = im.size
    r, g, b, a = im.split()

    # 1. Extract crisp solid model silhouette mask (flat print — zero faded ground shadow)
    solid_mask = a.point(lambda v: 255 if v >= 140 else 0)

    # 2. Warm offset-print color grading:
    #    - Lift deep blacks toward warm indigo-charcoal (#282230)
    #    - Slightly warm & brighten midtones/highlights for storybook feel
    rgb = Image.merge("RGB", (r, g, b))
    rgb = ImageEnhance.Color(rgb).enhance(1.16)
    rgb = ImageEnhance.Contrast(rgb).enhance(1.06)

    r_c, g_c, b_c = rgb.split()
    r_c = r_c.point(lambda v: min(255, int(22 + v * 0.94)))
    g_c = g_c.point(lambda v: min(255, int(19 + v * 0.92)))
    b_c = b_c.point(lambda v: min(255, int(26 + v * 0.89)))
    graded = Image.merge("RGB", (r_c, g_c, b_c))

    # 3. Subtle 45-degree halftone print shading in darker/midtone regions
    ht = _halftone_mask((w, h), spacing=halftone_spacing)
    luma = graded.convert("L")
    ht_strength = luma.point(lambda v: 0 if v > 195 else int((195 - v) * 0.50))
    ht_rgb = Image.merge("RGB", (ht, ht, ht))
    halftoned = Image.composite(ImageChops.multiply(graded, ht_rgb), graded, ht_strength)

    # 4. Subtle vintage offset-print chromatic misregistration (1px warm red / cool teal edge)
    hr, hg, hb = halftoned.split()
    hr_shift = ImageChops.offset(hr, 1, 0)
    hb_shift = ImageChops.offset(hb, -1, 1)
    hr = Image.blend(hr, hr_shift, 0.25)
    hb = Image.blend(hb, hb_shift, 0.25)
    printed = Image.merge("RGB", (hr, hg, hb))

    # 5. Crisp flat hand-inked silhouette contour + subtle internal crease lines
    dilated = solid_mask.filter(ImageFilter.MaxFilter(outline_size))
    outer_outline = ImageChops.subtract(dilated, solid_mask)

    edges = luma.filter(ImageFilter.FIND_EDGES)
    edges = ImageChops.multiply(edges, solid_mask)
    inner_ink = edges.point(lambda v: min(155, int((v - 58) * 1.45)) if v > 58 else 0)

    ink_color = (34, 24, 28)  # warm charcoal-plum ink

    # Compose flat RGBA canvas (no blurred drop shadows!)
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))

    # a) Crisp outer ink silhouette border
    outer_rgba = Image.new("RGBA", (w, h), ink_color + (255,))
    outer_rgba.putalpha(outer_outline.point(lambda v: min(245, v)))
    out.alpha_composite(outer_rgba)

    # b) Printed/halftoned model body
    body_rgba = printed.convert("RGBA")
    body_rgba.putalpha(solid_mask)
    out.alpha_composite(body_rgba)

    # c) Subtle internal ink crease lines
    inner_rgba = Image.new("RGBA", (w, h), ink_color + (255,))
    inner_rgba.putalpha(inner_ink)
    out.alpha_composite(inner_rgba)

    # d) Optional tight warm glow on firebox/eyes (kept tightly clipped inside silhouette so it stays flat & crisp)
    if bloom:
        gpx = graded.load()
        spx = solid_mask.load()
        glow_layer = Image.new("RGB", (w, h), (0, 0, 0))
        glpx = glow_layer.load()
        for y in range(h):
            for x in range(w):
                if spx[x, y] > 128:
                    rv, gv, bv = gpx[x, y]
                    if rv > 190 and gv > 100 and (rv - bv) > 85:
                        glpx[x, y] = (rv, int(gv * 0.88), int(bv * 0.40))
        bloom_tight = glow_layer.filter(ImageFilter.GaussianBlur(radius=5))
        bloom_luma = ImageChops.multiply(bloom_tight.convert("L"), solid_mask).point(lambda v: min(210, int(v * 0.85)))
        bloom_rgba = bloom_tight.convert("RGBA")
        bloom_rgba.putalpha(bloom_luma)
        out.alpha_composite(bloom_rgba)

    dst_path.parent.mkdir(parents=True, exist_ok=True)
    out.save(dst_path)
    print("Filtered (TUNIC flat print):", dst_path)
    return dst_path


if __name__ == "__main__":
    repo = Path(__file__).resolve().parents[3]
    renders_dir = repo / "build/posters/renders"
    out_dir = repo / "build/posters/renders_tunic"
    for p in sorted(renders_dir.glob("stoker_golem_*.png")):
        apply_tunic_filter(p, out_dir / p.name)
