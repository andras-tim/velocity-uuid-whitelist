#!/bin/sh
# Starts a real Velocity with the built plugin and checks that it loads and reads its player list.
# usage: scripts/smoke-test.sh <plugin jar>
# Needs Java 25, curl and python3. Velocity: the API version of gradle/libs.versions.toml, its latest build;
# VELOCITY_VERSION and VELOCITY_BUILD override them.
set -eu
jar=$(realpath "$1")
root=$(cd "$(dirname "$0")/.." && pwd)
version=${VELOCITY_VERSION:-$(sed -n 's/^velocity = "\(.*\)"$/\1/p' "$root/gradle/libs.versions.toml")}
build=${VELOCITY_BUILD:-latest}
work=$(mktemp -d)
pid=
trap 'if [ -n "$pid" ]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$work"' EXIT
cd "$work"

meta=$(curl -fsS "https://fill.papermc.io/v3/projects/velocity/versions/$version/builds/$build")
url=$(printf '%s' "$meta" | python3 -c 'import json,sys; print(json.load(sys.stdin)["downloads"]["server:default"]["url"])')
sha=$(printf '%s' "$meta" | python3 -c 'import json,sys; print(json.load(sys.stdin)["downloads"]["server:default"]["checksums"]["sha256"])')
curl -fsSL -o velocity.jar "$url"
echo "$sha  velocity.jar" | sha256sum -c -

mkdir -p plugins/uuid-whitelist
cp "$jar" plugins/
printf '# smoke test\n00000000-0000-4000-8000-00000000000a\n' > plugins/uuid-whitelist/players.txt

java -Xmx256m -jar velocity.jar > velocity.log 2>&1 < /dev/null &
pid=$!
i=0
until grep -q -E 'Done \(' velocity.log; do
  i=$((i + 1))
  if [ $i -gt 60 ] || ! kill -0 "$pid" 2>/dev/null; then
    cat velocity.log
    echo 'smoke test: Velocity did not start' >&2
    exit 1
  fi
  sleep 1
done
cat velocity.log
grep -q 'Loaded plugin uuid-whitelist' velocity.log
grep -q '\[uuid-whitelist\]: 1 players listed' velocity.log
echo 'smoke test: OK'
