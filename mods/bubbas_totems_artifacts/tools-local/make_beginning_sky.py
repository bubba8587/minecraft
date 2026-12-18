#!/usr/bin/env python3
# dte:B16,C6
"""The Beginning's galaxy sky after Finality: a cube map, six faces in a 3x2 grid
(+X, -X, +Y / -Y, +Z, -Z), read by BeginningGalaxySky.

Each resolution is drawn natively from the same sky described by direction (galactic band, core, dust lanes,
nebulae, stars), then held to one pixel-art palette: 16x has 256-texel faces, 32x has 512-texel faces with its
own finer star shapes. Nothing is scaled from one to the other (B16 textures16and32).

  python3 mods/bubbas_totems_artifacts/tools-local/make_beginning_sky.py [--preview out.png]
"""
import argparse
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
RES = ROOT / "mods" / "bubbas_totems_artifacts" / "src" / "main" / "resources"
OUT16 = RES / "assets" / "bubbas_totems_artifacts" / "textures" / "environment" / "beginning_galaxy.png"
OUT32 = (RES / "resourcepacks" / "bubbas_totems_artifacts_32x" / "assets" / "bubbas_totems_artifacts" / "textures"
		/ "environment" / "beginning_galaxy.png")

# Face frames (forward, right, up), right x up = forward; same order as BeginningGalaxySky.FACES
FACES = [
	((1, 0, 0), (0, 0, -1), (0, 1, 0)),
	((-1, 0, 0), (0, 0, 1), (0, 1, 0)),
	((0, 1, 0), (1, 0, 0), (0, 0, -1)),
	((0, -1, 0), (1, 0, 0), (0, 0, 1)),
	((0, 0, 1), (1, 0, 0), (0, 1, 0)),
	((0, 0, -1), (-1, 0, 0), (0, 1, 0)),
]
FACE16 = 256

# The galactic plane (its normal) and the core's direction in it: the band climbs from the north-east
# horizon over the sky to the south-west; the core stands well up in the north-east.
NORMAL = np.array([0.62, 0.28, 0.73])
NORMAL /= np.linalg.norm(NORMAL)
_core = np.array([0.55, 0.62, -0.45])
_core -= NORMAL * _core.dot(NORMAL)
CORE = _core / np.linalg.norm(_core)

PALETTE = [
	# void
	"03040b", "06071a", "0b0b24",
	# violet and magenta nebula
	"171033", "261649", "3b1f63", "552b7c", "4a1849", "6e2463", "9a3c7c",
	# teal nebula
	"0a2131", "103a4a", "1b5b66",
	# the band, faint to dense
	"161c45", "232f69", "38468e", "5463b1", "7787cf", "a3aee6", "cfd5f5",
	# the core
	"e9dcc4", "fbf0dc",
]
PAL = np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in PALETTE], dtype=np.float64)

STAR_DIM = [(98, 110, 160), (120, 112, 168), (90, 128, 150)]
STAR_MID = [(196, 206, 255), (255, 238, 214), (214, 222, 255), (255, 214, 196)]
STAR_BRIGHT = (255, 255, 255)


def srgb_to_oklab(rgb):
	c = rgb / 255.0
	lin = np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
	m1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929],
				[0.2119034982, 0.6806995451, 0.1073969566],
				[0.0883024619, 0.2817188376, 0.6299787005]])
	lms = np.cbrt(lin @ m1.T)
	m2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468],
				[1.9779984951, -2.4285922050, 0.4505937099],
				[0.0259040371, 0.7827717662, -0.8086757660]])
	return lms @ m2.T


PAL_LAB = srgb_to_oklab(PAL)

_rng = np.random.default_rng(1406)
PERM = np.concatenate([_rng.permutation(256)] * 2)


def value_noise(p):
	"""Smooth 3D value noise in [0, 1] at points p (N x 3)."""
	i = np.floor(p).astype(np.int64)
	f = p - i
	f = f * f * (3 - 2 * f)
	i &= 255

	def h(dx, dy, dz):
		return PERM[PERM[PERM[i[:, 0] + dx] + i[:, 1] + dy] + i[:, 2] + dz] / 255.0

	x00 = h(0, 0, 0) * (1 - f[:, 0]) + h(1, 0, 0) * f[:, 0]
	x10 = h(0, 1, 0) * (1 - f[:, 0]) + h(1, 1, 0) * f[:, 0]
	x01 = h(0, 0, 1) * (1 - f[:, 0]) + h(1, 0, 1) * f[:, 0]
	x11 = h(0, 1, 1) * (1 - f[:, 0]) + h(1, 1, 1) * f[:, 0]
	y0 = x00 * (1 - f[:, 1]) + x10 * f[:, 1]
	y1 = x01 * (1 - f[:, 1]) + x11 * f[:, 1]
	return y0 * (1 - f[:, 2]) + y1 * f[:, 2]


def fbm(p, octaves=5, offset=0.0):
	total, amp, norm = 0.0, 1.0, 0.0
	for o in range(octaves):
		total = total + amp * value_noise(p * (2 ** o) + offset + 17.3 * o)
		norm += amp
		amp *= 0.5
	return total / norm


def smoothstep(a, b, x):
	t = np.clip((x - a) / (b - a), 0, 1)
	return t * t * (3 - 2 * t)


def band_density(d):
	"""How much of the galaxy lies in direction d: 0 in the void, about 1 in the band, more at the core."""
	lat = np.arcsin(np.clip(d @ NORMAL, -1, 1))
	lat_w = lat + 0.10 * (fbm(d * 2.2, 4, 3.0) - 0.5)
	clumps = fbm(d * 5.0, 5, 11.0)
	band = np.exp(-(lat_w / 0.12) ** 2) * (0.25 + 0.9 * smoothstep(0.35, 0.8, clumps))
	halo = 0.24 * np.exp(-(lat_w / 0.42) ** 2) * (0.5 + 0.8 * fbm(d * 3.0, 4, 5.0))
	core_ang = np.arccos(np.clip(d @ CORE, -1, 1))
	core = 0.75 * np.exp(-(core_ang / 0.08) ** 2) + 0.3 * np.exp(-(core_ang / 0.28) ** 2)
	core *= np.exp(-(lat_w / 0.30) ** 2)
	lane_n = fbm(d * 7.0, 4, 23.0)
	lane = np.exp(-((lat_w - 0.025 * (lane_n - 0.5)) / 0.032) ** 2) * smoothstep(0.38, 0.62, lane_n)
	return (band + halo + core) * (1 - 0.8 * lane), core


def sky_colour(d):
	density, core = band_density(d)
	n_violet = fbm(d * 2.4, 5, 41.0)
	n_magenta = fbm(d * 3.1, 5, 59.0)
	n_teal = fbm(d * 2.7, 5, 77.0)
	col = np.array([3, 4, 11.0]) + np.outer(fbm(d * 1.5, 3, 91.0), [9, 8, 26.0])
	# Nebulae gather near the galactic plane and thin out into the void away from it
	near = 0.25 + 0.75 * np.exp(-(np.arcsin(np.clip(d @ NORMAL, -1, 1)) / 0.55) ** 2)
	violet = (smoothstep(0.54, 0.84, n_violet) * near)[:, None] * np.array([78, 38, 120.0])
	magenta = (smoothstep(0.64, 0.88, n_magenta) * smoothstep(0.4, 0.65, n_violet) * near)[:, None] * np.array([130, 40, 110.0])
	teal = (smoothstep(0.64, 0.88, n_teal) * near)[:, None] * np.array([22, 80, 92.0])
	col = col + violet + magenta + teal
	band_rgb = np.array([70, 88, 175.0])
	dense_rgb = np.array([205, 212, 245.0])
	core_rgb = np.array([250, 238, 214.0])
	t = np.clip(density, 0, 1.6)[:, None]
	col = col + band_rgb * np.clip(t, 0, 1) + (dense_rgb - band_rgb) * np.clip(t - 0.8, 0, 1) * 1.1
	col = col + core_rgb * np.clip(core, 0, 1)[:, None] * 0.45
	return np.clip(col, 0, 255)


def quantize(rgb):
	lab = srgb_to_oklab(rgb)
	out = np.empty_like(rgb)
	for start in range(0, len(lab), 262144):
		chunk = lab[start:start + 262144]
		dist = ((chunk[:, None, :] - PAL_LAB[None, :, :]) ** 2).sum(axis=2)
		out[start:start + 262144] = PAL[dist.argmin(axis=1)]
	return out


def face_dirs(face, n):
	f, r, u = (np.array(v, dtype=np.float64) for v in FACES[face])
	c = (np.arange(n) + 0.5) / n
	s, t = np.meshgrid(c, c)
	a = (2 * s - 1).reshape(-1, 1)
	b = (2 * t - 1).reshape(-1, 1)
	d = f + a * r - b * u
	return d / np.linalg.norm(d, axis=1, keepdims=True)


def star_field():
	"""Star directions with a brightness class (0 dim, 1 mid, 2 bright) and a colour pick, crowded toward the band."""
	rng = np.random.default_rng(2604)
	d = rng.normal(size=(60000, 3))
	d /= np.linalg.norm(d, axis=1, keepdims=True)
	density, _ = band_density(d)
	keep = rng.random(len(d)) < 0.10 + 0.55 * np.clip(density, 0, 1)
	d = d[keep]
	roll = rng.random(len(d))
	cls = np.where(roll < 0.035, 2, np.where(roll < 0.22, 1, 0))
	pick = rng.integers(0, 12, len(d))
	return d, cls, pick


def place(face, d):
	"""Texel coordinates in [0, 1) on `face` for directions whose major axis is that face, else NaN."""
	f, r, u = (np.array(v, dtype=np.float64) for v in FACES[face])
	df = d @ f
	ok = (df > 0) & (df >= np.abs(d).max(axis=1) - 1e-12)
	safe = np.where(ok, df, 1)
	s = np.where(ok, ((d @ r) / safe + 1) / 2, np.nan)
	t = np.where(ok, (1 - (d @ u) / safe) / 2, np.nan)
	return s, t


def draw_stars(img, face, n, stars, fine):
	d, cls, pick = stars
	s, t = place(face, d)

	def put(x, y, rgb, over=False):
		if 0 <= x < n and 0 <= y < n and (over or int(img[y, x].sum()) < sum(rgb)):
			img[y, x] = rgb

	for k in np.nonzero(~np.isnan(s))[0]:
		x, y = min(int(s[k] * n), n - 1), min(int(t[k] * n), n - 1)
		if cls[k] == 0:
			put(x, y, STAR_DIM[pick[k] % len(STAR_DIM)])
		elif cls[k] == 1:
			rgb = STAR_MID[pick[k] % len(STAR_MID)]
			put(x, y, rgb)
			if fine and pick[k] < 4:
				glow = tuple(int(c * 0.45) for c in rgb)
				for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
					put(x + dx, y + dy, glow)
		else:
			arm = (4 if pick[k] < 5 else 2) if fine else (2 if pick[k] < 5 else 1)
			tint = STAR_MID[pick[k] % len(STAR_MID)]
			for i in range(1, arm + 1):
				glow = tuple(int(c * (0.85 - 0.6 * (i - 1) / arm)) for c in tint)
				for dx, dy in ((i, 0), (-i, 0), (0, i), (0, -i)):
					put(x + dx, y + dy, glow)
			if fine:
				for dx, dy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
					put(x + dx, y + dy, tuple(int(c * 0.35) for c in tint))
			put(x, y, STAR_BRIGHT, True)


def render(face_size):
	fine = face_size > FACE16
	stars = star_field()
	atlas = np.zeros((face_size * 2, face_size * 3, 3), dtype=np.uint8)
	for face in range(6):
		d = face_dirs(face, face_size)
		rgb = quantize(sky_colour(d)).reshape(face_size, face_size, 3).astype(np.uint8)
		draw_stars(rgb, face, face_size, stars, fine)
		col, row = face % 3, face // 3
		atlas[row * face_size:(row + 1) * face_size, col * face_size:(col + 1) * face_size] = rgb
	return Image.fromarray(atlas, "RGB").convert("RGBA")


def main():
	ap = argparse.ArgumentParser()
	ap.add_argument("--preview", help="also write the 32x atlas over the 16x atlas here")
	args = ap.parse_args()
	img16 = render(FACE16)
	img32 = render(FACE16 * 2)
	for path, img in ((OUT16, img16), (OUT32, img32)):
		path.parent.mkdir(parents=True, exist_ok=True)
		img.save(path, optimize=True)
		print(f"{path.relative_to(ROOT)}: {img.width}x{img.height}, {path.stat().st_size // 1024} KiB")
	if args.preview:
		sheet = Image.new("RGBA", (img32.width, img32.height + img16.height), (0, 0, 0, 255))
		sheet.paste(img32, (0, 0))
		sheet.paste(img16, (0, img32.height))
		sheet.save(args.preview)


if __name__ == "__main__":
	main()
