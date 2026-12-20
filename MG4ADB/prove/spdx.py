#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Prova: ogni file di codice di MG4 ADB (.java, .kt, .py, .sh) ha in cima le due righe di licenza
(dopo la riga #! se c'è). Si escludono i file generati (build/) e quelli di terzi (elenco TERZI qui sotto).
Controlla anche che nel codice e nei testi dell'app (risorse, manifest, i18n.py) non compaia il nome e cognome
dell'autore: al massimo l'account GitHub ernestomicco2026-cell. Escluso CLAUDE.md, che non è dell'app.
Uso: python3 prove/spdx.py  (dalla cartella MG4ADB o dalla radice del repository). Esce con 1 se manca qualcosa.
"""
import os
import re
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


# nome e cognome (anche attaccati o con . _ -), ma non l'account ernestomicco2026-cell
NOME = re.compile(r"ernesto[\s._-]*micco(?!2026)", re.IGNORECASE)
TESTI_APP = (".xml",)   # risorse e manifest in MG4ADB/app


def nome_in(percorso):
    with open(percorso, encoding="utf-8", errors="replace") as f:
        return [i + 1 for i, r in enumerate(f) if NOME.search(r)]


def controlla(percorso):
    with open(percorso, encoding="utf-8") as f:
        righe = f.read().split("\n")
    if righe and righe[0].startswith("#!"):
        righe = righe[1:]
    attese = RIGHE["#" if percorso.endswith((".py", ".sh")) else "//"]
    return [r.rstrip() for r in righe[:2]] == list(attese)


def main():
    mancano, visti, nomi, letti = [], 0, [], 0
    for cart, dirs, files in os.walk(RADICE):
        dirs[:] = [d for d in dirs if d not in SALTA]
        for nome in sorted(files):
            p = os.path.join(cart, nome)
            rel = os.path.relpath(p, RADICE)
            codice = nome.endswith(ESTENSIONI) or nome == "build.sh"
            testo_app = nome.endswith(TESTI_APP) and rel.startswith(os.path.join("MG4ADB", "app") + os.sep)
            if rel in TERZI or not (codice or testo_app):
                continue
            letti += 1
            for riga in nome_in(p):
                nomi.append("%s:%d" % (rel, riga))
            if not codice:
                continue
            visti += 1
            if not controlla(p):
                mancano.append(rel)
    for m in mancano:
        print("manca la riga SPDX: " + m)
    for n in nomi:
        print("nome e cognome dell'autore (usare ernestomicco2026-cell): " + n)
    print("spdx: %d file di codice, %d senza le righe di licenza" % (visti, len(mancano)))
    print("nome: %d file di codice e testi dell'app, %d righe con nome e cognome" % (letti, len(nomi)))
    return 1 if mancano or nomi else 0


if __name__ == "__main__":
    sys.exit(main())
