#!/usr/bin/env python3
# dte:A1
"""Search Modrinth for existing projects before building something (specs/prior-art.md).

  python3 tools/prior-art.py "<idea in a few words>" [--type mod|datapack|resourcepack|shader] [--limit N] [--all-versions]

Prints the most relevant projects with downloads, whether they have a build for our
Minecraft version, license and source link. Projects with source code are the ones to
study or depend on. Standard library only.
"""
import sys as _sys
try:  # Windows consoles default to a legacy code page; mod descriptions contain emoji
    _sys.stdout.reconfigure(encoding='utf-8', errors='replace')
except AttributeError:
    pass
import argparse, json, sys, urllib.parse, urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
UA = {"User-Agent": "minecraft-repo-prior-art"}


def get(path, **params):
    url = "https://api.modrinth.com/v2/" + path + ("?" + urllib.parse.urlencode(params) if params else "")
    with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
        return json.loads(r.read())


def mc_version():
    for line in (ROOT / "gradle.properties").read_text(encoding="utf-8").splitlines():
        if line.startswith("minecraft_version="):
            return line.split("=", 1)[1].strip()


def main(argv):
    parser = argparse.ArgumentParser(description="Search Modrinth for prior art.")
    parser.add_argument("query", help="Idea in a few words")
    parser.add_argument("--type", dest="ptype", default="mod", choices=("mod", "datapack", "resourcepack", "shader"))
    parser.add_argument("--limit", type=int, default=15)
    parser.add_argument("--all-versions", action="store_true", help="Include projects without a build for the target Minecraft version")
    args = parser.parse_args(argv)
    mc = mc_version()
    facets = [[f"project_type:{args.ptype}"]]
    if args.ptype == "mod":
        facets.append(["categories:fabric"])
    if not args.all_versions and mc:
        facets.append([f"versions:{mc}"])
    hits = get("search", query=args.query, facets=json.dumps(facets), limit=args.limit, index="relevance")["hits"]
    if not hits:
        print("nothing found; try other words" + ("" if args.all_versions else " or pass --all-versions"))
        return
    ids = [h["project_id"] for h in hits]
    projects = {p["id"]: p for p in get("projects", ids=json.dumps(ids))}
    print(f"{len(hits)} {args.ptype} result(s) for '{args.query}' (target Minecraft {mc}):\n")
    for h in hits:
        p = projects.get(h["project_id"], {})
        versions = p.get("game_versions", [])
        has = "yes" if mc in versions else f"no (latest {versions[-1] if versions else '?'})"
        src = p.get("source_url") or "no public source"
        lic = (p.get("license") or {}).get("id", "?")
        print(f"- {h['title']}  [{h['downloads']:,} downloads]  {mc}: {has}  license: {lic}")
        print(f"  {h['description'][:150]}")
        print(f"  https://modrinth.com/{args.ptype}/{h['slug']}   source: {src}")


if __name__ == "__main__":
    main(sys.argv[1:])
