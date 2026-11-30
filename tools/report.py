#!/usr/bin/env python3
# dte:A2
"""Run a mod's report game tests and print what they wrote: numbers and timelines as text, no client.

    python3 tools/report.py <mod> [name]     e.g. tools/report.py mining curve, tools/report.py mobs
    python3 tools/report.py --list           every report, per mod

<mod> is a mod folder (bubbas_reworked_mining) or any unique part of one (mining). [name] is a report test method
(`curve` runs MiningReports.curve); without it every report of the mod runs. A server boot, about 20 s.

A report that a spec shows is pasted into it between `<!-- report:<file> -->` and `<!-- /report:<file> -->`
(the file name without .md), so the spec always shows what the code does. --no-specs leaves specs alone.
How reports work and when to write one: specs/quality.md "Reports".
"""
import os
import re
import subprocess
import sys
import time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def mods():
	return sorted(d for d in os.listdir(os.path.join(ROOT, "mods")) if os.path.isfile(os.path.join(ROOT, "mods", d, "build.gradle")))


def find_mod(part):
	exact = [m for m in mods() if m == part]
	if exact:
		return exact[0]
	hits = [m for m in mods() if part in m]
	if len(hits) != 1:
		sys.exit(f"'{part}' matches {hits or 'no mod'}; name one of: {', '.join(mods())}")
	return hits[0]


def report_classes(mod):
	path = os.path.join(ROOT, "mods", mod, "src", "gametest", "resources", "fabric.mod.json")
	if not os.path.exists(path):
		return []
	text = open(path, encoding="utf-8").read()
	m = re.search(r'"bubba-report-gametest"\s*:\s*\[(.*?)\]', text, re.S)
	return re.findall(r'"([\w.$]+)"', m.group(1)) if m else []


def list_reports():
	for mod in mods():
		for cls in report_classes(mod):
			src = os.path.join(ROOT, "mods", mod, "src", "gametest", "java", *cls.split(".")) + ".java"
			names = re.findall(r"@GameTest[^\n]*\n\s*public void (\w+)", open(src, encoding="utf-8").read()) if os.path.exists(src) else []
			print(f"{mod}: {cls.rsplit('.', 1)[-1]}: {', '.join(names)}")


def java25(home):
	release = os.path.join(home or "", "release")
	return bool(home) and os.path.exists(release) and 'JAVA_VERSION="25' in open(release).read()


def snake(name):
	return re.sub(r"(?<!^)(?=[A-Z])", "_", name).lower()


def paste_into_specs(name, text):
	start, end = f"<!-- report:{name} -->", f"<!-- /report:{name} -->"
	changed = []
	for dirpath, _, files in os.walk(os.path.join(ROOT, "specs")):
		for f in files:
			if not f.endswith(".md"):
				continue
			p = os.path.join(dirpath, f)
			s = open(p, encoding="utf-8").read()
			if start not in s or end not in s:
				continue
			new = re.sub(re.escape(start) + r".*?" + re.escape(end), lambda _: f"{start}\n{text.rstrip()}\n{end}", s, flags=re.S)
			if new != s:
				open(p, "w", encoding="utf-8").write(new)
				changed.append(os.path.relpath(p, ROOT))
	return changed


def main():
	args = [a for a in sys.argv[1:] if not a.startswith("--")]
	if "--list" in sys.argv:
		list_reports()
		return 0
	if not args:
		print(__doc__)
		return 2
	mod = find_mod(args[0])
	if not report_classes(mod):
		sys.exit(f"{mod} has no report tests yet (a class under \"bubba-report-gametest\"; specs/quality.md \"Reports\")")
	which = snake(args[1]) if len(args) > 1 else "all"
	env = dict(os.environ)
	if os.path.isdir("/opt/jdk25") and not java25(env.get("JAVA_HOME")):
		env["JAVA_HOME"] = "/opt/jdk25"
	gradlew = os.path.join(ROOT, "gradlew.bat" if os.name == "nt" else "gradlew")
	t0 = time.time()
	proc = subprocess.run([gradlew, f":{mod}:runGameTest", f"-Preport={which}", "--console=plain", "-q"], cwd=ROOT, env=env,
			capture_output=True, text=True)
	took = time.time() - t0
	out_dir = os.path.join(ROOT, "mods", mod, "build", "reports", "bubba")
	files = sorted(os.listdir(out_dir)) if os.path.isdir(out_dir) else []
	if proc.returncode != 0 or not files:
		tail = "\n".join((proc.stdout + proc.stderr).splitlines()[-40:])
		print(tail)
		print(f"\nreport run failed or wrote nothing ({took:.0f} s); log: mods/{mod}/build/run/gameTest/logs/latest.log")
		return 1
	for f in files:
		text = open(os.path.join(out_dir, f), encoding="utf-8").read()
		print(f"## {f[:-3]}  (mods/{mod}/build/reports/bubba/{f})\n")
		print(text)
		if "--no-specs" not in sys.argv:
			for spec in paste_into_specs(f[:-3], text):
				print(f"(updated the report block in {spec})")
	print(f"({took:.0f} s)")
	return 0


if __name__ == "__main__":
	sys.exit(main())
