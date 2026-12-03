# dte:C1,B16,B17
"""Zombified Boss Piglin art (specs/boss-piglin.md): the boss's skin and cape turned zombified, 16x and 32x.

Made the way vanilla turns piglin.png into zombified_piglin.png: the skin recoloured to the zombified piglin's pink
ramp, green rot veins over the flesh, half the face rotted down to the skull (the mob's right, as vanilla), exposed
ribs on the chest, the tusks bone-grey, the leather faded. Input is the boss's committed skin at each size
(make_boss_piglin_textures.py), mapped texel by texel through the same 3D box layout, so veins run across faces.
The 32x head box and ears are Faithful 32x's zombified piglin head (CREDITS.md), as the boss's 32x head is
Faithful 32x's piglin head; the rest of the 32x is the boss's 32x run through the same steps.
The cape: faded crimson, tarnished gold, a ragged hem and a few moth holes (transparent; the renderer draws it cutout).

Usage: python3 make_zombified_boss_piglin_textures.py
Faithful 32x comes from tools/faithful32.py (FAITHFUL32=<zip or folder>, else fetched and cached); without it the
committed 32x skin is kept. Needs Pillow.
"""
import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import make_boss_piglin_textures as B  # noqa: E402

F32_ZOMBIFIED = "entity/piglin/zombified_piglin.png"

# --- palette (vanilla zombified piglin's colours) ---------------------------------------------------------------------

hx = B.hx
ZSKIN = [hx(c) for c in ("f19e98", "e6918b", "e67973", "e4686a", "c6615a", "be504d", "8d3937")]
ZLEATHER = [hx(c) for c in ("94634a", "784632", "613726", "4a2a1c", "30190f")]
BONE = [hx(c) for c in ("e0e0e0", "d3d3d3", "cacaca", "bcbcbc", "a5a5a5", "979797", "797676", "524e4e", "423c3c")]
GREEN = [hx(c) for c in ("698e45", "617b32", "546224")]
GORE = [hx(c) for c in ("8d3937", "803534")]
ZNOSTRIL = [hx(c) for c in ("5b301e", "803534", "423c3c")]
TENDON = [hx(c) for c in ("fff2f6", "f3e4e9", "d1aaaa", "c6878b")]
# the cape: faded crimson, tarnished gold
ZRED = [hx(c) for c in ("a8463d", "8a342f", "6c2723", "511c19", "36110f")]
ZGOLD = [hx(c) for c in ("e8d98a", "cdb03a", "a8772a", "74491a")]


def pairs(src, dst):
	"""Colour pairs for a ramp and its 32x half-step ramp."""
	return list(zip(src, dst)) + list(zip(B.fine(src), B.fine(dst)))


SKIN_MAP = (pairs(B.SKIN, ZSKIN) + pairs(B.LEATHER, ZLEATHER) + pairs(B.GOLD, B.GOLD) + pairs(B.HOOF, B.HOOF)
		+ pairs(B.IVORY, [BONE[0], BONE[2], BONE[4]]) + pairs(B.RED, B.RED) + pairs(B.NOSTRIL, ZNOSTRIL)
		+ [(B.SCAR, TENDON[1]), (B.EYE, hx("f3ebe9"))])
CAPE_MAP = pairs(B.RED, ZRED) + pairs(B.GOLD, ZGOLD) + [(hx("fff4d6"), BONE[0]), (hx("d8cfae"), BONE[3])]


def mapper(table):
	cache = {}

	def go(c):
		c = c[:3]
		if c not in cache:
			src, dst = min(table, key=lambda p: sum((p[0][k] - c[k]) ** 2 for k in range(3)))
			cache[c] = dst
		return cache[c]
	return go


SKIN_OF = mapper(SKIN_MAP)
CAPE_OF = mapper(CAPE_MAP)
SKIN_SET = set(B.SKIN) | set(B.fine(B.SKIN)) | {B.SCAR}

# --- smooth 3D value noise (veins and blobs continue across a box's faces) ---------------------------------------------


def _lattice(x, y, z, seed):
	return B.h01(x * 73856093 ^ z * 19349663, y * 83492791 + seed, seed)


def noise(p, scale, seed):
	x, y, z = (c / scale for c in p)
	x0, y0, z0 = math.floor(x), math.floor(y), math.floor(z)
	fx, fy, fz = x - x0, y - y0, z - z0
	sx, sy, sz = (t * t * (3 - 2 * t) for t in (fx, fy, fz))
	acc = 0.0
	for dx in (0, 1):
		for dy in (0, 1):
			for dz in (0, 1):
				w = (sx if dx else 1 - sx) * (sy if dy else 1 - sy) * (sz if dz else 1 - sz)
				acc += w * _lattice(x0 + dx, y0 + dy, z0 + dz, seed)
	return acc


VEIN_SCALE = 4.5   # model units per noise cell: how tight the vein loops are
VEIN_ZONES = 7.0   # a second, coarser noise leaves some flesh clean
VEIN_ZONE_CUT = 0.5


def vein_side(p):
	"""True/False either side of the vein contours; None where no veins run."""
	if noise(p, VEIN_ZONES, 23) < VEIN_ZONE_CUT:
		return None
	return noise(p, VEIN_SCALE, 17) > 0.5


# --- the mob's right half of the face is skull --------------------------------------------------------------------------


def skull(part, name, face, p):
	"""Whether a head texel (p in head space) is bare skull: the mob's right side of the face, snout and brow, as vanilla."""
	if part != "head":
		return False
	x, y, z = p
	edge = -0.6 + 1.4 * (noise((0.0, y, z), 2.2, 41) - 0.5)
	if name in ("tusk_r", "tusk_l"):
		return False
	if name == "head":
		return x < edge and z < 1.0 + 2.0 * noise((x, y, 0.0), 2.5, 43) and face != "south"
	return x < edge - 0.6


def bone(face, p, iu, iv, r):
	"""Bone shade: lit from the front-top-left like the skin, a little grain."""
	g = B.grain(iu, iv, r, 61)
	base = {"north": 1.2, "up": 0.6, "west": 2.6, "east": 2.6, "down": 4.6, "south": 3.0}[face]
	return B.ramp(BONE, base + g * 0.8 + max(0.0, p[1] + 2.0) * 0.4)


def skull_detail(name, face, p, r):
	"""Eye socket and nostril holes in the skull; None elsewhere."""
	x, y, z = p
	if name == "head" and face == "north" and abs(x + 3) < 1 and -5 <= y < -3:
		return BONE[8] if y < -4 or r == 2 and y < -3.5 else BONE[7]
	if name == "snout" and face == "north" and abs(x + 2) < 0.5 and -3 <= y < -1:
		return BONE[8]
	return None


# --- ribs on the chest --------------------------------------------------------------------------------------------------

RIBS = (1.5, 5.5, 3.0, 8.0)  # x0, x1, y0, y1 on the torso's front (model units)


def ribs(part, name, face, p, r):
	"""Bare ribs on the chest (the mob's left): bone bars over dark gaps; None outside."""
	if part != "body" or name != "torso" or face != "north":
		return None
	x, y, _z = p
	x0, x1, y0, y1 = RIBS
	if not (x0 <= x < x1 and y0 <= y < y1):
		return None
	row = int((y - y0) * r)
	bar = row % (2 * r) < r
	if bar:
		return B.ramp(BONE, (0.5 if r == 1 or row % (2 * r) == 0 else 2.0) + (x - x0) * 0.35)
	return GORE[0] if (x - x0) < 2.0 else GORE[1]


# --- the skin ----------------------------------------------------------------------------------------------------------


def texel_map(r):
	"""Every texel of the skin at resolution r: (iu, iv) -> (part, cube index, name, face, point); point in model space
	for the body, head space for the head and ears."""
	out = {}
	for part, (pivot, _rot, cubes) in B.PARTS.items():
		for ci, cube in enumerate(cubes):
			name = B.NAMES[part][ci]
			for face, quad in B.faces(cube):
				for iu, iv, p, _s, _t in B.texels(quad, r):
					if part not in ("head", "left_ear", "right_ear"):
						p = (p[0] + pivot[0], p[1] + pivot[1], p[2] + pivot[2])
					out[(iu, iv)] = (part, ci, name, face, p)
	return out


def neighbours(tmap, key):
	"""The 4-neighbour texels on the same face of the same box."""
	iu, iv = key
	part, ci, _n, face, _p = tmap[key]
	for k in ((iu + 1, iv), (iu - 1, iv), (iu, iv + 1), (iu, iv - 1)):
		t = tmap.get(k)
		if t is not None and t[0] == part and t[1] == ci and t[3] == face:
			yield k


def zombify_skin(src, r):
	"""The boss's skin at resolution r turned zombified."""
	tmap = texel_map(r)
	spx = src.load()
	out = src.copy()
	px = out.load()
	is_skull = {k: skull(t[0], t[2], t[3], t[4]) for k, t in tmap.items()}
	side = {k: vein_side(t[4]) for k, t in tmap.items()}
	in_ribs = {k: ribs(t[0], t[2], t[3], t[4], r) is not None for k, t in tmap.items()}

	for key, (part, ci, name, face, p) in tmap.items():
		iu, iv = key
		c = spx[iu, iv][:3]
		was_skin = c in SKIN_SET
		z = SKIN_OF(c)
		if is_skull[key]:
			z = skull_detail(name, face, p, r) or bone(face, p, iu, iv, r)
		elif in_ribs[key]:
			z = ribs(part, name, face, p, r)
		elif was_skin:
			near = list(neighbours(tmap, key))
			# rot round the bare bone: a green rim on the flesh side (two pixels at 32x, light against the bone)
			by_bone = any(is_skull[k] or in_ribs[k] for k in near)
			by_bone2 = r == 2 and not by_bone and any(any(is_skull[j] or in_ribs[j] for j in neighbours(tmap, k)) for k in near)
			s = side[key]
			if by_bone:
				z = GREEN[0] if r == 2 else GREEN[1]
			elif by_bone2:
				z = GREEN[1]
			elif s is not None and (s or r == 2) and any(side[k] is not None and side[k] != s for k in near) and all(spx[k[0], k[1]][:3] in SKIN_SET for k in near):
				lit = face in ("north", "up", "west")
				if r == 2:
					z = GREEN[1] if s else GREEN[0]
				else:
					z = GREEN[2] if not lit else (GREEN[0] if B.h01(iu, iv, 5) < 0.3 else GREEN[1])
		px[iu, iv] = z + (spx[iu, iv][3],)
	return out


def f32_zombified_head(cf, skin):
	"""The 32x head box and ears from Faithful's zombified piglin (same boxes as vanilla's), over our zombified 32x."""
	out = skin.copy()
	out.paste(cf.crop((0, 0, 72, 32)), (0, 0))
	for (eu, ev) in ((39, 6), (51, 6)):
		out.paste(cf.crop((eu * 2, ev * 2, eu * 2 + 20, ev * 2 + 18)), (eu * 2, ev * 2))
	# our gold (the earring) over Faithful's ear
	po, sp = out.load(), skin.load()
	golds = set(B.GOLD) | set(B.fine(B.GOLD))
	for (eu, ev) in ((39, 6), (51, 6)):
		for y in range(ev * 2, ev * 2 + 18):
			for x in range(eu * 2, eu * 2 + 20):
				if sp[x, y][3] and sp[x, y][:3] in golds:
					po[x, y] = sp[x, y]
	return out


# --- the cape ----------------------------------------------------------------------------------------------------------


CAPE_HOLES = ((-5.0, 13.0, 1.1), (4.5, 8.5, 0.8), (6.0, 15.0, 1.3), (-7.0, 6.0, 0.6))  # x, y, radius (model units)


def cape_hole(x, y):
	"""Ragged hem and a few moth holes, in cape model units (x across -10..10, y down 0..20)."""
	hem = 20.0 - 3.4 * noise((x, 0.0, 0.0), 1.3, 81) ** 1.5
	if y >= hem:
		return True
	return any((x - hx_) ** 2 + (y - hy) ** 2 < rr * rr for hx_, hy, rr in CAPE_HOLES)


def zombify_cape(src, r):
	out = src.copy()
	spx, px = src.load(), out.load()
	for face, quad in B.faces(B.CAPE_CUBE):
		for iu, iv, p, _s, _t in B.texels(quad, r):
			x, y, z = p
			probe = (x if face not in ("west", "east") else (9.5 if x > 0 else -9.5), y if face != "down" else 19.5)
			if cape_hole(*probe):
				px[iu, iv] = (0, 0, 0, 0)
				continue
			c = CAPE_OF(spx[iu, iv])
			stain = noise((x, y, 0.0), 3.0, 87)
			if stain > 0.72 and c in ZRED:
				c = ZRED[min(len(ZRED) - 1, ZRED.index(c) + 1)]
			px[iu, iv] = c + (255,)
	return out


# --- main --------------------------------------------------------------------------------------------------------------


def main():
	cf = B.faithful32.open_image(F32_ZOMBIFIED)
	for r, base in ((1, B.OUT16), (2, B.OUT32)):
		ent = base / "entity"
		skin = zombify_skin(Image.open(ent / "boss_piglin.png").convert("RGBA"), r)
		if r == 2:
			skin = f32_zombified_head(cf, skin) if cf is not None else None
			if skin is None:
				print("Faithful 32x not found (set FAITHFUL32=<zip or folder>): kept the committed 32x zombified_boss_piglin.png")
		if skin is not None:
			skin.save(ent / "zombified_boss_piglin.png")
		zombify_cape(Image.open(ent / "boss_piglin_cape.png").convert("RGBA"), r).save(ent / "zombified_boss_piglin_cape.png")
	print("wrote the zombified Boss Piglin skin and cape (16x and 32x)")


if __name__ == "__main__":
	main()
