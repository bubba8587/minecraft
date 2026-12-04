#!/usr/bin/env python3
"""Generates 16x and 32x textures for The Glimmer (4 illumination stages + spawn egg) by hue-shifting vanilla Allay."""

import colorsys
import io
import zipfile
from pathlib import Path
from PIL import Image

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


def load_vanilla_allay() -> Image.Image:
    for jar in (ROOT / ".gradle/loom-cache").rglob("minecraft-clientOnly-*.jar"):
        with zipfile.ZipFile(jar) as zf:
            for name in zf.namelist():
                if name.endswith("textures/entity/allay/allay.png"):
                    return Image.open(io.BytesIO(zf.read(name))).convert("RGBA")
    raise FileNotFoundError("Could not find vanilla allay.png in loom cache")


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


def make_spawn_egg(size: int) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    cx = (size - 1) / 2.0
    cy = size * 0.54
    for y in range(size):
        for x in range(size):
            dy = (y - cy) / (size * 0.38)
            rx = (size * 0.30) * (1.0 - 0.18 * max(-1.0, -dy))
            dx = (x - cx) / max(1.0, rx)
            d = dx * dx + dy * dy
            if d <= 1.0:
                if d > 0.80:
                    c = (158, 120, 22, 255)
                elif ((x + y * 2) // (size // 8)) % 4 == 0:
                    c = (255, 252, 210, 255)
                else:
                    c = (248, 208, 48, 255)
                px[x, y] = c
    return img


def save(path: Path, img: Image.Image) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main() -> None:
    base = load_vanilla_allay()
    for idx, (th, ss, vs) in enumerate(STAGES):
        img16 = recolor_allay(base, th, ss, vs)
        img32 = img16.resize((img16.width * 2, img16.height * 2), Image.Resampling.NEAREST)
        save(RES16 / f"entity/glimmer/glimmer_stage{idx}.png", img16)
        save(RES32 / f"entity/glimmer/glimmer_stage{idx}.png", img32)
    save(RES16 / "item/glimmer_spawn_egg.png", make_spawn_egg(16))
    save(RES32 / "item/glimmer_spawn_egg.png", make_spawn_egg(32))
    print("Generated 16x and 32x Glimmer stage textures & spawn egg.")


if __name__ == "__main__":
    main()
