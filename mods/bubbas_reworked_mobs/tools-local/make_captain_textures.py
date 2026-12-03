# dte:C1,B16
"""Wither Captain art (specs/wither-captain.md): Soulfire Blaze, Nether Star Shard, Captain's Helm (icon, worn layer,
horns). 16x textures are palette swaps of vanilla art or hand-placed grids. 32x twins: the same swaps on Faithful 32x's
blaze, netherite helmet and netherite worn layer (tools/faithful32.py); the shard, the icon's horns and the horn UV
texture drawn at 32x. No upscales (specs/textures.md).

Usage: python3 make_captain_textures.py [vanilla_textures_dir]
(default: build/mcsrc/<version>/vanilla/assets/minecraft/textures of the main checkout). Needs Pillow.
"""
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / "tools"))
import faithful32  # noqa: E402
import pixelart as pa  # noqa: E402

MOD = "bubbas_reworked_mobs"
RES = Path(__file__).resolve().parent.parent / "src/main/resources"
OUT16 = RES / f"assets/{MOD}/textures"
OUT32 = RES / f"resourcepacks/{MOD}_32x/assets/{MOD}/textures"


def vanilla_dir():
	if len(sys.argv) > 1:
		return Path(sys.argv[1])
	for base in (ROOT, Path("/home/user/minecraft")):
		hits = sorted((base / "build/mcsrc").glob("*/vanilla/assets/minecraft/textures"))
		if hits:
			return hits[-1]
	sys.exit("vanilla textures not found; pass the path")


def hx(s):
	return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def lum(c):
	return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


# --- palette swaps -------------------------------------------------------------------------------------------------

# Vanilla blaze ramp (dark to light) -> soul ramp: same OKLCh lightness per step, hue sweeping from the soul
# lantern's deep blue-violet (h 267) to soul fire cyan (h 198), chroma near vanilla's (see specs/wither-captain.md).
BLAZE_TO_SOUL = {
	"310e0b": "0f1934", "5f0201": "00305b", "6c3100": "004970", "8b3401": "015b7f", "ab7501": "0190ab",
	"d17800": "06a3b9", "fc9600": "11cad4", "fcb217": "0adce2", "ffd528": "14f6fc", "fff847": "5dfaff",
	"ffff84": "c8feff", "ffffff": "ffffff",
}

# Netherite ramp -> polished blackstone ramp (cooler, darker, blue-violet; blackstone's warm dark accent kept).
NETHERITE_TO_BLACKSTONE = {
	"0a0a0a": "09070a", "111111": "100c11", "171111": "130e14", "241f20": "1c1720", "322727": "28221f",
	"352d2d": "2b2629", "3f303b": "302b36", "473e3f": "36323d", "49393f": "393442", "4d494d": "3e3b48",
	"51444e": "43404c", "5d565d": "4f4c57", "766a76": "686572",
}
# Helm icon: a step lighter in the mids and highlights so it reads in a slot.
HELM_ICON_SWAP = {**NETHERITE_TO_BLACKSTONE, "4d494d": "494555", "51444e": "555162", "5d565d": "686478", "766a76": "878398"}


def swap(img, table, strict=False):
	table = {hx(k): hx(v) for k, v in table.items()}
	out = img.convert("RGBA").copy()
	px = out.load()
	for y in range(out.height):
		for x in range(out.width):
			r, g, b, a = px[x, y]
			if a == 0:
				continue
			if (r, g, b) not in table:
				if strict:
					sys.exit("Faithful 32x shade %02x%02x%02x has no mapping: add it to the table" % (r, g, b))
				nearest = min(table, key=lambda c: sum((c[i] - (r, g, b)[i]) ** 2 for i in range(3)))
				table[(r, g, b)] = table[nearest]
			px[x, y] = table[(r, g, b)] + (a,)
	return out


def grid_of(img, chars="abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"):
	"""An image as a pixelart grid + palette (chars assigned dark to light)."""
	img = img.convert("RGBA")
	cols = sorted({img.getpixel((x, y))[:3] for y in range(img.height) for x in range(img.width)
		if img.getpixel((x, y))[3]}, key=lum)
	key = {c: chars[i] for i, c in enumerate(cols)}
	grid = ["".join("." if img.getpixel((x, y))[3] == 0 else key[img.getpixel((x, y))[:3]]
		for x in range(img.width)) for y in range(img.height)]
	return grid, {v: k for k, v in key.items()}


def save(img, rel):
	p = OUT16 / rel
	p.parent.mkdir(parents=True, exist_ok=True)
	img.save(p)


def save32(img, rel):
	p = OUT32 / rel
	p.parent.mkdir(parents=True, exist_ok=True)
	img.save(p)


# --- Nether Star Shard (luminous crystal arm snapped from vanilla's Nether Star) ----------------------------------

STAR = {
	"l": "9cc2c4", "k": "c6dfe0", "j": "f4fbd8",
	"c": "648e90", "a": "88b2b4", "b": "b6d4d6", "e": "d8ebeb", "g": "edf7f7", "d": "fcffff",
	"f": "feffbe", "i": "f8f478", "h": "e8d41c",
}
# Sleek, tapered star arm pointing top-right with bright crystal ridge and glowing golden core fracture.
SHARD_POLY = [(14.0, 1.4), (14.4, 3.4), (10.2, 11.4), (8.4, 13.6), (6.6, 12.6), (5.0, 13.8), (3.0, 12.2), (2.4, 10.6), (7.6, 5.2)]
SHARD_RIDGE = ((13.8, 2.0), (5.8, 12.0))
SHARD_CORE = (5.6, 11.4)


def _inside(px_, py_, poly):
	hit = False
	for i in range(len(poly)):
		(x1, y1), (x2, y2) = poly[i], poly[(i + 1) % len(poly)]
		if (y1 > py_) != (y2 > py_) and px_ < x1 + (py_ - y1) * (x2 - x1) / (y2 - y1):
			hit = not hit
	return hit


def shard_grid(n=16):
	"""The shard as a grid at n x n (16 or 32): same polygon, ridge and core, one-pixel outline at either size."""
	k = n / 16
	poly = [(x * k, y * k) for x, y in SHARD_POLY]
	inside = [[_inside(x + 0.5, y + 0.5, poly) for x in range(n)] for y in range(n)]
	if n > 16:  # no lone pixels on the outline
		nb = lambda x, y: sum(0 <= x + ox < n and 0 <= y + oy < n and inside[y + oy][x + ox]
			for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
		inside = [[inside[y][x] and nb(x, y) >= 2 for x in range(n)] for y in range(n)]
	(rx1, ry1), (rx2, ry2) = ((x * k, y * k) for x, y in SHARD_RIDGE)
	corex, corey = SHARD_CORE[0] * k, SHARD_CORE[1] * k
	dx, dy = rx2 - rx1, ry2 - ry1
	ln = (dx * dx + dy * dy) ** 0.5
	rows = []
	for y in range(n):
		row = ""
		for x in range(n):
			if not inside[y][x]:
				row += "."
				continue
			cx, cy = x + 0.5, y + 0.5
			out = lambda ox, oy: not (0 <= x + ox < n and 0 <= y + oy < n and inside[y + oy][x + ox])
			side = ((cx - rx1) * dy - (cy - ry1) * dx) / ln / k
			core = ((cx - corex) ** 2 + (cy - corey) ** 2) ** 0.5 / k
			if out(0, -1) or out(-1, 0):
				ch = "a" if not (out(0, 1) or out(1, 0)) or side < 0 else "c"
			elif out(0, 1) or out(1, 0):
				ch = "c"
			elif core < 0.85:
				ch = "h"
			elif core < 1.55:
				ch = "i"
			elif core < 2.3:
				ch = "f"
			elif n > 16 and core < 2.75:
				ch = "j"
			elif abs(side) < 0.65 / k:
				ch = "d"
			elif side < 0:
				ch = "g" if n == 16 or side > -1.6 else "e"
			elif side < 1.1:
				ch = "e"
			elif n > 16 and side < 1.7:
				ch = "k"
			else:
				ch = "b"
			if n > 16 and ch in "gekb" and (out(0, -2) or out(-2, 0) or out(-1, -1)) and not (out(0, 2) or out(2, 0)):
				ch = "e" if ch in "gk" else ch
			if n > 16 and ch in "gekb" and (out(0, 2) or out(2, 0) or out(1, 1)):
				ch = "b" if ch != "b" else "l"
			row += ch
		rows.append(row)
	return rows


SHARD = shard_grid()


# --- Captain's Helm icon (polished blackstone netherite helmet with readable curved ash-tipped horns) ------------

def helm_icon(v):
	base = swap(Image.open(v / "item/netherite_helmet.png"), HELM_ICON_SWAP)
	g, pal = grid_of(base)
	g = ["." * 16] * 2 + g[:14]
	hp = {"H": "2a2530", "M": "4d495a", "L": "767285", "T": "aba7b8", "D": "17131c"}
	pal.update({k: hx(v) for k, v in hp.items()})
	horn = [
		"................",
		".DT.............",
		"DTL.............",
		"DLMD............",
		"DLMD............",
		"DLMMD...........",
		".DLMHD..........",
		"..DMHHD.........",
		"...DDD..........",
	]
	rows = [list(r) for r in g]
	for y, r in enumerate(horn):
		for x, ch in enumerate(r):
			if ch != ".":
				for hx_ in (x, 15 - x):
					if rows[y][hx_] == ".":
						rows[y][hx_] = ch
	return ["".join(r) for r in rows], pal


# Icon horn palette at 32x (dark to light): the 16x horn shades with one step between each pair.
HORN32_PAL = {
	"D": "17131c", "H": "2a2530", "h": "3b3644", "M": "4d495a", "m": "615d6f", "L": "767285", "l": "908c9f",
	"T": "aba7b8", "t": "c4c0cf",
}
# Left horn at 32x (the right is its mirror), drawn behind the helmet; same curve as the 16x horn.
HORN32 = [
	"................",
	"..DD............",
	".DtTD...........",
	".DtTD...........",
	"DtTlD...........",
	"DTlLD...........",
	"DTlLmD..........",
	"DlLmMD..........",
	"DlLmMD..........",
	"DlLmMhD.........",
	"DLLmMhD.........",
	".DLmMMhD........",
	".DLmMMhHD.......",
	"..DLmMhhHD......",
	"...DLmMhHHD.....",
	"....DDmMhHD.....",
	"......DDDD......",
]


def helm_icon32():
	"""Faithful 32x's netherite helmet on the same blackstone swap, moved down 4 rows, with the horns drawn at 32x."""
	src = faithful32.require_image("item/netherite_helmet.png")
	base = swap(src, HELM_ICON_SWAP, strict=True)
	out = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
	out.paste(base.crop((0, 0, 32, 28)), (0, 4))
	px = out.load()
	for y, row in enumerate(HORN32):
		for x, ch in enumerate(row):
			if ch == ".":
				continue
			for xx in (x, 31 - x):
				if px[xx, y][3] == 0:
					px[xx, y] = hx(HORN32_PAL[ch]) + (255,)
	return out


# --- Horn texture (UV layout for CaptainsHelmHorns, 16x16) -------------------------------------------------------

HORN_SEGMENTS = [  # (u, v, length w, height h, depth d, base colour)
	(0, 0, 3, 2, 2, "302b36"),
	(0, 4, 3, 2, 2, "3e3b48"),
	(0, 8, 3, 1, 1, "57545f"),
]


def horn_texture():
	img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
	px = img.load()
	for n, (u, v, w, h, d, col) in enumerate(HORN_SEGMENTS):
		c = hx(col)

		def put(x, y, k, s=n):
			wob = pa.hash01(x, y, 7 + s) - 0.5
			cc = pa.lighten(c, k + wob * 0.12) if k + wob * 0.12 > 0 else pa.darken(c, -(k + wob * 0.12))
			px[x, y] = cc + (255,)

		for x in range(u + d, u + d + w):  # top (lit) and bottom (shadow)
			for y in range(v, v + d):
				put(x, y, 0.22)
			for y in range(v, v + d):
				put(x + w, y, -0.35)
		for y in range(v + d, v + d + h):  # sides: tip end, front, root end, back
			t = (y - v - d) / max(1, h - 1) if h > 1 else 0.5
			k = 0.08 - 0.3 * t
			for x in range(u, u + d):
				put(x, y, k + 0.12)
			for x in range(u + d, u + d + w):
				put(x, y, k)
			for x in range(u + d + w, u + 2 * d + w):
				put(x, y, k - 0.1)
			for x in range(u + 2 * d + w, u + 2 * d + 2 * w):
				put(x, y, k - 0.05)
	return img


def horn_texture32():
	"""The horn UV layout drawn at 32x: the 16x face lighting, plus growth rings across the length, a lit top edge
	and a shadowed bottom edge on each long face, and slight grain."""
	img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
	px = img.load()
	for n, (u, v, w, h, d, col) in enumerate(HORN_SEGMENTS):
		c = hx(col)
		u, v, w, h, d = 2 * u, 2 * v, 2 * w, 2 * h, 2 * d

		def put(x, y, k, ring_x=None, s=n):
			k += (pa.hash01(x, y, 31 + s) - 0.5) * 0.06
			if ring_x is not None and (ring_x + s) % 3 == 2:
				k -= 0.09
			px[x, y] = (pa.lighten(c, k) if k > 0 else pa.darken(c, -k)) + (255,)

		for i, x in enumerate(range(u + d, u + d + w)):  # top (lit) and bottom (shadow) faces
			for y in range(v, v + d):
				put(x, y, 0.22 + (0.05 if y == v else 0), i)
				put(x + w, y, -0.35 - (0.05 if y == v + d - 1 else 0), i)
		for y in range(v + d, v + d + h):  # sides: tip end, front, root end, back
			t = (y - v - d) / max(1, h - 1)
			k = 0.08 - 0.3 * t
			edge = 0.06 if y == v + d else -0.06 if y == v + d + h - 1 else 0
			for x in range(u, u + d):
				put(x, y, k + 0.12 + edge)
			for i, x in enumerate(range(u + d, u + d + w)):
				put(x, y, k + edge, i)
			for x in range(u + d + w, u + 2 * d + w):
				put(x, y, k - 0.1 + edge)
			for i, x in enumerate(range(u + 2 * d + w, u + 2 * d + 2 * w)):
				put(x, y, k - 0.05 + edge, i)
	return img



def main():
	v = vanilla_dir()

	blaze = swap(Image.open(v / "entity/blaze/blaze.png"), BLAZE_TO_SOUL)
	save(blaze, "entity/soulfire_blaze.png")
	import make_captain_egg_texture as egg
	import make_soulfire_textures as sf
	cf_blaze = sf.faithful32_open("entity/blaze/blaze.png")
	if cf_blaze is None:
		print("Faithful 32x not found: kept the committed 32x Soulfire Blaze")
	else:
		save32(egg.to_soul(cf_blaze, egg.soul_ramp()), "entity/soulfire_blaze.png")

	worn = swap(Image.open(v / "entity/equipment/humanoid/netherite.png"), NETHERITE_TO_BLACKSTONE)
	save(worn, "entity/equipment/humanoid/captains_helm.png")
	worn32 = swap(faithful32.require_image("entity/equipment/humanoid/netherite.png"), NETHERITE_TO_BLACKSTONE, strict=True)
	save32(worn32, "entity/equipment/humanoid/captains_helm.png")

	star = {k: hx(c) for k, c in STAR.items()}
	save(pa.render(SHARD, star), "item/nether_star_shard.png")
	save32(pa.render(shard_grid(32), star), "item/nether_star_shard.png")

	grid, pal = helm_icon(v)
	save(pa.render(grid, pal), "item/captains_helm.png")
	save32(helm_icon32(), "item/captains_helm.png")

	horns = horn_texture()
	save(horns, "entity/captains_helm_horns.png")
	save32(horn_texture32(), "entity/captains_helm_horns.png")


if __name__ == "__main__":
	main()
