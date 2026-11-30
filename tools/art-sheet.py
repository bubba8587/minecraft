#!/usr/bin/env python3
# dte:B16
"""One PNG that puts texture variants side by side with their references, at in-game size and enlarged, so the owner
picks once instead of steering one candidate at a time.

    python3 tools/art-sheet.py out.png A.png B.png C.png [--ref vanilla=path.png] [--ref cf32=path.png] [--bg grass]
    python3 tools/art-sheet.py out.png build/art/*_16.png --pairs      each X_16.png beside its X_32.png
    python3 tools/art-sheet.py out.png --shots DIR --rows a,b --cols front,side --name "look-{row}-{col}" [--crop 0.7]
        [--hero NAME] [--label a="text"] [--pick a]     client test screenshots as a grid, one row per variant

Each column: the label (file name, or ref name), the texture at 1x, 2x, and enlarged to 128 px with nearest-neighbour,
on light, dark and (with --bg) a grass-coloured tile, since art that reads on one background can vanish on another.
Vanilla references: build/mcsrc/26.3/assets (tools/mcsrc.py) holds every vanilla texture.

--shots: models and poses, from a client test part's screenshots (DIR, numbered NNNN_<name>.png). Each row a variant
(--label gives it a line of text, --pick marks the recommended one), each column a shot, cropped to the middle --crop
of the frame; --hero NAME puts one wide shot (say all variants in a row) across the top, cropped to its middle band.
"""
import os
import re
import sys

from PIL import Image, ImageDraw

BIG = 128
PAD = 10
BGS = {"light": (198, 198, 198, 255), "dark": (43, 43, 43, 255), "grass": (98, 139, 52, 255), "stone": (125, 125, 125, 255)}


def load(path):
	img = Image.open(path).convert("RGBA")
	if img.height > img.width:
		img = img.crop((0, 0, img.width, img.width))
	return img


def column(label, img, bgs):
	w = max(BIG, 7 * len(label)) + PAD
	h = 14 + len(bgs) * (BIG + img.height * 2 + PAD * 2)
	col = Image.new("RGBA", (w, h), (255, 255, 255, 255))
	draw = ImageDraw.Draw(col)
	draw.text((2, 1), label, fill=(0, 0, 0, 255))
	y = 14
	for bg in bgs:
		tile = Image.new("RGBA", (w - PAD, BIG + img.height * 2 + PAD), BGS[bg])
		tile.alpha_composite(img, (2, 2))
		two = img.resize((img.width * 2, img.height * 2), Image.NEAREST)
		tile.alpha_composite(two, (img.width + 6, 2))
		scale = BIG / img.width
		big = img.resize((BIG, int(img.height * scale)), Image.NEAREST)
		tile.alpha_composite(big, (0, img.height * 2 + 6))
		col.alpha_composite(tile, (0, y))
		y += tile.height + PAD
	return col


def shots(out, opts):
	"""A grid of screenshots: one row per variant, one column per shot."""
	found = {re.sub(r"^\d+_", "", f[:-4]): os.path.join(opts["shots"], f) for f in os.listdir(opts["shots"]) if f.endswith(".png")}
	rows, cols = opts["rows"].split(","), opts["cols"].split(",")
	crop, tile, side = float(opts.get("crop", "0.7")), int(opts.get("tile", "240")), 170
	labels, pick = opts.get("label", {}), opts.get("pick")
	hero = None
	if "hero" in opts:
		img = Image.open(found[opts["hero"]]).convert("RGB")
		w = side + tile * len(cols)
		band = img.crop((0, int(img.height * 0.2), img.width, int(img.height * 0.62)))
		hero = band.resize((w, int(band.height * w / band.width)), Image.LANCZOS)
	top = (hero.height + PAD) if hero else 0
	sheet = Image.new("RGB", (side + tile * len(cols), top + 16 + len(rows) * (tile + PAD)), (24, 24, 28))
	draw = ImageDraw.Draw(sheet)
	if hero:
		sheet.paste(hero, (0, 0))
	for c, col in enumerate(cols):
		draw.text((side + c * tile + 4, top + 2), col, fill=(200, 200, 200))
	for r, row in enumerate(rows):
		y = top + 16 + r * (tile + PAD)
		if row == pick:
			draw.rectangle((0, y - 3, sheet.width - 1, y + tile + 2), outline=(255, 214, 90), width=3)
		draw.text((8, y + 8), row.upper() + ("   <- pick" if row == pick else ""), fill=(255, 255, 255))
		words, line, ly = labels.get(row, "").split(), "", y + 28
		for word in words:
			if len(line) + len(word) > 24:
				draw.text((8, ly), line, fill=(190, 190, 190))
				line, ly = "", ly + 14
			line = (line + " " + word).strip()
		draw.text((8, ly), line, fill=(190, 190, 190))
		for c, col in enumerate(cols):
			name = opts["name"].format(row=row, col=col)
			if name not in found:
				draw.text((side + c * tile + 8, y + tile // 2), "missing " + name, fill=(255, 90, 90))
				continue
			img = Image.open(found[name]).convert("RGB")
			k = int(min(img.size) * crop)
			cx, cy = img.width // 2, img.height // 2
			img = img.crop((cx - k // 2, cy - k // 2, cx + k // 2, cy + k // 2)).resize((tile, tile), Image.LANCZOS)
			sheet.paste(img, (side + c * tile, y))
	sheet.save(out)
	print(f"{out}: {len(rows)} rows x {len(cols)} shots, {sheet.width}x{sheet.height}")
	return 0


def main():
	args = sys.argv[1:]
	if len(args) < 2:
		print(__doc__)
		return 2
	out, rest = args[0], args[1:]
	if "--shots" in rest:
		opts, i = {}, 0
		while i < len(rest):
			key, val = rest[i][2:], rest[i + 1]
			if key == "label":
				name, text = val.split("=", 1)
				opts.setdefault("label", {})[name] = text
			else:
				opts[key] = val
			i += 2
		return shots(out, opts)
	refs, files, bgs, pairs = [], [], ["light", "dark"], "--pairs" in rest
	i = 0
	while i < len(rest):
		a = rest[i]
		if a == "--ref":
			name, path = rest[i + 1].split("=", 1)
			refs.append((name, path))
			i += 2
			continue
		if a == "--bg":
			bgs.append(rest[i + 1])
			i += 2
			continue
		if not a.startswith("--"):
			files.append(a)
		i += 1
	entries = [(n, p) for n, p in refs]
	for f in files:
		entries.append((os.path.basename(f)[:-4], f))
		if pairs and f.endswith("_16.png") and os.path.exists(f[:-7] + "_32.png"):
			entries.append((os.path.basename(f)[:-7] + "_32", f[:-7] + "_32.png"))
	cols = [column(n, load(p), bgs) for n, p in entries]
	sheet = Image.new("RGBA", (sum(c.width for c in cols) + PAD, max(c.height for c in cols) + PAD), (255, 255, 255, 255))
	x = PAD // 2
	for c in cols:
		sheet.alpha_composite(c, (x, PAD // 2))
		x += c.width
	sheet.save(out)
	print(f"{out}: {len(cols)} columns, {sheet.width}x{sheet.height}")
	return 0


if __name__ == "__main__":
	sys.exit(main())
