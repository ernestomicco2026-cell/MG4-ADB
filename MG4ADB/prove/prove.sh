#!/usr/bin/env bash
# Prove senza Android (lettura della leva). Prima: ./build.sh (servono build/classes e tools/android.jar).
# Uso: cd MG4ADB && ./prove/prove.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CP="$ROOT/build/classes:$ROOT/../tools/android.jar"
OUT="$ROOT/build/prove"
rm -rf "$OUT" && mkdir -p "$OUT"
javac -nowarn -encoding UTF-8 -cp "$CP" -d "$OUT" "$ROOT/prove/"*.java
java -cp "$OUT:$CP" com.mg4.adb.ProveMarcia
