#!/usr/bin/env python3
# dte:C8,B16
"""Soulfire Lava art, 16x + 32x: still, flow, bucket, and the soul lava bubble particle frames.

16x: vanilla lava_still / lava_flow / lava_bucket from the cached 26.3 client jar.
32x: Classic Faithful 32x Jappa's own lava_still / lava_flow / lava_bucket (credited in CREDITS.md).
Both recoloured by brightness onto vanilla soul fire's own cyan ramp, keeping the source's pixels and animation,
with soul particle faces (vanilla's at 16x, CF32J's at 32x) surfacing and fading through the animation.

Soul lava bubbles: our own lava_bubble particle frames (make_lava_bubble_textures.py) recoloured the same way.

Usage: python3 make_soulfire_lava_textures.py <CF32J zip or folder>
CF32J folder: anything holding assets/minecraft/textures/{block/lava_still.png(.mcmeta),block/lava_flow.png(.mcmeta),item/lava_bucket.png,particle/soul_0..1.png}
(the owner's copy, or raw files from github.com/ClassicFaithful/32x-Jappa branch java-latest).
"""
import glob
import io
import os
import sys
import zipfile
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
MOD = HERE.parent / "src" / "main" / "resources"
A16 = MOD / "assets" / "bubbas_world_tweaks" / "textures"
A32 = MOD / "resourcepacks" / "bubbas_world_tweaks_32x" / "assets" / "bubbas_world_tweaks" / "textures"

# Soul ramp: vanilla soul_fire_0's own colours, dark to light, plus one deeper teal for crust and shadow.
SOUL = [
	(0x07, 0x4a, 0x55),
	(0x01, 0x6e, 0x76),
	(0x01, 0x80, 0x85),
	(0x01, 0x98, 0x9d),
	(0x01, 0xb2, 0xb7),
	(0x12, 0xd5, 0xdb),
	(0x34, 0xe8, 0xee),
	(0x83, 0xfb, 0xff),
	(0xdb, 0xfe, 0xff),
]
# Where vanilla lava's brightness range lands on SOUL. Checked in OKLab: soul lava mean L 0.610 vs vanilla lava 0.617.
LAVA_LO, LAVA_HI = 1.0, 7.4
# Bubbles sit a little higher so they read like the orange ones on lava (mean L 0.626 vs 0.616).
BUBBLE_LO, BUBBLE_HI = 2.0, 7.6


def lum(c):
	return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def ramp(f):
	"""f in SOUL index units, linear blend between neighbours."""
	f = max(0.0, min(len(SOUL) - 1.0, f))
	i = min(int(f), len(SOUL) - 2)
	t = f - i
	return tuple(round(SOUL[i][k] + (SOUL[i + 1][k] - SOUL[i][k]) * t) for k in range(3))


class Source:
	def __init__(self, path):
		self.zip = zipfile.ZipFile(path) if zipfile.is_zipfile(path) else None
		self.dir = None if self.zip else Path(path)

	def read(self, rel):
		rel = "assets/minecraft/textures/" + rel
		if self.zip:
			return self.zip.read(rel)
		return (self.dir / rel).read_bytes()


def client_jar():
	hits = glob.glob(os.path.expanduser("~/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-clientonly-deobf/26.3/*.jar"))
	if not hits:
		sys.exit("no 26.3 client jar in ~/.gradle/caches/fabric-loom: run a gradle build first")
	return hits[0]


def recolour(img, pick=lambda c: True, lo_f=None, hi_f=None):
	"""Map picked pixels by brightness (1st-99th percentile of the picked set) onto lo_f..hi_f of SOUL (default LAVA_LO..LAVA_HI)."""
	lo_f = LAVA_LO if lo_f is None else lo_f
	hi_f = LAVA_HI if hi_f is None else hi_f
	img = img.convert("RGBA")
	px = img.load()
	w, h = img.size
	ls = sorted(lum(px[x, y]) for y in range(h) for x in range(w) if px[x, y][3] and pick(px[x, y]))
	lo, hi = ls[len(ls) // 100], ls[len(ls) * 99 // 100]
	out = img.copy()
	opx = out.load()
	for y in range(h):
		for x in range(w):
			c = px[x, y]
			if c[3] and pick(c):
				t = max(0.0, min(1.0, (lum(c) - lo) / max(1.0, hi - lo)))
				opx[x, y] = (*ramp(lo_f + t * (hi_f - lo_f)), c[3])
	return out


def is_lava(c):
	return c[0] - c[2] > 40


def soul_bubbles(folder):
	"""Our own lava_bubble_0..6 particle frames, recoloured together (one brightness range for all frames)."""
	frames = [Image.open(folder / f"lava_bubble_{i}.png").convert("RGBA") for i in range(7)]
	strip = Image.new("RGBA", (sum(f.width for f in frames), max(f.height for f in frames)), (0, 0, 0, 0))
	x = 0
	for f in frames:
		strip.paste(f, (x, 0))
		x += f.width
	strip = recolour(strip, lo_f=BUBBLE_LO, hi_f=BUBBLE_HI)
	out, x = [], 0
	for f in frames:
		out.append(strip.crop((x, 0, x + f.width, f.height)))
		x += f.width
	return out


# Souls in the lava: (particle pose, mirrored, centre in 16x tile px, the animation frame it surfaces at).
# Poses are vanilla soul particle frames 0-1 (front, turned), kept upright so they read as faces. Each soul
# is clearest at its frame and fades out over FADE frames either side, so mostly one shows at a time.
STILL_SOULS = [(0, False, (5, 6), 19), (1, True, (12, 13), 6)]
FLOW_SOULS = [(0, False, (8, 9), 0), (1, True, (23, 24), 8)]
FADE = 6
STRENGTH = 0.85


def soul_pixel(c):
	"""A soul particle pixel on the soul ramp: cyan wisps brightest, eye and mouth holes dark, the brown body a pale ghost."""
	lv = lum(c)
	if c[2] > c[0] + 40:
		return ramp(8.0), 0.9
	if lv < 60:
		return ramp(0.6), 0.85
	return ramp(5.4 + min(1.0, max(0.0, (lv - 80) / 100)) * 1.8), 0.75


def bake_souls(lava, souls_img, tile, souls, scale, pingpong):
	"""Blend souls into every animation frame of a lava strip; souls_img[i] is particle frame i at this scale."""
	out = lava.convert("RGBA").copy()
	px = out.load()
	n = out.height // tile
	for pose, mirrored, (cx, cy), at in souls:
		img = souls_img[pose].transpose(Image.Transpose.FLIP_LEFT_RIGHT) if mirrored else souls_img[pose]
		sp = img.load()
		half = img.width // 2
		for f in range(n):
			d = abs(f - at) if pingpong else min(abs(f - at), n - abs(f - at))
			k = STRENGTH * max(0.0, min(1.0, (FADE + 1 - d) / FADE))
			if k <= 0:
				continue
			for y in range(img.height):
				for x in range(img.width):
					c = sp[x, y]
					if c[3] < 128:
						continue
					tgt, w = soul_pixel(c)
					X = (cx * scale - half + x) % tile
					Y = f * tile + (cy * scale - half + y) % tile
					l = px[X, Y]
					px[X, Y] = tuple(round(l[i] + (tgt[i] - l[i]) * w * k) for i in range(3)) + (255,)
	return out


def save(img, path):
	path.parent.mkdir(parents=True, exist_ok=True)
	img.save(path)


def main():
	if len(sys.argv) < 2:
		sys.exit(__doc__)
	cf = Source(sys.argv[1])
	with zipfile.ZipFile(client_jar()) as z:
		van = lambda rel: Image.open(io.BytesIO(z.read("assets/minecraft/textures/" + rel)))
		vmeta = lambda rel: z.read("assets/minecraft/textures/" + rel).decode()
		for dest, src in ((A16, lambda r: van(r)), (A32, lambda r: Image.open(io.BytesIO(cf.read(r))))):
			meta = vmeta if dest is A16 else (lambda r: cf.read(r).decode())
			scale = 1 if dest is A16 else 2
			souls = [src(f"particle/soul_{i}.png").convert("RGBA") for i in range(2)]
			for kind, tile, layout, pingpong in (("still", 16, STILL_SOULS, True), ("flow", 32, FLOW_SOULS, False)):
				lava = recolour(src(f"block/lava_{kind}.png"))
				save(bake_souls(lava, souls, tile * scale, layout, scale, pingpong), dest / "block" / f"soulfire_lava_{kind}.png")
				(dest / "block" / f"soulfire_lava_{kind}.png.mcmeta").write_text(meta(f"block/lava_{kind}.png.mcmeta"))
			save(recolour(src("item/lava_bucket.png"), is_lava), dest / "item" / "soulfire_lava_bucket.png")
			for i, frame in enumerate(soul_bubbles(dest / "particle")):
				save(frame, dest / "particle" / f"soul_lava_bubble_{i}.png")
	print("wrote 16x + 32x soulfire lava still/flow/bucket and soul lava bubble frames")


if __name__ == "__main__":
	main()
