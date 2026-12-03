#!/usr/bin/env python3
# dte:C6,B16
"""Totem statues — 1:1 icon-matched 3D voxel idols on a sleek 1px polished deepslate baseplate.

Each statue (all 11 custom totems + winged Totem of Undying) is sculpted in true 3D depth with a
direct 1:1 front elevation derived from its held icon (tools/warding-textures.py, tools/totems-textures.py)
at both 16x (32x32 block atlas, exact 16 px/block) and 32x (64x64 block atlas, exact 32 px/block,
with 0.5-unit sculpted 32x block model overrides). Never AI-generated; listed in docs/art-todo.md.

  python3 mods/bubbas_totems_artifacts/tools-local/make_statue_textures.py
"""
import importlib.util
import json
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
	"""Sleek 1px polished deepslate baseplate (y=0..1) so statues get 15 full units of height."""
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


# --- 32x32 (16x) / 64x64 (32x) Atlas Builder ---------------------------------------------------------
# Atlas layout (in 16x pixels; 32x is exactly 2x):
#   TL (0,0)-(16,16)   [UV 0..8, 0..8]   : Direct 1:1 front elevation from held icon (outer outline stripped & edge-dilated)
#   TR (16,0)-(32,16)  [UV 8..16, 0..8]  : Horizontally mirrored sculpted back elevation (clean back, no front eyes/emblem)
#   BL (0,16)-(16,32)  [UV 0..8, 8..16]  : 4x4 shaded material swatch tiles (side/extrusion faces)
#   BR (16,16)-(32,32) [UV 8..16, 8..16] : 6x6 head_top & crown_top tiles + optional transparent flame/accent tiles

TILE_RECTS = {
	"body":   (0, 16, 4, 20),
	"dark":   (4, 16, 8, 20),
	"trim":   (8, 16, 12, 20),
	"accent": (12, 16, 16, 20),
	"bright": (0, 20, 4, 24),
	"belt":   (4, 20, 8, 24),
	"wing":   (8, 20, 12, 24),
	"extra":  (12, 20, 16, 24),
	"head_top":  (16, 16, 22, 22),
	"crown_top": (22, 16, 28, 22),
	"flame":     (16, 24, 24, 28),
}


def _tile_uv(tile_name):
	u0, v0, u1, v1 = TILE_RECTS[tile_name]
	return [u0 * 0.5, v0 * 0.5, u1 * 0.5, v1 * 0.5]


def _solid_mask(grid, outline_chars):
	"""Return HxW bool grid of solid pixels (excludes '.' and background-touching outer silhouette outlines)."""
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
	"""Vertical shift (in grid pixels) so the solid bottom row rests flush on target_bot (y=1.0)."""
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
	"""Fill non-solid pixels with nearest solid color so UV edges never sample transparent or black."""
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
	"""Render a beveled shaded swatch tile (w*scale x h*scale) in the given ordered ramp (dark -> light)."""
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
	"""Build a cleanly sculpted, horizontally mirrored back elevation matching the icon silhouette."""
	H, W = len(grid), len(grid[0])
	img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
	px = img.load()
	rnd = random.Random(seed)
	body_ramp = back_cfg["body_ramp"]
	keep_chars = set(back_cfg.get("keep_chars", ""))
	keep_y_max = back_cfg.get("keep_y_max", 16)
	keep_wings = back_cfg.get("keep_wings", False)
	belt_y0, belt_y1 = back_cfg.get("belt_rows", (99, 99))
	belt_ch = back_cfg.get("belt_ch", "1")
	n = len(body_ramp)
	# Pre-roll 16x-grid grain so 32x uses clean 2x2 CF32J clumps instead of 1px noise.
	clump = [[rnd.choice((0, 0, 0, 0, 0, 0, 0, 1, -1)) for _ in range(16)] for _ in range(16)]
	for y in range(H):
		gy = y // scale
		for x in range(W):
			if not mask[y][x]:
				continue
			gx = x // scale
			ch = grid[y][x]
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


def build_atlas(name, grid16, grid32, pal, outline_chars, tiles_cfg, back_cfg, scale, extra_draw=None):
	"""Create a 32x32 (scale=1) or 64x64 (scale=2) block texture atlas for a totem statue."""
	raw = grid16 if scale == 1 else grid32
	target_bot = 15 if scale == 1 else 30
	dy = _ground_shift(raw, outline_chars, target_bot)
	shifted = _shift_grid(raw, dy)
	mask = _solid_mask(shifted, outline_chars)
	H, W = len(shifted), len(shifted[0])

	# Quadrant TL: exact 1:1 front elevation from held icon (outer silhouette outline stripped & dilated).
	front = Image.new("RGBA", (W, H), (0, 0, 0, 0))
	fpx = front.load()
	for y in range(H):
		for x in range(W):
			if mask[y][x]:
				fpx[x, y] = rgba(pal[shifted[y][x]])
	if extra_draw:
		extra_draw(front, scale, dy)
	front = _dilate_rgba(front, mask, passes=4)

	# Quadrant TR: horizontally mirrored clean sculpted back elevation.
	back = _make_back_quad(shifted, mask, pal, back_cfg, scale, seed=101 + len(name) * 7 + scale)

	atlas = Image.new("RGBA", (32 * scale, 32 * scale), rgba(pal[tiles_cfg["body"][len(tiles_cfg["body"]) // 2]]))
	atlas.paste(front, (0, 0))
	atlas.paste(back, (16 * scale, 0))

	# Quadrants BL + BR: shaded material swatch tiles.
	for tname, ramp in tiles_cfg.items():
		u0, v0, u1, v1 = TILE_RECTS[tname]
		tile = _render_swatch(u1 - u0, v1 - v0, ramp, pal, scale, seed=211 + hash((name, tname)) % 997, grain=(scale == 1))
		atlas.paste(tile, (u0 * scale, v0 * scale))

	# Warding transparent soul flame tile in BR (16,24)-(24,28) -> 8x4 (16x8 at 32x) so flame fills full y=12.5..16.5!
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

	return atlas, dy


# --- 1:1 Icon-Matched 3D Voxel Box Helper ------------------------------------------------------------

class Builder:
	"""Constructs 3D statue elements in icon coordinates (col 0..16 left-to-right, y 0..16 bottom-to-top)."""
	def __init__(self, tex="#figure"):
		self.tex = tex
		self.el = []

	def part(self, c0, c1, y0, y1, z0, z1, side="body", top=None, bot=None, front=None, back=None,
			omit=(), light=0, rot=None):
		"""Add a 3D voxel box spanning icon columns [c0, c1], height [y0, y1], depth [z0, z1]."""
		x0, x1 = 16.0 - c1, 16.0 - c0
		f_uv = front if front is not None else [c0 * 0.5, (16.0 - y1) * 0.5, c1 * 0.5, (16.0 - y0) * 0.5]
		b_uv = back if back is not None else [8.0 + x0 * 0.5, (16.0 - y1) * 0.5, 8.0 + x1 * 0.5, (16.0 - y0) * 0.5]
		s_uv = _tile_uv(side)
		t_uv = _tile_uv(top if top is not None else side)
		d_uv = _tile_uv(bot if bot is not None else side)
		fmap = {
			"north": face(f_uv, self.tex),
			"south": face(b_uv, self.tex),
			"east":  face(s_uv, self.tex),
			"west":  face(s_uv, self.tex),
			"up":    face(t_uv, self.tex),
			"down":  face(d_uv, self.tex),
		}
		for k in omit:
			fmap.pop(k, None)
		extra = {}
		if light:
			extra["light_emission"] = light
		if rot:
			extra["rotation"] = rot
		self.el.append(box([x0, y0, z0], [x1, y1, z1], fmap, **extra))

	def sym(self, c0, c1, y0, y1, z0, z1, **kw):
		"""Add a symmetric left/right pair of boxes at [c0, c1] and [16-c1, 16-c0]."""
		self.part(c0, c1, y0, y1, z0, z1, **kw)
		self.part(16.0 - c1, 16.0 - c0, y0, y1, z0, z1, **kw)


def _statue_elements(name, hi=False):
	"""Build all 3D voxel elements for each totem statue, matching its held icon 1:1 from straight-on."""
	P = "#plinth"
	b = Builder("#figure")
	b.el.extend(_baseplate(P, hi=hi))

	if name == "warding":
		# Tapered silver robe base (y=1..4), torso (y=4..8), draped cloak sleeves, recessed dark hood (y=9..13),
		# glowing cyan diamond ward rune (y=4..7), glowing soul-fire eyes, crossed soul flame (y=12.5..16.5).
		b.part(6, 10, 1, 2, 6.2, 9.8, side="body")
		b.part(5.5, 10.5, 2, 3, 6.0, 10.0, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Draped silver cloak sleeves flanking torso (matches ICON16 rows 8..11 / ICON32).
		b.sym(3, 5, 5, 8, 6.4, 9.6, side="body")
		b.sym(4, 5, 4, 5, 6.6, 9.4, side="body")
		if hi:
			b.sym(2.5, 3.0, 5.5, 7.5, 6.8, 9.2, side="body")
		# Proud 3D glowing cyan diamond ward rune matching icon rows 9..11 (y=4..7).
		if hi:
			b.part(6.0, 10.0, 4.5, 7.5, 5.2, 5.8, side="dark", omit=("south",))
			b.part(6.5, 9.5, 5.0, 7.0, 4.7, 5.2, side="bright", omit=("south",), light=12)
			b.part(7.5, 8.5, 4.0, 5.0, 4.9, 5.8, side="bright", omit=("south",), light=12)
			b.part(7.5, 8.5, 7.0, 8.0, 4.9, 5.8, side="bright", omit=("south",), light=12)
		else:
			b.part(6, 10, 5, 6, 4.9, 5.8, side="bright", omit=("south",), light=12)
			b.part(7, 9, 4, 5, 4.9, 5.8, side="bright", omit=("south",), light=12)
			b.part(7, 9, 6, 7, 4.9, 5.8, side="bright", omit=("south",), light=12)
		# Indented neck.
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		# Deep recessed silver hood (y=9..13): crown top + side walls + recessed dark face + glowing soul eyes.
		b.part(5, 11, 12, 13, 5.0, 11.0, side="body", top="head_top", bot="dark")
		b.sym(5, 6, 9, 12, 5.0, 11.0, side="body")
		b.part(6, 10, 9, 12, 6.4, 11.0, side="dark")
		# Glowing cyan slit eyes inside the recessed hood shadow (y=9..11).
		b.sym(6, 7, 9.5, 11.0, 6.15, 6.4, side="bright", omit=("south",), light=15)
		# Crossed-plane glowing soul flame rising from hood crown (y=12.5..16.5).
		fl_uv = _tile_uv("flame")
		fl_ns = {"north": face(fl_uv, "#figure"), "south": face(fl_uv, "#figure")}
		fl_ew = {"east": face(fl_uv, "#figure"), "west": face(fl_uv, "#figure")}
		b.el.append(box([4, 12.5, 8], [12, 16.5, 8], fl_ns,
			rotation={"origin": [8, 12.5, 8], "axis": "y", "angle": 45}, light_emission=15))
		b.el.append(box([8, 12.5, 4], [8, 16.5, 12], fl_ew,
			rotation={"origin": [8, 12.5, 8], "axis": "y", "angle": 45}, light_emission=15))

	elif name == "keeping":
		# Crying-obsidian vault keeper (y=1..14): tapered foot, torso, forward-folded obsidian arms hugging
		# a wide proud 3D gold-bound chest with dark lock, indented neck, head with front-only gold vault brow.
		b.part(6, 10, 1, 2, 6.2, 9.8, side="body")
		b.part(5, 11, 2, 3, 6.0, 10.0, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Folded obsidian arms curving forward around the gold-bound chest (y=4..7).
		b.sym(3, 5.2, 4, 7, 4.9, 9.0, side="body")
		if hi:
			b.sym(4.2, 5.2, 7.0, 7.6, 6.2, 9.4, side="body")
		# Proud 3D gold-bound vault chest (y=4..7, cols 5.2..10.8) matching KEEPING/KEEPING_32.
		b.part(5.5, 10.5, 4, 7, 4.5, 5.8, side="trim", top="trim", bot="trim", omit=("south",))
		if hi:
			b.part(7.3, 8.7, 5.0, 6.0, 4.25, 4.5, side="dark", omit=("south",))
		# Indented neck.
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		# Obsidian head (y=9..14) with proud front-only gold vault brow arch on 32x.
		b.part(6, 10, 9, 10, 5.4, 10.6, side="body")
		b.part(5, 11, 10, 14, 5.0, 11.0, side="body", top="head_top")
		if hi:
			b.part(6.0, 10.0, 13.0, 13.9, 4.72, 5.0, side="trim", omit=("south",))

	elif name == "gathering":
		# Polished copper idol (y=1..14): tapered foot, torso, true 3D hollow oxidized-copper pull-ring,
		# pure copper raised welcoming arms curving up beside head (y=6..10), head with centered patina brow mark.
		b.part(6, 10, 1, 3, 6.2, 9.8, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Pure copper raised cupped welcoming arms matching GATHERING rows 5..9 (y=6..10.5)!
		b.sym(3, 5, 6, 8, 6.8, 9.2, side="body")
		b.sym(2, 4, 7, 10, 6.75, 9.25, side="body")
		if hi:
			b.sym(1.5, 3.5, 10.0, 10.8, 6.9, 9.1, side="body")
		# True 3D hollow oxidized-copper pull-ring (4 flush-butted bars around an open recessed center, y=4..7).
		b.part(6, 10, 6.0, 7.0, 4.8, 5.8, side="trim", omit=("south",))
		b.part(6, 10, 4.0, 5.0, 4.8, 5.8, side="trim", omit=("south",))
		b.part(6, 7.0, 5.0, 6.0, 4.8, 5.8, side="trim", omit=("south",))
		b.part(9.0, 10, 5.0, 6.0, 4.8, 5.8, side="trim", omit=("south",))
		# Indented neck.
		b.part(6.5, 9.5, 8, 9, 6.4, 9.6, side="dark")
		# Copper head (y=9..14) with centered front-only patina forehead crest on 32x.
		b.part(6, 10, 9, 10, 5.4, 10.6, side="body")
		b.part(5, 11, 10, 14, 5.0, 11.0, side="body", top="head_top")
		if hi:
			b.part(6.0, 10.0, 13.0, 13.9, 4.72, 5.0, side="trim", omit=("south",))

	elif name == "fortification":
		# Dark netherite bastion sentinel (y=1..14.5): sturdy netherite foot, torso, broad armored pauldrons &
		# braced arms, REAL POINTED 3D GOLD-RIMMED LAPIS HEATER SHIELD, indented neck, dark great-helm with
		# recessed visor slit, TWO glowing ember eyes, and crisp gold brow band!
		b.part(6, 10, 1, 2, 6.0, 10.0, side="body")
		b.part(5.5, 10.5, 2, 3, 5.9, 10.1, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Heavy armored shoulder pauldrons + braced forearms (matches FORTIFICATION rows 8..11).
		b.sym(3, 5, 5, 8, 5.6, 10.4, side="body")
		b.sym(4, 5, 4, 5, 6.2, 9.8, side="body")
		if hi:
			b.sym(2.5, 3.0, 5.5, 7.8, 6.0, 10.0, side="body")
			b.sym(3.2, 4.0, 4.5, 5.0, 6.4, 9.6, side="body")
		# REAL POINTED 3D GOLD-RIMMED LAPIS HEATER SHIELD (proud at z=4.7..5.8, disjoint V-taper tiers!).
		if hi:
			# 5-tier smooth V-taper matching FORTIFICATION_32 rows 17..25 (y=3.0..7.5)!
			b.part(5.5, 10.5, 5.0, 7.5, 4.7, 5.8, side="trim", top="trim", omit=("south",))
			b.part(6.0, 10.0, 4.5, 5.0, 4.7, 5.8, side="trim", omit=("south",))
			b.part(6.5, 9.5, 4.0, 4.5, 4.7, 5.8, side="trim", omit=("south",))
			b.part(7.0, 9.0, 3.5, 4.0, 4.7, 5.8, side="trim", omit=("south",))
			b.part(7.5, 8.5, 3.0, 3.5, 4.7, 5.8, side="trim", omit=("south",))
		else:
			# Crisp 16x pointed heater shield matching FORTIFICATION rows 9..12 (y=3..7): broad body + V-tip!
			b.part(6, 10, 4, 7, 4.8, 5.8, side="trim", top="trim", omit=("south",))
			b.part(7, 9, 3, 4, 4.8, 5.8, side="trim", omit=("south",))
		# Indented neck.
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		# Dark netherite great-helm (y=9..14 at 16x, 9..14.5 at 32x) with recessed dark visor & 2 glowing ember eyes!
		if hi:
			b.part(6, 10, 9.0, 9.5, 5.2, 10.8, side="body")
			b.part(5, 11, 9.5, 10.5, 5.0, 11.0, side="body")
			b.sym(5, 5.4, 10.5, 12.0, 5.0, 11.0, side="body")
			b.part(5.4, 10.6, 10.5, 12.0, 5.6, 11.0, side="dark")
			b.sym(5.4, 7.0, 10.5, 11.5, 5.35, 5.6, side="bright", omit=("south",), light=12)
			b.part(5, 11, 12.0, 14.0, 4.85, 11.0, side="body", top="crown_top")
			b.part(5.5, 10.5, 14.0, 14.5, 5.2, 10.8, side="body", top="crown_top")
		else:
			b.part(6, 10, 9, 10, 5.2, 10.8, side="body")
			b.part(5, 11, 10, 11, 5.0, 11.0, side="body")
			b.sym(5, 5.4, 11, 13, 5.0, 11.0, side="body")
			b.part(5.4, 10.6, 11, 13, 5.6, 11.0, side="dark")
			b.sym(5.4, 7.0, 11.0, 12.0, 5.35, 5.6, side="bright", omit=("south",), light=12)
			b.part(5, 11, 13.0, 14.0, 4.9, 11.0, side="body", top="crown_top")

	elif name == "growth":
		# Warm amber dryad (y=1..15): rooted amber base, torso, horizontal tapered wooden branch arms,
		# proud 3D dark-outlined Y-shaped 2-leaf green sprout, indented neck, amber head, domed leafy canopy + blossom!
		b.part(4, 12, 1, 2, 5.6, 10.4, side="body")
		b.part(5, 11, 2, 8, 5.8, 10.2, side="body", top="dark")
		# Horizontal outstretched tapered wooden branch arms (matches GROWTH rows 8..10, y=6..8).
		b.sym(3, 5, 6, 7.5, 6.9, 9.1, side="body")
		b.sym(2, 3, 6.1, 7.2, 7.1, 8.9, side="body")
		# Proud 3D Y-shaped 2-leaf green sprout (matches GROWTH rows 8..11, y=4..8).
		b.part(6, 10, 5, 7.5, 5.1, 5.8, side="trim", omit=("south",))
		b.part(7, 9, 4, 5, 5.1, 5.8, side="trim", omit=("south",))
		# Indented neck + warm amber head (y=8..12).
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		b.part(5, 11, 9, 12, 5.0, 11.0, side="body")
		# Domed leafy canopy (y=12..15) + nestled off-center pink/gold blossom on viewer's right (cols 8..12)!
		b.part(3, 13, 12, 14, 4.6, 11.4, side="trim", top="crown_top", bot="trim")
		b.part(4, 12, 14, 15, 5.2, 10.8, side="trim", top="crown_top")
		if hi:
			# Sculpted proud blossom cluster nestled cleanly inside the right side of the leafy canopy (0 z-fight!).
			b.part(8.2, 11.8, 14.0, 15.3, 4.7, 8.0, side="accent", top="bright", omit=("down",))

	elif name == "seeking":
		# Hooded lapis navigator (y=1..14): tapered lapis base, compact cloaked arms, BIG proud 3D gold-bezeled
		# white pocket compass with diagonal needle, indented neck, rounded lapis hood with dark cavity & glowing gold eyes.
		b.part(6, 10, 1, 2, 6.2, 9.8, side="body")
		b.part(5, 11, 2, 3, 6.0, 10.0, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Compact cloaked arms flanking the compass (y=4..7.5).
		b.sym(3, 5, 4, 7.5, 6.2, 9.8, side="body")
		# Large proud 3D gold-bezeled pocket compass (matches SEEKING rows 8..13, y=3..8, cols 5..11!).
		b.part(5.5, 10.5, 3.0, 7.5, 4.8, 5.8, side="trim", top="trim", bot="trim", omit=("south",))
		if hi:
			b.part(6.0, 10.0, 7.5, 8.0, 5.0, 5.8, side="trim", omit=("south",))
			b.part(6.0, 10.0, 2.5, 3.0, 5.0, 5.8, side="trim", omit=("south",))
		# Indented neck.
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		# Recessed dark lapis hood (y=9..14) with sleek flush gold brow arch cleanly inside the rounded hood!
		b.part(5, 11, 13, 14, 5.0, 11.0, side="body", top="head_top", bot="dark")
		b.sym(5, 6, 9, 13, 5.0, 11.0, side="body")
		b.part(6, 10, 9, 13, 6.2, 11.0, side="dark")
		# Glowing gold eyes inside the recessed hood shadow (exact icon eye row y=11..12).
		b.sym(6, 7, 11.0, 12.0, 5.95, 6.2, side="trim", omit=("south",), light=12)
		if hi:
			# Subtle rounded lapis hood crown top (no baseball-cap visor overhang!).
			b.part(5.8, 10.2, 14.0, 14.5, 5.6, 10.4, side="body", top="head_top")

	elif name == "beginning":
		# Emerald Overworld monolith (y=1..15): emerald base, torso, architectural blocky pillar arms,
		# proud 3D framed Overworld grass-block chest emblem, indented neck, emerald head with glowing amethyst eyes,
		# overhanging lush mossy grass-turf crown!
		b.part(5, 11, 1, 3, 6.0, 10.0, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Blocky architectural emerald monolith pillar arms (matches BEGINNING rows 8..12, y=3..8).
		b.sym(3, 5, 3, 8, 6.0, 10.0, side="body")
		# Proud 3D Overworld grass-block chest emblem (matches BEGINNING rows 9..12, y=3..7).
		b.part(6, 10, 3.5, 5.5, 4.9, 5.8, side="accent", bot="accent", omit=("south",))
		b.part(5.8, 10.2, 5.5, 7.2, 4.7, 5.8, side="trim", top="trim", bot="trim", omit=("south",))
		# Indented neck + emerald head (y=8..12) + glowing amethyst eyes.
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		b.part(5, 11, 9, 12, 5.0, 11.0, side="body")
		b.sym(6, 7, 10.0, 11.2, 4.8, 5.0, side="bright", omit=("south",), light=12)
		# Overhanging lush mossy grass-turf cap (matches BEGINNING rows 0..3, y=12..15).
		b.part(3, 13, 12, 14, 4.6, 11.4, side="trim", top="crown_top", bot="trim")
		b.part(4, 12, 14, 15, 5.2, 10.8, side="trim", top="crown_top")

	elif name == "end":
		# Tall regal amethyst End-idol (y=1..15): tapered amethyst foot, torso, sleek elongated hanging Enderman arms,
		# proud 3D framed gleaming Ender Pearl, indented neck, obsidian Enderman face with glowing magenta slit eyes,
		# sleek 3-spire front end-stone tiara!
		b.part(7, 9, 1, 2, 6.4, 9.6, side="body")
		b.part(6, 10, 2, 3, 6.1, 9.9, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Sleek elongated hanging Enderman arms (matches END rows 8..12, y=3.5..8).
		b.sym(3, 5, 3.5, 8, 6.8, 9.2, side="body")
		# Proud 3D gleaming Ender Pearl (matches END rows 9..11, y=4.5..7.5).
		b.part(6, 10, 4.5, 7.5, 4.9, 5.8, side="bright", top="bright", bot="bright", omit=("south",))
		if hi:
			b.part(6.8, 9.2, 5.2, 6.8, 4.65, 4.9, side="bright", omit=("south",))
		# Indented neck + obsidian Enderman head (y=8..12) + glowing magenta slit eyes.
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		b.part(5, 11, 9, 12, 5.0, 11.0, side="accent", top="accent")
		b.sym(5.2, 7.0, 10.0, 11.0, 4.8, 5.0, side="extra", omit=("south",), light=12)
		# Sleek regal 3-spire front end-stone tiara (matches END rows 0..3, y=12..15.5; NO back castle posts!).
		b.part(4, 12, 12, 13, 5.0, 11.0, side="trim", top="crown_top", bot="trim")
		b.part(7, 9, 13, 15, 5.0, 6.2, side="trim", top="crown_top")
		b.sym(4, 5.2, 13, 14.3, 5.0, 6.2, side="trim", top="crown_top")
		if hi:
			b.part(7.5, 8.5, 15.0, 15.5, 5.15, 6.05, side="trim", top="crown_top")
			b.sym(4.2, 5.0, 14.3, 14.8, 5.15, 6.05, side="trim", top="crown_top")

	elif name == "herding":
		# Ruby shepherd ram (y=1..15): tapered ruby base, torso, cozy tucked arms, proud 3D flared golden pasture bell
		# with hanging clapper, indented neck, ruby face, domed white wool fleece cap, open-curled arched ivory ram horns!
		b.part(6, 10, 1, 2, 6.2, 9.8, side="body")
		b.part(5, 11, 2, 3, 6.0, 10.0, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Cozy tucked arms cradling the bell (matches HERDING rows 8..11, y=4.5..7.5).
		b.sym(2.5, 5, 4.5, 7.5, 6.4, 9.6, side="body")
		# Proud 3D flared golden pasture bell + hanging clapper (matches HERDING rows 7..11, y=4..8.5).
		b.part(6.2, 9.8, 6.0, 8.2, 4.9, 5.8, side="bright", top="bright", omit=("south",))
		b.part(5.5, 10.5, 5.0, 6.0, 4.65, 5.8, side="bright", top="bright", bot="bright", omit=("south",))
		b.part(7.2, 8.8, 4.2, 5.0, 4.95, 5.8, side="bright", bot="bright", omit=("south",))
		# Indented neck + ruby head (y=8..13).
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		b.part(5.5, 10.5, 9, 13, 5.0, 11.0, side="body")
		# Domed white wool fleece cap (matches HERDING rows 1..2, y=13..15.2).
		b.part(5.0, 11.0, 13.0, 14.2, 4.8, 11.2, side="trim", top="crown_top", bot="trim")
		b.part(6.0, 10.0, 14.2, 15.2, 5.4, 10.6, side="trim", top="crown_top")
		# Open-curled arched C-shaped ivory ram horns with crisp air gap beside ruby cheeks (matches HERDING rows 2..6!).
		b.sym(3.5, 5.5, 12.8, 14.0, 6.0, 8.2, side="accent", top="accent", bot="accent")
		b.sym(2.0, 4.0, 10.5, 13.0, 5.8, 7.8, side="accent", top="accent", bot="accent")
		b.sym(2.4, 4.2, 9.5, 10.5, 5.3, 7.2, side="accent", bot="accent", front=_tile_uv("accent"))
		if hi:
			b.sym(3.0, 4.2, 9.2, 10.0, 4.7, 5.3, side="accent", top="accent", bot="accent", front=_tile_uv("accent"))

	elif name == "clear_skies":
		# Pearlescent sun-idol (y=1..15): tapered quartz base, torso, outstretched golden-crested feathered sun-wings,
		# proud 3D gold-bezeled sun-in-sky medallion, indented neck, quartz head, radiant 3-ray golden sunburst tiara!
		b.part(7, 9, 1, 2, 6.4, 9.6, side="body")
		b.part(6, 10, 2, 3, 6.1, 9.9, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Outstretched golden-crested feathered sun-wings (matches CLEAR_SKIES rows 8..10, y=5..8).
		b.sym(1.5, 5, 7.0, 8.0, 7.2, 8.8, side="trim", top="trim")
		b.sym(1.0, 5, 6.0, 7.0, 7.1, 8.9, side="body", top="body", bot="body")
		b.sym(2.0, 5, 5.0, 6.0, 7.25, 8.75, side="body", bot="body")
		if hi:
			b.sym(0.5, 1.0, 6.2, 7.4, 7.3, 8.7, side="body")
		# Proud 3D gold-bezeled sun-in-sky medallion (matches CLEAR_SKIES rows 8..11, y=4..8).
		b.part(5.5, 10.5, 4.2, 7.8, 4.85, 5.8, side="trim", top="trim", bot="trim", omit=("south",))
		if hi:
			b.part(7.0, 9.0, 5.5, 7.0, 4.65, 4.85, side="trim", omit=("south",))
		# Indented neck + pearlescent head (y=8..12).
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		b.part(5, 11, 9, 12, 5.0, 11.0, side="body")
		# Radiant 3-ray golden sunburst tiara (matches CLEAR_SKIES rows 0..3, y=12..15.5; NO back turrets!).
		b.part(4, 12, 12, 13, 5.0, 11.0, side="trim", top="crown_top", bot="trim")
		b.part(6.8, 9.2, 13, 15, 5.0, 6.2, side="trim", top="crown_top")
		b.sym(3.2, 5.0, 13, 14.3, 5.0, 6.2, side="trim", top="crown_top")
		if hi:
			b.part(7.4, 8.6, 15.0, 15.6, 5.15, 6.05, side="trim", top="crown_top")
			b.sym(3.5, 4.5, 14.3, 14.8, 5.15, 6.05, side="trim", top="crown_top")

	elif name == "north_wind":
		# Diamond glacial glider-idol (y=1..15): tapered icicle base, torso, swept-up frost-crystal glider pinions,
		# proud 3D cobalt-backed 8-point snowflake medallion, indented neck, diamond head, crisp 3-peak icicle tiara!
		b.part(7, 9, 1, 2, 6.4, 9.6, side="body")
		b.part(6, 10, 2, 3, 6.1, 9.9, side="body")
		b.part(5, 11, 3, 8, 5.8, 10.2, side="body", top="dark")
		# Swept-up frost-crystal glider pinions rising beside the head (matches NORTH_WIND rows 5..9, y=6..11!).
		b.sym(3.0, 5.0, 6.5, 8.0, 7.2, 8.8, side="body")
		b.sym(1.5, 3.5, 7.5, 9.2, 7.25, 8.75, side="body")
		b.sym(0.8, 2.5, 9.0, 10.8, 7.35, 8.65, side="trim", top="trim")
		if hi:
			b.sym(0.5, 1.5, 10.8, 11.6, 7.5, 8.5, side="trim", top="trim")
		# Proud 3D cobalt-backed 8-point snowflake medallion (matches NORTH_WIND rows 8..11, y=4..8).
		b.part(5.5, 10.5, 4.0, 8.0, 4.9, 5.8, side="accent", top="accent", bot="accent", omit=("south",))
		# Indented neck + diamond head (y=8..12).
		b.part(6, 10, 8, 9, 6.4, 9.6, side="dark")
		b.part(5, 11, 9, 12, 5.0, 11.0, side="body")
		# Crisp 3-peak front icicle tiara (matches NORTH_WIND rows 0..3, y=12..15.5; NO back posts!).
		b.part(4, 12, 12, 13, 5.0, 11.0, side="trim", top="crown_top", bot="trim")
		b.part(7.0, 9.0, 13, 15, 5.0, 6.2, side="trim", top="crown_top")
		b.sym(3.2, 5.0, 13, 14.3, 5.0, 6.2, side="trim", top="crown_top")
		if hi:
			b.part(7.5, 8.5, 15.0, 15.7, 5.15, 6.05, side="trim", top="crown_top")
			b.sym(3.5, 4.5, 14.3, 14.9, 5.15, 6.05, side="trim", top="crown_top")

	return {
		"parent": "minecraft:block/block",
		"textures": {"particle": f"{MOD}:block/totem_statue_plinth", "plinth": f"{MOD}:block/totem_statue_plinth",
			"figure": f"{MOD}:block/totem_statue_{name}"},
		"elements": b.el,
	}


# --- Per-Totem Atlas Specifications ------------------------------------------------------------------

def _seeking_needle_draw(img, scale, dy):
	"""Paint Seeking's crisp diagonal compass needle (frame 04) onto the front dial."""
	centre = TT.dial_centre(TT.SEEKING)
	# Shift needle center by dy pixels vertically to match grounded front grid.
	cx, cy = centre[0] * scale, centre[1] * scale + dy
	px = img.load()
	H, W = img.size[1], img.size[0]
	import math
	angle = 2 * math.pi * 4 / 16  # crisp diagonal/east-northeast needle matching held icon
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
		{"body_ramp": "12345", "keep_chars": "LlmnKky", "keep_y_max": 5, "belt_rows": (12, 13), "belt_ch": "1"},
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
}


# --- Totem of Undying Statue (on the same sleek 1px baseplate, tall illager idol + Vex wings) --------

UNDYING_PAL = {"o": (133, 64, 15), "1": (160, 91, 35), "2": (197, 135, 66), "3": (209, 167, 93), "4": (234, 219, 132),
	"5": (248, 238, 165), "6": (253, 251, 238), "g": (65, 230, 127), "h": (0, 187, 70)}
UNDYING_MAT = {**{k: "gold" for k in "o123456"}, "g": "gem", "h": "gem"}
UNDYING_FIG = check([
	"45555554" + "55555554",
	"43333332" + "44444433",
	"36g336g3" + "44443333",
	"3gh44gh2" + "43333332",
	"33444332" + "33333222",
	"22333221" + "22222211",
	"66555554" + "433332" + "56",
	"65555543" + "433332" + "45",
	"55555443" + "433322" + "34",
	"55554443" + "332222" + "54",
	"55544433" + "11gh11" + "32",
	"55444333" + "433332" + "33",
	"54443332" + "433322" + "33",
	"44433322" + "332222" + "33",
	"56555543" + "322221" + "33",
	"44433322" + "111111" + "33",
])


def undying_model(hi=False):
	P, F = "#plinth", "#figure"
	head_side = face([8, 0, 16, 6], F)
	band = face([0, 14, 8, 16], F)
	wing_face = face([0, 14, 5, 16], F)
	wing_edge = face([14, 9, 16, 11], F)
	wing_box = {"north": wing_face, "south": wing_face, "up": wing_face, "down": wing_face,
		"east": wing_edge, "west": wing_edge}
	el = _baseplate(P, hi=hi) + [
		# Tapered lower idol foot (y=1..3.5) + tall golden illager torso (y=3.5..9).
		box([6, 1, 6.2], [10, 3.5, 9.8], {"north": face([9, 8, 13, 10], F), "south": face([9, 13, 13, 15], F),
			"east": face([8, 13, 12, 15], F), "west": face([8, 13, 12, 15], F)}),
		box([5, 3.5, 5.8], [11, 9.0, 10.2], {"north": face([8, 6, 14, 11], F), "south": face([8, 11, 14, 16], F),
			"east": face([8, 11, 12, 16], F), "west": face([8, 11, 12, 16], F), "down": face([8, 14, 14, 15], F)}),
		# Crossed Villager/Illager arms folded across the chest (y=5.8..8.0).
		box([4.2, 5.8, 4.7], [11.8, 8.0, 6.6], {"north": band, "south": band, "up": band, "down": band,
			"east": wing_edge, "west": wing_edge}),
		# Tall iconic golden illager head (y=9..15).
		box([4, 9, 4.5], [12, 15, 11.5], {"north": face([0, 0, 8, 6], F), "south": head_side, "east": head_side, "west": head_side,
			"up": face([0, 6, 8, 14], F), "down": face([0, 6, 8, 14], F)}),
		# Long illager nose.
		box([7, 9, 3.5], [9, 12, 4.5], {"north": face([14, 6, 16, 9], F), "east": face([14, 6, 15, 9], F), "west": face([14, 6, 15, 9], F),
			"up": face([14, 6, 16, 7], F), "down": face([14, 8, 16, 9], F)}),
	]
	# Outstretched golden Vex-style wings sweeping back from shoulder blades.
	for wx0, wx1, lx0, lx1, piv, ang in (
		(1.2, 6.2, 2.4, 6.2, [6.2, 8.2, 10.2], 22.5),
		(9.8, 14.8, 9.8, 13.6, [9.8, 8.2, 10.2], -22.5),
	):
		rot = {"origin": piv, "axis": "y", "angle": ang}
		el.append(box([wx0, 7.2, 9.8], [wx1, 9.4, 10.7], wing_box, rotation=rot))
		el.append(box([lx0, 5.6, 9.9], [lx1, 7.3, 10.6], wing_box, rotation=rot))
		if hi:
			tx0, tx1 = (0.5, 1.4) if ang > 0 else (14.6, 15.5)
			bx0, bx1 = (3.6, 6.2) if ang > 0 else (9.8, 12.4)
			el.append(box([wx0 + 0.2, 9.3, 9.7], [wx1, 10.0, 10.8], wing_box, rotation=rot))
			el.append(box([tx0, 7.8, 9.85], [tx1, 9.7, 10.65], wing_box, rotation=rot))
			el.append(box([bx0, 4.5, 9.95], [bx1, 5.7, 10.55], wing_box, rotation=rot))
	if hi:
		brow = {d: face([0, 1, 8, 2], F) for d in ("north", "east", "west", "up", "down")}
		el.append(box([4.4, 13.0, 4.1], [11.6, 14.0, 4.5], brow))
		for ex0, ex1, u0 in ((5.0, 6.8, 1), (9.2, 11.0, 5)):
			el.append(box([ex0, 11.1, 4.25], [ex1, 12.9, 4.5], {d: face([u0, 2, u0 + 2, 4], F) for d in ("north", "east", "west", "up", "down")}))
		for cx0, cx1 in ((3.95, 4.55), (11.45, 12.05)):
			el.append(box([cx0, 5.65, 4.6], [cx1, 8.15, 6.75], {d: wing_edge for d in ("north", "south", "east", "west", "up", "down")}))
		ubelt_dark = face([8, 15, 14, 16], F)
		ubelt = {"north": face([8, 10, 14, 11], F), "south": ubelt_dark, "east": ubelt_dark, "west": ubelt_dark,
			"up": ubelt_dark, "down": ubelt_dark}
		el.append(box([4.8, 3.6, 5.6], [11.2, 4.45, 10.4], ubelt))
		el.append(box([7.0, 3.63, 5.25], [9.0, 4.5, 5.6], {d: face([10, 10, 12, 11], F) for d in ("north", "east", "west", "up", "down")}))
	return {
		"parent": "minecraft:block/block",
		"textures": {"particle": f"{MOD}:block/totem_statue_plinth", "plinth": f"{MOD}:block/totem_statue_plinth",
			"figure": f"{MOD}:block/totem_statue_undying"},
		"elements": el,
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

	# 2. All 11 custom totem statues (32x32 at 16x, 64x64 at 32x, plus 16x & 32x block models).
	for name, (g16, g32, pal, oc, tiles_cfg, back_cfg, extra_draw) in STATUE_SPECS.items():
		for s, base in ((1, RES / f"assets/{MOD}"), (2, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
			out = base / "textures/block"
			out.mkdir(parents=True, exist_ok=True)
			atlas, _ = build_atlas(name, g16, g32, pal, oc, tiles_cfg, back_cfg, s, extra_draw=extra_draw)
			atlas.save(out / f"totem_statue_{name}.png")
		for hi, base in ((False, RES / f"assets/{MOD}"), (True, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
			mdir = base / "models/block"
			mdir.mkdir(parents=True, exist_ok=True)
			(mdir / f"totem_statue_{name}.json").write_text(json.dumps(_statue_elements(name, hi=hi), indent="\t") + "\n", encoding="utf-8")
		print("wrote statue", name, "(16x & 32x)")

	# 3. Totem of Undying statue.
	for s, base in ((1, RES / f"assets/{MOD}"), (2, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
		out = base / "textures/block"
		img = render(UNDYING_FIG, UNDYING_PAL) if s == 1 else render32(UNDYING_FIG, UNDYING_PAL, UNDYING_MAT, smooth=False, bevel=1,
			grain=("gold",), seed=41, cf=True, grain_p=0.04)
		img.save(out / "totem_statue_undying.png")
	for hi, base in ((False, RES / f"assets/{MOD}"), (True, RES / f"resourcepacks/{MOD}_32x/assets/{MOD}")):
		mdir = base / "models/block"
		mdir.mkdir(parents=True, exist_ok=True)
		(mdir / "totem_statue_undying.json").write_text(json.dumps(undying_model(hi=hi), indent="\t") + "\n", encoding="utf-8")
	print("wrote statue undying (16x & 32x)")

	# 4. Blockstate & loot table.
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
