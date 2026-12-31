#!/usr/bin/env bash
# Build LoopFix.jar against minimal compile-only stubs (no Loom / no mappings needed).
# Real Fabric + Mixin + Minecraft classes are supplied at runtime by the launcher.
set -eu
cd "$(dirname "$0")"
BUILD=build
rm -rf "$BUILD" LoopFix.jar
mkdir -p "$BUILD/stub-classes" "$BUILD/classes"

find stubs -name '*.java' > "$BUILD/stubs.txt"
javac --release 21 -d "$BUILD/stub-classes" @"$BUILD/stubs.txt"
javac --release 21 -cp "$BUILD/stub-classes" -d "$BUILD/classes" \
    $(find src/main/java -name '*.java')
cp -R src/main/resources/. "$BUILD/classes/"
jar --create --file LoopFix.jar -C "$BUILD/classes" .
echo "built LoopFix.jar"
