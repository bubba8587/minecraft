#!/usr/bin/env python3
# dte:C8,B16
"""Soulfire Lava art: still, flow, bucket (16x + 32x) and the Soul Bubble entity texture and model.

16x: vanilla lava_still / lava_flow / lava_bucket from the cached 26.3 client jar.
32x: Classic Faithful 32x Jappa's own lava_still / lava_flow / lava_bucket (credited in CREDITS.md).
Both recoloured by brightness onto vanilla soul fire's own cyan ramp, keeping the source's pixels and animation.

The Soul Bubble is a stepped octagonal dome; this script lays out its boxes, paints both texture sizes, and
prints the Java box list for SoulBubbleModel.createBodyLayer (--java).

Usage: python3 make_soulfire_lava_textures.py <CF32J zip or folder> [--java]
CF32J folder: anything holding assets/minecraft/textures/{block/lava_still.png(.mcmeta),block/lava_flow.png(.mcmeta),item/lava_bucket.png}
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
# Where vanilla lava's brightness range lands on SOUL: crust starts at index 1, hottest highlights reach the top.
LAVA_LO, LAVA_HI = 1.0, 7.4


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


def recolour(img, pick=lambda c: True):
	"""Map picked pixels by brightness (1st-99th percentile of the picked set) onto LAVA_LO..LAVA_HI of SOUL."""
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
				opx[x, y] = (*ramp(LAVA_LO + t * (LAVA_HI - LAVA_LO)), c[3])
	return out


def is_lava(c):
	return c[0] - c[2] > 40


# --- Soul Bubble: stepped octagonal dome. Layers (top y, bottom y, outer half-width, corner notch), model px, y down.
LAYERS = [(0, 2, 6, 2), (2, 4, 9, 3), (4, 11, 11, 3), (11, 14, 9, 3), (14, 16, 6, 2)]


def bubble_boxes():
	"""(x0, y0, z0, w, h, d) per box: a centre square plus four side slabs per layer, none overlapping."""
	out = []
	for y0, y1, r, n in LAYERS:
		h = y1 - y0
		c = r - n
		out.append((-c, y0, -c, 2 * c, h, 2 * c))
		out.append((c, y0, -c, n, h, 2 * c))
		out.append((-r, y0, -c, n, h, 2 * c))
		out.append((-c, y0, c, 2 * c, h, n))
		out.append((-c, y0, -r, 2 * c, h, n))
	return out


def pack(boxes, width=128):
	"""Shelf-pack each box's UV footprint (2d+2w by d+h); returns texOffs per box and the texture height."""
	u = v = row = 0
	offs = []
	for (_, _, _, w, h, d) in boxes:
		fw, fh = 2 * d + 2 * w, d + h
		if u + fw > width:
			u, v, row = 0, v + row, 0
		offs.append((u, v))
		u += fw
		row = max(row, fh)
	height = 1
	while height < v + row:
		height *= 2
	return offs, height


def hashf(*k):
	x = 0x9E3779B9
	for a in k:
		x = ((x ^ (int(a) & 0xFFFFFFFF)) * 0x85EBCA6B) & 0xFFFFFFFF
		x ^= x >> 13
	return (x & 0xFFFF) / 65535.0


def paint_bubble(scale, boxes, offs, tw, th):
	img = Image.new("RGBA", (tw * scale, th * scale), (0, 0, 0, 0))
	px = img.load()
	levels = 9 if scale == 2 else 7

	def put(tu, tv, f, wx, wy, wz):
		# grain: 16x a 1-step dither, 32x half that so gradients stay clean
		f += (hashf(wx * 2, wy * 2, wz * 2) - 0.5) * (0.9 if scale == 1 else 0.5)
		f = round(f * (levels - 1) / 8.0) * 8.0 / (levels - 1)
		px[tu, tv] = (*ramp(f), 255)

	for (x0, y0, z0, w, h, d), (u, v) in zip(boxes, offs):
		U, V, s = u * scale, v * scale, scale
		for i in range(w * s):
			for j in range(d * s):
				x, z = x0 + (i + 0.5) / s, z0 + (j + 0.5) / s
				# top: bright, hot spot up and to one side, cooler toward the rim
				spot = ((x + 2.5) ** 2 + (z + 2.5) ** 2) ** 0.5
				rim = (x * x + z * z) ** 0.5 / 11.0
				put(U + d * s + i, V + j, 6.7 - 0.4 * spot ** 0.85 + (1.5 if spot < 2.2 else 0) - 1.0 * rim - 0.25 * y0, x, y0, z)
				# bottom: dark underside, a little light bleeding in at the rim
				put(U + (d + w) * s + i, V + j, 0.2 + 1.4 * rim, x, y0 + h, z)
		for k in range(h * s):
			y = y0 + (k + 0.5) / s
			height = 1.0 - y / 16.0  # 1 at the crown, 0 at the base
			edge = 0.8 if k < s else 0.0  # lit top row per band
			base = 0.6 + 5.9 * height ** 1.3 + edge
			faces = [(0, d), (d, w), (d + w, d), (2 * d + w, w)]
			light = [0.2, 0.8, -0.2, -0.8]  # baked light from one side: the bubble renders self-lit, no game shading
			for fi, (fu, fw) in enumerate(faces):
				base_f = base + light[fi]
				for i in range(fw * s):
					a = (i + 0.5) / s
					streak = 0.9 if hashf(fi, x0, z0, int(a)) > 0.86 and height > 0.3 else 0.0  # rising wisp flecks
					put(U + fu * s + i, V + d * s + k, base_f + streak, x0 + a, y, z0 + fi)
	return img


def java(boxes, offs, th):
	lines = []
	for n, ((x0, y0, z0, w, h, d), (u, v)) in enumerate(zip(boxes, offs)):
		lines.append(f"\t\troot.addOrReplaceChild(\"b{n}\", CubeListBuilder.create().texOffs({u}, {v})"
				f".addBox({x0}.0F, {y0}.0F, {z0}.0F, {w}.0F, {h}.0F, {d}.0F), PartPose.ZERO);")
	lines.append(f"\t\treturn LayerDefinition.create(mesh, 128, {th});")
	return "\n".join(lines)


def save(img, path):
	path.parent.mkdir(parents=True, exist_ok=True)
	img.save(path)


def main():
	args = [a for a in sys.argv[1:] if not a.startswith("--")]
	boxes = bubble_boxes()
	offs, th = pack(boxes)
	if "--java" in sys.argv:
		print(java(boxes, offs, th))
		return
	if not args:
		sys.exit(__doc__)
	cf = Source(args[0])
	with zipfile.ZipFile(client_jar()) as z:
		van = lambda rel: Image.open(io.BytesIO(z.read("assets/minecraft/textures/" + rel)))
		vmeta = lambda rel: z.read("assets/minecraft/textures/" + rel).decode()
		for dest, src in ((A16, lambda r: van(r)), (A32, lambda r: Image.open(io.BytesIO(cf.read(r))))):
			meta = vmeta if dest is A16 else (lambda r: cf.read(r).decode())
			for kind in ("still", "flow"):
				save(recolour(src(f"block/lava_{kind}.png")), dest / "block" / f"soulfire_lava_{kind}.png")
				(dest / "block" / f"soulfire_lava_{kind}.png.mcmeta").write_text(meta(f"block/lava_{kind}.png.mcmeta"))
			save(recolour(src("item/lava_bucket.png"), is_lava), dest / "item" / "soulfire_lava_bucket.png")
	save(paint_bubble(1, boxes, offs, 128, th), A16 / "entity" / "soul_bubble.png")
	save(paint_bubble(2, boxes, offs, 128, th), A32 / "entity" / "soul_bubble.png")
	print("wrote 16x + 32x soulfire lava still/flow/bucket and soul_bubble")


if __name__ == "__main__":
	main()
