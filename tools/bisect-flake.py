#!/usr/bin/env python3
"""Find which test class makes a flaky game test fail (specs/quality.md, "Bisecting a flake").

Runs the flaky test beside halves of its mod's other game test classes, keeping the half it still fails beside,
until one class is left. A step counts as failing once the flaky test fails in any of its runs.

  python3 tools/bisect-flake.py bubbas_reworked_mobs creeper_minds_game_test_backs_off_in_the_open_without_zig_zagging
  python3 tools/bisect-flake.py <mod> <test id> --runs 4 --start-runs 6
"""
import argparse
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def snake(name):
	return re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", name).lower()


def classes(mod):
	"""Every class in the mod's game test sources (its own and the shared ones) that holds a @GameTest."""
	roots = [ROOT / "mods" / mod / "src" / "gametest" / "java", ROOT / "gradle" / "shared-gametest" / "java"]
	out = []
	for root in roots:
		for f in sorted(root.rglob("*.java")):
			if "@GameTest" in f.read_text(encoding="utf-8") and "ClientGameTest" not in f.name:
				out.append(snake(f.stem))
	return out


def run(mod, selectors, test):
	"""One server game test run of these selectors; True if the flaky test failed in it."""
	flt = ",".join(f"{mod}-test:{s}" for s in selectors)
	cmd = ["./gradlew", f":{mod}:runGameTest", f"-PgametestFilter={flt}", "-PrerunGametests", "-PmilestoneTests", "-q"]
	env = dict(os.environ)
	if Path("/opt/jdk25").is_dir():
		env["JAVA_HOME"] = "/opt/jdk25"
	p = subprocess.run(cmd, cwd=ROOT, capture_output=True, text=True, env=env)
	out = p.stdout + p.stderr
	failed = re.search(rf"{re.escape(mod)}-test:{re.escape(test)}\S* failed at", out) is not None
	if not failed and "required tests passed" not in out and "required tests failed" not in out:
		sys.exit("the test run didn't finish:\n" + out[-3000:])
	return failed


def fails(mod, test, others, runs, label):
	selectors = [test] + [c + "_*" for c in others]
	for i in range(runs):
		if run(mod, selectors, test):
			print(f"  {label}: failed on run {i + 1}", flush=True)
			return True
	print(f"  {label}: passed {runs} of {runs}", flush=True)
	return False


def main():
	ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
	ap.add_argument("mod")
	ap.add_argument("test", help="the flaky test's id without the namespace, e.g. creeper_minds_game_test_backs_off_...")
	ap.add_argument("--runs", type=int, default=4, help="runs per half before calling it clean")
	ap.add_argument("--start-runs", type=int, default=6, help="runs of the whole set to see it fail first")
	a = ap.parse_args()
	others = classes(a.mod)
	print(f"{a.test}: {len(others)} classes (its own included)", flush=True)
	if fails(a.mod, a.test, [], a.runs, "alone"):
		print("It fails alone: not an interaction. Loop it alone (docs/process/fixing.md).")
		return
	if not fails(a.mod, a.test, others, a.start_runs, "beside every class"):
		print("No failure beside every class: too rare to bisect at these run counts.")
		return
	while len(others) > 1:
		half = len(others) // 2
		left, right = others[:half], others[half:]
		if fails(a.mod, a.test, left, a.runs, f"beside {len(left)}: {left[0]} .. {left[-1]}"):
			others = left
		elif fails(a.mod, a.test, right, a.runs, f"beside {len(right)}: {right[0]} .. {right[-1]}"):
			others = right
		else:
			print("Neither half alone makes it fail: it takes classes from both, or it's rarer than these runs catch.")
			print("Last failing set: " + ", ".join(others))
			return
	print(f"Fails beside: {others[0]}")


if __name__ == "__main__":
	main()
