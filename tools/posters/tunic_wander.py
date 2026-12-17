#!/usr/bin/env python3
"""Generate an authentic TUNIC p.48 (Fairy Spring Secret Checklist) 2-page spread
for Bubba's Wander (p.26–27):
  - Page 26: Warm cream paper + Crimson folded ribbon + 6 illustrated Wander Puzzle vignettes
    showing how spotting & fixing out-of-place natural puzzles pops out a red Wanderite!
  - Page 27: TUNIC p.48 Deep Teal & Antique-Gold Secret Checklist Table (with hand-crossed boxes
    and blue ballpoint-pen '100%') + Grounded Wanderite Trades bar for all 4 Wandering Visitors!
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
from tunic_gems import _tint_gem_uri  # noqa: E402
from browser import chrome  # noqa: E402

W_TEX = REPO / "mods/bubbas_wanderings/src/main/resources/assets/bubbas_wanderings/textures"
TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"


def _block_tex_uri(path: str) -> str:
    im = vanilla_jar.open_image(path).convert("RGBA").crop((0, 0, 16, 16))
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def build_wander_html() -> str:
    wanderite = _b64_png(W_TEX / "item/wanderite.png")
    chisel = _b64_png(TA_TEX / "chisel.png")
    gem_luck = _tint_gem_uri("gem", (92, 214, 98))

    V = {
        "spyglass": _vanilla_item_uri("spyglass"),
        "nugget": _vanilla_item_uri("gold_nugget"),
        "lantern": _vanilla_item_uri("lantern"),
        "bell": _vanilla_item_uri("bell"),
        "campfire": _vanilla_item_uri("campfire"),
        "flint": _vanilla_item_uri("flint_and_steel"),
        "mushroom": _block_tex_uri("textures/block/red_mushroom.png"),
        "lily": _block_tex_uri("textures/block/lily_pad.png"),
        "elytra": _vanilla_item_uri("elytra"),
        "sniffer": _vanilla_item_uri("sniffer_egg"),
        "horn": _vanilla_item_uri("goat_horn"),
        "disc": _vanilla_item_uri("music_disc_pigstep"),
        "trim": _vanilla_item_uri("ward_armor_trim_smithing_template"),
        "axolotl": _vanilla_item_uri("axolotl_bucket"),
        "pot": _vanilla_item_uri("flower_pot"),
        "pumpkin": _b64_png(REPO / "build/posters/blocks_tunic/carved_pumpkin_iso.png"),
        "potion": _vanilla_item_uri("potion"),
    }

    def sga(txt: str, col=(238, 206, 98), sc=2) -> str:
        return _sga_img_tag(txt, col, scale=sc, opacity=0.95)

    sga_sub = sga("SPOT AND FIX", (148, 36, 36), 3)
    sga_check_hdr = sga("SECRET SITES", (238, 206, 98), 3)
    sga_trades_hdr = sga("WANDERITE TRADES", (255, 248, 232), 2)

    # Checklist entries (TUNIC p.48 two-column gold checkbox list!)
    left_checks = [
        ("LONE BLOCK", True),
        ("DIG X", False),
        ("CAMPFIRE", True),
        ("FAIRY RING", False),
        ("STONES", False),
        ("TRILITHON", False),
        ("BOULDERS", False),
        ("LILY DIVE", False),
        ("STEPPING", False),
        ("FLOWER POT", False),
    ]
    right_checks = [
        ("PATTERN", False),
        ("RUNE WALL", False),
        ("WISHING WELL", True),
        ("FLAGPOLE", False),
        ("LOOK ARCH", False),
        ("PEDESTALS", False),
        ("MONOLITH", False),
        ("GLIDE RINGS", False),
        ("HANGING BELL", False),
    ]

    def render_check_items() -> str:
        out = []
        for label, checked in left_checks + right_checks:
            box_svg = (
                '<svg width="30" height="30" viewBox="0 0 26 26" style="flex-shrink:0;">'
                '<rect x="2" y="2" width="22" height="22" fill="rgba(12,34,42,0.35)" stroke="#E6C254" stroke-width="2.6"/>'
                + ('<path d="M5,5 L21,21 M21,5 L5,21" stroke="#F8DC78" stroke-width="3" stroke-linecap="round"/>' if checked else "")
                + "</svg>"
            )
            out.append(
                f'<div class="chk-row">{box_svg}'
                f'<div class="chk-line">{sga(label, (248, 222, 126), 2)}</div></div>'
            )
        # Slot 20 (Row 10, Right Column): iconic TUNIC p.49 ballpoint-pen "100%" scribble cleanly seated!
        out.append(
            '<div class="chk-row" style="justify-content:flex-end; padding-right:8px;">'
            '<svg width="164" height="52" viewBox="0 0 164 52">'
            '<g transform="rotate(-7 82 26)">'
            '<rect x="8" y="6" width="148" height="40" rx="18" fill="none" stroke="#8CE4FF" stroke-width="2.6" stroke-dasharray="10 5" opacity="0.82"/>'
            '<text x="82" y="36" text-anchor="middle" font-family="DejaVu Sans, sans-serif" font-size="30" font-weight="900" fill="#8CE4FF" opacity="0.95">100%</text>'
            '</g></svg></div>'
        )
        return "".join(out)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Bubba's Wander — TUNIC Secret Checklist Spread</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1920px; height: 1240px; overflow: hidden;
    background: #141214;
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    color: #261C1E;
    -webkit-font-smoothing: antialiased;
  }}
  .desk {{
    width: 1920px; height: 1240px; background: #141214;
    display: flex; align-items: center; justify-content: center;
    padding: 34px 42px;
  }}
  /* Authentic TUNIC p.48 Warm Cream + Crimson Ribbon + Deep Teal Gold Checklist Spread */
  .booklet {{
    position: relative; width: 1836px; height: 1172px;
    display: grid; grid-template-columns: 1fr 1fr;
    background: #F4EFE4; border-radius: 3px; border: 2px solid #0C0A0C;
    overflow: hidden;
  }}
  .page {{
    position: relative; height: 100%; background: #F4EFE4;
    padding: 34px 42px 38px 42px;
    display: flex; flex-direction: column; overflow: hidden;
  }}
  .page-left {{ padding-right: 48px; gap: 16px; }}
  .page-right {{ padding-left: 48px; gap: 16px; }}

  .gutter-shadow {{
    position: absolute; top: 0; bottom: 0; left: 50%; width: 52px;
    transform: translateX(-50%);
    background: linear-gradient(to right, transparent, rgba(24,18,22,0.09) 30%, rgba(16,12,18,0.34) 50%, rgba(24,18,22,0.09) 70%, transparent);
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
    position: absolute; bottom: 0; width: 92px; height: 92px; z-index: 35; pointer-events: none;
  }}
  .page-left .corner-num {{ left: 0; }}
  .page-right .corner-num {{ right: 0; }}

  .px-item {{ image-rendering: pixelated; display: block; }}
  .blk {{ display: block; object-fit: contain; }}

  /* Left-page 2x3 Puzzle Vignettes Grid */
  .vig-grid {{
    position: relative; z-index: 10;
    display: grid; grid-template-columns: 1fr 1fr; gap: 16px;
    flex: 1; margin-bottom: 12px;
  }}
  .vig-card {{
    background: #EAE2D0;
    border: 3px solid #261C1E;
    border-radius: 10px;
    overflow: hidden;
    display: flex; flex-direction: column;
  }}
  .vig-head {{
    background: #8E2A2A;
    border-bottom: 2.5px solid #261C1E;
    padding: 7px 14px;
    display: flex; align-items: center; justify-content: space-between;
  }}
  .vig-head.teal {{ background: #1D5C6B; }}
  .vig-head.moss {{ background: #366844; }}
  .vig-body {{
    flex: 1;
    padding: 12px 14px;
    display: flex; align-items: center; justify-content: space-around;
    gap: 8px;
  }}

  /* Right-page TUNIC p.48 Deep Teal & Antique-Gold Secret Checklist Panel! */
  .teal-panel {{
    position: relative; z-index: 12;
    flex: 1;
    background: #1B5A6B;
    border: 3.5px solid #122830;
    border-radius: 4px;
    padding: 24px 28px 22px 28px;
    display: flex; flex-direction: column; gap: 16px;
    box-shadow: inset 0 0 0 8px #1B5A6B, inset 0 0 0 11px #C8A240;
  }}
  .chk-grid {{
    display: grid;
    grid-template-columns: 1fr 1fr;
    grid-template-rows: repeat(10, 1fr);
    grid-auto-flow: column;
    gap: 6px 30px;
    flex: 1;
    align-items: center;
  }}
  .chk-row {{
    display: flex; align-items: center; gap: 12px;
  }}
  .chk-line {{
    flex: 1;
    border-bottom: 2.2px solid #D8B44C;
    padding-bottom: 5px;
    display: flex; align-items: center;
  }}
  .chk-line img {{
    height: 22px; width: auto; image-rendering: pixelated;
  }}

  /* Bottom Wanderite Trades Bar on Page 27 */
  .trades-box {{
    position: relative; z-index: 12;
    background: #EAE2D0;
    border: 3px solid #261C1E;
    border-radius: 10px;
    overflow: hidden;
    margin-bottom: 20px;
  }}
  .trades-head {{
    background: #8E2A2A;
    border-bottom: 2.5px solid #261C1E;
    padding: 7px 16px;
    display: flex; align-items: center; justify-content: space-between;
  }}
  .trades-body {{
    padding: 12px 20px;
    display: flex; align-items: center; justify-content: space-around; gap: 12px;
  }}
  .trade-pill {{
    display: flex; align-items: center; gap: 10px;
    background: #FAF5E8; border: 2.5px solid #261C1E; border-radius: 10px;
    padding: 8px 14px;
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

    <!-- ==================== LEFT PAGE (26 — CRIMSON RIBBON + 6 WANDER PUZZLES) ==================== -->
    <section class="page page-left">
      <!-- Signature TUNIC p.48 Deep Crimson Folded Ribbon Banner -->
      <div style="display:flex; flex-direction:column; align-items:center; gap:6px; position:relative; z-index:15;">
        <svg width="650" height="86" viewBox="0 0 650 86" xmlns="http://www.w3.org/2000/svg">
          <polygon points="14,22 72,22 72,72 14,72 32,47" fill="#6E1E1E" stroke="#1E1212" stroke-width="3" stroke-linejoin="round"/>
          <polygon points="636,22 578,22 578,72 636,72 618,47" fill="#6E1E1E" stroke="#1E1212" stroke-width="3" stroke-linejoin="round"/>
          <rect x="64" y="8" width="522" height="60" rx="8" fill="#9E2C2C" stroke="#1E1212" stroke-width="3.2"/>
          <line x1="92" y1="17" x2="558" y2="17" stroke="#F0B8A8" stroke-width="1.6" opacity="0.8"/>
          <line x1="92" y1="59" x2="558" y2="59" stroke="#F0B8A8" stroke-width="1.6" opacity="0.8"/>
          <text x="325" y="50" text-anchor="middle"
                font-family="Bitstream Charter, Liberation Serif, Georgia, serif"
                font-size="38" font-weight="900" letter-spacing="3"
                fill="#FFFDF8" stroke="#1E1212" stroke-width="5" paint-order="stroke">WANDER PUZZLES</text>
        </svg>
        {sga_sub}
      </div>

      <!-- Core Rule Strip (compact centered plaque, zero wasted dark bar width!) -->
      <div style="position:relative; z-index:12; align-self:center; display:flex; align-items:center; justify-content:center; gap:20px; background:#231E24; border:3px solid #120E12; border-radius:12px; padding:9px 34px;">
        <svg width="38" height="38" viewBox="0 0 34 34"><circle cx="17" cy="17" r="14" fill="#9E2C2C" stroke="#F4EFE4" stroke-width="2.4"/><text x="17" y="24" text-anchor="middle" font-size="22" font-weight="900" fill="#FFFDF8">?</text></svg>
        <svg width="56" height="24" viewBox="0 0 56 24"><path d="M4,12 L40,12 M32,5 L44,12 L32,19" fill="none" stroke="#E0B848" stroke-width="4.5" stroke-linecap="round"/></svg>
        <div style="display:flex; align-items:center; gap:10px; background:#3A1B20; border:2.5px solid #E85656; border-radius:8px; padding:5px 16px;">
          <img class="px-item" src="{wanderite}" style="width:44px; height:44px;" alt="Wanderite" />
          <span style="font-size:26px; font-weight:900; color:#FFE28A;">&#9834; &#9835;</span>
        </div>
      </div>

      <!-- 6 Illustrated Wander Puzzle Vignettes (2x3 — enlarged, richer TUNIC p.48 mini-scenes!) -->
      <div class="vig-grid">
        <!-- 1. Fairy Ring -->
        <div class="vig-card">
          <div class="vig-head moss">
            {sga("FAIRY RING", (255, 250, 236), 2)}
            <img class="px-item" src="{wanderite}" width="24" height="24" />
          </div>
          <div class="vig-body" style="padding:10px 16px;">
            <div style="position:relative; width:196px; height:158px; display:flex; align-items:center; justify-content:center;">
              <svg style="position:absolute; inset:0; width:100%; height:100%;" viewBox="0 0 196 158">
                <ellipse cx="98" cy="84" rx="84" ry="54" fill="#C4D4B4" stroke="#366844" stroke-width="3" stroke-dasharray="8 5"/>
                <ellipse cx="98" cy="84" rx="54" ry="34" fill="none" stroke="#76A668" stroke-width="2" stroke-dasharray="4 4"/>
                <circle cx="98" cy="84" r="19" fill="#FFFDF4" stroke="#8E2A2A" stroke-width="3"/>
                <circle cx="98" cy="84" r="7" fill="#8E2A2A"/>
              </svg>
              <img class="px-item" src="{V['mushroom']}" style="position:absolute; top:4px; left:78px; width:40px; height:40px;" />
              <img class="px-item" src="{V['mushroom']}" style="position:absolute; bottom:4px; left:78px; width:40px; height:40px;" />
              <img class="px-item" src="{V['mushroom']}" style="position:absolute; top:58px; left:4px; width:40px; height:40px;" />
              <img class="px-item" src="{V['mushroom']}" style="position:absolute; top:58px; right:4px; width:40px; height:40px;" />
            </div>
            <svg width="44" height="28" viewBox="0 0 38 24"><path d="M2,12 L26,12 M19,5 L29,12 L19,19" fill="none" stroke="#366844" stroke-width="4.5" stroke-linecap="round"/></svg>
            <img class="px-item" src="{wanderite}" style="width:62px; height:62px;" />
          </div>
        </div>

        <!-- 2. Wishing Well -->
        <div class="vig-card">
          <div class="vig-head teal">
            {sga("WISHING WELL", (255, 250, 236), 2)}
            <img class="px-item" src="{wanderite}" width="24" height="24" />
          </div>
          <div class="vig-body" style="padding:10px 16px;">
            <div style="position:relative; display:flex; flex-direction:column; align-items:center; gap:4px;">
              <img class="px-item" src="{V['nugget']}" style="width:52px; height:52px;" alt="Gold Nugget" />
              <svg width="28" height="30" viewBox="0 0 24 28"><path d="M12,2 L12,20 M6,14 L12,23 L18,14" fill="none" stroke="#1D5C6B" stroke-width="4" stroke-linecap="round"/></svg>
              <!-- Stone well basin with water ripples & wooden roof posts -->
              <svg width="144" height="72" viewBox="0 0 144 72">
                <rect x="16" y="18" width="112" height="44" rx="6" fill="#848C96" stroke="#1E1820" stroke-width="3"/>
                <line x1="16" y1="38" x2="128" y2="38" stroke="#5A606A" stroke-width="2"/>
                <line x1="52" y1="18" x2="52" y2="62" stroke="#5A606A" stroke-width="2"/>
                <line x1="92" y1="18" x2="92" y2="62" stroke="#5A606A" stroke-width="2"/>
                <ellipse cx="72" cy="22" rx="44" ry="13" fill="#42BAE2" stroke="#1E1820" stroke-width="2.6"/>
                <ellipse cx="72" cy="22" rx="22" ry="6" fill="none" stroke="#BCEEFF" stroke-width="2" stroke-dasharray="5 4"/>
              </svg>
            </div>
            <svg width="44" height="28" viewBox="0 0 38 24"><path d="M2,12 L26,12 M19,5 L29,12 L19,19" fill="none" stroke="#1D5C6B" stroke-width="4.5" stroke-linecap="round"/></svg>
            <img class="px-item" src="{wanderite}" style="width:62px; height:62px;" />
          </div>
        </div>

        <!-- 3. Look-Through Arch + Spyglass -> Wanderite! (fixed complete grammar!) -->
        <div class="vig-card">
          <div class="vig-head">
            {sga("LOOK ARCH", (255, 250, 236), 2)}
            <img class="px-item" src="{wanderite}" width="24" height="24" />
          </div>
          <div class="vig-body" style="padding:10px 14px; gap:6px;">
            <img class="px-item" src="{V['spyglass']}" style="width:54px; height:54px;" alt="Spyglass" />
            <svg width="96" height="84" viewBox="0 0 96 84">
              <!-- Ground grass + stone trilithon arch + crimson sightline beam -->
              <rect x="6" y="68" width="84" height="10" rx="3" fill="#7A9E62" stroke="#1E1820" stroke-width="2"/>
              <path d="M28,68 L28,16 L68,16 L68,68" fill="none" stroke="#686674" stroke-width="12" stroke-linejoin="round"/>
              <path d="M28,68 L28,16 L68,16 L68,68" fill="none" stroke="#1E1820" stroke-width="2.6" stroke-linejoin="round"/>
              <line x1="2" y1="42" x2="94" y2="42" stroke="#C4322C" stroke-width="3.6" stroke-dasharray="6 4"/>
            </svg>
            <img class="blk" src="{V['pumpkin']}" style="width:62px; height:62px;" alt="Far Pumpkin" />
            <svg width="36" height="24" viewBox="0 0 38 24"><path d="M2,12 L26,12 M19,5 L29,12 L19,19" fill="none" stroke="#8E2A2A" stroke-width="4.5" stroke-linecap="round"/></svg>
            <img class="px-item" src="{wanderite}" style="width:58px; height:58px;" />
          </div>
        </div>

        <!-- 4. Cold Campfire -->
        <div class="vig-card">
          <div class="vig-head">
            {sga("CAMPFIRE", (255, 250, 236), 2)}
            <img class="px-item" src="{wanderite}" width="24" height="24" />
          </div>
          <div class="vig-body" style="padding:10px 16px;">
            <div style="display:flex; align-items:center; gap:10px; background:#F6EFE0; border:2.5px solid #C2B69E; border-radius:10px; padding:12px 14px;">
              <img class="px-item" src="{V['flint']}" style="width:60px; height:60px;" alt="Flint and Steel" />
              <span style="font-size:30px; font-weight:900; color:#8E2A2A;">+</span>
              <img class="px-item" src="{V['campfire']}" style="width:68px; height:68px;" alt="Campfire" />
            </div>
            <svg width="44" height="28" viewBox="0 0 38 24"><path d="M2,12 L26,12 M19,5 L29,12 L19,19" fill="none" stroke="#8E2A2A" stroke-width="4.5" stroke-linecap="round"/></svg>
            <img class="px-item" src="{wanderite}" style="width:62px; height:62px;" />
          </div>
        </div>

        <!-- 5. Glide Rings -->
        <div class="vig-card">
          <div class="vig-head teal">
            {sga("GLIDE RINGS", (255, 250, 236), 2)}
            <img class="px-item" src="{wanderite}" width="24" height="24" />
          </div>
          <div class="vig-body" style="padding:10px 16px;">
            <img class="px-item" src="{V['elytra']}" style="width:62px; height:62px;" alt="Elytra" />
            <svg width="154" height="96" viewBox="0 0 154 96">
              <ellipse cx="48" cy="48" rx="18" ry="38" fill="none" stroke="#1E1820" stroke-width="8"/>
              <ellipse cx="48" cy="48" rx="18" ry="38" fill="none" stroke="#E4B238" stroke-width="5"/>
              <ellipse cx="106" cy="48" rx="18" ry="38" fill="none" stroke="#1E1820" stroke-width="8"/>
              <ellipse cx="106" cy="48" rx="18" ry="38" fill="none" stroke="#E4B238" stroke-width="5"/>
              <path d="M4,62 Q74,16 144,48" fill="none" stroke="#1D5C6B" stroke-width="4.8" stroke-dasharray="7 5"/>
              <polygon points="136,38 152,48 136,58" fill="#1D5C6B"/>
            </svg>
            <img class="px-item" src="{wanderite}" style="width:62px; height:62px;" />
          </div>
        </div>

        <!-- 6. Rune Monolith / Flagpole / Bell -->
        <div class="vig-card">
          <div class="vig-head moss">
            {sga("CARVE AND RING", (255, 250, 236), 2)}
            <img class="px-item" src="{wanderite}" width="24" height="24" />
          </div>
          <div class="vig-body" style="padding:10px 16px;">
            <div style="display:flex; align-items:center; gap:10px; background:#F6EFE0; border:2.5px solid #C2B69E; border-radius:10px; padding:12px 14px;">
              <img class="px-item" src="{chisel}" style="width:58px; height:58px;" alt="Chisel" />
              <img class="px-item" src="{V['lantern']}" style="width:58px; height:58px;" alt="Flagpole Lantern" />
              <img class="px-item" src="{V['bell']}" style="width:58px; height:58px;" alt="Hanging Bell" />
            </div>
            <svg width="44" height="28" viewBox="0 0 38 24"><path d="M2,12 L26,12 M19,5 L29,12 L19,19" fill="none" stroke="#366844" stroke-width="4.5" stroke-linecap="round"/></svg>
            <img class="px-item" src="{wanderite}" style="width:62px; height:62px;" />
          </div>
        </div>
      </div>

      <!-- Corner Page Triangle 26 -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="0,92 0,0 92,92" fill="#9E8E88" stroke="#1E1212" stroke-width="3"/>
        <text x="16" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#FFFFFF" stroke="#1E1212" stroke-width="4" paint-order="stroke">26</text>
      </svg>
    </section>

    <!-- ==================== RIGHT PAGE (27 — TUNIC p.49 DEEP TEAL GOLD CHECKLIST + TRADES!) ==================== -->
    <section class="page page-right">

      <!-- Authentic TUNIC p.49 Deep Teal & Gold Secret Checklist Panel with Art-Deco Corner Flourishes -->
      <div class="teal-panel">
        <!-- TUNIC p.49 Art-Deco Gold Corner Flourishes -->
        <svg style="position:absolute; inset:0; width:100%; height:100%; pointer-events:none; z-index:4;" viewBox="0 0 820 880" preserveAspectRatio="none">
          <g stroke="#E6C254" stroke-width="2.6" fill="none">
            <path d="M18,46 L18,18 L46,18 M26,46 L26,26 L46,26"/>
            <path d="M802,46 L802,18 L774,18 M794,46 L794,26 L774,26"/>
            <path d="M18,834 L18,862 L46,862 M26,834 L26,854 L46,854"/>
            <path d="M802,834 L802,862 L774,862 M794,834 L794,854 L774,854"/>
          </g>
        </svg>

        <div style="position:relative; z-index:8; display:flex; align-items:center; justify-content:space-between; border-bottom:2.8px solid #E0B848; padding-bottom:10px;">
          {sga_check_hdr}
          <span style="font-family:'Bitstream Charter',Georgia,serif; font-size:30px; font-weight:900; color:#F8DC78;">19</span>
        </div>

        <!-- Locked 10-Row x 2-Column Grid (19 checkboxes aligned row-for-row + 100% in Row 10 Right!) -->
        <div class="chk-grid" style="position:relative; z-index:8;">
          {render_check_items()}
        </div>
      </div>

      <!-- Grounded Wanderite Trades Bar (All 4 Wandering Visitors' Rare Goods!) -->
      <div class="trades-box">
        <div class="trades-head">
          {sga_trades_hdr}
          <div style="display:flex; align-items:center; gap:8px; color:#FFE28A; font-weight:900; font-size:18px;">
            <img class="px-item" src="{wanderite}" width="26" height="26" />
            <span>&times;2&ndash;6</span>
          </div>
        </div>
        <div class="trades-body">
          <div class="trade-pill">
            <img class="px-item" src="{V['disc']}" width="52" height="52" alt="Rare Music Disc" />
          </div>
          <div class="trade-pill">
            <img class="px-item" src="{V['trim']}" width="52" height="52" alt="Rare Armor Trim" />
          </div>
          <div class="trade-pill">
            <img class="px-item" src="{V['potion']}" width="48" height="48" alt="Potion of Luck" />
            <img class="px-item" src="{gem_luck}" width="44" height="44" alt="Gem" />
          </div>
          <div class="trade-pill">
            <img class="px-item" src="{V['axolotl']}" width="48" height="48" alt="Blue Axolotl" />
            <img class="px-item" src="{V['sniffer']}" width="48" height="48" alt="Sniffer Egg" />
            <img class="px-item" src="{V['horn']}" width="46" height="46" alt="Goat Horn" />
          </div>
        </div>
      </div>

      <!-- Corner Page Triangle 27 -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="92,92 92,0 0,92" fill="#9E8E88" stroke="#1E1212" stroke-width="3"/>
        <text x="44" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#FFFFFF" stroke="#1E1212" stroke-width="4" paint-order="stroke">27</text>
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


def render_wander_poster() -> Path:
    html = build_wander_html()
    out_dir = REPO / "build/posters"
    out_dir.mkdir(parents=True, exist_ok=True)
    html_path = out_dir / "wander_puzzles_poster.html"
    png_path = out_dir / "wander_puzzles_poster.png"
    html_path.write_text(html, encoding="utf-8")

    cmd = [
        chrome(),
        "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--hide-scrollbars",
        "--force-device-scale-factor=2", "--window-size=1920,1240",
        f"--screenshot={png_path}", f"file://{html_path}",
    ]
    subprocess.run(cmd, check=True, capture_output=True)
    with Image.open(png_path) as im:
        print(f"Rendered Bubba's Wander spread: {png_path} ({im.size[0]}x{im.size[1]})")
    return png_path


if __name__ == "__main__":
    render_wander_poster()
