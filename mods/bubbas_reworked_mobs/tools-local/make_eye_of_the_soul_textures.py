# dte:C1,B16
"""Eye of the Soul art (specs/soulfire.md "Eye of the Soul: phasing"): the item icon and the Phasing effect icon.
Original 16x and 32x art (no vanilla or CF32J base required): a gleaming soul-glass orb with a luminous swirling
soul-fire iris, upper-left glass specular crescent, and piercing vertical slit pupil. Phasing: hand-placed grids.

Usage: python3 make_eye_of_the_soul_textures.py [preview_dir]
Needs Pillow.
"""
import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import make_captain_textures as mc  # noqa: E402

# --- Phasing palette ---------------------------------------------------------------------------------------------

PALETTE = {
	"T": "00305b",  # wisp outline
	"K": "5dfaff",  # glow
	"f": "5dfaff",  # faint ghost fill (translucent, ALPHA)
}
ALPHA = {"f": 48}

# --- item: Eye of the Soul (original 16x & 32x luminous soul-glass orb with vertical slit pupil) -----------------

EYE_PAL = {
	"o": "07111e",  # abyssal outer outline
	"p": "091728",  # deep pupil core
	"d": "0d2942",  # dark glass shell shadow
	"s": "124866",  # deep soul-glass body
	"t": "187491",  # mid soul-teal shell
	"i": "14a8be",  # luminous iris ring
	"c": "2be2ec",  # electric soul-cyan iris glow
	"k": "96f8ff",  # bright cyan-white flare
	"w": "e6ffff",  # specular glass glint & core spark
}

EYE_16 = [
	"................",
	".....oooooo.....",
	"...ootttssdoo...",
	"..otkktiiisddo..",
	".otkwtiiccisddo.",
	".ottticppkcisdo.",
	".osstcppwkcisdo.",
	".osttcpppkcisdo.",
	".osttcpppkcisdo.",
	".osstcpppkcisdo.",
	".ossticppkcisdo.",
	".osssiiiccisddo.",
	"..odssiiissddo..",
	"...ooddddddoo...",
	".....oooooo.....",
	"................",
]


def draw_eye_32():
	"""Native 32x32 Eye of the Soul: smooth glass orb, swirling soul-fire iris, crescent lens glint, vertical slit pupil."""
	n = 32
	img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
	px = img.load()
	pal = {k: mc.hx(v) + (255,) for k, v in EYE_PAL.items()}
	cx, cy = 15.5, 15.5
	for y in range(n):
		for x in range(n):
			dx, dy = x - cx, y - cy
			r = math.hypot(dx, dy)
			if r > 14.3:
				continue
			if r > 13.0:
				px[x, y] = pal["o"]
				continue
			# Lighting bias from top-left for spherical glass curvature
			ang = math.atan2(dy, dx)
			lit = -(dx * 0.65 + dy * 0.76) / 13.0
			# Vertical cat/spirit slit pupil: pointed ellipse
			pw = 2.65 * max(0.0, 1.0 - (dy / 7.8) ** 2) ** 0.72
			if abs(dy) <= 7.8 and abs(dx) <= pw:
				# Crisp dark abyssal pupil with a small radiant cyan-white spark inside its upper half
				if -4.0 <= dy <= -2.1 and -0.4 <= dx <= 1.2:
					px[x, y] = pal["w"] if dy < -2.9 and dx < 0.7 else pal["k"]
				elif abs(dx) > pw - 0.75:
					px[x, y] = pal["d"]
				else:
					px[x, y] = pal["p"]
				continue
			# Blazing soul-fire iris around the pupil (with subtle organic radial wisps)
			wisp = 0.65 * math.sin(ang * 5.0 + r * 0.45) + 0.35 * math.cos(ang * 3.0 - 0.7)
			ir = math.hypot(dx * 1.04, dy * 0.94)
			if ir < 8.8 + wisp * 0.7:
				# Inner rim right around the vertical pupil burns hottest
				dist_pupil = abs(dx) - pw if abs(dy) <= 7.8 else math.hypot(dx, abs(dy) - 7.8)
				if dist_pupil < 1.35 and abs(dy) < 6.4:
					px[x, y] = pal["k"] if lit > -0.25 else pal["c"]
				elif ir < 6.7 + wisp * 0.55:
					px[x, y] = pal["c"] if (lit + wisp * 0.25) > -0.35 else pal["i"]
				else:
					px[x, y] = pal["i"] if (lit + wisp * 0.2) > -0.3 else pal["t"]
				continue
			# Outer glass orb shell: smooth spherical shading from sunlit top-left to deep abyssal shadow
			if r > 11.4 and lit < -0.1:
				px[x, y] = pal["d"]
			elif lit > 0.35:
				px[x, y] = pal["t"]
			elif lit > -0.2:
				px[x, y] = pal["s"]
			else:
				px[x, y] = pal["d"]
	# Crisp upper-left glass specular reflection arc (gives unmistakable 3D orb depth)
	glint_w = [(8, 6), (9, 5), (10, 5), (7, 7), (6, 8), (6, 9)]
	glint_k = [(11, 5), (8, 5), (7, 6), (6, 7), (5, 9), (5, 10), (7, 8), (8, 7), (9, 6)]
	for x, y in glint_k:
		px[x, y] = pal["k"]
	for x, y in glint_w:
		px[x, y] = pal["w"]
	# Subtle bottom-right reflected teal rim light inside the dark glass edge
	for x, y in [(22, 24), (23, 23), (24, 22), (21, 25), (24, 21)]:
		px[x, y] = pal["t"]
	return img


# --- mob effect: Phasing (a dashed, ghostly player outline) -----------------------------------------------------
# K dash, T dark backing outside each dash, f faint translucent inside.

PHASING_16 = [
	"......KK..KK......",
	".....KffffffK.....",
	"......ffffff......",
	".....KffffffK.....",
	"......ffffff......",
	"...KK.ffffff.KK...",
	"..KffffffffffffK..",
	"...ffffffffffff...",
	"..KffffffffffffK..",
	"...ffffffffffff...",
	"..KffffffffffffK..",
	"...KK.ffffff.KK...",
	".....ffKKKKff.....",
	".....Kff..ffK.....",
	".....fff..fff.....",
	".....Kff..ffK.....",
	".....KKf..fKK.....",
	"..................",
]

PHASING_32 = [
	"....................................",
	"............TTT..TT..TTT............",
	"...........TKKKffKKffKKKT...........",
	"...........TKffffffffffKT...........",
	"............ffffffffffff............",
	"............ffffffffffff............",
	"...........TKffffffffffKT...........",
	"...........TKffffffffffKT...........",
	"............ffffffffffff............",
	"............ffffffffffff............",
	"...........TKffffffffffKT...........",
	"......TT..TTKffffffffffKTT..TT......",
	".....TKKffKKffffffffffffKKffKKT.....",
	".....TKffffffffffffffffffffffKT.....",
	"......ffffffffffffffffffffffff......",
	"......ffffffffffffffffffffffff......",
	".....TKffffffffffffffffffffffKT.....",
	".....TKffffffffffffffffffffffKT.....",
	"......ffffffffffffffffffffffff......",
	"......ffffffffffffffffffffffff......",
	".....TKffffffffffffffffffffffKT.....",
	".....TKKfKffffffffffffffffKfKKT.....",
	"......TT.TKffffffffffffffKT.TT......",
	"..........ffffffKKKKffffff..........",
	".........TKffffKTTTTKffffKT.........",
	".........TKffffKT..TKffffKT.........",
	"..........ffffff....ffffff..........",
	"..........ffffff....ffffff..........",
	".........TKffffKT..TKffffKT.........",
	".........TKffffKT..TKffffKT.........",
	"..........ffffff....ffffff..........",
	"..........ffffff....ffffff..........",
	".........TKffffKT..TKffffKT.........",
	".........TKKffKKT..TKKffKKT.........",
	"..........TT..TT....TT..TT..........",
	"....................................",
]


def draw(grid, size, pal=PALETTE, alpha=ALPHA):
	assert len(grid) == size and all(len(r) == size for r in grid), [len(r) for r in grid]
	img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
	for y, row in enumerate(grid):
		for x, ch in enumerate(row):
			if ch != ".":
				img.putpixel((x, y), mc.hx(pal[ch]) + (alpha.get(ch, 255),))
	return img


def main():
	eye16 = draw(EYE_16, 16, EYE_PAL, {})
	eye32 = draw_eye_32()
	mc.save(eye16, "item/eye_of_the_soul.png")
	mc.save32(eye32, "item/eye_of_the_soul.png")
	ph16, ph32 = draw(PHASING_16, 18), draw(PHASING_32, 36)
	mc.save(ph16, "mob_effect/phasing.png")
	mc.save32(ph32, "mob_effect/phasing.png")


if __name__ == "__main__":
	main()
