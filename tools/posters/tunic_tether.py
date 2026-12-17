#!/usr/bin/env python3
"""Generate an authentic TUNIC p.38 (The Quarry) style cool slate-blue/ice-cyan
isometric schematic 2-page spread for the Tether Golem (p.18–19).
"""
from __future__ import annotations

import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))

from tunic_stoker import _b64_png, _sga_img_tag, _vanilla_item_uri  # noqa: E402
from browser import chrome  # noqa: E402


def build_tether_html(renders: dict[str, Path], blocks: dict[str, Path]) -> str:
    hero_uri = _b64_png(renders["tether_hero"])
    follow_uri = _b64_png(renders["tether_following"])
    park_uri = _b64_png(renders["tether_parked"])

    B = {k: _b64_png(v) for k, v in blocks.items()}
    lead_uri = _vanilla_item_uri("lead")
    boat_uri = _vanilla_item_uri("oak_boat")
    water_uri = _vanilla_item_uri("water_bucket")
    lava_uri = _vanilla_item_uri("lava_bucket")
    feather_uri = _vanilla_item_uri("feather")
    compass_uri = _vanilla_item_uri("compass_16")

    # SGA runes (real Minecraft ascii_sga.png)
    sga_sub = _sga_img_tag("CAVE LIFELINE", (174, 232, 255), scale=3, opacity=0.95)
    sga_build = _sga_img_tag("BUILD", (232, 244, 255), scale=2, opacity=0.95)
    sga_keep = _sga_img_tag("KEPT", (130, 236, 200), scale=2, opacity=0.95)
    sga_lifeline = _sga_img_tag("RETURN LINE", (232, 244, 255), scale=2, opacity=0.95)
    sga_link = _sga_img_tag("LINK STATIONS", (232, 244, 255), scale=2, opacity=0.95)
    sga_cable = _sga_img_tag("CABLE CAR", (232, 244, 255), scale=2, opacity=0.95)
    sga_blocked = _sga_img_tag("COVERED", (255, 186, 150), scale=2, opacity=0.95)
    sga_home = _sga_img_tag("HOME PULSE", (174, 238, 255), scale=2, opacity=0.92)
    sga_prune = _sga_img_tag("AUTO PRUNE", (196, 212, 236), scale=2, opacity=0.88)
    sga_cavesea = _sga_img_tag("CAVE AND SEA", (174, 238, 255), scale=2, opacity=0.95)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Tether Golem — TUNIC Quarry Spread</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1920px; height: 1240px; overflow: hidden;
    background: #121622;
    font-family: 'Liberation Serif', 'DejaVu Serif', Georgia, serif;
    color: #E8F2FF;
    -webkit-font-smoothing: antialiased;
  }}
  .desk {{
    width: 1920px; height: 1240px; background: #121622;
    display: flex; align-items: center; justify-content: center;
    padding: 34px 42px;
  }}

  /* TUNIC p.38 (The Quarry) cool slate-indigo & misty ice-cyan spread */
  .booklet {{
    position: relative; width: 1836px; height: 1172px;
    display: grid; grid-template-columns: 1fr 1fr;
    background: #3B4B72;
    border-radius: 3px; border: 2px solid #0B0E17;
    overflow: hidden;
  }}
  .page {{
    position: relative; height: 100%;
    padding: 34px 42px 38px 42px;
    display: flex; flex-direction: column; overflow: hidden;
  }}
  .page-left {{
    padding-right: 48px;
    background:
      radial-gradient(ellipse at 18% 20%, rgba(168, 214, 245, 0.34) 0%, transparent 48%),
      radial-gradient(ellipse at 74% 66%, rgba(124, 218, 255, 0.16) 0%, transparent 44%),
      linear-gradient(155deg, #566992 0%, #3E4F76 46%, #293656 100%);
  }}
  .page-right {{
    padding-left: 48px;
    background:
      radial-gradient(ellipse at 86% 18%, rgba(178, 218, 248, 0.28) 0%, transparent 46%),
      radial-gradient(ellipse at 82% 84%, rgba(154, 194, 232, 0.24) 0%, transparent 44%),
      linear-gradient(160deg, #4B5D86 0%, #37476C 48%, #25314F 100%);
  }}

  /* Subtle TUNIC geometric blueprint grid lines */
  .page::before {{
    content: ""; position: absolute; inset: 0; pointer-events: none; z-index: 1;
    background-image:
      linear-gradient(rgba(216, 236, 255, 0.045) 1px, transparent 1px),
      linear-gradient(90deg, rgba(216, 236, 255, 0.045) 1px, transparent 1px);
    background-size: 44px 44px;
  }}

  .gutter-shadow {{
    position: absolute; top: 0; bottom: 0; left: 50%; width: 52px;
    transform: translateX(-50%);
    background: linear-gradient(to right, transparent, rgba(10,14,26,0.16) 30%, rgba(8,10,20,0.48) 50%, rgba(10,14,26,0.16) 70%, transparent);
    pointer-events: none; z-index: 40;
  }}
  .staple {{
    position: absolute; left: 50%; transform: translateX(-50%);
    width: 6px; height: 44px; border-radius: 3px;
    background: linear-gradient(to right, #6E768A, #E4ECF8 45%, #8B94AA 85%, #3C4252);
    border: 1px solid #1E2434; z-index: 45;
  }}
  .staple.top {{ top: 270px; }}
  .staple.bot {{ bottom: 270px; }}

  .corner-num {{
    position: absolute; bottom: 0; width: 92px; height: 92px; z-index: 35; pointer-events: none;
  }}
  .page-left .corner-num {{ left: 0; }}
  .page-right .corner-num {{ right: 0; }}

  /* TUNIC p.38 crisp white-outlined serif title */
  .title-block {{
    position: relative; z-index: 10;
    display: flex; flex-direction: column; gap: 6px;
  }}
  .quarry-title {{
    font-family: 'Liberation Serif', 'DejaVu Serif', Georgia, serif;
    font-size: 54px; font-weight: 900; letter-spacing: 3px;
    color: #F2F7FF;
    -webkit-text-stroke: 2.5px #182034;
    paint-order: stroke fill;
    line-height: 1;
  }}
  .sub-sga {{
    display: flex; align-items: center; gap: 10px;
  }}
  .px-icon {{
    image-rendering: pixelated;
  }}

  /* TUNIC p.38 signature slate-blue card with dark navy header bar */
  .q-card {{
    position: relative; z-index: 10;
    background: #849BB6;
    border: 3px solid #182034;
    border-radius: 10px;
    overflow: hidden;
  }}
  .q-card-head {{
    background: #1B2336;
    padding: 7px 14px;
    display: flex; align-items: center; justify-content: space-between;
    border-bottom: 2.5px solid #182034;
  }}
  .q-card-head .head-tag {{
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    font-size: 15px; font-weight: 800; letter-spacing: 1.5px;
    color: #9EEAFF;
  }}
  .q-card-body {{
    padding: 12px 14px;
    color: #161D2E;
  }}

  /* Hero stage on left page */
  .hero-stage {{
    position: relative; z-index: 10;
    flex: 1;
    display: flex; flex-direction: column; align-items: center; justify-content: center;
    margin: 6px 0 8px 0;
  }}
  .hero-golem {{
    width: 344px; height: 344px; object-fit: contain;
    position: relative; z-index: 12;
    margin-bottom: 24px;
  }}
  .hero-beam-svg {{
    position: absolute; inset: 0; width: 100%; height: 100%;
    pointer-events: none; z-index: 8;
  }}
  .hero-lode {{
    width: 142px; height: 142px; object-fit: contain;
    position: relative; z-index: 11;
    margin-top: 46px;
  }}

  /* Build + Stats bottom row on left page */
  .left-bottom {{
    position: relative; z-index: 12;
    display: flex; flex-direction: column; gap: 12px;
  }}
  .build-row {{
    display: flex; align-items: center; justify-content: space-between;
    gap: 10px;
  }}
  .block-stack {{
    display: flex; flex-direction: column; align-items: center;
    position: relative;
  }}
  .block-stack img {{
    width: 66px; height: 66px; object-fit: contain;
  }}
  .block-stack .top-blk {{
    margin-bottom: -18px; position: relative; z-index: 2;
  }}
  .or-slash {{
    font-family: 'Liberation Sans', sans-serif;
    font-size: 20px; font-weight: 900; color: #1B2336;
    margin: 0 -4px;
  }}
  .arrow-bold {{
    font-family: 'Liberation Sans', sans-serif;
    font-size: 30px; font-weight: 900; color: #1B2336;
  }}
  .result-pair {{
    display: flex; align-items: center; gap: 8px;
  }}
  .result-golem {{
    width: 78px; height: 78px; object-fit: contain;
  }}
  .kept-wrap {{
    display: flex; flex-direction: column; align-items: center; gap: 2px;
    background: #22304C; border: 2px solid #182034; border-radius: 8px;
    padding: 4px 8px;
  }}
  .kept-wrap img.blk {{
    width: 50px; height: 50px; object-fit: contain;
  }}
  .check-badge {{
    display: inline-flex; align-items: center; justify-content: center;
    background: #266A54; color: #D8FFF0; border: 2px solid #142228;
    border-radius: 5px; font-family: 'Liberation Sans', sans-serif;
    font-size: 13px; font-weight: 900; padding: 1px 6px; gap: 4px;
  }}
  .cross-badge {{
    display: inline-flex; align-items: center; justify-content: center;
    background: #8B2B2B; color: #FFE2DC; border: 2px solid #2A1216;
    border-radius: 5px; font-family: 'Liberation Sans', sans-serif;
    font-size: 13px; font-weight: 900; padding: 1px 6px;
  }}

  /* Mob-specific stat pills strip */
  .pills-strip {{
    display: flex; flex-wrap: nowrap; align-items: center; justify-content: space-between;
    gap: 8px;
  }}
  .stat-pill {{
    flex: 1;
    display: flex; align-items: center; justify-content: center; gap: 6px;
    background: #1B2336; border: 2.5px solid #91B4D8; border-radius: 999px;
    padding: 7px 10px;
    font-family: 'Liberation Sans', sans-serif;
    font-size: 17px; font-weight: 900; color: #EEF6FF;
    white-space: nowrap;
  }}
  .stat-pill.warn {{
    border-color: #E26B4F; background: #2D1D28; color: #FFD8CC;
  }}
  .stat-pill img {{
    width: 24px; height: 24px; object-fit: contain; image-rendering: pixelated;
  }}
  .heart-svg {{ width: 22px; height: 22px; }}

  /* Right page: Quarry-style isometric schematics + leader lines */
  .right-wrap {{
    position: relative; z-index: 10;
    flex: 1; display: flex; flex-direction: column; gap: 18px;
  }}

  .panel-box {{
    position: relative;
    background: rgba(24, 33, 54, 0.52);
    border: 3px solid #182034;
    border-radius: 12px;
    overflow: hidden;
  }}
  .panel-top {{ height: 470px; }}
  .panel-bot {{ flex: 1; }}

  /* Schematic SVG layers */
  .schem-svg {{
    position: absolute; inset: 0; width: 100%; height: 100%; z-index: 4;
  }}

  /* Positioned cards inside right-page schematics (TUNIC p.38 left-column style) */
  .float-card {{
    position: absolute; z-index: 15;
    width: 246px;
  }}

  /* Control glyph badges (Right-Click / Sneak + Right-Click) */
  .ctrl-row {{
    display: flex; align-items: center; gap: 8px;
    margin-bottom: 6px;
  }}
  .ctrl-row:last-child {{ margin-bottom: 0; }}
  .key-cap {{
    display: inline-flex; align-items: center; justify-content: center;
    background: #1B2336; color: #EAF4FF;
    border: 2px solid #101522; border-radius: 5px;
    font-family: 'Liberation Sans', sans-serif;
    font-size: 13px; font-weight: 900;
    padding: 3px 7px; min-width: 28px;
  }}
  .mouse-svg {{ width: 22px; height: 28px; flex-shrink: 0; }}
  .mini-item {{
    width: 30px; height: 30px; object-fit: contain; image-rendering: pixelated;
  }}
  .mini-block {{
    width: 38px; height: 38px; object-fit: contain;
  }}
  .num-chip {{
    font-family: 'Liberation Sans', sans-serif;
    font-size: 16px; font-weight: 900; color: #161D2E;
    background: #D7E8F8; border: 2px solid #182034; border-radius: 6px;
    padding: 2px 7px;
  }}
  .station-badge {{
    position: absolute; z-index: 16;
    width: 26px; height: 26px; border-radius: 50%;
    background: #1B2336; border: 2.5px solid #96EAFF;
    color: #E8FAFF; font-family: 'Liberation Sans', sans-serif;
    font-size: 14px; font-weight: 900;
    display: flex; align-items: center; justify-content: center;
  }}
  .station-badge.red {{
    border-color: #FF7852; color: #FFD8CC; background: #3D1A1D;
  }}
</style>
</head>
<body>
<div class="desk">
  <div class="booklet">
    <div class="gutter-shadow"></div>
    <div class="staple top"></div>
    <div class="staple bot"></div>

    <!-- ==================== LEFT PAGE (p.18) ==================== -->
    <section class="page page-left">
      <div class="title-block">
        <div class="quarry-title">TETHER GOLEM</div>
        <div class="sub-sga">
          <img class="px-icon" src="{compass_uri}" width="26" height="26" />
          {sga_sub}
        </div>
      </div>

      <!-- Hero hovering Tether Golem tethered to 3D Lodestone (exact 1:1 820x560 stage, true 2:1 isometric pedestal!) -->
      <div class="hero-stage" style="width:820px; height:580px; flex:none; margin:4px auto 12px auto;">
        <svg class="hero-beam-svg" viewBox="0 0 820 580">
          <!-- TUNIC p.8 thin geometric crystal peaks in background -->
          <polyline points="60,515 170,120 280,515" fill="none" stroke="rgba(182,226,255,0.22)" stroke-width="2" stroke-dasharray="10 8"/>
          <polyline points="540,515 660,100 780,515" fill="none" stroke="rgba(182,226,255,0.20)" stroke-width="2" stroke-dasharray="10 8"/>
          <!-- True 2:1 isometric slate pedestal platform (dx=156, dy=78 -> exact 0.50 slope matching yaw=45, pitch=30!) -->
          <polygon points="410,542 566,464 410,386 254,464" fill="#6F86A8" stroke="#182034" stroke-width="3.5"/>
          <polygon points="254,464 410,542 410,558 254,480" fill="#324162" stroke="#182034" stroke-width="3"/>
          <polygon points="566,464 410,542 410,558 566,480" fill="#232E49" stroke="#182034" stroke-width="3"/>
          <!-- Outer End Rod aura ring around hovering golem -->
          <circle cx="410" cy="176" r="158" fill="rgba(154,238,255,0.10)" stroke="rgba(176,240,255,0.42)" stroke-width="2.5" stroke-dasharray="8 8"/>
          <!-- Glowing End Rod vertical tether beam from Golem down to Lodestone -->
          <line x1="410" y1="308" x2="410" y2="394" stroke="#182034" stroke-width="14" stroke-linecap="round"/>
          <line x1="410" y1="308" x2="410" y2="394" stroke="#A6F0FF" stroke-width="8" stroke-linecap="round"/>
          <line x1="410" y1="308" x2="410" y2="394" stroke="#FFFFFF" stroke-width="3.5" stroke-linecap="round"/>
          <!-- Directional homeward End Rod pulse chevrons -->
          <polygon points="410,378 398,358 422,358" fill="#FFFFFF" stroke="#182034" stroke-width="2.5"/>
          <circle cx="410" cy="336" r="6" fill="#FFFFFF" stroke="#182034" stroke-width="2"/>
          <!-- Tiny floating End Rod sparkles -->
          <polygon points="246,144 252,156 264,162 252,168 246,180 240,168 228,162 240,156" fill="#E4FAFF" stroke="#182034" stroke-width="2"/>
          <polygon points="586,200 590,209 599,213 590,217 586,226 582,217 573,213 582,209" fill="#B8F2FF" stroke="#182034" stroke-width="2"/>
        </svg>

        <img src="{hero_uri}" style="position:absolute; left:50%; top:14px; transform:translateX(-50%); width:324px; height:324px; object-fit:contain; z-index:12;" alt="Tether Golem" />
        <img src="{B['lodestone']}" style="position:absolute; left:50%; top:370px; transform:translateX(-50%); width:132px; height:132px; object-fit:contain; z-index:11;" alt="Lodestone" />
      </div>

      <!-- Build recipe card + relevant mob-specific pills -->
      <div class="left-bottom">
        <div class="q-card">
          <div class="q-card-head">
            {sga_build}
            <span class="head-tag">1 + 1</span>
          </div>
          <div class="q-card-body">
            <div class="build-row">
              <!-- True-isometric Carved Pumpkin / Jack o'Lantern locked flush on Lodestone -->
              <div style="display:flex; align-items:center; gap:10px;">
                <div class="block-stack">
                  <img style="width:62px; height:62px; margin-bottom:-28px; position:relative; z-index:2;" src="{B['carved_pumpkin_iso']}" alt="Carved Pumpkin" />
                  <img style="width:62px; height:62px;" src="{B['lodestone']}" alt="Lodestone" />
                </div>
                <span class="or-slash">/</span>
                <div class="block-stack">
                  <img style="width:62px; height:62px; margin-bottom:-28px; position:relative; z-index:2;" src="{B['jack_o_lantern_iso']}" alt="Jack o Lantern" />
                  <img style="width:62px; height:62px;" src="{B['lodestone']}" alt="Lodestone" />
                </div>
              </div>

              <span class="arrow-bold">&#10140;</span>

              <!-- Result: Tether Golem + Kept Lodestone -->
              <div class="result-pair">
                <img class="result-golem" src="{park_uri}" alt="Tether Golem" />
                <span class="arrow-bold" style="font-size:24px;">+</span>
                <div class="kept-wrap">
                  <img class="blk" src="{B['lodestone']}" alt="Lodestone kept" />
                  <div class="check-badge">&#10003; {sga_keep}</div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Grounded mob-specific stat bar (deduplicated: Water/Lava shown on p.19; generous margin from corner 18) -->
        <div class="pills-strip" style="margin: 0 28px 10px 66px; background:#1B2336; border:3px solid #101522; border-radius:10px; padding:8px 18px; justify-content:space-around;">
          <div style="display:flex; align-items:center; gap:7px; font-family:'Liberation Sans',sans-serif; font-size:18px; font-weight:900; color:#EEF6FF;">
            <svg class="heart-svg" viewBox="0 0 18 18"><path d="M9 15.5 L2.5 9 C0.5 7 0.8 3.5 3.8 2.5 C6 1.8 7.8 3.2 9 4.8 C10.2 3.2 12 1.8 14.2 2.5 C17.2 3.5 17.5 7 15.5 9 Z" fill="#F04A58" stroke="#101522" stroke-width="1.8"/></svg>
            <span>&times;10</span>
          </div>
          <div style="width:2px; height:22px; background:#4A6284;"></div>
          <div style="display:flex; align-items:center; gap:7px; font-family:'Liberation Sans',sans-serif; font-size:18px; font-weight:900; color:#8BF2C4;">
            <img class="px-icon" src="{feather_uri}" width="24" height="24" alt="No fall damage" />
            <span>&#10003;</span>
          </div>
          <div style="width:2px; height:22px; background:#4A6284;"></div>
          <div style="display:flex; align-items:center; gap:7px; font-family:'Liberation Sans',sans-serif; font-size:18px; font-weight:900; color:#EEF6FF;">
            <img src="{B['lodestone']}" style="width:28px; height:28px; object-fit:contain;" alt="Stations" />
            <span>&times;4</span>
          </div>
        </div>
      </div>

      <!-- Page number corner triangle (18) -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="0,92 0,0 92,92" fill="#849BB6" stroke="#182034" stroke-width="3"/>
        <text x="16" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#F4F9FF" stroke="#182034" stroke-width="2" paint-order="stroke">18</text>
      </svg>
    </section>

    <!-- ==================== RIGHT PAGE (p.19 — QUARRY SCHEMATIC) ==================== -->
    <section class="page page-right">
      <div class="right-wrap">

        <!-- TOP SCHEMATIC: CAVE-DIVER LIFELINE (auto-pruning End Rod trail + sonar pulse) -->
        <div class="panel-box panel-top">
          <svg class="schem-svg" viewBox="0 0 828 470">
            <!-- Isometric stepped quarry/cave ledges -->
            <polygon points="330,120 490,62 790,152 630,210" fill="#B8CCE2" stroke="#182034" stroke-width="3"/>
            <polygon points="330,120 630,210 630,242 330,152" fill="#5D7496" stroke="#182034" stroke-width="3"/>
            <polygon points="630,210 790,152 790,184 630,242" fill="#36486B" stroke="#182034" stroke-width="3"/>

            <!-- Lower cave floor ledge -->
            <polygon points="270,315 510,235 796,320 556,404" fill="#9BB3CE" stroke="#182034" stroke-width="3"/>
            <polygon points="270,315 556,404 556,436 270,347" fill="#465A7D" stroke="#182034" stroke-width="3"/>
            <polygon points="556,404 796,320 796,352 556,436" fill="#2A3856" stroke="#182034" stroke-width="3"/>

            <!-- Underwater cyan pool cutaway on upper-right -->
            <polygon points="560,114 685,152 620,176 495,138" fill="#58C4E0" stroke="#182034" stroke-width="2.5"/>

            <!-- Pruned dead-end loop (dashed + red X) -->
            <path d="M 488,284 C 446,210 530,192 560,240 C 574,262 536,282 518,278" fill="none" stroke="#182034" stroke-width="7" stroke-dasharray="8 6"/>
            <path d="M 488,284 C 446,210 530,192 560,240 C 574,262 536,282 518,278" fill="none" stroke="#D9E6F6" stroke-width="3" stroke-dasharray="8 6" opacity="0.65"/>
            <circle cx="516" cy="214" r="14" fill="#8B2B2B" stroke="#182034" stroke-width="2.5"/>
            <path d="M510,208 L522,220 M522,208 L510,220" stroke="#FFE6DF" stroke-width="3" stroke-linecap="round"/>

            <!-- Taut cardinal End Rod guideline from Golem back to Base Lodestone -->
            <polyline points="688,296 520,334 452,272 520,136 446,112" fill="none" stroke="#182034" stroke-width="12" stroke-linejoin="round" stroke-linecap="round"/>
            <polyline points="688,296 520,334 452,272 520,136 446,112" fill="none" stroke="#8CEBFF" stroke-width="7" stroke-linejoin="round" stroke-linecap="round"/>
            <polyline points="688,296 520,334 452,272 520,136 446,112" fill="none" stroke="#FFFFFF" stroke-width="3" stroke-linejoin="round" stroke-linecap="round"/>

            <!-- Bright homeward pulse chevrons traveling toward Lodestone -->
            <circle cx="606" cy="315" r="7" fill="#FFFFFF" stroke="#182034" stroke-width="2"/>
            <circle cx="484" cy="204" r="9" fill="#FFFDF0" stroke="#182034" stroke-width="2.5"/>
            <polygon points="468,120 486,114 480,132" fill="#FFFFFF" stroke="#182034" stroke-width="2"/>

            <!-- TUNIC p.38 white-haloed dark pointer leader lines from left cards -->
            <polyline points="266,108 386,108" fill="none" stroke="#FFFFFF" stroke-width="7" stroke-linecap="round"/>
            <polyline points="266,108 386,108" fill="none" stroke="#182034" stroke-width="3.5" stroke-linecap="round"/>
            <circle cx="386" cy="108" r="5" fill="#FFFFFF" stroke="#182034" stroke-width="2.5"/>

            <!-- Cave & Sea leader line points directly to the cyan water pool on the upper ledge! -->
            <polyline points="266,304 338,304 548,148" fill="none" stroke="#FFFFFF" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/>
            <polyline points="266,304 338,304 548,148" fill="none" stroke="#182034" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/>
            <circle cx="548" cy="148" r="6" fill="#58C4E0" stroke="#182034" stroke-width="2.5"/>
          </svg>

          <!-- Real True-Isometric 3D Lodestone (Base) sitting flush on upper ledge -->
          <img src="{B['lodestone']}" style="position:absolute; left:388px; top:48px; width:92px; height:92px; object-fit:contain; z-index:10;" alt="Base Lodestone" />

          <!-- Real True-Isometric 3D Tether Golem gliding through lower cave -->
          <img src="{follow_uri}" style="position:absolute; left:630px; top:214px; width:136px; height:136px; object-fit:contain; z-index:11;" alt="Following Tether Golem" />

          <!-- Left-column TUNIC p.38 callout card: RETURN LINE -->
          <div class="q-card float-card" style="left:18px; top:22px;">
            <div class="q-card-head">
              {sga_lifeline}
              <img class="px-icon" src="{compass_uri}" width="20" height="20" />
            </div>
            <div class="q-card-body">
              <!-- Right-click: Follow / Park -->
              <div class="ctrl-row">
                <svg class="mouse-svg" viewBox="0 0 24 30">
                  <rect x="2" y="2" width="20" height="26" rx="9" fill="#DCE8F8" stroke="#182034" stroke-width="2.2"/>
                  <path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="#5CE1FF" stroke="#182034" stroke-width="2"/>
                  <line x1="2" y1="13" x2="22" y2="13" stroke="#182034" stroke-width="2"/>
                </svg>
                <span class="arrow-bold" style="font-size:18px;">&#10140;</span>
                <img src="{follow_uri}" style="width:36px;height:36px;object-fit:contain;" />
                <span class="or-slash" style="font-size:16px;">/</span>
                <img src="{park_uri}" style="width:34px;height:34px;object-fit:contain;" />
              </div>
              <!-- Sneak + Right-click: Sonar pulse -->
              <div class="ctrl-row">
                <span class="key-cap">&#8679;</span>
                <span style="font-weight:900;font-size:14px;">+</span>
                <svg class="mouse-svg" viewBox="0 0 24 30">
                  <rect x="2" y="2" width="20" height="26" rx="9" fill="#DCE8F8" stroke="#182034" stroke-width="2.2"/>
                  <path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="#5CE1FF" stroke="#182034" stroke-width="2"/>
                  <line x1="2" y1="13" x2="22" y2="13" stroke="#182034" stroke-width="2"/>
                </svg>
                <span class="arrow-bold" style="font-size:18px;">&#10140;</span>
                <svg width="70" height="22" viewBox="0 0 70 22">
                  <line x1="4" y1="11" x2="62" y2="11" stroke="#182034" stroke-width="6" stroke-linecap="round"/>
                  <line x1="4" y1="11" x2="62" y2="11" stroke="#96F0FF" stroke-width="3" stroke-linecap="round"/>
                  <circle cx="22" cy="11" r="5.5" fill="#FFFFFF" stroke="#182034" stroke-width="2"/>
                  <circle cx="48" cy="11" r="4" fill="#FFFFFF" stroke="#182034" stroke-width="1.8"/>
                </svg>
              </div>
            </div>
          </div>

          <!-- Second small pointer badge for Underwater -->
          <div class="q-card float-card" style="left:18px; top:250px; width:246px;">
            <div class="q-card-head">
              {sga_cavesea}
              <img class="px-icon" src="{water_uri}" width="20" height="20" />
            </div>
            <div class="q-card-body" style="display:flex;align-items:center;justify-content:space-around;padding:9px 12px;">
              <img class="mini-item" src="{water_uri}" />
              <span class="check-badge">&#10003;</span>
              <img class="mini-item" src="{lava_uri}" />
              <span class="cross-badge">&#10005;</span>
            </div>
          </div>
        </div>

        <!-- BOTTOM SCHEMATIC: MULTI-LODESTONE CABLE CAR (up to 4 stations + covered warning) -->
        <div class="panel-box panel-bot">
          <svg class="schem-svg" viewBox="0 0 828 608">
            <!-- Deep chasm background pillars -->
            <polygon points="340,460 440,420 440,608 340,608" fill="#23304C" stroke="#182034" stroke-width="2.5"/>
            <polygon points="650,410 760,368 760,608 650,608" fill="#1E2942" stroke="#182034" stroke-width="2.5"/>

            <!-- Three true 2:1 isometric suspended cable-car station platforms (dx=76, dy=38 -> exact 0.50 slope!) -->
            <!-- Platform A (left-mid, center 426,256) -->
            <polygon points="350,256 426,218 502,256 426,294" fill="#C4D7EC" stroke="#182034" stroke-width="3"/>
            <polygon points="350,256 426,294 426,312 350,274" fill="#5D7496" stroke="#182034" stroke-width="2.5"/>
            <polygon points="502,256 426,294 426,312 502,274" fill="#354668" stroke="#182034" stroke-width="2.5"/>

            <!-- Platform B (upper-right, center 710,148) -->
            <polygon points="634,148 710,110 786,148 710,186" fill="#C4D7EC" stroke="#182034" stroke-width="3"/>
            <polygon points="634,148 710,186 710,204 634,166" fill="#5D7496" stroke="#182034" stroke-width="2.5"/>
            <polygon points="786,148 710,186 710,204 786,166" fill="#354668" stroke="#182034" stroke-width="2.5"/>

            <!-- Platform C (lower-right, COVERED WARNING station, center 704,478) -->
            <polygon points="626,478 704,439 782,478 704,517" fill="#9BB3CE" stroke="#182034" stroke-width="3"/>
            <polygon points="626,478 704,517 704,535 626,496" fill="#4B5F82" stroke="#182034" stroke-width="2.5"/>
            <polygon points="782,478 704,517 704,535 782,496" fill="#2A3856" stroke="#182034" stroke-width="2.5"/>

            <!-- Glowing cyan cable-car leg A <-> B -->
            <line x1="436" y1="214" x2="704" y2="112" stroke="#182034" stroke-width="12" stroke-linecap="round"/>
            <line x1="436" y1="214" x2="704" y2="112" stroke="#8CEBFF" stroke-width="7" stroke-linecap="round"/>
            <line x1="436" y1="214" x2="704" y2="112" stroke="#FFFFFF" stroke-width="3" stroke-linecap="round"/>

            <!-- Red-orange BLOCKED leg B -> C (when Lodestone top is covered!) -->
            <line x1="710" y1="138" x2="706" y2="412" stroke="#182034" stroke-width="11" stroke-dasharray="12 10" stroke-linecap="round"/>
            <line x1="710" y1="138" x2="706" y2="412" stroke="#FF6B42" stroke-width="6" stroke-dasharray="12 10" stroke-linecap="round"/>

            <!-- Return dashed cyan leg C -> A -->
            <line x1="434" y1="240" x2="660" y2="444" stroke="#182034" stroke-width="8" stroke-dasharray="10 10" opacity="0.7"/>
            <line x1="434" y1="240" x2="660" y2="444" stroke="#8CEBFF" stroke-width="4" stroke-dasharray="10 10" opacity="0.8"/>

            <!-- Hanging Lead rope from Tether Golem down to Oak Boat over the chasm! -->
            <path d="M 564,196 Q 558,256 566,312" fill="none" stroke="#182034" stroke-width="9" stroke-linecap="round"/>
            <path d="M 564,196 Q 558,256 566,312" fill="none" stroke="#C89B62" stroke-width="4.5" stroke-linecap="round"/>
            <circle cx="566" cy="312" r="5" fill="#F2D098" stroke="#182034" stroke-width="2"/>

            <!-- TUNIC p.38 white-haloed leader lines from left cards -->
            <!-- Card 1 (LINK) -> Platform A Lodestone -->
            <polyline points="266,90 364,90 400,192" fill="none" stroke="#FFFFFF" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/>
            <polyline points="266,90 364,90 400,192" fill="none" stroke="#182034" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/>
            <circle cx="400" cy="192" r="5" fill="#FFFFFF" stroke="#182034" stroke-width="2.5"/>

            <!-- Card 2 (CABLE CAR) -> Hanging Lead/Boat -->
            <polyline points="266,326 516,326" fill="none" stroke="#FFFFFF" stroke-width="7" stroke-linecap="round"/>
            <polyline points="266,326 516,326" fill="none" stroke="#182034" stroke-width="3.5" stroke-linecap="round"/>
            <circle cx="516" cy="326" r="5" fill="#FFFFFF" stroke="#182034" stroke-width="2.5"/>

            <!-- Card 3 (COVERED) -> Blocked Lodestone C -->
            <polyline points="266,512 618,512" fill="none" stroke="#FFFFFF" stroke-width="7" stroke-linecap="round"/>
            <polyline points="266,512 618,512" fill="none" stroke="#182034" stroke-width="3.5" stroke-linecap="round"/>
            <circle cx="618" cy="512" r="5" fill="#FF7852" stroke="#182034" stroke-width="2.5"/>
          </svg>

          <!-- Real 3D Lodestones sitting dead-flush on 2:1 platforms A, B, and Covered C -->
          <img src="{B['lodestone']}" style="position:absolute; left:383px; top:188px; width:86px; height:86px; object-fit:contain; z-index:10;" alt="Station A" />
          <div class="station-badge" style="left:364px; top:236px;">A</div>

          <img src="{B['lodestone']}" style="position:absolute; left:667px; top:80px; width:86px; height:86px; object-fit:contain; z-index:10;" alt="Station B" />
          <div class="station-badge" style="left:746px; top:122px;">B</div>

          <!-- Station C with true-isometric solid Stone block locked flush on top + red X -->
          <img src="{B['lodestone']}" style="position:absolute; left:661px; top:410px; width:86px; height:86px; object-fit:contain; z-index:10;" alt="Station C" />
          <img src="{B['stone_iso']}" style="position:absolute; left:661px; top:366px; width:86px; height:86px; object-fit:contain; z-index:11;" alt="Blocking stone" />
          <div class="station-badge red" style="left:744px; top:370px;">&#10005;</div>

          <!-- Gliding Tether Golem mid-span carrying Lead + Oak Boat -->
          <img src="{follow_uri}" style="position:absolute; left:506px; top:102px; width:116px; height:116px; object-fit:contain; z-index:12;" alt="Cable car Tether Golem" />
          <div style="position:absolute; left:526px; top:300px; z-index:12; background:#1B2336; border:2.5px solid #C89B62; border-radius:10px; padding:8px; display:flex; align-items:center; gap:6px;">
            <img class="px-icon" src="{boat_uri}" width="44" height="44" alt="Boat" />
          </div>

          <!-- Left-column TUNIC p.38 Callout Card 1: LINK STATIONS (x4) -->
          <div class="q-card float-card" style="left:18px; top:20px;">
            <div class="q-card-head">
              {sga_link}
              <span class="head-tag">&times;4</span>
            </div>
            <div class="q-card-body">
              <div class="ctrl-row">
                <span class="key-cap">&#8679;</span>
                <span style="font-weight:900;font-size:14px;">+</span>
                <svg class="mouse-svg" viewBox="0 0 24 30">
                  <rect x="2" y="2" width="20" height="26" rx="9" fill="#DCE8F8" stroke="#182034" stroke-width="2.2"/>
                  <path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="#5CE1FF" stroke="#182034" stroke-width="2"/>
                  <line x1="2" y1="13" x2="22" y2="13" stroke="#182034" stroke-width="2"/>
                </svg>
                <span class="arrow-bold" style="font-size:18px;">&#10140;</span>
                <img class="mini-block" src="{B['lodestone']}" />
                <span class="num-chip">A&#8594;D</span>
              </div>
            </div>
          </div>

          <!-- Left-column TUNIC p.38 Callout Card 2: CABLE CAR (Lead + 3s) -->
          <div class="q-card float-card" style="left:18px; top:242px;">
            <div class="q-card-head">
              {sga_cable}
              <span class="head-tag">3s</span>
            </div>
            <div class="q-card-body">
              <div class="ctrl-row" style="justify-content:space-between;">
                <img class="mini-item" src="{lead_uri}" alt="Lead" />
                <span style="font-weight:900;font-size:16px;">+</span>
                <svg width="22" height="30" viewBox="0 0 22 30" aria-label="You or a leashed mob"><rect x="6" y="1" width="10" height="10" fill="#E8F2F6" stroke="#0E1A24" stroke-width="2"/><rect x="4" y="12" width="14" height="10" fill="#E8F2F6" stroke="#0E1A24" stroke-width="2"/><rect x="5" y="22" width="5" height="7" fill="#E8F2F6" stroke="#0E1A24" stroke-width="2"/><rect x="12" y="22" width="5" height="7" fill="#E8F2F6" stroke="#0E1A24" stroke-width="2"/></svg>
                <span style="font-weight:900;font-size:16px;">/</span>
                <img class="mini-item" src="{boat_uri}" alt="Boat" />
                <span class="arrow-bold" style="font-size:18px;">&#10140;</span>
                <span class="num-chip">A&#8596;B</span>
              </div>
            </div>
          </div>

          <!-- Left-column TUNIC p.38 Callout Card 3: COVERED TOP WARNING -->
          <div class="q-card float-card" style="left:18px; top:444px; background:#A8888A;">
            <div class="q-card-head" style="background:#381A20;">
              {sga_blocked}
              <span class="head-tag" style="color:#FF8B6A;">&#10005;</span>
            </div>
            <div class="q-card-body" style="display:flex;align-items:center;justify-content:space-between;padding:8px 14px;">
              <div style="display:flex;flex-direction:column;align-items:center;">
                <img src="{B['stone_iso']}" style="width:36px;height:36px;margin-bottom:-17px;position:relative;z-index:2;" />
                <img src="{B['lodestone']}" style="width:36px;height:36px;" />
              </div>
              <span class="arrow-bold" style="font-size:20px;">&#10140;</span>
              <!-- Clear snapped red-orange tether line with bold red X badge -->
              <svg width="104" height="32" viewBox="0 0 104 32">
                <line x1="6" y1="16" x2="38" y2="16" stroke="#182034" stroke-width="8" stroke-linecap="round"/>
                <line x1="6" y1="16" x2="38" y2="16" stroke="#FF6B42" stroke-width="4" stroke-linecap="round"/>
                <line x1="66" y1="16" x2="98" y2="16" stroke="#182034" stroke-width="8" stroke-linecap="round"/>
                <line x1="66" y1="16" x2="98" y2="16" stroke="#FF6B42" stroke-width="4" stroke-linecap="round"/>
                <circle cx="52" cy="16" r="13" fill="#8B2B2B" stroke="#182034" stroke-width="2.6"/>
                <path d="M46,10 L58,22 M58,10 L46,22" stroke="#FFE6DF" stroke-width="3.2" stroke-linecap="round"/>
              </svg>
            </div>
          </div>

        </div>
      </div>

      <!-- Page number corner triangle (19) -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="92,92 92,0 0,92" fill="#849BB6" stroke="#182034" stroke-width="3"/>
        <text x="44" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#F4F9FF" stroke="#182034" stroke-width="2" paint-order="stroke">19</text>
      </svg>
    </section>
  </div>
</div>
</body>
</html>
"""


def render_tether_poster() -> Path:
    renders = {
        k: REPO / f"build/posters/renders_tunic/{k}.png"
        for k in ("tether_hero", "tether_following", "tether_parked")
    }
    blocks = {
        k: REPO / f"build/posters/blocks_tunic/{k}.png"
        for k in ("lodestone", "carved_pumpkin_iso", "jack_o_lantern_iso", "stone_iso")
    }
    html = build_tether_html(renders, blocks)
    out_dir = REPO / "build/posters"
    out_dir.mkdir(parents=True, exist_ok=True)
    html_path = out_dir / "tether_golem_poster.html"
    png_path = out_dir / "tether_golem_poster.png"
    html_path.write_text(html, encoding="utf-8")

    cmd = [
        chrome(),
        "--headless=new",
        "--no-sandbox",
        "--disable-gpu-sandbox",
        "--force-device-scale-factor=2",
        "--window-size=1920,1240",
        "--hide-scrollbars",
        f"--screenshot={png_path}",
        f"file://{html_path}",
    ]
    subprocess.run(cmd, check=True, capture_output=True)
    print("Rendered:", png_path)
    return png_path


if __name__ == "__main__":
    render_tether_poster()
