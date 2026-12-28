// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;

/**
 * Servizio legato per il launcher MG4 (e per lo Store prima di disinstallare MG4 ADB). Protetto dal permesso di firma
 * com.mg4.adb.permission.CONTROLLO: lo hanno solo le app firmate con la stessa chiave di piattaforma delle app MG4.
 * Il controllo si fa due volte: android:permission sul servizio (bindService) e a ogni chiamata ({@link #ammesso}).
 * <p>
 * Protocollo (descritto in docs/API.md, compatibile con un file AIDL):
 * <pre>
 * interface IControllo {   // descrittore "com.mg4.adb.IControllo"
 *     Bundle stato();                          // 1
 *     Bundle usb(boolean acceso);              // 2
 *     Bundle wifi(boolean acceso, int porta);  // 3  (dalla 0.1.3 la porta è sempre 5555: quella passata si ignora)
 *     Bundle spegniTutto();                    // 4
 * }
 * </pre>
 * Le chiamate 2-4 aspettano la verifica dello stato (fino a circa 6 s): vanno fatte da un thread di lavoro.
 * Con l'azione {@link #ACTION_RIPRISTINA} (solo dall'app stessa) rimette lo stato scelto dopo un riavvio o un aggiornamento.
 */
public final class AdbService extends Service {
    static final String PERMISSION = "com.mg4.adb.permission.CONTROLLO";
    static final String DESCRIPTOR = "com.mg4.adb.IControllo";
    static final String ACTION = "com.mg4.adb.CONTROLLO";
    static final String ACTION_RIPRISTINA = "com.mg4.adb.RIPRISTINA";
    /** Solo dall'app stessa: resta avviato mentre l'ADB è acceso (ascolto della conferma del computer). */
    static final String ACTION_ASCOLTA = "com.mg4.adb.ASCOLTA";
    static final int T_STATO = IBinder.FIRST_CALL_TRANSACTION, T_USB = IBinder.FIRST_CALL_TRANSACTION + 1,
            T_WIFI = IBinder.FIRST_CALL_TRANSACTION + 2, T_SPEGNI = IBinder.FIRST_CALL_TRANSACTION + 3;
    private static final long RETRY_MS = 30_000;
    private static final int MAX_TRIES = 10;
    private volatile boolean restoring;

    private final Binder binder = new Binder() {
        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (code == INTERFACE_TRANSACTION) {
                reply.writeString(DESCRIPTOR);
                return true;
            }
            if (code < T_STATO || code > T_SPEGNI) return super.onTransact(code, data, reply, flags);
            data.enforceInterface(DESCRIPTOR);
            int uid = Binder.getCallingUid(), pid = Binder.getCallingPid();
            if (ammesso(AdbService.this, uid, pid) == null) {
                String msg = "serve " + PERMISSION;
                Store.event(AdbService.this, "servizio: chiamata rifiutata · uid " + uid + " · " + pkg(AdbService.this, uid) + " · " + msg);
                throw new SecurityException(msg);
            }
            String who = uid == Process.myUid() ? "servizio (app stessa)" : "servizio " + pkg(AdbService.this, uid);
            Bundle out;
            switch (code) {
                case T_STATO:
                    out = stato();
                    break;
                case T_USB: {
                    boolean on = data.readInt() != 0;
                    out = esito(Adb.get(AdbService.this).usbSync(on, who));
                    break;
                }
                case T_WIFI: {
                    boolean on = data.readInt() != 0;
                    int asked = data.readInt();   // 0.1.3: porta fissa, quella chiesta si ignora (resta nel log)
                    out = esito(Adb.get(AdbService.this).wifiSync(on, Store.PORT,
                            asked > 0 && asked != Store.PORT ? who + " (porta chiesta " + asked + ", usata " + Store.PORT + ")" : who));
                    break;
                }
                default:
                    out = esito(Adb.get(AdbService.this).allOffSync(who));
                    break;
            }
            Chiavi.sync(AdbService.this);
            reply.writeNoException();
            reply.writeInt(1);
            out.writeToParcel(reply, 0);
            return true;
        }
    };

    /**
     * 0.1.1: chi può chiamare, «app stessa» o «permesso di firma»; null = rifiutato. Prima si usava
     * checkCallingPermission(), che fuori da una chiamata fra processi rifiuta sempre: la prova interna dell'app
     * (stesso processo) veniva respinta. checkPermission(pid, uid) non ha quella scorciatoia: lo ottengono le app
     * firmate con la chiave di piattaforma che dichiarano il permesso (launcher, Store) e l'uid di sistema.
     */
    static String ammesso(Context c, int uid, int pid) {
        if (uid == Process.myUid()) return "app stessa";
        if (c.checkPermission(PERMISSION, pid, uid) == PackageManager.PERMISSION_GRANTED) return "permesso di firma";
        return null;
    }

    static String pkg(Context c, int uid) {
        String[] p = c.getPackageManager().getPackagesForUid(uid);
        return p == null || p.length == 0 ? "uid " + uid + " (pacchetto sconosciuto)" : p[0];
    }

    private Bundle stato() {
        Adb a = Adb.get(this);
        Adb.Stato s = a.read();
        Bundle b = new Bundle();
        b.putBoolean("usb", s.usbOn);
        b.putBoolean("wifi", s.wifiOn);
        b.putInt("porta", s.wifiOn ? s.wifiPort : Store.PORT);
        b.putString("ip", s.ip == null ? "" : s.ip);
        b.putBoolean("hotspot", s.hotspot);
        b.putBoolean("usbDisponibile", a.usbAvailable());
        b.putBoolean("wifiDisponibile", a.wifiAvailable());
        b.putBoolean("occupato", a.busy());
        b.putString("versione", BuildInfo.version(this));
        return b;
    }

    private Bundle esito(Adb.Esito e) {
        Bundle b = stato();
        b.putString("esito", e.code);
        b.putString("motivo", e.motivo);
        b.putString("messaggio", e.screen());
        return b;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        L.init(this, Store.language(this));
        Officina.start(this);   // 0.1.4: officina comune seguita dal vivo finché il processo è vivo
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    /** Solo dall'app stessa (BootReceiver): rimette lo stato scelto, riprovando ogni 30 s finché la leva non è in P. */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || ACTION_ASCOLTA.equals(intent.getAction())) {
            // ascolto della conferma del computer (anche dopo un riavvio del processo da parte del sistema)
            new Thread(() -> {
                Adb.Stato st = Adb.get(this).read();
                if (st.usbOn || st.wifiOn) Chiavi.listen(this);
                else {
                    Chiavi.stop();
                    stopSelf();
                }
            }, "mg4-adb-ascolto").start();
            return START_STICKY;
        }
        if (!ACTION_RIPRISTINA.equals(intent.getAction()) || restoring) return START_NOT_STICKY;
        restoring = true;
        String why = intent.getStringExtra("perche");
        new Thread(() -> {
            try {
                Officina.apply(this, why == null ? "avvio" : why);   // 0.1.4: prima l'officina, poi il ripristino
                for (int i = 0; i < MAX_TRIES; i++) {
                    if (Adb.get(this).reconcile(why == null ? "avvio" : why)) break;
                    if (i == MAX_TRIES - 1) Store.event(this, "ripristino: il Wi-Fi resta spento finché la leva non è in P (riprovato " + MAX_TRIES + " volte)");
                    else android.os.SystemClock.sleep(RETRY_MS);
                }
                Chiavi.sync(this);
            } finally {
                restoring = false;
            }
        }, "mg4-adb-ripristino").start();
        return START_NOT_STICKY;
    }
}
