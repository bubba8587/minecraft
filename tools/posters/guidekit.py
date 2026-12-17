# dte:A3
"""The field guides' shared parts (specs/posters.md "Field guides"), first built for the Amethyst Golem spread: the
booklet, its paper and finish, cipher text with plain key words, figures standing on blocks, the small pictograms.
Every spread builds its two pages from these, in its own colours (Theme), so the ten read as one book."""
from __future__ import annotations

import base64
import re
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))

import vanilla_jar  # noqa: E402
from browser import chrome  # noqa: E402
from sga import _sga_img_tag  # noqa: E402
import guidebook as gb  # noqa: E402

RENDERS = REPO / "build/posters/renders_tunic"
BLOCKS = REPO / "build/posters/blocks_tunic"


@dataclass(frozen=True)
class Theme:
    """A spread's colours. wash: the page's watercolour (CSS background layers before the paper colour)."""
    ink: str = "#232030"
    accent: str = "#8C4EC4"          # arrows, pictogram fills
    deep: tuple[int, int, int] = (96, 52, 150)   # cipher text
    head: str = "#7E5AB8"            # card header
    head2: str = "#6484A8"           # second card header colour
    border: str = "#5D4A82"
    card: str = "#FBFAFE"
    paper: str = "#F4F1F8"
    wash: str = ("radial-gradient(ellipse 60% 45% at 22% 28%, rgba(206,186,240,.55), transparent 70%),"
                 " radial-gradient(ellipse 55% 50% at 78% 72%, rgba(190,214,240,.5), transparent 70%),"
                 " radial-gradient(ellipse 40% 30% at 70% 15%, rgba(240,200,224,.35), transparent 70%)")
    trim: str = "linear-gradient(to right,#8A4EC4,#B8529E 50%,#5888C4)"
    corner: str = "#9EB2C8"
    dark: bool = False               # dark pages: light text in cards stays dark on the card, page text light


# ---------- images ----------

def b64(path: Path) -> str:
    return "data:image/png;base64," + base64.b64encode(Path(path).read_bytes()).decode("ascii")


def size(path: Path) -> tuple[int, int]:
    with Image.open(path) as im:
        return im.size


def render(name: str) -> tuple[str, tuple[int, int]]:
    """A 3D render from build/posters/renders_tunic, as (data uri, pixel size)."""
    p = RENDERS / f"{name}.png"
    return b64(p), size(p)


def block(name: str) -> tuple[str, tuple[int, int]]:
    """A block render from build/posters/blocks_tunic, as (data uri, pixel size)."""
    p = BLOCKS / f"{name}.png"
    return b64(p), size(p)


def item(name: str) -> str:
    """A vanilla item sprite (16x), as a data uri."""
    import io
    im = vanilla_jar.open_image(f"textures/item/{name}.png").convert("RGBA")
    im = im.crop((0, 0, im.width, im.width))
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def stand(block_img: tuple[str, tuple[int, int]], fig: tuple[str, tuple[int, int]], left: float, top: float,
          block_w: float, fig_w: float, top_face: float = 0.24) -> str:
    """A figure standing on a block: the block at (left, top), the figure's feet on the middle of its top face, in front."""
    (buri, (bw, bh)), (furi, (fw, fh)) = block_img, fig
    block_h = block_w * bh / bw
    fig_h = fig_w * fh / fw
    feet = top + block_h * top_face
    return (f'<img class="abs px" src="{buri}" style="left:{left:.0f}px; top:{top:.0f}px; width:{block_w:.0f}px; z-index:5;" />'
            f'<img class="abs" src="{furi}" style="left:{left + block_w / 2 - fig_w / 2:.0f}px; top:{feet - fig_h:.0f}px;'
            f' width:{fig_w:.0f}px; z-index:6;" />')


def img(uri: str, left: float, top: float, width: float, pixel: bool = False, z: int = 4) -> str:
    return f'<img class="abs{" px" if pixel else ""}" src="{uri}" style="left:{left:.0f}px; top:{top:.0f}px; width:{width:.0f}px; z-index:{z};" />'


# ---------- text ----------

def cipher(lines: list[str], color: tuple[int, int, int], scale: int = 2) -> str:
    """Lines in the enchanting-table cipher; a [BRACKETED] word stays plain English, as TUNIC keeps its key words.
    Every line must be true in the mod: it says real things to whoever decodes it."""
    out = []
    for line in lines:
        parts = []
        for chunk in re.split(r"(\[[^\]]+\])", line):
            if not chunk.strip():
                continue
            if chunk.startswith("["):
                parts.append(f'<span class="kw" style="color:rgb{color};">{chunk[1:-1]}</span>')
            else:
                parts.append(_sga_img_tag(chunk.strip(), color, scale=scale, opacity=0.9))
        out.append(f'<div style="margin:6px 0; display:flex; align-items:center; gap:9px; flex-wrap:nowrap;">{"".join(parts)}</div>')
    return "".join(out)


def head(text: str) -> str:
    """A card header's cipher title, in white."""
    return _sga_img_tag(text, (255, 255, 255), scale=2, opacity=0.96)


def blurb(title: str, text: str, left: float, top: float, width: float) -> str:
    """The plain-English creature box, in the manual's voice: present tense, dry, a noun phrase then a flat statement
    (its Rudeling: "Ghost of a soldier who has forgotten why they fight. Follows orders but has no soul.")."""
    return (f'<div class="abs blurb" style="left:{left}px; top:{top}px; width:{width}px;"><div class="blurb-head">{title}</div>'
            f'{text}</div>')


def card(left: float, top: float, width: float, height: float, title: str, icon: str = "", alt: bool = False,
         body: str = "", overflow: bool = False) -> str:
    """A framed panel with a cipher header; body is absolutely positioned inside it."""
    style = f"left:{left}px; top:{top}px; width:{width}px; height:{height}px;" + (" overflow:visible;" if overflow else "")
    return (f'<div class="card" style="{style}"><div class="card-head{" alt" if alt else ""}">{head(title)}{icon}</div>'
            f'{body}</div>')


def ribbon(text: str, theme: Theme, left: float = 150, top: float = 34, width: int = 610) -> str:
    """The page's title banner."""
    inner = width - 128
    return (f'<div class="abs" style="left:{left}px; top:{top}px;"><svg width="{width}" height="94" viewBox="0 0 {width} 94">'
            f'<polygon points="16,22 72,22 72,78 16,78 34,50" fill="{theme.border}" stroke="#221830" stroke-width="3" stroke-linejoin="round"/>'
            f'<polygon points="{width - 16},22 {width - 72},22 {width - 72},78 {width - 16},78 {width - 34},50" fill="{theme.border}" stroke="#221830" stroke-width="3" stroke-linejoin="round"/>'
            f'<rect x="64" y="8" width="{inner}" height="66" rx="8" fill="{theme.accent}" stroke="#221830" stroke-width="3.2"/>'
            f'<text x="{width / 2}" y="54" text-anchor="middle" font-family="Bitstream Charter, Liberation Serif, Georgia, serif" font-size="38"'
            f' font-weight="900" letter-spacing="3" fill="#FFFFFF" stroke="#221830" stroke-width="5" paint-order="stroke">{text}</text></svg></div>')


# ---------- pictograms ----------

def mouse(theme: Theme, mark: str = "", sneak: bool = False) -> str:
    """A mouse with its right button pressed; mark beside it: "start" (red dot) or "stop" (square); sneak adds a shift key."""
    fill = f'<path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="{theme.accent}" stroke="{theme.ink}" stroke-width="2"/>'
    mk = {"start": '<circle cx="34" cy="15" r="6" fill="#C4344C"/>',
          "stop": f'<rect x="28" y="9" width="12" height="12" fill="{theme.ink}"/>'}.get(mark, "")
    m = (f'<svg width="44" height="30" viewBox="0 0 44 30"><rect x="2" y="2" width="20" height="26" rx="9" fill="#FFFFFF" '
         f'stroke="{theme.ink}" stroke-width="2.2"/>{fill}<line x1="2" y1="13" x2="22" y2="13" stroke="{theme.ink}" stroke-width="2"/>{mk}</svg>')
    if sneak:
        m = (f'<span style="display:inline-flex; align-items:center; gap:4px;"><span style="font:700 15px Liberation Sans; border:2px solid {theme.ink};'
             f' border-radius:5px; padding:1px 6px; background:#fff;">⇧</span><b>+</b>{m}</span>')
    return m


def arcs(size_px: int = 60, color: str = "#8C4EC4") -> str:
    """Sound or vibration arcs, travelling right."""
    return (f'<svg width="{size_px}" height="{size_px}" viewBox="0 0 60 60"><g fill="none" stroke="{color}" stroke-width="3.4" '
            f'stroke-linecap="round"><path d="M14,18 A16,16 0 0,1 14,42"/><path d="M26,10 A26,26 0 0,1 26,50" opacity="0.7"/>'
            f'<path d="M38,4 A36,36 0 0,1 38,56" opacity="0.45"/></g></svg>')


def arrow(color: str, length: int = 54) -> str:
    return (f'<svg width="{length}" height="24" viewBox="0 0 {length} 24"><path d="M2,12 L{length - 14},12" stroke="{color}" stroke-width="5" '
            f'stroke-linecap="round"/><polygon points="{length - 18},3 {length - 2},12 {length - 18},21" fill="{color}"/></svg>')


def heart_row(hearts: int, ink: str) -> str:
    """Health as hearts (health / 2), the number beside one heart."""
    return (f'<div style="display:flex; align-items:center; gap:8px;"><svg width="26" height="24" viewBox="0 0 24 24"><path d="M12 21s-7.5-4.7-9.6-9.2C.9 8.6 3.1 5 6.8 5c2.1 0 3.8 1.2 5.2 2.9C13.4 6.2 15.1 5 17.2 5c3.7 0 5.9 3.6 4.4 6.8C19.5 16.3 12 21 12 21z" fill="#E0483E" stroke="{ink}" stroke-width="1.8"/></svg>'
            f'<span class="num">×{hearts}</span></div>')


# ---------- the booklet ----------

def spread(title: str, theme: Theme, pages: tuple[int, int], left: str, right: str, notes: list | None = None) -> str:
    """The whole HTML document: two pages (918 x 1172 each, absolutely positioned content) on the desk."""
    t = theme
    page_text = "#EDE6F6" if t.dark else t.ink
    return f"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8" /><title>{title}, pages {pages[0]}-{pages[1]}</title>
<style>
  * {{ box-sizing:border-box; margin:0; padding:0; }}
  html, body {{ width:1920px; height:1240px; overflow:hidden; background:#141318; color:{page_text};
    font-family:'Liberation Sans','DejaVu Sans',sans-serif; -webkit-font-smoothing:antialiased; }}
  .booklet {{ position:absolute; left:42px; top:34px; width:1836px; height:1172px; display:grid;
    grid-template-columns:1fr 1fr; border:2px solid #0C0B0F; border-radius:3px; overflow:hidden; }}
  .page {{ position:relative; height:100%; background: {t.wash}, {t.paper}; }}
  .abs {{ position:absolute; }}
  .trim {{ position:absolute; left:0; right:0; height:14px; z-index:20; background:{t.trim}; }}
  .gutter {{ position:absolute; top:0; bottom:0; left:50%; width:50px; transform:translateX(-50%); z-index:40; pointer-events:none;
    background:linear-gradient(to right,transparent,rgba(24,18,40,.09) 30%,rgba(16,12,28,.32) 50%,rgba(24,18,40,.09) 70%,transparent); }}
  .card {{ position:absolute; background:{t.card}; color:{t.ink}; border:2.6px solid {t.border}; border-radius:12px; overflow:hidden; }}
  .card-head {{ height:40px; display:flex; align-items:center; justify-content:space-between; padding:0 14px;
    background:{t.head}; border-bottom:2.6px solid {t.border}; color:#fff; font-weight:900; }}
  .card-head.alt {{ background:{t.head2}; }}
  .num {{ font-size:26px; font-weight:900; }}
  .px {{ image-rendering:pixelated; }}
  .dash {{ position:absolute; border-left:2px dashed {t.border}; opacity:.6; }}
  .corner {{ position:absolute; bottom:0; width:96px; height:96px; z-index:30; }}
  .strip {{ position:absolute; display:flex; align-items:center; justify-content:space-around; background:{t.card};
    color:{t.ink}; border:2.6px solid {t.ink}; border-radius:12px; }}
  .kw {{ font-family:'Courier 10 Pitch','Liberation Mono',monospace; font-weight:700; font-size:19px; letter-spacing:0.5px; white-space:nowrap; }}
  .blurb {{ background:{t.card}; border:2.6px solid {t.border}; border-radius:6px; padding:14px 18px; z-index:7;
    font-family:'Courier 10 Pitch','Liberation Mono',monospace; font-size:21px; line-height:1.3; color:{t.ink}; }}
  .blurb-head {{ font-family:'Liberation Sans',sans-serif; font-weight:900; font-size:26px; letter-spacing:1px; margin-bottom:6px; }}
{gb.font_css()}
</style></head><body>
<div class="booklet">
  <div class="gutter"></div>
  <section class="page">
    <div class="trim" style="top:0"></div><div class="trim" style="bottom:0"></div>
    {left}
    <svg class="corner" style="left:0;" viewBox="0 0 96 96"><polygon points="0,0 96,96 0,96" fill="{t.corner}" stroke="#242834" stroke-width="3"/>
      <text x="30" y="80" text-anchor="middle" font-size="34" font-weight="900" fill="#fff" stroke="#242834" stroke-width="5" paint-order="stroke">{pages[0]}</text></svg>
  </section>
  <section class="page">
    <div class="trim" style="top:0"></div><div class="trim" style="bottom:0"></div>
    {right}
    <svg class="corner" style="right:0;" viewBox="0 0 96 96"><polygon points="96,0 96,96 0,96" fill="{t.corner}" stroke="#242834" stroke-width="3"/>
      <text x="66" y="80" text-anchor="middle" font-size="34" font-weight="900" fill="#fff" stroke="#242834" stroke-width="5" paint-order="stroke">{pages[1]}</text></svg>
  </section>
</div>
{gb.render_notes(notes or [])}
</body></html>
"""


def render_spread(html: str, out_png: Path) -> Path:
    """Screenshot the HTML at 2x (3840 x 2480), then finish it like a printed page (guidebook.print_finish)."""
    out_png = Path(out_png).resolve()
    out_png.parent.mkdir(parents=True, exist_ok=True)
    html_out = out_png.with_suffix(".html")
    html_out.write_text(html, encoding="utf-8")
    subprocess.run([chrome(), "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--hide-scrollbars",
                    "--force-device-scale-factor=2", "--window-size=1920,1240", f"--screenshot={out_png}", f"file://{html_out}"],
                   check=True, capture_output=True)
    gb.print_finish(out_png)
    print(f"Rendered {out_png}")
    return out_png
