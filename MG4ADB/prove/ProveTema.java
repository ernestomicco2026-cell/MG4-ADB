// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

/** Prove senza Android della scelta della fonte del tema (Tema.scegli): launcher, scelta dell'app, sistema. */
public final class ProveTema {
    private static int falliti, fatti;

    public static void main(String[] a) {
        // launcher presente: decide lui, qualunque sia la scelta dell'app
        uguale("giorno dal launcher", "giorno launcher", Tema.scegli("giorno", Store.THEME_DARK, false));
        uguale("notte dal launcher", "notte launcher", Tema.scegli("notte", Store.THEME_LIGHT, true));
        uguale("notte dal launcher, app automatica", "notte launcher", Tema.scegli(" notte ", Store.THEME_AUTO, true));
        vero("launcher presente", Tema.launcherPresente("giorno") && Tema.launcherPresente("notte"));
        // chiave vuota, strana o assente: torna la scelta dell'app, poi il sistema
        uguale("vuota + scelta Chiaro", "giorno app", Tema.scegli("", Store.THEME_LIGHT, false));
        uguale("vuota + scelta Scuro", "notte app", Tema.scegli("", Store.THEME_DARK, true));
        uguale("vuota + automatico = sistema giorno", "giorno sistema", Tema.scegli("", Store.THEME_AUTO, true));
        uguale("valore strano = sistema notte", "notte sistema", Tema.scegli("sera", Store.THEME_AUTO, false));
        uguale("launcher assente = sistema", "giorno sistema", Tema.scegli(null, Store.THEME_AUTO, true));
        vero("vuota: launcher assente", !Tema.launcherPresente(""));
        vero("strana: launcher assente", !Tema.launcherPresente("Giorno!"));
        vero("null: launcher assente", !Tema.launcherPresente(null));
        System.out.println("ProveTema: " + fatti + " prove, " + falliti + " fallite");
        if (falliti > 0) System.exit(1);
    }

    private static void uguale(String cosa, String atteso, Tema.Scelta s) {
        fatti++;
        String vero = s == null ? null : (s.day ? "giorno" : "notte") + " " + s.fonte;
        if (!atteso.equals(vero)) {
            falliti++;
            System.out.println("FALLITA: " + cosa + " · atteso «" + atteso + "», avuto «" + vero + "»");
        }
    }

    private static void vero(String cosa, boolean ok) {
        fatti++;
        if (!ok) {
            falliti++;
            System.out.println("FALLITA: " + cosa);
        }
    }
}
