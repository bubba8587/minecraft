#!/usr/bin/env python3
# dte:B20
"""Fetch Modrinth Fabric mods for our Minecraft version into build/compat-mods/ and run our game tests with them loaded (-PextraMods).

    python3 tools/compat-test.py <mod> <slug> [slug...] [--milestone] [--filter=<sel>] [--client=<parts>]

Examples:
    python3 tools/compat-test.py totems lithium
    python3 tools/compat-test.py beacons beyond-basic-beacons
    python3 tools/compat-test.py gems easy-magic --milestone
    python3 tools/compat-test.py mobs sodium --client=sleepers
    python3 tools/compat-test.py wanderings lithostitched@2.0.6 tectonic --client=structuresnatural   (pin a version: slug@version)

Required Modrinth dependencies (other than Fabric API) are fetched automatically. Jars are cached under
build/compat-mods/ (gitignored) so repeat runs don't re-download.
"""
import os
import subprocess
import sys
import time

from modrinth_fetch import ROOT, fetch_all, gradle_env


def mods():
	return sorted(d for d in os.listdir(os.path.join(ROOT, "mods"))
		if os.path.isfile(os.path.join(ROOT, "mods", d, "build.gradle")))


def find_mod(part):
	exact = [m for m in mods() if m == part]
	if exact:
		return exact[0]
	hits = [m for m in mods() if part in m]
	if len(hits) != 1:
		sys.exit(f"'{part}' matches {hits or 'no mod'}; name one of: {', '.join(mods())}")
	return hits[0]


def main():
	args = sys.argv[1:]
	if len(args) < 2 or "-h" in args or "--help" in args:
		print(__doc__)
		return 2
	flags = [a for a in args if a.startswith("--")]
	pos = [a for a in args if not a.startswith("--")]
	mod = find_mod(pos[0])
	slugs = pos[1:]
	milestone = "--milestone" in flags
	filt = next((a.split("=", 1)[1] for a in flags if a.startswith("--filter=")), None)
	client = next((a.split("=", 1)[1] for a in flags if a.startswith("--client=")), None)
	with_flags = [f"-P{a[2:]}" for a in flags if a.startswith("--with")]

	jars = fetch_all(slugs)
	env = gradle_env()

	gradlew = os.path.join(ROOT, "gradlew.bat" if os.name == "nt" else "gradlew")
	task = f":{mod}:runClientGameTest" if client is not None else f":{mod}:runGameTest"
	cmd = [gradlew, task, f"-PextraMods={';'.join(jars)}", "--console=plain"]
	if client is not None:
		if client:
			cmd.append(f"-PclientTests={client}")
	else:
		cmd.append("-PrerunGametests")
		if milestone:
			cmd.append("-PmilestoneTests")
		if filt:
			if ":" not in filt:
				filt = f"{mod}-test:{filt}"
			cmd.append(f"-PgametestFilter={filt}")
	cmd.extend(with_flags)

	t0 = time.time()
	proc = subprocess.run(cmd, cwd=ROOT, env=env, capture_output=True, text=True)
	took = time.time() - t0
	label = f"{mod} + {'+'.join(slugs)}"
	if proc.returncode == 0:
		print(f"PASS {label} ({took:.1f}s)")
		return 0
	print(f"FAIL {label} ({took:.1f}s)")
	out = proc.stdout + "\n" + proc.stderr
	for line in out.splitlines()[-50:]:
		print("  " + line)
	return 1


if __name__ == "__main__":
	sys.exit(main())
