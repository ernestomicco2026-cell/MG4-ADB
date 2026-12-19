// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.content.Context;
import android.os.IBinder;

/**
 * Leva del cambio, letta come le altre app MG4 (stessi servizi e codici di MG4 Energia):
 * <ul>
 *   <li>SWI68, SWI133 (e DBI68, famiglia SWI68): servizio veicolo SAIC, IHubService.getService("vehiclecondition"),
 *       IVehicleConditionService codice 5 (marcia, 1 = P);</li>
 *   <li>SWI69, SWI132: caradapter, ICarAdapterService.queryClient(11) → ICarStateService, getGearState codice 5
 *       (1 = P) dopo isReady codice 3.</li>
 * </ul>
 * Solo letture. Se la leva non si legge, l'ADB via Wi-Fi non si accende (regola di Ernesto).
 */
final class Marcia {
    // servizio veicolo SAIC (SWI68 / SWI133)
    private static final String SAIC_PKG = "com.saicmotor.service.vehicle", SAIC_ACTION = "com.saicmotor.service.vehicle.VehicleService";
    private static final String HUB = "com.saicmotor.sdk.vehiclesettings.IHubService";
    private static final String COND = "com.saicmotor.sdk.vehiclesettings.IVehicleConditionService";
    private static final int HUB_GET_SERVICE = 1, COND_GEAR = 5;
    /** 0.1.2, come il launcher SWI68: getVehicleIgnition (0 spenta, 1 accessori, 2 quadro acceso, 3 avviamento) e
     *  getEngineState (1 READY). */
    private static final int COND_IGNITION = 4, COND_ENGINE_STATE = 8;
    // caradapter (SWI69 / SWI132)
    private static final String ADAPTER_PKG = "com.saicmotor.caradapter", ADAPTER_ACTION = "com.saicmotor.caradapter.CarAdapterService";
    private static final String ADAPTER_HUB = "com.saicmotor.carapi.ICarAdapterService", STATE = "com.saicmotor.carapi.carstate.ICarStateService";
    private static final int HUB_QUERY_CLIENT = 1, BIND_STATE = 11, ST_READY = 3, ST_GEAR = 5;
    /** Codici della leva conosciuti (gli stessi del launcher): 1 P, 2 R, 3 N, 4 D. Ogni altro valore non vale. */
    static final int GEAR_P = 1, GEAR_MAX = 4;

    /**
     * Esito di una lettura: known = la leva si è letta (codice conosciuto); parked = è in P; unavailable = non letta
     * perché l'auto è spenta o il servizio non è pronto (non è un errore dell'app).
     */
    static final class Lettura {
        final boolean known, parked, unavailable;
        /** Valore grezzo della marcia; read = è arrivato davvero un valore (niente risposta vuota né errore). */
        final int gear;
        final boolean read;
        /** Motivo di «non disponibile» (auto spenta, servizio non pronto); null negli altri casi. */
        final String why;
        final String how;

        Lettura(boolean known, boolean parked, String why, int gear, boolean read, String how) {
            this.known = known;
            this.parked = parked;
            this.why = why;
            this.unavailable = why != null;
            this.gear = gear;
            this.read = read;
            this.how = how;
        }

        /** Per l'USB, la stessa regola della 0.1.1: si rifiuta con un valore letto da 0 a 11 diverso da P. */
        boolean notParkedForUsb() {
            return read && gear >= 0 && gear <= 11 && gear != GEAR_P;
        }

        String text() {
            if (known) return (parked ? "P" : "non in P (codice " + gear + ")") + " · " + how;
            return (unavailable ? "non disponibile (" + why + ")" : "non letta") + " · " + how;
        }
    }

    /** Auto accesa? Stesse regole del launcher SWI68 (carOnNow): 1 accesa, 0 spenta, -1 non si sa. null = non letto. */
    static int acceso(Integer ign, Integer ready) {
        int i = ign == null ? Integer.MIN_VALUE : ign, r = ready == null ? Integer.MIN_VALUE : ready;
        if (r == 1 || i == 2 || i == 3) return 1;
        if ((i == 0 || i == 1) && r != 1) return 0;
        return -1;
    }

    /**
     * Decide l'esito (senza Android, provato in prove/ProveMarcia). power: 1 accesa, 0 spenta, -1 non si sa; stato:
     * testo per il log (accensione e ready); gear: valore grezzo, null = risposta vuota; err: eccezione, se c'è.
     * Un codice conosciuto vale sempre (anche ad auto spenta: è ferma). Se la leva non si legge: con l'auto accesa è un
     * errore (✗), altrimenti «non disponibile». Solo 1 è P: un valore sconosciuto non accende mai il Wi-Fi.
     */
    static Lettura valuta(String src, int power, String stato, Integer gear, String err) {
        boolean valid = err == null && gear != null && gear >= GEAR_P && gear <= GEAR_MAX;
        String raw;
        if (err != null) raw = err;
        else if (gear == null) raw = "risposta vuota";
        else raw = "valore " + gear + (valid ? "" : " sconosciuto");
        String how = src + " · " + raw + " · " + stato;
        if (valid) {
            return new Lettura(true, gear == GEAR_P, null, gear, true, how);
        }
        boolean read = err == null && gear != null;
        int g = read ? gear : -1;
        if (power == 1) return new Lettura(false, false, null, g, read, how);
        return new Lettura(false, false, power == 0 ? "auto spenta" : "servizio non pronto", g, read, how);
    }

    private static Marcia instance;
    private final Context ctx;
    private final ServiceLink link;
    private final boolean saic;
    private volatile IBinder sub;

    static synchronized Marcia get(Context c) {
        if (instance == null) instance = new Marcia(c.getApplicationContext());
        return instance;
    }

    private Marcia(Context c) {
        ctx = c;
        saic = Model.saic(c);
        link = saic ? new ServiceLink(c, "veicolo", ServiceLink.byAction(SAIC_PKG, SAIC_ACTION))
                : new ServiceLink(c, "caradapter", ServiceLink.byAction(ADAPTER_PKG, ADAPTER_ACTION));
    }

    void start() {
        link.start();
    }

    /** Legge la leva (da un thread di lavoro; aspetta il collegamento al servizio fino a waitMs). */
    Lettura read(long waitMs) {
        start();
        long until = System.currentTimeMillis() + waitMs;
        while (link.binder() == null && System.currentTimeMillis() < until) {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                break;
            }
        }
        IBinder h = link.binder();
        String src = saic ? "servizio veicolo SAIC" : "caradapter";
        if (h == null) return valuta(src, -1, "collegamento " + link.state(), null, "servizio non collegato");
        String stato = "stato dell'auto non letto";
        int power = -1;
        try {
            IBinder s = sub;
            if (s == null || !s.isBinderAlive()) {
                s = saic ? Rpc.callBinder(h, HUB, HUB_GET_SERVICE, p -> p.writeString("vehiclecondition"))
                        : Rpc.callBinder(h, ADAPTER_HUB, HUB_QUERY_CLIENT, p -> p.writeInt(BIND_STATE));
                sub = s;
            }
            if (s == null) return valuta(src, -1, stato, null, "sottoservizio assente");
            // prima lo stato dell'auto, poi la marcia
            if (saic) {
                Integer ign = readQuiet(s, COND, COND_IGNITION);   // come il launcher: un errore qui non blocca la marcia
                Integer rdy = readQuiet(s, COND, COND_ENGINE_STATE);
                power = acceso(ign, rdy);
                stato = "accensione " + (ign == null ? "non letta" : ign) + " · ready " + (rdy == null ? "non letto" : rdy);
            } else {
                Integer ok = readInt(s, STATE, ST_READY);
                stato = "isReady " + (ok == null ? "risposta vuota" : ok);
                if (ok == null || ok == 0) return valuta(src, -1, stato, null, "non letta (stato auto non pronto)");
                power = 1;
            }
            return valuta(src, power, stato, readInt(s, saic ? COND : STATE, saic ? COND_GEAR : ST_GEAR), null);
        } catch (Throwable e) {
            sub = null;
            return valuta(src, power, stato, null, e.getClass().getSimpleName());
        }
    }

    /** Come readInt, ma un errore vale «non letto» (null). */
    private static Integer readQuiet(IBinder b, String descriptor, int code) {
        try {
            return readInt(b, descriptor, code);
        } catch (Exception e) {
            return null;
        }
    }

    /** Un int dal servizio; null se la risposta è vuota (Rpc.callInt darebbe 0, che per la marcia sembra un valore). */
    private static Integer readInt(IBinder b, String descriptor, int code) throws android.os.RemoteException {
        return Rpc.call(b, descriptor, code, Rpc.NONE, p -> p.dataAvail() >= 4 ? p.readInt() : null);
    }
}
