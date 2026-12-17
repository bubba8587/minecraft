#!/usr/bin/env python3
"""Generate an authentic TUNIC p.16-17 style crisp off-white/violet 2-page spread for the Amethyst Golem."""
from __future__ import annotations

import base64
import io
import subprocess
import sys
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))

import vanilla_jar  # noqa: E402
from tunic_stoker import _b64_png, _sga_img_tag, _vanilla_item_uri  # noqa: E402
import guidebook as gb  # noqa: E402
from browser import chrome  # noqa: E402


def build_amethyst_html(renders: dict[str, Path], blocks: dict[str, Path]) -> str:
    hero_uri = _b64_png(renders["amethyst_hero"])
    listen_uri = _b64_png(renders["amethyst_listening"])
    sing_uri = _b64_png(renders["amethyst_singing"])

    B = {k: _b64_png(v) for k, v in blocks.items()}
    shard_uri = _vanilla_item_uri("amethyst_shard")
    disc_uri = _vanilla_item_uri("music_disc_cat")

    sga_sub = _sga_img_tag("SINGING CRYSTAL", (120, 62, 168), scale=3, opacity=0.90)
    sga_build = _sga_img_tag("BUILD", (255, 255, 255), scale=2, opacity=0.95)
    sga_record = _sga_img_tag("RECORD AND SING", (255, 255, 255), scale=3, opacity=0.96)
    sga_tune = _sga_img_tag("TUNE PITCH", (255, 255, 255), scale=2, opacity=0.95)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Amethyst Golem — TUNIC Guide Spread</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1920px; height: 1240px; overflow: hidden;
    background: #141318;
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    color: #232030;
    -webkit-font-smoothing: antialiased;
  }}
  .desk {{
    width: 1920px; height: 1240px; background: #141318;
    display: flex; align-items: center; justify-content: center;
    padding: 34px 42px;
  }}
  /* Crisp off-white TUNIC p.16-17 booklet spread */
  .booklet {{
    position: relative; width: 1836px; height: 1172px;
    display: grid; grid-template-columns: 1fr 1fr;
    background: #F5F7FA; border-radius: 3px; border: 2px solid #0C0B0F;
    overflow: hidden;
  }}
  .page {{
    position: relative; height: 100%; background: #F5F7FA;
    padding: 36px 44px 44px 44px;
    display: flex; flex-direction: column; overflow: hidden;
  }}
  .page-left {{ padding-right: 52px; }}
  .page-right {{ padding-left: 52px; }}

  /* TUNIC p.16 signature colored edge-bleed gradient trim bars */
  .trim-top {{
    position: absolute; top: 0; left: 0; right: 0; height: 14px;
    background: linear-gradient(to right, #8A4EC4, #B8529E 50%, #5888C4 100%);
    z-index: 20;
  }}
  .trim-bot {{
    position: absolute; bottom: 0; left: 0; right: 0; height: 14px;
    background: linear-gradient(to right, #8A4EC4, #B8529E 50%, #5888C4 100%);
    z-index: 20;
  }}

  .gutter-shadow {{
    position: absolute; top: 0; bottom: 0; left: 50%; width: 50px;
    transform: translateX(-50%);
    background: linear-gradient(to right, transparent, rgba(24,18,40,0.09) 30%, rgba(16,12,28,0.32) 50%, rgba(24,18,40,0.09) 70%, transparent);
    pointer-events: none; z-index: 40;
  }}
  .staple {{
    position: absolute; left: 50%; transform: translateX(-50%);
    width: 6px; height: 44px; border-radius: 3px;
    background: linear-gradient(to right, #7A7A84, #EAEAF0 45%, #9696A2 85%, #4A4A52);
    border: 1px solid #303038; z-index: 45;
  }}
  .staple.top {{ top: 270px; }}
  .staple.bot {{ bottom: 270px; }}

  .corner-num {{
    position: absolute; bottom: 0; width: 96px; height: 96px; z-index: 35; pointer-events: none;
  }}
  .page-left .corner-num {{ left: 0; }}
  .page-right .corner-num {{ right: 0; }}

  .px-item {{ image-rendering: pixelated; display: block; }}
  .blk {{ display: block; object-fit: contain; }}

  .ribbon-wrap {{
    position: relative; z-index: 20;
    display: flex; flex-direction: column; align-items: center; gap: 8px;
    margin-top: 6px;
  }}

  .hero-stage {{
    position: relative; flex: 1;
    display: flex; align-items: center; justify-content: center; z-index: 10;
  }}
  .hero-img {{
    position: relative; width: 345px; height: auto; z-index: 12; margin-top: 8px;
  }}

  .icon-pill {{
    position: absolute; z-index: 16;
    display: inline-flex; align-items: center; gap: 8px;
    background: #FFFFFF; border: 2px solid #5D7092; border-radius: 999px;
    padding: 6px 14px;
    font-family: 'Liberation Sans', sans-serif; font-weight: 900; font-size: 19px; color: #262236;
  }}
  .icon-pill.crimson {{ border-color: #C84444; color: #A62828; }}
  .icon-pill.violet {{ border-color: #8C4EC4; color: #6B34A2; }}

  .tunic-card {{
    position: relative; background: #FFFFFF;
    border: 2.5px solid #5D7092; border-radius: 14px;
    overflow: hidden; display: flex; flex-direction: column;
  }}
  .tunic-card-head {{
    background: #7C58B8; padding: 10px 20px;
    display: flex; align-items: center; justify-content: space-between;
    border-bottom: 2.5px solid #5D7092;
  }}
  .tunic-card-head.slate {{ background: #6484A8; }}

  .build-body {{
    padding: 14px 36px; display: flex; align-items: center; justify-content: space-between;
    background: #FAFBFD;
  }}

  .loop-body {{
    position: relative; height: 670px; background: #FAFBFD;
  }}

  .tune-body {{
    padding: 18px 28px; background: #FAFBFD;
    display: flex; align-items: center; justify-content: space-around;
  }}

  .paper-grain {{
    position: absolute; inset: 0; pointer-events: none; z-index: 50;
    opacity: 0.06; mix-blend-mode: multiply;
  }}
{gb.font_css()}
</style>
</head>
<body>
<div class="desk">
  <div class="booklet">
    <div class="gutter-shadow"></div>
    <div class="staple top"></div>
    <div class="staple bot"></div>

    <!-- ==================== LEFT PAGE (12) ==================== -->
    <div class="page page-left">
      <div class="trim-top"></div>
      <div class="trim-bot"></div>

      <div class="ribbon-wrap">
        <svg width="610" height="94" viewBox="0 0 610 94" xmlns="http://www.w3.org/2000/svg">
          <polygon points="16,22 72,22 72,78 16,78 34,50" fill="#633394" stroke="#221830" stroke-width="3" stroke-linejoin="round"/>
          <polygon points="594,22 538,22 538,78 594,78 576,50" fill="#633394" stroke="#221830" stroke-width="3" stroke-linejoin="round"/>
          <rect x="64" y="8" width="482" height="66" rx="8" fill="#8C4EC4" stroke="#221830" stroke-width="3.2"/>
          <line x1="92" y1="18" x2="518" y2="18" stroke="#E0C2FA" stroke-width="1.6" opacity="0.8"/>
          <line x1="92" y1="64" x2="518" y2="64" stroke="#E0C2FA" stroke-width="1.6" opacity="0.8"/>
          <polygon points="305,14 311,18 305,22 299,18" fill="#FFF2B2"/>
          <polygon points="305,60 311,64 305,68 299,64" fill="#FFF2B2"/>
          <text x="305" y="54" text-anchor="middle"
                font-family="Bitstream Charter, Liberation Serif, Georgia, serif"
                font-size="38" font-weight="900" letter-spacing="3"
                fill="#FFFFFF" stroke="#221830" stroke-width="5" paint-order="stroke">AMETHYST GOLEM</text>
        </svg>
        {sga_sub}
      </div>

      <div class="hero-stage">
        <svg style="position:absolute; inset:0; width:100%; height:100%; z-index:4;" viewBox="0 0 820 680" xmlns="http://www.w3.org/2000/svg">
          <defs>
            <pattern id="lilacHt" width="11" height="11" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
              <circle cx="5.5" cy="5.5" r="1.7" fill="#9A68D4" opacity="0.24"/>
            </pattern>
          </defs>
          <!-- Soft crisp lilac halftone circle -->
          <circle cx="410" cy="340" r="245" fill="#EFE8FA"/>
          <circle cx="410" cy="340" r="245" fill="url(#lilacHt)"/>
          <circle cx="410" cy="340" r="245" fill="none" stroke="#8C4EC4" stroke-width="2.2" stroke-dasharray="10,7"/>

          <!-- Flat crystal-floor pedestal -->
          <polygon points="410,488 610,578 410,664 210,578" fill="#E3D9F4" stroke="#5D4A82" stroke-width="2.4"/>
          <polygon points="410,502 578,578 410,648 242,578" fill="none" stroke="#8C4EC4" stroke-width="1.6" stroke-dasharray="6,5"/>

          <!-- Floating colorful Minecraft music notes -->
          <g font-family="DejaVu Sans, sans-serif" font-weight="900" stroke="#221830" stroke-width="2" paint-order="stroke">
            <text x="200" y="180" font-size="44" fill="#E65C9C">♪</text>
            <text x="580" y="160" font-size="48" fill="#52B8D8">♫</text>
            <text x="615" y="295" font-size="38" fill="#9A5CE6">♪</text>
            <text x="175" y="330" font-size="36" fill="#58C48A">♫</text>
          </g>
        </svg>

        <img class="hero-img" src="{hero_uri}" alt="Amethyst Golem" />
      </div>

      <!-- Grounded TUNIC p.17-style stat strip (replaces floating web pills!) -->
      <div style="position:relative; z-index:16; margin: 0 18px 12px 18px; background:#EAE4F4; border:3px solid #242034; border-radius:10px; padding:8px 18px; display:flex; align-items:center; justify-content:space-around; font-family:'Liberation Sans',sans-serif; font-weight:900; font-size:19px; color:#232030;">
        <div style="display:flex; align-items:center; gap:7px;">
          <svg width="22" height="22" viewBox="0 0 24 24"><path d="M12 21s-7.5-4.7-9.6-9.2C.9 8.6 3.1 5 6.8 5c2.1 0 3.8 1.2 5.2 2.9C13.4 6.2 15.1 5 17.2 5c3.7 0 5.9 3.6 4.4 6.8C19.5 16.3 12 21 12 21z" fill="#E0483E" stroke="#221830" stroke-width="1.8"/></svg>
          <span>×6</span>
        </div>
        <div style="width:2px; height:22px; background:#B4A4CC;"></div>
        <div style="display:flex; align-items:center; gap:7px;">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="#8C4EC4" stroke-width="2.4" stroke-linecap="round">
            <path d="M6,9 A7,7 0 0,1 6,15"/>
            <path d="M10,6 A11,11 0 0,1 10,18"/>
            <circle cx="18" cy="12" r="3" fill="#8C4EC4" stroke="none"/>
          </svg>
          <span>16</span>
        </div>
        <div style="width:2px; height:22px; background:#B4A4CC;"></div>
        <div style="display:flex; align-items:center; gap:6px;">
          <img class="blk" src="{B['jukebox']}" style="width:26px; height:26px;" alt="Jukebox" />
          <span style="color:#8C4EC4;">♫</span>
        </div>
      </div>

      <!-- Tightened 2-Block Build Recipe Card -->
      <div class="tunic-card" style="margin: 0 18px 8px 18px;">
        <div class="tunic-card-head" style="padding:7px 18px;">
          {sga_build}
        </div>
        <div class="build-body" style="justify-content:center; gap:44px; padding:12px 24px;">
          <div style="position:relative; width:92px; height:132px; display:flex; flex-direction:column; align-items:center; justify-content:center;">
            <img class="blk" src="{B['carved_pumpkin']}" style="width:78px; height:78px; z-index:2; margin-bottom:-24px;" alt="Carved Pumpkin" />
            <img class="blk" src="{B['amethyst_block']}" style="width:78px; height:78px; z-index:1;" alt="Amethyst Block" />
          </div>

          <svg width="96" height="40" viewBox="0 0 96 40">
            <path d="M6,20 L70,20" stroke="#8C4EC4" stroke-width="6.5" stroke-linecap="round"/>
            <polygon points="66,6 90,20 66,34" fill="#8C4EC4"/>
          </svg>

          <img src="{hero_uri}" style="width:94px; height:auto;" alt="Amethyst Golem" />
        </div>
      </div>

      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="0,0 96,96 0,96" fill="#9EB2C8" stroke="#242834" stroke-width="3"/>
        <text x="30" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#242834" stroke-width="5" paint-order="stroke">12</text>
      </svg>
    </div>

    <!-- ==================== RIGHT PAGE (13) ==================== -->
    <div class="page page-right">
      <div class="trim-top"></div>
      <div class="trim-bot"></div>

      <!-- Top Card: Record from Note Block -> Sing on Jukebox (Enlarged +25% & grounded on isometric floor tiles!) -->
      <div class="tunic-card" style="margin-top:8px;">
        <div class="tunic-card-head slate">
          {sga_record}
          <span style="font-size:24px; color:#FFFFFF; font-weight:900;">♪ ♫</span>
        </div>

        <div class="loop-body">
          <svg style="position:absolute; inset:0; width:100%; height:100%; z-index:4;" viewBox="0 0 820 670" xmlns="http://www.w3.org/2000/svg">
            <defs>
              <marker id="arrVio" viewBox="0 0 12 12" refX="9" refY="6" markerWidth="8" markerHeight="8" orient="auto">
                <path d="M1,1 L11,6 L1,11 Z" fill="#8C4EC4"/>
              </marker>
            </defs>

            <pattern id="agrid" width="28" height="28" patternUnits="userSpaceOnUse">
              <circle cx="2" cy="2" r="1.2" fill="#B5C2D6" opacity="0.45"/>
            </pattern>
            <rect width="820" height="670" fill="url(#agrid)"/>

            <!-- Floor under the note block and the listening golem (the jukebox is its own ground) -->
            <polygon points="104,452 240,392 430,452 294,512" fill="#E6DCF4" stroke="#5D4A82" stroke-width="2.5"/>

            <!-- Sound wave arcs from Note Block to Listening Golem -->
            <g fill="none" stroke="#8C4EC4" stroke-width="3.6" stroke-linecap="round">
              <path d="M178,242 A46,46 0 0,1 178,320"/>
              <path d="M200,222 A70,70 0 0,1 200,340" opacity="0.72"/>
              <path d="M222,204 A94,94 0 0,1 222,358" opacity="0.45"/>
            </g>

            <!-- Floating notes from Note Block -->
            <g font-family="DejaVu Sans, sans-serif" font-weight="900" stroke="#221830" stroke-width="1.8" paint-order="stroke">
              <text x="128" y="182" font-size="38" fill="#E65C9C">♪</text>
              <text x="196" y="152" font-size="42" fill="#52B8D8">♫</text>
              <text x="266" y="176" font-size="34" fill="#9A5CE6">♪</text>
            </g>

            <!-- Curved arrow: Listening Golem -> Singing on Jukebox -->
            <path d="M424,316 C458,316 476,316 510,316" fill="none" stroke="#8C4EC4" stroke-width="6" marker-end="url(#arrVio)"/>

            <!-- Rising musical choir notes above Singing Golem -->
            <g font-family="DejaVu Sans, sans-serif" font-weight="900" stroke="#221830" stroke-width="2" paint-order="stroke">
              <text x="530" y="128" font-size="42" fill="#E65C9C">♫</text>
              <text x="634" y="88" font-size="48" fill="#9A5CE6">♪</text>
              <text x="726" y="142" font-size="44" fill="#52B8D8">♬</text>
              <text x="748" y="236" font-size="36" fill="#58C48A">♪</text>
            </g>
          </svg>

          <!-- Enlarged 3D Note Block (Left) -->
          <img class="blk" src="{B['note_block']}" style="position:absolute; left:36px; top:298px; width:136px; height:136px; z-index:10;" alt="Note Block" />

          <!-- Enlarged 3D Listening Amethyst Golem (Center-Left) -->
          <img src="{listen_uri}" style="position:absolute; left:210px; top:146px; width:220px; height:auto; z-index:10;" alt="Listening" />

          <!-- Enlarged 3D Singing Amethyst Golem standing on 3D Jukebox  -->
          <img src="{sing_uri}" style="position:absolute; right:88px; top:112px; width:246px; height:auto; z-index:12;" alt="Singing" />
          <img class="blk" src="{B['jukebox']}" style="position:absolute; right:116px; top:432px; width:176px; height:176px; z-index:10;" alt="Jukebox" />
          <!-- Empty hand right-click starts recording, a second click stops it -->
          <div style="position:absolute; left:262px; top:96px; z-index:14; display:flex; align-items:center; gap:4px; background:#FFFFFF; border:2.5px solid #242034; border-radius:10px; padding:5px 8px;">
            <svg width="24" height="30" viewBox="0 0 24 30">
              <rect x="2" y="2" width="20" height="26" rx="9" fill="#FFFFFF" stroke="#242034" stroke-width="2.2"/>
              <path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="#8C4EC4" stroke="#242034" stroke-width="2"/>
              <line x1="2" y1="13" x2="22" y2="13" stroke="#242034" stroke-width="2"/>
            </svg>
            <span style="font-size:20px; font-weight:900; color:#C4344C;">&#9679;</span>
          </div>
        </div>
      </div>

      <!-- Bottom Card: Tune Pitch with Amethyst Shard (with Right-Click mouse interaction cue!) -->
      <div class="tunic-card" style="margin-top:20px;">
        <div class="tunic-card-head" style="padding:8px 18px;">
          {sga_tune}
        </div>
        <div class="tune-body">
          <div style="display:flex; align-items:center; gap:8px; background:#EAE4F4; border:2.5px solid #242034; border-radius:10px; padding:6px 10px;">
            <svg width="24" height="30" viewBox="0 0 24 30">
              <rect x="2" y="2" width="20" height="26" rx="9" fill="#FFFFFF" stroke="#242034" stroke-width="2.2"/>
              <path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="#8C4EC4" stroke="#242034" stroke-width="2"/>
              <line x1="2" y1="13" x2="22" y2="13" stroke="#242034" stroke-width="2"/>
            </svg>
            <img class="px-item" src="{shard_uri}" style="width:48px; height:48px;" alt="Amethyst Shard" />
          </div>
          <span style="font-size:34px; font-weight:900; color:#8C4EC4;">+</span>
          <img src="{hero_uri}" style="width:78px; height:auto;" alt="Amethyst Golem" />
          <svg width="72" height="36" viewBox="0 0 72 36">
            <path d="M6,18 L50,18" stroke="#6484A8" stroke-width="5.5" stroke-linecap="round"/>
            <polygon points="46,6 66,18 46,30" fill="#6484A8"/>
          </svg>
          <!-- Rising pitch stair visual -->
          <svg width="160" height="86" viewBox="0 0 160 86" xmlns="http://www.w3.org/2000/svg">
            <path d="M14,72 L138,16" stroke="#8C4EC4" stroke-width="3" stroke-dasharray="6,5"/>
            <polygon points="130,10 146,12 138,26" fill="#8C4EC4"/>
            <text x="16" y="66" font-family="DejaVu Sans, sans-serif" font-size="30" font-weight="900" fill="#52B8D8" stroke="#221830" stroke-width="1.6" paint-order="stroke">♪</text>
            <text x="64" y="46" font-family="DejaVu Sans, sans-serif" font-size="34" font-weight="900" fill="#9A5CE6" stroke="#221830" stroke-width="1.6" paint-order="stroke">♫</text>
            <text x="112" y="28" font-family="DejaVu Sans, sans-serif" font-size="38" font-weight="900" fill="#E65C9C" stroke="#221830" stroke-width="1.6" paint-order="stroke">♬</text>
          </svg>
        </div>
      </div>

      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="96,0 96,96 0,96" fill="#9EB2C8" stroke="#242834" stroke-width="3"/>
        <text x="66" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#242834" stroke-width="5" paint-order="stroke">13</text>
      </svg>
    </div>

    <svg class="paper-grain" width="1836" height="1172" viewBox="0 0 1836 1172" xmlns="http://www.w3.org/2000/svg">
      <filter id="pgrain"><feTurbulence type="fractalNoise" baseFrequency="0.72" numOctaves="3" stitchTiles="stitch"/><feColorMatrix type="saturate" values="0"/></filter>
      <rect width="1836" height="1172" filter="url(#pgrain)"/>
    </svg>
  </div>
</div>
<!-- A previous owner's notes (guidebook.py): each one true in the mod -->
<div style="position:absolute; left:42px; top:34px; width:1836px; height:1172px; pointer-events:none;">
  {gb.pen_defs()}
  {gb.note("no song yet? it chimes<br>along to noises nearby", 640, 600, size=27, rotate=-4)}
  {gb.note("a disc playing nearby?<br>it stops &amp; dances!", 990, 652, size=27, rotate=-2)}
  {gb.circle(458, 878, 46, 24, seed="sixteen")}
  {gb.note("blocks it can hear!", 504, 826, size=25, rotate=-5)}
  {gb.note("same song = they sing in time.<br>a row of jukeboxes = a choir!", 1000, 1010, size=31, rotate=-2.5)}
</div>
</body>
</html>
"""


def render_amethyst_poster(out_png: Path) -> Path:
    tunic_dir = REPO / "build/posters/renders_tunic"
    blocks_dir = REPO / "build/posters/blocks_tunic"
    renders = {k: tunic_dir / f"{k}.png" for k in ("amethyst_hero", "amethyst_listening", "amethyst_singing")}
    blocks = {k: blocks_dir / f"{k}.png" for k in ("carved_pumpkin", "amethyst_block", "note_block", "jukebox")}

    html = build_amethyst_html(renders, blocks)
    out_png.parent.mkdir(parents=True, exist_ok=True)
    html_out = out_png.with_suffix(".html")
    html_out.write_text(html, encoding="utf-8")

    cmd = [
        chrome(),
        "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--hide-scrollbars",
        "--force-device-scale-factor=2", "--window-size=1920,1240",
        f"--screenshot={out_png}", f"file://{html_out}",
    ]
    subprocess.run(cmd, check=True, capture_output=True)
    with Image.open(out_png) as im:
        print(f"Rendered Amethyst Golem spread: {out_png} ({im.size[0]}x{im.size[1]})")
    return out_png


if __name__ == "__main__":
    render_amethyst_poster(REPO / "build/posters/amethyst_golem_poster.png")
