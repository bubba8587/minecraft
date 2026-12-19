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
	# violet stretches of the band
	"2c1f5e", "46307f", "6a4aa6", "9a7ad0", "c9b6ee",
	# teal stretches of the band
	"123a52", "1d5a74", "2f7f96", "5fa9bd", "a6dbe2",
	# pink glow pockets
	"8e2f72", "c04a92", "e47cb8",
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


# The galaxy's light and dust: NASA Goddard SVS "Deep Star Maps 2020" (svs.gsfc.nasa.gov/4851), the Milky Way
# glow in galactic coordinates rendered from Gaia DR2 (ESA/Gaia/DPAC), Hipparcos-2 and Tycho-2; CREDITS.md.
# Fetched once into build/refs (gitignored) and cached there as smoothed luminance, one map per size.
SOURCE_URL = ("https://assets.science.nasa.gov/content/dam/science/cds/svs/a000000/a004800/a004851/"
		"milkyway_2020_8k_gal.exr")
SOURCE_DIR = ROOT / "build" / "refs" / "nasa-svs-4851"
TONE_LO, TONE_HI = 0.0035, 0.07  # source luminance that maps to the void's edge (0) and to the dense band (1)
_maps = {}


def _blur(img, sigma):
	r = int(3 * sigma) + 1
	k = np.exp(-0.5 * (np.arange(-r, r + 1) / sigma) ** 2)
	k /= k.sum()
	out = np.zeros_like(img)
	for i, w in enumerate(k):
		out += w * np.roll(img, i - r, axis=1)
	padded = np.pad(out, ((r, r), (0, 0)), mode="edge")
	out = np.zeros_like(img)
	for i, w in enumerate(k):
		out += w * padded[i:i + img.shape[0]]
	return out


def prepare_source():
	"""The smoothed luminance maps (8k for 32x, 4k for 16x), built from the EXR on first run."""
	cache = {n: SOURCE_DIR / f"milkyway_lum_{n}.npy" for n in (FACE16, FACE32)}
	if all(c.exists() for c in cache.values()):
		return cache
	exr = SOURCE_DIR / "milkyway_2020_8k_gal.exr"
	if not exr.exists():
		import urllib.request
		SOURCE_DIR.mkdir(parents=True, exist_ok=True)
		print(f"fetching {SOURCE_URL}")
		urllib.request.urlretrieve(SOURCE_URL, exr)
	import OpenEXR  # pip install OpenEXR
	rgb = np.asarray(OpenEXR.File(str(exr)).channels()["RGB"].pixels, dtype=np.float32)
	lum = rgb @ np.array([0.2126, 0.7152, 0.0722], dtype=np.float32)
	del rgb
	np.save(cache[FACE32], _blur(lum, 1.5).astype(np.float32))
	half = lum.reshape(lum.shape[0] // 2, 2, lum.shape[1] // 2, 2).mean(axis=(1, 3))
	np.save(cache[FACE16], _blur(half, 1.0).astype(np.float32))
	return cache


MAP_SIZE = FACE16  # which map band_density samples (set by render_face)


def source_luminance(d):
	"""The galaxy's luminance in direction d: galactic latitude from NORMAL, longitude from CORE."""
	if MAP_SIZE not in _maps:
		_maps[MAP_SIZE] = np.load(SOURCE_DIR / f"milkyway_lum_{MAP_SIZE}.npy", mmap_mode="r")
	m = _maps[MAP_SIZE]
	h, w = m.shape
	lat = np.arcsin(np.clip(d @ NORMAL, -1, 1))
	lon = np.arctan2(d @ np.cross(NORMAL, CORE), d @ CORE)
	x = (0.5 - lon / (2 * np.pi)) * w - 0.5
	y = np.clip((0.5 - lat / np.pi) * h - 0.5, 0, h - 1.001)
	x0 = np.floor(x).astype(np.int64)
	y0 = np.floor(y).astype(np.int64)
	fx, fy = x - x0, y - y0
	x0 %= w
	x1 = (x0 + 1) % w
	top = m[y0, x0] * (1 - fx) + m[y0, x1] * fx
	bottom = m[y0 + 1, x0] * (1 - fx) + m[y0 + 1, x1] * fx
	return top * (1 - fy) + bottom * fy


def band_density(d):
	"""How much of the galaxy lies in direction d: 0 in the void, about 1 in the dense band, more at the core."""
	lum = np.maximum(source_luminance(d), 1e-6)
	t = np.log(lum / TONE_LO) / np.log(TONE_HI / TONE_LO)
	t = np.clip(t, 0, None) ** 1.15
	core_ang = np.arccos(np.clip(d @ CORE, -1, 1))
	core = 0.6 * np.exp(-(core_ang / 0.07) ** 2) * smoothstep(0.7, 1.3, t)
	return t, core


def sky_colour(d):
	density, core = band_density(d)
	n_violet = fbm(d * 2.4, 5, 41.0)
	n_magenta = fbm(d * 3.1, 5, 59.0)
	n_teal = fbm(d * 2.7, 5, 77.0)
	col = np.array([3, 4, 11.0]) + np.outer(fbm(d * 1.5, 3, 91.0), [9, 8, 26.0])
	# Nebulae gather near the galactic plane and glow brightest on the band's edges, following its dust
	near = 0.25 + 0.75 * np.exp(-(np.arcsin(np.clip(d @ NORMAL, -1, 1)) / 0.55) ** 2)
	edge = 0.35 + 1.1 * np.clip(density * (1.3 - density), 0, 0.42)
	glow = near * edge
	violet = (smoothstep(0.46, 0.8, n_violet) * glow)[:, None] * np.array([78, 38, 120.0])
	magenta = (smoothstep(0.56, 0.84, n_magenta) * smoothstep(0.4, 0.65, n_violet) * glow)[:, None] * np.array([130, 40, 110.0])
	teal = (smoothstep(0.56, 0.84, n_teal) * glow)[:, None] * np.array([22, 80, 92.0])
	col = col + violet + magenta + teal
	# The band's own colour changes by region: violet stretches, teal stretches, blue between them
	w_violet = smoothstep(0.58, 0.66, fbm(d * 1.3, 3, 131.0))
	w_teal = smoothstep(0.52, 0.60, fbm(d * 1.6, 3, 151.0)) * (1 - w_violet)
	w_blue = 1 - w_violet - w_teal
	mix = np.stack([w_blue, w_violet, w_teal], axis=1)
	band_rgb = mix @ np.array([[70, 88, 175.0], [100, 64, 172.0], [38, 106, 170.0]])
	dense_rgb = mix @ np.array([[205, 212, 245.0], [214, 194, 246.0], [182, 222, 246.0]])
	core_rgb = np.array([250, 238, 214.0])
	t = np.clip(density, 0, 1.8)[:, None]
	col = col + band_rgb * np.clip(t, 0, 1) + (dense_rgb - band_rgb) * np.clip(t - 0.75, 0, 1) * 1.0
	# Pink glow pockets in the band's brighter clumps
	pocket = smoothstep(0.56, 0.68, fbm(d * 6.0, 3, 171.0)) * smoothstep(0.35, 0.8, density[:, 0] if density.ndim > 1 else density)
	pocket = pocket * smoothstep(0.45, 0.6, fbm(d * 2.0, 2, 191.0)) * near
	col = col * (1 - 0.5 * pocket[:, None]) + pocket[:, None] * np.array([214, 60, 150.0]) * 0.8
	col = col + core_rgb * np.clip(t - 1.15, 0, 1) * 0.6 + core_rgb * np.clip(core, 0, 1)[:, None] * 0.4
	return np.clip(col, 0, 255)


_b4 = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]])
BAYER = (np.block([[4 * _b4, 4 * _b4 + 2], [4 * _b4 + 3, 4 * _b4 + 1]]) + 0.5) / 64 - 0.5  # 8x8
DITHER = 0.085  # Oklab lightness spread of the ordered dither, more than a palette step, so steps blend wide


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
	global DETAIL, MAP_SIZE
	face_size, face = job
	DETAIL = int(np.log2(face_size / 256))
	MAP_SIZE = face_size
	d = face_dirs(face, face_size)
	threshold = np.tile(BAYER, (face_size // 8, face_size // 8)).reshape(-1)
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
	prepare_source()
	atlas16, atlas32 = render_all([FACE16, FACE32])
	for path, atlas in ((OUT16, atlas16), (OUT32, atlas32)):
		save(path, atlas)
		print(f"{path.relative_to(ROOT)}: {atlas.shape[1]}x{atlas.shape[0]}, {path.stat().st_size // 1024} KiB")
	if args.preview:
		Image.fromarray(atlas16, "RGB").save(args.preview)


if __name__ == "__main__":
	main()
