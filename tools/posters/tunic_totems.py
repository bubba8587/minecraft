#!/usr/bin/env python3
"""Generate an authentic TUNIC p.17 (Treasures & Tools) 2-page spread for Bubba's Totems & Artifacts (p.20–21):
  - Page 20: Magenta ribbon + crisp 2-column TUNIC p.17 square-icon catalog of all 12 Totems & Artifacts
    with SGA names and pure visual effect cues (zero English prose).
  - Page 21: Real 3D sculpted Totem Statues (Warding, Growth, North Wind) + Real 3D Vanilla Beacon +
    Relic Map Shreds & Chisel Vault unlocking!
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

TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"


def _block_tex_uri(path: str) -> str:
    im = vanilla_jar.open_image(path).convert("RGBA").crop((0, 0, 16, 16))
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def build_totems_html() -> str:
    # Real 3D rendered Totem Statues & Beacon
    st_ward = _b64_png(REPO / "build/posters/renders_tunic/statue_warding.png")
    st_grow = _b64_png(REPO / "build/posters/renders_tunic/statue_growth.png")
    st_wind = _b64_png(REPO / "build/posters/renders_tunic/statue_north_wind.png")
    beacon_3d = _b64_png(REPO / "build/posters/blocks_tunic/beacon.png")
    chest_3d = _b64_png(REPO / "build/posters/blocks_tunic/chest.png")

    # 16x Totem & Artifact item sprites
    T = {
        "warding": _b64_png(TA_TEX / "totem_of_warding.png"),
        "keeping": _b64_png(TA_TEX / "totem_of_keeping.png"),
        "gathering": _b64_png(TA_TEX / "totem_of_gathering.png"),
        "fortification": _b64_png(TA_TEX / "totem_of_fortification.png"),
        "growth": _b64_png(TA_TEX / "totem_of_growth.png"),
        "herding": _b64_png(TA_TEX / "totem_of_herding.png"),
        "seeking": _b64_png(TA_TEX / "totem_of_seeking_04.png"),
        "clear_skies": _b64_png(TA_TEX / "totem_of_clear_skies.png"),
        "north_wind": _b64_png(TA_TEX / "totem_of_north_wind.png"),
        "beginning": _b64_png(TA_TEX / "totem_of_the_beginning.png"),
        "end": _b64_png(TA_TEX / "totem_of_the_end.png"),
        "grave": _b64_png(TA_TEX / "grave_talisman_glow_3.png"),
        "chisel": _b64_png(TA_TEX / "chisel.png"),
        "shred4": _b64_png(TA_TEX / "relic_map_shred_4.png"),
        "shred9": _b64_png(TA_TEX / "relic_map_shred_9.png"),
        "map_whole": _b64_png(TA_TEX / "relic_map_shred_whole.png"),
    }

    # 16x Vanilla visual cue icons
    V = {
        "hopper": _vanilla_item_uri("hopper"),
        "tnt": _block_tex_uri("textures/block/tnt_side.png"),
        "wheat": _vanilla_item_uri("wheat"),
        "seeds": _vanilla_item_uri("wheat_seeds"),
        "lead": _vanilla_item_uri("lead"),
        "compass": _vanilla_item_uri("compass_16"),
        "elytra": _vanilla_item_uri("elytra"),
        "pearl": _vanilla_item_uri("ender_pearl"),
        "sapling": _block_tex_uri("textures/block/oak_sapling.png"),
        "bone": _vanilla_item_uri("bone"),
        "sword": _vanilla_item_uri("diamond_sword"),
        "diamond": _vanilla_item_uri("diamond"),
        "book": _vanilla_item_uri("enchanted_book"),
        "flesh": _vanilla_item_uri("rotten_flesh"),
        "grass": _block_tex_uri("textures/block/grass_block_side.png"),
        "bricks": _block_tex_uri("textures/block/stone_bricks.png"),
    }

    # SGA labels for the 12 catalog entries + right page headers
    def sga(txt: str, col=(34, 28, 44), sc=2) -> str:
        return _sga_img_tag(txt, col, scale=sc, opacity=0.92)

    sga_statues = sga("TOTEM STATUES", (255, 255, 255), 3)
    sga_beacon = sga("BEACON POWER", (255, 255, 255), 3)
    sga_vaults = sga("RELIC VAULTS", (255, 255, 255), 3)

    # Helper for one TUNIC p.17 square-icon catalog row
    def row(icon_uri: str, label: str, cue_html: str) -> str:
        return f"""
        <div class="cat-row">
          <div class="cat-icon-box">
            <img class="px-item" src="{icon_uri}" style="width:72px; height:72px;" alt="{label}" />
          </div>
          <div class="cat-info">
            {sga(label, (32, 26, 46), 3)}
            <div class="cat-cue">{cue_html}</div>
          </div>
        </div>
        """

    # Column 1 (6 totems)
    col1 = "".join([
        row(T["warding"], "WARDING",
            f'<svg width="36" height="36" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9" fill="#52C8E8" stroke="#1E1828" stroke-width="2"/><path d="M8,8 L16,16 M16,8 L8,16" stroke="#1E1828" stroke-width="2.4"/></svg>'
            f'<span class="cue-arr">&#8592;&#8594;</span>'
            f'<img class="px-item" src="{V["flesh"]}" width="38" height="38" />'),
        row(T["keeping"], "KEEPING",
            f'<img class="blk" src="{chest_3d}" style="width:44px;height:44px;" />'
            f'<span class="cue-arr">&#10140;</span>'
            f'<span class="ok-chip">&#10003;</span>'),
        row(T["gathering"], "GATHERING",
            f'<svg width="42" height="32" viewBox="0 0 30 24"><path d="M4,12 L22,12 M16,6 L23,12 L16,18" fill="none" stroke="#6E3AA8" stroke-width="3.2" stroke-linecap="round"/></svg>'
            f'<img class="px-item" src="{V["hopper"]}" width="40" height="40" />'),
        row(T["fortification"], "FORTIFY",
            f'<img class="px-item" src="{V["tnt"]}" width="38" height="38" />'
            f'<span class="cue-arr">&#10140;</span>'
            f'<img class="px-item" src="{V["bricks"]}" width="38" height="38" />'
            f'<span class="ok-chip">&#10003;</span>'),
        row(T["growth"], "GROWTH",
            f'<img class="px-item" src="{V["seeds"]}" width="38" height="38" />'
            f'<span class="cue-arr">&#10140;</span>'
            f'<img class="px-item" src="{V["wheat"]}" width="40" height="40" />'),
        row(T["herding"], "HERDING",
            f'<img class="px-item" src="{V["wheat"]}" width="38" height="38" />'
            f'<span class="cue-arr">+</span>'
            f'<img class="px-item" src="{V["lead"]}" width="38" height="38" />'),
    ])

    # Column 2 (6 totems & artifacts)
    col2 = "".join([
        row(T["seeking"], "SEEKING",
            f'<img class="px-item" src="{V["compass"]}" width="38" height="38" />'
            f'<span class="cue-arr">&#10140;</span>'
            f'<svg width="34" height="34" viewBox="0 0 24 24"><polygon points="12,2 15,9 22,12 15,15 12,22 9,15 2,12 9,9" fill="#E8A830" stroke="#1E1828" stroke-width="2"/></svg>'),
        row(T["clear_skies"], "CLEAR SKIES",
            f'<svg width="38" height="36" viewBox="0 0 28 26"><circle cx="14" cy="13" r="6" fill="#F2C830" stroke="#1E1828" stroke-width="2"/><g stroke="#E88820" stroke-width="2.2" stroke-linecap="round"><line x1="14" y1="2" x2="14" y2="5"/><line x1="14" y1="21" x2="14" y2="24"/><line x1="3" y1="13" x2="6" y2="13"/><line x1="22" y1="13" x2="25" y2="13"/></g></svg>'
            f'<span class="cue-arr">/</span>'
            f'<svg width="30" height="36" viewBox="0 0 22 26"><polygon points="13,1 4,14 11,14 8,25 18,11 11,11" fill="#52D8F8" stroke="#1E1828" stroke-width="1.8"/></svg>'),
        row(T["north_wind"], "NORTH WIND",
            f'<img class="px-item" src="{V["elytra"]}" width="40" height="40" />'
            f'<span class="cue-arr">&#10140;</span>'
            f'<svg width="42" height="30" viewBox="0 0 30 22"><path d="M3,8 Q14,3 25,8 M5,15 Q16,11 27,15" fill="none" stroke="#48A8C8" stroke-width="3.2" stroke-linecap="round"/></svg>'),
        row(T["beginning"], "BEGINNING",
            f'<svg width="36" height="36" viewBox="0 0 26 26"><path d="M19,7 A8,8 0 1,0 21,15" fill="none" stroke="#368A56" stroke-width="3.2" stroke-linecap="round"/><polygon points="21,3 22,10 15,8" fill="#368A56"/></svg>'
            f'<img class="px-item" src="{V["grass"]}" width="38" height="38" />'),
        row(T["end"], "OF THE END",
            f'<img class="px-item" src="{V["pearl"]}" width="38" height="38" />'
            f'<span class="cue-arr">&#10140;</span>'
            f'<svg width="40" height="30" viewBox="0 0 28 22"><circle cx="6" cy="11" r="4" fill="#9A4EC4"/><path d="M11,11 L24,11" stroke="#9A4EC4" stroke-width="2.8" stroke-dasharray="4 3"/><circle cx="24" cy="11" r="3" fill="#D898FF"/></svg>'),
        row(T["grave"], "GRAVE SENSE",
            f'<img class="px-item" src="{V["bone"]}" width="38" height="38" />'
            f'<span class="cue-arr">&#10140;</span>'
            f'<svg width="36" height="36" viewBox="0 0 26 26"><circle cx="13" cy="13" r="6" fill="#4AE8B8" stroke="#1E1828" stroke-width="2"/><circle cx="13" cy="13" r="10" fill="none" stroke="#4AE8B8" stroke-width="2.2" stroke-dasharray="3 3"/></svg>'),
    ])

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Totems &amp; Artifacts — TUNIC Treasures Spread</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1920px; height: 1240px; overflow: hidden;
    background: #14121A;
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    color: #221C2C;
    -webkit-font-smoothing: antialiased;
  }}
  .desk {{
    width: 1920px; height: 1240px; background: #14121A;
    display: flex; align-items: center; justify-content: center;
    padding: 34px 42px;
  }}
  /* Authentic TUNIC p.17 warm off-white booklet spread with cosmic purple edge trim! */
  .booklet {{
    position: relative; width: 1836px; height: 1172px;
    display: grid; grid-template-columns: 1fr 1fr;
    background: #F4F0E8; border-radius: 3px; border: 2px solid #0C0A10;
    overflow: hidden;
  }}
  .page {{
    position: relative; height: 100%; background: #F4F0E8;
    padding: 34px 42px 42px 42px;
    display: flex; flex-direction: column; overflow: hidden;
  }}
  .page-left {{ padding-right: 48px; }}
  .page-right {{ padding-left: 48px; gap: 18px; }}

  /* TUNIC p.17 signature cosmic violet/indigo edge-bleed trim bars */
  .trim-top, .trim-bot {{
    position: absolute; left: 0; right: 0; height: 18px; z-index: 20;
    background: linear-gradient(to right, #36265C, #6A4498 35%, #4C3882 70%, #281E4C 100%);
    border-bottom: 2px solid #1C1628;
  }}
  .trim-top {{ top: 0; }}
  .trim-bot {{ bottom: 0; border-bottom: none; border-top: 2px solid #1C1628; }}

  .gutter-shadow {{
    position: absolute; top: 0; bottom: 0; left: 50%; width: 52px;
    transform: translateX(-50%);
    background: linear-gradient(to right, transparent, rgba(24,18,40,0.09) 30%, rgba(16,12,28,0.34) 50%, rgba(24,18,40,0.09) 70%, transparent);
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

  /* TUNIC p.17 2-column square-icon catalog */
  .cat-grid {{
    position: relative; z-index: 10;
    display: grid; grid-template-columns: 1fr 1fr; gap: 18px;
    margin-top: 14px; flex: 1;
  }}
  .cat-col {{
    display: flex; flex-direction: column; justify-content: space-between;
    border-left: 3px solid #221C2C;
  }}
  .cat-row {{
    display: flex; align-items: center; gap: 14px;
    padding: 8px 12px 8px 0;
    border-bottom: 2.5px solid #221C2C;
    background: #FAF6EE;
    flex: 1;
  }}
  .cat-row:nth-child(even) {{ background: #F1ECE1; }}
  .cat-row:first-child {{ border-top: 2.5px solid #221C2C; }}
  .cat-icon-box {{
    width: 98px; height: 98px; flex-shrink: 0;
    background: #FFFDF8;
    border-right: 3px solid #221C2C;
    display: flex; align-items: center; justify-content: center;
  }}
  .cat-info {{
    display: flex; flex-direction: column; gap: 12px; flex: 1;
  }}
  .cat-cue {{
    display: flex; align-items: center; gap: 10px;
  }}
  .cue-arr {{
    font-size: 26px; font-weight: 900; color: #524268;
  }}
  .ok-chip {{
    display: inline-flex; align-items: center; justify-content: center;
    background: #2E8B52; color: #FFFFFF; border: 2.5px solid #182028;
    border-radius: 6px; font-size: 22px; font-weight: 900; padding: 2px 10px;
  }}
  .no-chip {{
    display: inline-flex; align-items: center; justify-content: center;
    background: #C43A32; color: #FFFFFF; border: 2.5px solid #182028;
    border-radius: 6px; font-size: 22px; font-weight: 900; padding: 2px 10px;
  }}

  /* Right page TUNIC p.17 framed feature boxes */
  .feat-box {{
    position: relative; z-index: 10;
    background: #EAE4D6;
    border: 3px solid #221C2C;
    border-radius: 10px;
    overflow: visible;
    display: flex; flex-direction: column;
  }}
  .feat-head {{
    background: #523B78;
    border-bottom: 3px solid #221C2C;
    border-radius: 7px 7px 0 0;
    padding: 9px 18px;
    display: flex; align-items: center; justify-content: space-between;
  }}
  .feat-head.teal {{ background: #2D6878; }}
  .feat-head.gold {{ background: #8A5C28; }}
  .feat-body {{
    position: relative;
    padding: 16px 20px;
    display: flex; align-items: center; justify-content: space-around;
    flex: 1;
  }}
  .key-cap {{
    display: inline-flex; align-items: center; justify-content: center;
    background: #221C2C; color: #F8F4EC;
    border: 2px solid #100C18; border-radius: 5px;
    font-size: 14px; font-weight: 900; padding: 3px 8px;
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

    <!-- ==================== LEFT PAGE (20 — TUNIC p.17 TREASURES & TOOLS CATALOG) ==================== -->
    <div class="page page-left">
      <div class="trim-top"></div>
      <div class="trim-bot"></div>

      <!-- Signature TUNIC p.17 Magenta Folded Ribbon Banner -->
      <div style="display:flex; justify-content:center; margin-top:4px; position:relative; z-index:15;">
        <svg width="690" height="88" viewBox="0 0 690 88" xmlns="http://www.w3.org/2000/svg">
          <polygon points="14,22 72,22 72,74 14,74 32,48" fill="#8C3268" stroke="#1E1422" stroke-width="3" stroke-linejoin="round"/>
          <polygon points="676,22 618,22 618,74 676,74 658,48" fill="#8C3268" stroke="#1E1422" stroke-width="3" stroke-linejoin="round"/>
          <rect x="64" y="8" width="562" height="62" rx="8" fill="#B84B8A" stroke="#1E1422" stroke-width="3.2"/>
          <line x1="92" y1="17" x2="598" y2="17" stroke="#F0B4D8" stroke-width="1.6" opacity="0.8"/>
          <line x1="92" y1="61" x2="598" y2="61" stroke="#F0B4D8" stroke-width="1.6" opacity="0.8"/>
          <text x="345" y="51" text-anchor="middle"
                font-family="Bitstream Charter, Liberation Serif, Georgia, serif"
                font-size="38" font-weight="900" letter-spacing="3"
                fill="#FFFFFF" stroke="#1E1422" stroke-width="5" paint-order="stroke">TOTEMS &amp; ARTIFACTS</text>
        </svg>
      </div>

      <!-- Crisp 2-Column TUNIC p.17 Catalog of 12 Totems & Artifacts -->
      <div class="cat-grid">
        <div class="cat-col">{col1}</div>
        <div class="cat-col">{col2}</div>
      </div>

      <!-- Corner Page Triangle 20 -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="0,92 0,0 92,92" fill="#8C869E" stroke="#1E1422" stroke-width="3"/>
        <text x="16" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#FFFFFF" stroke="#1E1422" stroke-width="4" paint-order="stroke">20</text>
      </svg>
    </div>

    <!-- ==================== RIGHT PAGE (21 — 3D STATUES, BEACON SLOT & RELIC VAULTS) ==================== -->
    <div class="page page-right">
      <div class="trim-top"></div>
      <div class="trim-bot"></div>

      <!-- BOX 1: REAL 3D TOTEM STATUES (Shift + Right-Click -> Placeable Aura Statues!) -->
      <div class="feat-box" style="margin-top:8px; height:426px;">
        <div class="feat-head">
          {sga_statues}
          <div style="display:flex; align-items:center; gap:8px; background:rgba(16,12,26,0.38); border:2px solid rgba(255,255,255,0.28); border-radius:8px; padding:3px 10px;">
            <span class="key-cap" style="font-size:19px; padding:2px 10px;">&#8679;</span>
            <span style="color:#FFFFFF; font-size:20px; font-weight:900;">+</span>
            <svg width="26" height="32" viewBox="0 0 24 30">
              <rect x="2" y="2" width="20" height="26" rx="9" fill="#FAF7F0" stroke="#181220" stroke-width="2.2"/>
              <path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="#E892C8" stroke="#181220" stroke-width="2"/>
              <line x1="2" y1="13" x2="22" y2="13" stroke="#181220" stroke-width="2"/>
            </svg>
          </div>
        </div>
        <div class="feat-body" style="padding:10px 18px;">
          <!-- Isometric floor stage + aura rings cleanly enclosing each 2:1 stone tile! -->
          <svg style="position:absolute; inset:0; width:100%; height:100%; pointer-events:none; z-index:2;" viewBox="0 0 828 370">
            <!-- Pulsing aura rings cleanly enclosing the 2:1 plinth tiles with breathing room -->
            <ellipse cx="274" cy="284" rx="94" ry="44" fill="rgba(54,184,216,0.08)" stroke="#36B8D8" stroke-width="3.2" stroke-dasharray="9 6"/>
            <ellipse cx="482" cy="284" rx="94" ry="44" fill="rgba(76,166,76,0.08)" stroke="#4CA64C" stroke-width="3.2" stroke-dasharray="9 6"/>
            <ellipse cx="690" cy="284" rx="94" ry="44" fill="rgba(98,152,200,0.08)" stroke="#6298C8" stroke-width="3.2" stroke-dasharray="9 6"/>
            <!-- 3 exact 2:1 isometric stone tiles seated cleanly inside each aura ellipse -->
            <polygon points="204,284 274,249 344,284 274,319" fill="#D4CBB8" stroke="#221C2C" stroke-width="2.5"/>
            <polygon points="412,284 482,249 552,284 482,319" fill="#D4CBB8" stroke="#221C2C" stroke-width="2.5"/>
            <polygon points="620,284 690,249 760,284 690,319" fill="#D4CBB8" stroke="#221C2C" stroke-width="2.5"/>
          </svg>

          <!-- Item -> 3D Statue cue on far left -->
          <div style="position:relative; z-index:8; display:flex; flex-direction:column; align-items:center; gap:10px; background:#FAF7F0; border:2.5px solid #221C2C; border-radius:10px; padding:14px;">
            <img class="px-item" src="{T['warding']}" style="width:60px; height:60px;" alt="Totem" />
            <svg width="42" height="26" viewBox="0 0 36 24"><path d="M4,12 L26,12 M20,5 L28,12 L20,19" fill="none" stroke="#523B78" stroke-width="4" stroke-linecap="round"/></svg>
          </div>

          <!-- Three REAL 3D Sculpted Totem Statues seated directly on their plinth tiles! -->
          <img src="{st_ward}" style="position:relative; z-index:10; width:174px; height:auto; margin-top:6px;" alt="Warding Statue" />
          <img src="{st_grow}" style="position:relative; z-index:10; width:170px; height:auto; margin-top:6px;" alt="Growth Statue" />
          <img src="{st_wind}" style="position:relative; z-index:10; width:176px; height:auto; margin-top:6px;" alt="North Wind Statue" />
        </div>
      </div>

      <!-- BOX 2: BEACON POWER (Slot any Totem into a real 3D Beacon -> Wide Area Beam!) -->
      <div class="feat-box" style="height:294px;">
        <div class="feat-head teal">
          {sga_beacon}
          <img class="px-item" src="{T['warding']}" style="width:28px; height:28px;" alt="Totem" />
        </div>
        <div class="feat-body">
          <svg style="position:absolute; inset:0; width:100%; height:100%; pointer-events:none; z-index:2;" viewBox="0 0 828 242">
            <defs>
              <linearGradient id="beamOuter" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="#5CE8FF" stop-opacity="0"/>
                <stop offset="32%" stop-color="#5CE8FF" stop-opacity="0.45"/>
                <stop offset="100%" stop-color="#5CE8FF" stop-opacity="0.52"/>
              </linearGradient>
              <linearGradient id="beamCore" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="#E8FCFF" stop-opacity="0"/>
                <stop offset="28%" stop-color="#E8FCFF" stop-opacity="0.88"/>
                <stop offset="100%" stop-color="#FFFFFF" stop-opacity="0.95"/>
              </linearGradient>
            </defs>
            <!-- Softly top-fading cyan Beacon sky beam centered directly on the 3D Beacon -->
            <rect x="488" y="4" width="44" height="140" fill="url(#beamOuter)"/>
            <rect x="500" y="4" width="20" height="140" fill="url(#beamCore)"/>
            <!-- Wide expanding area rings clearing the bottom border cleanly -->
            <ellipse cx="510" cy="170" rx="124" ry="33" fill="rgba(45,158,184,0.08)" stroke="#2D9EB8" stroke-width="3" stroke-dasharray="10 7"/>
            <ellipse cx="510" cy="170" rx="176" ry="48" fill="none" stroke="#2D9EB8" stroke-width="2.2" stroke-dasharray="8 8" opacity="0.65"/>
          </svg>

          <!-- Totem Trio + Arrow -> 3D Beacon -> Wide Aura -->
          <div style="position:relative; z-index:8; display:flex; align-items:center; gap:14px;">
            <div style="display:flex; gap:10px; background:#FAF7F0; border:2.5px solid #221C2C; border-radius:10px; padding:12px 16px;">
              <img class="px-item" src="{T['warding']}" style="width:52px; height:52px;" />
              <img class="px-item" src="{T['gathering']}" style="width:52px; height:52px;" />
              <img class="px-item" src="{T['north_wind']}" style="width:52px; height:52px;" />
            </div>
            <svg width="64" height="32" viewBox="0 0 64 32"><path d="M4,16 L46,16 M38,6 L52,16 L38,26" fill="none" stroke="#2D6878" stroke-width="5" stroke-linecap="round"/></svg>
          </div>

          <img src="{beacon_3d}" style="position:relative; z-index:10; width:136px; height:136px; object-fit:contain; margin-top:4px;" alt="3D Beacon" />

          <!-- Expanding area badge (pure SGA, zero stray English!) -->
          <div style="position:relative; z-index:10; display:flex; flex-direction:column; align-items:center; gap:8px; background:#18303B; color:#E8FAFF; border:2.5px solid #221C2C; border-radius:10px; padding:14px 18px;">
            <svg width="50" height="36" viewBox="0 0 42 32" fill="none" stroke="#62ECFF" stroke-width="2.6">
              <ellipse cx="21" cy="18" rx="17" ry="8" stroke-dasharray="4 3"/>
              <line x1="21" y1="2" x2="21" y2="28"/>
            </svg>
            {sga("AREA", (218, 248, 255), 3)}
          </div>
        </div>
      </div>

      <!-- BOX 3: RELIC MAPS & CHISEL VAULT UNLOCKING -->
      <div class="feat-box" style="flex:1; margin-bottom:26px;">
        <div class="feat-head gold">
          {sga_vaults}
          <img class="px-item" src="{T['chisel']}" style="width:28px; height:28px;" alt="Chisel" />
        </div>
        <div class="feat-body" style="justify-content:center; gap:20px; padding:16px 22px;">
          <!-- Shreds -> Whole Relic Map -->
          <div style="display:flex; align-items:center; gap:12px; background:#F4EFE4; border:2.5px solid #C8BEA8; border-radius:12px; padding:14px 16px;">
            <div style="display:flex; gap:8px; background:#FAF7F0; border:2.5px solid #221C2C; border-radius:10px; padding:10px;">
              <img class="px-item" src="{T['shred4']}" style="width:56px; height:56px;" alt="Shred" />
              <span style="align-self:center; font-size:24px; font-weight:900; color:#3A2E22;">×4</span>
            </div>
            <svg width="44" height="28" viewBox="0 0 38 24"><path d="M2,12 L26,12 M20,5 L28,12 L20,19" fill="none" stroke="#8A5C28" stroke-width="4.2" stroke-linecap="round"/></svg>
            <img class="px-item" src="{T['map_whole']}" style="width:76px; height:76px; background:#FAF7F0; border:2.5px solid #221C2C; border-radius:10px; padding:7px;" alt="Relic Map" />
          </div>

          <div style="width:42px; height:42px; border-radius:50%; background:#8A5C28; color:#FFFDF8; border:2.5px solid #221C2C; display:flex; align-items:center; justify-content:center; font-size:28px; font-weight:900; flex-shrink:0;">+</div>

          <!-- Chisel + Vault Rune Panel -> Treasure! -->
          <div style="display:flex; align-items:center; gap:12px; background:#F4EFE4; border:2.5px solid #C8BEA8; border-radius:12px; padding:14px 16px;">
            <img class="px-item" src="{T['chisel']}" style="width:72px; height:72px; background:#FAF7F0; border:2.5px solid #221C2C; border-radius:10px; padding:7px;" alt="Chisel" />
            <svg width="44" height="28" viewBox="0 0 38 24"><path d="M2,12 L26,12 M20,5 L28,12 L20,19" fill="none" stroke="#8A5C28" stroke-width="4.2" stroke-linecap="round"/></svg>
            <div style="display:flex; align-items:center; gap:10px; background:#232030; border:3px solid #D8A838; border-radius:10px; padding:10px 16px;">
              <img class="px-item" src="{V['diamond']}" style="width:52px; height:52px;" alt="Diamonds" />
              <img class="px-item" src="{V['book']}" style="width:52px; height:52px;" alt="Enchanted book" />
              <img class="px-item" src="{T['warding']}" style="width:52px; height:52px;" alt="Sometimes a totem" />
            </div>
          </div>
        </div>
      </div>

      <!-- Corner Page Triangle 21 -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="92,92 92,0 0,92" fill="#8C869E" stroke="#1E1422" stroke-width="3"/>
        <text x="44" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#FFFFFF" stroke="#1E1422" stroke-width="4" paint-order="stroke">21</text>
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


def render_totems_poster() -> Path:
    html = build_totems_html()
    out_dir = REPO / "build/posters"
    out_dir.mkdir(parents=True, exist_ok=True)
    html_path = out_dir / "totems_artifacts_poster.html"
    png_path = out_dir / "totems_artifacts_poster.png"
    html_path.write_text(html, encoding="utf-8")

    cmd = [
        chrome(),
        "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--hide-scrollbars",
        "--force-device-scale-factor=2", "--window-size=1920,1240",
        f"--screenshot={png_path}", f"file://{html_path}",
    ]
    subprocess.run(cmd, check=True, capture_output=True)
    with Image.open(png_path) as im:
        print(f"Rendered Totems & Artifacts spread: {png_path} ({im.size[0]}x{im.size[1]})")
    return png_path


if __name__ == "__main__":
    render_totems_poster()
