#!/usr/bin/env python3
"""Generate an authentic TUNIC p.37 / p.41 style deep sculk-teal & cyan 2-page spread
for the Scuttler Golem, featuring a high-effort visual guide to the Chisel-carved
rune mail system (2x2 sculk pad addresses + underside ceiling barrel runes + underground travel).
"""
from __future__ import annotations

import subprocess
import sys
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))

from tunic_stoker import _b64_png, _sga_img_tag, _vanilla_item_uri  # noqa: E402
from browser import chrome  # noqa: E402


def _pad_2x2_html(B: dict[str, str], tile_px: int = 58) -> str:
    """Render an isometric 2x2 patch of real 3D carved-rune Sculk blocks (H, O, M, E)."""
    dx = int(tile_px * 0.48)
    dy = int(tile_px * 0.24)
    w = tile_px + dx * 2
    h = tile_px + dy * 2
    return (
        f'<div style="position:relative; width:{w}px; height:{h}px;">'
        f'<img class="blk" src="{B["sculk_rune_h"]}" style="position:absolute; left:{dx}px; top:0; width:{tile_px}px; height:{tile_px}px; z-index:1;" />'
        f'<img class="blk" src="{B["sculk_rune_o"]}" style="position:absolute; left:0; top:{dy}px; width:{tile_px}px; height:{tile_px}px; z-index:2;" />'
        f'<img class="blk" src="{B["sculk_rune_m"]}" style="position:absolute; left:{dx*2}px; top:{dy}px; width:{tile_px}px; height:{tile_px}px; z-index:2;" />'
        f'<img class="blk" src="{B["sculk_rune_e"]}" style="position:absolute; left:{dx}px; top:{dy*2}px; width:{tile_px}px; height:{tile_px}px; z-index:3;" />'
        f'</div>'
    )


def build_scuttler_html(renders: dict[str, Path], blocks: dict[str, Path], chisel_path: Path) -> str:
    hero_uri = _b64_png(renders["scuttler_hero"])
    empty_uri = _b64_png(renders["scuttler_empty"])
    burrow_uri = _b64_png(renders["scuttler_burrow"])
    chisel_uri = _b64_png(chisel_path)
    redstone_uri = _vanilla_item_uri("redstone")

    B = {k: _b64_png(v) for k, v in blocks.items()}

    sga_sub = _sga_img_tag("BARREL HAULER", (74, 232, 232), scale=3, opacity=0.92)
    sga_build = _sga_img_tag("BUILD", (230, 248, 248), scale=2, opacity=0.96)
    sga_pad_hdr = _sga_img_tag("PAD ADDRESS", (255, 255, 255), scale=2, opacity=0.95)
    sga_ceil_hdr = _sga_img_tag("CEILING SPOT", (255, 255, 255), scale=2, opacity=0.95)
    sga_route_hdr = _sga_img_tag("UNDERGROUND MAIL", (255, 255, 255), scale=2, opacity=0.96)
    # Single glowing ceiling barrel slot rune ('A')
    sga_slot_a = _sga_img_tag("A", (215, 252, 255), scale=3, opacity=1.0)
    sga_slot_a_sm = _sga_img_tag("A", (130, 248, 255), scale=2, opacity=0.96)

    pad_sm = _pad_2x2_html(B, tile_px=48)
    pad_lg = _pad_2x2_html(B, tile_px=64)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Scuttler Golem — TUNIC Guide Spread</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1920px; height: 1240px; overflow: hidden;
    background: #101418;
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    color: #E8F4F6;
    -webkit-font-smoothing: antialiased;
  }}
  .desk {{
    width: 1920px; height: 1240px; background: #101418;
    display: flex; align-items: center; justify-content: center;
    padding: 34px 42px;
  }}
  .booklet {{
    position: relative; width: 1836px; height: 1172px;
    display: grid; grid-template-columns: 1fr 1fr;
    background: #EFECE2; border-radius: 3px; border: 2px solid #080C10;
    overflow: hidden;
  }}
  .page {{
    position: relative; height: 100%; background: #EFECE2;
    padding: 34px 0 42px 0;
    display: flex; flex-direction: column; overflow: hidden;
  }}
  .page-field {{
    position: relative; flex: 1; overflow: hidden;
    display: flex; flex-direction: column;
  }}
  .page-left .page-field {{
    background: radial-gradient(circle at 50% 44%, #153D48 0%, #0D242E 56%, #08151C 100%);
    padding: 24px 44px 24px 40px;
  }}
  .page-right .page-field {{
    background: radial-gradient(circle at 50% 50%, #143642 0%, #0C212B 60%, #08151C 100%);
    padding: 22px 38px 26px 42px;
    gap: 16px;
  }}

  .edge-bar-top {{
    position: absolute; top: 0; left: 0; right: 0; height: 6px;
    background: linear-gradient(to right, #28D8E0, #3898A8 50%, #D4C498 100%);
    z-index: 20;
  }}
  .edge-bar-bot {{
    position: absolute; bottom: 0; left: 0; right: 0; height: 6px;
    background: linear-gradient(to right, #28D8E0, #3898A8 50%, #D4C498 100%);
    z-index: 20;
  }}

  .gutter-shadow {{
    position: absolute; top: 0; bottom: 0; left: 50%; width: 52px;
    transform: translateX(-50%);
    background: linear-gradient(to right, transparent, rgba(4,10,14,0.16) 30%, rgba(2,6,10,0.48) 50%, rgba(4,10,14,0.16) 70%, transparent);
    pointer-events: none; z-index: 40;
  }}
  .staple {{
    position: absolute; left: 50%; transform: translateX(-50%);
    width: 6px; height: 44px; border-radius: 3px;
    background: linear-gradient(to right, #6E767A, #E4ECEE 45%, #8E989E 85%, #424A4E);
    border: 1px solid #222A2E; z-index: 45;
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
    position: relative; z-index: 25;
    display: flex; flex-direction: column; align-items: center; gap: 8px;
    margin-top: -4px;
  }}

  .hero-stage {{
    position: relative; flex: 1;
    display: flex; align-items: center; justify-content: center; z-index: 10;
  }}
  .hero-img {{
    position: relative; width: 440px; height: auto; z-index: 12; margin-top: 4px;
  }}

  /* Grounded TUNIC stat bar (replaces floating web pills!) */
  .stat-strip {{
    position: relative; z-index: 16;
    margin: 0 14px 12px 14px;
    background: #102B36;
    border: 3px solid #061016;
    border-radius: 10px;
    padding: 8px 18px;
    display: flex; align-items: center; justify-content: space-around;
    font-family: 'Liberation Sans', sans-serif; font-weight: 900; font-size: 19px; color: #E8FAFC;
  }}
  .stat-item {{
    display: flex; align-items: center; gap: 8px;
  }}
  .stat-div {{
    width: 2px; height: 24px; background: #2D6A7A;
  }}

  /* High-contrast TUNIC printed sage-parchment panels (so dark Sculk blocks POP!) */
  .sculk-box {{
    position: relative; z-index: 15;
    background: #D6E0DC;
    border: 3px solid #08161E; border-radius: 10px;
    overflow: hidden; display: flex; flex-direction: column;
  }}
  .sculk-box-head {{
    background: #144A58; padding: 8px 16px;
    display: flex; align-items: center; justify-content: space-between;
    border-bottom: 3px solid #08161E;
  }}

  /* Top 2-column rune carving guide on Page 17 */
  .carve-row {{
    display: grid;
    grid-template-columns: 1.15fr 0.85fr;
    gap: 16px;
    height: 282px;
  }}

  .carve-body {{
    position: relative;
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: space-around;
    padding: 12px 16px;
    background: #DAE4E0;
    color: #0D2028;
  }}

  .route-stage {{
    position: relative;
    flex: 1;
    background: #B8CED2;
  }}

  .rune-badge {{
    display: inline-flex;
    align-items: center;
    justify-content: center;
    background: #0A2E3A;
    border: 2.5px solid #4AE8F0;
    border-radius: 6px;
    padding: 3px 8px;
  }}

  .paper-grain {{
    position: absolute; inset: 0; pointer-events: none; z-index: 50;
    opacity: 0.08; mix-blend-mode: overlay;
  }}
</style>
</head>
<body>
<div class="desk">
  <div class="booklet">
    <div class="gutter-shadow"></div>
    <div class="staple top"></div>
    <div class="staple bot"></div>

    <!-- ==================== LEFT PAGE (16) ==================== -->
    <div class="page page-left">
      <div class="page-field">
        <div class="edge-bar-top"></div>
        <div class="edge-bar-bot"></div>

        <div class="ribbon-wrap">
          <svg width="610" height="94" viewBox="0 0 610 94" xmlns="http://www.w3.org/2000/svg">
            <polygon points="16,22 72,22 72,78 16,78 34,50" fill="#124E5E" stroke="#061016" stroke-width="3" stroke-linejoin="round"/>
            <polygon points="594,22 538,22 538,78 594,78 576,50" fill="#124E5E" stroke="#061016" stroke-width="3" stroke-linejoin="round"/>
            <rect x="64" y="8" width="482" height="66" rx="8" fill="#1D7A8C" stroke="#061016" stroke-width="3.2"/>
            <line x1="92" y1="18" x2="518" y2="18" stroke="#8CEEF4" stroke-width="1.6" opacity="0.8"/>
            <line x1="92" y1="64" x2="518" y2="64" stroke="#8CEEF4" stroke-width="1.6" opacity="0.8"/>
            <polygon points="305,14 311,18 305,22 299,18" fill="#D8CEB4"/>
            <polygon points="305,60 311,64 305,68 299,64" fill="#D8CEB4"/>
            <text x="305" y="54" text-anchor="middle"
                  font-family="Bitstream Charter, Liberation Serif, Georgia, serif"
                  font-size="38" font-weight="900" letter-spacing="3"
                  fill="#F4FCFC" stroke="#061016" stroke-width="5" paint-order="stroke">SCUTTLER GOLEM</text>
          </svg>
          {sga_sub}
        </div>

        <div class="hero-stage">
          <svg style="position:absolute; inset:0; width:100%; height:100%; z-index:4;" viewBox="0 0 820 680" xmlns="http://www.w3.org/2000/svg">
            <g stroke="#2EE8F0" stroke-width="2.4" stroke-linecap="round" opacity="0.52">
              <line x1="410" y1="36" x2="410" y2="88"/>
              <line x1="245" y1="92" x2="285" y2="144"/>
              <line x1="575" y1="92" x2="535" y2="144"/>
              <line x1="145" y1="225" x2="205" y2="250"/>
              <line x1="675" y1="225" x2="615" y2="250"/>
              <line x1="130" y1="365" x2="190" y2="365"/>
              <line x1="690" y1="365" x2="630" y2="365"/>
            </g>
            <g fill="#52F4FA">
              <circle cx="215" cy="155" r="3.5"/>
              <circle cx="605" cy="165" r="4"/>
              <circle cx="178" cy="300" r="3"/>
              <circle cx="642" cy="312" r="3.5"/>
              <circle cx="230" cy="465" r="3"/>
            </g>
            <polygon points="410,468 665,578 410,672 155,578" fill="#0F2C36" stroke="#2EE8F0" stroke-width="2.4"/>
            <polygon points="410,486 624,578 410,654 196,578" fill="#0A1E26" stroke="#D4C498" stroke-width="1.8" stroke-dasharray="7,5"/>
          </svg>

          <img class="hero-img" src="{hero_uri}" alt="Scuttler Golem" />
        </div>

        <!-- Grounded TUNIC Stat Strip (replaces floating web pills & lightning emoji!) -->
        <div class="stat-strip">
          <div class="stat-item">
            <svg width="22" height="22" viewBox="0 0 24 24"><path d="M12 21s-7.5-4.7-9.6-9.2C.9 8.6 3.1 5 6.8 5c2.1 0 3.8 1.2 5.2 2.9C13.4 6.2 15.1 5 17.2 5c3.7 0 5.9 3.6 4.4 6.8C19.5 16.3 12 21 12 21z" fill="#E0483E" stroke="#08141A" stroke-width="1.8"/></svg>
            <span>×10</span>
          </div>
          <div class="stat-div"></div>
          <div class="stat-item">
            <img class="blk" src="{B['barrel']}" style="width:26px; height:26px;" alt="Barrel" />
            <span>×8</span>
          </div>
          <div class="stat-div"></div>
          <div class="stat-item">
            <img class="px-item" src="{redstone_uri}" style="width:24px; height:24px;" alt="Redstone" />
            <span style="color:#8BF2C4;">&#10003;</span>
          </div>
          <div class="stat-div"></div>
          <div class="stat-item">
            <svg width="26" height="22" viewBox="0 0 26 22" fill="none" stroke="#4AE8F0" stroke-width="2.6" stroke-linecap="round">
              <path d="M3,11 Q7,4 11,11 T19,11 T24,11"/>
              <path d="M6,17 Q10,12 14,17" opacity="0.7"/>
            </svg>
          </div>
        </div>

        <!-- Horizontal 3-Block Ant Build Pattern (high-contrast sage-parchment interior, no macOS dots!) -->
        <div class="sculk-box" style="margin: 0 14px 6px 14px;">
          <div class="sculk-box-head">
            {sga_build}
            <img class="blk" src="{B['sculk']}" style="width:24px; height:24px;" alt="Sculk" />
          </div>
          <div style="padding:14px 26px; display:flex; align-items:center; justify-content:space-between; background:#DAE4E0;">
            <div style="position:relative; width:210px; height:104px;">
              <img class="blk" src="{B['sculk']}" style="position:absolute; right:4px; top:2px; width:74px; height:74px; z-index:1;" alt="Sculk" />
              <img class="blk" src="{B['sculk']}" style="position:absolute; right:46px; top:18px; width:74px; height:74px; z-index:2;" alt="Sculk" />
              <img class="blk" src="{B['carved_pumpkin']}" style="position:absolute; right:88px; top:34px; width:74px; height:74px; z-index:3;" alt="Carved Pumpkin" />
            </div>

            <svg width="88" height="40" viewBox="0 0 88 40">
              <path d="M6,20 L64,20" stroke="#144A58" stroke-width="6" stroke-linecap="round"/>
              <polygon points="60,6 82,20 60,34" fill="#144A58"/>
            </svg>

            <img src="{empty_uri}" style="width:128px; height:auto;" alt="Scuttler Golem" />
          </div>
        </div>
      </div>

      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="0,0 96,96 0,96" fill="#9BB4BC" stroke="#162228" stroke-width="3"/>
        <text x="30" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#162228" stroke-width="5" paint-order="stroke">16</text>
      </svg>
    </div>

    <!-- ==================== RIGHT PAGE (17 — CHISEL RUNE MAIL SYSTEM) ==================== -->
    <div class="page page-right">
      <div class="page-field">
        <div class="edge-bar-top"></div>
        <div class="edge-bar-bot"></div>

        <!-- TOP TIER: HOW TO CARVE THE 2 RUNE TYPES (1. 2x2 PAD ADDRESS  |  2. CEILING BARREL SPOT) -->
        <div class="carve-row">
          <!-- Card 1: Plain Sculk + Right-Click Chisel -> Glowing 2x2 Carved Pad! -->
          <div class="sculk-box">
            <div class="sculk-box-head">
              {sga_pad_hdr}
              <img class="px-item" src="{chisel_uri}" style="width:24px; height:24px;" alt="Chisel" />
            </div>
            <div class="carve-body">
              <!-- Plain Sculk + Right-Click Chisel -->
              <div style="display:flex; flex-direction:column; align-items:center; gap:8px;">
                <div style="display:flex; align-items:center; gap:6px; background:#C5D3CE; border:2px solid #08161E; border-radius:8px; padding:4px 8px;">
                  <svg width="20" height="26" viewBox="0 0 24 30">
                    <rect x="2" y="2" width="20" height="26" rx="9" fill="#EEF6F6" stroke="#08161E" stroke-width="2.2"/>
                    <path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="#2EE8F0" stroke="#08161E" stroke-width="2"/>
                    <line x1="2" y1="13" x2="22" y2="13" stroke="#08161E" stroke-width="2"/>
                  </svg>
                  <img class="px-item" src="{chisel_uri}" style="width:32px; height:32px;" alt="Chisel" />
                </div>
                <img class="blk" src="{B['sculk']}" style="width:74px; height:74px;" alt="Plain Sculk" />
              </div>

              <!-- Directional transformation arrow (never '=') -->
              <svg width="56" height="32" viewBox="0 0 56 32">
                <path d="M4,16 L38,16" stroke="#144A58" stroke-width="5.5" stroke-linecap="round"/>
                <polygon points="34,5 52,16 34,27" fill="#144A58"/>
              </svg>

              <!-- Glowing 2x2 Carved Sculk Pad -->
              <div style="display:flex; flex-direction:column; align-items:center; gap:6px;">
                {pad_sm}
              </div>
            </div>
          </div>

          <!-- Card 2: Ceiling Barrel Spot (Right-Click Chisel on CEILING underside -> links down to Barrel!) -->
          <div class="sculk-box">
            <div class="sculk-box-head">
              {sga_ceil_hdr}
              <img class="px-item" src="{chisel_uri}" style="width:24px; height:24px;" alt="Chisel" />
            </div>
            <div class="carve-body" style="flex-direction:column; justify-content:space-between; padding:10px 14px;">
              <!-- Overhead Ceiling Block + Underside Glowing Rune + Right-Click Chisel -->
              <div style="position:relative; display:flex; align-items:center; justify-content:center; width:100%;">
                <img class="blk" src="{B['deepslate_bricks']}" style="width:68px; height:68px; z-index:2;" alt="Ceiling Block" />
                <div class="rune-badge" style="position:absolute; bottom:-12px; left:50%; transform:translateX(-50%); z-index:6;">
                  {sga_slot_a_sm}
                </div>
                <div style="position:absolute; right:10px; top:12px; display:flex; align-items:center; gap:4px; background:#C5D3CE; border:2px solid #08161E; border-radius:7px; padding:3px 6px; z-index:8;">
                  <svg width="16" height="22" viewBox="0 0 24 30">
                    <rect x="2" y="2" width="20" height="26" rx="9" fill="#EEF6F6" stroke="#08161E" stroke-width="2.2"/>
                    <path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="#2EE8F0" stroke="#08161E" stroke-width="2"/>
                    <line x1="2" y1="13" x2="22" y2="13" stroke="#08161E" stroke-width="2"/>
                  </svg>
                  <img class="px-item" src="{chisel_uri}" style="width:26px; height:26px;" alt="Chisel" />
                </div>
              </div>

              <!-- Glowing cyan enchanting glyphs drifting straight DOWN from ceiling rune to barrel -->
              <svg width="100" height="54" viewBox="0 0 100 54" xmlns="http://www.w3.org/2000/svg">
                <line x1="50" y1="4" x2="50" y2="44" stroke="#144A58" stroke-width="3.2" stroke-dasharray="5,5"/>
                <polygon points="43,40 50,51 57,40" fill="#144A58"/>
                <circle cx="36" cy="18" r="3" fill="#16889A"/>
                <circle cx="64" cy="28" r="3" fill="#16889A"/>
              </svg>

              <!-- 3D Barrel resting on the floor directly underneath -->
              <img class="blk" src="{B['barrel']}" style="width:68px; height:68px; margin-top:-6px;" alt="Barrel" />
            </div>
          </div>
        </div>

        <!-- BOTTOM TIER: FULL UNDERGROUND MAIL ROUTE IN ACTION (no macOS dots, crisp light surface vs dark tunnel!) -->
        <div class="sculk-box" style="flex:1;">
          <div class="sculk-box-head">
            {sga_route_hdr}
            <img class="blk" src="{B['barrel']}" style="width:24px; height:24px;" alt="Barrel" />
          </div>

          <div class="route-stage">
            <svg style="position:absolute; inset:0; width:100%; height:100%; z-index:4;" viewBox="0 0 828 660" xmlns="http://www.w3.org/2000/svg">
              <defs>
                <marker id="arrCyan" viewBox="0 0 12 12" refX="9" refY="6" markerWidth="8" markerHeight="8" orient="auto">
                  <path d="M1,1 L11,6 L1,11 Z" fill="#4AE8F0"/>
                </marker>
                <marker id="arrBone" viewBox="0 0 12 12" refX="9" refY="6" markerWidth="8" markerHeight="8" orient="auto">
                  <path d="M1,1 L11,6 L1,11 Z" fill="#144A58"/>
                </marker>
              </defs>

              <!-- High-contrast Surface (misty sage) vs Underground Cutaway (deep slate)! -->
              <rect x="0" y="0" width="828" height="350" fill="#C8DBD8"/>
              <rect x="0" y="350" width="828" height="310" fill="#0F242E"/>
              <line x1="0" y1="350" x2="828" y2="350" stroke="#08161E" stroke-width="4"/>

              <pattern id="ugrid" width="32" height="32" patternUnits="userSpaceOnUse">
                <circle cx="4" cy="4" r="1.4" fill="#4AE8F0" opacity="0.22"/>
              </pattern>
              <rect x="0" y="350" width="828" height="310" fill="url(#ugrid)"/>

              <!-- Left Ceiling Beam (Ceiling Rune A -> Barrel on floor) -->
              <line x1="94" y1="110" x2="94" y2="194" stroke="#146478" stroke-width="3" stroke-dasharray="5,5"/>
              <circle cx="82" cy="140" r="3" fill="#146478"/>
              <circle cx="106" cy="166" r="3" fill="#146478"/>

              <!-- Right Ceiling Beam (Matching Ceiling Rune A -> Delivered Barrel) -->
              <line x1="734" y1="110" x2="734" y2="194" stroke="#146478" stroke-width="3" stroke-dasharray="5,5"/>
              <circle cx="722" cy="140" r="3" fill="#146478"/>
              <circle cx="746" cy="166" r="3" fill="#146478"/>

              <!-- Left & Right 2x2 Carved Sculk Pad glowing frames -->
              <polygon points="240,290 364,342 240,394 116,342" fill="#144A58" stroke="#4AE8F0" stroke-width="3"/>
              <polygon points="588,290 712,342 588,394 464,342" fill="#144A58" stroke="#4AE8F0" stroke-width="3"/>

              <!-- Left Pickup Arrow: Barrel under Rune A -> Left 2x2 Pad -->
              <path d="M136,244 C168,260 184,272 200,294" fill="none" stroke="#144A58" stroke-width="4.5" marker-end="url(#arrBone)"/>

              <!-- Right Delivery Arrow: Right 2x2 Pad -> Barrel spot under matching Rune A -->
              <path d="M628,290 C650,268 666,256 688,244" fill="none" stroke="#144A58" stroke-width="4.5" marker-end="url(#arrBone)"/>

              <!-- Underground Tunnel Arc between the two matching 2x2 Pads! -->
              <path d="M240,400 C240,595 588,595 588,408" fill="none" stroke="#4AE8F0" stroke-width="6" stroke-dasharray="14,10" marker-end="url(#arrCyan)"/>
            </svg>

            <!-- LEFT CEILING RUNE A + BARREL -->
            <div style="position:absolute; left:60px; top:18px; z-index:10; display:flex; flex-direction:column; align-items:center;">
              <img class="blk" src="{B['deepslate_bricks']}" style="width:68px; height:68px;" alt="Ceiling" />
              <div class="rune-badge" style="margin-top:-10px; z-index:12;">{sga_slot_a}</div>
            </div>
            <img class="blk" src="{B['barrel']}" style="position:absolute; left:54px; top:198px; width:80px; height:80px; z-index:10;" alt="Barrel" />

            <!-- LEFT 2x2 CARVED SCULK PAD (4 glowing carved runes right on the blocks!) -->
            <div style="position:absolute; left:178px; top:292px; z-index:10;">
              {pad_lg}
            </div>

            <!-- RIGHT CEILING RUNE A + DELIVERED BARREL -->
            <div style="position:absolute; right:60px; top:18px; z-index:10; display:flex; flex-direction:column; align-items:center;">
              <img class="blk" src="{B['deepslate_bricks']}" style="width:68px; height:68px;" alt="Ceiling" />
              <div class="rune-badge" style="margin-top:-10px; z-index:12;">{sga_slot_a}</div>
            </div>
            <img class="blk" src="{B['barrel']}" style="position:absolute; right:54px; top:198px; width:80px; height:80px; z-index:10;" alt="Delivered Barrel" />

            <!-- RIGHT 2x2 CARVED SCULK PAD (exact same 4 glowing carved runes!) -->
            <div style="position:absolute; right:178px; top:292px; z-index:10;">
              {pad_lg}
            </div>

            <!-- UNDERGROUND CENTER: 3D Burrowing Scuttler carrying the Barrel -->
            <img src="{burrow_uri}" style="position:absolute; left:50%; bottom:26px; transform:translateX(-50%); width:215px; height:auto; z-index:12;" alt="Underground Travel" />
          </div>
        </div>
      </div>

      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="96,0 96,96 0,96" fill="#9BB4BC" stroke="#162228" stroke-width="3"/>
        <text x="66" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#162228" stroke-width="5" paint-order="stroke">17</text>
      </svg>
    </div>

    <svg class="paper-grain" width="1836" height="1172" viewBox="0 0 1836 1172" xmlns="http://www.w3.org/2000/svg">
      <filter id="pgrain"><feTurbulence type="fractalNoise" baseFrequency="0.72" numOctaves="3" stitchTiles="stitch"/><feColorMatrix type="saturate" values="0"/></filter>
      <rect width="1836" height="1172" filter="url(#pgrain)"/>
    </svg>
  </div>
</div>
</body>
</html>
"""


def render_scuttler_poster(out_png: Path) -> Path:
    tunic_dir = REPO / "build/posters/renders_tunic"
    blocks_dir = REPO / "build/posters/blocks_tunic"
    chisel_path = (
        REPO
        / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item/chisel.png"
    )
    renders = {k: tunic_dir / f"{k}.png" for k in ("scuttler_hero", "scuttler_empty", "scuttler_burrow")}
    blocks = {
        k: blocks_dir / f"{k}.png"
        for k in (
            "carved_pumpkin", "sculk", "barrel", "deepslate_bricks",
            "sculk_rune_h", "sculk_rune_o", "sculk_rune_m", "sculk_rune_e",
        )
    }

    html = build_scuttler_html(renders, blocks, chisel_path)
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
        print(f"Rendered upgraded Scuttler Golem spread: {out_png} ({im.size[0]}x{im.size[1]})")
    return out_png


if __name__ == "__main__":
    render_scuttler_poster(REPO / "build/posters/scuttler_golem_poster.png")
