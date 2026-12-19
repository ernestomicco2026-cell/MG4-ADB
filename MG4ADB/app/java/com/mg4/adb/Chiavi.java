// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import android.util.Base64;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Conferma del computer (ro.adb.secure=1 su tutti e quattro i firmware: adbd chiede il permesso per ogni computer
 * nuovo). Android passa la richiesta a SystemUI (com.android.systemui/.usb.UsbDebuggingActivity), ma la SystemUI SAIC
 * delle MG4 non ha quella schermata: la richiesta finirebbe nel vuoto e il computer resterebbe «unauthorized».
 * <p>
 * MG4 ADB, solo mentre l'ADB è acceso, legge dal registro di sistema la riga di UsbDebuggingManager
 * «Received public key: …», mostra la sua finestra con l'impronta del computer e, solo se l'utente tocca «Consenti»,
 * passa la stessa chiave al sistema (IUsbManager.allowUsbDebugging). Il sistema accetta solo la chiave che sta
 * davvero aspettando. La finestra si apre solo con la leva in P, mai sopra la telecamera.
 */
final class Chiavi {
    private static final String TAG = "UsbDebuggingManager", MARK = "Received public key: ";

    /** Richiesta in attesa: chiave e impronta (solo in memoria, mai nei log). */
    static final class Richiesta {
        final String key, fingerprint;

        Richiesta(String key, String fingerprint) {
            this.key = key;
            this.fingerprint = fingerprint;
        }
    }

    private static volatile Richiesta pending;
    private static volatile Thread reader;
    private static volatile Process proc;
    private static volatile String state = "spenta";
    /** 0.1.3: cresce a ogni stop(); un ascolto partito prima di uno stop sa così che è stato fermato apposta. */
    private static volatile int gen;
    /** La schermata, per ridisegnarsi quando arriva una richiesta. */
    static volatile Runnable onRequest;

    private Chiavi() {
    }

    static Richiesta pending() {
        return pending;
    }

    static String state() {
        return state;
    }

    /** Avvia l'ascolto (se l'ADB è acceso) o lo ferma (se è tutto spento). */
    static synchronized void sync(Context c) {
        Adb.Stato s = Adb.get(c).read();
        Context ctx = c.getApplicationContext();
        Intent keep = new Intent(ctx, AdbService.class).setAction(AdbService.ACTION_ASCOLTA);
        if (s.usbOn || s.wifiOn) {
            listen(ctx);
            try {   // tiene vivo il processo mentre l'ADB è acceso, così la finestra arriva anche a schermata chiusa
                ctx.startService(keep);
            } catch (Throwable e) {
                state = state + " (servizio non avviato: " + e.getClass().getSimpleName() + ")";
            }
        } else {
            stop();
            try {
                ctx.stopService(keep);
            } catch (Throwable ignored) {
            }
        }
    }

    /** Avvia la lettura del registro (senza avviare il servizio). */
    static synchronized void listen(Context c) {
        if (reader != null && reader.isAlive()) return;
        Context ctx = c.getApplicationContext();
        final long from = System.currentTimeMillis() - 3000;
        final int my = gen;
        Thread t = new Thread(() -> readLog(ctx, from, my), "mg4-adb-chiavi");
        t.setDaemon(true);
        reader = t;
        t.start();
    }

    static synchronized void stop() {
        gen++;   // prima di distruggere il processo: chi legge vede che lo stop è voluto
        Process p = proc;
        proc = null;
        reader = null;
        state = "spenta";
        if (p != null) p.destroy();
    }

    private static void readLog(Context ctx, long from, int my) {
        Process p = null;
        Throwable err = null;
        try {
            p = new ProcessBuilder("logcat", "-b", "system", "-v", "epoch", "-T", "1", "-s", TAG + ":D")
                    .redirectErrorStream(true).start();
            synchronized (Chiavi.class) {
                if (gen != my) {   // fermato mentre partiva
                    p.destroy();
                    return;
                }
                proc = p;
                state = "in ascolto";
            }
            Store.event(ctx, "chiavi: ascolto della conferma del computer avviato");
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    int i = line.indexOf(MARK);
                    if (i < 0) continue;
                    if (epoch(line) < from) continue;   // riga vecchia
                    String key = line.substring(i + MARK.length()).trim();
                    if (key.isEmpty()) continue;
                    Richiesta q = new Richiesta(key, fingerprint(key));
                    pending = q;
                    Store.event(ctx, "chiavi: un computer chiede il permesso (impronta presente)");
                    show(ctx);
                }
            }
        } catch (Throwable e) {
            err = e;
        }
        String[] out = fine(gen != my, err);
        synchronized (Chiavi.class) {
            if (out[0] != null && gen == my) {   // un ascolto fermato non tocca lo stato (stop() l'ha già messo «spenta»)
                state = out[0];
                if (proc == p) proc = null;
            }
        }
        Store.event(ctx, out[1]);
    }

    /**
     * Come finisce l'ascolto (senza Android, provato in prove/ProveChiavi): {stato nuovo o null, riga di log}.
     * Fermato apposta (ADB spento o schermata): «ascolto fermato», lo stato resta «spenta» (null = non si tocca).
     * Altrimenti è un errore vero: «ascolto non riuscito <errore>», anche quando il registro si chiude da solo.
     */
    static String[] fine(boolean stopped, Throwable e) {
        if (stopped) return new String[]{null, "chiavi: ascolto fermato"};
        if (e == null) return new String[]{"terminata", "chiavi: ascolto non riuscito (registro chiuso da solo)"};
        return new String[]{"non disponibile (" + e.getClass().getSimpleName() + ")", "chiavi: ascolto non riuscito " + e.getClass().getSimpleName()};
    }

    private static double epoch(String line) {
        try {
            return Double.parseDouble(line.trim().split("\\s+")[0]) * 1000.0;
        } catch (Throwable e) {
            return Double.MAX_VALUE;   // formato diverso: la riga si tiene
        }
    }

    /** Apre la schermata con la finestra, solo con la leva in P (mai sopra la telecamera di retromarcia). */
    private static void show(Context ctx) {
        Runnable r = onRequest;
        if (r != null) {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(r);
            return;
        }
        Marcia.Lettura g = Marcia.get(ctx).read(3000);
        if (!g.known || !g.parked) {
            Store.event(ctx, "chiavi: finestra non aperta (leva " + g.text() + "): si vede alla prossima apertura di MG4 ADB");
            return;
        }
        try {
            ctx.startActivity(new Intent(ctx, AdbActivity.class).putExtra(AdbActivity.EXTRA_KEY, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable e) {
            Store.event(ctx, "chiavi: schermata non aperta " + e.getClass().getSimpleName());
        }
    }

    /** Risposta dell'utente. always = ricorda il computer (adb_keys). */
    static void answer(Context ctx, Richiesta q, boolean allow, boolean always) {
        if (pending == q) pending = null;
        String r;
        try {
            Object usb = usbManager();
            if (allow) usb.getClass().getMethod("allowUsbDebugging", boolean.class, String.class).invoke(usb, always, q.key);
            else usb.getClass().getMethod("denyUsbDebugging").invoke(usb);
            r = "ok";
        } catch (Throwable e) {
            Throwable c = e.getCause() != null ? e.getCause() : e;
            r = "non riuscito " + c.getClass().getSimpleName();
        }
        Store.event(ctx, "chiavi: computer " + (allow ? (always ? "consentito sempre" : "consentito questa volta") : "rifiutato") + " · " + r);
    }

    /** Toglie tutti i computer autorizzati (IUsbManager.clearUsbDebuggingKeys). */
    static String clearAll(Context ctx) {
        try {
            Object usb = usbManager();
            usb.getClass().getMethod("clearUsbDebuggingKeys").invoke(usb);
            Store.event(ctx, "chiavi: computer autorizzati dimenticati");
            return null;
        } catch (Throwable e) {
            Throwable c = e.getCause() != null ? e.getCause() : e;
            Store.event(ctx, "chiavi: dimentica non riuscito " + c.getClass().getSimpleName());
            return c.getClass().getSimpleName();
        }
    }

    /** IUsbManager del sistema (API nascosta, permesso MANAGE_USB: concesso all'utente di sistema). */
    static Object usbManager() throws Exception {
        IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "usb");
        if (b == null) throw new IllegalStateException("servizio usb assente");
        return Class.forName("android.hardware.usb.IUsbManager$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
    }

    /** Impronta MD5 della chiave, come la mostra Android (AA:BB:…). */
    static String fingerprint(String key) {
        try {
            String b64 = key.split("\\s+")[0];
            byte[] d = MessageDigest.getInstance("MD5").digest(Base64.decode(b64, Base64.DEFAULT));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < d.length; i++) {
                if (i > 0) sb.append(':');
                sb.append(String.format(Locale.ROOT, "%02X", d[i]));
            }
            return sb.toString();
        } catch (Throwable e) {
            return "?";
        }
    }

    /** verifica.chiavi: si può leggere il registro e c'è il servizio usb? (senza autorizzare niente) */
    static String verify(Context ctx) {
        String usb;
        try {
            Object u = usbManager();
            u.getClass().getMethod("clearUsbDebuggingKeys");   // solo la presenza del metodo
            usb = "servizio usb presente";
        } catch (Throwable e) {
            usb = "servizio usb non raggiungibile (" + e.getClass().getSimpleName() + ")";
        }
        String log;
        try {
            Process p = new ProcessBuilder("logcat", "-b", "system", "-d", "-t", "1").redirectErrorStream(true).start();
            boolean ok = p.waitFor(3, java.util.concurrent.TimeUnit.SECONDS) && p.exitValue() == 0;
            if (!ok) p.destroy();
            log = ok ? "registro di sistema leggibile" : "registro di sistema non leggibile";
        } catch (Throwable e) {
            log = "registro non leggibile (" + e.getClass().getSimpleName() + ")";
        }
        // 0.1.3: con l'ADB spento l'ascolto deve essere «spenta» (un ascolto fermato non è un errore)
        Adb.Stato st = Adb.get(ctx).read();
        String now = state;
        String ascolto = st.usbOn || st.wifiOn ? "ascolto " + now
                : ("spenta".equals(now) ? Verifiche.SI : Verifiche.NO) + " ascolto con l'ADB spento: " + now;
        return usb + " · " + log + " · " + ascolto;
    }
}
