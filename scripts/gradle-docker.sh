#!/bin/sh
# Runs the Gradle wrapper in a JDK container, for a machine without a JDK; the Gradle cache lives in a Docker volume.
# usage: scripts/gradle-docker.sh <gradle args...>   e.g. scripts/gradle-docker.sh build
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
exec docker run --rm -u "$(id -u):$(id -g)" \
  -e GRADLE_USER_HOME=/gradle -v velocity-uuid-whitelist-gradle:/gradle \
  -v "$root:/project" -w /project \
  eclipse-temurin:25-jdk ./gradlew --no-daemon "$@"
