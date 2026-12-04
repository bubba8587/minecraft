#!/usr/bin/env python3
"""Generates 16x and 32x reskins of vanilla wandering_trader.png for Explorer (green/gold), Apothecary (plum/brass), and Drover (ochre/cream)."""

import colorsys
import io
import zipfile
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES16 = ROOT / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"
RES32 = ROOT / "mods/bubbas_reworked_mobs/src/main/resources/resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures"

# (name, cloak_hue, cloak_sat_mul, cloak_val_mul, trim_hue, trim_sat_mul, trim_val_mul, egg_base, egg_spot)
VARIANTS = [
    ("wandering_explorer",   0.37, 0.92, 0.88, 0.13, 1.05, 1.05, (42, 112, 54, 255),  (228, 190, 62, 255)),
    ("wandering_apothecary", 0.84, 0.85, 0.80, 0.11, 0.80, 0.95, (108, 42, 102, 255), (206, 166, 82, 255)),
    ("wandering_drover",     0.08, 0.72, 0.90, 0.12, 0.25, 1.15, (148, 96, 48, 255),  (238, 228, 202, 255)),
]


def load_vanilla_trader() -> Image.Image:
    for jar in (ROOT / ".gradle/loom-cache").rglob("minecraft-clientOnly-*.jar"):
        with zipfile.ZipFile(jar) as zf:
            for name in zf.namelist():
                if name.endswith("wandering_trader.png"):
                    return Image.open(io.BytesIO(zf.read(name))).convert("RGBA")
    raise FileNotFoundError("Could not find vanilla wandering_trader.png in loom cache")


def recolor_trader(base: Image.Image, ch: float, cs: float, cv: float, th: float, ts: float, tv: float) -> Image.Image:
    out = base.copy()
    px = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            hue, sat, val = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            # Vanilla Wandering Trader blue cloak is roughly hue 0.50..0.72 with sat > 0.20
            if 0.48 <= hue <= 0.74 and sat > 0.18:
                fr, fg, fb = colorsys.hsv_to_rgb(ch, min(1.0, sat * cs), min(1.0, val * cv))
                px[x, y] = (int(fr * 255), int(fg * 255), int(fb * 255), a)
            # Vanilla gold/yellow trim & red accents (outside face skin region x<32,y<18)
            elif (0.10 <= hue <= 0.18 or hue >= 0.94 or hue <= 0.03) and sat > 0.42 and not (x < 32 and y < 18):
                fr, fg, fb = colorsys.hsv_to_rgb(th, min(1.0, sat * ts), min(1.0, val * tv))
                px[x, y] = (int(fr * 255), int(fg * 255), int(fb * 255), a)
    return out


def make_egg(size: int, base_c: tuple[int, int, int, int], spot_c: tuple[int, int, int, int]) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    cx = (size - 1) / 2.0
    cy = size * 0.54
    dark = (max(0, base_c[0] - 32), max(0, base_c[1] - 32), max(0, base_c[2] - 32), 255)
    for y in range(size):
        for x in range(size):
            dy = (y - cy) / (size * 0.38)
            rx = (size * 0.30) * (1.0 - 0.18 * max(-1.0, -dy))
            dx = (x - cx) / max(1.0, rx)
            d = dx * dx + dy * dy
            if d <= 1.0:
                if d > 0.80:
                    c = dark
                elif ((x * 2 + y * 3) // (size // 8)) % 5 == 0:
                    c = spot_c
                else:
                    c = base_c
                px[x, y] = c
    return img


def save(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main() -> None:
    base = load_vanilla_trader()
    for name, ch, cs, cv, th, ts, tv, eb, es in VARIANTS:
        img16 = recolor_trader(base, ch, cs, cv, th, ts, tv)
        img32 = img16.resize((img16.width * 2, img16.height * 2), Image.Resampling.NEAREST)
        save(RES16 / f"entity/wanderer/{name}.png", img16)
        save(RES32 / f"entity/wanderer/{name}.png", img32)
        save(RES16 / f"item/{name}_spawn_egg.png", make_egg(16, eb, es))
        save(RES32 / f"item/{name}_spawn_egg.png", make_egg(32, eb, es))
    print("Generated 16x and 32x Wandering Explorer, Apothecary, and Drover textures.")


if __name__ == "__main__":
    main()
