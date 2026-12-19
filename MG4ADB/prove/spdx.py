#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Prova: ogni file di codice di MG4 ADB (.java, .kt, .py, .sh) ha in cima le due righe di licenza
(dopo la riga #! se c'è). Si escludono i file generati (build/) e quelli di terzi (elenco TERZI qui sotto).
Uso: python3 prove/spdx.py  (dalla cartella MG4ADB o dalla radice del repository). Esce con 1 se manca qualcosa.
"""
import os
import sys

RADICE = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
ESTENSIONI = (".java", ".kt", ".py", ".sh")
# file di terzi che tengono la loro intestazione (oggi nessuno: ADBUtil è solo l'idea, licenses/ contiene testi)
TERZI = set()
SALTA = {".git", "build", "keys"}
RIGHE = {"//": ("// SPDX-License-Identifier: GPL-3.0-or-later",
                "// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi"),
         "#": ("# SPDX-License-Identifier: GPL-3.0-or-later",
               "# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi")}


def controlla(percorso):
    with open(percorso, encoding="utf-8") as f:
        righe = f.read().split("\n")
    if righe and righe[0].startswith("#!"):
        righe = righe[1:]
    attese = RIGHE["#" if percorso.endswith((".py", ".sh")) else "//"]
    return [r.rstrip() for r in righe[:2]] == list(attese)


def main():
    mancano, visti = [], 0
    for cart, dirs, files in os.walk(RADICE):
        dirs[:] = [d for d in dirs if d not in SALTA]
        for nome in sorted(files):
            if not nome.endswith(ESTENSIONI) and nome != "build.sh":
                continue
            p = os.path.join(cart, nome)
            rel = os.path.relpath(p, RADICE)
            if rel in TERZI:
                continue
            visti += 1
            if not controlla(p):
                mancano.append(rel)
    for m in mancano:
        print("manca la riga SPDX: " + m)
    print("spdx: %d file di codice, %d senza le righe di licenza" % (visti, len(mancano)))
    return 1 if mancano else 0


if __name__ == "__main__":
    sys.exit(main())
