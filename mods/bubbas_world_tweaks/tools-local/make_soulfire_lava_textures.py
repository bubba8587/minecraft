#!/usr/bin/env python3
# dte:C8,B16
"""Generate 16x and 32x textures for Soulfire Lava (still, flow, bucket, rising soul bubble).

Remaps vanilla lava_still, lava_flow, and lava_bucket (from the cached Minecraft 26.3 client jar) onto a
Soulfire cyan ramp (#082430 -> #0C5667 -> #01A7AC -> #3BE2E6 -> #D8FFFF), plus generates the 64x32 (16x) /
128x64 (32x) blobby SoulBubble entity texture.
"""
import glob
import io
import json
import math
import os
import zipfile
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
MOD = HERE.parent / "src" / "main" / "resources"
A16 = MOD / "assets" / "bubbas_world_tweaks" / "textures"
A32 = MOD / "resourcepacks" / "bubbas_world_tweaks_32x" / "assets" / "bubbas_world_tweaks" / "textures"

# Soulfire cyan-teal ramp: dark abyssal teal -> deep soul teal -> soul cyan -> glowing aqua -> white-cyan core.
SOUL_RAMP = [
	(0.00, (9, 32, 46)),
	(0.22, (12, 68, 84)),
	(0.45, (14, 122, 138)),
	(0.68, (22, 182, 194)),
	(0.86, (92, 232, 238)),
	(1.00, (218, 255, 255)),
]


def find_client_jar():
	hits = glob.glob(os.path.expanduser("~/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-clientonly-deobf/26.3/*.jar"))
	if not hits:
		raise FileNotFoundError("Could not locate Minecraft 26.3 client jar in ~/.gradle/caches/fabric-loom")
	return Path(hits[0])


def sample_ramp(t):
	t = max(0.0, min(1.0, t))
	for i in range(len(SOUL_RAMP) - 1):
		t0, c0 = SOUL_RAMP[i]
		t1, c1 = SOUL_RAMP[i + 1]
		if t <= t1:
			f = (t - t0) / max(1e-6, t1 - t0)
			return tuple(int(round(c0[k] + (c1[k] - c0[k]) * f)) for k in range(3))
	return SOUL_RAMP[-1][1]


def remap_lava_image(img, snap_levels=None):
	rgba = img.convert("RGBA")
	px = rgba.load()
	w, h = rgba.size
	lums = []
	for y in range(h):
		for x in range(w):
			r, g, b, a = px[x, y]
			if a > 0:
				lums.append(0.299 * r + 0.587 * g + 0.114 * b)
	lo, hi = min(lums), max(lums)
	span = max(1.0, hi - lo)
	out = Image.new("RGBA", (w, h))
	opx = out.load()
	for y in range(h):
		for x in range(w):
			r, g, b, a = px[x, y]
			if a == 0:
				opx[x, y] = (0, 0, 0, 0)
				continue
			t = (0.299 * r + 0.587 * g + 0.114 * b - lo) / span
			if snap_levels:
				t = round(t * (snap_levels - 1)) / (snap_levels - 1)
			opx[x, y] = (*sample_ramp(t), a)
	return out


def remap_bucket(img):
	"""Recolor only the warm lava pixels inside vanilla lava_bucket.png to Soulfire cyan, keeping the iron bucket."""
	rgba = img.convert("RGBA")
	px = rgba.load()
	w, h = rgba.size
	out = Image.new("RGBA", (w, h))
	opx = out.load()
	for y in range(h):
		for x in range(w):
			r, g, b, a = px[x, y]
			if a == 0:
				opx[x, y] = (0, 0, 0, 0)
				continue
			# Warm orange/yellow lava pixels have strong red dominance over blue.
			if r - b > 35:
				t = min(1.0, max(0.0, (0.3 * r + 0.6 * g + 0.1 * b - 70.0) / 170.0))
				opx[x, y] = (*sample_ramp(t), a)
			else:
				opx[x, y] = (r, g, b, a)
	return out


def upscale_cf32(img, levels=8):
	"""Clean 2x upscale with subtle edge smoothing and palette snapping for 32x pack."""
	w, h = img.size
	up = img.resize((w * 2, h * 2), Image.Resampling.BICUBIC)
	px = up.load()
	out = Image.new("RGBA", (w * 2, h * 2))
	opx = out.load()
	for y in range(h * 2):
		for x in range(w * 2):
			r, g, b, a = px[x, y]
			if a < 128:
				opx[x, y] = (0, 0, 0, 0)
			else:
				# Snap cyan pixels to clean ramp, keep neutral iron pixels crisp.
				if b - r > 15 or g - r > 15:
					t = min(1.0, max(0.0, (0.2 * r + 0.5 * g + 0.3 * b - 20.0) / 225.0))
					t = round(t * (levels - 1)) / (levels - 1)
					opx[x, y] = (*sample_ramp(t), 255)
				else:
					opx[x, y] = (r, g, b, 255)
	return out


def make_bubble_texture(scale):
	"""Blobby cyan glowing SoulBubble entity texture (64x32 at 16x, 128x64 at 32x)."""
	w, h = 64 * scale, 32 * scale
	img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
	px = img.load()
	levels = 7 if scale == 2 else 9
	for y in range(h):
		for x in range(w):
			# Organic swirling cyan lava-skin pattern with bright crown highlight.
			nx = x / (8.0 * scale)
			ny = y / (8.0 * scale)
			v = 0.52 + 0.22 * math.sin(nx * 1.7 + math.cos(ny * 1.3)) + 0.16 * math.cos(ny * 2.1 - nx * 0.9)
			v += 0.12 * math.sin((nx + ny) * 2.5)
			t = max(0.05, min(1.0, v))
			t = round(t * (levels - 1)) / (levels - 1)
			px[x, y] = (*sample_ramp(t), 245)
	return img


def save(img, path):
	path.parent.mkdir(parents=True, exist_ok=True)
	img.save(path)


def main():
	jar = find_client_jar()
	with zipfile.ZipFile(jar) as z:
		still = Image.open(io.BytesIO(z.read("assets/minecraft/textures/block/lava_still.png")))
		flow = Image.open(io.BytesIO(z.read("assets/minecraft/textures/block/lava_flow.png")))
		bucket = Image.open(io.BytesIO(z.read("assets/minecraft/textures/item/lava_bucket.png")))
		still_meta = z.read("assets/minecraft/textures/block/lava_still.png.mcmeta").decode("utf-8")

	still16 = remap_lava_image(still)
	flow16 = remap_lava_image(flow)
	bucket16 = remap_bucket(bucket)
	bubble16 = make_bubble_texture(1)

	save(still16, A16 / "block" / "soulfire_lava_still.png")
	save(flow16, A16 / "block" / "soulfire_lava_flow.png")
	save(bucket16, A16 / "item" / "soulfire_lava_bucket.png")
	save(bubble16, A16 / "entity" / "soul_bubble.png")
	(A16 / "block" / "soulfire_lava_still.png.mcmeta").write_text(still_meta, encoding="utf-8")
	(A16 / "block" / "soulfire_lava_flow.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3}}) + "\n", encoding="utf-8")

	still32 = upscale_cf32(still16, levels=7)
	flow32 = upscale_cf32(flow16, levels=7)
	bucket32 = upscale_cf32(bucket16, levels=7)
	bubble32 = make_bubble_texture(2)

	save(still32, A32 / "block" / "soulfire_lava_still.png")
	save(flow32, A32 / "block" / "soulfire_lava_flow.png")
	save(bucket32, A32 / "item" / "soulfire_lava_bucket.png")
	save(bubble32, A32 / "entity" / "soul_bubble.png")
	(A32 / "block" / "soulfire_lava_still.png.mcmeta").write_text(still_meta, encoding="utf-8")
	(A32 / "block" / "soulfire_lava_flow.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3}}) + "\n", encoding="utf-8")
	print("Generated 16x and 32x Soulfire Lava textures cleanly.")


if __name__ == "__main__":
	main()
