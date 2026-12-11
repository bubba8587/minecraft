#!/usr/bin/env python3
# dte:A2
"""Run every Bubba's mod on a real dedicated server and find a real source for everything they add (specs/quality/world-audit.md).

  python3 tools/world-audit.py              build, start the server, audit, smoke our mobs, stop
  options: --no-build   use the jars already built
           --seed N     world seed (default the natural world's)
           --keep       keep build/worldaudit-server

Prints what has no source in the world, our mobs' and structures' finds, and every server log error or warning that
names one of our mods. The full report: build/worldaudit/report.json (items, enchantments, entities, structures, blocks,
variants) and all-finds.json (every item seen, ours and vanilla, with up to 12 sources each).
"""
import importlib.util, json, re, shutil, subprocess, sys, time
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("buildtw", TOOLS / "build-testworld.py")
tw = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(tw)
packtest = tw.packtest
ROOT = tw.ROOT
WORK = ROOT / "build" / "worldaudit-server"
OUT = ROOT / "build" / "worldaudit"
SEED = 20261122
# Creative-only by design, like vanilla's: spawn eggs.
CREATIVE_ONLY = re.compile(r"_spawn_egg$")


def audit_jar():
    mc = packtest.props()["minecraft_version"]
    found = [j for j in (ROOT / "mods" / "worldaudit" / "build" / "libs").glob(f"worldaudit-*+{mc}.jar") if "sources" not in j.name]
    if not found:
        sys.exit("no worldaudit jar; run without --no-build")
    return max(found, key=lambda p: p.stat().st_mtime)


def prepare(seed, jars):
    p = packtest.props()
    mc, loader = p["minecraft_version"], p["loader_version"]
    launcher = packtest.fabric_server(mc, loader)
    fapi = packtest.modrinth_file(packtest.FABRIC_API, mc, p["fabric_api_version"])
    for child in (WORK.iterdir() if WORK.is_dir() else []):
        if child.name not in ("libraries", "versions", ".fabric"):
            shutil.rmtree(child) if child.is_dir() else child.unlink()
    (WORK / "mods").mkdir(parents=True, exist_ok=True)
    for j in [fapi, *jars]:
        shutil.copy(j, WORK / "mods" / j.name)
    (WORK / "eula.txt").write_text("eula=true\n")
    (WORK / "server.properties").write_text(
        f"online-mode=false\nwhite-list=false\nserver-port={packtest.free_port()}\nspawn-protection=0\n"
        f"level-name=world\nlevel-seed={seed}\nlevel-type=minecraft\\:normal\n"
        "generate-structures=true\ngamemode=survival\ndifficulty=normal\nmax-tick-time=-1\n"
        "view-distance=4\nsimulation-distance=4\nsync-chunk-writes=false\npause-when-empty-seconds=-1\n")
    return mc, launcher, fapi


def ask(s, cmd, until, secs):
    start = len(s.log)
    s.raw(cmd)
    if not s.read_until(until, secs):
        s.fail(f"no end to: {cmd}")
    return s.log[start:]


def main(argv):
    build, keep, seed = True, False, SEED
    it = iter(argv)
    for a in it:
        if a == "--no-build": build = False
        elif a == "--keep": keep = True
        elif a == "--seed": seed = int(next(it))
        elif a == "--outposts" or a.startswith("--sites="): pass
        else: sys.exit(__doc__)
    tw.java()
    if build:
        gw = ROOT / "gradlew"
        tasks = [f":{m}:assemble" for m in tw.MODS] + [":stormiesspiders:assemble", ":worldaudit:assemble"]
        if subprocess.run([str(gw), *tasks, "--console=plain", "-q"], cwd=ROOT).returncode:
            sys.exit("build failed")
    jars = tw.mod_jars() + [audit_jar()]
    mc, launcher, fapi = prepare(seed, jars)
    print(f"Minecraft {mc}, seed {seed}; mods: {', '.join(j.name for j in [fapi, *jars])}")
    t0 = time.time()
    s = tw.Server(WORK, launcher, 600, xmx="4G")
    print(f"server started in {time.time() - t0:.0f} s")
    sites = [a for a in sys.argv if a.startswith("--sites=")]
    if sites:
        for spec in sites[0][8:].split(","):
            biome, r = spec.split(":")
            for l in ask(s, f"worldaudit sites {biome} {r}", lambda l: "worldaudit sites " in l and ": " in l.split("worldaudit sites ", 1)[1], 3600):
                if "worldaudit sites " in l and "System chat" in l:
                    print(l.split("]: ", 1)[-1])
        s.stop()
        return
    if "--outposts" in sys.argv:
        for l in ask(s, "worldaudit outposts", lambda l: "worldaudit outposts:" in l, 1800):
            if "worldaudit outposts:" in l:
                print(l.split("]: ", 1)[-1])
        s.stop()
        return
    ask(s, "worldaudit run", lambda l: "worldaudit done" in l, 5400)
    report = json.loads((WORK / "worldaudit" / "report.json").read_text())
    # Smoke: every mob of ours summoned in a loaded spot, ticking for 30 s, then removed.
    s.run([("smoke", "forceload add 0 0 47 47")])
    for e in report["entities"]:
        s.raw(f"execute positioned 24 200 24 run summon {e}")
    s.read_until(lambda l: False, 30)
    for ns in report["namespaces"]:
        s.raw(f"kill @e[type=!player,x=0,z=0,dx=48,dy=400,dz=48,y=-64]")
    s.read_until(lambda l: False, 3)
    s.stop()
    s.save_log()
    OUT.mkdir(parents=True, exist_ok=True)
    for f in ("report.json", "all-finds.json"):
        shutil.copy(WORK / "worldaudit" / f, OUT / f)
    shutil.copy(WORK / "console.log", OUT / "console.log")
    summary(report, s.log)
    if not keep:
        for child in WORK.iterdir():
            if child.name not in ("libraries", "versions", ".fabric"):
                shutil.rmtree(child) if child.is_dir() else child.unlink()


# Made by a player from things the world has, or spawned by our code when a player is near: how, what it needs that the
# audit checks, and the game test that proves the mechanism.
MADE = {
    "bubbas_infused_gems:infused_gem": ("brewed: a potion and a base gem in a brewing stand", "item bubbas_infused_gems:gem", "brewingStandAcceptsAndBrews"),
    "bubbas_world_tweaks:rope": ("woven: wool in a loom", None, "loomTurnsWoolIntoTwoRopeAndVineIntoSwingingVine"),
    "bubbas_world_tweaks:swinging_vine": ("woven: a vine in a loom", None, "loomTurnsWoolIntoTwoRopeAndVineIntoSwingingVine"),
    "bubbas_world_tweaks:amethyst_golem": ("built: a pumpkin on an amethyst block", None, "amethystGolemRecordsAndSings"),
    "bubbas_world_tweaks:scuttler_golem": ("built: a pumpkin and two sculk in a line", None, "pumpkinOnSculkBuildsAScuttler"),
    "bubbas_world_tweaks:stoker_golem": ("built: a pumpkin on chiseled polished blackstone", None, "pumpkinOnBlackstoneBuildsAStoker"),
    "bubbas_world_tweaks:tether_golem": ("built: a pumpkin on a lodestone", None, "builtOnLodestoneKeepsBaseIntact"),
    "bubbas_world_tweaks:glimmer": ("an allay given glowstone dust (sneak)", None, "allayTransformsIntoGlimmer"),
    "bubbas_world_tweaks:lava_geyser": ("lava over magma erupts (the Nether's lava seas)", None, "lavaGeyserLiftsAndBoosts"),
    "bubbas_reworked_mobs:soulfire_charge": ("shot by Soulfire Blazes", "entity bubbas_reworked_mobs:soulfire_blaze", "chargePlacesSoulFireOnSoulSandFireOnNetherrack"),
    "bubbas_reworked_mobs:silk_cocoon": ("a giant spider wraps what it snatches", "entity bubbas_reworked_mobs:giant_spider", "giantCocoon"),
    "bubbas_reworked_mobs:zombified_boss_piglin": ("the Boss Piglin brought to the Overworld zombifies", "entity bubbas_reworked_mobs:boss_piglin", "zombifiesIntoTheZombifiedBoss"),
    "bubbas_wanderings:wandering_apothecary": ("vanilla's wandering trader spawner picks one of the four wanderers", None, "sharedPoolDrawsAllFourWanderingTypes"),
    "bubbas_wanderings:wandering_drover": ("vanilla's wandering trader spawner picks one of the four wanderers", None, "sharedPoolDrawsAllFourWanderingTypes"),
    "bubbas_wanderings:wandering_explorer": ("vanilla's wandering trader spawner picks one of the four wanderers", None, "sharedPoolDrawsAllFourWanderingTypes"),
}
for v in ("zombie", "husk", "stray", "drowned", "skeleton", "frostbite"):
    MADE[f"bubbas_reworked_mobs:woken_{v}"] = (f"a {v} sleeper wakes", f"block bubbas_reworked_mobs:{v}_sleeper", "awakenWakesNearNeighbours")


def needs_met(r, need):
    if need is None:
        return True
    kind, what = need.split(" ", 1)
    if kind == "item":
        return bool(r["items"].get(what))
    if kind == "block":
        return bool(r["blocks_in_world"].get(what))
    e = r["entities"].get(what, {})
    return bool(e.get("seen") or e.get("natural"))


def summary(r, log):
    items = r["items"]
    missing = [i for i, src in items.items() if not src and not CREATIVE_ONLY.search(i) and i not in MADE]
    print("\n== every item of ours and where it was found (first two sources)")
    for i, src in items.items():
        if CREATIVE_ONLY.search(i):
            continue
        how = " | ".join(src[:2]) if src else ("MADE: " + MADE[i][0] if i in MADE else "NO SOURCE")
        print(f"  {i}: {how[:300]}")
    print("\n== made by players or spawned by our code: what it needs from the world, and the test that proves it")
    for k, (how, need, test) in MADE.items():
        print(f"  {k}: {how}; needs {need or 'only vanilla things'} -> {'found' if needs_met(r, need) else 'NOT FOUND'}; test {test}")
    table_only = [i for i, src in items.items() if src and all(s.startswith("table not seen") for s in src)]
    print(f"\n== items: {len(items)} of ours; {len(items) - len(missing)} found (spawn eggs are creative-only)")
    for i in missing:
        print(f"  NO SOURCE: {i}")
    for i in table_only:
        print(f"  only from a table no real container used: {i}: {items[i][0][:120]}")
    print(f"\n== enchantments")
    for e, src in r["enchantments"].items():
        print(f"  {e}: {'NOT FOUND' if not src else src[0][:150]}")
    print(f"\n== structures")
    for k, v in r["structures"].items():
        if any(k.startswith(ns + ":") for ns in r["namespaces"]):
            print(f"  {k}: {v}")
    print(f"\n== our mobs")
    for k, v in r["entities"].items():
        how = "seen: " + v["seen"][0] if v["seen"] else "natural: " + ", ".join(v["natural"][:3]) if v["natural"] else "MADE (above)" if k in MADE else "NOT SEEN"
        print(f"  {k}: {how[:150]}")
    print(f"\n== Wander puzzle sites in the surveyed chunks")
    for k, v in r.get("wander_sites", {}).items():
        print(f"  {k}: {v}")
    src = (ROOT / "mods/bubbas_wanderings/src/main/java/io/github/bubba8587/bubbas_wanderings/site/Site.java").read_text()
    enum = src[src.index("public enum Kind"):]
    kinds = [k.lower() for k in re.findall(r"^\t\t([A-Z_]+)[,;]", enum, re.M)]
    for k in kinds:
        if k not in r.get("wander_sites", {}):
            print(f"  {k}: NONE FOUND")
    print(f"\n== notes")
    for n in r["notes"]:
        print(f"  {n[:200]}")
    ours = tuple(r["namespaces"]) + ("worldaudit", "stormies")
    bad = [l for l in log if ("/ERROR]" in l or "/WARN]" in l or "Exception" in l) and any(n in l.lower() for n in ours)]
    errors = [l for l in log if "/ERROR]" in l]
    print(f"\n== server log: {len(errors)} errors, {len(bad)} errors or warnings naming our mods")
    for l in bad[:40]:
        print(f"  {l[:220]}")
    print(f"\nfull report: {OUT.relative_to(ROOT)}/report.json, all-finds.json, console.log")


if __name__ == "__main__":
    main(sys.argv[1:])
