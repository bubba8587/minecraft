# dte:A3
"""Small image helpers every field guide spread shares: data uris, vanilla item sprites, and real English set in
Minecraft's enchanting-table alphabet (the game's own ascii_sga.png), the guides' cipher (specs/posters.md)."""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import vanilla_jar  # noqa: E402


def _b64_png(path: Path) -> str:
    return "data:image/png;base64," + base64.b64encode(path.read_bytes()).decode("ascii")


def _img_data_url(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _vanilla_item_uri(name: str) -> str:
    im = vanilla_jar.open_image(f"textures/item/{name}.png")
    if im.height > 16 and im.width == 16:
        im = im.crop((0, 0, 16, 16))
    return _img_data_url(im)


def _sga_text_uri(text: str, color: tuple[int, int, int], scale: int = 3) -> tuple[str, int, int]:
    """Render real English text using Minecraft's actual Standard Galactic Alphabet (ascii_sga.png)."""
    font = vanilla_jar.open_image("textures/font/ascii_sga.png")
    glyphs: dict[str, tuple[Image.Image, int]] = {}
    for code in range(32, 127):
        g = font.crop(((code % 16) * 8, (code // 16) * 8, (code % 16) * 8 + 8, (code // 16) * 8 + 8))
        a = g.getchannel("A")
        gw = 0
        for x in range(8):
            if any(a.getpixel((x, y)) for y in range(8)):
                gw = x + 1
        glyphs[chr(code)] = (a, 4 if code == 32 else max(gw, 3))

    s = text.upper()
    total_w = sum(glyphs.get(c, glyphs[" "])[1] + 2 for c in s)
    mask = Image.new("L", (max(1, total_w), 8), 0)
    x = 0
    for c in s:
        a, gw = glyphs.get(c, glyphs[" "])
        mask.paste(255, (x, 0), a)
        x += gw + 2

    big = mask.resize((mask.width * scale, mask.height * scale), Image.NEAREST)
    out = Image.new("RGBA", big.size, color + (0,))
    out.paste(Image.new("RGBA", big.size, color + (255,)), (0, 0), big)
    return _img_data_url(out), out.width, out.height


def _sga_img_tag(text: str, color: tuple[int, int, int], scale: int = 3, opacity: float = 0.92) -> str:
    uri, w, h = _sga_text_uri(text, color, scale=scale)
    return (
        f'<img src="{uri}" width="{w}" height="{h}" alt="{text}" '
        f'style="display:block; image-rendering:pixelated; opacity:{opacity};" />'
    )
