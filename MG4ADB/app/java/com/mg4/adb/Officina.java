// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.Settings;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 0.1.4: officina comune di tutte le app MG4 (regola comune del 28/12, sostituisce le officine proprie).
 * Contratto uguale in tutte le app: Settings.Global «mg4_officina_fino» = ora di fine in ms UTC come testo (vuota, «0»,
 * non numerica o passata = spenta), «mg4_officina_da» = pacchetto che l'ha accesa (solo per i log), meta-data
 * «mg4.officina_comune» = 1 nel manifest.
 * MG4 ADB in officina spegne il debug USB e Wi-Fi e alla fine NON lo riaccende da solo (sicurezza): nella schermata resta
 * «Il debug è stato spento per l'officina» finché l'utente non lo riaccende a mano. Niente aggiornamenti durante
 * l'officina (Updater). Settings.Global si legge anche prima dello sblocco; lo stato «visto» è nella memoria DE (Store).
 */
final class Officina {
    static final String FINO = "mg4_officina_fino", DA = "mg4_officina_da", META = "mg4.officina_comune";
    static final String ACTION_SCADENZA = "com.mg4.adb.OFFICINA_SCADENZA";
    static final int[] GIORNI = {1, 3, 7};
    static final long GIORNO_MS = 24L * 3600_000L;
    /** Esiti di cambio(): cosa è successo rispetto all'ultimo stato visto. */
    static final int NESSUNO = 0, ACCESA = 1, SCADUTA = 2, TERMINATA = 3;

    private static Handler work;
    private static volatile boolean observing;

    private Officina() {
    }

    // ---- regole, senza Android (prove/ProveOfficina) ---------------------------------------------------------------

    /** Ora di fine scritta nella chiave; 0 se assente, vuota, «0», negativa o non numerica. */
    static long leggi(String valore) {
        if (valore == null) return 0;
        String v = valore.trim();
        if (v.isEmpty()) return 0;
        try {
            long n = Long.parseLong(v);
            return n > 0 ? n : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static boolean attiva(String valore, long adesso) {
        return leggi(valore) > adesso;
    }

    static boolean ammessi(int giorni) {
        for (int g : GIORNI) if (g == giorni) return true;
        return false;
    }

    static long fineDopo(long adesso, int giorni) {
        if (!ammessi(giorni)) throw new IllegalArgumentException("giorni non ammessi: " + giorni);
        return adesso + giorni * GIORNO_MS;
    }

    /**
     * Cambio di stato rispetto all'ultimo visto: ACCESA (era spenta, ora attiva), SCADUTA (era attiva, l'ora di fine è
     * passata), TERMINATA (era attiva, la chiave è «0», vuota o cancellata: «Termina» da un'app), NESSUNO.
     */
    static int cambio(boolean vistaAttiva, String valore, long adesso) {
        boolean ora = attiva(valore, adesso);
        if (ora && !vistaAttiva) return ACCESA;
        if (!ora && vistaAttiva) return leggi(valore) > 0 ? SCADUTA : TERMINATA;
        return NESSUNO;
    }

    /**
     * Passaggio dalla vecchia officina propria di un'app: valore da scrivere nella chiave comune (0 = niente). Si scrive
     * solo se la vecchia finisce più tardi di quella comune già scritta. MG4 ADB non aveva un'officina propria: resta
     * per la regola comune e per le prove.
     */
    static long vecchiaDaPortare(long vecchiaFine, long comuneFine) {
        return vecchiaFine > comuneFine ? vecchiaFine : 0;
    }

    // ---- Android ---------------------------------------------------------------------------------------------------

    static String raw(Context c) {
        try {
            return Settings.Global.getString(c.getContentResolver(), FINO);
        } catch (Throwable e) {
            return null;
        }
    }

    static boolean active(Context c) {
        return attiva(raw(c), System.currentTimeMillis());
    }

    static long until(Context c) {
        return leggi(raw(c));
    }

    static String by(Context c) {
        try {
            String v = Settings.Global.getString(c.getContentResolver(), DA);
            return v == null || v.isEmpty() ? "?" : v;
        } catch (Throwable e) {
            return "?";
        }
    }

    /** MG4 ADB è un'app di sistema con WRITE_SECURE_SETTINGS: di norma può scrivere la chiave. */
    static boolean canWrite(Context c) {
        return c.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED;
    }

    /** «Attiva» per 1, 3 o 7 giorni (dopo la conferma). false se non si può scrivere. */
    static boolean turnOn(Context c, int giorni) {
        if (!ammessi(giorni)) return false;
        long end = fineDopo(System.currentTimeMillis(), giorni);
        boolean ok = put(c, DA, c.getPackageName()) && put(c, FINO, String.valueOf(end));
        Store.event(c, "officina: attiva per " + giorni + (giorni == 1 ? " giorno" : " giorni") + " da MG4 ADB · scrittura " + (ok ? "riuscita" : "non riuscita"));
        apply(c, "attiva da MG4 ADB");
        return ok;
    }

    /** «Termina»: scrive «0». */
    static boolean turnOff(Context c) {
        boolean ok = put(c, DA, c.getPackageName()) && put(c, FINO, "0");
        Store.event(c, "officina: Termina da MG4 ADB · scrittura " + (ok ? "riuscita" : "non riuscita"));
        apply(c, "Termina da MG4 ADB");
        return ok;
    }

    private static boolean put(Context c, String key, String value) {
        try {
            return Settings.Global.putString(c.getContentResolver(), key, value);
        } catch (Throwable e) {
            return false;
        }
    }

    /** Ascolto dal vivo della chiave (una volta per processo) e controllo subito. Dal servizio e dalla schermata. */
    static synchronized void start(Context c) {
        final Context ctx = c.getApplicationContext();
        if (work == null) {
            HandlerThread t = new HandlerThread("mg4-adb-officina");
            t.start();
            work = new Handler(t.getLooper());
            try {
                ctx.getContentResolver().registerContentObserver(Settings.Global.getUriFor(FINO), false, new ContentObserver(work) {
                    @Override
                    public void onChange(boolean self) {
                        apply(ctx, "chiave cambiata");
                    }
                });
                observing = true;
            } catch (Throwable e) {
                Store.event(ctx, "officina: osservatore non registrato " + e.getClass().getSimpleName());
            }
        }
        work.post(() -> apply(ctx, "controllo"));
    }

    static boolean observing() {
        return observing;
    }

    /**
     * Segue lo stato: all'accensione dell'officina spegne il debug (una volta), alla fine scrive la riga e basta (il debug
     * non si riaccende da solo). Mentre è attiva al massimo una riga al giorno. Da un thread di lavoro.
     */
    static synchronized void apply(Context c, String why) {
        long now = System.currentTimeMillis();
        String v = raw(c);
        int ch = cambio(Store.officinaSeen(c), v, now);
        String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(now));
        if (ch == ACCESA) {
            Store.setOfficinaSeen(c, true);
            Store.setOfficinaDay(c, day);
            Store.event(c, "officina.stato = accesa da " + by(c) + " fino al " + date(leggi(v)) + " (" + why + ")");
            debugOff(c);
            schedule(c, leggi(v));
        } else if (ch == SCADUTA || ch == TERMINATA) {
            Store.setOfficinaSeen(c, false);
            Store.event(c, "officina.stato = spenta (" + (ch == SCADUTA ? "scaduta" : "Termina da " + by(c)) + ") · il debug resta spento: lo riaccende l'utente");
        } else if (attiva(v, now)) {
            schedule(c, leggi(v));
            if (!day.equals(Store.officinaDay(c))) {
                Store.setOfficinaDay(c, day);
                Store.event(c, "officina.stato = accesa da " + by(c) + " fino al " + date(leggi(v)));
            }
        }
    }

    /** Spegne USB e Wi-Fi e toglie la scelta salvata, così il ripristino all'avvio non li riaccende. */
    private static void debugOff(Context c) {
        Adb a = Adb.get(c);
        Adb.Stato s = a.read();
        boolean was = s.usbOn || s.wifiOn || Store.wantUsb(c) || Store.wantWifi(c);
        String esito = "nulla da spegnere";
        if (s.usbOn || s.wifiOn) esito = a.allOffSync("officina").code;
        Store.setWantUsb(c, false);
        Store.setWantWifi(c, false);
        Chiavi.stop();
        if (was) Store.setOfficinaOff(c, true);
        Store.event(c, "officina: debug spento · esito " + esito + " · dopo: " + a.read().line());
    }

    /** Allarme alla scadenza (il debug non si riaccende: serve solo a scrivere «scaduta» e a ripartire con gli aggiornamenti). */
    private static void schedule(Context c, long end) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            Intent i = new Intent(ACTION_SCADENZA).setClass(c, BootReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(c, 0x4F46, i, PendingIntent.FLAG_UPDATE_CURRENT);
            am.set(AlarmManager.RTC, end + 1000, pi);
        } catch (Throwable e) {
            Store.event(c, "officina: allarme non impostato " + e.getClass().getSimpleName());
        }
    }

    /** Valore del meta-data mg4.officina_comune nel manifest (Android lo salva come numero 1). */
    private static String meta(Context c) {
        try {
            android.os.Bundle b = c.getPackageManager().getApplicationInfo(c.getPackageName(), PackageManager.GET_META_DATA).metaData;
            Object v = b == null ? null : b.get(META);
            return v == null ? Verifiche.NO + " assente" : Verifiche.SI + " = " + v;
        } catch (Throwable e) {
            return Verifiche.NO + " non letto";
        }
    }

    static String date(long ms) {
        return ms <= 0 ? "-" : new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(ms));
    }

    /** Riga di verifica.officina. */
    static String verify(Context c) {
        String v = raw(c);
        boolean on = attiva(v, System.currentTimeMillis());
        return Verifiche.SI + " chiave «" + (v == null ? "assente" : v) + "» letta"
                + " · scrittura " + (canWrite(c) ? "permessa" : "non permessa (si attiva da MG4 Store)")
                + " · " + (observing ? Verifiche.SI + " osservatore registrato" : Verifiche.NO + " osservatore non registrato")
                + " · meta-data " + META + " " + meta(c)
                + " · stato " + (on ? "accesa da " + by(c) + " fino al " + date(leggi(v)) : "spenta")
                + " · cosa fa MG4 ADB: " + (on ? "debug spento, aggiornamenti fermi" : Store.officinaOff(c)
                ? "debug spento per l'officina, da riaccendere a mano" : "niente")
                + " · vecchia officina propria: nessuna (niente da portare)";
    }
}
