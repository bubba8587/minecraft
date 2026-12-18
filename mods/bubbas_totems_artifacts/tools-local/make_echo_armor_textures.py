#!/usr/bin/env python3
# dte:C6,B16
"""Echo Armour's textures and item models, 16x and 32x (agent-made, listed in docs/art-todo.md). Needs Pillow.

  python3 mods/bubbas_totems_artifacts/tools-local/make_echo_armor_textures.py

Diamond armour remade in echo shard, matching the Echo Sword (make_echo_sword_textures.py): vanilla's diamond armour
icons and worn layers (16x) and Faithful 32x's (32x), every diamond shade mapped to one shade of the echo shard's own
palette (vanilla and Faithful 32x share both palettes), then the shard's look added: a few dark flecks and bright
cyan glints. Also writes the four item definitions, which pick a trimmed model by trim material as vanilla's diamond
armour does, and their models. Faithful-derived at 32x: credited in the mod's CREDITS.md.
"""
import json
import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
sys.path.insert(0, str(REPO / "tools"))
import faithful32  # noqa: E402
import vanilla_jar  # noqa: E402

MOD = "bubbas_totems_artifacts"
RES = HERE.parent / "src/main/resources"
ASSETS = RES / "assets" / MOD
OUT16 = ASSETS / "textures"
OUT32 = RES / "resourcepacks" / f"{MOD}_32x" / "assets" / MOD / "textures"

# The echo shard's palette (item/echo_shard.png), darkest first, and the Echo Sword's names for it.
INK, DEEP, NAVY, TEAL_DARK, TEAL, CYAN, GLINT = (13, 18, 23), (17, 27, 33), (5, 42, 50), (3, 65, 80), (10, 80, 96), \
	(0, 146, 149), (41, 223, 235)


def mix(a, b, t):
	return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


# Diamond armour icons: seven shades, outline to highlight, onto the shard's seven.
ICON = {(8, 37, 32): INK, (14, 63, 54): DEEP, (26, 170, 167): NAVY, (32, 197, 181): TEAL_DARK, (74, 237, 217): TEAL,
		(161, 251, 232): CYAN, (255, 255, 255): GLINT}
# Diamond's worn layers: ten bright shades and no outline, darkest to brightest, onto the shard's ramp (with steps between).
WORN = {(44, 194, 176): DEEP, (45, 196, 178): NAVY, (48, 208, 190): TEAL_DARK, (44, 224, 216): TEAL,
		(74, 237, 217): mix(TEAL, CYAN, 1 / 3), (107, 243, 227): mix(TEAL, CYAN, 2 / 3), (154, 248, 240): CYAN,
		(161, 251, 232): CYAN, (180, 253, 238): mix(CYAN, GLINT, 1 / 3), (229, 255, 250): mix(CYAN, GLINT, 2 / 3),
		(255, 255, 255): GLINT}
# (dark flecks, bright glints) per image width
MARKS = {16: (2, 1), 32: (6, 3), 64: (8, 4), 128: (24, 10)}
PIECES = ("helmet", "chestplate", "leggings", "boots")
TRIMS = ("quartz", "iron", "netherite", "redstone", "copper", "gold", "emerald", "diamond", "lapis", "amethyst", "resin")


def recolour(img, table, seed):
	img = img.convert("RGBA")
	px = img.load()
	for y in range(img.height):
		for x in range(img.width):
			r, g, b, a = px[x, y]
			if a:
				if (r, g, b) not in table:
					raise ValueError(f"unmapped diamond shade {(r, g, b)}")
				px[x, y] = table[(r, g, b)] + (a,)
	rnd = random.Random(seed)
	flecks, glints = MARKS[img.width]
	for shade, mark, count in ((TEAL, NAVY, flecks), (CYAN, GLINT, glints)):
		spots = sorted((x, y) for y in range(img.height) for x in range(img.width) if px[x, y][3] and px[x, y][:3] == shade)
		for (x, y) in rnd.sample(spots, min(count, len(spots))):
			px[x, y] = mark + (px[x, y][3],)
	return img


def write_json(path, data):
	path.parent.mkdir(parents=True, exist_ok=True)
	path.write_text(json.dumps(data, indent="\t") + "\n", encoding="utf-8")
	print("wrote", path.relative_to(REPO))


def save(img, path):
	path.parent.mkdir(parents=True, exist_ok=True)
	img.save(path)
	print("wrote", path.relative_to(REPO))


def main():
	for i, piece in enumerate(PIECES):
		src = f"item/diamond_{piece}.png"
		save(recolour(vanilla_jar.open_image("assets/minecraft/textures/" + src), ICON, 100 + i), OUT16 / f"item/echo_{piece}.png")
		save(recolour(faithful32.require_image(src), ICON, 200 + i), OUT32 / f"item/echo_{piece}.png")
	for i, layer in enumerate(("humanoid", "humanoid_leggings")):
		src = f"entity/equipment/{layer}/diamond.png"
		save(recolour(vanilla_jar.open_image("assets/minecraft/textures/" + src), WORN, 300 + i), OUT16 / f"entity/equipment/{layer}/echo.png")
		save(recolour(faithful32.require_image(src), WORN, 400 + i), OUT32 / f"entity/equipment/{layer}/echo.png")
	for piece in PIECES:
		name = f"echo_{piece}"
		write_json(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}})
		cases = []
		for trim in TRIMS:
			write_json(ASSETS / f"models/item/{name}_{trim}_trim.json", {"parent": "minecraft:item/generated", "textures": {
				"layer0": f"{MOD}:item/{name}", "layer1": f"minecraft:trims/items/{piece}_trim_{trim}"}})
			cases.append({"model": {"type": "minecraft:model", "model": f"{MOD}:item/{name}_{trim}_trim"}, "when": f"minecraft:{trim}"})
		write_json(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:select", "cases": cases,
			"fallback": {"type": "minecraft:model", "model": f"{MOD}:item/{name}"}, "property": "minecraft:trim_material"}})


if __name__ == "__main__":
	main()
