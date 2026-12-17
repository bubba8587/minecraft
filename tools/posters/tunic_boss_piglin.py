#!/usr/bin/env python3
"""Generate an authentic TUNIC p.35 / p.39 style 2-page royal crimson & gold boss spread
for the Boss Piglin, featuring an ornate gold-trimmed plaque with grounded stats (p.38)
and richly illustrated, isometric-grounded, border-breaking 3-act scenes with SGA headers (p.39).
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
import guidebook as gb  # noqa: E402
from browser import chrome  # noqa: E402


def _im_to_uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _nether_portal_sprite_uri() -> str:
    """Build an unmistakable pixel-crisp 16x-tiled Obsidian + Purple Nether Portal (4x5 blocks)."""
    obs = vanilla_jar.open_image("textures/block/obsidian.png").convert("RGBA").crop((0, 0, 16, 16))
    por = vanilla_jar.open_image("textures/block/nether_portal.png").convert("RGBA").crop((0, 0, 16, 16))
    canvas = Image.new("RGBA", (64, 80), (0, 0, 0, 0))
    for gy in range(5):
        for gx in range(4):
            is_frame = gx in (0, 3) or gy in (0, 4)
            canvas.paste(obs if is_frame else por, (gx * 16, gy * 16))
    return _im_to_uri(canvas)


def _gilded_blackstone_uri() -> str:
    im = vanilla_jar.open_image("textures/block/gilded_blackstone.png").convert("RGBA").crop((0, 0, 16, 16))
    return _im_to_uri(im)


def build_boss_piglin_html(renders: dict[str, Path]) -> str:
    throne_uri = _b64_png(renders["boss_piglin_throne"])
    urge_uri = _b64_png(renders["boss_piglin_urge"])
    flee_uri = _b64_png(renders["boss_piglin_flee"])

    gold_uri = _vanilla_item_uri("gold_ingot")
    chest_uri = _vanilla_item_uri("golden_chestplate")
    helm_uri = _vanilla_item_uri("golden_helmet")
    sword_uri = _vanilla_item_uri("golden_sword")
    crossbow_uri = _vanilla_item_uri("crossbow_standby")
    snout_uri = _vanilla_item_uri("snout_armor_trim_smithing_template")
    portal_uri = _nether_portal_sprite_uri()
    pearl_uri = _vanilla_item_uri("ender_pearl")
    string_uri = _vanilla_item_uri("string")
    gilded_uri = _gilded_blackstone_uri()

    # SGA rune headers (strictly consistent: English mob title only!)
    sga_sub = _sga_img_tag("OUTPOST KING", (245, 206, 98), scale=2, opacity=0.92)
    sga_h1 = _sga_img_tag("ON THE THRONE", (250, 224, 152), scale=2, opacity=0.96)
    sga_h2 = _sga_img_tag("ESCAPE", (250, 224, 152), scale=2, opacity=0.96)
    sga_h3 = _sga_img_tag("CORNERED", (250, 224, 152), scale=2, opacity=0.96)
    sga_h4 = _sga_img_tag("ROYAL LOOT", (250, 224, 152), scale=2, opacity=0.96)
    sga_c1 = _sga_img_tag("CHEERS HIS GUARDS", (72, 42, 46), scale=2, opacity=0.86)
    sga_c2 = _sga_img_tag("LAST GUARD FALLS", (72, 42, 46), scale=2, opacity=0.86)
    sga_c3 = _sga_img_tag("BRIBE THEN SLAP", (72, 42, 46), scale=2, opacity=0.86)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Boss Piglin — TUNIC Boss Spread</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1920px; height: 1240px; overflow: hidden;
    background: #140A0D;
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    color: #28161A;
    -webkit-font-smoothing: antialiased;
  }}
  .desk {{
    width: 1920px; height: 1240px; background: #140A0D;
    display: flex; align-items: center; justify-content: center;
    padding: 34px 42px;
  }}
  /* Royal Nether Crimson & Gold TUNIC p.35 / p.39 Spread */
  .booklet {{
    position: relative; width: 1836px; height: 1172px;
    display: grid; grid-template-columns: 1fr 1fr;
    background: #220D14; border-radius: 3px; border: 2px solid #0A0406;
    overflow: hidden;
  }}
  .page {{
    position: relative; height: 100%; overflow: hidden;
    display: flex; flex-direction: column;
  }}
  .page-left {{
    background: radial-gradient(circle at 50% 52%, #441824 0%, #240D15 58%, #18080E 100%);
    padding: 34px 42px 34px 42px;
  }}
  .page-right {{
    background: radial-gradient(circle at 50% 50%, #34131E 0%, #1E0B12 62%, #15070C 100%);
    padding: 34px 40px 44px 48px;
    display: flex; flex-direction: column; justify-content: space-between; gap: 20px;
  }}

  .gutter-shadow {{
    position: absolute; top: 0; bottom: 0; left: 50%; width: 52px;
    transform: translateX(-50%);
    background: linear-gradient(to right, transparent, rgba(0,0,0,0.22) 30%, rgba(0,0,0,0.58) 50%, rgba(0,0,0,0.22) 70%, transparent);
    pointer-events: none; z-index: 40;
  }}
  .staple {{
    position: absolute; left: 50%; transform: translateX(-50%);
    width: 6px; height: 44px; border-radius: 3px;
    background: linear-gradient(to right, #8A7652, #F2E2B6 45%, #A69066 85%, #524228);
    border: 1px solid #2A2012; z-index: 45;
  }}
  .staple.top {{ top: 270px; }}
  .staple.bot {{ bottom: 270px; }}

  .corner-num {{
    position: absolute; bottom: 0; width: 96px; height: 96px; z-index: 35; pointer-events: none;
  }}
  .page-left .corner-num {{ left: 0; }}
  .page-right .corner-num {{ right: 0; }}

  .px-item {{ image-rendering: pixelated; display: block; }}

  /* TUNIC p.39 Signature Ornate Dark-Gold Warning Plaque (with grounded stats inside — no floating pills!) */
  .plaque {{
    position: relative; z-index: 20;
    margin: 6px 24px 0 24px;
    background: #1C1418;
    border: 3px solid #D8A838;
    box-shadow: inset 0 0 0 3px #1C1418, inset 0 0 0 5px #8C6622;
    padding: 16px 24px 14px 24px;
    display: flex; flex-direction: column; align-items: center; gap: 9px;
  }}
  .boss-bar {{
    width: 78%; height: 12px;
    background: #2C2014; border: 2px solid #0E0806; border-radius: 2px; overflow: hidden;
  }}
  .boss-bar-fill {{
    width: 100%; height: 100%;
    background: linear-gradient(to right, #E0A822, #FFE866);
  }}
  .plaque-stats {{
    width: 86%;
    border-top: 1.5px solid #584220;
    padding-top: 8px; margin-top: 2px;
    display: flex; align-items: center; justify-content: space-around;
    color: #F6E6BA; font-size: 18px; font-weight: 900;
  }}
  .p-stat {{
    display: flex; align-items: center; gap: 7px;
  }}

  /* Rich parchment TUNIC p.35 / p.39 panels with dark crimson header strip & isometric tile ground */
  .royal-panel {{
    position: relative;
    background: #EFE7D5;
    border: 3.5px solid #221014;
    border-radius: 10px;
    overflow: visible;
    display: flex; flex-direction: column;
  }}
  .rp-head {{
    background: #481520;
    border-bottom: 3px solid #221014;
    border-radius: 6px 6px 0 0;
    padding: 9px 16px;
    display: flex; align-items: center; justify-content: space-between;
  }}
  .rp-body {{
    position: relative;
    padding: 16px 18px 14px 18px;
    display: flex; flex-direction: column; gap: 10px;
    flex: 1;
  }}
  .bot-grid {{
    display: grid; grid-template-columns: 1.15fr 0.85fr; gap: 18px;
    margin-bottom: 22px;
  }}

  .paper-grain {{
    position: absolute; inset: 0; pointer-events: none; z-index: 50;
    opacity: 0.08; mix-blend-mode: multiply;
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

    <!-- ==================== LEFT PAGE (38 — ROYAL THRONE PLATE) ==================== -->
    <div class="page page-left">
      <div class="plaque">
        <!-- Gold Crown Crest perched on top border (TUNIC p.39 fox-skull crest motif!) -->
        <svg style="position:absolute; top:-22px; left:50%; transform:translateX(-50%);" width="60" height="36" viewBox="0 0 60 36">
          <polygon points="6,30 4,10 18,18 30,4 42,18 56,10 54,30" fill="#F2C238" stroke="#180C0E" stroke-width="3" stroke-linejoin="round"/>
          <circle cx="30" cy="20" r="4" fill="#C42830"/>
        </svg>
        <div style="font-family:'Bitstream Charter',Georgia,serif; font-size:40px; font-weight:900; letter-spacing:0.06em; color:#F8E6B4; margin-top:4px;">
          BOSS PIGLIN
        </div>
        <div class="boss-bar"><div class="boss-bar-fill"></div></div>
        {sga_sub}
        <div class="plaque-stats">
          <div class="p-stat">
            <svg width="20" height="20" viewBox="0 0 24 24"><path d="M12 21s-7.5-4.7-9.6-9.2C.9 8.6 3.1 5 6.8 5c2.1 0 3.8 1.2 5.2 2.9C13.4 6.2 15.1 5 17.2 5c3.7 0 5.9 3.6 4.4 6.8C19.5 16.3 12 21 12 21z" fill="#E0483E" stroke="#12080A" stroke-width="1.8"/></svg>
            <span>×35</span>
          </div>
          <div class="p-stat">
            <img class="px-item" src="{helm_uri}" style="width:24px; height:24px;" alt="Gold Armor" />
            <span style="color:#F6CE58;">FULL GOLD</span>
          </div>
          <div class="p-stat">
            <img class="px-item" src="{gold_uri}" style="width:24px; height:24px;" alt="Gold" />
            <span>×2–5</span>
          </div>
        </div>
      </div>

      <!-- Illustrated Crimson & Gilded Blackstone Throne Stage -->
      <div style="position:relative; flex:1; display:flex; align-items:center; justify-content:center;">
        <svg style="position:absolute; inset:0; width:100%; height:100%; z-index:4;" viewBox="0 0 834 860" xmlns="http://www.w3.org/2000/svg">
          <!-- Royal sunburst rays behind throne -->
          <g fill="#5C1D2A" opacity="0.45">
            <polygon points="417,410 110,120 220,75"/>
            <polygon points="417,410 340,35 494,35"/>
            <polygon points="417,410 614,75 724,120"/>
            <polygon points="417,410 795,280 815,410"/>
            <polygon points="417,410 19,410 39,280"/>
          </g>
          <!-- Illustrated Gilded Blackstone & Crimson Cushion Throne Backrest -->
          <polygon points="236,155 598,155 598,555 236,555" fill="#2B2430" stroke="#D8A838" stroke-width="4"/>
          <polygon points="262,182 572,182 572,525 262,525" fill="#6E1824" stroke="#A67C28" stroke-width="2.5"/>
          <!-- Throne base plinth -->
          <polygon points="417,548 715,672 417,788 119,672" fill="#2A2230" stroke="#D8A838" stroke-width="3.5"/>
          <polygon points="417,568 668,672 417,766 166,672" fill="#8C1D2C" stroke="#F2C238" stroke-width="2" stroke-dasharray="8,5"/>
        </svg>

        <!-- HUGE Flat-Printed 3D Seated Armored Boss Piglin -->
        <img src="{throne_uri}" style="position:relative; width:510px; height:auto; z-index:12; margin-top:26px;" alt="Boss Piglin on Throne" />
      </div>

      <!-- Diagonal Corner Page Triangle 38 -->
      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="0,0 96,96 0,96" fill="#C8A86E" stroke="#221216" stroke-width="3"/>
        <text x="30" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#221216" stroke-width="5" paint-order="stroke">38</text>
      </svg>
    </div>

    <!-- ==================== RIGHT PAGE (39 — RICH 3-ACT STORY + ROYAL LOOT) ==================== -->
    <div class="page page-right">

      <!-- ACT 1 (WIDE TOP): ON THE THRONE — Seated on Gilded Blackstone cheering Piglin guards! -->
      <div class="royal-panel" style="min-height:310px;">
        <div class="rp-head">
          {sga_h1}
          <img class="px-item" src="{gilded_uri}" style="width:24px; height:24px; border:1.5px solid #D8A838;" alt="Gilded Blackstone" />
        </div>
        <div class="rp-body" style="padding-right:255px; justify-content:center;">
          <!-- Subtle isometric Bastion floor lines -->
          <svg style="position:absolute; inset:0; width:100%; height:100%; pointer-events:none; opacity:0.22;" viewBox="0 0 820 260">
            <polygon points="40,210 240,140 520,200 320,255" fill="#C8B48E" stroke="#5A3A28" stroke-width="2"/>
            <!-- Loud cheer / command shout rays from Boss toward guards! -->
            <line x1="510" y1="88" x2="435" y2="66" stroke="#8C222A" stroke-width="4" stroke-linecap="round"/>
            <line x1="505" y1="118" x2="425" y2="118" stroke="#8C222A" stroke-width="4" stroke-linecap="round"/>
            <line x1="510" y1="148" x2="435" y2="170" stroke="#8C222A" stroke-width="4" stroke-linecap="round"/>
          </svg>
          <!-- Visual sequence: Boss cheers -> Guards rush with Gold Sword & Crossbow! -->
          <div style="position:relative; z-index:4; display:flex; align-items:center; gap:18px; margin-bottom:6px;">
            <div style="display:flex; flex-direction:column; align-items:center; gap:6px; background:#E2D5BC; border:2.5px solid #8C6622; border-radius:10px; padding:12px 16px;">
              <div style="display:flex; gap:10px;">
                <img class="px-item" src="{sword_uri}" style="width:52px; height:52px;" alt="Golden Sword" />
                <img class="px-item" src="{crossbow_uri}" style="width:52px; height:52px;" alt="Crossbow" />
              </div>
            </div>
            <!-- Animated-style command waves pointing to guards -->
            <svg width="86" height="44" viewBox="0 0 86 44">
              <path d="M78,22 L14,22 M26,10 L10,22 L26,34" fill="none" stroke="#8C222A" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>
              <path d="M58,8 Q66,22 58,36" fill="none" stroke="#D89A28" stroke-width="4" stroke-linecap="round"/>
              <path d="M70,4 Q80,22 70,40" fill="none" stroke="#D89A28" stroke-width="4" stroke-linecap="round"/>
            </svg>
            <!-- Miniature isometric Gilded Blackstone throne seat indicator -->
            <div style="display:flex; flex-direction:column; align-items:center; gap:4px; background:#2B222E; border:2.5px solid #D8A838; border-radius:10px; padding:10px 14px;">
              <img class="px-item" src="{gilded_uri}" style="width:48px; height:48px;" alt="Throne" />
            </div>
          </div>
          <div style="position:relative; z-index:4;">{sga_c1}</div>
        </div>
        <!-- Border-breaking 3D Urging Boss Piglin perched above Gilded Throne -->
        <img src="{urge_uri}" style="position:absolute; right:-18px; top:14px; width:292px; height:auto; z-index:18;" alt="Urging Boss Piglin" />
      </div>

      <!-- ACT 2 (WIDE MID): ESCAPE — Guards beaten / threatened -> Sprints into REAL Obsidian Nether Portal! -->
      <div class="royal-panel" style="min-height:326px;">
        <div class="rp-head">
          {sga_h2}
          <img class="px-item" src="{crossbow_uri}" style="width:24px; height:24px;" alt="Guards" />
        </div>
        <div class="rp-body" style="padding-left:272px; justify-content:center;">
          <!-- Bastion floor tile perspective -->
          <svg style="position:absolute; inset:0; width:100%; height:100%; pointer-events:none; opacity:0.22;" viewBox="0 0 820 270">
            <polygon points="180,230 340,175 790,175 640,248" fill="#C8B48E" stroke="#5A3A28" stroke-width="2"/>
          </svg>
          <div style="position:relative; z-index:4; display:flex; align-items:center; justify-content:space-between; gap:14px;">
            <!-- Dashed panic sprint trail with exclamation cue -->
            <div style="display:flex; flex-direction:column; align-items:center; gap:8px; flex:1;">
              <div style="display:inline-flex; align-items:center; gap:8px; background:#481520; color:#FFE27A; border:2.5px solid #221014; border-radius:8px; padding:4px 14px; font-size:24px; font-weight:900;">
                <img class="px-item" src="{sword_uri}" style="width:30px; height:30px;" alt="Guards" />
                <img class="px-item" src="{crossbow_uri}" style="width:30px; height:30px;" alt="Guards" />
                <span style="color:#FF6A5A;">✕</span>
              </div>
              <svg width="260" height="44" viewBox="0 0 260 44">
                <path d="M8,22 L232,22" fill="none" stroke="#8C222A" stroke-width="6" stroke-linecap="round" stroke-dasharray="14,10"/>
                <polygon points="222,8 250,22 222,36" fill="#8C222A"/>
              </svg>
              {sga_c2}
            </div>
            <!-- REAL 16x-tiled Obsidian + Swirling Purple Nether Portal (zero "smartphone"!) -->
            <div style="position:relative; padding:6px; background:#2B222E; border:3px solid #120B18; border-radius:6px;">
              <img class="px-item" src="{portal_uri}" style="width:144px; height:180px;" alt="Nether Portal" />
            </div>
          </div>
        </div>
        <!-- Border-breaking 3D Fleeing Boss Piglin -->
        <img src="{flee_uri}" style="position:absolute; left:-24px; top:16px; width:292px; height:auto; z-index:18;" alt="Fleeing Boss Piglin" />
      </div>

      <!-- ACT 3 (SPLIT BOTTOM): CORNERED (Gold Bribe -> 2nd time Slap!) + ROYAL LOOT -->
      <div class="bot-grid">
        <!-- Left Bottom: Cornered Bribe -> Slap -->
        <div class="royal-panel">
          <div class="rp-head">
            {sga_h3}
            <img class="px-item" src="{pearl_uri}" style="width:22px; height:22px;" alt="Barter" />
          </div>
          <div class="rp-body" style="align-items:center; justify-content:center; gap:12px;">
            <div style="display:flex; align-items:center; justify-content:center; gap:14px; width:100%;">
              <!-- Step 1: 1st time throws Gold Ingot -->
              <div style="display:flex; flex-direction:column; align-items:center; gap:4px; background:#E2D5BC; border:2.5px solid #8C6622; border-radius:10px; padding:10px 14px;">
                <span style="font-size:17px; font-weight:900; color:#6E1824;">1st</span>
                <div style="display:flex; gap:4px;">
                  <img class="px-item" src="{pearl_uri}" style="width:40px; height:40px;" alt="Barter roll" />
                  <img class="px-item" src="{string_uri}" style="width:40px; height:40px;" alt="Barter roll" />
                </div>
              </div>
              <svg width="42" height="26" viewBox="0 0 42 26"><path d="M2,13 L30,13 M22,5 L34,13 L22,21" fill="none" stroke="#8C222A" stroke-width="4.5" stroke-linecap="round"/></svg>
              <!-- Step 2: 2nd time swings back! -->
              <div style="display:flex; flex-direction:column; align-items:center; gap:4px; background:#E2D5BC; border:2.5px solid #8C222A; border-radius:10px; padding:10px 14px;">
                <span style="font-size:17px; font-weight:900; color:#8C222A;">2nd+</span>
                <svg width="52" height="52" viewBox="0 0 46 46">
                  <polygon points="23,2 28,14 41,10 33,21 44,30 30,31 32,44 22,34 12,42 15,29 3,26 14,19 9,7 20,14"
                           fill="#FFE27A" stroke="#28161A" stroke-width="2.6" stroke-linejoin="round"/>
                  <polygon points="23,11 26,19 34,18 28,24 32,31 24,28 18,33 19,25 12,22 19,19"
                           fill="#E04832"/>
                </svg>
              </div>
            </div>
            {sga_c3}
          </div>
        </div>

        <!-- Right Bottom: Royal Drops on crimson cushion -->
        <div class="royal-panel">
          <div class="rp-head">
            {sga_h4}
            <img class="px-item" src="{snout_uri}" style="width:22px; height:22px;" alt="Snout Trim" />
          </div>
          <div class="rp-body" style="align-items:center; justify-content:center;">
            <div style="display:flex; align-items:center; justify-content:space-around; width:100%; background:#5C1824; border:3px solid #D8A838; border-radius:10px; padding:18px 12px;">
              <img class="px-item" src="{chest_uri}" style="width:62px; height:62px;" alt="Gold Armor" />
              <img class="px-item" src="{gold_uri}" style="width:62px; height:62px;" alt="Gold" />
              <img class="px-item" src="{snout_uri}" style="width:62px; height:62px;" alt="Snout Trim" />
            </div>
          </div>
        </div>
      </div>

      <!-- Diagonal Corner Page Triangle 39 -->
      <svg class="corner-num" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">
        <polygon points="96,0 96,96 0,96" fill="#C8A86E" stroke="#221216" stroke-width="3"/>
        <text x="66" y="80" text-anchor="middle"
              font-family="Liberation Sans, sans-serif" font-size="34" font-weight="900"
              fill="#FFFFFF" stroke="#221216" stroke-width="5" paint-order="stroke">39</text>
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
  {gb.note("the other boss: " + gb.page_ref("wither_captain"), 70, 232, size=27, rotate=-3, ink=gb.GEL)}
  {gb.note("hit him while his guards live: he fights ~10 s, then sits back down", 986, 362, size=27, rotate=-1.5, ink=gb.GEL)}
  {gb.note("too fat for the stair tunnel!! he gets stuck &amp; gives up on the portal", 986, 796, size=27, rotate=-1.5, ink=gb.GEL)}
  {gb.note("only bribes once. then: slaps", 990, 1108, size=24, rotate=-1.5, ink=gb.GEL)}
  {gb.note("armour ~1 in 2, snout trim ~1 in 3", 1462, 1108, size=24, rotate=-1.5, ink=gb.GEL)}
</div>
</body>
</html>
"""


def render_boss_piglin_poster(out_png: Path) -> Path:
    tunic_dir = REPO / "build/posters/renders_tunic"
    renders = {k: tunic_dir / f"{k}.png" for k in ("boss_piglin_throne", "boss_piglin_urge", "boss_piglin_flee")}

    html = build_boss_piglin_html(renders)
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
        print(f"Rendered Boss Piglin spread: {out_png} ({im.size[0]}x{im.size[1]})")
    return out_png


if __name__ == "__main__":
    render_boss_piglin_poster(REPO / "build/posters/boss_piglin_poster.png")
