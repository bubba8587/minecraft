#!/usr/bin/env python3
# dte:C6,B16
"""Totem statues — icon-compiled multi-depth 3D voxel idols on a sleek 1px polished deepslate baseplate.

Instead of approximating statues with a few crude hand-placed rectangles, every solid pixel of each
totem's held icon (tools/warding-textures.py, tools/totems-textures.py) is assigned a sculpted 3D
depth profile (rounded cylindrical head/torso, recessed dark hoods/visors, proud multi-layer chest
emblems, swept wings, arched curling horns, 3-spire front tiaras) and greedily meshed into disjoint
axis-aligned voxel boxes with zero z-fighting by construction.

Outputs per statue:
  - 16x: 32x32 texture atlas (exact 16 px/block) + 16x compiled block model JSON
  - 32x: 64x64 texture atlas (exact 32 px/block) + 32x compiled 0.5-unit sculpted block model JSON

  python3 mods/bubbas_totems_artifacts/tools-local/make_statue_textures.py
"""
import importlib.util
import json
import math
import random
import sys
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from pixelart import check, render, render32, rgba  # noqa: E402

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
DEEP_MAT = {k: "deep" for k in DEEP}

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


def face(uv, tex, **extra):
	return {"uv": [round(v, 4) for v in uv], "texture": tex, **extra}


def box(frm, to, faces, **extra):
	return {"from": [round(v, 4) for v in frm], "to": [round(v, 4) for v in to], **extra, "faces": faces}


def _baseplate(P, hi=False):
	"""Sleek 1px polished deepslate baseplate (y=0..1) freeing 15 full vertical units for the idol."""
	side4 = lambda uv: {d: face(uv, P) for d in ("north", "east", "south", "west")}
	if hi:
		return [
			box([3.25, 0.0, 4.25], [12.75, 0.5, 11.75], {**side4([0, 2, 10, 3]), "up": face([0, 3, 10, 13], P),
				"down": face([0, 3, 10, 13], P, cullface="down")}),
			box([3.75, 0.5, 4.75], [12.25, 1.0, 11.25], {**side4([0, 0, 10, 1]), "up": face([1, 4, 9, 12], P)}),
		]
	return [
		box([3.5, 0.0, 4.5], [12.5, 1.0, 11.5], {**side4([0, 0, 10, 2]), "up": face([1, 4, 9, 12], P),
			"down": face([0, 3, 10, 13], P, cullface="down")}),
	]


# --- 32x32 (16x) / 64x64 (32x) Atlas Layout ----------------------------------------------------------
#   TL (0,0)-(16,16)   [UV 0..8, 0..8]   : Exact 1:1 front elevation from held icon (outer outline stripped & edge-dilated)
#   TR (16,0)-(32,16)  [UV 8..16, 0..8]  : Horizontally mirrored sculpted back elevation (clean back, no front eyes/emblem)
#   BL (0,16)-(16,32)  [UV 0..8, 8..16]  : 4x4 shaded material swatch tiles for side/extrusion faces
#   BR (16,16)-(32,32) [UV 8..16, 8..16] : 6x6 top tiles + Warding transparent crossed-flame tile

TILE_RECTS = {
	"body":      (0, 16, 4, 20),
	"dark":      (4, 16, 8, 20),
	"trim":      (8, 16, 12, 20),
	"accent":    (12, 16, 16, 20),
	"bright":    (0, 20, 4, 24),
	"extra":     (4, 20, 8, 24),
	"head_top":  (16, 16, 22, 22),
	"crown_top": (22, 16, 28, 22),
	"flame":     (16, 24, 24, 28),
}


def _tile_uv(tile_name):
	u0, v0, u1, v1 = TILE_RECTS[tile_name]
	return [u0 * 0.5, v0 * 0.5, u1 * 0.5, v1 * 0.5]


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
			in_keep_zone = (gy < keep_y_max) or (keep_wings and (gx < 5 or gx >= 11))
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


# --- Icon-Driven Multi-Depth 3D Voxel Compiler -------------------------------------------------------

def _round_depth(dx, center_half, edge_half, outer_thresh=2.6):
	"""Smooth cylindrical 3D half-depth profile from horizontal distance |col - 8.0|."""
	if dx <= outer_thresh - 1.0:
		return center_half
	if dx <= outer_thresh:
		return round((center_half + edge_half) * 0.5, 2)
	return edge_half


def _classify_cell(name, c, y, ch):
	"""Assign (z0, z1, side_mat, top_mat, light, relief) for a solid pixel at icon center (c, y).
	- (z0, z1): main body depth interval [z0, z1] centered around z=8.0.
	- relief: None or (rz0, r_mat, r_light) for a proud front relief layer spanning [rz0, z0].
	"""
	dx = abs(c - 8.0)

	# Helper for standard rounded torso + tapered lower base + indented neck.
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
		# Flame pixels above hood crown (y >= 13.0) are rendered as 3D crossed planes, not flat blocks!
		if y >= 13.0 and ch in "abcd":
			return None
		if y >= 9.0:
			# Recessed silver hood: hood walls forward at z=4.8..11.2, dark shadow recessed at z=6.2, glowing eyes inside!
			if ch == "0":
				return (6.2, 11.0, "dark", "dark", 0, None)
			if ch in "abcd" and dx < 2.5 and y < 12.2:
				return (6.2, 11.0, "dark", "dark", 0, (5.95, "bright", 15))
			hd = _round_depth(dx, 3.1, 2.5, 2.6)
			return (8.0 - hd, 8.0 + hd, "body", "head_top", 0, None)
		if y >= 8.0:
			return (6.3, 9.7, "dark", "dark", 0, None)
		# Draped cloak sleeves vs torso + glowing cyan diamond ward rune.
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
		# Folded obsidian arms curving FORWARD to hug the proud gold vault chest!
		if 3.5 <= y <= 7.8 and dx >= 2.8:
			return (4.9, 9.4, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 3.8 <= y <= 7.5 and dx < 2.8 and ch in "abcd":
			return (z0, z1, "body", "body", 0, (4.45, "trim", 0))
		if 4.5 <= y <= 6.2 and dx < 1.0 and ch == "1":
			return (z0, z1, "body", "body", 0, (4.7, "dark", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "gathering":
		# Raised cupped pure-copper welcoming arms sweep up beside the head (dx > 3.0, y in 5..11.5)!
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
		# True 3D hollow oxidized-copper pull-ring (patina ring proud at z=4.6; open dark center recessed at z=5.7!).
		if 3.8 <= y <= 7.6 and dx < 2.5 and ch in "pqe":
			return (z0, z1, "body", "body", 0, (4.65, "trim", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "fortification":
		if y >= 9.0:
			hd = _round_depth(dx, 3.1, 2.5, 2.6)
			z0, z1 = 8.0 - hd, 8.0 + hd
			# Recessed dark visor slit with two glowing ember eyes!
			if 10.5 <= y <= 12.9 and ch in "efg":
				return (5.8, z1, "dark", "dark", 0, (5.5, "bright", 12))
			if 10.5 <= y <= 12.9 and ch == "1" and dx < 2.5:
				return (5.8, z1, "dark", "dark", 0, None)
			# Gold brow band slightly proud on the great-helm!
			if y >= 12.0 and ch in "atuv":
				return (z0, z1, "trim", "crown_top", 0, (z0 - 0.2, "trim", 0))
			return (z0, z1, "body", "crown_top", 0, None)
		if y >= 8.0:
			return (6.3, 9.7, "dark", "dark", 0, None)
		# Heavy armored shoulder pauldrons & braced forearms.
		if dx > 3.0:
			hd = 2.3 if y >= 5.5 else 1.8
			return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		# REAL POINTED 3D GOLD-RIMMED LAPIS HEATER SHIELD: gold rim proud at z=4.45, lapis interior recessed slightly at z=4.7!
		if 2.8 <= y <= 7.8 and dx < 2.8:
			if ch in "atuv":
				return (z0, z1, "body", "body", 0, (4.45, "trim", 0))
			if ch in "rsS":
				return (z0, z1, "body", "body", 0, (4.7, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "growth":
		# Lush rounded 3D leafy canopy + nestled proud pink/gold blossom perched on the front slope (green behind!).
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
		# Horizontal outstretched tapered wooden branch arms!
		if y >= 5.0 and dx > 3.0:
			hd = 1.2 if dx < 4.8 else 0.9
			return (8.0 - hd, 8.0 + hd, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		# Proud dark-outlined Y-shaped 2-leaf green sprout on chest!
		if 3.8 <= y <= 8.0 and dx < 2.5 and ch in "Llmn":
			return (z0, z1, "body", "body", 0, (4.8, "trim", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "seeking":
		if y >= 9.0:
			hd = _round_depth(dx, 3.0, 2.4, 2.6)
			z0, z1 = 8.0 - hd, 8.0 + hd
			# Recessed dark lapis hood cavity + glowing gold eyes inside shadow!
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
		# Big proud 3D pocket compass: gold bezel at z=4.5, recessed white dial + needle at z=4.8!
		if 2.2 <= y <= 8.2 and dx < 3.2:
			if ch in "abcd":
				return (z0, z1, "body", "body", 0, (4.5, "trim", 0))
			if ch in "yw":
				return (z0, z1, "body", "body", 0, (4.8, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "beginning":
		# Overhanging lush mossy grass-turf crown!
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
		# Blocky architectural emerald monolith pillar arms.
		if dx > 3.0:
			return (5.8, 10.2, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		# Proud 3D Overworld grass block on chest (grass top overhangs dirt core!).
		if 3.0 <= y <= 7.6 and dx < 2.6:
			if ch in "ghHG":
				return (z0, z1, "body", "body", 0, (4.55, "trim", 0))
			if ch in "dD":
				return (z0, z1, "body", "body", 0, (4.85, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "end":
		# Sleek regal 3-spire front end-stone tiara: headband wraps full head (y=12..13), 3 spires stand crisp at front!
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
		# Sleek hanging Enderman arms.
		if dx > 3.0:
			return (6.7, 9.3, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		# Convex gleaming Ender Pearl on chest!
		if 4.0 <= y <= 7.8 and dx < 2.5 and ch in "tTw":
			rz = 4.5 if ch in "Tw" else 4.8
			return (z0, z1, "body", "body", 0, (rz, "bright", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "herding":
		# Arched C-curled ivory ram horns (curving forward around cheeks!) + domed white wool fleece cap!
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
		# Flared golden pasture bell + hanging clapper!
		if 3.8 <= y <= 8.6 and dx < 2.6 and ch in "abBc":
			rz = 4.5 if y < 6.0 else 4.75
			return (z0, z1, "body", "body", 0, (rz, "bright", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "clear_skies":
		# Radiant 3-ray golden sunburst tiara: headband wraps full head, 3 rays stand crisp at front!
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
		# Outstretched golden-crested feathered sun-wings!
		if dx > 3.0:
			hd = 1.1 if dx < 5.0 else 0.75
			mat = "trim" if ch in "AyY" else "body"
			return (8.0 - hd, 8.0 + hd, mat, mat, 0, None)
		z0, z1 = std_body_depth()
		# Gold-bezeled sky-and-sun medallion!
		if 3.8 <= y <= 8.2 and dx < 2.8:
			if ch in "AyY":
				return (z0, z1, "body", "body", 0, (4.55, "trim", 0))
			if ch in "ksS":
				return (z0, z1, "body", "body", 0, (4.8, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "north_wind":
		# Swept-up frost-crystal glider pinions rising beside the head (dx > 3.3, y in 5.5..12.2)!
		if dx > 3.3 and y < 12.2:
			hd = 1.0 if dx < 5.2 else 0.7
			mat = "trim" if ch in "iI" else "body"
			return (8.0 - hd, 8.0 + hd, mat, mat, 0, None)
		# Crisp 3-peak front icicle tiara!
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
		# Cobalt-backed 8-point snowflake: cobalt base at z=4.85, raised crystalline white snowflake at z=4.55!
		if 3.5 <= y <= 8.2 and dx < 2.8:
			if ch in "fF":
				return (z0, z1, "body", "body", 0, (4.55, "bright", 0))
			if ch in "bm":
				return (z0, z1, "body", "body", 0, (4.85, "accent", 0))
		return (z0, z1, "body", "body", 0, None)

	if name == "undying":
		# Golden illager idol: deep 3D head (y>=9.5) with protruding 3D nose (center y=9.5..12.5),
		# folded golden arms across chest (y=5.5..8.5), tapered golden robe down to 1px baseplate.
		if y >= 9.5:
			hd = _round_depth(dx, 3.3, 2.7, 3.0)
			z0, z1 = 8.0 - hd, 8.0 + hd
			# Protruding 3D illager nose!
			if dx < 1.0 and 9.5 <= y <= 12.5:
				return (z0, z1, "body", "head_top", 0, (z0 - 1.0, "body", 0))
			# Subtle 3D emerald eyes.
			if ch in "gh":
				return (z0, z1, "body", "head_top", 0, (z0 - 0.2, "accent", 0))
			return (z0, z1, "body", "head_top", 0, None)
		if y >= 5.5 and dx >= 2.5:
			return (5.0, 9.5, "body", "body", 0, None)
		z0, z1 = std_body_depth()
		if 5.5 <= y <= 8.5 and dx < 3.0:
			return (z0, z1, "body", "body", 0, (4.7, "body", 0))
		return (z0, z1, "body", "body", 0, None)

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
			# Expand width maximally on row r.
			c1 = c + 1
			while c1 < W and not used[r][c1] and key_grid[r][c1] == key:
				c1 += 1
			# Expand height maximally while full span [c..c1) matches key.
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


def compile_statue_model(name, raw_grid, outline_chars, hi=False):
	"""Compile an exact icon-matched multi-depth 3D Minecraft block model (guaranteed 0 z-fighting)."""
	scale = 2 if hi else 1
	target_bot = 15 * scale
	dy = _ground_shift(raw_grid, outline_chars, target_bot)
	shifted = _shift_grid(raw_grid, dy)
	mask = _solid_mask(shifted, outline_chars)
	H, W = len(shifted), len(shifted[0])
	step = 1.0 / scale

	main_keys = [[None] * W for _ in range(H)]
	relief_keys = [[None] * W for _ in range(H)]

	for r in range(H):
		y_center = 16.0 - (r + 0.5) * step
		for c in range(W):
			if not mask[r][c]:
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

	# Emit Layer A: main sculpted body (all rectangles disjoint in (c, r) -> 0 front/back z-fighting!).
	for r0, c0, r1, c1, (z0, z1, side_mat, top_mat, light) in _greedy_rects(main_keys):
		x0 = 16.0 - c1 * step
		x1 = 16.0 - c0 * step
		y0 = 16.0 - r1 * step
		y1 = 16.0 - r0 * step
		f_uv = [c0 * step * 0.5, r0 * step * 0.5, c1 * step * 0.5, r1 * step * 0.5]
		b_uv = [8.0 + x0 * 0.5, r0 * step * 0.5, 8.0 + x1 * 0.5, r1 * step * 0.5]
		s_uv = _tile_uv(side_mat)
		t_uv = _tile_uv(top_mat)
		fmap = {
			"north": face(f_uv, F),
			"south": face(b_uv, F),
			"east":  face(s_uv, F),
			"west":  face(s_uv, F),
			"up":    face(t_uv, F),
			"down":  face(s_uv, F),
		}
		extra = {"light_emission": light} if light else {}
		el.append(box([x0, y0, z0], [x1, y1, z1], fmap, **extra))

	# Emit Layer B: proud front relief layer (strictly in front of Layer A, back face omitted -> 0 z-fighting!).
	for r0, c0, r1, c1, (rz0, rz1, r_mat, r_light) in _greedy_rects(relief_keys):
		x0 = 16.0 - c1 * step
		x1 = 16.0 - c0 * step
		y0 = 16.0 - r1 * step
		y1 = 16.0 - r0 * step
		f_uv = [c0 * step * 0.5, r0 * step * 0.5, c1 * step * 0.5, r1 * step * 0.5]
		s_uv = _tile_uv(r_mat)
		fmap = {
			"north": face(f_uv, F),
			"east":  face(s_uv, F),
			"west":  face(s_uv, F),
			"up":    face(s_uv, F),
			"down":  face(s_uv, F),
		}
		extra = {"light_emission": r_light} if r_light else {}
		el.append(box([x0, y0, rz0], [x1, y1, rz1], fmap, **extra))

	# Layer C: Special 3D rotated elements (Warding's crossed soul flame, Undying's Vex-style golden back wings).
	if name == "warding":
		# Crossed-plane glowing soul flame sized so its cos(45 deg) front projection matches the icon flame 1:1!
		fl_uv = _tile_uv("flame")
		fl_ns = {"north": face(fl_uv, F), "south": face(fl_uv, F)}
		fl_ew = {"east": face(fl_uv, F), "west": face(fl_uv, F)}
		el.append(box([3.0, 12.6, 8.0], [13.0, 16.6, 8.0], fl_ns,
			rotation={"origin": [8.0, 12.6, 8.0], "axis": "y", "angle": 45}, light_emission=15))
		el.append(box([8.0, 12.6, 3.0], [8.0, 16.6, 13.0], fl_ew,
			rotation={"origin": [8.0, 12.6, 8.0], "axis": "y", "angle": 45}, light_emission=15))

	elif name == "undying":
		# Vex-style outstretched golden wings sweeping back from the upper shoulder blades.
		wf = face(_tile_uv("trim"), F)
		we = face(_tile_uv("body"), F)
		wbox = {"north": wf, "south": wf, "up": wf, "down": wf, "east": we, "west": we}
		for wx0, wx1, lx0, lx1, piv, ang in (
			(1.0, 6.2, 2.2, 6.2, [6.2, 8.2, 10.2], 22.5),
			(9.8, 15.0, 9.8, 13.8, [9.8, 8.2, 10.2], -22.5),
		):
			rot = {"origin": piv, "axis": "y", "angle": ang}
			el.append(box([wx0, 7.2, 9.8], [wx1, 9.4, 10.7], wbox, rotation=rot))
			el.append(box([lx0, 5.6, 9.9], [lx1, 7.3, 10.6], wbox, rotation=rot))
			if hi:
				tx0, tx1 = (0.3, 1.2) if ang > 0 else (14.8, 15.7)
				bx0, bx1 = (3.5, 6.2) if ang > 0 else (9.8, 12.5)
				el.append(box([wx0 + 0.2, 9.3, 9.7], [wx1, 10.0, 10.8], wbox, rotation=rot))
				el.append(box([tx0, 7.8, 9.85], [tx1, 9.7, 10.65], wbox, rotation=rot))
				el.append(box([bx0, 4.5, 9.95], [bx1, 5.7, 10.55], wbox, rotation=rot))

	return {
		"parent": "minecraft:block/block",
		"textures": {"particle": f"{MOD}:block/totem_statue_plinth", "plinth": f"{MOD}:block/totem_statue_plinth",
			"figure": f"{MOD}:block/totem_statue_{name}"},
		"elements": el,
	}


def build_atlas(name, grid16, grid32, pal, outline_chars, tiles_cfg, back_cfg, scale, extra_draw=None):
	"""Build a 32x32 (scale=1) or 64x64 (scale=2) block texture atlas from the held icon."""
	raw = grid16 if scale == 1 else grid32
	target_bot = 15 * scale
	dy = _ground_shift(raw, outline_chars, target_bot)
	shifted = _shift_grid(raw, dy)
	mask = _solid_mask(shifted, outline_chars)
	H, W = len(shifted), len(shifted[0])

	front = Image.new("RGBA", (W, H), (0, 0, 0, 0))
	fpx = front.load()
	for y in range(H):
		for x in range(W):
			if mask[y][x]:
				fpx[x, y] = rgba(pal[shifted[y][x]])
	if extra_draw:
		extra_draw(front, scale, dy)
	front = _dilate_rgba(front, mask, passes=4)

	back = _make_back_quad(shifted, mask, pal, back_cfg, scale, seed=101 + len(name) * 7 + scale)

	atlas = Image.new("RGBA", (32 * scale, 32 * scale), rgba(pal[tiles_cfg["body"][len(tiles_cfg["body"]) // 2]]))
	atlas.paste(front, (0, 0))
	atlas.paste(back, (16 * scale, 0))

	for tname, ramp in tiles_cfg.items():
		u0, v0, u1, v1 = TILE_RECTS[tname]
		tile = _render_swatch(u1 - u0, v1 - v0, ramp, pal, scale, seed=211 + hash((name, tname)) % 997, grain=(scale == 1))
		atlas.paste(tile, (u0 * scale, v0 * scale))

	if name == "warding":
		fu0, fv0, fu1, fv1 = TILE_RECTS["flame"]
		fw, fh = (fu1 - fu0) * scale, (fv1 - fv0) * scale
		fl = Image.new("RGBA", (fw, fh), (0, 0, 0, 0))
		flpx = fl.load()
		src = WT.ICON16 if scale == 1 else WT.ICON32
		c_off = 4 * scale
		for ry in range(fh):
			for rx in range(fw):
				ch = src[ry][c_off + rx]
				if ch in ("a", "b", "c", "d"):
					flpx[rx, ry] = rgba(WT.PALETTE[ch])
		atlas.paste(fl, (fu0 * scale, fv0 * scale))

	return atlas


# --- Original Undying Idol Front Grids (16x & 32x, in vanilla gold/emerald palette) ------------------

UNDYING_PAL = {"o": (133, 64, 15), "1": (160, 91, 35), "2": (197, 135, 66), "3": (209, 167, 93), "4": (234, 219, 132),
	"5": (248, 238, 165), "6": (253, 251, 238), "g": (65, 230, 127), "h": (0, 187, 70)}

UNDYING_16 = check([
	"....oooooooo....",
	"...o56666554o...",
	"...o43333332o...",
	"...o46g456g3o...",
	"...o3gh45gh2o...",
	"...o33454332o...",
	"..oo22343221oo..",
	".o654565554321o.",
	".o543444333221o.",
	"..oo33322221oo..",
	"....o433321o....",
	"....o332221o....",
	"....o21gh11o....",
	".....o4321o.....",
	".....o3221o.....",
	"......oooo......",
])

UNDYING_32 = check([
	"........oooooooooooooooo........",
	".......o5666666666655544o.......",
	"......o666665555555544432o......",
	"......o544333333333333222o......",
	"......o433333333333332221o......",
	"......o4466gg3345566gg321o......",
	"......o446ggh334556ggh321o......",
	"......o33gghh44455gghh221o......",
	"......o333444445544433221o......",
	"......o333344455544333211o......",
	"......o223334455543332211o......",
	".......oo22333444332211oo.......",
	"....ooooo2223344432211ooooo.....",
	"...o66554556666555544332211o....",
	"..o6655445566555544433322111o...",
	"..o5544434455444433332221111o...",
	"..o5443333344433332222211111o...",
	"...oo433322333322222111111oo....",
	".....ooo222222222211111ooo......",
	"........o4433333222211o.........",
	"........o4333322222111o.........",
	"........o3332222211111o.........",
	"........o3322221111111o.........",
	"........o2211gghh11111o.........",
	"........o2111ghhh11111o.........",
	".........o44333222111o..........",
	".........o43332221111o..........",
	"..........o332221111o...........",
	"..........o322211111o...........",
	"...........oo22111oo............",
	".............ooooo..............",
	"................................",
], 32)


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
		TT.BEGINNING, TT.BEGINNING_32, TT.BEGIN_PAL, "oG",
		{"body": "12345", "dark": "123", "trim": "ghH", "accent": "dD", "bright": "ZX", "head_top": "2345", "crown_top": "ghH"},
		{"body_ramp": "12345", "keep_chars": "GghH", "keep_y_max": 5, "belt_rows": (13, 14), "belt_ch": "1"},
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
	"undying": (
		UNDYING_16, UNDYING_32, UNDYING_PAL, "o",
		{"body": "12345", "dark": "o12", "trim": "23456", "accent": "hg", "bright": "456", "head_top": "23456"},
		{"body_ramp": "12345", "keep_chars": "", "belt_rows": (12, 13), "belt_ch": "1"},
		None,
	),
}

ORDER = ["warding", "keeping", "gathering", "fortification", "growth", "seeking", "beginning", "end", "herding", "clear_skies", "north_wind",
	"undying"]
ITEMS = {"warding": "totem_of_warding", "keeping": "totem_of_keeping", "gathering": "totem_of_gathering",
	"fortification": "totem_of_fortification", "growth": "totem_of_growth", "seeking": "totem_of_seeking",
	"beginning": "totem_of_the_beginning", "end": "totem_of_the_end", "herding": "totem_of_herding",
	"clear_skies": "totem_of_clear_skies", "north_wind": "totem_of_north_wind", "undying": "minecraft:totem_of_undying"}


def main():
	# 1. Plinth texture (16x & 32x).
	for s, base in ((1, RES / f"assets/{MOD}"), (2, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
		out = base / "textures/block"
		out.mkdir(parents=True, exist_ok=True)
		img = render(PLINTH, DEEP) if s == 1 else render32(PLINTH, DEEP, DEEP_MAT, smooth=False, bevel=1, grain=("deep",), seed=3, cf=True, grain_p=0.05)
		img.save(out / "totem_statue_plinth.png")
	print("wrote plinth (16x & 32x)")

	# 2. Compile all 12 totem statues (32x32 at 16x, 64x64 at 32x, plus greedy-meshed 16x & 32x models).
	for name in ORDER:
		g16, g32, pal, oc, tiles_cfg, back_cfg, extra_draw = STATUE_SPECS[name]
		for s, base in ((1, RES / f"assets/{MOD}"), (2, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
			out = base / "textures/block"
			out.mkdir(parents=True, exist_ok=True)
			atlas = build_atlas(name, g16, g32, pal, oc, tiles_cfg, back_cfg, s, extra_draw=extra_draw)
			atlas.save(out / f"totem_statue_{name}.png")
		counts = []
		for hi, raw, base in ((False, g16, RES / f"assets/{MOD}"), (True, g32, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
			mdir = base / "models/block"
			mdir.mkdir(parents=True, exist_ok=True)
			m = compile_statue_model(name, raw, oc, hi=hi)
			counts.append(len(m["elements"]))
			(mdir / f"totem_statue_{name}.json").write_text(json.dumps(m, indent="\t") + "\n", encoding="utf-8")
		print(f"compiled statue {name:14s} (16x: {counts[0]:3d} boxes, 32x: {counts[1]:3d} boxes)")

	# 3. Blockstate & loot table.
	variants = {}
	for name in ORDER:
		for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
			v = {"model": f"{MOD}:block/totem_statue_{name}"}
			if y:
				v["y"] = y
			variants[f"facing={facing},totem={name}"] = v
	(RES / f"assets/{MOD}/blockstates/totem_statue.json").write_text(json.dumps({"variants": variants}, indent="\t") + "\n", encoding="utf-8")

	entries = []
	for name in ORDER:
		item = ITEMS[name] if ":" in ITEMS[name] else f"{MOD}:{ITEMS[name]}"
		entries.append({"type": "minecraft:item", "name": item,
			"condition": {"type": "minecraft:all_of", "terms": [{"type": "minecraft:survives_explosion"},
				{"type": "minecraft:match_block", "blocks": f"{MOD}:totem_statue", "state": {"totem": name}}]}})
	loot = {"type": "minecraft:block", "pools": [{"entries": [{"type": "minecraft:alternatives", "children": entries}], "rolls": 1}],
		"random_sequence": f"{MOD}:blocks/totem_statue"}
	(RES / f"data/{MOD}/loot_table/blocks/totem_statue.json").write_text(json.dumps(loot, indent="\t") + "\n", encoding="utf-8")
	print("wrote blockstate and loot")


if __name__ == "__main__":
	main()
