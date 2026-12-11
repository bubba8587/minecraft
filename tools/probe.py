#!/usr/bin/env python3
# dte:A2
"""Playtest mirror: rebuild the owner's world here (same seed, every Bubba's mod, extra Modrinth mods) and see what they see.

    python3 tools/probe.py --seed <seed> --pos <x> <y> <z> --rot <yaw> <pitch> [--mods slug[@version] ...]
                           [--radius 12] [--render 8] [--fov 70] [--size 1280x720] [--out <png>]

Example (Lithostitched 2.0.8 crashes Tectonic 3.1.0+beta2, so pin 2.0.6):
    python3 tools/probe.py --seed -2133377435 --pos 874 75 549 --rot -143.7 40.1 --mods lithostitched@2.0.6 tectonic explorify

--pos and --rot are F3's "XYZ" (feet) and "Facing" (yaw / pitch). It makes a normal-preset world with structures, at noon,
in spectator, teleports there, waits for chunks to render and takes a screenshot (copied to --out; the run's screenshots
folder is then deleted). It prints every structure start reaching within --radius chunks (ours and vanilla's: id, start
chunk, piece centres), every Wanderings site record in those chunks, and our structure sets' placement (spacing,
separation, salt) as the game actually loaded it. Runs the Wanderings client part "probe" with -PallOurMods.
"""
import argparse
import glob
import json
import os
import shutil
import subprocess
import sys
import time

from modrinth_fetch import ROOT, fetch_all, gradle_env

MOD = "bubbas_wanderings"
DEFAULT_OUT = os.path.join(ROOT, "build", "probe.png")  # one file, overwritten each run


def main():
	ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
	ap.add_argument("--seed", required=True)
	ap.add_argument("--pos", nargs=3, type=float, required=True, metavar=("X", "Y", "Z"))
	ap.add_argument("--rot", nargs=2, type=float, default=[0.0, 0.0], metavar=("YAW", "PITCH"))
	ap.add_argument("--mods", nargs="*", default=[], help="extra Modrinth mods: slug or slug@version")
	ap.add_argument("--radius", type=int, default=12, help="chunks around --pos to list structures and sites in")
	ap.add_argument("--render", type=int, default=8, help="render distance in chunks (each step up costs generation time)")
	ap.add_argument("--fov", type=int, default=70)
	ap.add_argument("--dim", default="minecraft:overworld", help="dimension, e.g. minecraft:the_nether")
	ap.add_argument("--size", default="1280x720")
	ap.add_argument("--out", default=DEFAULT_OUT)
	ap.add_argument("--log", action="store_true", help="print the Gradle output tail even on success")
	a = ap.parse_args()
	width, height = (int(v) for v in a.size.lower().split("x"))

	jars = fetch_all(a.mods)
	run_dir = os.path.join(ROOT, "mods", MOD, "build", "run", "clientGameTest")
	probe_dir = os.path.join(ROOT, "mods", MOD, "build", "probe")
	os.makedirs(probe_dir, exist_ok=True)
	params = os.path.join(probe_dir, "probe.json")
	with open(params, "w") as f:
		json.dump({"seed": a.seed, "x": a.pos[0], "y": a.pos[1], "z": a.pos[2], "yaw": a.rot[0], "pitch": a.rot[1],
			"radius": a.radius, "render": a.render, "dim": a.dim, "fov": a.fov, "width": width, "height": height}, f)
	shots = os.path.join(run_dir, "screenshots")
	shutil.rmtree(shots, ignore_errors=True)

	gradlew = os.path.join(ROOT, "gradlew.bat" if os.name == "nt" else "gradlew")
	cmd = [gradlew, f":{MOD}:runClientGameTest", "-PclientTests=probe", f"-Pprobe={params}", "-PallOurMods", "--console=plain"]
	if jars:
		cmd.append(f"-PextraMods={';'.join(jars)}")
	if os.name != "nt" and not os.environ.get("DISPLAY") and shutil.which("xvfb-run"):
		cmd = ["xvfb-run", "-a", "-s", "-screen 0 1920x1080x24"] + cmd
	print(f"[probe] seed {a.seed} at {' '.join(f'{v:g}' for v in a.pos)} facing {a.rot[0]:g} / {a.rot[1]:g}, "
		f"extra mods: {', '.join(a.mods) or 'none'}")
	t0 = time.time()
	proc = subprocess.run(cmd, cwd=ROOT, env=gradle_env(), capture_output=True, text=True)
	took = time.time() - t0

	log = os.path.join(run_dir, "logs", "latest.log")
	if os.path.exists(log):
		with open(log, errors="replace") as f:
			for l in f:
				if "[probe] " in l:
					print(l.split("[probe] ", 1)[1].rstrip())

	pngs = sorted(glob.glob(os.path.join(shots, "*probe*.png")), key=os.path.getmtime)
	if pngs:
		os.makedirs(os.path.dirname(os.path.abspath(a.out)), exist_ok=True)
		shutil.copyfile(pngs[-1], a.out)
		print(f"[probe] screenshot: {a.out}")
	shutil.rmtree(shots, ignore_errors=True)

	if proc.returncode != 0 or a.log:
		print(f"[probe] gradle {'failed' if proc.returncode else 'done'} ({took:.0f}s); last lines:")
		for l in (proc.stdout + "\n" + proc.stderr).splitlines()[-40:]:
			print("  " + l)
	else:
		print(f"[probe] done ({took:.0f}s)")
	return 0 if proc.returncode == 0 and pngs else 1


if __name__ == "__main__":
	sys.exit(main())
