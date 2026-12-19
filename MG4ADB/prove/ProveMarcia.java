// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

/**
 * Prove senza Android della lettura della leva (Marcia.acceso e Marcia.valuta). Si lanciano con prove/prove.sh dopo
 * ./build.sh. Niente librerie: ogni prova che fallisce scrive cosa si aspettava e il programma esce con codice 1.
 */
public final class ProveMarcia {
    private static int falliti, fatti;

    public static void main(String[] a) {
        // accensione e READY come il launcher SWI68 (carOnNow): 1 accesa, 0 spenta, -1 non si sa
        uguale("READY 1 = accesa", 1, Marcia.acceso(0, 1));
        uguale("accensione 2 = accesa", 1, Marcia.acceso(2, 0));
        uguale("accensione 3 = accesa", 1, Marcia.acceso(3, null));
        uguale("accensione 0, ready 0 = spenta", 0, Marcia.acceso(0, 0));
        uguale("accensione 1 (accessori), ready vuoto = spenta", 0, Marcia.acceso(1, null));
        uguale("tutto vuoto = non si sa", -1, Marcia.acceso(null, null));
        uguale("accensione -1 = non si sa", -1, Marcia.acceso(-1, 0));

        String acc = "accensione 2 · ready 1", spenta = "accensione 0 · ready 0";

        // 1 = P con l'auto accesa: letta, in P, valore nel testo
        Marcia.Lettura p = Marcia.valuta("servizio veicolo SAIC", 1, acc, 1, null);
        vero("P: letta", p.known);
        vero("P: in P", p.parked);
        vero("P: non «non disponibile»", !p.unavailable);
        contiene("P: valore grezzo nel testo", p.text(), "valore 1");

        // 4 = D: letta, non in P
        Marcia.Lettura d = Marcia.valuta("servizio veicolo SAIC", 1, acc, 4, null);
        vero("D: letta", d.known);
        vero("D: non in P", !d.parked);
        contiene("D: codice nel testo", d.text(), "non in P (codice 4)");

        // risposta vuota con l'auto accesa: errore vero, non uno 0 valido
        Marcia.Lettura v = Marcia.valuta("servizio veicolo SAIC", 1, acc, null, null);
        vero("vuota: non letta", !v.known);
        vero("vuota: non in P", !v.parked);
        vero("vuota con auto accesa: è un errore", !v.unavailable);
        contiene("vuota: scritto nel testo", v.text(), "risposta vuota");

        // -1 con l'auto accesa: errore, valore nel testo
        Marcia.Lettura m = Marcia.valuta("servizio veicolo SAIC", 1, acc, -1, null);
        vero("-1: non letta", !m.known);
        vero("-1 con auto accesa: è un errore", !m.unavailable);
        contiene("-1: valore grezzo nel testo", m.text(), "valore -1");

        // codice sconosciuto (né P, R, N, D): non vale come P
        for (int g : new int[]{0, 5, 11, 255}) {
            Marcia.Lettura u = Marcia.valuta("servizio veicolo SAIC", 1, acc, g, null);
            vero("codice " + g + ": non letta", !u.known);
            vero("codice " + g + ": non in P", !u.parked);
            contiene("codice " + g + ": valore nel testo", u.text(), "valore " + g + " sconosciuto");
        }

        // auto spenta e lettura fallita: «non disponibile (auto spenta)», non un errore
        Marcia.Lettura off = Marcia.valuta("servizio veicolo SAIC", 0, spenta, -1, null);
        vero("spenta: non letta", !off.known);
        vero("spenta: non disponibile", off.unavailable);
        contiene("spenta: motivo", off.text(), "non disponibile (auto spenta)");
        contiene("spenta: valore grezzo", off.text(), "valore -1");
        contiene("spenta: accensione nel testo", off.text(), spenta);

        // auto spenta ma leva letta in P (auto ferma): vale come oggi
        Marcia.Lettura offP = Marcia.valuta("servizio veicolo SAIC", 0, spenta, 1, null);
        vero("spenta in P: letta", offP.known);
        vero("spenta in P: in P", offP.parked);

        // servizio non pronto (accensione e READY non leggibili): non disponibile
        Marcia.Lettura np = Marcia.valuta("servizio veicolo SAIC", -1, "accensione non letta · ready non letto", null, null);
        vero("non pronto: non disponibile", np.unavailable);
        contiene("non pronto: motivo", np.text(), "non disponibile (servizio non pronto)");

        // eccezione con l'auto accesa: errore con il nome dell'eccezione
        Marcia.Lettura ex = Marcia.valuta("servizio veicolo SAIC", 1, acc, null, "DeadObjectException");
        vero("eccezione con auto accesa: errore", !ex.known && !ex.unavailable);
        contiene("eccezione: nome nel testo", ex.text(), "DeadObjectException");

        // USB: stessa regola della 0.1.1 (rifiuto con un valore letto da 0 a 11 diverso da P), niente altro cambia
        vero("USB: 4 (D) rifiuta", Marcia.valuta("s", 1, acc, 4, null).notParkedForUsb());
        vero("USB: 0 rifiuta come nella 0.1.1", Marcia.valuta("s", 0, spenta, 0, null).notParkedForUsb());
        vero("USB: 5 rifiuta come nella 0.1.1", Marcia.valuta("s", 1, acc, 5, null).notParkedForUsb());
        vero("USB: 1 (P) passa", !Marcia.valuta("s", 1, acc, 1, null).notParkedForUsb());
        vero("USB: -1 passa come nella 0.1.1", !Marcia.valuta("s", 1, acc, -1, null).notParkedForUsb());
        vero("USB: 12 passa come nella 0.1.1", !Marcia.valuta("s", 1, acc, 12, null).notParkedForUsb());
        vero("USB: risposta vuota passa", !Marcia.valuta("s", 1, acc, null, null).notParkedForUsb());
        vero("USB: eccezione passa", !Marcia.valuta("s", 1, acc, null, "RemoteException").notParkedForUsb());

        System.out.println(fatti + " prove, " + falliti + " fallite");
        if (falliti > 0) System.exit(1);
    }

    private static void uguale(String cosa, int atteso, int vero) {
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

    private static void contiene(String cosa, String testo, String pezzo) {
        fatti++;
        if (testo == null || !testo.contains(pezzo)) {
            falliti++;
            System.out.println("FALLITA: " + cosa + " · «" + pezzo + "» non c'è in «" + testo + "»");
        }
    }
}
