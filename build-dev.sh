#!/bin/bash
# NeoForge 1.21.1: Gradle runs on JDK 17; the compile toolchain uses JDK 21.
set -euo pipefail

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
cd "$SCRIPT_DIR"

if [ -f ./drive.env ]; then
    . ./drive.env
fi

if [ -x /usr/lib/jvm/java-17-temurin/bin/java ]; then
    export JAVA_HOME=/usr/lib/jvm/java-17-temurin
elif [ -z "${JAVA_HOME:-}" ] || [ ! -x "$JAVA_HOME/bin/java" ]; then
    printf 'Set JAVA_HOME to a Gradle-compatible JDK (17 recommended).\n' >&2
    exit 1
fi
export PATH="$JAVA_HOME/bin:$PATH"
printf 'Using Gradle Java: %s\n' "$JAVA_HOME"

# Do not follow libs/BiomeInjectionFix: that link targets the older 1.20.1 project.
# Rebuilding the dependency is a separate, explicit action.
BIOMEFIX_JAR="$SCRIPT_DIR/libs/biomeinjectionfix-2.0.0.jar"
BIOMEFIX_SHA256=3142561216f8025fd74b9da25962848ee1df1c002ba427d751082301ecff9a4d
if [ ! -f "$BIOMEFIX_JAR" ]; then
    printf 'Missing pinned BiomeInjectionFix 2.0.0 jar: %s\n' "$BIOMEFIX_JAR" >&2
    exit 1
fi
printf '%s  %s\n' "$BIOMEFIX_SHA256" "$BIOMEFIX_JAR" | sha256sum --check --status || {
    printf 'BiomeInjectionFix differs from the verified 1.21.1 baseline; review it before building.\n' >&2
    exit 1
}

exec ./gradlew "$@"
