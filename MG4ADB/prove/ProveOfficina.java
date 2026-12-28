// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

/** Prove senza Android dell'officina comune (Officina): lettura della chiave, scadenza, cambi di stato, giorni ammessi. */
public final class ProveOfficina {
    private static int falliti, fatti;

    public static void main(String[] a) {
        long now = 1_800_000_000_000L, ora = 3_600_000L, giorno = 24 * ora;
        // lettura della chiave mg4_officina_fino
        uguale("chiave assente", 0, Officina.leggi(null));
        uguale("vuota", 0, Officina.leggi(""));
        uguale("«0»", 0, Officina.leggi("0"));
        uguale("testo", 0, Officina.leggi("domani"));
        uguale("negativa", 0, Officina.leggi("-5"));
        uguale("con spazi", now, Officina.leggi("  " + now + " "));
        vero("passata = spenta", !Officina.attiva(String.valueOf(now - 1), now));
        vero("futura = accesa", Officina.attiva(String.valueOf(now + ora), now));
        vero("scadenza esatta = spenta", !Officina.attiva(String.valueOf(now), now));
        vero("vuota = spenta", !Officina.attiva("", now));
        vero("testo = spenta", !Officina.attiva("abc", now));
        // fine dopo 1, 3, 7 giorni; altri valori no
        uguale("1 giorno", now + giorno, Officina.fineDopo(now, 1));
        uguale("3 giorni", now + 3 * giorno, Officina.fineDopo(now, 3));
        uguale("7 giorni", now + 7 * giorno, Officina.fineDopo(now, 7));
        vero("2 giorni non ammessi", !Officina.ammessi(2));
        // cambi di stato e riga di log
        uguale("accesa: azione", Officina.ACCESA, Officina.cambio(false, String.valueOf(now + giorno), now));
        uguale("già accesa: nessuna azione", Officina.NESSUNO, Officina.cambio(true, String.valueOf(now + giorno), now));
        uguale("scaduta", Officina.SCADUTA, Officina.cambio(true, String.valueOf(now - 1), now));
        uguale("Termina (scrive 0)", Officina.TERMINATA, Officina.cambio(true, "0", now));
        uguale("Termina (chiave cancellata)", Officina.TERMINATA, Officina.cambio(true, null, now));
        uguale("spenta e resta spenta", Officina.NESSUNO, Officina.cambio(false, "0", now));
        // passaggio dalla vecchia officina: MG4 ADB non ne aveva una propria (nulla da portare)
        uguale("vecchia officina: niente da scrivere", 0, Officina.vecchiaDaPortare(0, now + giorno));
        uguale("vecchia più lontana: si scrive", now + 7 * giorno, Officina.vecchiaDaPortare(now + 7 * giorno, now + giorno));
        uguale("vecchia più vicina: resta la comune", 0, Officina.vecchiaDaPortare(now + ora, now + giorno));
        System.out.println("ProveOfficina: " + fatti + " prove, " + falliti + " fallite");
        if (falliti > 0) System.exit(1);
    }

    private static void uguale(String cosa, long atteso, long vero) {
        fatti++;
        if (atteso != vero) {
            falliti++;
            System.out.println("FALLITA: " + cosa + " · atteso " + atteso + ", avuto " + vero);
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
