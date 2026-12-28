// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

/** Prove senza Android della versione saltata in MG4 Store (Settings.Global «mg4_salta_com.mg4.adb»). */
public final class ProveAggiornamenti {
    private static int falliti, fatti;

    public static void main(String[] a) {
        vero("saltata: non si installa da sola", Updater.saltata("0.1.5", "0.1.5", "0.1.4", ""));
        vero("la successiva sì", !Updater.saltata("0.1.5", "0.1.6", "0.1.4", ""));
        vero("niente saltato", !Updater.saltata(null, "0.1.5", "0.1.4", ""));
        vero("chiave vuota", !Updater.saltata("", "0.1.5", "0.1.4", ""));
        vero("con spazi", Updater.saltata(" 0.1.5 ", "0.1.5", "0.1.4", ""));
        vero("obbligatoria (installata sotto la minima): non si salta", !Updater.saltata("0.1.5", "0.1.5", "0.1.3", "0.1.4"));
        vero("minima già raggiunta: si salta", Updater.saltata("0.1.5", "0.1.5", "0.1.4", "0.1.4"));
        System.out.println("ProveAggiornamenti: " + fatti + " prove, " + falliti + " fallite");
        if (falliti > 0) System.exit(1);
    }

    private static void vero(String cosa, boolean ok) {
        fatti++;
        if (!ok) {
            falliti++;
            System.out.println("FALLITA: " + cosa);
        }
    }
}
