#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
# Prove senza Android (leva, porta fissa, fine dell'ascolto di Chiavi) e righe SPDX. Prima: ./build.sh (servono
# build/classes e tools/android.jar).
# Uso: cd MG4ADB && ./prove/prove.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CP="$ROOT/build/classes:$ROOT/../tools/android.jar"
OUT="$ROOT/build/prove"
rm -rf "$OUT" && mkdir -p "$OUT"
javac -nowarn -encoding UTF-8 -cp "$CP" -d "$OUT" "$ROOT/prove/"*.java
for t in ProveMarcia ProvePorta ProveChiavi ProveOfficina ProveTema ProveAggiornamenti; do
  java -cp "$OUT:$CP" "com.mg4.adb.$t"
done
python3 "$ROOT/prove/spdx.py"
