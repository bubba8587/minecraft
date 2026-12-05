#!/usr/bin/env python3
"""Recolours the Wandering Trader for Explorer (green/gold), Apothecary (plum/brass) and Drover (ochre/cream):
vanilla's sprites at 16x, Faithful 32x's own sprites (tools/faithful32.py) at 32x. Skins and spawn eggs alike."""

import colorsys
import io
import sys
import zipfile
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import faithful32  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
RES16 = ROOT / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"
RES32 = ROOT / "mods/bubbas_reworked_mobs/src/main/resources/resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures"

# (name, cloak_hue, cloak_sat_mul, cloak_val_mul, trim_hue, trim_sat_mul, trim_val_mul)
VARIANTS = [
    ("wandering_explorer",   0.37, 0.92, 0.88, 0.13, 1.05, 1.05),
    ("wandering_apothecary", 0.84, 0.85, 0.80, 0.11, 0.80, 0.95),
    ("wandering_drover",     0.08, 0.72, 0.90, 0.12, 0.25, 1.15),
]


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


def recolor_trader(base: Image.Image, ch: float, cs: float, cv: float, th: float, ts: float, tv: float, face=(32, 18)) -> Image.Image:
    """face: the skin's corner of the sheet (left of x, above y), left as it is; (0, 0) for none."""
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
            elif (0.10 <= hue <= 0.18 or hue >= 0.94 or hue <= 0.03) and sat > 0.42 and not (x < face[0] and y < face[1]):
                fr, fg, fb = colorsys.hsv_to_rgb(th, min(1.0, sat * ts), min(1.0, val * tv))
                px[x, y] = (int(fr * 255), int(fg * 255), int(fb * 255), a)
    return out


def save(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main() -> None:
    skin16 = load_vanilla("textures/entity/wandering_trader/wandering_trader.png")
    skin32 = load_faithful("entity/wandering_trader/wandering_trader.png")
    egg16 = load_vanilla("textures/item/wandering_trader_spawn_egg.png")
    egg32 = load_faithful("item/wandering_trader_spawn_egg.png")
    for name, ch, cs, cv, th, ts, tv in VARIANTS:
        save(RES16 / f"entity/wanderer/{name}.png", recolor_trader(skin16, ch, cs, cv, th, ts, tv))
        save(RES32 / f"entity/wanderer/{name}.png", recolor_trader(skin32, ch, cs, cv, th, ts, tv, face=(64, 36)))
        save(RES16 / f"item/{name}_spawn_egg.png", recolor_trader(egg16, ch, cs, cv, th, ts, tv, face=(0, 0)))
        save(RES32 / f"item/{name}_spawn_egg.png", recolor_trader(egg32, ch, cs, cv, th, ts, tv, face=(0, 0)))
    print("Generated 16x and 32x Wandering Explorer, Apothecary, and Drover textures.")


if __name__ == "__main__":
    main()
