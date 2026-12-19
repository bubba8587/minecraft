#!/usr/bin/env python3
# dte:A3
"""Build the field guides: TUNIC-style booklet spreads, one per flagship feature (specs/posters.md, "Field guides").

    python3 tools/posters/guides.py                  every model and block render, then every spread
    python3 tools/posters/guides.py stoker gems      only these spreads (renders still run first)
    python3 tools/posters/guides.py --no-renders     reuse the renders from the last run
    python3 tools/posters/guides.py --list           the spread names
    python3 tools/posters/guides.py --notes          every margin note with the spec line that makes it true
    python3 tools/posters/guides.py --links          every link between spreads; fails if a half is missing

Spreads land in build/posters/<name>_poster.png (3840x2480); each run overwrites the last.
"""
from __future__ import annotations

import subprocess
import sys
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]

# Renders the spreads read from build/posters/ (order matters: blocks first)
RENDERS = ["render_blocks", "render_carved_blocks", "render_vault_blocks", "render_golems", "render_tether",
           "render_totems", "render_bosses", "poses_stoker", "poses_scuttler", "poses_tether",
           "poses_wither_captain", "poses_boss_piglin",
           "poses_treasures", "poses_gems", "poses_soulfire", "poses_undead", "poses_lava_fishing", "poses_creepers_drowned", "poses_graveyards", "poses_camps", "poses_beacons_mining", "poses_spiders_slimes", "poses_fabricators", "poses_endermen", "poses_beginning",
           "poses_glimmer", "poses_fortresses_glider", "poses_fragments"]
SPREADS = {
    "amethyst": "tunic_amethyst", "stoker": "tunic_stoker", "scuttler": "tunic_scuttler", "tether": "tunic_tether",
    "glimmer": "tunic_glimmer", "fortresses_glider": "tunic_fortresses_glider",
    "wither_captain": "tunic_wither_captain", "boss_piglin": "tunic_boss_piglin",
    "totems": "tunic_totems", "gems": "tunic_gems", "relic_vaults": "tunic_relic_vaults", "wander": "tunic_wander",
    "soulfire": "tunic_soulfire", "checklists": "tunic_checklists",
    "undead": "tunic_undead", "lava_fishing": "tunic_lava_fishing",
    "creepers_drowned": "tunic_creepers_drowned", "graveyards": "tunic_graveyards",
    "camps": "tunic_camps", "beacons_mining": "tunic_beacons_mining",
    "spiders_slimes": "tunic_spiders_slimes", "gates": "tunic_gates", "beginning": "tunic_beginning", "after": "tunic_after",
    "fabricators": "tunic_fabricators", "endermen": "tunic_endermen",
    "front": "tunic_front", "secrets": "tunic_secrets", "memo": "tunic_memo",
}


def declared_links(path: Path) -> dict:
    """A spread's LINKS dict, read from its source without importing it (no PIL needed)."""
    import ast
    for node in ast.parse(path.read_text()).body:
        target = node.target if isinstance(node, ast.AnnAssign) else (node.targets[0] if isinstance(node, ast.Assign) else None)
        if isinstance(target, ast.Name) and target.id == "LINKS" and node.value is not None:
            return ast.literal_eval(node.value)
    return {}


def run(script: Path) -> bool:
    start = time.time()
    res = subprocess.run([sys.executable, str(script)], cwd=REPO, capture_output=True, text=True)
    status = "ok" if res.returncode == 0 else "FAILED"
    print(f"{status:6} {script.stem} ({time.time() - start:.0f} s)")
    if res.returncode != 0:
        print((res.stdout + res.stderr).strip()[-2000:])
    return res.returncode == 0


def main(argv: list[str]) -> int:
    if "--list" in argv:
        print("\n".join(SPREADS))
        return 0
    if "--notes" in argv:
        import importlib
        sys.path.insert(0, str(HERE))
        for name, module in SPREADS.items():
            for n in getattr(importlib.import_module(module), "NOTES", []):
                print(f"{name}: {n.text}\n    because {n.source}")
        return 0
    if "--links" in argv:
        import importlib
        sys.path.insert(0, str(HERE))
        import links
        shown = {name: declared_links(HERE / f"{module}.py") for name, module in SPREADS.items()}
        for link in links.LINKS:
            print(f"{link.id}: {link.a} <-> {link.b}: {link.what}\n    because {link.source}")
        errors, open_ = links.check(shown)
        for o in open_:
            print("open  ", o)
        for e in errors:
            print("ERROR ", e)
        return 1 if errors else 0
    wanted = [a for a in argv if not a.startswith("--")] or list(SPREADS)
    unknown = [w for w in wanted if w not in SPREADS]
    if unknown:
        print(f"unknown spread(s) {', '.join(unknown)}; --list names them")
        return 2
    ok = True
    if "--no-renders" not in argv:
        for r in RENDERS:
            ok &= run(HERE / "model3d" / f"{r}.py")
    for name in wanted:
        ok &= run(HERE / f"{SPREADS[name]}.py")
    print("spreads in", REPO / "build" / "posters")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
