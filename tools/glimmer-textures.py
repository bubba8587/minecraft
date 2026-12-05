#!/usr/bin/env python3
"""Textures for The Glimmer (4 illumination stages + spawn egg): the Allay hue-shifted to yellow, from vanilla's
sprites at 16x and Faithful 32x's own sprites (tools/faithful32.py) at 32x."""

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

# Stage 0: pale yellow-white (moving); Stages 1..3: progressively stronger golden yellow matching Allay blue chroma
STAGES = [
    (0.145, 0.22, 1.18),  # stage 0: pale yellow-white
    (0.140, 0.55, 1.10),  # stage 1: soft warm yellow (light 5)
    (0.135, 0.82, 1.05),  # stage 2: bright yellow (light 10)
    (0.130, 1.00, 1.02),  # stage 3: strong vivid yellow (light 15, same chroma as vanilla Allay blue)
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


def recolor_allay(base: Image.Image, target_h: float, sat_scale: float, val_scale: float) -> Image.Image:
    out = base.copy()
    px = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            hue, sat, val = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            if sat < 0.08:
                # Keep crisp bright eyes/highlights warm-white
                nr, ng, nb = min(255, int(r * 1.0)), min(255, int(g * 0.99)), min(255, int(b * 0.92))
            else:
                new_s = min(1.0, sat * sat_scale)
                new_v = min(1.0, val * val_scale)
                fr, fg, fb = colorsys.hsv_to_rgb(target_h, new_s, new_v)
                nr, ng, nb = int(fr * 255), int(fg * 255), int(fb * 255)
            px[x, y] = (nr, ng, nb, a)
    return out


def save(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main() -> None:
    skin16 = load_vanilla("textures/entity/allay/allay.png")
    skin32 = load_faithful("entity/allay/allay.png")
    for idx, (th, ss, vs) in enumerate(STAGES):
        save(RES16 / f"entity/glimmer/glimmer_stage{idx}.png", recolor_allay(skin16, th, ss, vs))
        save(RES32 / f"entity/glimmer/glimmer_stage{idx}.png", recolor_allay(skin32, th, ss, vs))
    th, ss, vs = STAGES[3]
    save(RES16 / "item/glimmer_spawn_egg.png", recolor_allay(load_vanilla("textures/item/allay_spawn_egg.png"), th, ss, vs))
    save(RES32 / "item/glimmer_spawn_egg.png", recolor_allay(load_faithful("item/allay_spawn_egg.png"), th, ss, vs))
    print("Generated 16x and 32x Glimmer stage textures & spawn egg.")


if __name__ == "__main__":
    main()
