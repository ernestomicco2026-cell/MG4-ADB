// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

/** Prove senza Android della porta fissa (Store.portReset): riporto della porta salvata a 5555, una riga sola. */
public final class ProvePorta {
    private static int falliti, fatti;

    public static void main(String[] a) {
        uguale("niente salvato: nessuna riga", null, Store.portReset(null));
        uguale("5555 salvata: nessuna riga", null, Store.portReset(5555));
        uguale("5557 salvata: riga con la vecchia", "porta: riportata a 5555 da 5557", Store.portReset(5557));
        uguale("valore assurdo 70000: riga", "porta: riportata a 5555 da 70000", Store.portReset(70000));
        uguale("valore assurdo -3: riga", "porta: riportata a 5555 da -3", Store.portReset(-3));
        uguale("valore non numerico: riga", "porta: riportata a 5555 da abc", Store.portReset("abc"));
        uguale("porta fissa", "5555", String.valueOf(Store.PORT));
        System.out.println("ProvePorta: " + fatti + " prove, " + falliti + " fallite");
        if (falliti > 0) System.exit(1);
    }

    private static void uguale(String cosa, String atteso, String vero) {
        fatti++;
        if (atteso == null ? vero != null : !atteso.equals(vero)) {
            falliti++;
            System.out.println("FALLITA: " + cosa + " · atteso «" + atteso + "», avuto «" + vero + "»");
        }
    }
}
