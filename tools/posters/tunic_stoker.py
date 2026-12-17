#!/usr/bin/env python3
"""Generate an authentic 2-page TUNIC instruction-booklet spread for the Stoker Golem,
directly modeled on TUNIC's actual dark/diagram spreads (pages 25-26 & 37):

  - Page 14 (Left): Full-bleed dark obsidian-volcanic hero plate with crisp geometric
    ember rays, folded TUNIC ribbon banner, huge flat-printed 3D Stoker Golem, and
    sleek thin-bordered 2-block build schematic.
  - Page 15 (Right): Deep indigo-charcoal spread with crisp off-white rounded TUNIC
    cards, colored header bars, border-overlapping 3D poses, real 3D vanilla blocks,
    real Minecraft SGA runes (ascii_sga.png), and diagonal corner page triangles.
  - Strictly 16x base textures (no 32x) and zero blurred/faded drop shadows.
"""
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
from java_to_bbmodel import export_stoker_golem  # noqa: E402
from render3d import STOKER_POSES, render_poses_headless  # noqa: E402
from render_blocks import build_all_block_specs, render_blocks_headless  # noqa: E402
from tunic_filter import apply_tunic_filter  # noqa: E402
from browser import chrome  # noqa: E402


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


def build_booklet_html(renders: dict[str, Path], blocks: dict[str, Path]) -> str:
    hero_uri = _b64_png(renders["hero_lit"])
    stoke_uri = _b64_png(renders["stoking"])
    carry_uri = _b64_png(renders["carrying"])

    B = {k: _b64_png(v) for k, v in blocks.items()}
    IT = {
        name: _vanilla_item_uri(name)
        for name in ("coal", "charcoal", "beef", "cooked_beef", "raw_iron", "iron_ingot")
    }
    fire_uri = _img_data_url(vanilla_jar.open_image("textures/block/fire_0.png").convert("RGBA").crop((0, 0, 16, 16)))

    # Real Minecraft SGA runes tinted for dark & light TUNIC headers
    sga_walking = _sga_img_tag("WALKING FURNACE", (245, 178, 86), scale=3, opacity=0.92)
    sga_build = _sga_img_tag("BUILD", (184, 212, 232), scale=2, opacity=0.92)
    sga_work = _sga_img_tag("WORK LOOP", (255, 255, 255), scale=3, opacity=0.96)
    sga_logs = _sga_img_tag("CHARCOAL", (255, 255, 255), scale=2, opacity=0.95)
    sga_chain = _sga_img_tag("CHAIN COOK", (255, 255, 255), scale=2, opacity=0.95)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Stoker Golem — TUNIC Guide Spread</title>
<style>
  * {{
    box-sizing: border-box;
    margin: 0;
    padding: 0;
  }}

  html, body {{
    width: 1920px;
    height: 1240px;
    overflow: hidden;
    background: #141318;
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    color: #1F242D;
    -webkit-font-smoothing: antialiased;
  }}

  .desk {{
    position: relative;
    width: 1920px;
    height: 1240px;
    background: #141318;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 34px 42px;
  }}

  /* Open 2-page TUNIC booklet with crisp white outer paper trim (like p.25-26!) */
  .booklet {{
    position: relative;
    width: 1836px;
    height: 1172px;
    display: grid;
    grid-template-columns: 1fr 1fr;
    background: #F4F5F7;
    border-radius: 3px;
    border: 2px solid #0C0B0F;
    overflow: hidden;
  }}

  /* Each page has TUNIC's signature crisp white top/bottom margin strip around a rich dark field */
  .page {{
    position: relative;
    height: 100%;
    background: #F4F5F7;
    padding: 34px 0 42px 0;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }}

  .page-field {{
    position: relative;
    flex: 1;
    overflow: hidden;
    display: flex;
    flex-direction: column;
  }}

  /* Left Page: Deep obsidian-violet full-bleed illustration field (inspired by p.25 & p.37) */
  .page-left .page-field {{
    background:
      radial-gradient(circle at 50% 45%, #3C2122 0%, #201926 52%, #15141E 100%);
    padding: 24px 44px 28px 40px;
  }}

  /* Right Page: Deep midnight-indigo graphic guide field (inspired by p.26 Survival Tips!) */
  .page-right .page-field {{
    background:
      radial-gradient(circle at 46% 42%, #243248 0%, #1B1E2E 58%, #151622 100%);
    padding: 24px 40px 28px 44px;
  }}

  /* Subtle top/bottom color accent hairline like TUNIC p.16 & p.26 */
  .edge-bar-top {{
    position: absolute;
    top: 0; left: 0; right: 0;
    height: 6px;
    background: linear-gradient(to right, #D86428, #C2436A 50%, #4C7BA6 100%);
    z-index: 20;
  }}
  .edge-bar-bot {{
    position: absolute;
    bottom: 0; left: 0; right: 0;
    height: 6px;
    background: linear-gradient(to right, #D86428, #C2436A 50%, #4C7BA6 100%);
    z-index: 20;
  }}

  /* Center booklet fold shadow + two metallic staples */
  .gutter-shadow {{
    position: absolute;
    top: 0; bottom: 0; left: 50%;
    width: 52px;
    transform: translateX(-50%);
    background: linear-gradient(
      to right,
      transparent 0%,
      rgba(8, 8, 14, 0.14) 30%,
      rgba(4, 4, 8, 0.45) 50%,
      rgba(8, 8, 14, 0.14) 70%,
      transparent 100%
    );
    pointer-events: none;
    z-index: 40;
  }}

  .staple {{
    position: absolute;
    left: 50%;
    transform: translateX(-50%);
    width: 6px;
    height: 44px;
    border-radius: 3px;
    background: linear-gradient(to right, #6E6E74, #E4E4EA 45%, #8E8E96 85%, #46464C);
    border: 1px solid #2A2A30;
    z-index: 45;
  }}
  .staple.top {{ top: 270px; }}
  .staple.bot {{ bottom: 270px; }}

  /* Signature TUNIC Diagonal Corner Page-Number Triangles! */
  .corner-num {{
    position: absolute;
    bottom: 0;
    width: 96px;
    height: 96px;
    z-index: 35;
    pointer-events: none;
  }}
  .page-left .corner-num {{ left: 0; }}
  .page-right .corner-num {{ right: 0; }}

  /* Signature TUNIC Folded Ribbon Banner (like p.17 & p.26!) */
  .ribbon-wrap {{
    position: relative;
    z-index: 25;
    display: flex;
    flex-direction: column;
    align-items: center;
    margin-top: -4px;
    gap: 8px;
  }}

  /* Flat crisp 16x item icons & 3D blocks */
  .px-item {{
    image-rendering: pixelated;
    display: block;
  }}
  .blk {{
    display: block;
    object-fit: contain;
  }}

  /* ================= LEFT PAGE (PAGE 14) ================= */
  .hero-stage {{
    position: relative;
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: center;
    z-index: 10;
  }}

  .hero-img {{
    position: relative;
    width: 445px;
    height: auto;
    z-index: 12;
    margin-top: 10px;
  }}

  /* Grounded TUNIC stat bar (replaces floating web pills!) */
  .stat-strip {{
    position: relative;
    z-index: 16;
    margin: 0 18px 10px 18px;
    background: #1C202E;
    border: 3px solid #121018;
    border-radius: 10px;
    padding: 8px 18px;
    display: flex;
    align-items: center;
    justify-content: space-around;
    font-family: 'Liberation Sans', sans-serif;
    font-weight: 900;
    font-size: 19px;
    color: #F4F0E8;
  }}
  .stat-item {{ display: flex; align-items: center; gap: 7px; }}
  .stat-div {{ width: 2px; height: 22px; background: #485468; }}

  /* Sleek TUNIC p.37-style Build box (warm parchment body on dark page!) */
  .build-box {{
    position: relative;
    z-index: 15;
    margin: 0 18px 6px 18px;
    background: #EAE4D6;
    border: 3px solid #121018;
    border-radius: 10px;
    overflow: hidden;
    display: flex;
    flex-direction: column;
  }}

  .build-box-head {{
    background: #3A5068;
    padding: 7px 18px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    border-bottom: 3px solid #121018;
  }}

  .build-box-body {{
    padding: 12px 44px;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }}

  /* ================= RIGHT PAGE (PAGE 15 — WARM PARCHMENT CARDS ON DARK!) ================= */
  .tunic-card {{
    position: relative;
    background: #EAE4D6;
    border: 3px solid #1A202A;
    border-radius: 12px;
    overflow: visible;
    display: flex;
    flex-direction: column;
  }}

  .tunic-card-head {{
    background: #527491;
    border-radius: 9px 9px 0 0;
    padding: 10px 20px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    border-bottom: 3px solid #1A202A;
  }}

  .tunic-card-head.ember {{
    background: #B04535;
  }}

  .loop-body {{
    position: relative;
    height: 620px;
    border-radius: 0 0 14px 14px;
    overflow: visible;
  }}

  /* Border-breaking 3D Golems (classic TUNIC p.26 touch!) */
  .loop-carrying {{
    position: absolute;
    left: 174px;
    top: 264px;
    width: 192px;
    z-index: 12;
  }}

  .loop-stoking {{
    position: absolute;
    left: 382px;
    top: 168px;
    width: 238px;
    z-index: 14;
  }}

  .right-bottom {{
    display: grid;
    grid-template-columns: 1.08fr 0.92fr;
    gap: 18px;
    margin-top: 20px;
  }}

  .mini-body {{
    padding: 16px 14px;
    display: flex;
    align-items: center;
    justify-content: space-around;
    gap: 6px;
  }}

  /* Subtle paper print grain across the whole booklet */
  .paper-grain {{
    position: absolute;
    inset: 0;
    pointer-events: none;
    z-index: 50;
    opacity: 0.08;
    mix-blend-mode: overlay;
  }}
</style>
</head>
<body>
<div class="desk">
  <div class="booklet">
    <div class="gutter-shadow"></div>
    <div class="staple top"></div>
    <div class="staple bot"></div>

    <!-- ==================== LEFT PAGE (14 — DARK FULL-BLEED HERO PLATE) ==================== -->
    <div class="page page-left">
      <div class="page-field">
        <div class="edge-bar-top"></div>
        <div class="edge-bar-bot"></div>

        <!-- Signature TUNIC Folded Ribbon Banner -->
        <div class="ribbon-wrap">
          <svg width="580" height="94" viewBox="0 0 580 94" xmlns="http://www.w3.org/2000/svg">
            <!-- Left & Right folded ribbon tails -->
            <polygon points="18,22 72,22 72,78 18,78 36,50" fill="#8C2F4C" stroke="#18121A" stroke-width="3" stroke-linejoin="round"/>
            <polygon points="562,22 508,22 508,78 562,78 544,50" fill="#8C2F4C" stroke="#18121A" stroke-width="3" stroke-linejoin="round"/>
            <!-- Main ribbon body -->
            <rect x="64" y="8" width="452" height="66" rx="8" fill="#B8456A" stroke="#18121A" stroke-width="3.2"/>
            <!-- Thin ornamental inner linework (TUNIC p.17 & p.26 motif) -->
            <line x1="92" y1="18" x2="488" y2="18" stroke="#E89CB4" stroke-width="1.6" opacity="0.75"/>
            <line x1="92" y1="64" x2="488" y2="64" stroke="#E89CB4" stroke-width="1.6" opacity="0.75"/>
            <polygon points="290,14 296,18 290,22 284,18" fill="#F7D89C"/>
            <polygon points="290,60 296,64 290,68 284,64" fill="#F7D89C"/>
            <!-- Crisp white-filled, dark-outlined TUNIC title -->
            <text x="290" y="54" text-anchor="middle"
                  font-family="Bitstream Charter, Liberation Serif, Georgia, serif"
                  font-size="40" font-weight="900" letter-spacing="4"
                  fill="#FAF6F0" stroke="#1A121C" stroke-width="5" paint-order="stroke">STOKER GOLEM</text>
          </svg>
          {sga_walking}
        </div>

        <!-- Hero Stage: Flat Geometric Ember Burst (inspired by TUNIC p.25 glowing gems!) -->
        <div class="hero-stage">
          <svg style="position:absolute; inset:0; width:100%; height:100%; z-index:4;" viewBox="0 0 820 680" xmlns="http://www.w3.org/2000/svg">
            <!-- Crisp geometric TUNIC radiant lines around the Stoker Golem (like p.25!) -->
            <g stroke="#F09A3E" stroke-width="2.4" stroke-linecap="round" opacity="0.58">
              <line x1="410" y1="40" x2="410" y2="96"/>
              <line x1="270" y1="88" x2="305" y2="145"/>
              <line x1="550" y1="88" x2="515" y2="145"/>
              <line x1="168" y1="196" x2="222" y2="230"/>
              <line x1="652" y1="196" x2="598" y2="230"/>
              <line x1="130" y1="340" x2="195" y2="340"/>
              <line x1="690" y1="340" x2="625" y2="340"/>
              <line x1="175" y1="478" x2="228" y2="446"/>
              <line x1="645" y1="478" x2="592" y2="446"/>
            </g>
            <!-- Subtle amber-ember spark dots -->
            <g fill="#FFD56B">
              <circle cx="240" cy="140" r="3.5"/>
              <circle cx="590" cy="150" r="4"/>
              <circle cx="195" cy="275" r="3"/>
              <circle cx="628" cy="295" r="3.5"/>
              <circle cx="235" cy="415" r="3"/>
              <circle cx="585" cy="420" r="3"/>
            </g>

            <!-- Flat crisp basalt-step isometric platform (inspired by p.25 altar steps!) -->
            <polygon points="410,470 645,575 410,668 175,575" fill="#2B2433" stroke="#D87A34" stroke-width="2.5"/>
            <polygon points="410,486 606,575 410,650 214,575" fill="#211C28" stroke="#6E8FA8" stroke-width="1.8" stroke-dasharray="7,5"/>

            <!-- Stylized flat inked smoke puffs rising from chimney -->
            <g fill="#4A4554" stroke="#14121A" stroke-width="2.4">
              <circle cx="412" cy="108" r="19"/>
              <circle cx="436" cy="86" r="23"/>
              <circle cx="404" cy="64" r="26"/>
              <circle cx="444" cy="48" r="18"/>
            </g>
          </svg>

          <!-- Flat TUNIC-Filtered 3D Hero Stoker Golem -->
          <img class="hero-img" src="{hero_uri}" alt="Stoker Golem" />
        </div>

        <!-- Grounded TUNIC Stat Strip (replaces floating pills & paintbrush fire icon!) -->
        <div class="stat-strip">
          <div class="stat-item">
            <svg width="22" height="22" viewBox="0 0 24 24"><path d="M12 21s-7.5-4.7-9.6-9.2C.9 8.6 3.1 5 6.8 5c2.1 0 3.8 1.2 5.2 2.9C13.4 6.2 15.1 5 17.2 5c3.7 0 5.9 3.6 4.4 6.8C19.5 16.3 12 21 12 21z" fill="#E0483E" stroke="#121018" stroke-width="1.8"/></svg>
            <span>×10</span>
          </div>
          <div class="stat-div"></div>
          <div class="stat-item">
            <img class="px-item" src="{fire_uri}" style="width:26px; height:26px;" alt="Fire" />
            <svg width="22" height="22" viewBox="0 0 24 24"><path d="M12 2l8 4v6c0 5-3.4 9.2-8 10-4.6-.8-8-5-8-10V6l8-4z" fill="#F0C858" stroke="#121018" stroke-width="1.8"/><polyline points="8.5,12 11,14.5 15.8,9.5" fill="none" stroke="#121018" stroke-width="2.4" stroke-linecap="round"/></svg>
          </div>
          <div class="stat-div"></div>
          <div class="stat-item">
            <img class="px-item" src="{IT['raw_iron']}" style="width:26px; height:26px;" alt="Items per trip" />
            <span>×16</span>
          </div>
          <div class="stat-div"></div>
          <div class="stat-item">
            <svg width="24" height="22" viewBox="0 0 26 24" fill="none" stroke="#8AC4E8" stroke-width="2.2" stroke-linecap="round">
              <ellipse cx="13" cy="13" rx="10" ry="5" stroke-dasharray="3,3"/>
              <line x1="13" y1="3" x2="13" y2="21"/>
              <circle cx="13" cy="13" r="2.5" fill="#F09A3E" stroke="none"/>
            </svg>
            <span>32</span>
          </div>
        </div>

        <!-- Build Schematic (warm parchment interior, no macOS dots!) -->
        <div class="build-box">
          <div class="build-box-head">
            {sga_build}
            <img class="blk" src="{B['carved_pumpkin']}" style="width:22px; height:22px;" alt="Pumpkin" />
          </div>
          <div class="build-box-body">
            <!-- Real 3D Carved Pumpkin on Chiseled Polished Blackstone -->
            <div style="position:relative; width:96px; height:136px; display:flex; flex-direction:column; align-items:center; justify-content:center;">
              <img class="blk" src="{B['carved_pumpkin']}" style="width:80px; height:80px; z-index:2; margin-bottom:-24px;" alt="Carved Pumpkin" />
              <img class="blk" src="{B['chiseled_polished_blackstone']}" style="width:80px; height:80px; z-index:1;" alt="Chiseled Polished Blackstone" />
            </div>

            <!-- Crisp Ember Arrow -->
            <svg width="110" height="44" viewBox="0 0 110 44">
              <path d="M8,22 L84,22" stroke="#B04535" stroke-width="6.5" stroke-linecap="round"/>
              <polygon points="80,7 104,22 80,37" fill="#B04535"/>
            </svg>

            <!-- Result: Flat Mini Stoker Golem -->
            <img src="{hero_uri}" style="width:108px; height:auto;" alt="Result" />
          </div>
        </div>
      </div>

      <!-- Iconic TUNIC Bottom-Left Diagonal Corner Page Triangle -->
      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="0,0 96,96 0,96" fill="#B8C0CA" stroke="#242834" stroke-width="3"/>
        <text x="30" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#242834" stroke-width="5" paint-order="stroke">14</text>
      </svg>
    </div>

    <!-- ==================== RIGHT PAGE (15 — TUNIC p.26 WARM PARCHMENT CARDS ON DARK!) ==================== -->
    <div class="page page-right">
      <div class="page-field">
        <div class="edge-bar-top"></div>
        <div class="edge-bar-bot"></div>

        <!-- TOP CARD: Visual Work Loop -->
        <div class="tunic-card">
          <div class="tunic-card-head">
            {sga_work}
            <img class="px-item" src="{fire_uri}" style="width:26px; height:26px;" alt="Fire" />
          </div>

          <div class="loop-body">
            <svg style="position:absolute; inset:0; width:100%; height:100%; z-index:4;" viewBox="0 0 828 620" xmlns="http://www.w3.org/2000/svg">
              <defs>
                <marker id="arrEmber" viewBox="0 0 12 12" refX="9" refY="6" markerWidth="8" markerHeight="8" orient="auto">
                  <path d="M1,1 L11,6 L1,11 Z" fill="#C4442E"/>
                </marker>
                <marker id="arrSlate" viewBox="0 0 12 12" refX="9" refY="6" markerWidth="8" markerHeight="8" orient="auto">
                  <path d="M1,1 L11,6 L1,11 Z" fill="#2D3A4B"/>
                </marker>
                <marker id="arrBlue" viewBox="0 0 12 12" refX="9" refY="6" markerWidth="8" markerHeight="8" orient="auto">
                  <path d="M1,1 L11,6 L1,11 Z" fill="#3B6E96"/>
                </marker>
              </defs>

              <!-- Subtle technical dot grid inside warm parchment card -->
              <pattern id="cgrid" width="28" height="28" patternUnits="userSpaceOnUse">
                <circle cx="2" cy="2" r="1.2" fill="#8C8272" opacity="0.38"/>
              </pattern>
              <rect width="828" height="620" fill="url(#cgrid)"/>

              <!-- 1. Input Chest -> Carrying Golem -->
              <path d="M124,352 L170,352" fill="none" stroke="#C4442E" stroke-width="5" marker-end="url(#arrEmber)"/>

              <!-- 2. Carrying Golem -> Stoking Golem -->
              <path d="M362,324 L392,298" fill="none" stroke="#C4442E" stroke-width="5" marker-end="url(#arrEmber)"/>

              <!-- 3. Stoking Golem -> 3 Specialist Furnaces -->
              <path d="M582,228 C610,174 624,142 650,136" fill="none" stroke="#2D3A4B" stroke-width="4" marker-end="url(#arrSlate)"/>
              <path d="M604,292 L648,292" fill="none" stroke="#2D3A4B" stroke-width="4" marker-end="url(#arrSlate)"/>
              <path d="M586,356 C610,406 624,444 650,456" fill="none" stroke="#2D3A4B" stroke-width="4" marker-end="url(#arrSlate)"/>

              <!-- 4. Return Output Loop MERGING from ALL THREE furnaces back to Output Chest! -->
              <path d="M778,460 L806,460 L806,128" fill="none" stroke="#3B6E96" stroke-width="3.8" stroke-dasharray="9,6"/>
              <path d="M778,292 L806,292" fill="none" stroke="#3B6E96" stroke-width="3.8" stroke-dasharray="9,6"/>
              <path d="M778,128 L806,128 C806,24 224,24 122,92" fill="none" stroke="#3B6E96" stroke-width="4" stroke-dasharray="10,7" marker-end="url(#arrBlue)"/>
            </svg>

            <!-- Output Chest (Top Left) -->
            <div style="position:absolute; left:36px; top:76px; z-index:10; display:flex; flex-direction:column; align-items:center; gap:6px;">
              <img class="blk" src="{B['chest']}" style="width:76px; height:76px;" alt="Output Chest" />
              <div style="display:flex; gap:8px;">
                <img class="px-item" src="{IT['cooked_beef']}" style="width:30px; height:30px;" alt="Cooked Beef" />
                <img class="px-item" src="{IT['iron_ingot']}" style="width:30px; height:30px;" alt="Iron Ingot" />
              </div>
            </div>

            <!-- Input Chest (Middle Left) -->
            <div style="position:absolute; left:36px; top:312px; z-index:10;">
              <img class="blk" src="{B['chest']}" style="width:76px; height:76px;" alt="Chest" />
            </div>

            <!-- Enlarged, readable Container Filter Callout (Bottom Left of diagram!) -->
            <div style="position:absolute; left:24px; bottom:18px; z-index:14; display:flex; align-items:center; gap:14px; background:#DFD6C4; border:2.5px solid #2A3444; border-radius:10px; padding:8px 14px;">
              <div style="position:relative; display:flex;">
                <img class="blk" src="{B['chest']}" style="width:48px; height:48px;" alt="Chest" />
                <svg style="position:absolute; right:-5px; bottom:-4px;" width="22" height="22" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10" fill="#2E8B52" stroke="#182028" stroke-width="2.2"/><polyline points="7,12.5 10.5,16 17,9" fill="none" stroke="#FFFFFF" stroke-width="3.2" stroke-linecap="round"/></svg>
              </div>
              <div style="position:relative; display:flex;">
                <img class="blk" src="{B['copper_chest']}" style="width:48px; height:48px;" alt="Copper Chest" />
                <svg style="position:absolute; right:-5px; bottom:-4px;" width="22" height="22" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10" fill="#2E8B52" stroke="#182028" stroke-width="2.2"/><polyline points="7,12.5 10.5,16 17,9" fill="none" stroke="#FFFFFF" stroke-width="3.2" stroke-linecap="round"/></svg>
              </div>
              <div style="width:2px; height:36px; background:#A89F8D;"></div>
              <div style="position:relative; display:flex;">
                <img class="blk" src="{B['barrel']}" style="width:48px; height:48px;" alt="Barrel" />
                <svg style="position:absolute; inset:0;" width="48" height="48" viewBox="0 0 34 34"><line x1="6" y1="6" x2="28" y2="28" stroke="#182028" stroke-width="6" stroke-linecap="round"/><line x1="28" y1="6" x2="6" y2="28" stroke="#182028" stroke-width="6" stroke-linecap="round"/><line x1="6" y1="6" x2="28" y2="28" stroke="#E04232" stroke-width="3.5" stroke-linecap="round"/><line x1="28" y1="6" x2="6" y2="28" stroke="#E04232" stroke-width="3.5" stroke-linecap="round"/></svg>
              </div>
            </div>

            <!-- Flat TUNIC-Filtered 3D Carrying & Stoking Golems -->
            <img class="loop-carrying" src="{carry_uri}" alt="Carrying" />
            <img class="loop-stoking" src="{stoke_uri}" alt="Stoking" />

            <!-- Three Real 3D Specialist Furnaces (pulled left slightly for right-side return bus) -->
            <div style="position:absolute; right:42px; top:84px; z-index:10; display:flex; align-items:center; gap:8px;">
              <img class="px-item" src="{IT['beef']}" style="width:40px; height:40px;" alt="Raw Beef" />
              <img class="blk" src="{B['smoker_on']}" style="width:82px; height:82px;" alt="Smoker" />
            </div>

            <div style="position:absolute; right:42px; top:250px; z-index:10; display:flex; align-items:center; gap:8px;">
              <img class="px-item" src="{IT['raw_iron']}" style="width:40px; height:40px;" alt="Raw Iron" />
              <img class="blk" src="{B['blast_furnace_on']}" style="width:82px; height:82px;" alt="Blast Furnace" />
            </div>

            <div style="position:absolute; right:42px; top:416px; z-index:10; display:flex; align-items:center; gap:8px;">
              <img class="blk" src="{B['cobblestone']}" style="width:48px; height:48px;" alt="Cobblestone" />
              <img class="blk" src="{B['furnace_on']}" style="width:82px; height:82px;" alt="Furnace" />
            </div>
          </div>
        </div>

        <!-- BOTTOM TWO CARDS: Warm Parchment TUNIC Cards (Logs->Furnace->Charcoal + Chain Cook) -->
        <div class="right-bottom">
          <div class="tunic-card">
            <div class="tunic-card-head ember" style="padding:8px 16px;">
              {sga_logs}
              <div style="display:flex; align-items:center; gap:4px; background:#6E2218; border:2px solid #1A202A; border-radius:6px; padding:2px 6px;">
                <img class="px-item" src="{fire_uri}" style="width:20px; height:20px;" alt="Fuel" />
                <span style="color:#FFB6A6; font-weight:900; font-size:15px;">&#10005;</span>
              </div>
            </div>
            <div class="mini-body">
              <img class="blk" src="{B['oak_log']}" style="width:62px; height:62px;" alt="Oak Log" />
              <svg width="28" height="20" viewBox="0 0 28 20"><path d="M2,10 L20,10 M15,4 L22,10 L15,16" fill="none" stroke="#B04535" stroke-width="3.2" stroke-linecap="round"/></svg>
              <img class="blk" src="{B['furnace_on']}" style="width:62px; height:62px;" alt="Furnace" />
              <svg width="28" height="20" viewBox="0 0 28 20"><path d="M2,10 L20,10 M15,4 L22,10 L15,16" fill="none" stroke="#2E8B52" stroke-width="3.2" stroke-linecap="round"/></svg>
              <img class="px-item" src="{IT['charcoal']}" style="width:48px; height:48px;" alt="Charcoal" />
            </div>
          </div>

          <div class="tunic-card">
            <div class="tunic-card-head" style="padding:8px 16px;">
              {sga_chain}
            </div>
            <div class="mini-body">
              <img class="blk" src="{B['cobblestone']}" style="width:58px; height:58px;" alt="Cobblestone" />
              <svg width="24" height="20" viewBox="0 0 24 20"><path d="M2,10 L18,10 M13,4 L20,10 L13,16" fill="none" stroke="#3B6E96" stroke-width="2.8" stroke-linecap="round"/></svg>
              <img class="blk" src="{B['stone']}" style="width:58px; height:58px;" alt="Stone" />
              <svg width="24" height="20" viewBox="0 0 24 20"><path d="M2,10 L18,10 M13,4 L20,10 L13,16" fill="none" stroke="#3B6E96" stroke-width="2.8" stroke-linecap="round"/></svg>
              <img class="blk" src="{B['smooth_stone']}" style="width:58px; height:58px;" alt="Smooth Stone" />
            </div>
          </div>
        </div>
      </div>

      <!-- Iconic TUNIC Bottom-Right Diagonal Corner Page Triangle -->
      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="96,0 96,96 0,96" fill="#B8C0CA" stroke="#242834" stroke-width="3"/>
        <text x="66" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#242834" stroke-width="5" paint-order="stroke">15</text>
      </svg>
    </div>

    <!-- Subtle Print Paper Grain Overlay -->
    <svg class="paper-grain" width="1836" height="1172" viewBox="0 0 1836 1172" xmlns="http://www.w3.org/2000/svg">
      <filter id="pgrain">
        <feTurbulence type="fractalNoise" baseFrequency="0.72" numOctaves="3" stitchTiles="stitch"/>
        <feColorMatrix type="saturate" values="0"/>
      </filter>
      <rect width="1836" height="1172" filter="url(#pgrain)"/>
    </svg>
  </div>
</div>
</body>
</html>
"""


def render_poster(out_png: Path, force_rerender_3d: bool = False) -> Path:
    models_dir = REPO / "build/posters/models"
    raw_dir = REPO / "build/posters/renders"
    tunic_dir = REPO / "build/posters/renders_tunic"
    blocks_raw = REPO / "build/posters/blocks_raw"
    blocks_tunic = REPO / "build/posters/blocks_tunic"

    raw_renders = {name: raw_dir / f"stoker_golem_{name}.png" for name in STOKER_POSES}
    if force_rerender_3d or not all(p.exists() for p in raw_renders.values()):
        _, json_path = export_stoker_golem(REPO, models_dir)
        raw_renders = render_poses_headless(json_path, STOKER_POSES, raw_dir, size=1024)

    tunic_renders = {}
    for name, raw_p in raw_renders.items():
        dst = tunic_dir / raw_p.name
        if force_rerender_3d or not dst.exists():
            apply_tunic_filter(raw_p, dst)
        tunic_renders[name] = dst

    block_names = list(build_all_block_specs().keys())
    block_paths = {n: blocks_tunic / f"{n}.png" for n in block_names}
    if force_rerender_3d or not all(p.exists() for p in block_paths.values()):
        block_paths = render_blocks_headless(blocks_raw, blocks_tunic, size=512)

    html = build_booklet_html(tunic_renders, block_paths)
    out_png.parent.mkdir(parents=True, exist_ok=True)
    html_out = out_png.with_suffix(".html")
    html_out.write_text(html, encoding="utf-8")

    cmd = [
        chrome(),
        "--headless=new",
        "--no-sandbox",
        "--disable-gpu-sandbox",
        "--hide-scrollbars",
        "--force-device-scale-factor=2",
        "--window-size=1920,1240",
        f"--screenshot={out_png}",
        f"file://{html_out}",
    ]
    subprocess.run(cmd, check=True, capture_output=True)
    with Image.open(out_png) as im:
        print(f"Rendered TUNIC dark/light booklet spread: {out_png} ({im.size[0]}x{im.size[1]})")
    return out_png


if __name__ == "__main__":
    out = REPO / "build/posters/stoker_golem_poster.png"
    render_poster(out, force_rerender_3d="--rerender-3d" in sys.argv)
