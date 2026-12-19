// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

/**
 * Invio del registro nel repository privato dei log, tramite il ponte Cloudflare come MG4 Energia:
 *   ADB-<modello>/<codice installazione>/<aaaa-mm-gg>/<hh-mm-ss>-<motivo>.txt
 * Chiave e indirizzo del ponte non sono nel codice: build.sh genera LogConfig da tools/log-token.txt e
 * tools/log-relay.txt (esclusi da git) e cancella il sorgente generato dopo la compilazione.
 * Oggi il ponte non accetta ancora le cartelle «ADB-»: finché non le accetta l'invio non riesce, i file restano in coda
 * (al massimo 20) e nel registro va al massimo una riga d'errore al giorno.
 */
final class LogSend {
    private static final String REPO = "ernestomicco2026-cell/mg4-launcher-logs";
    private static final int MAX_QUEUE = 20;
    private static final long SOON_MS = 8000;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Runnable soon;
    /** Esito dell'ultimo invio, per le impostazioni. */
    static volatile String last = "";

    private LogSend() {
    }

    static boolean configured() {
        return LogConfig.token().length() > 10 && LogConfig.relay().startsWith("https://");
    }

    static final class RelayError extends Exception {
        private static final long serialVersionUID = 1L;
        final int code;

        RelayError(int code) {
            super("HTTP " + code);
            this.code = code;
        }
    }

    /** Dopo un comando: un solo invio qualche secondo dopo (più comandi di fila = un file solo). Solo con Invio log acceso. */
    static synchronized void soon(Context c, String why) {
        Context ctx = c.getApplicationContext();
        if (!Store.logOn(ctx)) return;
        if (soon != null) MAIN.removeCallbacks(soon);
        soon = () -> send(ctx, why, null);
        MAIN.postDelayed(soon, SOON_MS);
    }

    /** Invia adesso (in un thread a parte). done riceve "ok" o l'errore; può essere null. */
    static void send(Context c, String why, java.util.function.Consumer<String> done) {
        Context ctx = c.getApplicationContext();
        String text = Store.text(ctx);
        Store.markSent();
        new Thread(() -> {
            String r;
            if (!configured()) r = "invio log non configurato in questa versione";
            else {
                String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                String time = new SimpleDateFormat("HH-mm-ss", Locale.US).format(new Date());
                String path = "ADB-" + Model.get(ctx) + "/" + Store.installId(ctx) + "/" + day + "/" + time + "-" + why + ".txt";
                byte[] data;
                try {
                    data = text.getBytes("UTF-8");
                } catch (Exception e) {
                    data = text.getBytes();
                }
                try {
                    put(path, data);
                    r = "ok";
                    flush(ctx);
                } catch (RelayError e) {
                    if (e.code == 413) r = "troppo grande per il ponte: non inviato";
                    else {
                        r = (e.code == 401 || e.code == 403 ? "il ponte non accetta l'invio (" + e.getMessage() + ", cartella ADB- non ancora ammessa?)"
                                : "non inviato (" + e.getMessage() + ")") + ", resta in coda";
                        enqueue(ctx, path, data);
                    }
                } catch (Exception e) {
                    r = "non inviato (" + e.getClass().getSimpleName() + "), resta in coda";
                    enqueue(ctx, path, data);
                }
            }
            last = r;
            android.util.Log.i(Store.TAG, "log: " + r);
            if (!"ok".equals(r)) {   // al massimo una riga d'errore al giorno nel registro
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                if (!today.equals(Store.logErrorDay(ctx))) {
                    Store.setLogErrorDay(ctx, today);
                    Store.event(ctx, "log: " + r + " (prossima riga domani)");
                }
            }
            if (done != null) done.accept(r);
        }, "mg4-adb-log").start();
    }

    private static File queueDir(Context c) {
        File d = new File(c.createDeviceProtectedStorageContext().getFilesDir(), "log-coda");
        //noinspection ResultOfMethodCallIgnored
        d.mkdirs();
        return d;
    }

    private static void enqueue(Context c, String path, byte[] data) {
        File dir = queueDir(c);
        File[] old = dir.listFiles();
        if (old != null && old.length >= MAX_QUEUE) {
            Arrays.sort(old, (a, b) -> a.getName().compareTo(b.getName()));
            for (int i = 0; i <= old.length - MAX_QUEUE; i++) //noinspection ResultOfMethodCallIgnored
                old[i].delete();
        }
        try (OutputStream o = new FileOutputStream(new File(dir, path.replace('/', '~')))) {
            o.write(data);
        } catch (Exception ignored) {
        }
    }

    private static void flush(Context c) {
        File[] files = queueDir(c).listFiles();
        if (files == null) return;
        Arrays.sort(files, (a, b) -> a.getName().compareTo(b.getName()));
        for (File f : files) {
            try {
                put(f.getName().replace('~', '/'), readAll(new FileInputStream(f)));
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            } catch (RelayError e) {
                if (e.code != 413) return;
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            } catch (Exception e) {
                return;
            }
        }
    }

    private static void put(String path, byte[] data) throws Exception {
        JSONObject body = new JSONObject();
        body.put("message", "log " + path);
        body.put("content", Base64.encodeToString(data, Base64.NO_WRAP));
        HttpURLConnection c = (HttpURLConnection) new URL(LogConfig.relay() + "/repos/" + REPO + "/contents/" + path).openConnection();
        c.setRequestMethod("PUT");
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setDoOutput(true);
        c.setRequestProperty("Authorization", "Bearer " + LogConfig.token());
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setRequestProperty("User-Agent", "MG4ADB");
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        try (OutputStream o = c.getOutputStream()) {
            o.write(body.toString().getBytes("UTF-8"));
        }
        int code = c.getResponseCode();
        c.disconnect();
        if (code == 422) return;
        if (code != 200 && code != 201) throw new RelayError(code);
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream i = in) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = i.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toByteArray();
        }
    }
}
