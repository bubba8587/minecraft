# dte:B20
"""Fetch Modrinth 26.3 Fabric mods (and their required dependencies) into build/compat-mods/, shared by
tools/compat-test.py and tools/probe.py.

    jars = fetch_all(["lithostitched@2.0.6", "tectonic"])   # slug or slug@version; pinned ones first

Jars are cached under build/compat-mods/ (gitignored) so repeat runs don't re-download.
"""
import json
import os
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


def fetch_all(slugs):
	"""Every jar for these slugs (slug or slug@version) and their required dependencies. Pinned mods go first, so a
	dependency named here wins over its newest build."""
	visited = set()
	jars = []
	for slug in sorted(slugs, key=lambda x: "@" not in x):
		name, _, number = slug.partition("@")
		if number:
			jars.extend(fetch_mod(name, visited, find_pinned_version(name, number)["id"]))
		else:
			jars.extend(fetch_mod(slug, visited))
	return jars


def java25(home):
	release = os.path.join(home or "", "release")
	return bool(home) and os.path.exists(release) and 'JAVA_VERSION="25' in open(release).read()


def gradle_env():
	"""os.environ with JAVA_HOME pointed at a Java 25 if the current one isn't."""
	env = dict(os.environ)
	if os.path.isdir("/opt/jdk25") and not java25(env.get("JAVA_HOME")):
		env["JAVA_HOME"] = "/opt/jdk25"
	elif os.path.isdir(os.path.expanduser("~/.jdks/jdk25")) and not java25(env.get("JAVA_HOME")):
		env["JAVA_HOME"] = os.path.expanduser("~/.jdks/jdk25")
	return env
