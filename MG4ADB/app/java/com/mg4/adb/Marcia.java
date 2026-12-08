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
    // caradapter (SWI69 / SWI132)
    private static final String ADAPTER_PKG = "com.saicmotor.caradapter", ADAPTER_ACTION = "com.saicmotor.caradapter.CarAdapterService";
    private static final String ADAPTER_HUB = "com.saicmotor.carapi.ICarAdapterService", STATE = "com.saicmotor.carapi.carstate.ICarStateService";
    private static final int HUB_QUERY_CLIENT = 1, BIND_STATE = 11, ST_READY = 3, ST_GEAR = 5;
    static final int GEAR_P = 1;

    /** Esito di una lettura: known = la leva si è letta; parked = è in P. */
    static final class Lettura {
        final boolean known, parked;
        final int gear;
        final String how;

        Lettura(boolean known, boolean parked, int gear, String how) {
            this.known = known;
            this.parked = parked;
            this.gear = gear;
            this.how = how;
        }

        String text() {
            return known ? (parked ? "P" : "non in P (codice " + gear + ")") + " · " + how : "non letta · " + how;
        }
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
        if (h == null) return new Lettura(false, false, -1, src + " " + link.state());
        try {
            IBinder s = sub;
            if (s == null || !s.isBinderAlive()) {
                s = saic ? Rpc.callBinder(h, HUB, HUB_GET_SERVICE, p -> p.writeString("vehiclecondition"))
                        : Rpc.callBinder(h, ADAPTER_HUB, HUB_QUERY_CLIENT, p -> p.writeInt(BIND_STATE));
                sub = s;
            }
            if (s == null) return new Lettura(false, false, -1, src + ": sottoservizio assente");
            if (!saic) {
                Boolean ok = Rpc.call(s, STATE, ST_READY, Rpc.NONE, p -> p.readInt() != 0);
                if (ok == null || !ok) return new Lettura(false, false, -1, src + ": stato auto non pronto");
            }
            int g = saic ? Rpc.callInt(s, COND, COND_GEAR) : Rpc.callInt(s, STATE, ST_GEAR);
            if (g < 0 || g > 11) return new Lettura(false, false, g, src + ": valore fuori intervallo");
            return new Lettura(true, g == GEAR_P, g, src);
        } catch (Throwable e) {
            sub = null;
            return new Lettura(false, false, -1, src + ": " + e.getClass().getSimpleName());
        }
    }
}
