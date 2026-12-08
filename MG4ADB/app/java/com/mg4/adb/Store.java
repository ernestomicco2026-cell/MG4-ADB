package com.mg4.adb;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

/**
 * Preferenze di MG4 ADB e registro degli eventi (il log che parte verso il ponte). Le preferenze stanno nella memoria
 * "device protected", così il ricevitore dell'avvio le legge anche prima dello sblocco.
 * Nei log mai l'indirizzo IP completo (solo «presente») e mai il nome della rete Wi-Fi.
 */
final class Store {
    static final String TAG = "MG4ADB";
    /** Porta di serie dell'ADB via Wi-Fi. */
    static final int DEFAULT_PORT = 5555;

    private Store() {
    }

    private static SharedPreferences sp(Context c) {
        return c.createDeviceProtectedStorageContext().getSharedPreferences("mg4adb", Context.MODE_PRIVATE);
    }

    // ---- scelte dell'utente ----------------------------------------------------------------------------------------

    /** USB e Wi-Fi come li ha scelti l'utente (si rimettono così dopo un aggiornamento o un riavvio). */
    static boolean wantUsb(Context c) {
        return sp(c).getBoolean("vuoleUsb", false);
    }

    static void setWantUsb(Context c, boolean v) {
        sp(c).edit().putBoolean("vuoleUsb", v).commit();
    }

    static boolean wantWifi(Context c) {
        return sp(c).getBoolean("vuoleWifi", false);
    }

    static void setWantWifi(Context c, boolean v) {
        sp(c).edit().putBoolean("vuoleWifi", v).commit();
    }

    static int port(Context c) {
        int p = sp(c).getInt("porta", DEFAULT_PORT);
        return p >= 1024 && p <= 65535 ? p : DEFAULT_PORT;
    }

    static void setPort(Context c, int p) {
        sp(c).edit().putInt("porta", p).commit();
    }

    // ---- valori originali (prima della prima accensione), per rimettere tutto com'era --------------------------------

    static String orig(Context c, String key) {
        return sp(c).getString("orig." + key, null);
    }

    static void setOrig(Context c, String key, String v) {
        sp(c).edit().putString("orig." + key, v == null ? "" : v).commit();
    }

    static void clearOrig(Context c, String... keys) {
        SharedPreferences.Editor e = sp(c).edit();
        for (String k : keys) e.remove("orig." + k);
        e.commit();
    }

    /** Proprietà usata per la porta del Wi-Fi ("service.adb.tcp.port" o "persist.adb.tcp.port"), "" se nessuna. */
    static String wifiProp(Context c) {
        return sp(c).getString("wifiProp", "");
    }

    static void setWifiProp(Context c, String v) {
        sp(c).edit().putString("wifiProp", v).commit();
    }

    // ---- aspetto ------------------------------------------------------------------------------------------------

    static final int THEME_AUTO = 0, THEME_LIGHT = 1, THEME_DARK = 2;

    static int themeMode(Context c) {
        return sp(c).getInt("tema", THEME_AUTO);
    }

    static void setThemeMode(Context c, int m) {
        sp(c).edit().putInt("tema", m).apply();
    }

    static String language(Context c) {
        return sp(c).getString("lingua", L.AUTO);
    }

    static void setLanguage(Context c, String code) {
        sp(c).edit().putString("lingua", code).apply();
    }

    /** Modello scelto a mano: MG4 ADB lo riconosce sempre da solo. */
    static String model(Context c) {
        return "";
    }

    // ---- sistema -------------------------------------------------------------------------------------------------

    static boolean logOn(Context c) {
        return sp(c).getBoolean("invioLog", true);
    }

    static void setLogOn(Context c, boolean v) {
        sp(c).edit().putBoolean("invioLog", v).apply();
    }

    static boolean askOnData(Context c) {
        return sp(c).getBoolean("chiediDati", true);
    }

    static void setAskOnData(Context c, boolean v) {
        sp(c).edit().putBoolean("chiediDati", v).apply();
    }

    static long askLater(Context c, String key) {
        return sp(c).getLong("piuTardi." + key, 0);
    }

    static void setAskLater(Context c, String key, long at) {
        sp(c).edit().putLong("piuTardi." + key, at).apply();
    }

    static String updateErrorDay(Context c) {
        return sp(c).getString("aggErroreGiorno", "");
    }

    static void setUpdateErrorDay(Context c, String d) {
        sp(c).edit().putString("aggErroreGiorno", d).apply();
    }

    /** Giorno dell'ultimo errore del ponte scritto nel registro (una riga al giorno). */
    static String logErrorDay(Context c) {
        return sp(c).getString("logErroreGiorno", "");
    }

    static void setLogErrorDay(Context c, String d) {
        sp(c).edit().putString("logErroreGiorno", d).apply();
    }

    static String updateOffered(Context c) {
        return sp(c).getString("aggProposta", "");
    }

    static void setUpdateOffered(Context c, String v) {
        sp(c).edit().putString("aggProposta", v).apply();
    }

    /** Ultima versione per cui è stato fatto il controllo funzioni automatico. */
    static String checkedVersion(Context c) {
        return sp(c).getString("verificataVersione", "");
    }

    static void setCheckedVersion(Context c, String v) {
        sp(c).edit().putString("verificataVersione", v).apply();
    }

    static String lastCheck(Context c) {
        return sp(c).getString("ultimaVerifica", "");
    }

    static void setLastCheck(Context c, String v) {
        sp(c).edit().putString("ultimaVerifica", v).apply();
    }

    /** Codice dell'installazione (cartella dei log), casuale e senza dati dell'auto. */
    static synchronized String installId(Context c) {
        String id = sp(c).getString("idInstallazione", null);
        if (id == null) {
            id = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
            sp(c).edit().putString("idInstallazione", id).commit();
        }
        return id;
    }

    // ---- registro ------------------------------------------------------------------------------------------------

    private static final ArrayDeque<String> EVENTS = new ArrayDeque<>();
    private static int eventCount, sentCount;

    static synchronized boolean unsent() {
        return eventCount != sentCount;
    }

    static synchronized void markSent() {
        sentCount = eventCount;
    }

    /**
     * Aggiunge una riga al registro. Sotto il lucchetto solo l'aggiunta: il file si riscrive su un thread a parte,
     * senza tenere il lucchetto mentre si leggono stato, tema e aggiornamenti (niente blocchi incrociati con Tema e Adb).
     */
    static void event(Context c, String what) {
        String line = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + "  " + what;
        Log.i(TAG, what);
        synchronized (Store.class) {
            eventCount++;
            EVENTS.addLast(line);
            while (EVENTS.size() > 300) EVENTS.removeFirst();
        }
        Context ctx = c.getApplicationContext();
        WRITER.execute(() -> write(ctx));
    }

    private static final java.util.concurrent.ExecutorService WRITER = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "mg4-adb-registro");
        t.setDaemon(true);
        return t;
    });

    static String text(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("MG4 ADB ").append(BuildInfo.version(c)).append(" · ")
                .append(new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(new Date())).append('\n');
        sb.append("modello: ").append(Model.get(c)).append(" (riconosciuto: ").append(Model.how(c)).append(")")
                .append(" · software ").append(Model.software().isEmpty() ? "?" : Model.software()).append('\n');
        sb.append("lingua: ").append(language(c)).append(" · tema = ").append(Tema.stateText(c)).append('\n');
        sb.append("stato: ").append(Adb.get(c).stateLine()).append('\n');
        sb.append("scelte: usb ").append(wantUsb(c) ? "acceso" : "spento").append(" · wifi ")
                .append(wantWifi(c) ? "acceso" : "spento").append(" · porta ").append(port(c)).append('\n');
        sb.append("conferma del computer: ").append(Chiavi.state()).append('\n');
        sb.append("ultima verifica: ").append(lastCheck(c).isEmpty() ? "mai fatta" : lastCheck(c)).append('\n');
        sb.append("aggiornamenti: ").append(Updater.get(c).autoState()).append('\n');
        sb.append("\n== EVENTI ==\n");
        String[] ev;
        synchronized (Store.class) {
            ev = EVENTS.toArray(new String[0]);
        }
        for (String e : ev) sb.append(e).append('\n');
        return sb.toString();
    }

    private static void write(Context c) {
        try {
            File dir = c.getApplicationContext().getExternalFilesDir(null);
            if (dir == null) return;
            try (FileOutputStream o = new FileOutputStream(new File(dir, "diagnostica.txt"))) {
                o.write(text(c).getBytes("UTF-8"));
            }
        } catch (Throwable ignored) {
        }
    }
}
