# dte:C1,B16
"""Eye of the Soul art (specs/soulfire.md "Eye of the Soul: phasing"): the item icon and the Phasing effect icon.
Eye: vanilla's (16x) and Classic Faithful 32x Jappa's (32x) Eye of Ender recoloured to the soul ramp, its dark slit
pupil turned pale soul white with its dithering kept (credited). Phasing: hand-placed grids at 18x18 and 36x36.

Usage: CF32J=<zip or unpacked folder> python3 make_eye_of_the_soul_textures.py [vanilla_textures_dir]
Needs Pillow.
"""
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import make_captain_textures as mc  # noqa: E402
import make_soulfire_textures as sf  # noqa: E402

# --- Phasing palette ---------------------------------------------------------------------------------------------

PALETTE = {
	"T": "00305b",  # wisp outline
	"K": "5dfaff",  # glow
	"f": "5dfaff",  # faint ghost fill (translucent, ALPHA)
}
ALPHA = {"f": 48}

# --- item: Eye of the Soul: vanilla's (16x) and CF32J's (32x) Eye of Ender on the soul ramp, pupil turned pale ---

PUPIL_BOX = (0.16, 0.26)  # the slit pupil: dark pixels within this share of the width / height of the centre


def eye_of_the_soul(ender_eye):
	"""Every pixel takes the soul recolour (OKLCh lightness kept); the dark slit pupil's lightness is flipped so its
	darkest pixels become the palest soul white and its dithering stays where it was drawn."""
	img = ender_eye.convert("RGBA")
	out = sf.recolour(img, sf.soul)
	src, px = img.load(), out.load()
	w, h = img.size
	cx, cy = (w - 1) / 2, (h - 1) / 2
	pupil = [(x, y) for y in range(h) for x in range(w)
			if src[x, y][3] and sf.lch(src[x, y][:3])[0] < 0.42
			and abs(x - cx) <= PUPIL_BOX[0] * w and abs(y - cy) <= PUPIL_BOX[1] * h]
	for x, y in pupil:
		L, C, hue = sf.lch(src[x, y][:3])
		px[x, y] = sf.from_lch(0.97 - 0.55 * max(0.0, L - 0.25), 0.05, 200) + (255,)
	return out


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
	cf = sf.cf32j_open("assets/minecraft/textures/item/ender_eye.png")
	if cf is None:
		sys.exit("Classic Faithful 32x Jappa not found: set CF32J=<zip or unpacked folder>")
	eye16 = eye_of_the_soul(Image.open(mc.vanilla_dir() / "item/ender_eye.png"))
	eye32 = eye_of_the_soul(cf)
	mc.save(eye16, "item/eye_of_the_soul.png")
	mc.save32(eye32, "item/eye_of_the_soul.png")
	ph16, ph32 = draw(PHASING_16, 18), draw(PHASING_32, 36)
	mc.save(ph16, "mob_effect/phasing.png")
	mc.save32(ph32, "mob_effect/phasing.png")


if __name__ == "__main__":
	main()
