#!/usr/bin/env python3
# dte:A3,C8
"""Field guide spread, pages 12-13: the Amethyst Golem (specs/posters.md "Field guides").

Layers, all true to specs/world-tweaks/amethyst-golem.md and client/golem/AmethystGolemAnimations:
  pictures   record (empty-hand click to start, again to stop), sing on its jukebox, tune, build, dance to a disc;
  details    every pose is the animation's own (waiting for the beat on its jukebox, listening, singing, dancing,
             chiming); the score strip it records is the same strip it sings; 16 listening, 8 wind chime, 6 hearts;
             25 pitches (0-24) that wrap; built from a carved pumpkin on one amethyst block;
  secrets    shown, never said: three golems on three jukeboxes start the same song on the same beat (a choir);
             a golem with no song chimes at vibrations (a door), not at footsteps;
  cipher     enchanting-table text that says real things to whoever decodes it.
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
import guidebook as gb  # noqa: E402

NOTES: list = []  # this spread's secrets are in its pictures

INK = "#232030"
VIOLET = "#8C4EC4"
DEEP = (96, 52, 150)

# One recorded song: (time in beats, note 0-24). The same list draws the recording and every singer.
SONG = [(0.0, 9), (0.5, 12), (1.0, 16), (1.5, 14), (2.5, 19), (3.0, 12), (3.5, 21)]


def score_strip(width: int = 190, height: int = 58, color: str = VIOLET) -> str:
    """The recorded song as a little staff: when (x) and which note (y); identical wherever it's drawn."""
    lines = "".join(f'<line x1="0" y1="{6 + i * (height - 12) / 4:.1f}" x2="{width}" y2="{6 + i * (height - 12) / 4:.1f}" '
                    f'stroke="#B9A8D6" stroke-width="1.2"/>' for i in range(5))
    span = SONG[-1][0] or 1.0
    dots = "".join(f'<circle cx="{10 + t / span * (width - 20):.1f}" cy="{height - 6 - n / 24 * (height - 12):.1f}" r="5" '
                   f'fill="{color}" stroke="{INK}" stroke-width="1.4"/>' for t, n in SONG)
    return f'<svg width="{width}" height="{height}" viewBox="0 0 {width} {height}">{lines}{dots}</svg>'


def pitch_dial(size: int = 150, at: int = 13) -> str:
    """Its 25 pitches (tuning 0-24) as a dial: a shard steps it one notch; past 24 it comes round to 0."""
    import math
    c, r = size / 2, size / 2 - 14
    out = [f'<circle cx="{c}" cy="{c}" r="{r}" fill="#EFE8FA" stroke="{INK}" stroke-width="2.4"/>']
    for i in range(25):
        a = -math.pi / 2 + i / 25 * 2 * math.pi
        inner = r - (12 if i % 12 == 0 else 7)
        out.append(f'<line x1="{c + inner * math.cos(a):.1f}" y1="{c + inner * math.sin(a):.1f}" '
                   f'x2="{c + r * math.cos(a):.1f}" y2="{c + r * math.sin(a):.1f}" stroke="{INK}" '
                   f'stroke-width="{2.6 if i % 12 == 0 else 1.4}"/>')
    for i, col in ((at, "#B9A8D6"), (at + 1, VIOLET)):
        a = -math.pi / 2 + i / 25 * 2 * math.pi
        out.append(f'<line x1="{c}" y1="{c}" x2="{c + (r - 16) * math.cos(a):.1f}" y2="{c + (r - 16) * math.sin(a):.1f}" '
                   f'stroke="{col}" stroke-width="5" stroke-linecap="round"/>')
    out.append(f'<circle cx="{c}" cy="{c}" r="6" fill="{INK}"/>')
    # the wrap: from the last notch round to the first
    a0, a1 = -math.pi / 2 - 0.5, -math.pi / 2 - 0.05
    out.append(f'<path d="M{c + (r + 8) * math.cos(a0):.1f},{c + (r + 8) * math.sin(a0):.1f} '
               f'A{r + 8},{r + 8} 0 0,1 {c + (r + 8) * math.cos(a1):.1f},{c + (r + 8) * math.sin(a1):.1f}" '
               f'fill="none" stroke="{VIOLET}" stroke-width="3" marker-end="url(#tip)"/>')
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 {size} {size}" style="overflow:visible">'
            f'<defs><marker id="tip" markerWidth="8" markerHeight="8" refX="4" refY="4" orient="auto">'
            f'<path d="M0,0 L8,4 L0,8 z" fill="{VIOLET}"/></marker></defs>{"".join(out)}</svg>')


def mouse(button: str = "right", mark: str = "") -> str:
    """A mouse with its right button pressed, and a mark beside it (● start, ■ stop)."""
    fill = '<path d="M12,2 L12,13 L22,13 L22,11 C22,5 18,2 12,2 Z" fill="' + VIOLET + '" stroke="' + INK + '" stroke-width="2"/>'
    mk = {"start": f'<circle cx="34" cy="15" r="6" fill="#C4344C"/>',
          "stop": f'<rect x="28" y="9" width="12" height="12" fill="{INK}"/>'}.get(mark, "")
    return (f'<svg width="44" height="30" viewBox="0 0 44 30"><rect x="2" y="2" width="20" height="26" rx="9" fill="#FFFFFF" '
            f'stroke="{INK}" stroke-width="2.2"/>{fill}<line x1="2" y1="13" x2="22" y2="13" stroke="{INK}" stroke-width="2"/>{mk}</svg>')


def arcs(size: int = 60, color: str = VIOLET) -> str:
    """Sound or vibration arcs, travelling right."""
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 60 60"><g fill="none" stroke="{color}" stroke-width="3.4" '
            f'stroke-linecap="round"><path d="M14,18 A16,16 0 0,1 14,42"/><path d="M26,10 A26,26 0 0,1 26,50" opacity="0.7"/>'
            f'<path d="M38,4 A36,36 0 0,1 38,56" opacity="0.45"/></g></svg>')


SIZES: dict[str, tuple[int, int]] = {}  # image sizes, filled by render_amethyst_poster


def stand(R: dict[str, str], B: dict[str, str], golem: str, left: float, top: float, block_w: float, golem_w: float) -> str:
    """A golem standing on a jukebox: the block at (left, top), the golem's feet on the middle of its top face."""
    bw, bh = SIZES["jukebox"]
    gw, gh = SIZES[golem]
    block_h = block_w * bh / bw
    golem_h = golem_w * gh / gw
    feet_y = top + block_h * 0.24
    return (f'<img class="abs px" src="{B["jukebox"]}" style="left:{left:.0f}px; top:{top:.0f}px; width:{block_w:.0f}px; z-index:5;" />'
            f'<img class="abs" src="{R[golem]}" style="left:{left + block_w / 2 - golem_w / 2:.0f}px; top:{feet_y - golem_h:.0f}px;'
            f' width:{golem_w:.0f}px; z-index:6;" />')


def cipher(lines: list[str], scale: int = 2, color: tuple[int, int, int] = DEEP) -> str:
    """Lines in the enchanting-table cipher; a [BRACKETED] word stays plain English, as TUNIC keeps its key words."""
    import re
    out = []
    for line in lines:
        parts = []
        for chunk in re.split(r"(\[[^\]]+\])", line):
            if not chunk.strip():
                continue
            if chunk.startswith("["):
                parts.append(f'<span class="kw" style="color:rgb{color};">{chunk[1:-1]}</span>')
            else:
                parts.append(_sga_img_tag(chunk.strip(), color, scale=scale, opacity=0.9))
        out.append(f'<div style="margin:6px 0; display:flex; align-items:center; gap:9px; flex-wrap:nowrap;">{"".join(parts)}</div>')
    return "".join(out)


def build_amethyst_html(R: dict[str, str], B: dict[str, str], I: dict[str, str]) -> str:
    head = lambda text: _sga_img_tag(text, (255, 255, 255), scale=2, opacity=0.96)  # noqa: E731
    arrow = (f'<svg width="54" height="24" viewBox="0 0 54 24"><path d="M2,12 L40,12" stroke="{VIOLET}" stroke-width="5" '
             f'stroke-linecap="round"/><polygon points="36,3 52,12 36,21" fill="{VIOLET}"/></svg>')
    strip = score_strip()
    small_strip = score_strip(120, 40)
    beat_x = [70, 290, 510]  # three golems, three jukeboxes

    return f"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8" /><title>Amethyst Golem, pages 12-13</title>
<style>
  * {{ box-sizing:border-box; margin:0; padding:0; }}
  html, body {{ width:1920px; height:1240px; overflow:hidden; background:#141318; color:{INK};
    font-family:'Liberation Sans','DejaVu Sans',sans-serif; -webkit-font-smoothing:antialiased; }}
  .booklet {{ position:absolute; left:42px; top:34px; width:1836px; height:1172px; display:grid;
    grid-template-columns:1fr 1fr; background:#F5F7FA; border:2px solid #0C0B0F; border-radius:3px; overflow:hidden; }}
  .page {{ position:relative; height:100%;
    background: radial-gradient(ellipse 60% 45% at 22% 28%, rgba(206,186,240,.55), transparent 70%),
                radial-gradient(ellipse 55% 50% at 78% 72%, rgba(190,214,240,.5), transparent 70%),
                radial-gradient(ellipse 40% 30% at 70% 15%, rgba(240,200,224,.35), transparent 70%), #F4F1F8; }}
  .abs {{ position:absolute; }}
  .trim {{ position:absolute; left:0; right:0; height:14px; z-index:20;
    background:linear-gradient(to right,#8A4EC4,#B8529E 50%,#5888C4); }}
  .gutter {{ position:absolute; top:0; bottom:0; left:50%; width:50px; transform:translateX(-50%); z-index:40; pointer-events:none;
    background:linear-gradient(to right,transparent,rgba(24,18,40,.09) 30%,rgba(16,12,28,.32) 50%,rgba(24,18,40,.09) 70%,transparent); }}
  .card {{ position:absolute; background:#FBFAFE; border:2.6px solid #5D4A82; border-radius:12px; overflow:hidden; }}
  .card-head {{ height:40px; display:flex; align-items:center; justify-content:space-between; padding:0 14px;
    background:#7E5AB8; border-bottom:2.6px solid #5D4A82; }}
  .card-head.slate {{ background:#6484A8; }}
  .num {{ font-size:26px; font-weight:900; }}
  .px {{ image-rendering:pixelated; }}
  .dash {{ position:absolute; border-left:2px dashed #B9A8D6; }}
  .corner {{ position:absolute; bottom:0; width:96px; height:96px; z-index:30; }}
  .kw {{ font-family:'Courier 10 Pitch','Liberation Mono',monospace; font-weight:700; font-size:19px; letter-spacing:0.5px; white-space:nowrap; }}
  .blurb {{ background:#FBFAFE; border:2.6px solid #5D4A82; border-radius:6px; padding:14px 18px; z-index:7;
    font-family:'Courier 10 Pitch','Liberation Mono',monospace; font-size:21px; line-height:1.3; color:{INK}; }}
  .blurb-head {{ font-family:'Liberation Sans',sans-serif; font-weight:900; font-size:26px; letter-spacing:1px; margin-bottom:6px; }}
{gb.font_css()}
</style></head><body>
<div class="booklet">
  <div class="gutter"></div>

  <!-- ===== PAGE 12: what it is ===== -->
  <section class="page">
    <div class="trim" style="top:0"></div><div class="trim" style="bottom:0"></div>
    <div class="abs" style="left:150px; top:34px;">
      <svg width="610" height="94" viewBox="0 0 610 94">
        <polygon points="16,22 72,22 72,78 16,78 34,50" fill="#633394" stroke="#221830" stroke-width="3" stroke-linejoin="round"/>
        <polygon points="594,22 538,22 538,78 594,78 576,50" fill="#633394" stroke="#221830" stroke-width="3" stroke-linejoin="round"/>
        <rect x="64" y="8" width="482" height="66" rx="8" fill="{VIOLET}" stroke="#221830" stroke-width="3.2"/>
        <text x="305" y="54" text-anchor="middle" font-family="Bitstream Charter, Liberation Serif, Georgia, serif" font-size="38"
              font-weight="900" letter-spacing="3" fill="#FFFFFF" stroke="#221830" stroke-width="5" paint-order="stroke">AMETHYST GOLEM</text>
      </svg>
    </div>
    <div class="abs blurb" style="left:56px; top:150px; width:400px;">
      <div class="blurb-head">AMETHYST GOLEM</div>
      Learns a tune by ear, every note and when it came, and sings it back on its jukebox. Keeps one song at a time.
    </div>
    <div class="abs" style="left:60px; top:372px; width:440px;">
      {cipher(["IT NEVER SPAWNS ON ITS OWN", "BREAK IT AND IT DROPS NOTHING", "ONE GOLEM TO EACH [JUKEBOX]", "IT CLAIMS THE NEAREST FREE ONE", "AND STANDS ON IT TO SING"])}
    </div>

    <!-- hero: between songs it waits on its jukebox for the beat, hands folded -->
    <svg class="abs" style="left:0; top:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <circle cx="660" cy="380" r="190" fill="#EFE8FA" stroke="{VIOLET}" stroke-width="2.2" stroke-dasharray="10,7"/>
    </svg>
    {stand(R, B, "amethyst_waiting", 588, 452, 150, 196)}

    <!-- three numbers, no words -->
    <div class="abs" style="left:56px; top:640px; width:806px; height:62px; display:flex; align-items:center; justify-content:space-around;
         background:#EAE4F4; border:2.6px solid {INK}; border-radius:12px;">
      <div style="display:flex; align-items:center; gap:8px;"><svg width="26" height="24" viewBox="0 0 24 24"><path d="M12 21s-7.5-4.7-9.6-9.2C.9 8.6 3.1 5 6.8 5c2.1 0 3.8 1.2 5.2 2.9C13.4 6.2 15.1 5 17.2 5c3.7 0 5.9 3.6 4.4 6.8C19.5 16.3 12 21 12 21z" fill="#E0483E" stroke="{INK}" stroke-width="1.8"/></svg><span class="num">×6</span></div>
      <div style="display:flex; align-items:center; gap:6px;"><img class="px" src="{B['note_block']}" style="width:30px;" />{arcs(34)}<span class="num">16</span></div>
      <div style="display:flex; align-items:center; gap:6px;"><img class="px" src="{I['oak_door']}" style="width:28px;" />{arcs(34, '#6484A8')}<span class="num">8</span></div>
    </div>

    <!-- build: a carved pumpkin onto one amethyst block -->
    <div class="card" style="left:56px; top:730px; width:430px; height:370px;">
      <div class="card-head">{head("BUILD")}<img class="px" src="{I['amethyst_shard']}" style="width:22px;" /></div>
      <img class="abs px" src="{B['carved_pumpkin']}" style="left:96px; top:84px; width:96px; z-index:3;" />
      <img class="abs px" src="{B['amethyst_block']}" style="left:96px; top:166px; width:96px;" />
      <div class="abs" style="left:226px; top:160px;">{arrow}</div>
      <img class="abs" src="{R['amethyst_waiting']}" style="left:300px; top:100px; width:100px;" />
      <div class="abs" style="left:28px; top:276px; width:390px;">{cipher(["A [CARVED PUMPKIN] ON ONE", "[AMETHYST BLOCK] MAKES IT"])}</div>
    </div>

    <!-- wind chime: no song yet, it chimes at vibrations (a door), pitched by what it heard -->
    <div class="card" style="left:506px; top:730px; width:356px; height:370px;">
      <div class="card-head slate">{head("WIND CHIME")}<span style="color:#fff; font-weight:900;">♪</span></div>
      <img class="abs px" src="{I['oak_door']}" style="left:34px; top:130px; width:76px;" />
      <div class="abs" style="left:108px; top:146px;">{arcs(60, '#6484A8')}</div>
      <img class="abs" src="{R['amethyst_chime']}" style="left:192px; top:74px; width:128px;" />
      <svg class="abs" style="left:196px; top:62px;" width="120" height="40"><text x="10" y="30" font-size="30" font-weight="900" fill="#6484A8" stroke="{INK}" stroke-width="1.4" paint-order="stroke">♪</text><text x="70" y="22" font-size="22" font-weight="900" fill="#B9A8D6" stroke="{INK}" stroke-width="1.2" paint-order="stroke">♪</text></svg>
      <div class="abs" style="left:24px; top:292px; width:320px;">{cipher(["WITH NO SONG YET IT RINGS", "AT WHAT IT FEELS NEARBY"], 2, (70, 100, 140))}</div>
      <!-- owner's pen: footsteps don't set it off (vibration frequency 1, below its floor of 2) -->
      <svg class="abs" style="left:30px; top:226px; z-index:9;" width="130" height="60" viewBox="0 0 130 60"><g fill="none" stroke="{gb.INK}" stroke-width="2.4" stroke-linecap="round" filter="url(#penWobble)">
        <ellipse cx="22" cy="36" rx="7" ry="11" transform="rotate(-15 22 36)"/><ellipse cx="46" cy="24" rx="7" ry="11" transform="rotate(-15 46 24)"/>
        <ellipse cx="70" cy="36" rx="7" ry="11" transform="rotate(-15 70 36)"/><path d="M4,8 L92,56 M92,8 L4,56" stroke-width="2.8"/></g></svg>
    </div>

    <svg class="corner" style="left:0;" viewBox="0 0 96 96"><polygon points="0,0 96,96 0,96" fill="#9EB2C8" stroke="#242834" stroke-width="3"/>
      <text x="30" y="80" text-anchor="middle" font-size="34" font-weight="900" fill="#fff" stroke="#242834" stroke-width="5" paint-order="stroke">12</text></svg>
  </section>

  <!-- ===== PAGE 13: what it does ===== -->
  <section class="page">
    <div class="trim" style="top:0"></div><div class="trim" style="bottom:0"></div>

    <!-- record: empty hand click to start, play note blocks, click again to stop; it sings back pitch and timing -->
    <div class="card" style="left:56px; top:40px; width:806px; height:470px; overflow:visible;">
      <div class="card-head">{head("RECORD AND SING")}<span style="color:#fff; font-weight:900;">♫</span></div>
      <div class="abs" style="left:26px; top:54px;">{cipher(["CLICK WITH AN EMPTY HAND", "PLAY ANY [NOTE BLOCK] NEAR IT"], 2)}</div>
      <div class="abs" style="left:420px; top:54px;">{cipher(["CLICK AGAIN TO KEEP THE SONG", "IT STOPS ITSELF AT FIVE MINUTES"], 2)}</div>
      <div class="abs" style="left:26px; top:134px;">{cipher(["A MOB HEAD SINGS THE MIDDLE NOTE"], 2, (150, 110, 190))}</div>
      <img class="abs px" src="{B['note_block']}" style="left:26px; top:250px; width:108px;" />
      <div class="abs" style="left:132px; top:266px;">{arcs(60)}</div>
      <div class="abs" style="left:196px; top:178px; display:flex; gap:10px; align-items:center;">{mouse(mark="start")}<span style="color:#8A7CA8; font-weight:900;">…</span>{mouse(mark="stop")}</div>
      <img class="abs" src="{R['amethyst_listening']}" style="left:196px; top:218px; width:150px;" />
      <div class="abs" style="left:26px; top:398px;">{strip}</div>
      <div class="abs" style="left:356px; top:300px;">{arrow}</div>
      <div class="abs" style="left:396px; top:172px;">{strip}</div>
      {stand(R, B, "amethyst_singing", 630, 336, 120, 176)}
    </div>

    <!-- the beat: songs start only on the beat, so golems with one song stay in step; one golem per jukebox -->
    <div class="abs" style="left:56px; top:540px; width:806px; height:270px;">
      <div class="abs" style="left:0; top:0; background:#6484A8; border:2.6px solid #3A4A64; border-radius:8px; padding:6px 14px;">{head("ON THE BEAT")}</div>
      <div class="abs" style="left:230px; top:2px;">{cipher(["A SONG STARTS ONLY ON THE BEAT", "OF THE DAY CLOCK"], 2, (70, 100, 140))}</div>
      <svg class="abs" style="left:0; top:78px;" width="806" height="30">
        <line x1="0" y1="20" x2="806" y2="20" stroke="{INK}" stroke-width="2"/>
        {"".join(f'<line x1="{x}" y1="{10 if x % 110 == 0 else 14}" x2="{x}" y2="26" stroke="{INK}" stroke-width="{2.4 if x % 110 == 0 else 1.2}"/>' for x in range(0, 807, 22))}
      </svg>
      {"".join(f'<div class="dash" style="left:{bx + 34}px; top:100px; height:12px;"></div><div class="abs" style="left:{bx + 24}px; top:110px;">{small_strip}</div>{stand(R, B, "amethyst_singing", bx + 50, 216, 60, 70)}' for bx in beat_x)}
    </div>

    <!-- tune: a shard steps the song a semitone, not used up; 25 pitches, round again past the top -->
    <div class="card" style="left:56px; top:842px; width:420px; height:274px;">
      <div class="card-head">{head("TUNE")}<img class="px" src="{I['amethyst_shard']}" style="width:22px;" /></div>
      <div class="abs" style="left:26px; top:80px; display:flex; align-items:center; gap:6px; background:#EAE4F4; border:2.4px solid {INK}; border-radius:10px; padding:6px 10px;">{mouse()}<img class="px" src="{I['amethyst_shard']}" style="width:44px;" /></div>
      <div class="abs" style="left:178px; top:96px;">{arrow}</div>
      <div class="abs" style="left:256px; top:52px;">{pitch_dial(140)}</div>
      <div class="abs" style="left:26px; top:170px;">{cipher(["ONE STEP UP EACH CLICK", "PAST THE TOP IT WRAPS", "THE [AMETHYST SHARD] IS KEPT"], 2)}</div>
    </div>

    <!-- a disc playing nearby: it stops and dances until the disc ends -->
    <div class="card" style="left:496px; top:842px; width:340px; height:274px;">
      <div class="card-head slate">{head("DISC")}<img class="px" src="{I['music_disc_cat']}" style="width:22px;" /></div>
      <img class="abs px" src="{B['jukebox']}" style="left:30px; top:156px; width:90px;" />
      <img class="abs px" src="{I['music_disc_cat']}" style="left:54px; top:122px; width:40px;" />
      <div class="abs" style="left:124px; top:164px;">{arcs(48)}</div>
      <img class="abs" src="{R['amethyst_dancing']}" style="left:196px; top:118px; width:120px;" />
      <div class="abs" style="left:26px; top:54px;">{cipher(["A DISC NEARBY", "AND IT DANCES TILL IT ENDS"], 2, (70, 100, 140))}</div>
    </div>

    <svg class="corner" style="right:0;" viewBox="0 0 96 96"><polygon points="96,0 96,96 0,96" fill="#9EB2C8" stroke="#242834" stroke-width="3"/>
      <text x="66" y="80" text-anchor="middle" font-size="34" font-weight="900" fill="#fff" stroke="#242834" stroke-width="5" paint-order="stroke">13</text></svg>
  </section>
</div>
{gb.render_notes(NOTES)}
{gb.print_layer()}
</body></html>
"""


def render_amethyst_poster(out_png: Path) -> Path:
    renders = {k: _b64_png(REPO / "build/posters/renders_tunic" / f"{k}.png")
               for k in ("amethyst_waiting", "amethyst_listening", "amethyst_singing", "amethyst_dancing", "amethyst_chime")}
    blocks = {k: _b64_png(REPO / "build/posters/blocks_tunic" / f"{k}.png")
              for k in ("carved_pumpkin", "amethyst_block", "note_block", "jukebox")}
    items = {k: _vanilla_item_uri(k) for k in ("amethyst_shard", "music_disc_cat", "oak_door")}
    for k in ("amethyst_waiting", "amethyst_singing"):
        with Image.open(REPO / "build/posters/renders_tunic" / f"{k}.png") as im:
            SIZES[k] = im.size
    with Image.open(REPO / "build/posters/blocks_tunic/jukebox.png") as im:
        SIZES["jukebox"] = im.size
    html = build_amethyst_html(renders, blocks, items)
    out_png.parent.mkdir(parents=True, exist_ok=True)
    html_out = out_png.with_suffix(".html")
    html_out.write_text(html, encoding="utf-8")
    subprocess.run([chrome(), "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--hide-scrollbars",
                    "--force-device-scale-factor=2", "--window-size=1920,1240", f"--screenshot={out_png}", f"file://{html_out}"],
                   check=True, capture_output=True)
    with Image.open(out_png) as im:
        print(f"Rendered Amethyst Golem spread: {out_png} ({im.size[0]}x{im.size[1]})")
    return out_png


if __name__ == "__main__":
    render_amethyst_poster(REPO / "build/posters/amethyst_golem_poster.png")
