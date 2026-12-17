#!/usr/bin/env python3
"""Generate an authentic TUNIC p.39 (The Swamp Map) + p.43 (Holy Cross Puzzle) 2-page spread
for Relic Shreds -> Relic Maps -> Relic Vaults (p.24–25).
Uses strictly 16x textures, exact 45/30 true-isometric 3D Vault/Quartz/Statue renders,
real Minecraft SGA runes, and zero blurred shadows.
"""
from __future__ import annotations

import base64
import io
import subprocess
import sys
from pathlib import Path
from PIL import Image, ImageChops, ImageEnhance, ImageFilter, ImageOps

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))

from tunic_stoker import _b64_png, _sga_img_tag, _vanilla_item_uri  # noqa: E402
from tunic_gems import _tint_gem_uri  # noqa: E402

TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"


def _cel_shade_screenshot_uri(src_path: Path, out_w: int = 740, out_h: int = 510) -> str:
    """Apply a crisp TUNIC manual cel-shade + dark ink contour + halftone print filter
    using pure PIL (like TUNIC p.40 & p.44 framed screenshots), lifting dark Deepslate
    shadows into rich slate-indigo so zero detail crushes to pure black.
    """
    im = Image.open(src_path).convert("RGB")
    src_ar = im.width / im.height
    dst_ar = out_w / out_h
    if src_ar > dst_ar:
        nw = int(im.height * dst_ar)
        x0 = (im.width - nw) // 2
        im = im.crop((x0, 0, x0 + nw, im.height))
    else:
        nh = int(im.width / dst_ar)
        y0 = (im.height - nh) // 2
        im = im.crop((0, y0, im.width, y0 + nh))
    im = im.resize((out_w, out_h), Image.Resampling.LANCZOS)

    # 1. Lift shadows strongly with gamma 0.56 + TUNIC slate-indigo floor (#262C42) and soften pure-white floor blowout
    r_lut = [int(38 + ((i / 255.0) ** 0.56) * 204) for i in range(256)]
    g_lut = [int(44 + ((i / 255.0) ** 0.56) * 198) for i in range(256)]
    b_lut = [int(66 + ((i / 255.0) ** 0.56) * 178) for i in range(256)]
    im = im.point(r_lut + g_lut + b_lut)

    # 2. Warm saturation boost + 4-bit cel posterization (preserves Deepslate brick & chest detail!)
    im = ImageEnhance.Color(im).enhance(1.32)
    smooth = im.filter(ImageFilter.MedianFilter(size=3))
    cel = ImageOps.posterize(smooth, bits=4)

    # 3. Crisp dark comic ink edges via luminance FIND_EDGES
    edges = smooth.convert("L").filter(ImageFilter.FIND_EDGES)
    edges = edges.point(lambda p: 255 if p > 54 else (int((p - 26) * 9.0) if p > 26 else 0))
    ink = Image.new("RGB", (out_w, out_h), (24, 24, 42))
    out = Image.composite(ink, cel, edges)

    # 4. Subtle 45-degree halftone print dot texture
    ht = Image.new("L", (out_w, out_h), 255)
    hp = ht.load()
    for y in range(0, out_h, 4):
        off = 2 if (y // 4) % 2 else 0
        for x in range(off, out_w, 4):
            hp[x, y] = 238
    out = ImageChops.multiply(out, ht.convert("RGB"))

    buf = io.BytesIO()
    out.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def build_relic_vaults_html() -> str:
    # True-isometric (yaw 45, pitch 30, fov 16) 3D renders
    vault_3d = _b64_png(REPO / "build/posters/blocks_tunic/vault_iso.png")
    chest_3d = _b64_png(REPO / "build/posters/blocks_tunic/chest.png")
    vault_shot_uri = _cel_shade_screenshot_uri(REPO / "docs/showcase/relic-vault.png", 740, 510)

    # 16x Relic Map & Artifact icons
    shred4 = _b64_png(TA_TEX / "relic_map_shred_4.png")
    shred9 = _b64_png(TA_TEX / "relic_map_shred_9.png")
    map_whole = _b64_png(TA_TEX / "relic_map_shred_whole.png")
    chisel = _b64_png(TA_TEX / "chisel.png")
    totem_end = _b64_png(TA_TEX / "totem_of_the_end.png")
    gem_gold = _tint_gem_uri("gem", (245, 206, 68))

    # 16x Vanilla icons
    emerald = _vanilla_item_uri("emerald")
    pickaxe = _vanilla_item_uri("iron_pickaxe")
    trial_key = _vanilla_item_uri("trial_key")
    nsword = _vanilla_item_uri("netherite_sword")
    diamond = _vanilla_item_uri("diamond")
    ebook = _vanilla_item_uri("enchanted_book")

    # Real Minecraft SGA runes
    sga_sub = _sga_img_tag("TORN MAPS AND RUNES", (236, 208, 134), scale=2, opacity=0.94)
    sga_find = _sga_img_tag("FIND SHREDS", (246, 240, 224), scale=2, opacity=0.95)
    sga_craft = _sga_img_tag("COMBINE MAP", (246, 240, 224), scale=2, opacity=0.95)
    sga_dig = _sga_img_tag("DIG AT MARK", (246, 240, 224), scale=2, opacity=0.95)
    sga_panel = _sga_img_tag("CARVE RUNE PANEL", (255, 250, 236), scale=3, opacity=0.96)
    sga_chamber = _sga_img_tag("VAULT CHAMBER", (255, 250, 236), scale=3, opacity=0.96)

    # Individual glowing SGA runes for the 2x2 map corner & wall panel (W, A, R, D)
    r_w_dark = _sga_img_tag("W", (42, 34, 52), scale=3, opacity=0.94)
    r_a_dark = _sga_img_tag("A", (42, 34, 52), scale=3, opacity=0.94)
    r_r_dark = _sga_img_tag("R", (42, 34, 52), scale=3, opacity=0.94)
    r_d_dark = _sga_img_tag("D", (42, 34, 52), scale=3, opacity=0.94)

    r_w_lit = _sga_img_tag("W", (126, 248, 255), scale=3, opacity=1.0)
    r_a_lit = _sga_img_tag("A", (126, 248, 255), scale=3, opacity=1.0)
    r_r_lit = _sga_img_tag("R", (126, 248, 255), scale=3, opacity=1.0)
    r_d_lit = _sga_img_tag("D", (126, 248, 255), scale=3, opacity=1.0)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Relic Vaults — TUNIC Map &amp; Puzzle Spread</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1920px; height: 1240px; overflow: hidden;
    background: #12101A;
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    color: #241E2C;
    -webkit-font-smoothing: antialiased;
  }}
  .desk {{
    width: 1920px; height: 1240px; background: #12101A;
    display: flex; align-items: center; justify-content: center;
    padding: 34px 42px;
  }}
  /* TUNIC p.39 Royal Indigo + Torn Parchment Dungeon Map Spread */
  .booklet {{
    position: relative; width: 1836px; height: 1172px;
    display: grid; grid-template-columns: 1fr 1fr;
    background: #2C2E62; border-radius: 3px; border: 2px solid #0B0A14;
    overflow: hidden;
  }}
  .page {{
    position: relative; height: 100%;
    padding: 32px 40px 38px 40px;
    display: flex; flex-direction: column; overflow: hidden;
  }}
  .page-left {{
    padding-right: 46px; gap: 16px;
    background: linear-gradient(160deg, #353874 0%, #262958 55%, #1B1D42 100%);
  }}
  .page-right {{
    padding: 28px 34px 32px 44px;
    background: linear-gradient(160deg, #2D3064 0%, #21234E 65%, #181A3B 100%);
  }}

  .gutter-shadow {{
    position: absolute; top: 0; bottom: 0; left: 50%; width: 52px;
    transform: translateX(-50%);
    background: linear-gradient(to right, transparent, rgba(8,8,18,0.20) 30%, rgba(4,4,12,0.56) 50%, rgba(8,8,18,0.20) 70%, transparent);
    pointer-events: none; z-index: 40;
  }}
  .staple {{
    position: absolute; left: 50%; transform: translateX(-50%);
    width: 6px; height: 44px; border-radius: 3px;
    background: linear-gradient(to right, #7A7686, #EAE6F2 45%, #9692A4 85%, #423E4E);
    border: 1px solid #201E28; z-index: 45;
  }}
  .staple.top {{ top: 270px; }}
  .staple.bot {{ bottom: 270px; }}

  .corner-num {{
    position: absolute; bottom: 0; width: 92px; height: 92px; z-index: 35; pointer-events: none;
  }}
  .page-left .corner-num {{ left: 0; }}
  .page-right .corner-num {{ right: 0; }}

  .px-item {{ image-rendering: pixelated; display: block; }}
  .blk {{ display: block; object-fit: contain; }}

  /* Left-page TUNIC p.39 parchment callout cards */
  .m-card {{
    position: relative; z-index: 10;
    background: #EFE7D4;
    border: 3px solid #161426;
    border-radius: 10px;
    overflow: hidden;
    display: flex; flex-direction: column;
  }}
  .m-head {{
    background: #1D1F42;
    border-bottom: 3px solid #161426;
    padding: 8px 16px;
    display: flex; align-items: center; justify-content: space-between;
  }}
  .m-body {{
    padding: 12px 18px;
    display: flex; align-items: center; justify-content: space-around;
    gap: 10px;
  }}
  .grid-badge {{
    display: inline-flex; align-items: center; justify-content: center;
    background: #1D1F42; color: #F4DA84;
    border: 2px solid #121020; border-radius: 6px;
    font-size: 16px; font-weight: 900; padding: 3px 9px;
  }}

  /* Right-page TUNIC p.39 Antique Parchment Map Sheet */
  .parchment-sheet {{
    position: relative; z-index: 10;
    flex: 1;
    background: #EFE7D3;
    border: 3.5px solid #161426;
    border-radius: 6px;
    padding: 18px 20px 22px 20px;
    display: flex; flex-direction: column; gap: 16px;
    box-shadow: inset 0 0 0 6px #EFE7D3, inset 0 0 0 9px #B8A378;
  }}
  .sec-banner {{
    background: #2C2E62;
    border: 2.5px solid #161426;
    border-radius: 6px;
    padding: 7px 16px;
    display: flex; align-items: center; justify-content: space-between;
  }}
  .rune-cell {{
    width: 48px; height: 48px;
    background: #2C303A;
    border: 2.5px solid #14161E;
    border-radius: 4px;
    display: flex; align-items: center; justify-content: center;
  }}
  .rune-cell.lit {{
    background: #1A2C38;
    border-color: #5CE8FF;
  }}
  .map-rune-cell {{
    width: 34px; height: 34px;
    background: #E2D5B5;
    border: 2px solid #6E5C3E;
    border-radius: 3px;
    display: flex; align-items: center; justify-content: center;
  }}
  .paper-grain {{
    position: absolute; inset: 0; pointer-events: none; z-index: 50;
    opacity: 0.08; mix-blend-mode: multiply;
  }}
</style>
</head>
<body>
<div class="desk">
  <div class="booklet">
    <div class="gutter-shadow"></div>
    <div class="staple top"></div>
    <div class="staple bot"></div>

    <!-- ==================== LEFT PAGE (24 — SHREDS -> RELIC MAP -> DIG DOWN) ==================== -->
    <section class="page page-left">
      <div style="position:relative; z-index:12; display:flex; flex-direction:column; gap:6px;">
        <div style="font-family:'Bitstream Charter',Georgia,serif; font-size:52px; font-weight:900; letter-spacing:3px; color:#F6E4B4; -webkit-text-stroke:2.5px #141224; paint-order:stroke fill; line-height:1;">
          RELIC VAULTS
        </div>
        <div style="display:flex; align-items:center; gap:10px;">
          <img class="px-item" src="{map_whole}" width="26" height="26" />
          {sga_sub}
        </div>
      </div>

      <!-- STEP 1: FIND SHREDS (Chests & Cartographers) -->
      <div class="m-card">
        <div class="m-head">
          {sga_find}
          <span style="color:#F4DA84; font-weight:900; font-size:15px;">4 / 9</span>
        </div>
        <div class="m-body">
          <div style="display:flex; align-items:center; gap:12px;">
            <img class="blk" src="{chest_3d}" style="width:54px; height:54px;" alt="Chest" />
            <span style="font-size:22px; font-weight:900; color:#585072;">/</span>
            <img class="px-item" src="{emerald}" style="width:46px; height:46px;" alt="Cartographer" />
          </div>
          <svg width="56" height="28" viewBox="0 0 56 28"><path d="M4,14 L38,14 M30,5 L44,14 L30,23" fill="none" stroke="#2C2E62" stroke-width="5" stroke-linecap="round"/></svg>
          <div style="display:flex; align-items:center; gap:14px;">
            <div style="display:flex; flex-direction:column; align-items:center; gap:4px;">
              <img class="px-item" src="{shred4}" style="width:50px; height:50px;" alt="4-piece shred" />
              <span class="grid-badge">1/4</span>
            </div>
            <div style="display:flex; flex-direction:column; align-items:center; gap:4px;">
              <img class="px-item" src="{shred9}" style="width:50px; height:50px;" alt="9-piece shred" />
              <span class="grid-badge">1/9</span>
            </div>
          </div>
        </div>
      </div>

      <!-- STEP 2: COMBINE MATCHING SHREDS INTO WHOLE RELIC MAP (4-piece Small vs 9-piece Grand) -->
      <div class="m-card">
        <div class="m-head">
          {sga_craft}
          <span style="color:#A6C4FF; font-weight:900; font-size:15px;">2×2 · 3×3</span>
        </div>
        <div class="m-body" style="flex-direction:column; gap:10px; padding:12px 20px;">
          <!-- 4-piece Small Vault Map -->
          <div style="display:flex; align-items:center; justify-content:space-between; width:100%;">
            <div style="display:flex; align-items:center; gap:6px;">
              <img class="px-item" src="{shred4}" style="width:42px; height:42px;" />
              <span style="font-size:20px; font-weight:900; color:#2C2E62;">&times;4</span>
            </div>
            <svg width="48" height="24" viewBox="0 0 48 24"><path d="M4,12 L34,12 M27,5 L38,12 L27,19" fill="none" stroke="#2C2E62" stroke-width="4.5" stroke-linecap="round"/></svg>
            <img class="px-item" src="{map_whole}" style="width:48px; height:48px;" />
            <span class="grid-badge">2&times;2</span>
            <img class="blk" src="{vault_3d}" style="width:44px; height:44px;" alt="1 Vault" />
          </div>
          <div style="width:100%; height:2px; background:#D4C5A6;"></div>
          <!-- 9-piece Grand Vault Map -->
          <div style="display:flex; align-items:center; justify-content:space-between; width:100%;">
            <div style="display:flex; align-items:center; gap:6px;">
              <img class="px-item" src="{shred9}" style="width:42px; height:42px;" />
              <span style="font-size:20px; font-weight:900; color:#7A421E;">&times;9</span>
            </div>
            <svg width="48" height="24" viewBox="0 0 48 24"><path d="M4,12 L34,12 M27,5 L38,12 L27,19" fill="none" stroke="#7A421E" stroke-width="4.5" stroke-linecap="round"/></svg>
            <img class="px-item" src="{map_whole}" style="width:48px; height:48px;" />
            <span class="grid-badge" style="background:#7A421E;">3&times;3</span>
            <div style="display:flex; gap:2px;">
              <img class="blk" src="{vault_3d}" style="width:42px; height:42px;" alt="Vault 1" />
              <img class="blk" src="{vault_3d}" style="width:42px; height:42px;" alt="Vault 2" />
            </div>
          </div>
        </div>
      </div>

      <!-- STEP 3: HELD RELIC MAP + SUBTERRANEAN CROSS-SECTION (Dig Down -12 Blocks!) -->
      <div class="m-card" style="flex:1; margin-bottom:20px;">
        <div class="m-head">
          {sga_dig}
          <span style="color:#FF927A; font-weight:900; font-size:15px;">Y &minus;12</span>
        </div>
        <div class="m-body" style="flex:1; justify-content:space-between; padding:16px 20px; gap:18px;">
          <!-- Left: Rich TUNIC p.40-style Illustrated Held Relic Map (2x2 runes + contours + compass rose + Red X!) -->
          <div style="position:relative; width:356px; height:356px; flex-shrink:0; background:#E6D6B0; border:3.5px solid #3C2F20; border-radius:8px; padding:12px; box-shadow:inset 0 0 0 4px #D4C194;">
            <svg style="position:absolute; inset:0; width:100%; height:100%; pointer-events:none;" viewBox="0 0 356 356">
              <!-- Inked map border ticks -->
              <rect x="10" y="10" width="336" height="336" fill="none" stroke="#8C764C" stroke-width="1.5" stroke-dasharray="10 6"/>
              <!-- Layered terrain contours & river -->
              <path d="M 16,220 Q 112,175 198,236 T 340,198" fill="none" stroke="#9C8458" stroke-width="2.6" stroke-dasharray="7 5"/>
              <path d="M 20,268 Q 124,232 216,278 T 338,252" fill="none" stroke="#9C8458" stroke-width="2.2" opacity="0.75"/>
              <path d="M 18,312 Q 140,288 240,322 T 338,302" fill="none" stroke="#9C8458" stroke-width="1.8" opacity="0.55"/>
              <path d="M 166,24 Q 232,76 212,148 T 318,166" fill="none" stroke="#6E94A8" stroke-width="10" opacity="0.58" stroke-linecap="round"/>
              <path d="M 166,24 Q 232,76 212,148 T 318,166" fill="none" stroke="#9DC4D8" stroke-width="3.5" opacity="0.7" stroke-linecap="round"/>
              <!-- Hand-drawn pine / hill silhouettes -->
              <g stroke="#7A6542" stroke-width="2.2" fill="#B8A878" opacity="0.75">
                <polygon points="56,192 68,168 80,192"/>
                <polygon points="80,198 92,174 104,198"/>
                <polygon points="274,78 288,52 302,78"/>
                <polygon points="298,86 310,64 322,86"/>
              </g>
              <!-- Subtle compass rose in bottom-left corner -->
              <g transform="translate(56, 298)" stroke="#4A3A24" stroke-width="1.8" fill="none">
                <circle cx="0" cy="0" r="22" opacity="0.65"/>
                <polygon points="0,-20 5,-4 0,-8 -5,-4" fill="#A8382C"/>
                <polygon points="0,20 5,4 0,8 -5,4" fill="#4A3A24"/>
                <polygon points="-20,0 -4,-5 -8,0 -4,5" fill="#4A3A24"/>
                <polygon points="20,0 4,-5 8,0 4,5" fill="#4A3A24"/>
              </g>
              <!-- Dotted trail leading to Red X -->
              <path d="M 104,132 Q 162,158 206,204" fill="none" stroke="#8A3428" stroke-width="3" stroke-dasharray="6 6" opacity="0.8"/>
              <!-- Bold Red X marking the buried vault door! -->
              <line x1="210" y1="202" x2="268" y2="260" stroke="#241616" stroke-width="13" stroke-linecap="round"/>
              <line x1="268" y1="202" x2="210" y2="260" stroke="#241616" stroke-width="13" stroke-linecap="round"/>
              <line x1="210" y1="202" x2="268" y2="260" stroke="#D8382C" stroke-width="7.5" stroke-linecap="round"/>
              <line x1="268" y1="202" x2="210" y2="260" stroke="#D8382C" stroke-width="7.5" stroke-linecap="round"/>
            </svg>
            <!-- Top-left corner: the map's 2x2 SGA rune code! -->
            <div style="position:relative; z-index:4; display:grid; grid-template-columns:36px 36px; gap:4px; width:84px; background:#C9B486; border:2.5px solid #4A3A24; border-radius:4px; padding:4px;">
              <div class="map-rune-cell">{r_w_dark}</div>
              <div class="map-rune-cell">{r_a_dark}</div>
              <div class="map-rune-cell">{r_r_dark}</div>
              <div class="map-rune-cell">{r_d_dark}</div>
            </div>
          </div>

          <!-- Right: Subterranean Cross-Section Diagram (Surface Red X -> Stone -> Deepslate -> Buried Vault at Y -12!) -->
          <div style="position:relative; flex:1; height:356px; background:#23283A; border:3.5px solid #161426; border-radius:8px; overflow:hidden;">
            <svg style="position:absolute; inset:0; width:100%; height:100%;" viewBox="0 0 380 356">
              <!-- Sky & Grass surface -->
              <rect x="0" y="0" width="380" height="62" fill="#B8D2DC"/>
              <rect x="0" y="54" width="380" height="18" fill="#5E9C4A" stroke="#161426" stroke-width="2.5"/>
              <!-- Dirt layer -->
              <rect x="0" y="72" width="380" height="36" fill="#8B6342" stroke="#161426" stroke-width="2"/>
              <!-- Stone layer -->
              <rect x="0" y="108" width="380" height="96" fill="#787C86" stroke="#161426" stroke-width="2"/>
              <!-- Deepslate layer -->
              <rect x="0" y="204" width="380" height="152" fill="#3B4052" stroke="#161426" stroke-width="2"/>
              <!-- Subtle brick lines in stone & deepslate -->
              <g stroke="#242836" stroke-width="1.5" opacity="0.45">
                <line x1="0" y1="140" x2="380" y2="140"/><line x1="0" y1="172" x2="380" y2="172"/>
                <line x1="0" y1="238" x2="380" y2="238"/><line x1="0" y1="274" x2="380" y2="274"/><line x1="0" y1="312" x2="380" y2="312"/>
              </g>
              <!-- Dug vertical shaft straight down from the Red X! -->
              <rect x="166" y="54" width="48" height="180" fill="#1D2030" stroke="#161426" stroke-width="2.5"/>
              <!-- Surface Red X marker -->
              <line x1="174" y1="20" x2="206" y2="48" stroke="#D8382C" stroke-width="6.5" stroke-linecap="round"/>
              <line x1="206" y1="20" x2="174" y2="48" stroke="#D8382C" stroke-width="6.5" stroke-linecap="round"/>
              <!-- Dashed downward digging arrow inside the shaft -->
              <line x1="190" y1="120" x2="190" y2="210" stroke="#F4DA84" stroke-width="5" stroke-dasharray="9 6" stroke-linecap="round"/>
              <polygon points="178,202 190,224 202,202" fill="#F4DA84"/>
              <!-- Buried glowing Relic Vault chamber at Y -12! -->
              <rect x="66" y="230" width="248" height="106" rx="6" fill="#23283C" stroke="#5CE8FF" stroke-width="3.5"/>
              <!-- White quartz floor inside buried chamber -->
              <rect x="70" y="316" width="240" height="16" fill="#EAE4D6"/>
              <!-- Glowing cyan rune panel on back wall -->
              <rect x="172" y="246" width="36" height="36" rx="4" fill="#162834" stroke="#5CE8FF" stroke-width="2.5"/>
              <rect x="178" y="252" width="10" height="10" fill="#62F2FF"/><rect x="192" y="252" width="10" height="10" fill="#62F2FF"/>
              <rect x="178" y="266" width="10" height="10" fill="#62F2FF"/><rect x="192" y="266" width="10" height="10" fill="#62F2FF"/>
              <!-- Depth bracket Y -12 -->
              <line x1="26" y1="62" x2="26" y2="230" stroke="#F4DA84" stroke-width="2.5" stroke-dasharray="5 5"/>
              <line x1="18" y1="62" x2="34" y2="62" stroke="#F4DA84" stroke-width="2.5"/>
              <line x1="18" y1="230" x2="34" y2="230" stroke="#F4DA84" stroke-width="2.5"/>
            </svg>
            <!-- Pickaxe in the shaft -->
            <img class="px-item" src="{pickaxe}" style="position:absolute; left:50%; top:66px; transform:translateX(-50%); width:50px; height:50px; z-index:8;" alt="Dig" />
            <!-- Depth pill -->
            <span class="grid-badge" style="position:absolute; left:36px; top:130px; font-size:17px; padding:4px 10px; z-index:8;">&minus;12</span>
            <!-- Mini 3D Vault seated inside the buried chamber! -->
            <img class="blk" src="{vault_3d}" style="position:absolute; left:84px; bottom:28px; width:64px; height:64px; z-index:8;" alt="Vault" />
            <img class="blk" src="{chest_3d}" style="position:absolute; right:86px; bottom:28px; width:56px; height:56px; z-index:8;" alt="Chest" />
          </div>
        </div>
      </div>

      <!-- Corner Page Triangle 24 -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="0,92 0,0 92,92" fill="#9E96B4" stroke="#141224" stroke-width="3"/>
        <text x="16" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#FFFFFF" stroke="#141224" stroke-width="4" paint-order="stroke">24</text>
      </svg>
    </section>

    <!-- ==================== RIGHT PAGE (25 — TUNIC p.39 PARCHMENT VAULT MAP & RUNE PANEL) ==================== -->
    <section class="page page-right">
      <div class="parchment-sheet">

        <!-- TOP SECTION: RUNE PANEL PUZZLE (Copy Map Runes with Chisel -> Opens Vault without Key!) -->
        <div class="sec-banner">
          {sga_panel}
          <img class="px-item" src="{chisel}" style="width:26px; height:26px;" alt="Chisel" />
        </div>

        <div style="position:relative; display:flex; align-items:center; justify-content:space-between; padding:12px 18px; background:#E6DAC0; border:2.5px solid #96825C; border-radius:8px;">
          <!-- 1. Map Rune Code -->
          <div style="display:grid; grid-template-columns:36px 36px; gap:5px; background:#C9B486; border:2.5px solid #4A3A24; border-radius:6px; padding:6px;">
            <div class="map-rune-cell">{r_w_dark}</div>
            <div class="map-rune-cell">{r_a_dark}</div>
            <div class="map-rune-cell">{r_r_dark}</div>
            <div class="map-rune-cell">{r_d_dark}</div>
          </div>

          <!-- Right-click + Chisel action -->
          <div style="display:flex; flex-direction:column; align-items:center; gap:6px;">
            <div style="display:flex; align-items:center; gap:6px; background:#FAF5E8; border:2.5px solid #241E2C; border-radius:8px; padding:5px 9px;">
              <svg width="20" height="26" viewBox="0 0 24 30">
                <rect x="2" y="2" width="20" height="26" rx="9" fill="#FFFFFF" stroke="#241E2C" stroke-width="2.2"/>
                <path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="#4AD8F0" stroke="#241E2C" stroke-width="2"/>
                <line x1="2" y1="13" x2="22" y2="13" stroke="#241E2C" stroke-width="2"/>
              </svg>
              <img class="px-item" src="{chisel}" style="width:36px; height:36px;" alt="Chisel" />
            </div>
            <svg width="64" height="22" viewBox="0 0 64 22"><path d="M4,11 L48,11 M40,4 L52,11 L40,18" fill="none" stroke="#2C2E62" stroke-width="4.5" stroke-linecap="round"/></svg>
          </div>

          <!-- 2. Glowing Carved Deepslate Wall Panel -->
          <div style="display:grid; grid-template-columns:48px 48px; gap:5px; background:#1A1D24; border:3px solid #5CE8FF; border-radius:6px; padding:7px;">
            <div class="rune-cell lit">{r_w_lit}</div>
            <div class="rune-cell lit">{r_a_lit}</div>
            <div class="rune-cell lit">{r_r_lit}</div>
            <div class="rune-cell lit">{r_d_lit}</div>
          </div>

          <!-- Glowing enchanting glyphs drifting from Panel to Vault! -->
          <svg width="86" height="44" viewBox="0 0 86 44">
            <path d="M4,22 L66,22" stroke="#1E8BA8" stroke-width="4.5" stroke-dasharray="7 5" stroke-linecap="round"/>
            <polygon points="60,12 78,22 60,32" fill="#1E8BA8"/>
            <circle cx="24" cy="10" r="3.5" fill="#4AE8FF" stroke="#1A2C38" stroke-width="1.5"/>
            <circle cx="46" cy="34" r="3.5" fill="#4AE8FF" stroke="#1A2C38" stroke-width="1.5"/>
          </svg>

          <!-- 3. Real 3D Isometric Trial Chamber Vault + Large Bold No-Trial-Key Badge! -->
          <div style="position:relative; display:flex; flex-direction:column; align-items:center; gap:6px;">
            <img class="blk" src="{vault_3d}" style="width:106px; height:106px;" alt="Vault" />
            <div style="position:relative; display:flex; align-items:center; gap:8px; background:#FAF5E8; border:3px solid #C4322C; border-radius:8px; padding:4px 12px;">
              <div style="position:relative; width:36px; height:36px;">
                <img class="px-item" src="{trial_key}" style="width:36px; height:36px;" alt="No Trial Key" />
                <svg style="position:absolute; inset:-4px; width:44px; height:44px;" viewBox="0 0 44 44">
                  <circle cx="22" cy="22" r="18" fill="none" stroke="#D83228" stroke-width="4"/>
                  <line x1="9" y1="35" x2="35" y2="9" stroke="#D83228" stroke-width="4.5" stroke-linecap="round"/>
                </svg>
              </div>
              <span style="color:#C4322C; font-weight:900; font-size:24px; line-height:1;">&#10005;</span>
            </div>
          </div>
        </div>

        <!-- BOTTOM SECTION: STRAIGHT-ON CEL-SHADED VAULT VIEW (TUNIC p.40 / p.44 framed shot!) -->
        <div class="sec-banner" style="background:#6E2832;">
          {sga_chamber}
          <img class="px-item" src="{totem_end}" style="width:26px; height:26px;" alt="Relic" />
        </div>

        <div style="position:relative; flex:1; background:#E6DAC0; border:2.5px solid #96825C; border-radius:8px; padding:14px 16px 14px 16px; display:flex; flex-direction:column; justify-content:space-between; gap:12px;">
          <!-- Framed Cel-Shaded Straight-On In-Game Relic Vault Shot (shadow-lifted slate-indigo!) -->
          <div style="position:relative; width:100%; flex:1; min-height:500px; border:4px solid #161426; border-radius:16px; overflow:hidden; background:#242A3E;">
            <img src="{vault_shot_uri}" style="width:100%; height:100%; object-fit:cover; display:block;" alt="Relic Vault Interior" />
            <!-- Glowing 2x2 Carved Deepslate Rune Panel seated directly on the back wall behind the pedestal! -->
            <div style="position:absolute; top:27.5%; left:50%; transform:translateX(-50%); display:grid; grid-template-columns:28px 28px; gap:3px; background:#232838; border:3px solid #141824; box-shadow:0 0 0 2px #5CE8FF; border-radius:2px; padding:4px;">
              <div style="width:28px;height:28px;display:flex;align-items:center;justify-content:center;background:#1A2C38;border:1.5px solid #4AE8FF;">{r_w_lit}</div>
              <div style="width:28px;height:28px;display:flex;align-items:center;justify-content:center;background:#1A2C38;border:1.5px solid #4AE8FF;">{r_a_lit}</div>
              <div style="width:28px;height:28px;display:flex;align-items:center;justify-content:center;background:#1A2C38;border:1.5px solid #4AE8FF;">{r_r_lit}</div>
              <div style="width:28px;height:28px;display:flex;align-items:center;justify-content:center;background:#1A2C38;border:1.5px solid #4AE8FF;">{r_d_lit}</div>
            </div>
          </div>

          <!-- Grounded Pedestal Prize + Framed 2x2/3x3 Pill + Vault Loot -->
          <div style="display:flex; align-items:center; justify-content:space-between; gap:12px;">
            <div style="display:flex; align-items:center; gap:10px; background:#FAF5E8; border:2.5px solid #241E2C; border-radius:10px; padding:9px 16px;">
              <img class="px-item" src="{totem_end}" style="width:46px; height:46px;" alt="Totem Statue" />
              <span style="font-size:22px; font-weight:900; color:#6E2832;">/</span>
              <img class="px-item" src="{nsword}" style="width:46px; height:46px;" alt="Enchanted Weapon" />
              <img class="px-item" src="{gem_gold}" style="width:32px; height:32px; margin-left:-6px;" alt="Gem" />
            </div>

            <!-- Framed TUNIC p.39 blue ballpoint-pen "previous owner" 2x2 / 3x3 note -->
            <div style="background:#FAF5E8; border:2.5px solid #3854A8; border-radius:10px; padding:6px 14px; display:flex; align-items:center;">
              <svg width="114" height="38" viewBox="0 0 114 38">
                <g transform="translate(4, 5) rotate(-3)" stroke="#2F4EA6" fill="none" stroke-width="2.5">
                  <rect x="0" y="0" width="26" height="26" rx="2"/>
                  <line x1="13" y1="0" x2="13" y2="26"/><line x1="0" y1="13" x2="26" y2="13"/>
                  <text x="36" y="20" font-family="Liberation Sans, sans-serif" font-size="20" font-weight="900" fill="#2F4EA6" stroke="none">/ 3&times;3</text>
                </g>
              </svg>
            </div>

            <div style="display:flex; align-items:center; gap:10px; background:#232030; border:2.5px solid #D8A838; border-radius:10px; padding:9px 16px;">
              <img class="px-item" src="{diamond}" style="width:42px; height:42px;" alt="Diamond" />
              <img class="px-item" src="{ebook}" style="width:42px; height:42px;" alt="Enchanted Book" />
              <img class="px-item" src="{gem_gold}" style="width:42px; height:42px;" alt="Infused Gem" />
            </div>
          </div>
        </div>
      </div>

      <!-- Corner Page Triangle 25 -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="92,92 92,0 0,92" fill="#9E96B4" stroke="#141224" stroke-width="3"/>
        <text x="44" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#FFFFFF" stroke="#141224" stroke-width="4" paint-order="stroke">25</text>
      </svg>
    </section>

    <svg class="paper-grain" width="1836" height="1172" viewBox="0 0 1836 1172" xmlns="http://www.w3.org/2000/svg">
      <filter id="pgrain"><feTurbulence type="fractalNoise" baseFrequency="0.72" numOctaves="3" stitchTiles="stitch"/><feColorMatrix type="saturate" values="0"/></filter>
      <rect width="1836" height="1172" filter="url(#pgrain)"/>
    </svg>
  </div>
</div>
</body>
</html>
"""


def render_relic_vaults_poster() -> Path:
    html = build_relic_vaults_html()
    out_dir = REPO / "build/posters"
    out_dir.mkdir(parents=True, exist_ok=True)
    html_path = out_dir / "relic_vaults_poster.html"
    png_path = out_dir / "relic_vaults_poster.png"
    html_path.write_text(html, encoding="utf-8")

    cmd = [
        "/usr/bin/google-chrome",
        "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--hide-scrollbars",
        "--force-device-scale-factor=2", "--window-size=1920,1240",
        f"--screenshot={png_path}", f"file://{html_path}",
    ]
    subprocess.run(cmd, check=True, capture_output=True)
    with Image.open(png_path) as im:
        print(f"Rendered Relic Vaults spread: {png_path} ({im.size[0]}x{im.size[1]})")
    return png_path


if __name__ == "__main__":
    render_relic_vaults_poster()
