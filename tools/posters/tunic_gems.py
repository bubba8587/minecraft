#!/usr/bin/env python3
"""Generate an authentic TUNIC p.24-25 Alchemical Shrine 2-page spread for Bubba's Infused Gems (p.22–23):
  - Page 22: Rich emerald-moss & gold alchemical plate showcasing real tinted 16x Infused Gems &
    Enchanted Gems arranged around a glowing TUNIC monolith + Armor/Weapon/Beacon socket effects.
  - Page 23: Warm parchment 3-step alchemical pipeline using real 3D vanilla stations:
    Step 1: Brewing Stand (Potion + Base Gem -> Infused Gem)
    Step 2: Enchanting Table (Infused Gem + Lapis -> Enchanted Gem)
    Step 3: Smithing Table (Gear + Gem -> Permanent Effect Gear; plus Beacon area sharing!)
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

from tunic_stoker import _b64_png, _sga_img_tag, _vanilla_item_uri  # noqa: E402
from browser import chrome  # noqa: E402

IG_TEX = REPO / "mods/bubbas_infused_gems/src/main/resources/assets/bubbas_infused_gems/textures/item"


def _tint_gem_uri(kind: str, rgb: tuple[int, int, int]) -> str:
    """Composite the real 16x mod gem grayscale sprite tinted to a potion color + its outline layer."""
    base = Image.open(IG_TEX / f"{kind}.png").convert("RGBA")
    outline = Image.open(IG_TEX / f"{kind}_outline.png").convert("RGBA")
    out = Image.new("RGBA", base.size, (0, 0, 0, 0))
    bp = base.load()
    op = out.load()
    tr, tg, tb = rgb
    for y in range(base.height):
        for x in range(base.width):
            r, g, b, a = bp[x, y]
            if a > 0:
                op[x, y] = (int(r * tr / 255), int(g * tg / 255), int(b * tb / 255), a)
    out.alpha_composite(outline)
    buf = io.BytesIO()
    out.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _potion_uri(rgb: tuple[int, int, int]) -> str:
    """Vanilla's potion bottle with its liquid overlay tinted, as the game draws a potion of that colour."""
    import vanilla_jar
    bottle = vanilla_jar.open_image("assets/minecraft/textures/item/potion.png").convert("RGBA")
    overlay = vanilla_jar.open_image("assets/minecraft/textures/item/potion_overlay.png").convert("RGBA")
    tr, tg, tb = rgb
    px = overlay.load()
    for y in range(overlay.height):
        for x in range(overlay.width):
            r, g, b, a = px[x, y]
            if a > 0:
                px[x, y] = (r * tr // 255, g * tg // 255, b * tb // 255, a)
    bottle.alpha_composite(overlay)
    buf = io.BytesIO()
    bottle.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def build_gems_html() -> str:
    # Real 3D isometric station blocks
    brew_3d = _b64_png(REPO / "build/posters/blocks_tunic/brewing_stand.png")
    ench_3d = _b64_png(REPO / "build/posters/blocks_tunic/enchanting_table.png")
    smith_3d = _b64_png(REPO / "build/posters/blocks_tunic/smithing_table.png")
    beacon_3d = _b64_png(REPO / "build/posters/blocks_tunic/beacon.png")

    # Real tinted 16x mod Gems & Infused Gems (authentic MC potion colors!)
    g_swift = _tint_gem_uri("gem", (112, 224, 245))
    g_str = _tint_gem_uri("gem", (228, 72, 62))
    g_poison = _tint_gem_uri("gem", (135, 163, 99))
    g_regen = _tint_gem_uri("gem", (236, 114, 184))
    g_haste = _tint_gem_uri("gem", (245, 206, 68))
    g_night = _tint_gem_uri("gem", (102, 118, 242))
    g_fire = _tint_gem_uri("gem", (245, 148, 52))
    ig_swift = _tint_gem_uri("infused_gem", (112, 224, 245))

    # Vanilla 16x items
    potion_uri = _potion_uri((112, 224, 245))
    gapple_uri = _vanilla_item_uri("golden_apple")
    lapis_uri = _vanilla_item_uri("lapis_lazuli")
    amethyst_uri = _vanilla_item_uri("amethyst_shard")
    diamond_uri = _vanilla_item_uri("diamond")
    quartz_uri = _vanilla_item_uri("quartz")
    pearl_uri = _vanilla_item_uri("ender_pearl")
    prismarine_uri = _vanilla_item_uri("prismarine_shard")
    star_uri = _vanilla_item_uri("nether_star")
    chest_uri = _vanilla_item_uri("diamond_chestplate")
    sword_uri = _vanilla_item_uri("diamond_sword")
    blaze_uri = _vanilla_item_uri("blaze_powder")

    sga_sub = _sga_img_tag("POTION CRYSTALS", (234, 214, 138), scale=3, opacity=0.94)
    sga_s1 = _sga_img_tag("BREW", (255, 255, 255), scale=3, opacity=0.96)
    sga_s2 = _sga_img_tag("ENCHANT", (255, 255, 255), scale=3, opacity=0.96)
    sga_s3 = _sga_img_tag("SOCKET", (255, 255, 255), scale=3, opacity=0.96)
    sga_armor = _sga_img_tag("WEARER", (226, 242, 220), scale=3, opacity=0.94)
    sga_weapon = _sga_img_tag("ON HIT", (226, 242, 220), scale=3, opacity=0.94)
    sga_beacon = _sga_img_tag("BEACON", (226, 242, 220), scale=3, opacity=0.94)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Infused Gems — TUNIC Alchemical Spread</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1920px; height: 1240px; overflow: hidden;
    background: #101612;
    font-family: 'Liberation Sans', 'DejaVu Sans', sans-serif;
    color: #20241E;
    -webkit-font-smoothing: antialiased;
  }}
  .desk {{
    width: 1920px; height: 1240px; background: #101612;
    display: flex; align-items: center; justify-content: center;
    padding: 34px 42px;
  }}
  /* TUNIC p.24-25 emerald-moss & antique gold shrine spread */
  .booklet {{
    position: relative; width: 1836px; height: 1172px;
    display: grid; grid-template-columns: 1fr 1fr;
    background: #233829; border-radius: 3px; border: 2px solid #090E0A;
    overflow: hidden;
  }}
  .page {{
    position: relative; height: 100%;
    padding: 34px 42px 42px 42px;
    display: flex; flex-direction: column; overflow: hidden;
  }}
  .page-left {{
    padding-right: 48px;
    background: radial-gradient(circle at 50% 46%, #36573E 0%, #233B2A 58%, #18281D 100%);
  }}
  .page-right {{
    padding-left: 48px;
    background: radial-gradient(circle at 50% 50%, #2B4432 0%, #1D3023 64%, #152219 100%);
    gap: 18px;
  }}

  /* Antique gold edge trim bars */
  .gold-bar-top, .gold-bar-bot {{
    position: absolute; left: 0; right: 0; height: 12px; z-index: 20;
    background: linear-gradient(to right, #9A742C, #E2BE5C 50%, #9A742C 100%);
    border-bottom: 2px solid #141C16;
  }}
  .gold-bar-top {{ top: 0; }}
  .gold-bar-bot {{ bottom: 0; border-bottom: none; border-top: 2px solid #141C16; }}

  .gutter-shadow {{
    position: absolute; top: 0; bottom: 0; left: 50%; width: 52px;
    transform: translateX(-50%);
    background: linear-gradient(to right, transparent, rgba(8,14,10,0.22) 30%, rgba(4,8,6,0.58) 50%, rgba(8,14,10,0.22) 70%, transparent);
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
    position: absolute; bottom: 0; width: 92px; height: 92px; z-index: 35; pointer-events: none;
  }}
  .page-left .corner-num {{ left: 0; }}
  .page-right .corner-num {{ right: 0; }}

  .px-item {{ image-rendering: pixelated; display: block; }}
  .blk {{ display: block; object-fit: contain; }}

  /* Warm aged-parchment alchemical step cards on Page 23 */
  .step-card {{
    position: relative; z-index: 12;
    background: #EFE7D4;
    border: 3px solid #162018;
    border-radius: 10px;
    overflow: hidden;
    display: flex; flex-direction: column;
    flex: 1;
  }}
  .step-head {{
    background: #2C523B;
    border-bottom: 3px solid #162018;
    padding: 9px 18px;
    display: flex; align-items: center; justify-content: space-between;
  }}
  .step-head.s2 {{ background: #3A467A; }}
  .step-head.s3 {{ background: #7A4B28; }}
  .step-num {{
    width: 30px; height: 30px; border-radius: 50%;
    background: #F2D268; color: #162018; border: 2.5px solid #162018;
    display: flex; align-items: center; justify-content: center;
    font-size: 18px; font-weight: 900;
  }}
  .step-body {{
    flex: 1;
    padding: 14px 22px;
    display: flex; align-items: center; justify-content: space-between;
    gap: 12px;
  }}

  /* Grounded effect trio bar on left page */
  .use-strip {{
    position: relative; z-index: 15;
    display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 12px;
    margin-bottom: 16px;
  }}
  .use-box {{
    background: #1A2E20;
    border: 2.5px solid #C8A448;
    border-radius: 10px;
    padding: 12px 10px;
    display: flex; flex-direction: column; align-items: center; gap: 8px;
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

    <!-- ==================== LEFT PAGE (22 — TUNIC p.24 MONOLITH & GEM RING) ==================== -->
    <div class="page page-left">
      <div class="gold-bar-top"></div>
      <div class="gold-bar-bot"></div>

      <!-- Title Ribbon (Teal-Emerald & Antique Gold — TUNIC p.24 motif!) -->
      <div style="display:flex; flex-direction:column; align-items:center; gap:8px; margin-top:6px; position:relative; z-index:15;">
        <svg width="600" height="86" viewBox="0 0 600 86" xmlns="http://www.w3.org/2000/svg">
          <polygon points="16,22 72,22 72,72 16,72 34,47" fill="#1C5A4C" stroke="#101812" stroke-width="3" stroke-linejoin="round"/>
          <polygon points="584,22 528,22 528,72 584,72 566,47" fill="#1C5A4C" stroke="#101812" stroke-width="3" stroke-linejoin="round"/>
          <rect x="64" y="8" width="472" height="60" rx="8" fill="#2E8672" stroke="#101812" stroke-width="3.2"/>
          <line x1="92" y1="17" x2="508" y2="17" stroke="#A6EFE0" stroke-width="1.6" opacity="0.8"/>
          <line x1="92" y1="59" x2="508" y2="59" stroke="#A6EFE0" stroke-width="1.6" opacity="0.8"/>
          <text x="300" y="50" text-anchor="middle"
                font-family="Bitstream Charter, Liberation Serif, Georgia, serif"
                font-size="40" font-weight="900" letter-spacing="4"
                fill="#FFFDF5" stroke="#101812" stroke-width="5" paint-order="stroke">INFUSED GEMS</text>
        </svg>
        {sga_sub}
      </div>

      <!-- Center TUNIC p.26-style Alchemical Shrine Monolith + 6 Glowing Aura-Ray Gems! -->
      <div style="position:relative; width:820px; height:710px; margin:auto; flex-shrink:0;">
        <svg style="position:absolute; inset:0; width:820px; height:710px; z-index:4;" viewBox="0 0 820 710">
          <defs>
            <radialGradient id="shrineGlow" cx="50%" cy="46%" r="44%">
              <stop offset="0%" stop-color="#62F2E2" stop-opacity="0.34"/>
              <stop offset="55%" stop-color="#34A88A" stop-opacity="0.12"/>
              <stop offset="100%" stop-color="#18281D" stop-opacity="0"/>
            </radialGradient>
            <radialGradient id="gCyan" cx="50%" cy="50%" r="50%"><stop offset="0%" stop-color="#70E0F5" stop-opacity="0.55"/><stop offset="100%" stop-color="#70E0F5" stop-opacity="0"/></radialGradient>
            <radialGradient id="gRed" cx="50%" cy="50%" r="50%"><stop offset="0%" stop-color="#E4483E" stop-opacity="0.55"/><stop offset="100%" stop-color="#E4483E" stop-opacity="0"/></radialGradient>
            <radialGradient id="gOrange" cx="50%" cy="50%" r="50%"><stop offset="0%" stop-color="#F59434" stop-opacity="0.55"/><stop offset="100%" stop-color="#F59434" stop-opacity="0"/></radialGradient>
            <radialGradient id="gGold" cx="50%" cy="50%" r="50%"><stop offset="0%" stop-color="#F5CE44" stop-opacity="0.55"/><stop offset="100%" stop-color="#F5CE44" stop-opacity="0"/></radialGradient>
            <radialGradient id="gIndigo" cx="50%" cy="50%" r="50%"><stop offset="0%" stop-color="#6676F2" stop-opacity="0.55"/><stop offset="100%" stop-color="#6676F2" stop-opacity="0"/></radialGradient>
            <radialGradient id="gPink" cx="50%" cy="50%" r="50%"><stop offset="0%" stop-color="#EC72B8" stop-opacity="0.55"/><stop offset="100%" stop-color="#EC72B8" stop-opacity="0"/></radialGradient>
          </defs>
          <!-- Atmospheric radial shrine bloom & TUNIC p.26 light rays -->
          <circle cx="410" cy="335" r="300" fill="url(#shrineGlow)"/>
          <g stroke="#E2BE5C" stroke-width="1.8" opacity="0.24">
            <line x1="410" y1="335" x2="410" y2="35"/>
            <line x1="410" y1="335" x2="670" y2="185"/>
            <line x1="410" y1="335" x2="670" y2="485"/>
            <line x1="410" y1="335" x2="410" y2="635"/>
            <line x1="410" y1="335" x2="150" y2="485"/>
            <line x1="410" y1="335" x2="150" y2="185"/>
          </g>
          <!-- Gold ornate shrine border with corner ticks -->
          <rect x="28" y="18" width="764" height="670" fill="none" stroke="#C8A448" stroke-width="2.5" stroke-dasharray="14 8" opacity="0.55"/>
          <!-- Sacred golden hexagram circle connecting the 6 orbiting Gems -->
          <circle cx="410" cy="338" r="246" fill="none" stroke="#E2BE5C" stroke-width="3" stroke-dasharray="10 7"/>
          <polygon points="410,92 623,215 623,461 410,584 197,461 197,215" fill="none" stroke="rgba(124,238,220,0.48)" stroke-width="2.5"/>

          <!-- 3D Beveled Isometric Stone Monolith seated cleanly on a stepped 2:1 pedestal (well above bottom gem!) -->
          <polygon points="410,432 526,490 410,548 294,490" fill="#46624E" stroke="#101812" stroke-width="3.5"/>
          <polygon points="294,490 410,548 410,564 294,506" fill="#2E4435" stroke="#101812" stroke-width="3"/>
          <polygon points="526,490 410,548 410,564 526,506" fill="#203227" stroke="#101812" stroke-width="3"/>
          <polygon points="410,164 470,194 410,224 350,194" fill="#527462" stroke="#101812" stroke-width="3.5"/>
          <polygon points="350,194 410,224 410,492 346,460" fill="#3B5648" stroke="#101812" stroke-width="3.5"/>
          <polygon points="470,194 410,224 410,492 474,460" fill="#253A30" stroke="#101812" stroke-width="3.5"/>
          <!-- Carved glowing gold & cyan conduit lines along obelisk faces -->
          <polyline points="410,224 410,488" fill="none" stroke="#62F2FF" stroke-width="4.5"/>
          <line x1="364" y1="264" x2="398" y2="281" stroke="#E2BE5C" stroke-width="2.5" opacity="0.85"/>
          <line x1="456" y1="264" x2="422" y2="281" stroke="#C8A448" stroke-width="2.5" opacity="0.7"/>
          <line x1="362" y1="398" x2="398" y2="416" stroke="#E2BE5C" stroke-width="2.5" opacity="0.85"/>
          <line x1="458" y1="398" x2="422" y2="416" stroke="#C8A448" stroke-width="2.5" opacity="0.7"/>
          <!-- Glowing central Nether Star socket (center: 410, 306) -->
          <polygon points="410,256 460,306 410,356 360,306" fill="#162822" stroke="#62F2FF" stroke-width="3.5"/>

          <!-- 6 Colored Radial Aura Halos (TUNIC p.26 style — exact 1:1 coords!) -->
          <circle cx="410" cy="92" r="70" fill="url(#gCyan)"/>
          <circle cx="410" cy="92" r="46" fill="#14221A" stroke="#70E0F5" stroke-width="3"/>
          <circle cx="623" cy="215" r="70" fill="url(#gRed)"/>
          <circle cx="623" cy="215" r="46" fill="#14221A" stroke="#E4483E" stroke-width="3"/>
          <circle cx="623" cy="461" r="70" fill="url(#gOrange)"/>
          <circle cx="623" cy="461" r="46" fill="#14221A" stroke="#F59434" stroke-width="3"/>
          <circle cx="410" cy="604" r="70" fill="url(#gGold)"/>
          <circle cx="410" cy="604" r="46" fill="#14221A" stroke="#F5CE44" stroke-width="3"/>
          <circle cx="197" cy="461" r="70" fill="url(#gIndigo)"/>
          <circle cx="197" cy="461" r="46" fill="#14221A" stroke="#6676F2" stroke-width="3"/>
          <circle cx="197" cy="215" r="70" fill="url(#gPink)"/>
          <circle cx="197" cy="215" r="46" fill="#14221A" stroke="#EC72B8" stroke-width="3"/>
        </svg>

        <!-- Central Nether Star core dead-center in diamond socket (410, 306) -->
        <img class="px-item" src="{star_uri}" style="position:absolute; left:375px; top:271px; width:70px; height:70px; z-index:12;" alt="Nether Star" />

        <!-- 6 Orbiting Large Tinted 16x Enchanted Gems dead-center in their circular aura medallions! -->
        <img class="px-item" src="{g_swift}" style="position:absolute; left:373px; top:55px; width:74px; height:74px; z-index:12;" alt="Swiftness Gem" />
        <img class="px-item" src="{g_str}" style="position:absolute; left:586px; top:178px; width:74px; height:74px; z-index:12;" alt="Strength Gem" />
        <img class="px-item" src="{g_fire}" style="position:absolute; left:586px; top:424px; width:74px; height:74px; z-index:12;" alt="Fire Res Gem" />
        <img class="px-item" src="{g_haste}" style="position:absolute; left:373px; top:567px; width:74px; height:74px; z-index:12;" alt="Haste Gem" />
        <img class="px-item" src="{g_night}" style="position:absolute; left:160px; top:424px; width:74px; height:74px; z-index:12;" alt="Night Vision Gem" />
        <img class="px-item" src="{g_regen}" style="position:absolute; left:160px; top:178px; width:74px; height:74px; z-index:12;" alt="Regen Gem" />
      </div>

      <!-- Grounded 3-way Usage Bar: Armor (Wearer) | Weapon (On Hit) | Beacon (Area) -->
      <div class="use-strip">
        <div class="use-box" style="padding:14px 12px; gap:10px;">
          <div style="display:flex; align-items:center; gap:12px;">
            <img class="px-item" src="{chest_uri}" style="width:54px; height:54px;" alt="Armor" />
            <span style="font-size:24px; font-weight:900; color:#E2BE5C;">+</span>
            <img class="px-item" src="{g_swift}" style="width:44px; height:44px;" alt="Gem" />
          </div>
          {sga_armor}
        </div>
        <div class="use-box" style="padding:14px 12px; gap:10px;">
          <div style="display:flex; align-items:center; gap:12px;">
            <img class="px-item" src="{sword_uri}" style="width:54px; height:54px;" alt="Weapon" />
            <span style="font-size:24px; font-weight:900; color:#E2BE5C;">+</span>
            <img class="px-item" src="{g_poison}" style="width:44px; height:44px;" alt="Poison gem" />
          </div>
          {sga_weapon}
        </div>
        <div class="use-box" style="padding:14px 12px; gap:10px;">
          <div style="display:flex; align-items:center; gap:12px;">
            <img class="blk" src="{beacon_3d}" style="width:58px; height:58px;" alt="Beacon" />
            <span style="font-size:24px; font-weight:900; color:#E2BE5C;">+</span>
            <img class="px-item" src="{g_haste}" style="width:44px; height:44px;" alt="Gem" />
          </div>
          {sga_beacon}
        </div>
      </div>

      <!-- Corner Page Triangle 22 -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="0,92 0,0 92,92" fill="#C8A448" stroke="#101812" stroke-width="3"/>
        <text x="16" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#FFFFFF" stroke="#101812" stroke-width="4" paint-order="stroke">22</text>
      </svg>
    </div>

    <!-- ==================== RIGHT PAGE (23 — 3-STEP ALCHEMICAL PIPELINE) ==================== -->
    <div class="page page-right">
      <div class="gold-bar-top"></div>
      <div class="gold-bar-bot"></div>

      <!-- STEP 1: BREW (Potion / Golden Apple + Base Gem at real 3D Brewing Stand -> Infused Gem) -->
      <div class="step-card" style="margin-top:8px;">
        <div class="step-head">
          <div style="display:flex; align-items:center; gap:12px;">
            <span class="step-num">1</span>
            {sga_s1}
          </div>
          <img class="px-item" src="{blaze_uri}" style="width:28px; height:28px;" alt="Fuel" />
        </div>
        <div class="step-body" style="padding:16px 24px;">
          <!-- Inputs: Potion / Golden Apple + one of the six base gems -->
          <div style="display:flex; flex-direction:column; align-items:center; gap:12px;">
            <div style="display:flex; align-items:center; gap:12px; background:#DFD5BE; border:2.5px solid #221C2C; border-radius:10px; padding:12px 18px;">
              <img class="px-item" src="{potion_uri}" style="width:62px; height:62px;" alt="Potion" />
              <span style="font-size:28px; font-weight:900; color:#5A4E3C;">/</span>
              <img class="px-item" src="{gapple_uri}" style="width:60px; height:60px;" alt="Golden Apple" />
            </div>
            <div style="display:flex; align-items:center; gap:10px; background:#DFD5BE; border:2.5px solid #221C2C; border-radius:10px; padding:10px 14px;">
              <img class="px-item" src="{amethyst_uri}" style="width:36px; height:36px;" alt="Amethyst" />
              <img class="px-item" src="{quartz_uri}" style="width:36px; height:36px;" alt="Quartz" />
              <img class="px-item" src="{pearl_uri}" style="width:36px; height:36px;" alt="Ender Pearl" />
              <img class="px-item" src="{diamond_uri}" style="width:36px; height:36px;" alt="Diamond" />
              <img class="px-item" src="{prismarine_uri}" style="width:36px; height:36px;" alt="Prismarine" />
              <img class="px-item" src="{star_uri}" style="width:36px; height:36px;" alt="Nether Star" />
            </div>
          </div>

          <svg width="64" height="36" viewBox="0 0 56 30"><path d="M4,15 L40,15 M32,5 L46,15 L32,25" fill="none" stroke="#2C523B" stroke-width="5.5" stroke-linecap="round"/></svg>

          <!-- Real 3D Isometric Brewing Stand (matches Enchanting & Smithing Tables!) -->
          <img class="blk" src="{brew_3d}" style="width:158px; height:158px;" alt="Brewing Stand" />

          <svg width="64" height="36" viewBox="0 0 56 30"><path d="M4,15 L40,15 M32,5 L46,15 L32,25" fill="none" stroke="#2C523B" stroke-width="5.5" stroke-linecap="round"/></svg>

          <!-- Result: Infused Gem (unified dark glowing emerald badge!) -->
          <div style="background:#162C22; border:3.5px solid #5CE8FF; border-radius:14px; padding:18px;">
            <img class="px-item" src="{ig_swift}" style="width:88px; height:88px;" alt="Infused Gem" />
          </div>
        </div>
      </div>

      <!-- STEP 2: ENCHANT (Infused Gem + Lapis Lazuli at real 3D Enchanting Table -> Enchanted Gem!) -->
      <div class="step-card">
        <div class="step-head s2">
          <div style="display:flex; align-items:center; gap:12px;">
            <span class="step-num">2</span>
            {sga_s2}
          </div>
          <img class="px-item" src="{lapis_uri}" style="width:28px; height:28px;" alt="Lapis" />
        </div>
        <div class="step-body" style="padding:16px 24px;">
          <div style="display:flex; align-items:center; gap:14px; background:#DFD5BE; border:2.5px solid #221C2C; border-radius:10px; padding:18px 22px;">
            <img class="px-item" src="{ig_swift}" style="width:76px; height:76px;" alt="Infused Gem" />
            <span style="font-size:32px; font-weight:900; color:#3A467A;">+</span>
            <img class="px-item" src="{lapis_uri}" style="width:68px; height:68px;" alt="Lapis" />
          </div>

          <svg width="64" height="36" viewBox="0 0 56 30"><path d="M4,15 L40,15 M32,5 L46,15 L32,25" fill="none" stroke="#3A467A" stroke-width="5.5" stroke-linecap="round"/></svg>

          <!-- Real 3D Isometric Enchanting Table -->
          <img class="blk" src="{ench_3d}" style="width:158px; height:158px;" alt="Enchanting Table" />

          <svg width="64" height="36" viewBox="0 0 56 30"><path d="M4,15 L40,15 M32,5 L46,15 L32,25" fill="none" stroke="#3A467A" stroke-width="5.5" stroke-linecap="round"/></svg>

          <!-- Result: Shimmering Enchanted Gem -->
          <div style="background:#261E40; border:3.5px solid #B684FF; border-radius:14px; padding:18px;">
            <img class="px-item" src="{g_swift}" style="width:88px; height:88px;" alt="Enchanted Gem" />
          </div>
        </div>
      </div>

      <!-- STEP 3: SOCKET (Armor / Weapon + Gem at real 3D Smithing Table -> Socketed Gear!) -->
      <div class="step-card" style="margin-bottom:24px;">
        <div class="step-head s3">
          <div style="display:flex; align-items:center; gap:12px;">
            <span class="step-num">3</span>
            {sga_s3}
          </div>
          <img class="px-item" src="{g_str}" style="width:28px; height:28px;" alt="Gem" />
        </div>
        <div class="step-body" style="padding:16px 24px;">
          <div style="display:flex; align-items:center; gap:14px; background:#DFD5BE; border:2.5px solid #221C2C; border-radius:10px; padding:16px 20px;">
            <div style="display:flex; flex-direction:column; gap:8px;">
              <img class="px-item" src="{chest_uri}" style="width:58px; height:58px;" alt="Armor" />
              <img class="px-item" src="{sword_uri}" style="width:58px; height:58px;" alt="Sword" />
            </div>
            <span style="font-size:32px; font-weight:900; color:#7A4B28;">+</span>
            <img class="px-item" src="{g_swift}" style="width:74px; height:74px;" alt="Gem" />
          </div>

          <svg width="64" height="36" viewBox="0 0 56 30"><path d="M4,15 L40,15 M32,5 L46,15 L32,25" fill="none" stroke="#7A4B28" stroke-width="5.5" stroke-linecap="round"/></svg>

          <!-- Real 3D Isometric Smithing Table -->
          <img class="blk" src="{smith_3d}" style="width:158px; height:158px;" alt="Smithing Table" />

          <svg width="64" height="36" viewBox="0 0 56 30"><path d="M4,15 L40,15 M32,5 L46,15 L32,25" fill="none" stroke="#7A4B28" stroke-width="5.5" stroke-linecap="round"/></svg>

          <!-- Result: Socketed Gear with Glowing Gem Badges! -->
          <div style="position:relative; background:#1E2A22; border:3.5px solid #E2BE5C; border-radius:14px; padding:16px; display:flex; align-items:center; gap:10px;">
            <img class="px-item" src="{chest_uri}" style="width:82px; height:82px;" alt="Socketed Armor" />
            <div style="display:flex; flex-direction:column; gap:6px;">
              <img class="px-item" src="{g_swift}" style="width:32px; height:32px;" />
              <img class="px-item" src="{g_regen}" style="width:32px; height:32px;" />
              <img class="px-item" src="{g_haste}" style="width:32px; height:32px;" />
            </div>
          </div>
        </div>
      </div>

      <!-- Corner Page Triangle 23 -->
      <svg class="corner-num" viewBox="0 0 92 92">
        <polygon points="92,92 92,0 0,92" fill="#C8A448" stroke="#101812" stroke-width="3"/>
        <text x="44" y="76" font-family="Liberation Sans, sans-serif" font-size="30" font-weight="900" fill="#FFFFFF" stroke="#101812" stroke-width="4" paint-order="stroke">23</text>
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


def render_gems_poster() -> Path:
    html = build_gems_html()
    out_dir = REPO / "build/posters"
    out_dir.mkdir(parents=True, exist_ok=True)
    html_path = out_dir / "infused_gems_poster.html"
    png_path = out_dir / "infused_gems_poster.png"
    html_path.write_text(html, encoding="utf-8")

    cmd = [
        chrome(),
        "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--hide-scrollbars",
        "--force-device-scale-factor=2", "--window-size=1920,1240",
        f"--screenshot={png_path}", f"file://{html_path}",
    ]
    subprocess.run(cmd, check=True, capture_output=True)
    with Image.open(png_path) as im:
        print(f"Rendered Infused Gems spread: {png_path} ({im.size[0]}x{im.size[1]})")
    return png_path


if __name__ == "__main__":
    render_gems_poster()
