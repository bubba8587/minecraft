#!/usr/bin/env python3
# dte:B16,C6
"""The Beginning's galaxy sky after Finality: a cube map, six faces in a 3x2 grid
(+X, -X, +Y / -Y, +Z, -Z), read by BeginningGalaxySky.

Each resolution is drawn natively from the same sky described by direction (galactic band, core, dust lanes,
nebulae, stars), then held to one pixel-art palette: 16x has 1024-texel faces, 32x has 2048-texel faces with
finer noise and its own star shapes. Nothing is scaled from one to the other (B16 textures16and32).
The galaxy's core stands where the dimension type puts the sun (east, SUN_ELEVATION up), so shader packs,
which light from the sun, light The Beginning from the core.

  python3 mods/bubbas_totems_artifacts/tools-local/make_beginning_sky.py [--preview out.png]
"""
import argparse
import os
from multiprocessing import Pool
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
FACE16 = 1024
FACE32 = 2048
# visual/sun_angle 310 in the_beginning.json: 40 degrees above the east horizon
SUN_ELEVATION = np.radians(40.0)
SUN = np.array([np.cos(SUN_ELEVATION), np.sin(SUN_ELEVATION), 0.0])

# The galactic plane (its normal) and the core's direction in it: the core is the sun's direction, and the band
# climbs from there over the sky to the south-west horizon.
CORE = SUN / np.linalg.norm(SUN)
NORMAL = np.cross(CORE, np.array([-0.6, 0.0, 0.8]))
NORMAL /= np.linalg.norm(NORMAL)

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


DETAIL = 0  # extra noise octaves for the size being drawn (set by render)


def fbm(p, octaves=5, offset=0.0):
	total, amp, norm = 0.0, 1.0, 0.0
	for o in range(octaves + DETAIL):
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


BAYER = (np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) + 0.5) / 16 - 0.5
DITHER = 0.035  # Oklab lightness spread of the ordered dither, about half a palette step


def quantize(rgb, threshold=None):
	lab = srgb_to_oklab(rgb)
	if threshold is not None:
		lab[:, 0] += DITHER * threshold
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


def star_field(face_size):
	"""Star directions with a brightness class (0 dim, 1 mid, 2 bright) and a colour pick, crowded toward the band.
	The same mid and bright stars at every size; the faint dust grows with the texel count."""
	rng = np.random.default_rng(2604)
	d = rng.normal(size=(60000, 3))
	d /= np.linalg.norm(d, axis=1, keepdims=True)
	density, _ = band_density(d)
	keep = rng.random(len(d)) < 0.10 + 0.55 * np.clip(density, 0, 1)
	d = d[keep]
	roll = rng.random(len(d))
	cls = np.where(roll < 0.035, 2, np.where(roll < 0.22, 1, 0))
	pick = rng.integers(0, 12, len(d))
	dust_rng = np.random.default_rng(2605 + face_size)
	dust = dust_rng.normal(size=(face_size * 120, 3))
	dust /= np.linalg.norm(dust, axis=1, keepdims=True)
	dust_density, _ = band_density(dust)
	dust = dust[dust_rng.random(len(dust)) < 0.08 + 0.7 * np.clip(dust_density, 0, 1) ** 1.5]
	d = np.concatenate([d, dust])
	cls = np.concatenate([cls, np.full(len(dust), -1)])
	pick = np.concatenate([pick, dust_rng.integers(0, 12, len(dust))])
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


def scaled(rgb, k):
	return tuple(int(c * k) for c in rgb)


def draw_stars(img, face, n, stars, fine):
	"""Pixel-art stars: dust single texels, mid stars a bright texel with a soft plus or square, bright stars
	a white core with four spikes fading out (longer at 32x) and a diagonal glow."""
	d, cls, pick = stars
	s, t = place(face, d)

	def put(x, y, rgb, over=False):
		if 0 <= x < n and 0 <= y < n and (over or int(img[y, x].sum()) < sum(rgb)):
			img[y, x] = rgb

	for k in np.nonzero(~np.isnan(s))[0]:
		x, y = min(int(s[k] * n), n - 1), min(int(t[k] * n), n - 1)
		p = int(pick[k])
		if cls[k] == -1:
			put(x, y, scaled(STAR_DIM[p % len(STAR_DIM)], 0.55 + 0.04 * p))
		elif cls[k] == 0:
			put(x, y, STAR_DIM[p % len(STAR_DIM)])
			if fine and p < 3:
				for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
					put(x + dx, y + dy, scaled(STAR_DIM[p % len(STAR_DIM)], 0.45))
		elif cls[k] == 1:
			rgb = STAR_MID[p % len(STAR_MID)]
			put(x, y, rgb)
			for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
				put(x + dx, y + dy, scaled(rgb, 0.55 if p < 5 else 0.35))
			if fine:
				for dx, dy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
					put(x + dx, y + dy, scaled(rgb, 0.25))
				if p < 4:
					for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
						put(x + dx, y + dy, scaled(rgb, 0.3))
		else:
			arm = (7 if p < 5 else 4) if fine else (4 if p < 5 else 3)
			tint = STAR_MID[p % len(STAR_MID)]
			for i in range(1, arm + 1):
				glow = scaled(tint, 0.9 * (1 - (i - 1) / arm) ** 1.4)
				for dx, dy in ((i, 0), (-i, 0), (0, i), (0, -i)):
					put(x + dx, y + dy, glow)
			for dx, dy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
				put(x + dx, y + dy, scaled(tint, 0.5))
			if fine:
				for dx, dy in ((2, 2), (-2, 2), (2, -2), (-2, -2)):
					put(x + dx, y + dy, scaled(tint, 0.2))
				for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
					put(x + dx, y + dy, STAR_BRIGHT, True)
			put(x, y, STAR_BRIGHT, True)


ROWS_PER_CHUNK = 128


def render_face(job):
	"""One face at one size: the sky by direction, held to the palette with an ordered dither, then the stars."""
	global DETAIL
	face_size, face = job
	DETAIL = int(np.log2(face_size / 256))
	d = face_dirs(face, face_size)
	threshold = np.tile(BAYER, (face_size // 4, face_size // 4)).reshape(-1)
	rgb = np.empty((face_size * face_size, 3), dtype=np.uint8)
	step = ROWS_PER_CHUNK * face_size
	for start in range(0, len(d), step):
		rgb[start:start + step] = quantize(sky_colour(d[start:start + step]), threshold[start:start + step])
	rgb = rgb.reshape(face_size, face_size, 3)
	draw_stars(rgb, face, face_size, star_field(face_size), face_size > FACE16)
	return rgb


def render_all(sizes):
	jobs = [(n, face) for n in sizes for face in range(6)]
	with Pool(min(len(jobs), os.cpu_count() or 1)) as pool:
		faces = pool.map(render_face, sorted(jobs, reverse=True))
	done = dict(zip(sorted(jobs, reverse=True), faces))
	atlases = []
	for n in sizes:
		atlas = np.zeros((n * 2, n * 3, 3), dtype=np.uint8)
		for face in range(6):
			col, row = face % 3, face // 3
			atlas[row * n:(row + 1) * n, col * n:(col + 1) * n] = done[(n, face)]
		atlases.append(atlas)
	return atlases


def save(path, atlas):
	"""An indexed PNG (the palette plus the star tints fit in 256 colours), which the game reads as RGBA."""
	img = Image.fromarray(atlas, "RGB")
	colours = img.getcolors(256)
	if colours is None:
		raise SystemExit(f"{path.name}: more than 256 colours")
	img = img.quantize(palette=_palette_image([c for _, c in colours]), dither=Image.Dither.NONE)
	path.parent.mkdir(parents=True, exist_ok=True)
	img.save(path, optimize=True)


def _palette_image(colours):
	pal = Image.new("P", (1, 1))
	flat = [v for c in colours for v in c]
	pal.putpalette(flat + flat[:3] * (256 - len(colours)))
	return pal


def main():
	ap = argparse.ArgumentParser()
	ap.add_argument("--preview", help="also write a contact sheet here: the same region of each size, side by side")
	args = ap.parse_args()
	atlas16, atlas32 = render_all([FACE16, FACE32])
	for path, atlas in ((OUT16, atlas16), (OUT32, atlas32)):
		save(path, atlas)
		print(f"{path.relative_to(ROOT)}: {atlas.shape[1]}x{atlas.shape[0]}, {path.stat().st_size // 1024} KiB")
	if args.preview:
		Image.fromarray(atlas16, "RGB").save(args.preview)


if __name__ == "__main__":
	main()
