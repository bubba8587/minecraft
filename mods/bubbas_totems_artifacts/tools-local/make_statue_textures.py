#!/usr/bin/env python3
# dte:C6,B16
"""Totem statues — icon-compiled multi-depth 3D voxel idols on a sleek 1px polished deepslate baseplate.

Every solid pixel of each totem's held icon (tools/warding-textures.py, tools/totems-textures.py,
and vanilla 16x / Faithful 32x totem_of_undying.png for Undying) is assigned a sculpted
3D depth profile (rounded head/torso, recessed dark hoods/visors, proud multi-layer chest emblems,
swept wings, arched curling horns, 360-degree royal crowns on End/Clear Skies/North Wind) and greedily
meshed into disjoint axis-aligned voxel boxes with zero z-fighting by construction.

Outputs per statue:
  - 16x: 32x32 texture atlas (exact 16 px/block) + 16x compiled block model JSON
  - 32x: 64x64 texture atlas (exact 32 px/block) + 32x compiled 0.5-unit sculpted block model JSON

  python3 mods/bubbas_totems_artifacts/tools-local/make_statue_textures.py [--vanilla <jar-dir-or-png>] [--faithful32 <zip-dir-or-png>]
      [--textures [--only NAME ...]]
"""
import argparse
import importlib.util
import json
import math
import os
import random
import sys
import zipfile
import zlib
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent.parent
sys.path.insert(0, str(ROOT / "tools"))
import faithful32  # noqa: E402
from pixelart import check, render, rgba  # noqa: E402

RES = HERE.parent / "src/main/resources"
MOD = "bubbas_totems_artifacts"


def _load_tool(name, path):
	spec = importlib.util.spec_from_file_location(name, path)
	mod = importlib.util.module_from_spec(spec)
	spec.loader.exec_module(mod)
	return mod


TT = _load_tool("totems_textures", ROOT / "tools" / "totems-textures.py")
WT = _load_tool("warding_textures", ROOT / "tools" / "warding-textures.py")

# Polished deepslate baseplate ramp (vanilla block/polished_deepslate.png).
DEEP = {"0": (36, 36, 36), "1": (45, 45, 45), "2": (56, 55, 55), "3": (65, 65, 65), "4": (75, 76, 79),
	"5": (88, 88, 88), "6": (110, 110, 110)}

PLINTH = check([
	"6655555554" + "455554",
	"4240424042" + "544455",
	"2111111110" + "455545",
	"6666666664" + "545554",
	"6" + "66555554" + "3" + "455455",
	"5" + "65333342" + "3" + "554545",
	"5" + "63444432" + "3" + "545554",
	"5" + "63455432" + "3" + "455455",
	"5" + "63455432" + "3" + "554545",
	"5" + "63444432" + "3" + "545554",
	"5" + "64333322" + "3" + "455455",
	"5" + "42222221" + "2" + "554545",
	"4222222221" + "545554",
	"54444443" + "45455455",
	"5455454545455455",
	"4545545454545545",
])
# 32x plinth, drawn at 32x: rows 0..1 upper tier side, 4..5 lower tier side, 8..23 x 0..19 the two tier tops
# (lower tier rim, upper tier with its carved recess), the rest polished deepslate filler.
PLINTH_32 = check([
	"56666665666666666654333333333334",
	"45554555545555455543333444333334",
	"44224400442244004422644555444336",
	"21111111111111111100445555554434",
	"55565555555565555554634555534444",
	"44434443444344434443433444555555",
	"21111111111111111110433334455555",
	"11111111111111111111544334445555",
	"66666666666666666644534433344555",
	"56666666666666666653555433334555",
	"56655555655555555433554433345555",
	"56552222222222244323536333343355",
	"56552333333333344323333333455555",
	"56552344444444344323433333455553",
	"56542346555544344323333333455553",
	"56552345655544344323333333435555",
	"56552345555444344323333333455555",
	"56552345544444344323363333444444",
	"56552344444444343323443333333333",
	"56552333333333333323444433444444",
	"56554444444444444323444444464555",
	"55422222222222222213344434445555",
	"54222222222222222113434444444555",
	"42222222222222222221333454334465",
	"55555555555434555433333454333454",
	"55555555555445555544434433333355",
	"44355544445555553555544433333455",
	"33455444445535555555553333333556",
	"36455554434555555555654444334555",
	"44445535434455545535555555545355",
	"65445555433444444444435555555446",
	"55535555434454434444444455555444",
], 32)


def face(uv, tex, **extra):
	return {"uv": [round(v, 4) for v in uv], "texture": tex, **extra}


def box(frm, to, faces, **extra):
	return {"from": [round(v, 4) for v in frm], "to": [round(v, 4) for v in to], **extra, "faces": faces}


def _baseplate(P, hi=False):
	"""Sleek 1px polished deepslate baseplate (y=0..1) freeing 15 full vertical units for the idol."""
	side4 = lambda uv, ew: {**{d: face(uv, P) for d in ("north", "south")}, **{d: face(ew, P) for d in ("east", "west")}}
	if hi:
		return [
			box([3.0, 0.0, 4.0], [13.0, 0.5, 12.0], {**side4([0, 2, 10, 3], [1, 2, 9, 3]), "up": face([0, 4, 10, 12], P),
				"down": face([0, 4, 10, 12], P, cullface="down")}),
			box([3.5, 0.5, 4.5], [12.5, 1.0, 11.5], {**side4([0.5, 0, 9.5, 1], [1.5, 0, 8.5, 1]), "up": face([0.5, 4.5, 9.5, 11.5], P)}),
		]
	return [
		box([3.0, 0.0, 4.0], [13.0, 1.0, 12.0], {**side4([0, 0, 10, 2], [1, 0, 9, 2]), "up": face([0, 4, 10, 12], P),
			"down": face([0, 4, 10, 12], P, cullface="down")}),
	]


# --- Atlas layout: 64x64 (16x) / 128x128 (32x), in 16x pixels --------------------------------------
#   (0,0)-(16,16)   front elevation from the held icon (outline stripped, edges dilated)
#   (16,0)-(32,16)  back elevation, mirrored so south-face UVs run u0 < u1
#   16x16 slots     one per swatch, tiled full with its own pattern, so every mip level of a slot
#                   averages only its own colours (no neighbouring swatch bleeding into faces seen edge-on)
ATLAS = 64
UVPX = 16 / ATLAS  # UV units per 16x pixel
BACK_U = 16 * UVPX
SLOT = 16
SLOTS = {"body": (32, 0), "dark": (48, 0), "trim": (0, 16), "accent": (16, 16), "bright": (32, 16), "extra": (48, 16),
	"head_top": (0, 32), "crown_top": (16, 32), "flame": (32, 32)}
TILE_SIZE = {"body": (4, 4), "dark": (4, 4), "trim": (4, 4), "accent": (4, 4), "bright": (4, 4), "extra": (4, 4),
	"head_top": (6, 6), "crown_top": (6, 6), "flame": (8, 4)}
TILE_RECTS = {k: (x, y, x + TILE_SIZE[k][0], y + TILE_SIZE[k][1]) for k, (x, y) in SLOTS.items()}
OLD_TILE_RECTS = {  # the 32x32 layout before slots, for converting committed atlases
	"body": (0, 16, 4, 20), "dark": (4, 16, 8, 20), "trim": (8, 16, 12, 20), "accent": (12, 16, 16, 20),
	"bright": (0, 20, 4, 24), "extra": (4, 20, 8, 24), "head_top": (16, 16, 22, 22), "crown_top": (22, 16, 28, 22),
	"flame": (16, 24, 24, 28),
}


def compose_atlas(front, back, tiles, scale, bg):
	"""The slotted atlas from its pieces on a bg-coloured sheet: front and back elevations, and each swatch tile
	repeated over its slot (the flame tile once, on transparency)."""
	atlas = Image.new("RGBA", (ATLAS * scale, ATLAS * scale), bg)
	atlas.paste(front, (0, 0))
	atlas.paste(back, (16 * scale, 0))
	for name, tile in tiles.items():
		sx, sy = SLOTS[name]
		if name == "flame":
			atlas.paste(Image.new("RGBA", (SLOT * scale, SLOT * scale), (0, 0, 0, 0)), (sx * scale, sy * scale))
			atlas.paste(tile, (sx * scale, sy * scale))
			continue
		for oy in range(0, SLOT * scale, tile.height):
			for ox in range(0, SLOT * scale, tile.width):
				atlas.paste(tile.crop((0, 0, min(tile.width, SLOT * scale - ox), min(tile.height, SLOT * scale - oy))),
					((sx * scale) + ox, (sy * scale) + oy))
	return atlas


def relayout(old, scale):
	"""A committed 32x32 / 64x64 atlas moved into the slotted layout, pixel for pixel."""
	s = scale
	front = old.crop((0, 0, 16 * s, 16 * s))
	back = old.crop((16 * s, 0, 32 * s, 16 * s))
	tiles = {}
	for name, (u0, v0, u1, v1) in OLD_TILE_RECTS.items():
		tile = old.crop((u0 * s, v0 * s, u1 * s, v1 * s))
		if name == "flame" or tile.getextrema()[3][1] > 0:
			tiles[name] = tile
	return compose_atlas(front, back, tiles, scale, old.getpixel((1 * s, 17 * s)))


def _tile_uv(tile_name):
	u0, v0, u1, v1 = TILE_RECTS[tile_name]
	return [u0 * UVPX, v0 * UVPX, u1 * UVPX, v1 * UVPX]


UV_SHRINK = 0.1  # vanilla ItemModelGenerator's inset for one-texel extruded edges
TILE_INSET = 0.02  # UV inset of swatch crops, so their edges never sample the next swatch in the atlas


def _tile_crop(tile_name, u, w, v, h):
	"""The w x h piece of a swatch tile at model position (u, v), 1:1 texel density, anchored to the model so
	neighbouring faces continue the same pattern (a piece that would cross the tile's edge is pulled inside)."""
	u0, v0, u1, v1 = TILE_RECTS[tile_name]
	tw, th = u1 - u0, v1 - v0
	if w > tw + 1e-6 or h > th + 1e-6:
		raise SystemExit(f"{w}x{h} face is bigger than the {tile_name} tile: split it")
	ou = min(u % tw, tw - w)
	ov = min(v % th, th - h)
	e = TILE_INSET
	return [(u0 + ou) * UVPX + e, (v0 + ov) * UVPX + e, (u0 + ou + w) * UVPX - e, (v0 + ov + h) * UVPX - e]


def _chunks(a0, a1, size):
	"""[a0, a1) cut at every multiple of size."""
	out, a = [], a0
	while a < a1 - 1e-6:
		b = min((a // size + 1) * size, a1)
		out.append((a, b))
		a = b
	return out


def _shrink(uv, axis):
	"""Inset a one-texel UV strip on its narrow axis (0 = u, 1 = v), so it never samples the next texel."""
	uv = list(uv)
	i, j = (0, 2) if axis == 0 else (1, 3)
	d = (uv[j] - uv[i]) * UV_SHRINK
	uv[i], uv[j] = uv[i] + d, uv[j] - d
	return uv


def _solid_mask(grid, outline_chars):
	"""Return HxW bool grid of solid idol pixels (excludes '.' and outer background-touching silhouette outline)."""
	H, W = len(grid), len(grid[0])
	mask = [[False] * W for _ in range(H)]
	for y in range(H):
		for x in range(W):
			ch = grid[y][x]
			if ch == ".":
				continue
			if ch in outline_chars:
				touch_bg = any(
					nx < 0 or nx >= W or ny < 0 or ny >= H or grid[ny][nx] == "."
					for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))
				)
				if touch_bg:
					continue
			mask[y][x] = True
	return mask


def _ground_shift(grid, outline_chars, target_bot):
	mask = _solid_mask(grid, outline_chars)
	ys = [y for y, row in enumerate(mask) for v in row if v]
	return target_bot - (max(ys) + 1)


def _shift_grid(grid, dy):
	if dy == 0:
		return [list(r) for r in grid]
	H, W = len(grid), len(grid[0])
	out = [["."] * W for _ in range(H)]
	for y in range(H):
		ny = y + dy
		if 0 <= ny < H:
			out[ny] = list(grid[y])
	return out


def _dilate_rgba(img, solid_mask, passes=4):
	W, H = img.size
	px = img.load()
	known = [row[:] for row in solid_mask]
	for _ in range(passes):
		nxt = [row[:] for row in known]
		updates = []
		for y in range(H):
			for x in range(W):
				if known[y][x]:
					continue
				for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1),
						(x - 1, y - 1), (x + 1, y - 1), (x - 1, y + 1), (x + 1, y + 1)):
					if 0 <= nx < W and 0 <= ny < H and known[ny][nx]:
						updates.append((x, y, px[nx, ny]))
						nxt[y][x] = True
						break
		for x, y, col in updates:
			px[x, y] = col
		known = nxt
	return img


def _render_swatch(w, h, ramp, pal, scale, seed, grain=True):
	img = Image.new("RGBA", (w * scale, h * scale), (0, 0, 0, 255))
	px = img.load()
	rnd = random.Random(seed)
	W, H = w * scale, h * scale
	n = len(ramp)
	for y in range(H):
		for x in range(W):
			edge_tl = (x < scale or y < scale)
			edge_br = (x >= W - scale or y >= H - scale)
			idx = n // 2
			if edge_tl and not edge_br:
				idx = min(n - 1, idx + 1)
			elif edge_br and not edge_tl:
				idx = max(0, idx - 1)
			elif grain and not edge_tl and not edge_br:
				idx = max(0, min(n - 1, idx + rnd.choice((0, 0, 0, 0, 0, 1, -1))))
			px[x, y] = rgba(pal[ramp[idx]])
	return img


def _make_back_quad(grid, mask, pal, back_cfg, scale, seed):
	"""Clean sculpted back elevation (horizontally mirrored so south-face UVs always have u0 < u1)."""
	H, W = len(grid), len(grid[0])
	img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
	px = img.load()
	rnd = random.Random(seed)
	body_ramp = back_cfg["body_ramp"]
	keep_chars = set(back_cfg.get("keep_chars", ""))
	back_replace = back_cfg.get("back_replace", {})
	keep_y_max = back_cfg.get("keep_y_max", 0)
	keep_y_min = back_cfg.get("keep_y_min", 99)
	keep_wings = back_cfg.get("keep_wings", False)
	belt_y0, belt_y1 = back_cfg.get("belt_rows", (99, 99))
	belt_ch = back_cfg.get("belt_ch", "1")
	n = len(body_ramp)
	clump = [[rnd.choice((0, 0, 0, 0, 0, 0, 0, 1, -1)) for _ in range(16)] for _ in range(16)]
	for y in range(H):
		gy = y // scale
		for x in range(W):
			if not mask[y][x]:
				continue
			gx = x // scale
			ch = back_replace.get(grid[y][x], grid[y][x])
			in_keep_zone = (gy < keep_y_max) or (gy >= keep_y_min) or (keep_wings and (gx < 5 or gx >= 11))
			if ch in keep_chars and in_keep_zone:
				col = pal[ch]
			elif belt_y0 * scale <= y < belt_y1 * scale:
				col = pal[belt_ch]
			else:
				edge_l = (x < scale or not mask[y][x - scale])
				edge_r = (x >= W - scale or not mask[y][x + scale])
				edge_t = (y < scale or not mask[y - scale][x])
				edge_b = (y >= H - scale or not mask[y + scale][x])
				idx = n // 2
				if edge_t or edge_l:
					idx = min(n - 1, idx + 1)
				if edge_b or edge_r:
					idx = max(0, idx - 1)
				if not (edge_l or edge_r or edge_t or edge_b):
					if gx in (7, 8) and gy >= 8:
						idx = max(0, idx - 1)
					idx = max(0, min(n - 1, idx + clump[gy][gx]))
				col = pal[body_ramp[idx]]
			px[W - 1 - x, y] = rgba(col)
	mirrored_mask = [[mask[y][W - 1 - x] for x in range(W)] for y in range(H)]
	return _dilate_rgba(img, mirrored_mask, passes=4)


def _seeking_needle_draw(img, scale, dy):
	"""Paint Seeking's crisp compass needle (frame 04) onto Quadrant TL."""
	centre = TT.dial_centre(TT.SEEKING)
	cx, cy = centre[0] * scale, centre[1] * scale + dy
	px = img.load()
	H, W = img.size[1], img.size[0]
	angle = 2 * math.pi * 4 / 16
	dx_v, dy_v = math.sin(angle), -math.cos(angle)
	reach = 2.0 * scale

	def put(t, colour):
		x = int(math.floor(cx + dx_v * t))
		y = int(math.floor(cy + dy_v * t))
		sy = y - dy
		if 0 <= x < W and 0 <= y < H and 0 <= sy // scale < 16 and TT.SEEKING[sy // scale][x // scale] == "y":
			px[x, y] = rgba(colour)

	for i in range(1, 40):
		put(-reach * 0.5 * i / 40, TT.NEEDLE_DARK)
	for i in range(0, 60):
		put(reach * i / 60, TT.NEEDLE_RED)


# --- External Vanilla 16x & Faithful 32x Loader for Totem of Undying ----------------------------------

def _load_vanilla_undying(vanilla_path=None):
	"""Load vanilla 16x assets/minecraft/textures/item/totem_of_undying.png from path or Gradle Loom cache."""
	candidates = []
	if vanilla_path:
		p = Path(vanilla_path)
		if p.is_file() and p.suffix == ".png":
			return Image.open(p).convert("RGBA")
		if p.is_dir():
			c = p / "assets/minecraft/textures/item/totem_of_undying.png"
			if c.is_file():
				return Image.open(c).convert("RGBA")
		candidates.append(p)
	candidates.extend(sorted(Path.home().glob(".gradle/caches/fabric-loom/**/minecraft-*.jar"), reverse=True))
	for jar in candidates:
		if jar.is_file() and jar.suffix in (".jar", ".zip"):
			try:
				with zipfile.ZipFile(jar) as zf:
					if "assets/minecraft/textures/item/totem_of_undying.png" in zf.namelist():
						with zf.open("assets/minecraft/textures/item/totem_of_undying.png") as f:
							return Image.open(f).convert("RGBA")
			except Exception:
				pass
	return None


def _load_faithful32_undying(f32_path=None):
	"""Load Faithful 32x item/totem_of_undying.png: a 32x PNG, or a zip/folder of the pack, else tools/faithful32.py."""
	if f32_path:
		p = Path(f32_path)
		if p.is_file() and p.suffix == ".png":
			return Image.open(p).convert("RGBA")
		os.environ["FAITHFUL32"] = str(p)
	return faithful32.open_image("item/totem_of_undying.png")


def _rgba_to_undying_grid(img):
	"""Classify a vanilla/Faithful 32x totem_of_undying RGBA sprite into semantic chars + exact RGBA lookup."""
	W, H = img.size
	px = img.load()
	grid = []
	for y in range(H):
		row = []
		for x in range(W):
			r, g, b, a = px[x, y]
			if a < 128:
				row.append(".")
			elif g > r + 15 and g > b + 15:
				row.append("g")  # emerald eye
			elif r < 175 and g < 115:
				row.append("o")  # dark bronze outline
			elif r > 245 and g > 240:
				row.append("6")
			elif r > 228 and g > 205:
				row.append("5")
			elif r > 200 and g > 158:
				row.append("4")
			elif r > 175:
				row.append("3")
			else:
				row.append("2")
		grid.append("".join(row))
	return grid


# --- Icon-Driven Multi-Depth 3D Voxel Compiler -------------------------------------------------------

def _round_depth(dx, center_half, edge_half, outer_thresh=2.6):
	"""Smooth cylindrical 3D half-depth profile from horizontal distance |col - 8.0|."""
	if dx <= outer_thresh - 1.0:
		return center_half
	if dx <= outer_thresh:
		return round((center_half + edge_half) * 0.5, 2)
	return edge_half


def _classify_cell(name, c, y, ch):
	"""Assign (z0, z1, side_mat, top_mat, light, relief) for a solid pixel at icon center (c, y)."""
	dx = abs(c - 8.0)

	def std_body_depth():
		if y < 3.0:
			hd = _round_depth(dx, 2.0, 1.5, 2.0)
			return (8.0 - hd, 8.0 + hd)
		if y < 8.0:
			hd = _round_depth(dx, 2.3, 1.8, 2.8)
			return (8.0 - hd, 8.0 + hd)
		if y < 9.0:
			return (6.3, 9.7)
		hd = _round_depth(dx, 3.0, 2.4, 2.6)
		return (8.0 - hd, 8.0 + hd)

	if name == "warding":
		if y >= 13.0 and ch in "abcd":
			return None
		if y >= 9.0:
			if ch == "0":
				return (6.2, 11.0, "dark", "dark", 0, None)
			if ch in "abcd" and dx < 2.5 and y < 12.2:
				return (6.2, 11.0, "dark", "dark", 0, (5.95, "bright", 15))
			hd = _round_depth(dx, 3.1, 2.5, 2.6)
			return (8.0 - hd, 8.0 + hd, "body", "head_top", 0, None)
		if y >= 8.0:
			return (6.3, 9.7, "dark", "dark", 0, None)
		if dx > 3.0:
			hd = 1.6 if dx < 4.5 else 1.2
			return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 3.5 <= y <= 7.8 and dx < 2.5 and ch in "abcd":
			rz = 4.65 if ch in "cd" else 4.95
			return (z0, z1, "body", "body", 0, (rz, "bright", 12))
		return (z0, z1, "body", "body", 0, None)

	if name == "keeping":
		if y >= 9.0:
			hd = _round_depth(dx, 3.0, 2.4, 2.6)
			z0, z1 = 8.0 - hd, 8.0 + hd
			if y >= 12.8 and ch in "abcd":
				return (z0, z1, "body", "head_top", 0, (z0 - 0.25, "trim", 0))
			return (z0, z1, "body", "head_top", 0, None)
		if y >= 8.0:
			return (6.3, 9.7, "dark", "dark", 0, None)
		if 3.5 <= y <= 7.8 and dx >= 2.8:
			return (4.9, 9.4, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 3.8 <= y <= 7.5 and dx < 2.8 and ch in "abcd":
			return (z0, z1, "body", "body", 0, (4.45, "trim", 0))
		if 4.5 <= y <= 6.2 and dx < 1.0 and ch == "1":
			return (z0, z1, "body", "body", 0, (4.7, "dark", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "gathering":
		if dx > 3.0:
			hd = 1.4 if dx < 5.0 else 1.1
			return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)
		if y >= 9.0:
			hd = _round_depth(dx, 3.0, 2.4, 2.6)
			z0, z1 = 8.0 - hd, 8.0 + hd
			if y >= 12.8 and ch in "pqe":
				return (z0, z1, "body", "head_top", 0, (z0 - 0.25, "trim", 0))
			return (z0, z1, "body", "head_top", 0, None)
		if y >= 8.0:
			return (6.4, 9.6, "dark", "dark", 0, None)
		z0, z1 = std_body_depth()
		if 3.8 <= y <= 7.6 and dx < 2.5 and ch in "pqe":
			return (z0, z1, "body", "body", 0, (4.65, "trim", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "fortification":
		if y >= 9.0:
			hd = _round_depth(dx, 3.1, 2.5, 2.6)
			z0, z1 = 8.0 - hd, 8.0 + hd
			if 10.5 <= y <= 12.9 and ch in "efg":
				return (5.8, z1, "dark", "dark", 0, (5.5, "bright", 12))
			if 10.5 <= y <= 12.9 and ch == "1" and dx < 2.5:
				return (5.8, z1, "dark", "dark", 0, None)
			if y >= 12.0 and ch in "atuv":
				return (z0, z1, "trim", "crown_top", 0, (z0 - 0.2, "trim", 0))
			return (z0, z1, "body", "crown_top", 0, None)
		if y >= 8.0:
			return (6.3, 9.7, "dark", "dark", 0, None)
		if dx > 3.0:
			hd = 2.3 if y >= 5.5 else 1.8
			return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 2.8 <= y <= 7.8 and dx < 2.8:
			if ch in "atuv":
				return (z0, z1, "body", "body", 0, (4.45, "trim", 0))
			if ch in "rsS":
				return (z0, z1, "body", "body", 0, (4.7, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "growth":
		if y >= 12.0:
			hd = _round_depth(dx, 3.5, 2.6, 3.6)
			z0, z1 = 8.0 - hd, 8.0 + hd
			if ch in "Kky":
				return (z0 + 1.0, z1, "trim", "crown_top", 0, (z0 - 0.25, "accent", 0))
			return (z0, z1, "trim", "crown_top", 0, None)
		if y >= 9.0:
			hd = _round_depth(dx, 2.9, 2.3, 2.5)
			return (8.0 - hd, 8.0 + hd, "body", "head_top", 0, None)
		if y >= 8.0:
			return (6.3, 9.7, "dark", "dark", 0, None)
		if y >= 5.0 and dx > 3.0:
			hd = 1.2 if dx < 4.8 else 0.9
			return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 3.8 <= y <= 8.0 and dx < 2.5 and ch in "Llmn":
			return (z0, z1, "body", "body", 0, (4.8, "trim", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "seeking":
		if y >= 9.0:
			hd = _round_depth(dx, 3.0, 2.4, 2.6)
			z0, z1 = 8.0 - hd, 8.0 + hd
			if ch == "0":
				return (6.2, z1, "dark", "dark", 0, None)
			if 10.0 <= y <= 12.5 and dx < 2.5 and ch in "bcd":
				return (6.2, z1, "dark", "dark", 0, (5.95, "trim", 12))
			if y >= 12.6 and ch in "abcd":
				return (z0, z1, "trim", "head_top", 0, (z0 - 0.15, "trim", 0))
			return (z0, z1, "body", "head_top", 0, None)
		if y >= 8.0:
			return (6.3, 9.7, "dark", "dark", 0, None)
		if dx > 3.2:
			hd = 2.0
			return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 2.2 <= y <= 8.2 and dx < 3.2:
			if ch in "abcd":
				return (z0, z1, "body", "body", 0, (4.5, "trim", 0))
			if ch in "yw":
				return (z0, z1, "body", "body", 0, (4.8, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "beginning":
		if y >= 12.0:
			hd = _round_depth(dx, 3.5, 2.7, 3.6)
			return (8.0 - hd, 8.0 + hd, "trim", "crown_top", 0, None)
		if y >= 9.0:
			hd = _round_depth(dx, 3.0, 2.4, 2.5)
			z0, z1 = 8.0 - hd, 8.0 + hd
			if ch in "XZ":
				return (z0, z1, "body", "head_top", 0, (z0 - 0.2, "bright", 12))
			return (z0, z1, "body", "head_top", 0, None)
		if y >= 8.0:
			return (6.3, 9.7, "dark", "dark", 0, None)
		if dx > 3.0:
			return (5.8, 10.2, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 3.0 <= y <= 7.6 and dx < 2.6:
			if ch in "ghHG":
				return (z0, z1, "body", "body", 0, (4.55, "trim", 0))
			if ch in "dD":
				return (z0, z1, "body", "body", 0, (4.85, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "end":
		if y >= 13.0:
			return (4.9, 6.5, "trim", "crown_top", 0, None)
		if y >= 12.0:
			hd = _round_depth(dx, 3.1, 2.6, 2.8)
			return (8.0 - hd, 8.0 + hd, "trim", "crown_top", 0, None)
		if y >= 9.0:
			hd = _round_depth(dx, 3.0, 2.4, 2.5)
			z0, z1 = 8.0 - hd, 8.0 + hd
			if ch in "mM":
				return (z0, z1, "accent", "head_top", 0, (z0 - 0.2, "extra", 12))
			return (z0, z1, "accent", "head_top", 0, None)
		if y >= 8.0:
			return (6.4, 9.6, "dark", "dark", 0, None)
		if dx > 3.0:
			return (6.7, 9.3, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 4.0 <= y <= 7.8 and dx < 2.5 and ch in "tTw":
			rz = 4.5 if ch in "Tw" else 4.8
			return (z0, z1, "body", "body", 0, (rz, "bright", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "herding":
		if y >= 9.0 and ch in "hHK":
			if y >= 12.8:
				return (6.0, 8.8, "accent", "accent", 0, None)
			if y >= 10.8:
				return (5.4, 7.8, "accent", "accent", 0, None)
			return (4.8, 6.8, "accent", "accent", 0, None)
		if y >= 13.0:
			hd = _round_depth(dx, 3.2, 2.6, 2.6)
			return (8.0 - hd, 8.0 + hd, "trim", "crown_top", 0, None)
		if y >= 9.0:
			hd = _round_depth(dx, 2.9, 2.4, 2.2)
			return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)
		if y >= 8.0:
			return (6.3, 9.7, "dark", "dark", 0, None)
		if dx > 3.0:
			hd = 1.9 if dx < 4.5 else 1.5
			return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 3.8 <= y <= 8.6 and dx < 2.6 and ch in "abBc":
			rz = 4.5 if y < 6.0 else 4.75
			return (z0, z1, "body", "body", 0, (rz, "bright", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "clear_skies":
		if y >= 13.0:
			return (4.9, 6.5, "trim", "crown_top", 0, None)
		if y >= 12.0:
			hd = _round_depth(dx, 3.1, 2.6, 2.8)
			return (8.0 - hd, 8.0 + hd, "trim", "crown_top", 0, None)
		if y >= 9.0:
			hd = _round_depth(dx, 2.9, 2.4, 2.5)
			return (8.0 - hd, 8.0 + hd, "body", "head_top", 0, None)
		if y >= 8.0:
			return (6.4, 9.6, "dark", "dark", 0, None)
		if dx > 3.0:
			hd = 1.1 if dx < 5.0 else 0.75
			mat = "trim" if ch in "AyY" else "body"
			return (8.0 - hd, 8.0 + hd, mat, mat, 0, None)
		z0, z1 = std_body_depth()
		if 3.8 <= y <= 8.2 and dx < 2.8:
			if ch in "AyY":
				return (z0, z1, "body", "body", 0, (4.55, "trim", 0))
			if ch in "ksS":
				return (z0, z1, "body", "body", 0, (4.8, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "north_wind":
		if dx > 3.3 and y < 12.2:
			hd = 1.0 if dx < 5.2 else 0.7
			mat = "trim" if ch in "iI" else "body"
			return (8.0 - hd, 8.0 + hd, mat, mat, 0, None)
		if y >= 13.0:
			return (4.9, 6.5, "trim", "crown_top", 0, None)
		if y >= 12.0:
			hd = _round_depth(dx, 3.1, 2.6, 2.8)
			return (8.0 - hd, 8.0 + hd, "trim", "crown_top", 0, None)
		if y >= 9.0:
			hd = _round_depth(dx, 2.9, 2.4, 2.5)
			return (8.0 - hd, 8.0 + hd, "body", "head_top", 0, None)
		if y >= 8.0:
			return (6.4, 9.6, "dark", "dark", 0, None)
		z0, z1 = std_body_depth()
		if 3.5 <= y <= 8.2 and dx < 2.8:
			if ch in "fF":
				return (z0, z1, "body", "body", 0, (4.55, "bright", 0))
			if ch in "bm":
				return (z0, z1, "body", "body", 0, (4.85, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "undying":
		# Compiled directly from vanilla 16x / Faithful 32x totem_of_undying.png!
		# Swept-back golden Vex-style wings (dx > 3.0) step smoothly backward in Z as dx increases.
		if dx > 3.0:
			if dx < 4.2:
				return (7.1, 8.9, "trim", "trim", 0, None)
			if dx < 5.3:
				return (7.7, 9.5, "trim", "trim", 0, None)
			return (8.3, 10.0, "trim", "trim", 0, None)
		# Chunky golden illager head (y >= 8.0) with protruding 3D illager nose & 3D emerald eyes!
		if y >= 8.0:
			hd = _round_depth(dx, 3.2, 2.7, 2.6)
			z0, z1 = 8.0 - hd, 8.0 + hd
			if dx < 1.0 and 8.0 <= y <= 11.0:
				return (z0, z1, "body", "head_top", 0, (z0 - 1.0, "body", 0))
			if ch == "g":
				return (z0, z1, "body", "head_top", 0, (z0 - 0.2, "accent", 0))
			return (z0, z1, "body", "head_top", 0, None)
		# Folded golden chest/arms (y = 4.0..8.0) with lower tip of illager nose at y=7.0..8.0!
		if y >= 4.0:
			hd = _round_depth(dx, 2.5, 2.0, 2.5)
			z0, z1 = 8.0 - hd, 8.0 + hd
			if dx < 1.0 and y >= 7.0:
				return (z0, z1, "body", "body", 0, (3.8, "body", 0))
			return (z0, z1, "body", "body", 0, (z0 - 0.5, "trim", 0))
		# Tapered lower golden robe foot (y = 1.0..4.0).
		hd = _round_depth(dx, 2.1, 1.7, 2.0)
		return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)

	z0, z1 = std_body_depth()
	return (z0, z1, "body", "body", 0, None)


def _greedy_rects(key_grid):
	"""Merge an HxW grid of hashable keys (or None) into disjoint maximal (r0, c0, r1, c1, key) rectangles."""
	H, W = len(key_grid), len(key_grid[0])
	used = [[False] * W for _ in range(H)]
	rects = []
	for r in range(H):
		for c in range(W):
			key = key_grid[r][c]
			if key is None or used[r][c]:
				continue
			c1 = c + 1
			while c1 < W and not used[r][c1] and key_grid[r][c1] == key:
				c1 += 1
			r1 = r + 1
			while r1 < H:
				if all(not used[r1][cc] and key_grid[r1][cc] == key for cc in range(c, c1)):
					r1 += 1
				else:
					break
			for rr in range(r, r1):
				for cc in range(c, c1):
					used[rr][cc] = True
			rects.append((r, c, r1, c1, key))
	return rects


def _add_wraparound_crown(el, name, hi):
	"""Complete 360-degree wraparound crowns (back + side spires/rays/icicles) on End, Clear Skies, North Wind.
	Every back/side point sits strictly behind the front icon silhouette (preserving 100.0% front IoU and 0 z-fighting).
	"""
	F = "#figure"

	def spire(x0, x1, y0, y1, z0, z1):
		w, h, dz, v = x1 - x0, y1 - y0, z1 - z0, 16.0 - y1
		el.append(box([x0, y0, z0], [x1, y1, z1], {
			"north": face(_tile_crop("trim", x0, w, v, h), F), "south": face(_tile_crop("trim", x0, w, v, h), F),
			"east": face(_tile_crop("trim", z0, dz, v, h), F), "west": face(_tile_crop("trim", z0, dz, v, h), F),
			"up": face(_tile_crop("crown_top", x0, w, z0, dz), F)}))

	# Back centre spire: the front centre spire's shape, on the band's back edge (z 11..12).
	if hi:
		spire(7.0, 9.0, 13.0, 14.5, 11.0, 12.0)
		spire(7.5, 8.5, 14.5, 15.5, 11.0, 12.0)
	else:
		spire(7.0, 9.0, 13.0, 15.0, 11.0, 12.0)

	# Back corner spires (z 11..12) and side spires (z 7..9) on the band's outer columns.
	for lx0, lx1, tx0, tx1 in ((4.0, 5.0, 4.0, 4.5), (11.0, 12.0, 11.5, 12.0)):
		for z0, z1 in ((11.0, 12.0), (7.0, 9.0)):
			spire(lx0, lx1, 13.0, 14.0, z0, z1)
			if hi:
				spire(tx0, tx1, 14.0, 14.5, z0, z1)


def _add_halo_ring(el, main_keys, step):
	"""The Unending's halo as a ring: the icon gives its front bar; the back bar and the two side bars close it round
	the head's footprint, on whole pixels, in the halo's gold swatches."""
	F = "#figure"
	halo = DEPTH_PLANS["unending"]["parts"]["halo"]
	cells = [(r, c) for r, row in enumerate(main_keys) for c, k in enumerate(row) if k == halo]
	if not cells:
		return
	x0, x1 = 16.0 - (max(c for _, c in cells) + 1) * step, 16.0 - min(c for _, c in cells) * step
	y0, y1 = 16.0 - (max(r for r, _ in cells) + 1) * step, 16.0 - min(r for r, _ in cells) * step

	def bar(bx0, bx1, z0, z1, sides):
		h, v = y1 - y0, 16.0 - y1
		tw = TILE_SIZE["trim"][0]
		for xa, xb in _chunks(bx0, bx1, tw):
			for za, zb in _chunks(z0, z1, tw):
				faces = {"up": face(_tile_crop("crown_top", xa, xb - xa, za, zb - za), F),
					"down": face(_tile_crop("trim", xa, xb - xa, za, zb - za), F)}
				for d, outer in (("north", za == z0), ("south", zb == z1), ("east", xb == bx1), ("west", xa == bx0)):
					if d in sides and outer:
						u, w = (xa, xb - xa) if d in ("north", "south") else (za, zb - za)
						faces[d] = face(_tile_crop("trim", u, w, v, h), F)
				el.append(box([xa, y0, za], [xb, y1, zb], faces))

	bar(x0, x1, 10.0, 11.0, ("north", "south", "east", "west"))
	bar(x0, x0 + 1.0, 6.0, 10.0, ("east", "west"))
	bar(x1 - 1.0, x1, 6.0, 10.0, ("east", "west"))


def _undying_mask(shifted, outline_chars, scale):
	"""Solid mask for Undying; at 16x keeps the upper wing ridge (row 8) so wings aren't 1px thin."""
	mask = _solid_mask(shifted, outline_chars)
	if scale == 1:
		for c in (2, 3, 4, 11, 12, 13):
			if shifted[8][c] != ".":
				mask[8][c] = True
	return mask


def _texel_uv(c0, c1, r0, r1, step):
	"""Front-elevation UV of cells c0..c1 x r0..r1 (c1 < c0 mirrors it)."""
	return [c0 * step * UVPX, r0 * step * UVPX, c1 * step * UVPX, r1 * step * UVPX]


def _back_texel_uv(c, r0, r1, step):
	"""Back-elevation UV of column c, rows r0..r1."""
	x0 = 16.0 - (c + 1) * step
	return [BACK_U + x0 * UVPX, r0 * step * UVPX, BACK_U + (x0 + step) * UVPX, r1 * step * UVPX]


def _body_walls(keys, step, eps=1e-4, relief=False):
	"""The body's side, top and bottom walls, only where they show: a full wall in the side or top swatch where
	the neighbour cell is empty; where the neighbour is shallower or deeper, just the step, coloured by the edge pixel
	it extrudes from (front or back). Neighbouring walls with the same depth and colouring merge into one quad."""
	H, W = len(keys), len(keys[0])
	F = "#figure"
	runs = {}
	dirs = {"east": (0, -1), "west": (0, 1), "up": (-1, 0), "down": (1, 0)}
	for r in range(H):
		for c in range(W):
			k = keys[r][c]
			if k is None:
				continue
			z0, z1, side_mat, top_mat, light = k
			for d, (dr, dc) in dirs.items():
				nr, nc = r + dr, c + dc
				n = keys[nr][nc] if 0 <= nr < H and 0 <= nc < W else None
				if relief:
					segs = [(z0, n[0] if n and n[0] < z1 else z1, ("front",))] if n is None or z0 < n[0] - eps else []
				elif n is None:
					segs = [(z0, z1, ("mat", top_mat if d == "up" else side_mat))]
				else:
					segs = []
					if z0 < n[0] - eps:
						segs.append((z0, n[0], ("front",)))
					if n[1] < z1 - eps:
						segs.append((n[1], z1, ("back",)))
				for za, zb, kind in segs:
					line = c if d in ("east", "west") else r
					along = r if d in ("east", "west") else c
					runs.setdefault((d, line, za, zb, kind, light if kind[0] == "front" else 0), []).append(along)
	out = []
	for (d, line, za, zb, kind, light), alongs in sorted(runs.items(), key=lambda kv: repr(kv[0])):
		alongs.sort()
		start = prev = alongs[0]
		for a in alongs[1:] + [None]:
			if a is not None and a == prev + 1:
				prev = a
				continue
			out.extend(_wall(d, line, start, prev + 1, za, zb, kind, light, step, F))
			if a is not None:
				start = prev = a
	return out


def _wall(d, line, a0, a1, za, zb, kind, light, step, F):
	"""A flat wall facing d, on column line (east/west, rows a0..a1) or row line (up/down, columns a0..a1): a step
	extrudes its edge texel (inset like vanilla's item edges); a full wall tiles its swatch at 1:1 texel density."""
	extra = {"light_emission": light} if light else {}
	if d in ("east", "west"):
		c, r0, r1 = line, a0, a1
		x = 16.0 - c * step if d == "east" else 16.0 - (c + 1) * step
		y0, y1 = 16.0 - r1 * step, 16.0 - r0 * step
		if kind[0] != "mat":
			uv = _texel_uv(c, c + 1, r0, r1, step) if kind[0] == "front" else _back_texel_uv(c, r0, r1, step)
			return [box([x, y0, za], [x, y1, zb], {d: face(_shrink(uv, 0), F)}, **extra)]
		tu0, tv0, tu1, tv1 = TILE_RECTS[kind[1]]
		return [box([x, 16.0 - vb, zc], [x, 16.0 - va, zd], {d: face(_tile_crop(kind[1], zc, zd - zc, va, vb - va), F)}, **extra)
			for zc, zd in _chunks(za, zb, tu1 - tu0) for va, vb in _chunks(16.0 - y1, 16.0 - y0, tv1 - tv0)]
	r, c0, c1 = line, a0, a1
	y = 16.0 - r * step if d == "up" else 16.0 - (r + 1) * step
	x0, x1 = 16.0 - c1 * step, 16.0 - c0 * step
	if kind[0] != "mat":
		if kind[0] == "front":
			uv = _texel_uv(c1, c0, r, r + 1, step)
		else:
			uv = [BACK_U + x0 * UVPX, r * step * UVPX, BACK_U + x1 * UVPX, (r + 1) * step * UVPX]
		return [box([x0, y, za], [x1, y, zb], {d: face(_shrink(uv, 1), F)}, **extra)]
	tu0, tv0, tu1, tv1 = TILE_RECTS[kind[1]]
	return [box([xa, y, zc], [xb, y, zd], {d: face(_tile_crop(kind[1], xa, xb - xa, zc, zd - zc), F)}, **extra)
		for xa, xb in _chunks(x0, x1, tu1 - tu0) for zc, zd in _chunks(za, zb, tv1 - tv0)]


# --- Depth plans: each statue's parts, designed by hand ------------------------------------------------
# parts: name -> (front z, back z, side swatch, top swatch, light[, host]); whole pixels, front is low z. A hosted
# part is a surface detail: its cells take the host's depth and walls, and only stand proud of it by the difference.
# regions: (part, (row0, row1), (col0, col1), chars or None) in 16x icon pixels (rows from the top after the
# ground shift, cols from the left); a cell takes the last region its centre falls in whose chars (if given)
# include its own; anything unmatched is "body". The same plan drives the 16x and 32x models.
DEPTH_PLANS = {
	"keeping": {
		"parts": {
			"body":  (5, 11, "body", "body", 0),
			"head":  (5, 11, "body", "head_top", 0),
			"brow":  (4, 11, "trim", "trim", 0, "head"),
			"neck":  (6, 10, "dark", "dark", 0),
			"arm":   (4, 10, "body", "body", 0),
			"chest": (3, 9, "trim", "trim", 0),
			"lock":  (4, 9, "dark", "dark", 0),
			"skirt": (6, 10, "body", "body", 0),
		},
		"regions": [
			("head", (1, 7), (0, 16), None),
			("brow", (2, 3), (0, 16), "abcd"),
			("neck", (7, 8), (0, 16), None),
			("arm", (8.5, 12), (0, 5.5), None),
			("arm", (8.5, 12), (10.6, 16), None),
			("chest", (8.5, 12), (5.5, 10.6), "abcd"),
			("lock", (8.5, 12), (7, 9), "1"),
			("skirt", (14, 16), (0, 16), None),
		],
	},
	"warding": {
		"parts": {
			"body":   (5, 11, "body", "body", 0),
			"hood":   (5, 11, "body", "head_top", 0),
			"face":   (6, 11, "dark", "dark", 0),
			"eyes":   (6, 11, "bright", "bright", 15, "face"),
			"neck":   (6, 10, "dark", "dark", 0),
			"sleeve": (6, 10, "body", "body", 0),
			"hem":    (6, 10, "body", "body", 0),
			"rune":   (4, 11, "bright", "bright", 12, "body"),
			"flame":  None,
		},
		"regions": [
			("hood", (0, 7), (0, 16), None),
			("face", (0, 7), (0, 16), "0"),
			("eyes", (3.8, 7), (5.51, 10.5), "abcd"),
			("neck", (7, 8), (0, 16), None),
			("hem", (13, 16), (5, 11), None),
			("sleeve", (8, 16), (0, 5), None),
			("sleeve", (8, 16), (11, 16), None),
			("rune", (8.2, 12.51), (5.51, 10.5), "abcd"),
			("flame", (0, 3), (0, 16), "abcd"),
		],
	},
	"gathering": {
		"parts": {
			"body": (5, 11, "body", "body", 0),
			"head": (5, 11, "body", "head_top", 0),
			"brow": (4, 11, "trim", "trim", 0, "head"),
			"neck": (6, 10, "dark", "dark", 0),
			"arm":  (6, 10, "body", "body", 0),
			"hem":  (6, 10, "body", "body", 0),
			"ring": (4, 11, "trim", "trim", 0, "body"),
		},
		"regions": [
			("head", (0, 7), (0, 16), None),
			("neck", (7, 8), (0, 16), None),
			("hem", (13, 16), (0, 16), None),
			("arm", (0, 16), (0, 5), None),
			("arm", (0, 16), (11, 16), None),
			("brow", (0, 3.2), (5, 11), "pqe"),
			("ring", (8.4, 12.2), (5.51, 10.5), "pqe"),
		],
	},
	"fortification": {
		"parts": {
			"body":   (5, 11, "body", "body", 0),
			"helm":   (5, 11, "body", "crown_top", 0),
			"brim":   (4, 11, "trim", "trim", 0, "helm"),
			"slot":   (6, 11, "dark", "dark", 0),
			"visor":  (6, 11, "bright", "bright", 12, "slot"),
			"neck":   (6, 10, "dark", "dark", 0),
			"arm":    (5, 10, "body", "body", 0),
			"hem":    (6, 10, "body", "body", 0),
			"rim":    (4, 11, "trim", "trim", 0, "body"),
			"shield": (4, 11, "accent", "accent", 0, "body"),
		},
		"regions": [
			("helm", (0, 7), (0, 16), None),
			("brim", (0, 4), (0, 16), "atuv"),
			("slot", (3.1, 5.51), (5.51, 10.5), "1"),
			("visor", (3.1, 5.51), (0, 16), "efg"),
			("neck", (7, 8), (0, 16), None),
			("hem", (13, 16), (5, 11), None),
			("arm", (8, 16), (0, 5), None),
			("arm", (8, 16), (11, 16), None),
			("rim", (8.2, 13.21), (5.21, 10.79), "atuv"),
			("shield", (8.2, 13.21), (5.21, 10.79), "rsS"),
		],
	},
	"growth": {
		"parts": {
			"body":    (5, 11, "body", "body", 0),
			"wreath":  (4, 12, "trim", "crown_top", 0),
			"blossom": (4, 12, "accent", "accent", 0, "wreath"),
			"head":    (5, 11, "body", "head_top", 0),
			"neck":    (6, 10, "dark", "dark", 0),
			"branch":  (7, 9, "body", "body", 0),
			"roots":   (6, 10, "body", "body", 0),
			"leaf":    (4, 11, "trim", "trim", 0, "body"),
		},
		"regions": [
			("wreath", (0, 4), (0, 16), None),
			("blossom", (0, 4), (0, 16), "Kky"),
			("head", (4, 7), (0, 16), None),
			("neck", (7, 8), (0, 16), None),
			("branch", (8, 11), (0, 5), None),
			("branch", (8, 11), (11, 16), None),
			("roots", (13, 16), (0, 16), None),
			("leaf", (8, 12.2), (5.51, 10.5), "Llmn"),
		],
	},
	"seeking": {
		"parts": {
			"body":  (5, 11, "body", "body", 0),
			"hood":  (5, 11, "body", "head_top", 0),
			"band":  (4, 11, "trim", "trim", 0, "hood"),
			"face":  (6, 11, "dark", "dark", 0),
			"eyes":  (6, 11, "trim", "trim", 12, "face"),
			"neck":  (6, 10, "dark", "dark", 0),
			"arm":   (6, 10, "body", "body", 0),
			"hem":   (6, 10, "body", "body", 0),
			"frame": (3, 9, "trim", "trim", 0),
			"map":   (3, 9, "accent", "accent", 0),
		},
		"regions": [
			("hood", (0, 7), (0, 16), None),
			("band", (0, 3.4), (0, 16), "abcd"),
			("face", (0, 7), (0, 16), "0"),
			("eyes", (3.5, 6.01), (5.51, 10.5), "bcd"),
			("neck", (7, 8), (0, 16), None),
			("hem", (13, 16), (4.8, 11.2), None),
			("arm", (8, 16), (0, 4.8), None),
			("arm", (8, 16), (11.2, 16), None),
			("frame", (7.8, 13.81), (4.81, 11.19), "abcd"),
			("map", (7.8, 13.81), (4.81, 11.19), "yw"),
		],
	},
	"beginning": {
		"parts": {
			"body":    (5, 11, "body", "head_top", 0),
			"sprout":  (7, 9, "dark", "dark", 0),
			"cap":     (4, 12, "trim", "crown_top", 0),
			"dirt":    (5, 11, "accent", "accent", 0),
			"eyes":    (5, 11, "bright", "bright", 12, "dirt"),
			"arms":    (4, 11, "body", "head_top", 0, "body"),
			"crystal": (4, 11, "bright", "bright", 10, "body"),
			"deep":    (5, 11, "extra", "extra", 0),
			"open":    None,
		},
		"regions": [
			("sprout", (0, 3), (0, 16), "mnN"),
			("open", (0, 3), (0, 16), "o"),
			("cap", (2, 7), (0, 16), "GghH"),
			("dirt", (5, 9.5), (0, 16), "abc"),
			("eyes", (5, 9), (0, 16), "XZ"),
			("arms", (9, 13), (0, 16), "56"),
			("arms", (11, 13), (0, 16), "4"),
			("crystal", (9, 13), (0, 16), "uvw"),
			("deep", (12, 16), (0, 16), "klLEe"),
		],
	},
	"end": {
		"parts": {
			"body":  (5, 11, "body", "body", 0),
			"spire": (4, 5, "trim", "crown_top", 0),
			"band":  (4, 12, "trim", "crown_top", 0),
			"head":  (5, 11, "accent", "head_top", 0),
			"eyes":  (5, 11, "extra", "extra", 12, "head"),
			"neck":  (6, 10, "dark", "dark", 0),
			"arm":   (7, 9, "body", "body", 0),
			"hem":   (6, 10, "body", "body", 0),
			"pearl": (4, 11, "bright", "bright", 0, "body"),
		},
		"regions": [
			("spire", (0, 3), (0, 16), None),
			("band", (3, 4), (0, 16), None),
			("head", (4, 7), (0, 16), None),
			("eyes", (4, 7), (0, 16), "mM"),
			("neck", (7, 8), (0, 16), None),
			("hem", (13, 16), (5, 11), None),
			("arm", (8, 16), (0, 5), None),
			("arm", (8, 16), (11, 16), None),
			("pearl", (8.2, 12), (5.51, 10.5), "tTw"),
		],
	},
	"herding": {
		"parts": {
			"body":      (5, 11, "body", "body", 0),
			"wool":      (4, 12, "trim", "crown_top", 0),
			"head":      (5, 11, "body", "body", 0),
			"horn_root": (6, 9, "accent", "accent", 0),
			"horn":      (5, 8, "accent", "accent", 0),
			"horn_tip":  (4, 7, "accent", "accent", 0),
			"neck":      (6, 10, "dark", "dark", 0),
			"arm":       (6, 10, "body", "body", 0),
			"hem":       (6, 10, "body", "body", 0),
			"fleece":    (4, 11, "bright", "bright", 0, "body"),
		},
		"regions": [
			("head", (0, 7), (0, 16), None),
			("wool", (0, 3), (0, 16), None),
			("horn_root", (0, 3.2), (0, 16), "hHK"),
			("horn", (3.2, 5.2), (0, 16), "hHK"),
			("horn_tip", (5.2, 7), (0, 16), "hHK"),
			("neck", (7, 8), (0, 16), None),
			("hem", (13, 16), (5, 11), None),
			("arm", (8, 16), (0, 5), None),
			("arm", (8, 16), (11, 16), None),
			("fleece", (8, 12.2), (5.41, 10.59), "abBc"),
		],
	},
	"clear_skies": {
		"parts": {
			"body":     (5, 11, "body", "body", 0),
			"ray":      (4, 5, "trim", "crown_top", 0),
			"band":     (4, 12, "trim", "crown_top", 0),
			"head":     (5, 11, "body", "head_top", 0),
			"neck":     (6, 10, "dark", "dark", 0),
			"wing":     (7, 9, "body", "body", 0),
			"wing_ray": (7, 9, "trim", "trim", 0, "wing"),
			"hem":      (6, 10, "body", "body", 0),
			"sun_rim":  (4, 11, "trim", "trim", 0, "body"),
			"sun":      (4, 11, "accent", "accent", 0, "body"),
		},
		"regions": [
			("ray", (0, 3), (0, 16), None),
			("band", (3, 4), (0, 16), None),
			("head", (4, 7), (0, 16), None),
			("neck", (7, 8), (0, 16), None),
			("hem", (13, 16), (5, 11), None),
			("wing", (8, 16), (0, 5), None),
			("wing", (8, 16), (11, 16), None),
			("wing_ray", (8, 16), (0, 5), "AyY"),
			("wing_ray", (8, 16), (11, 16), "AyY"),
			("sun_rim", (7.8, 12.2), (5.21, 10.79), "AyY"),
			("sun", (7.8, 12.2), (5.21, 10.79), "ksS"),
		],
	},
	"north_wind": {
		"parts": {
			"body":       (5, 11, "body", "body", 0),
			"icicle":     (4, 5, "trim", "crown_top", 0),
			"band":       (4, 12, "trim", "crown_top", 0),
			"head":       (5, 11, "body", "head_top", 0),
			"neck":       (6, 10, "dark", "dark", 0),
			"hem":        (6, 10, "body", "body", 0),
			"pinion":     (8, 10, "body", "body", 0),
			"pinion_ice": (8, 10, "trim", "trim", 0, "pinion"),
			"gust":       (4, 11, "bright", "bright", 0, "body"),
			"gust_rim":   (4, 11, "accent", "accent", 0, "body"),
		},
		"regions": [
			("icicle", (0, 3), (0, 16), None),
			("band", (3, 4), (0, 16), None),
			("head", (4, 7), (0, 16), None),
			("neck", (7, 8), (0, 16), None),
			("hem", (13, 16), (4.7, 11.3), None),
			("pinion", (3.8, 16), (0, 4.5), None),
			("pinion", (3.8, 16), (11.6, 16), None),
			("pinion_ice", (3.8, 16), (0, 4.5), "iI"),
			("pinion_ice", (3.8, 16), (11.6, 16), "iI"),
			("gust", (7.8, 12.51), (5.21, 10.79), "fF"),
			("gust_rim", (7.8, 12.51), (5.21, 10.79), "bm"),
		],
	},
	"sifting": {
		"parts": {
			"body":   (6, 10, "body", "body", 0),
			"frost":  (4, 12, "head_top", "crown_top", 0),
			"canopy": (4, 12, "trim", "crown_top", 0),
			"hood":   (5, 11, "body", "body", 0),
			"face":   (6, 11, "accent", "accent", 0),
			"soul":   (4, 10, "bright", "bright", 12),
			"hands":  (5, 10, "accent", "accent", 0),
			"mound":  (5, 11, "extra", "extra", 0),
		},
		"regions": [
			("frost", (0, 3), (0, 16), None),
			("canopy", (3, 6), (0, 16), None),
			("hood", (6, 9), (3, 13), None),
			("face", (6, 9), (5, 11), "FGkp"),
			("soul", (10, 13), (5, 11), "STUV"),
			("hands", (12, 13), (3, 13), "FG"),
			("mound", (13, 16), (0, 16), None),
		],
	},
	"unending": {
		"parts": {
			"body":   (5, 11, "body", "body", 0),
			"halo":   (5, 6, "trim", "crown_top", 0),
			"head":   (5, 11, "body", "head_top", 0),
			"eyes":   (5, 11, "bright", "bright", 12, "head"),
			"neck":   (6, 10, "body", "body", 0),
			"wing":   (7, 9, "body", "body", 0),
			"wing2":  (8, 10, "body", "body", 0),
			"wing3":  (9, 11, "body", "body", 0),
			"crease": None,
			"heart":  (4, 11, "bright", "bright", 12, "body"),
			"belt":   (4, 11, "trim", "trim", 0, "body"),
			"tail":   (6, 10, "body", "body", 0),
		},
		"regions": [
			("halo", (0, 2), (0, 16), "gh5"),
			("head", (2, 6), (0, 16), None),
			("eyes", (2, 6), (0, 16), "c"),
			("neck", (6, 7), (0, 16), None),
			("wing", (6, 12), (3, 4), None),
			("wing", (6, 12), (12, 13), None),
			("wing2", (6, 12), (2, 3), None),
			("wing2", (6, 12), (13, 14), None),
			("wing3", (6, 12), (0, 2), None),
			("wing3", (6, 12), (14, 16), None),
			("heart", (8, 11), (5, 11), "tc5"),
			("belt", (11, 12), (4, 12), "gh"),
			("tail", (12, 16), (0, 16), None),
			("crease", (2, 16), (0, 16), "o"),
		],
	},
	"undying": {
		"parts": {
			"body":  (5, 11, "trim", "trim", 0),
			"head":  (5, 11, "body", "head_top", 0),
			"eyes":  (5, 11, "accent", "accent", 0, "head"),
			"nose":  (4, 11, "body", "body", 0, "head"),
			"robe":  (6, 10, "body", "body", 0),
			"wing":  (7, 9, "trim", "trim", 0),
			"wing2": (8, 10, "trim", "trim", 0),
			"wing3": (9, 11, "trim", "trim", 0),
		},
		"regions": [
			("head", (0, 8), (0, 16), None),
			("eyes", (0, 8), (0, 16), "g"),
			("robe", (12, 16), (0, 16), None),
			("nose", (5, 9), (7, 9), None),
			("wing", (0, 16), (0, 5), None),
			("wing", (0, 16), (11, 16), None),
			("wing2", (0, 16), (0, 3.8), None),
			("wing2", (0, 16), (12.2, 16), None),
			("wing3", (0, 16), (0, 2.7), None),
			("wing3", (0, 16), (13.3, 16), None),
		],
	},
}


def _check_voxel_grid(name, model, grid):
	"""Every coordinate on the model's own pixel grid: whole pixels at 16x, half pixels at 32x."""
	bad = [e for e in model["elements"] for v in e["from"] + e["to"] if (v / grid) != int(v / grid)]
	if bad:
		raise SystemExit(f"{name}: {len(bad)} element(s) off the voxel grid, e.g. {bad[0]['from']} -> {bad[0]['to']}")


def _plan_key(name, r, c, ch, step):
	"""A cell's main key (z0, z1, side, top, front light) and its relief (z0, z1, light) or None, from the depth plan.
	A hosted part takes its host's depth and walls; if it stands proud of the host, the difference is relief."""
	plan = DEPTH_PLANS[name]
	y, x = (r + 0.5) * step, (c + 0.5) * step
	part = "body"
	for p, (r0, r1), (c0, c1), chars in plan["regions"]:
		if r0 <= y < r1 and c0 <= x < c1 and (chars is None or ch in chars):
			part = p
	spec = plan["parts"][part]
	if spec is None:
		return None, None
	if len(spec) == 5:
		return spec, None
	z0, _z1, _side, _top, light, host = spec
	h0, h1, h_side, h_top, _h_light = plan["parts"][host][:5]
	relief = (z0, h0, light) if z0 < h0 else None
	return (h0, h1, h_side, h_top, light), relief


def compile_statue_model(name, raw_grid, outline_chars, hi=False):
	"""Compile an exact icon-matched multi-depth 3D Minecraft block model (guaranteed 0 z-fighting)."""
	scale = 2 if hi else 1
	target_bot = 15 * scale
	dy = _ground_shift(raw_grid, outline_chars, target_bot)
	shifted = _shift_grid(raw_grid, dy)
	mask = _undying_mask(shifted, outline_chars, scale) if name == "undying" else _solid_mask(shifted, outline_chars)
	H, W = len(shifted), len(shifted[0])
	step = 1.0 / scale

	main_keys = [[None] * W for _ in range(H)]
	relief_keys = [[None] * W for _ in range(H)]

	for r in range(H):
		y_center = 16.0 - (r + 0.5) * step
		for c in range(W):
			if not mask[r][c]:
				continue
			if name in DEPTH_PLANS:
				main_keys[r][c], relief_keys[r][c] = _plan_key(name, r, c, shifted[r][c], step)
				continue
			c_center = (c + 0.5) * step
			info = _classify_cell(name, c_center, y_center, shifted[r][c])
			if info is None:
				continue
			z0, z1, side_mat, top_mat, light, relief = info
			main_keys[r][c] = (z0, z1, side_mat, top_mat, light)
			if relief is not None:
				rz0, r_mat, r_light = relief
				if rz0 < z0 - 1e-4:
					relief_keys[r][c] = (rz0, z0, r_mat, r_light)

	el = _baseplate("#plinth", hi=hi)
	F = "#figure"

	# Layer A: main sculpted body; front faces carry the glow, back faces merge by depth alone
	for r0, c0, r1, c1, (z0, z1, side_mat, top_mat, light) in _greedy_rects(main_keys):
		x0, x1 = 16.0 - c1 * step, 16.0 - c0 * step
		y0, y1 = 16.0 - r1 * step, 16.0 - r0 * step
		f_uv = [c0 * step * UVPX, r0 * step * UVPX, c1 * step * UVPX, r1 * step * UVPX]
		extra = {"light_emission": light} if light else {}
		el.append(box([x0, y0, z0], [x1, y1, z0], {"north": face(f_uv, F)}, **extra))
	back_keys = [[k[1] if k else None for k in row] for row in main_keys]
	for r0, c0, r1, c1, z1 in _greedy_rects(back_keys):
		x0, x1 = 16.0 - c1 * step, 16.0 - c0 * step
		y0, y1 = 16.0 - r1 * step, 16.0 - r0 * step
		b_uv = [BACK_U + x0 * UVPX, r0 * step * UVPX, BACK_U + x1 * UVPX, r1 * step * UVPX]
		el.append(box([x0, y0, z1], [x1, y1, z1], {"south": face(b_uv, F)}))

	# Layer A walls: only the exposed parts, as flat quads
	el.extend(_body_walls(main_keys, step))

	# Layer B: relief standing proud of its host; walls extrude the edge pixel
	for r0, c0, r1, c1, (rz0, rz1, r_light) in _greedy_rects(relief_keys):
		x0, x1 = 16.0 - c1 * step, 16.0 - c0 * step
		y0, y1 = 16.0 - r1 * step, 16.0 - r0 * step
		f_uv = [c0 * step * UVPX, r0 * step * UVPX, c1 * step * UVPX, r1 * step * UVPX]
		extra = {"light_emission": r_light} if r_light else {}
		el.append(box([x0, y0, rz0], [x1, y1, rz0], {"north": face(f_uv, F)}, **extra))
	el.extend(_body_walls([[(k[0], k[1], None, None, k[2]) if k else None for k in row] for row in relief_keys], step, relief=True))

	# Layer C: Warding crossed soul flame & 360-degree wraparound royal crowns.
	if name == "warding":
		fl_uv = _tile_uv("flame")
		fl_ns = {"north": face(fl_uv, F), "south": face(fl_uv, F)}
		fl_ew = {"east": face(fl_uv, F), "west": face(fl_uv, F)}
		el.append(box([4.0, 13.0, 8.0], [12.0, 17.0, 8.0], fl_ns,
			rotation={"origin": [8.0, 13.0, 8.0], "axis": "y", "angle": 45}, light_emission=15))
		el.append(box([8.0, 13.0, 4.0], [8.0, 17.0, 12.0], fl_ew,
			rotation={"origin": [8.0, 13.0, 8.0], "axis": "y", "angle": 45}, light_emission=15))
	elif name in ("end", "clear_skies", "north_wind"):
		_add_wraparound_crown(el, name, hi=hi)
	elif name == "unending":
		_add_halo_ring(el, main_keys, step)

	return {
		"parent": "minecraft:block/block",
		"textures": {"particle": f"{MOD}:block/totem_statue_plinth", "plinth": f"{MOD}:block/totem_statue_plinth",
			"figure": f"{MOD}:block/totem_statue_{name}"},
		"elements": el,
	}


def build_atlas(name, grid16, grid32, pal, outline_chars, tiles_cfg, back_cfg, scale, extra_draw=None, exact_front_img=None):
	"""Build a 32x32 (scale=1) or 64x64 (scale=2) block texture atlas from the held icon."""
	raw = grid16 if scale == 1 else grid32
	target_bot = 15 * scale
	dy = _ground_shift(raw, outline_chars, target_bot)
	shifted = _shift_grid(raw, dy)
	mask = _undying_mask(shifted, outline_chars, scale) if name == "undying" else _solid_mask(shifted, outline_chars)
	H, W = len(shifted), len(shifted[0])

	front = Image.new("RGBA", (W, H), (0, 0, 0, 0))
	fpx = front.load()
	if exact_front_img is not None:
		spx = exact_front_img.load()
		for y in range(H):
			sy = y - dy
			if 0 <= sy < H:
				for x in range(W):
					if mask[y][x]:
						fpx[x, y] = spx[x, sy]
	else:
		for y in range(H):
			for x in range(W):
				if mask[y][x]:
					fpx[x, y] = rgba(pal[shifted[y][x]])
	if extra_draw:
		extra_draw(front, scale, dy)
	front = _dilate_rgba(front, mask, passes=4)

	back = _make_back_quad(shifted, mask, pal, back_cfg, scale, seed=101 + len(name) * 7 + scale)

	tiles = {}
	for tname, ramp in tiles_cfg.items():
		w, h = TILE_SIZE[tname]
		tiles[tname] = _render_swatch(w, h, ramp, pal, scale, seed=211 + zlib.crc32(f"{name}/{tname}".encode()) % 997,
			grain=(scale == 1))

	if name == "warding":
		fw, fh = TILE_SIZE["flame"][0] * scale, TILE_SIZE["flame"][1] * scale
		fl = Image.new("RGBA", (fw, fh), (0, 0, 0, 0))
		flpx = fl.load()
		src = WT.ICON16 if scale == 1 else WT.ICON32
		c_off = 4 * scale
		for ry in range(fh):
			for rx in range(fw):
				ch = src[ry][c_off + rx]
				if ch in ("a", "b", "c", "d"):
					flpx[rx, ry] = rgba(WT.PALETTE[ch])
		tiles["flame"] = fl

	atlas = compose_atlas(front, back, tiles, scale, rgba(pal[tiles_cfg["body"][len(tiles_cfg["body"]) // 2]]))
	return atlas


# --- Fallback Undying Grids (used only when neither vanilla jar nor Faithful 32x is available) --------

UNDYING_PAL = {"o": (133, 64, 15), "1": (160, 91, 35), "2": (197, 135, 66), "3": (209, 167, 93), "4": (234, 219, 132),
	"5": (248, 238, 165), "6": (253, 251, 238), "g": (65, 230, 127), "h": (0, 187, 70)}

UNDYING_FALLBACK_16 = check([
	"................",
	".....oooooo.....",
	"....o555555o....",
	"....o566555o....",
	"....o445544o....",
	"....o6g446go....",
	"....ogg65ggo....",
	"....o345543o....",
	".ooooo3553ooooo.",
	".o54o543343o34o.",
	"..ooo565554ooo..",
	"....o544443o....",
	"....oooooooo....",
	".....o4333o.....",
	".....o4334o.....",
	"......oooo......",
])


STATUE_SPECS = {
	"warding": (
		WT.ICON16, WT.ICON32, WT.PALETTE, "o",
		{"body": "12345", "dark": "012", "trim": "3456", "accent": "0123", "bright": "abcd", "head_top": "2345"},
		{"body_ramp": "12345", "keep_chars": "", "belt_rows": (13, 14), "belt_ch": "1"},
		None,
	),
	"keeping": (
		TT.KEEPING, TT.KEEPING_32, TT.KEEPING_PAL, "o",
		{"body": "12345", "dark": "o12", "trim": "abcd", "accent": "2345", "bright": "ZX", "head_top": "2345"},
		{"body_ramp": "12345", "keep_chars": "", "belt_rows": (12, 13), "belt_ch": "1"},
		None,
	),
	"gathering": (
		TT.GATHERING, TT.GATHERING_32, TT.GATHERING_PAL, "o",
		{"body": "12345", "dark": "123", "trim": "pqe", "accent": "2345", "bright": "ZX", "head_top": "2345"},
		{"body_ramp": "12345", "keep_chars": "", "belt_rows": (12, 13), "belt_ch": "1"},
		None,
	),
	"fortification": (
		TT.FORTIFICATION, TT.FORTIFICATION_32, TT.FORT_PAL, "o",
		{"body": "1234", "dark": "o12", "trim": "atuv", "accent": "rsS", "bright": "efg", "head_top": "1234", "crown_top": "1234"},
		{"body_ramp": "1234", "keep_chars": "atuv", "keep_y_max": 5, "belt_rows": (13, 14), "belt_ch": "1"},
		None,
	),
	"growth": (
		TT.GROWTH, TT.GROWTH_32, TT.GROWTH_PAL, "oL",
		{"body": "12345", "dark": "o12", "trim": "lmn", "accent": "Kk", "bright": "ky", "head_top": "2345", "crown_top": "lmn"},
		{"body_ramp": "12345", "keep_chars": "Llmn", "back_replace": {"K": "m", "k": "n", "y": "n"}, "keep_y_max": 5, "belt_rows": (12, 13), "belt_ch": "1"},
		None,
	),
	"seeking": (
		TT.SEEKING, TT.SEEKING_32, dict(TT.SEEK_PAL, R=TT.NEEDLE_RED), "o",
		{"body": "12345", "dark": "012", "trim": "abcd", "accent": "wy", "bright": "cd", "head_top": "2345"},
		{"body_ramp": "12345", "keep_chars": "", "belt_rows": (13, 14), "belt_ch": "1"},
		_seeking_needle_draw,
	),
	"beginning": (
		TT.BEGINNING, TT.BEGINNING_32, TT.BEGIN_PAL, "o",
		{"body": "1234", "dark": "mnN", "trim": "mGg", "accent": "abc", "bright": "ZX", "extra": "klL", "head_top": "234",
			"crown_top": "Ggh"},
		{"body_ramp": "1234", "keep_chars": "mnNGghHabc123456EeklL", "keep_y_max": 16,
			"back_replace": {"X": "b", "Z": "a", "u": "2", "v": "3", "w": "3", "5": "3", "6": "4"}},
		None,
	),
	"end": (
		TT.END, TT.END_32, TT.END_PAL, "oP",
		{"body": "12345", "dark": "o12", "trim": "pq", "accent": "ko", "bright": "tTw", "extra": "mM", "head_top": "ko", "crown_top": "pq"},
		{"body_ramp": "12345", "keep_chars": "Ppqk", "keep_y_max": 7, "belt_rows": (12, 13), "belt_ch": "1"},
		None,
	),
	"herding": (
		TT.HERDING, TT.HERDING_32, TT.HERD_PAL, "oK",
		{"body": "12345", "dark": "o12", "trim": "wW", "accent": "hH", "bright": "abBc", "head_top": "wW", "crown_top": "wW"},
		{"body_ramp": "12345", "keep_chars": "wWhHK", "keep_y_max": 7, "belt_rows": (12, 13), "belt_ch": "1"},
		None,
	),
	"clear_skies": (
		TT.CLEAR_SKIES, TT.CLEAR_SKIES_32, TT.SKY_PAL, "oA",
		{"body": "12345", "dark": "123", "trim": "AyY", "accent": "ksS", "bright": "yY", "head_top": "2345", "crown_top": "yY"},
		{"body_ramp": "12345", "keep_chars": "AyY", "keep_y_max": 5, "keep_wings": True, "belt_rows": (12, 13), "belt_ch": "1"},
		None,
	),
	"north_wind": (
		TT.NORTH_WIND, TT.NORTH_WIND_32, TT.NORTH_PAL, "o",
		{"body": "12345", "dark": "123", "trim": "iI", "accent": "bm", "bright": "fF", "head_top": "2345", "crown_top": "iI"},
		{"body_ramp": "12345", "keep_chars": "iI", "keep_y_max": 5, "keep_wings": True, "belt_rows": (12, 13), "belt_ch": "1"},
		None,
	),
	"sifting": (
		TT.SIFTING, TT.SIFTING_32, TT.SIFT_PAL, "o",
		{"body": "1234", "dark": "o12", "trim": "345", "accent": "GF", "bright": "UST", "extra": "RqQ", "head_top": "6ww",
			"crown_top": "6ww"},
		{"body_ramp": "1234", "keep_chars": "w6543rRqQ", "keep_y_max": 6, "keep_y_min": 13},
		None,
	),
	"unending": (
		TT.UNENDING, TT.UNENDING_32, TT.UNEND_PAL, "o",
		{"body": "12345", "dark": "o12", "trim": "gh", "accent": "2345", "bright": "tc5", "head_top": "2345", "crown_top": "gh"},
		{"body_ramp": "12345", "keep_chars": "gh5", "keep_y_max": 2, "belt_rows": (11, 12), "belt_ch": "g"},
		None,
	),
	"undying": (
		UNDYING_FALLBACK_16, None, UNDYING_PAL, "o",
		{"body": "12345", "dark": "o12", "trim": "23456", "accent": "hg", "bright": "456", "head_top": "23456"},
		{"body_ramp": "12345", "keep_chars": "", "belt_rows": (12, 13), "belt_ch": "1"},
		None,
	),
}

ORDER = ["warding", "keeping", "gathering", "fortification", "growth", "seeking", "beginning", "end", "herding", "clear_skies", "north_wind",
	"undying", "sifting", "unending"]
ITEMS = {"warding": "totem_of_warding", "keeping": "totem_of_keeping", "gathering": "totem_of_gathering",
	"fortification": "totem_of_fortification", "growth": "totem_of_growth", "seeking": "totem_of_seeking",
	"beginning": "totem_of_the_beginning", "end": "totem_of_the_end", "herding": "totem_of_herding",
	"clear_skies": "totem_of_clear_skies", "north_wind": "totem_of_north_wind", "undying": "minecraft:totem_of_undying",
	"sifting": "totem_of_sifting", "unending": "totem_of_unending"}


def main():
	ap = argparse.ArgumentParser(description="Generate the totem statues (16x & 32x).")
	ap.add_argument("--vanilla", help="Path to vanilla Minecraft jar, extracted vanilla dir, or 16x totem_of_undying.png")
	ap.add_argument("--faithful32", help="Faithful 32x zip, dir, or 32x totem_of_undying.png (default: tools/faithful32.py)")
	ap.add_argument("--textures", action="store_true", help="also redraw the textures (their swatch grain changes); default: models only")
	ap.add_argument("--only", nargs="+", metavar="NAME", help="with --textures: redraw only these statues' atlases")
	ap.add_argument("--relayout", action="store_true", help="move committed 32x32 / 64x64 statue atlases into the slotted layout, then stop")
	args = ap.parse_args()

	if args.relayout:
		for name in ORDER:
			for s, base in ((1, RES / f"assets/{MOD}"), (2, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
				p = base / f"textures/block/totem_statue_{name}.png"
				old = Image.open(p).convert("RGBA")
				if old.size == (32 * s, 32 * s):
					relayout(old, s).save(p)
					print("relaid out", p.relative_to(RES))
		return

	# 1. Plinth texture (16x & 32x).
	for s, base in ((1, RES / f"assets/{MOD}"), (2, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")) if args.textures and not args.only else ():
		out = base / "textures/block"
		out.mkdir(parents=True, exist_ok=True)
		img = render(PLINTH if s == 1 else PLINTH_32, DEEP)
		img.save(out / "totem_statue_plinth.png")
	print("wrote plinth (16x & 32x)")

	# 2. Load vanilla 16x & Faithful 32x Undying sprites when available.
	v16_undying = _load_vanilla_undying(args.vanilla)
	f32_undying = _load_faithful32_undying(args.faithful32)

	# 3. Compile the totem statues.
	for name in ORDER:
		g16, g32, pal, oc, tiles_cfg, back_cfg, extra_draw = STATUE_SPECS[name]
		exact16 = exact32 = None
		if name == "undying":
			if v16_undying is not None:
				g16 = _rgba_to_undying_grid(v16_undying)
				exact16 = v16_undying
			if f32_undying is not None:
				g32 = _rgba_to_undying_grid(f32_undying)
				exact32 = f32_undying
			else:
				# Keep the committed 32x atlas when Faithful 32x isn't available.
				committed = RES / f"resourcepacks/{MOD}_32x/assets/{MOD}/textures/block/totem_statue_undying.png"
				if committed.is_file():
					im = Image.open(committed).convert("RGBA")
					if im.size in ((64, 64), (ATLAS * 2, ATLAS * 2)):
						exact32 = im.crop((0, 0, 32, 32))
						g32 = _rgba_to_undying_grid(exact32)
				if g32 is None:
					g32 = ["".join(ch * 2 for ch in r) for r in g16 for _ in range(2)]

		redraw = args.textures and (not args.only or name in args.only)
		for s, exact, base in ((1, exact16, RES / f"assets/{MOD}"), (2, exact32, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")) if redraw else ():
			out = base / "textures/block"
			out.mkdir(parents=True, exist_ok=True)
			if name == "undying" and s == 2 and f32_undying is None and (out / "totem_statue_undying.png").is_file():
				print("Faithful 32x not available; kept committed 32x totem_statue_undying.png")
			else:
				atlas = build_atlas(name, g16, g32, pal, oc, tiles_cfg, back_cfg, s, extra_draw=extra_draw, exact_front_img=exact)
				atlas.save(out / f"totem_statue_{name}.png")

		counts = []
		for hi, raw, base in ((False, g16, RES / f"assets/{MOD}"), (True, g32, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
			mdir = base / "models/block"
			mdir.mkdir(parents=True, exist_ok=True)
			m = compile_statue_model(name, raw, oc, hi=hi)
			_check_voxel_grid(name, m, 0.5 if hi else 1.0)
			counts.append(len(m["elements"]))
			(mdir / f"totem_statue_{name}.json").write_text(json.dumps(m, indent="\t") + "\n", encoding="utf-8")
		print(f"compiled statue {name:14s} (16x: {counts[0]:3d} boxes, 32x: {counts[1]:3d} boxes)")

	# 4. Blockstate & loot table: existing entries kept, missing statues added.
	bs_path = RES / f"assets/{MOD}/blockstates/totem_statue.json"
	variants = json.loads(bs_path.read_text(encoding="utf-8"))["variants"] if bs_path.is_file() else {}
	for name in ORDER:
		for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
			v = {"model": f"{MOD}:block/totem_statue_{name}"}
			if y:
				v["y"] = y
			variants.setdefault(f"facing={facing},totem={name}", v)
	bs_path.write_text(json.dumps({"variants": variants}, indent="\t") + "\n", encoding="utf-8")

	loot_path = RES / f"data/{MOD}/loot_table/blocks/totem_statue.json"
	entries = []
	if loot_path.is_file():
		entries = json.loads(loot_path.read_text(encoding="utf-8"))["pools"][0]["entries"][0]["children"]
	have = {t["state"]["totem"] for e in entries for t in e["condition"]["terms"] if t["type"] == "minecraft:match_block"}
	for name in ORDER:
		if name in have:
			continue
		item = ITEMS[name] if ":" in ITEMS[name] else f"{MOD}:{ITEMS[name]}"
		entries.append({"type": "minecraft:item", "name": item,
			"condition": {"type": "minecraft:all_of", "terms": [{"type": "minecraft:survives_explosion"},
				{"type": "minecraft:match_block", "blocks": f"{MOD}:totem_statue", "state": {"totem": name}}]}})
	loot = {"type": "minecraft:block", "pools": [{"entries": [{"type": "minecraft:alternatives", "children": entries}], "rolls": 1}],
		"random_sequence": f"{MOD}:blocks/totem_statue"}
	loot_path.write_text(json.dumps(loot, indent="\t") + "\n", encoding="utf-8")
	print("wrote blockstate and loot")


if __name__ == "__main__":
	main()
