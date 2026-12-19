// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import java.io.InterruptedIOException;
import java.io.IOException;

/** Prove senza Android della fine dell'ascolto (Chiavi.fine): fermato apposta = «ascolto fermato», mai «non riuscito». */
public final class ProveChiavi {
    private static int falliti, fatti;

    public static void main(String[] a) {
        String[] f = Chiavi.fine(true, new InterruptedIOException());
        uguale("fermato con InterruptedIOException: riga", "chiavi: ascolto fermato", f[1]);
        uguale("fermato: lo stato non si tocca (resta «spenta»)", null, f[0]);
        String[] g = Chiavi.fine(true, null);
        uguale("fermato con il registro chiuso: riga", "chiavi: ascolto fermato", g[1]);
        uguale("fermato con il registro chiuso: stato", null, g[0]);
        String[] e = Chiavi.fine(false, new IOException());
        uguale("errore vero: riga", "chiavi: ascolto non riuscito IOException", e[1]);
        uguale("errore vero: stato", "non disponibile (IOException)", e[0]);
        String[] c = Chiavi.fine(false, null);
        uguale("chiuso da solo: riga", "chiavi: ascolto non riuscito (registro chiuso da solo)", c[1]);
        uguale("chiuso da solo: stato", "terminata", c[0]);
        System.out.println("ProveChiavi: " + fatti + " prove, " + falliti + " fallite");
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
