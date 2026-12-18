#!/usr/bin/env python3
# dte:B16,C6
"""Native 16x and 32x textures for The Beginning dimension: the Beginning Portal. (The Totem of Unending's item is drawn
in tools/totems-textures.py, its statue by make_statue_textures.py.)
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


def main() -> None:
	mcmeta = json.dumps({"animation": {"frametime": 3, "interpolate": True}}, indent="\t") + "\n"

	# Beginning Portal (16x128 & 32x256 animated)
	write_png(OUT16 / "block" / "beginning_portal.png", 16, 16 * 8, make_portal(16))
	(OUT16 / "block" / "beginning_portal.png.mcmeta").write_text(mcmeta, encoding="utf-8")
	write_png(OUT32 / "block" / "beginning_portal.png", 32, 32 * 8, make_portal(32))
	(OUT32 / "block" / "beginning_portal.png.mcmeta").write_text(mcmeta, encoding="utf-8")

	print("Generated native 16x and 32x textures for The Beginning.")


if __name__ == "__main__":
	main()
