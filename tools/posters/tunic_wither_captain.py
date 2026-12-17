#!/usr/bin/env python3
"""Generate an authentic TUNIC p.36-37 (The Librarian & Boss of the Scavengers) 2-page boss spread
for the Wither Captain, using 16x 3D renders, real Minecraft SGA runes, real 16x vanilla Soul Fire
& Soulfire Lava textures, Blaze-to-Captain shield beams, and zero blurred shadows.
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
from tunic_stoker import _b64_png, _sga_img_tag, _vanilla_item_uri  # noqa: E402
from browser import chrome  # noqa: E402

RM_TEX = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"


def _im_to_uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _vanilla_frame0_uri(path: str) -> str:
    im = vanilla_jar.open_image(path).convert("RGBA")
    if im.height > 16 and im.width == 16:
        im = im.crop((0, 0, 16, 16))
    return _im_to_uri(im)


def _soulfire_lava_bucket_uri() -> str:
    """Recolor the warm orange-yellow lava pixels of vanilla 16x lava_bucket.png into cyan Soulfire Lava."""
    im = vanilla_jar.open_image("textures/item/lava_bucket.png").convert("RGBA")
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a > 0 and r > b + 35:
                # Warm lava pixel -> bright cyan soulfire lava
                lum = (r * 0.55 + g * 0.45) / 255.0
                nr = int(min(255, 40 + lum * 135))
                ng = int(min(255, 160 + lum * 95))
                nb = int(min(255, 200 + lum * 55))
                px[x, y] = (nr, ng, nb, a)
    return _im_to_uri(im)


def _soulfire_lava_tile_uri() -> str:
    """Recolor frame 0 of vanilla 16x lava_still.png into glowing cyan Soulfire Lava."""
    im = vanilla_jar.open_image("textures/block/lava_still.png").convert("RGBA").crop((0, 0, 16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            lum = (r * 0.5 + g * 0.4 + b * 0.1) / 255.0
            nr = int(min(255, 22 + lum * 130))
            ng = int(min(255, 130 + lum * 125))
            nb = int(min(255, 180 + lum * 75))
            px[x, y] = (nr, ng, nb, a)
    return _im_to_uri(im)


def build_wither_captain_html(renders: dict[str, Path]) -> str:
    hero_uri = _b64_png(renders["wither_captain_hero"])
    summon_uri = _b64_png(renders["wither_captain_summon"])
    blaze_uri = _b64_png(renders["soulfire_blaze"])

    shard_uri = _b64_png(RM_TEX / "item/nether_star_shard.png")
    helm_uri = _b64_png(RM_TEX / "item/captains_helm.png")
    sword_uri = _vanilla_item_uri("stone_sword")
    bucket_uri = _vanilla_item_uri("bucket")
    soul_bucket_uri = _soulfire_lava_bucket_uri()
    soul_lava_uri = _soulfire_lava_tile_uri()
    soul_fire_uri = _vanilla_frame0_uri("textures/block/soul_fire_0.png")
    totem_uri = _vanilla_item_uri("totem_of_undying")
    nether_star_uri = _vanilla_item_uri("nether_star")

    # Real Minecraft SGA rune headers (strictly consistent with spreads 1-4: English mob title only!)
    sga_scroll_1 = _sga_img_tag("NETHER FORTRESS", (26, 36, 44), scale=2, opacity=0.88)
    sga_scroll_2 = _sga_img_tag("GARRISON LEADER", (26, 36, 44), scale=2, opacity=0.82)
    sga_scroll_3 = _sga_img_tag("SUMMONS BLAZES", (26, 36, 44), scale=2, opacity=0.82)
    sga_scroll_4 = _sga_img_tag("SOULFIRE LAVA", (26, 98, 134), scale=2, opacity=0.92)
    sga_sub = _sga_img_tag("GARRISON LEADER", (110, 232, 248), scale=2, opacity=0.90)

    sga_h1 = _sga_img_tag("SOULFIRE BLAZE", (218, 238, 248), scale=2, opacity=0.94)
    sga_h2 = _sga_img_tag("SOULFIRE", (218, 238, 248), scale=2, opacity=0.94)
    sga_h3 = _sga_img_tag("TROPHIES", (218, 238, 248), scale=2, opacity=0.94)
    sga_nototem = _sga_img_tag("NO TOTEM", (255, 152, 140), scale=2, opacity=0.92)
    sga_soulguard = _sga_img_tag("SOULGUARD", (126, 242, 255), scale=2, opacity=0.95)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Wither Captain — TUNIC Boss Spread</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1920px; height: 1240px; overflow: hidden;
    background: #0D0E13;
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    color: #E6F2F8;
    -webkit-font-smoothing: antialiased;
  }}
  .desk {{
    width: 1920px; height: 1240px; background: #0D0E13;
    display: flex; align-items: center; justify-content: center;
    padding: 34px 42px;
  }}
  /* Full-bleed matte obsidian-charcoal TUNIC p.36-37 Boss Spread */
  .booklet {{
    position: relative; width: 1836px; height: 1172px;
    display: grid; grid-template-columns: 1fr 1fr;
    background: #14161F; border-radius: 3px; border: 2px solid #06070A;
    overflow: hidden;
  }}
  .page {{
    position: relative; height: 100%; overflow: hidden;
    display: flex; flex-direction: column;
  }}
  .page-left {{ background: #141520; }}
  .page-right {{ background: #161923; }}

  .gutter-shadow {{
    position: absolute; top: 0; bottom: 0; left: 50%; width: 52px;
    transform: translateX(-50%);
    background: linear-gradient(to right, transparent, rgba(0,0,0,0.25) 30%, rgba(0,0,0,0.65) 50%, rgba(0,0,0,0.25) 70%, transparent);
    pointer-events: none; z-index: 40;
  }}
  .staple {{
    position: absolute; left: 50%; transform: translateX(-50%);
    width: 6px; height: 44px; border-radius: 3px;
    background: linear-gradient(to right, #5A5E68, #D8DCE6 45%, #7E8490 85%, #3A3E48);
    border: 1px solid #1E2028; z-index: 45;
  }}
  .staple.top {{ top: 270px; }}
  .staple.bot {{ bottom: 270px; }}

  .corner-num {{
    position: absolute; bottom: 0; width: 96px; height: 96px; z-index: 35; pointer-events: none;
  }}
  .page-left .corner-num {{ left: 0; }}
  .page-right .corner-num {{ right: 0; }}

  .px-item {{ image-rendering: pixelated; display: block; }}

  /* TUNIC p.36 Signature Rolled Vertical Scroll with grounded stat footer inside! */
  .scroll-card {{
    position: absolute; top: 38px; left: 38px; z-index: 20;
    width: 288px;
    background: #A9B5AE;
    border: 3px solid #1C2224;
    border-radius: 8px;
    padding: 18px 18px 16px 18px;
    display: flex; flex-direction: column; gap: 11px;
  }}
  .scroll-rod {{
    position: absolute; left: -12px; right: -12px; height: 14px;
    background: #7A8882; border: 2.5px solid #1C2224; border-radius: 7px;
  }}
  .scroll-rod.top {{ top: -7px; }}
  .scroll-rod.bot {{ bottom: -7px; }}

  .boss-bar {{
    width: 100%; height: 12px;
    background: #1A2430; border: 2px solid #0C1218; border-radius: 2px;
    overflow: hidden;
  }}
  .boss-bar-fill {{
    width: 100%; height: 100%;
    background: linear-gradient(to right, #2A9ED8, #5CE8FF);
  }}
  .scroll-stats {{
    border-top: 2px solid #63736D;
    padding-top: 10px;
    display: flex; align-items: center; justify-content: space-between;
  }}
  .scroll-stat {{
    display: flex; align-items: center; gap: 6px;
    font-size: 19px; font-weight: 900; color: #162024;
  }}

  /* TUNIC p.37 Right-Column Stacked Printed Callout Boxes (tight, zero dead voids!) */
  .p37-col {{
    position: absolute; top: 44px; right: 38px; bottom: 102px;
    width: 306px; z-index: 18;
    display: flex; flex-direction: column; justify-content: space-between; gap: 16px;
  }}
  .p37-box {{
    background: #1C222E;
    border: 3px solid #7C8F9C;
    border-radius: 8px;
    overflow: hidden;
    display: flex; flex-direction: column;
  }}
  .p37-head {{
    padding: 9px 14px;
    background: #273242;
    border-bottom: 2.5px solid #7C8F9C;
    display: flex; align-items: center; justify-content: space-between;
  }}
  .p37-body {{
    padding: 14px 14px;
    display: flex; flex-direction: column; align-items: center; justify-content: center;
    gap: 10px;
  }}

  /* Subtle printed paper grain overlay */
  .paper-grain {{
    position: absolute; inset: 0; pointer-events: none; z-index: 50;
    opacity: 0.085; mix-blend-mode: overlay;
  }}
</style>
</head>
<body>
<div class="desk">
  <div class="booklet">
    <div class="gutter-shadow"></div>
    <div class="staple top"></div>
    <div class="staple bot"></div>

    <!-- ==================== LEFT PAGE (36 — TUNIC p.36 LIBRARIAN STORM PLATE) ==================== -->
    <div class="page page-left">
      <svg style="position:absolute; inset:0; width:100%; height:100%; z-index:2;" viewBox="0 0 918 1172" xmlns="http://www.w3.org/2000/svg">
        <!-- Stormy purple-indigo sky bands (TUNIC p.36 flat offset print!) -->
        <polygon points="0,0 590,0 320,1172 0,1172" fill="#201A34"/>
        <polygon points="590,0 918,0 918,1172 320,1172" fill="#171C2E"/>
        <!-- Atmospheric lightning spotlight cone -->
        <polygon points="730,0 845,0 600,980 280,980" fill="#2A4460" opacity="0.28"/>
        <!-- Jagged electric soul-cyan lightning bolt -->
        <polygon points="745,0 792,0 622,400 712,400 500,965 568,468 486,468" fill="#52E4F8" stroke="#0C121C" stroke-width="3"/>
        <polygon points="758,0 778,0 612,388 688,388 532,835 582,452 510,452" fill="#CCF8FF"/>
        <!-- Subtle diagonal rain/ash streaks -->
        <g stroke="#52E4F8" stroke-width="2" opacity="0.24">
          <line x1="820" y1="160" x2="778" y2="290"/>
          <line x1="160" y1="450" x2="128" y2="555"/>
          <line x1="850" y1="620" x2="808" y2="750"/>
          <line x1="250" y1="740" x2="220" y2="835"/>
        </g>
        <!-- Ink-textured Nether Fortress stone platform (replaces flat neon trapezoid!) -->
        <polygon points="150,1045 270,928 730,928 840,1045" fill="#2B2330" stroke="#0C0D12" stroke-width="4"/>
        <polygon points="150,1045 840,1045 840,1072 150,1072" fill="#1A151E" stroke="#0C0D12" stroke-width="3.5"/>
        <!-- Fortress stone brick seams & cyan soul cracks -->
        <g stroke="#141019" stroke-width="2.5">
          <line x1="210" y1="986" x2="785" y2="986"/>
          <line x1="360" y1="928" x2="320" y2="1045"/>
          <line x1="500" y1="928" x2="500" y2="1045"/>
          <line x1="640" y1="928" x2="680" y2="1045"/>
        </g>
        <polyline points="355,986 430,972 520,992 618,974" fill="none" stroke="#48D8F0" stroke-width="3" opacity="0.78"/>
      </svg>

      <!-- TUNIC p.36 Signature Rolled Scroll (with grounded stats inside, zero floating pills!) -->
      <div class="scroll-card">
        <div class="scroll-rod top"></div>
        <div class="scroll-rod bot"></div>
        <div style="font-family:'Bitstream Charter',Georgia,serif; font-size:22px; font-weight:900; letter-spacing:0.06em; color:#141A1E; border-bottom:2px solid #5D6E68; padding-bottom:6px;">
          WITHER CAPTAIN
        </div>
        <div class="boss-bar"><div class="boss-bar-fill"></div></div>
        <div style="display:flex; flex-direction:column; gap:7px; margin-top:2px;">
          {sga_scroll_1}
          {sga_scroll_2}
          {sga_scroll_3}
          {sga_scroll_4}
        </div>
        <div class="scroll-stats">
          <div class="scroll-stat">
            <svg width="20" height="20" viewBox="0 0 24 24"><path d="M12 21s-7.5-4.7-9.6-9.2C.9 8.6 3.1 5 6.8 5c2.1 0 3.8 1.2 5.2 2.9C13.4 6.2 15.1 5 17.2 5c3.7 0 5.9 3.6 4.4 6.8C19.5 16.3 12 21 12 21z" fill="#D43B32" stroke="#101218" stroke-width="1.8"/></svg>
            <span>120</span>
          </div>
          <div class="scroll-stat">
            <img class="px-item" src="{sword_uri}" style="width:24px; height:24px;" alt="Sword" />
            <img class="px-item" src="{soul_fire_uri}" style="width:24px; height:24px;" alt="Soulfire" />
          </div>
        </div>
      </div>

      <!-- HUGE Flat-Printed 3D Wither Captain Hero with 3D Stone Sword -->
      <img src="{hero_uri}" style="position:absolute; left:52%; bottom:120px; transform:translateX(-46%); width:485px; height:auto; z-index:12;" alt="Wither Captain" />

      <!-- Diagonal Corner Page Triangle 36 -->
      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="0,0 96,96 0,96" fill="#9AA4B0" stroke="#181C24" stroke-width="3"/>
        <text x="30" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#181C24" stroke-width="5" paint-order="stroke">36</text>
      </svg>
    </div>

    <!-- ==================== RIGHT PAGE (37 — TUNIC p.37 BOSS OF THE SCAVENGERS LAYOUT) ==================== -->
    <div class="page page-right">
      <!-- Bold Crimson-Red Condensed Serif Title Floating Directly on Obsidian (TUNIC p.37!) -->
      <div style="position:absolute; top:44px; left:46px; z-index:16; display:flex; flex-direction:column; gap:10px;">
        <div style="font-family:'Bitstream Charter',Georgia,serif; font-size:48px; font-weight:900; line-height:1.0; letter-spacing:0.04em; color:#C83630;">
          WITHER<br/>CAPTAIN
        </div>
        {sga_sub}
      </div>

      <!-- Dramatic Summoning Scene: Blaze-to-Captain Shield Beams + Barrier Dome + Fortress Stone Floor! -->
      <svg style="position:absolute; left:0; top:0; width:600px; height:1172px; z-index:5;" viewBox="0 0 600 1172" xmlns="http://www.w3.org/2000/svg">
        <!-- Nether fortress stone disc + glowing Soulfire Lava fissures underneath -->
        <ellipse cx="305" cy="970" rx="238" ry="58" fill="#2A2230" stroke="#0C0D12" stroke-width="4"/>
        <ellipse cx="305" cy="970" rx="198" ry="42" fill="#186C96" stroke="#5CE8FF" stroke-width="3"/>
        <ellipse cx="305" cy="970" rx="135" ry="24" fill="#5CE8FF" opacity="0.65"/>

        <!-- Translucent cyan SHIELD BARRIER DOME around the summoning Captain! -->
        <path d="M 118,920 C 118,555 492,555 492,920" fill="rgba(76, 224, 248, 0.11)" stroke="#5CE8FF" stroke-width="3.5" stroke-dasharray="12 8"/>
        <path d="M 148,918 C 148,600 462,600 462,918" fill="none" stroke="#B6FCFF" stroke-width="1.8" opacity="0.55"/>

        <!-- Glowing cyan tether beams linking BOTH Soulfire Blazes directly to the Captain's shield dome! -->
        <line x1="145" y1="415" x2="225" y2="625" stroke="#0C141C" stroke-width="10" stroke-linecap="round"/>
        <line x1="145" y1="415" x2="225" y2="625" stroke="#48DCF4" stroke-width="5.5" stroke-linecap="round"/>
        <line x1="145" y1="415" x2="225" y2="625" stroke="#D8FDFF" stroke-width="2" stroke-linecap="round"/>

        <line x1="455" y1="360" x2="380" y2="625" stroke="#0C141C" stroke-width="10" stroke-linecap="round"/>
        <line x1="455" y1="360" x2="380" y2="625" stroke="#48DCF4" stroke-width="5.5" stroke-linecap="round"/>
        <line x1="455" y1="360" x2="380" y2="625" stroke="#D8FDFF" stroke-width="2" stroke-linecap="round"/>

        <!-- Shield emblem crest right on top of the barrier dome! -->
        <g transform="translate(279, 582)">
          <rect x="0" y="0" width="52" height="32" rx="6" fill="#12202C" stroke="#5CE8FF" stroke-width="2.5"/>
          <path d="M13 6 L20 8.8 L19 16 C18.2 19.5 13 23 13 23 C13 23 7.8 19.5 7 16 L6 8.8 Z" fill="#5CE8FF" stroke="#0C141C" stroke-width="1.4"/>
          <text x="26" y="21" font-family="Liberation Sans, sans-serif" font-size="14" font-weight="900" fill="#E8FAFF">¼</text>
        </g>
      </svg>

      <!-- Two Real 3D Soulfire Blazes channeling the shield -->
      <img src="{blaze_uri}" style="position:absolute; left:52px; top:270px; width:168px; height:auto; z-index:10;" alt="Soulfire Blaze" />
      <img src="{blaze_uri}" style="position:absolute; left:382px; top:215px; width:152px; height:auto; z-index:10;" alt="Soulfire Blaze" />

      <!-- 3D Wither Captain in Summoning Pose raising Stone Sword -->
      <img src="{summon_uri}" style="position:absolute; left:108px; bottom:185px; width:400px; height:auto; z-index:12;" alt="Summoning" />

      <!-- TUNIC p.37 Signature 3 Stacked Printed Callout Boxes (SGA headers, crisp 16x icons, tight layout!) -->
      <div class="p37-col">
        <!-- Box 1: SOULFIRE BLAZE + 1/4 DMG shield -->
        <div class="p37-box">
          <div class="p37-head">
            {sga_h1}
            <span style="font-size:18px; font-weight:900; color:#5CE8FF;">×1–3</span>
          </div>
          <div class="p37-body">
            <div style="display:flex; align-items:center; justify-content:space-around; width:100%;">
              <img src="{blaze_uri}" style="width:82px; height:auto;" alt="Blaze" />
              <span style="font-size:24px; font-weight:900; color:#5CE8FF;">&#10140;</span>
              <div style="display:flex; flex-direction:column; align-items:center; gap:5px; background:#142533; border:2.5px solid #5CE8FF; border-radius:8px; padding:8px 14px;">
                <svg width="26" height="30" viewBox="0 0 16 18"><path d="M8 1 L14.5 3.8 L13.5 10.5 C12.8 14 8 17 8 17 C8 17 3.2 14 2.5 10.5 L1.5 3.8 Z" fill="#5CE8FF" stroke="#0C141C" stroke-width="1.5"/></svg>
                <span style="font-size:18px; font-weight:900; color:#E8FAFF;">¼ DMG</span>
              </div>
            </div>
          </div>
        </div>

        <!-- Box 2: SOULFIRE LAVA (bucketable!) + Real Minecraft Soul Fire flame negates Totem of Undying! -->
        <div class="p37-box">
          <div class="p37-head">
            {sga_h2}
            <img class="px-item" src="{soul_fire_uri}" style="width:22px; height:22px;" alt="Soul Fire" />
          </div>
          <div class="p37-body" style="gap:12px;">
            <!-- Real 16x Soulfire Lava tile + Empty Bucket -> Soulfire Lava Bucket -->
            <div style="display:flex; align-items:center; justify-content:center; gap:10px; width:100%;">
              <img class="px-item" src="{soul_lava_uri}" style="width:44px; height:44px; border:2.5px solid #5CE8FF; border-radius:4px;" alt="Soulfire Lava" />
              <span style="font-size:20px; font-weight:900; color:#5CE8FF;">+</span>
              <img class="px-item" src="{bucket_uri}" style="width:44px; height:44px;" alt="Bucket" />
              <span style="font-size:20px; font-weight:900; color:#5CE8FF;">&#10140;</span>
              <img class="px-item" src="{soul_bucket_uri}" style="width:46px; height:46px;" alt="Soulfire Lava Bucket" />
            </div>
            <!-- Real Minecraft Soul Fire flame -> crossed-out Totem of Undying! -->
            <div style="width:100%; border-top:2px solid #2F3E4E; padding-top:12px; display:flex; flex-direction:column; align-items:center; gap:7px;">
              <div style="display:flex; align-items:center; gap:14px;">
                <img class="px-item" src="{soul_fire_uri}" style="width:48px; height:48px;" alt="Soul Fire" />
                <span style="font-size:22px; font-weight:900; color:#FF7666;">&#10140;</span>
                <div style="position:relative; width:50px; height:50px; display:flex; align-items:center; justify-content:center;">
                  <img class="px-item" src="{totem_uri}" style="width:46px; height:46px; opacity:0.88;" alt="Totem of Undying" />
                  <svg style="position:absolute; inset:0; width:50px; height:50px;" viewBox="0 0 46 46">
                    <line x1="6" y1="6" x2="40" y2="40" stroke="#101218" stroke-width="8" stroke-linecap="round"/>
                    <line x1="40" y1="6" x2="6" y2="40" stroke="#101218" stroke-width="8" stroke-linecap="round"/>
                    <line x1="6" y1="6" x2="40" y2="40" stroke="#F04A4A" stroke-width="4.5" stroke-linecap="round"/>
                    <line x1="40" y1="6" x2="6" y2="40" stroke="#F04A4A" stroke-width="4.5" stroke-linecap="round"/>
                  </svg>
                </div>
              </div>
              {sga_nototem}
            </div>
          </div>
        </div>

        <!-- Box 3: TROPHIES (4x Nether Star Shard -> Nether Star; Captain's Helm -> Soulguard!) -->
        <div class="p37-box">
          <div class="p37-head">
            {sga_h3}
            <img class="px-item" src="{nether_star_uri}" style="width:22px; height:22px;" alt="Nether Star" />
          </div>
          <div class="p37-body" style="gap:12px;">
            <!-- 4x Nether Star Shard -> Nether Star -->
            <div style="display:flex; align-items:center; justify-content:center; gap:10px; width:100%;">
              <div style="display:flex; align-items:center; gap:5px; background:#141C26; border:2px solid #4A5E70; border-radius:6px; padding:4px 8px;">
                <img class="px-item" src="{shard_uri}" style="width:44px; height:44px;" alt="Nether Star Shard" />
                <span style="font-size:20px; font-weight:900; color:#EEF6FF;">&times;4</span>
              </div>
              <span style="font-size:22px; font-weight:900; color:#5CE8FF;">&#10140;</span>
              <img class="px-item" src="{nether_star_uri}" style="width:50px; height:50px;" alt="Nether Star" />
            </div>
            <!-- Captain's Helm -> Soulguard (Real Soul Fire + Totem ✓) -->
            <div style="width:100%; border-top:2px solid #2F3E4E; padding-top:12px; display:flex; flex-direction:column; align-items:center; gap:7px;">
              <div style="display:flex; align-items:center; justify-content:center; gap:10px;">
                <div style="background:#2A1F3E; border:2.5px solid #A876F5; border-radius:8px; padding:4px;">
                  <img class="px-item" src="{helm_uri}" style="width:44px; height:44px;" alt="Captain's Helm" />
                </div>
                <span style="font-size:22px; font-weight:900; color:#5CE8FF;">&#10140;</span>
                <div style="display:flex; align-items:center; gap:6px; background:#142A36; border:2.5px solid #5CE8FF; border-radius:8px; padding:5px 9px;">
                  <img class="px-item" src="{soul_fire_uri}" style="width:30px; height:30px;" alt="Soul Fire" />
                  <img class="px-item" src="{totem_uri}" style="width:30px; height:30px;" alt="Totem works" />
                  <span style="font-size:20px; font-weight:900; color:#7AF0B8;">&#10003;</span>
                </div>
              </div>
              {sga_soulguard}
            </div>
          </div>
        </div>
      </div>

      <!-- Diagonal Corner Page Triangle 37 -->
      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="96,0 96,96 0,96" fill="#9AA4B0" stroke="#181C24" stroke-width="3"/>
        <text x="66" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#181C24" stroke-width="5" paint-order="stroke">37</text>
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


def render_wither_captain_poster(out_png: Path) -> Path:
    tunic_dir = REPO / "build/posters/renders_tunic"
    renders = {k: tunic_dir / f"{k}.png" for k in ("wither_captain_hero", "wither_captain_summon", "soulfire_blaze")}

    html = build_wither_captain_html(renders)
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
        print(f"Rendered Wither Captain spread: {out_png} ({im.size[0]}x{im.size[1]})")
    return out_png


if __name__ == "__main__":
    render_wither_captain_poster(REPO / "build/posters/wither_captain_poster.png")
