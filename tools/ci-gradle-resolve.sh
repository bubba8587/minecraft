#!/usr/bin/env bash
# dte:A4
# CI: resolve Gradle's settings plugins before the build, retrying when the plugin portal drops a request.
set -uo pipefail
for i in 1 2 3 4; do
	./gradlew --no-configuration-cache help -q && exit 0
	if [ "$i" -lt 4 ]; then
		echo "plugin resolution failed (try $i), retrying in $((i * 15)) s" >&2
		sleep $((i * 15))
	fi
done
exit 1
