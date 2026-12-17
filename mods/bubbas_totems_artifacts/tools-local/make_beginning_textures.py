#!/usr/bin/env python3
# dte:B16,C6
"""Native 16x and 32x textures for The Beginning dimension (Beginning Portal, Totem of Unending item & statue).
Drawn natively at both 16x and 32x with zero upscaling (B16 textures16and32).
"""
import json
import math
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
RES = ROOT / "mods" / "bubbas_totems_artifacts" / "src" / "main" / "resources"
OUT16 = RES / "assets" / "bubbas_totems_artifacts" / "textures"
OUT32 = RES / "resourcepacks" / "bubbas_totems_artifacts_32x" / "assets" / "bubbas_totems_artifacts" / "textures"


def write_png(path: Path, width: int, height: int, pixels: list[tuple[int, int, int, int]]) -> None:
	path.parent.mkdir(parents=True, exist_ok=True)
	raw = bytearray()
	for y in range(height):
		raw.append(0)
		row = pixels[y * width : (y + 1) * width]
		for r, g, b, a in row:
			raw.extend((r, g, b, a))

	def chunk(tag: bytes, data: bytes) -> bytes:
		return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

	ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
	idat = zlib.compress(bytes(raw), 9)
	path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b""))


def make_portal(size: int) -> list[tuple[int, int, int, int]]:
	"""8-frame seamless shimmering pure-white portal animation, rendered natively at `size`."""
	frames = 8
	pixels: list[tuple[int, int, int, int]] = []
	for f in range(frames):
		phase = (f / frames) * math.tau
		for y in range(size):
			ny = (y / size) * math.tau
			for x in range(size):
				nx = (x / size) * math.tau
				# Soft luminous swirl of pure white and pale Far-Shore ice-cyan
				w1 = math.sin(nx + ny + phase)
				w2 = math.cos(nx * 2.0 - ny + phase)
				w3 = math.sin((nx - ny) * 2.0 - phase)
				val = 0.5 + 0.22 * w1 + 0.16 * w2 + 0.12 * w3
				val = max(0.0, min(1.0, val))
				# Bright luminous white core with subtle cyan-teal iridescence
				r = int(218 + 37 * val)
				g = int(240 + 15 * val)
				b = int(246 + 9 * val)
				a = int(205 + 45 * val)
				pixels.append((min(255, r), min(255, g), min(255, b), min(255, a)))
	return pixels


# Native 16x Totem of Unending item (pearlescent ivory-white & celestial gold idol with floating halo,
# pure-white starlight eyes, swept spectral wings, and luminous Far-Shore teal-white portal heart)
PAL_UNENDING = {
	".": (0, 0, 0, 0),
	"o": (26, 46, 58, 255),      # deep twilight teal-indigo outline
	"1": (136, 166, 180, 255),   # shaded celadon pearl
	"2": (176, 204, 216, 255),   # mid pearl
	"3": (212, 232, 240, 255),   # bright ivory pearl
	"4": (238, 248, 252, 255),   # pure starlight ivory
	"5": (255, 255, 255, 255),   # pure radiant white
	"g": (212, 178, 92, 255),    # celestial pale gold
	"h": (248, 228, 152, 255),   # bright white-gold halo
	"t": (58, 178, 188, 255),    # Far-Shore teal
	"c": (136, 236, 242, 255),   # luminous cyan-white glow
}

ITEM_16 = [
	"....oooooooo....",
	"...oh5hhhh5ho...",
	"....oooooooo....",
	"....o433321o....",
	"....o452251o....",
	"....o3c22c1o....",
	".....oo21oo.....",
	"..ooo332211ooo..",
	".o543o2cc2o221o.",
	".o432o2552o211o.",
	"..oo2o2tt2o1oo..",
	"....oo1gg1oo....",
	".....o3221o.....",
	".....o2211o.....",
	"......o21o......",
	".......oo.......",
]

ITEM_32 = [
	"................................",
	"........oooooooooooooooo........",
	"......ooh55hhhhhhhhhh55hoo......",
	".....oh55hggggggggggggh55ho.....",
	"......oooooooooooooooooooo......",
	"................................",
	"........oooooooooooooooo........",
	".......o4443333332222111o.......",
	".......o4433333332222111o.......",
	".......o4315553322555111o.......",
	".......o43155c3322c55111o.......",
	".......o331ccc2222ccc111o.......",
	".......o3332222222211111o.......",
	"........oo322222221111oo........",
	".........oo2222221111oo.........",
	"....oooooo33322222111oooooo.....",
	"..oo555443o22tccccct2o22111oo...",
	".o55544432o2tc55555ct2o211111o..",
	".o54443322o2tc55555ct2o211111o..",
	"..o4433221o2tcc555cct2o11111o...",
	"...oo33221o2ttccccctt2o111oo....",
	".....ooo22o22ttttttt22o1oo......",
	"........ooo11ghhhhgg11ooo.......",
	".........o331ggggggg111o........",
	".........o3322222211111o........",
	"..........o32222211111o.........",
	"..........o22222111111o.........",
	"...........o222211111o..........",
	"...........oo2211111oo..........",
	"............oo21111oo...........",
	"..............ooooo.............",
	"................................",
]


def render_grid(grid: list[str], pal: dict[str, tuple[int, int, int, int]]) -> list[tuple[int, int, int, int]]:
	out = []
	for row in grid:
		for ch in row:
			out.append(pal[ch])
	return out


def make_statue_atlas(size: int) -> list[tuple[int, int, int, int]]:
	"""Native statue texture atlas (16x16 base or 32x32 base) for totem_statue_unending.json."""
	pixels: list[tuple[int, int, int, int]] = []
	for y in range(size):
		for x in range(size):
			u = x / size
			v = y / size
			# Bottom-left (u < 0.25, 0.5 <= v < 0.75): glowing Far-Shore portal heart
			if u < 0.25 and 0.5 <= v < 0.75:
				cx = abs((u - 0.125) / 0.125)
				cy = abs((v - 0.625) / 0.125)
				d = max(cx, cy)
				if d < 0.45:
					pixels.append((255, 255, 255, 255))
				elif d < 0.78:
					pixels.append((136, 236, 242, 255))
				else:
					pixels.append((58, 178, 188, 255))
			# Glowing eyes patch (u < 0.25, 0.75 <= v < 0.875)
			elif u < 0.25 and 0.75 <= v < 0.875:
				if u < 0.08 or u > 0.17:
					pixels.append((255, 255, 255, 255))
				else:
					pixels.append((168, 200, 212, 255))
			# Celestial gold halo crown (u < 0.5, v >= 0.875)
			elif u < 0.5 and v >= 0.875:
				edge = (x + y) % 3 == 0
				pixels.append((252, 238, 176, 255) if edge else (222, 188, 102, 255))
			else:
				# Pearlescent ivory-white marble/quartz idol body with subtle shading
				shade = 0.86 + 0.14 * math.sin((u * 3.0 + v * 2.0) * math.pi)
				grain = (((x * 37 + y * 17) & 7) - 3) * 2
				r = max(140, min(255, int(222 * shade) + grain))
				g = max(165, min(255, int(238 * shade) + grain))
				b = max(175, min(255, int(244 * shade) + grain))
				pixels.append((r, g, b, 255))
	return pixels


def main() -> None:
	mcmeta = json.dumps({"animation": {"frametime": 3, "interpolate": True}}, indent="\t") + "\n"

	# Beginning Portal (16x128 & 32x256 animated)
	write_png(OUT16 / "block" / "beginning_portal.png", 16, 16 * 8, make_portal(16))
	(OUT16 / "block" / "beginning_portal.png.mcmeta").write_text(mcmeta, encoding="utf-8")
	write_png(OUT32 / "block" / "beginning_portal.png", 32, 32 * 8, make_portal(32))
	(OUT32 / "block" / "beginning_portal.png.mcmeta").write_text(mcmeta, encoding="utf-8")

	# Totem of Unending item (native 16x16 & native 32x32)
	write_png(OUT16 / "item" / "totem_of_unending.png", 16, 16, render_grid(ITEM_16, PAL_UNENDING))
	write_png(OUT32 / "item" / "totem_of_unending.png", 32, 32, render_grid(ITEM_32, PAL_UNENDING))

	# Totem of Unending statue (native 16x16 & native 32x32)
	write_png(OUT16 / "block" / "totem_statue_unending.png", 16, 16, make_statue_atlas(16))
	write_png(OUT32 / "block" / "totem_statue_unending.png", 32, 32, make_statue_atlas(32))
	print("Generated native 16x and 32x textures for The Beginning.")


if __name__ == "__main__":
	main()
