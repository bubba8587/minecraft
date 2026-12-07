#!/usr/bin/env python3
# dte:B20
"""Fetch Modrinth 26.3 Fabric mods into build/compat-mods/ and run our game tests with them loaded (-PextraMods).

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
import json
import os
import re
import subprocess
import sys
import time
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE_DIR = os.path.join(ROOT, "build", "compat-mods")
MC_VERSION = "26.3"
UA = "bubba8587-minecraft-compat-test/1.0"
SKIP_PROJECTS = {
	"P7dR8mSH",  # fabric-api
	"fabric-api",
}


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


def api_get(path):
	req = urllib.request.Request("https://api.modrinth.com/v2" + path, headers={"User-Agent": UA})
	with urllib.request.urlopen(req, timeout=20) as r:
		return json.loads(r.read())


def fetch_mod(slug_or_id, visited, version_id=None):
	if slug_or_id in visited or slug_or_id in SKIP_PROJECTS:
		return []
	visited.add(slug_or_id)
	if version_id:
		# The exact build a dependent mod pins (a newer one can break it)
		ver = api_get(f"/version/{urllib.parse.quote(version_id)}")
	else:
		q = urllib.parse.urlencode({"loaders": '["fabric"]', "game_versions": f'["{MC_VERSION}"]'})
		versions = api_get(f"/project/{urllib.parse.quote(slug_or_id)}/version?{q}")
		if not versions:
			raise RuntimeError(f"no {MC_VERSION} Fabric build on Modrinth for '{slug_or_id}'")
		ver = versions[0]
	proj_id = ver.get("project_id")
	if proj_id:
		visited.add(proj_id)
	f = next((x for x in ver["files"] if x.get("primary")), ver["files"][0])
	os.makedirs(CACHE_DIR, exist_ok=True)
	dest = os.path.join(CACHE_DIR, f["filename"])
	if not os.path.exists(dest):
		print(f"[compat] downloading {slug_or_id} {ver['version_number']} -> {f['filename']}")
		req = urllib.request.Request(f["url"], headers={"User-Agent": UA})
		with urllib.request.urlopen(req, timeout=60) as r, open(dest, "wb") as out:
			out.write(r.read())
	else:
		print(f"[compat] cached {slug_or_id} {ver['version_number']} ({f['filename']})")
	jars = [dest]
	for dep in ver.get("dependencies", []):
		if dep.get("dependency_type") == "required" and dep.get("project_id"):
			pid = dep["project_id"]
			if pid not in visited and pid not in SKIP_PROJECTS:
				jars.extend(fetch_mod(pid, visited, dep.get("version_id")))
	return jars


def java25(home):
	release = os.path.join(home or "", "release")
	return bool(home) and os.path.exists(release) and 'JAVA_VERSION="25' in open(release).read()


def find_pinned_version(slug, number):
	q = urllib.parse.urlencode({"loaders": '["fabric"]', "game_versions": f'["{MC_VERSION}"]'})
	versions = api_get(f"/project/{urllib.parse.quote(slug)}/version?{q}")
	# Exact, then the number with a loader/game suffix ("2.0.6-fabric-26.3", "2.0.6+26.3"); never a substring ("2.0.6" in "12.0.65")
	for pred in (
		lambda v: v.get("version_number") == number,
		lambda v: v.get("version_number", "").startswith((number + "-", number + "+")),
	):
		match = next((v for v in versions if pred(v)), None)
		if match:
			return match
	raise RuntimeError(f"no {MC_VERSION} Fabric build matching '{number}' on Modrinth for '{slug}'")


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

	visited = set()
	jars = []
	# Pinned mods first (slug@version), so a dependency named here wins over its newest build
	for slug in sorted(slugs, key=lambda x: "@" not in x):
		name, _, number = slug.partition("@")
		if number:
			ver = find_pinned_version(name, number)
			jars.extend(fetch_mod(name, visited, ver["id"]))
		else:
			jars.extend(fetch_mod(slug, visited))

	env = dict(os.environ)
	if os.path.isdir("/opt/jdk25") and not java25(env.get("JAVA_HOME")):
		env["JAVA_HOME"] = "/opt/jdk25"
	elif os.path.isdir(os.path.expanduser("~/.jdks/jdk25")) and not java25(env.get("JAVA_HOME")):
		env["JAVA_HOME"] = os.path.expanduser("~/.jdks/jdk25")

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
