#!/usr/bin/env python3
# dte:C6,B16
"""The Echo Upgrade smithing template and its empty-slot echo shard icon, 16x and 32x (agent-made, docs/art-todo.md). Needs Pillow.

  python3 mods/bubbas_totems_artifacts/tools-local/make_echo_upgrade_textures.py

Template: vanilla's netherite upgrade template (16x) and Faithful 32x's (32x), its five netherrack reds mapped to the
echo shard's darkest shades and its diamond gem to the shard's bright cyans (the Echo Sword's palette). Slot icon: the
echo shard's own outline (vanilla's item at 16x, Faithful 32x's at 32x) in the flat grey every vanilla slot icon uses.
Faithful-derived at 32x: credited in the mod's CREDITS.md.
"""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))
import faithful32  # noqa: E402
import vanilla_jar  # noqa: E402

MOD = "bubbas_totems_artifacts"
RES = HERE.parent / "src/main/resources"
OUT16 = RES / "assets" / MOD / "textures"
OUT32 = RES / "resourcepacks" / f"{MOD}_32x" / "assets" / MOD / "textures"

# The echo shard's palette (as make_echo_sword_textures.py), darkest first, and one pale highlight for the gem.
INK, DEEP, NAVY, TEAL_DARK, TEAL, CYAN, GLINT = (13, 18, 23), (17, 27, 33), (5, 42, 50), (3, 65, 80), (10, 80, 96), \
	(0, 146, 149), (41, 223, 235)
PALE = (176, 246, 250)
# One shade under the shard's darkest, for the plate's deepest shadow (the gem then stands out as the netherite one does).
SHADOW = (8, 11, 15)
# Netherite template colours (vanilla and Faithful 32x share them) to echo shades.
TEMPLATE = {
	(52, 14, 14): SHADOW, (81, 21, 21): INK, (101, 40, 40): DEEP, (114, 50, 50): NAVY, (133, 66, 66): TEAL_DARK,
	(32, 154, 184): CYAN, (75, 201, 201): GLINT, (96, 232, 232): PALE,
}
SLOT_GREY = (85, 85, 85)


def template(img):
	img = img.convert("RGBA")
	px = img.load()
	for y in range(img.height):
		for x in range(img.width):
			r, g, b, a = px[x, y]
			if a:
				if (r, g, b) not in TEMPLATE:
					raise ValueError(f"unmapped template colour {(r, g, b)}")
				px[x, y] = TEMPLATE[(r, g, b)] + (a,)
	return img


def slot_icon(shard):
	"""The shard's outline, one pixel wide per 16 pixels of size, as vanilla's slot icons are drawn."""
	from PIL import Image
	shard = shard.convert("RGBA")
	src = shard.load()
	w, h = shard.size
	width = w // 16
	out = Image.new("RGBA", shard.size, (0, 0, 0, 0))
	px = out.load()

	def solid(x, y):
		return 0 <= x < w and 0 <= y < h and src[x, y][3] > 0

	for y in range(h):
		for x in range(w):
			if solid(x, y) and any(not solid(x + dx, y + dy) for dx in range(-width, width + 1) for dy in range(-width, width + 1)
					if abs(dx) + abs(dy) <= width):
				px[x, y] = SLOT_GREY + (255,)
	return out


def main():
	jobs = [
		(OUT16, "item/echo_upgrade_smithing_template.png",
			template(vanilla_jar.open_image("assets/minecraft/textures/item/netherite_upgrade_smithing_template.png"))),
		(OUT32, "item/echo_upgrade_smithing_template.png", template(faithful32.require_image("item/netherite_upgrade_smithing_template.png"))),
		(OUT16, "gui/sprites/container/slot/echo_shard.png", slot_icon(vanilla_jar.open_image("assets/minecraft/textures/item/echo_shard.png"))),
		(OUT32, "gui/sprites/container/slot/echo_shard.png", slot_icon(faithful32.require_image("item/echo_shard.png"))),
	]
	for out, rel, img in jobs:
		path = out / rel
		path.parent.mkdir(parents=True, exist_ok=True)
		img.save(path)
		print("wrote", path.relative_to(REPO))


if __name__ == "__main__":
	main()
