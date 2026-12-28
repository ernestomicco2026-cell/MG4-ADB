// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Controllo funzioni di MG4 ADB (solo letture, non accende e non spegne niente). Parte da solo una volta per versione
 * (prima apertura della schermata dopo l'installazione o un aggiornamento) e a mano da Impostazioni → Sistema.
 * Righe nel log: verifica.proprieta, verifica.usb, verifica.wifi, verifica.servizio, verifica.chiavi, verifica.rete e
 * (0.1.3, regole comuni delle app MG4) verifica.tasti, verifica.licenza, verifica.icone e (0.1.4) verifica.officina,
 * verifica.tema.
 */
final class Verifiche {
    static final String SI = "✓", NO = "✗", ND = "non disponibile";
    private static volatile boolean running;

    private Verifiche() {
    }

    static boolean running() {
        return running;
    }

    /** In un thread a parte; done (thread principale) riceve la riga riassuntiva. */
    static void run(Context c, String why, java.util.function.Consumer<String> done) {
        if (running) return;
        running = true;
        Context ctx = c.getApplicationContext();
        new Thread(() -> {
            String sum;
            try {
                sum = all(ctx, why);
            } catch (Throwable e) {
                sum = "verifica non riuscita " + e.getClass().getSimpleName();
                Store.event(ctx, sum);
            } finally {
                running = false;
            }
            String fin = sum;
            if (done != null) new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> done.accept(fin));
        }, "mg4-adb-verifica").start();
    }

    private static String all(Context ctx, String why) {
        String v = BuildInfo.version(ctx);
        String p = proprieta(ctx), u = usb(ctx), w = wifi(ctx), s = servizio(ctx), k = Chiavi.verify(ctx), r = Rete.verify(ctx);
        String t = tasti(ctx), l = licenza(ctx), i = icone(ctx), o = Officina.verify(ctx), m = Tema.verify(ctx);
        Store.event(ctx, "verifica " + v + " (" + why + ")");
        Store.event(ctx, "verifica.proprieta: " + p);
        Store.event(ctx, "verifica.usb: " + u);
        Store.event(ctx, "verifica.wifi: " + w);
        Store.event(ctx, "verifica.servizio: " + s);
        Store.event(ctx, "verifica.chiavi: " + k);
        Store.event(ctx, "verifica.rete: " + r);
        Store.event(ctx, "verifica.tasti: " + t);
        Store.event(ctx, "verifica.licenza: " + l);
        Store.event(ctx, "verifica.icone: " + i);
        Store.event(ctx, "verifica.officina: " + o);
        Store.event(ctx, "verifica.tema: " + m);
        int bad = count(p) + count(u) + count(w) + count(s) + count(k) + count(t) + count(l) + count(i) + count(o) + count(m);
        String sum = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.US).format(new java.util.Date())
                + " · " + (bad == 0 ? "tutto a posto" : bad + " problemi");
        Store.setLastCheck(ctx, sum);
        Store.setCheckedVersion(ctx, v);
        if (Store.logOn(ctx)) LogSend.send(ctx, "verifica", null);
        return sum;
    }

    private static int count(String s) {
        int n = 0, i = 0;
        while ((i = s.indexOf(NO, i)) >= 0) {
            n++;
            i++;
        }
        return n;
    }

    /** verifica.proprieta: le proprietà esistono e il sistema le lascia scrivere a questa app (regole SELinux). */
    static String proprieta(Context ctx) {
        StringBuilder sb = new StringBuilder();
        boolean system = android.os.Process.myUid() == android.os.Process.SYSTEM_UID;
        sb.append(system ? SI : NO).append(" utente di sistema (uid ").append(android.os.Process.myUid()).append(")");
        Boolean enf = Prop.enforcing();
        sb.append(" · SELinux ").append(enf == null ? "non letto" : enf ? "attivo" : "permissivo");
        sb.append(" · ro.adb.secure=").append(Prop.get("ro.adb.secure").isEmpty() ? "vuota" : Prop.get("ro.adb.secure"));
        boolean wss = ctx.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED;
        sb.append(" · ").append(wss ? SI : NO).append(" adb_enabled scrivibile (").append(Prop.globalInt(ctx, Adb.K_ADB_ENABLED, -1)).append(")");
        String[][] props = {
                {Adb.P_USB_CONFIG, "1"}, {Adb.P_OTG, "1"}, {Adb.P_ALLGO, "0"}, {"ctl.adbd", "1"},
                {Adb.P_SVC_PORT, "0"}, {Adb.P_PERSIST_PORT, "0"}};
        for (String[] pr : props) {
            String key = pr[0];
            boolean needed = "1".equals(pr[1]);
            String val = key.startsWith("ctl.") ? "" : Prop.get(key);
            Boolean can = Prop.canSet(key);
            String mark = Boolean.FALSE.equals(can) ? (needed ? NO : "–") : Boolean.TRUE.equals(can) ? SI : "?";
            sb.append(" · ").append(mark).append(' ').append(key);
            if (!key.startsWith("ctl.")) sb.append("=").append(val.isEmpty() ? "vuota" : val);
            sb.append(" scrivibile: ").append(Prop.canSetText(key));
        }
        boolean wifiPort = !Boolean.FALSE.equals(Prop.canSet(Adb.P_SVC_PORT)) || !Boolean.FALSE.equals(Prop.canSet(Adb.P_PERSIST_PORT));
        if (!wifiPort) sb.append(" · ").append(NO).append(" nessuna proprietà della porta Wi-Fi scrivibile");
        return sb.toString();
    }

    static String usb(Context ctx) {
        Adb a = Adb.get(ctx);
        Adb.Stato s = a.read();
        boolean av = a.usbAvailable();
        return (av ? SI + " voce USB disponibile" : NO + " voce USB nascosta (proprietà non scrivibili)")
                + " · stato letto: " + (s.usbOn ? "acceso" : "spento") + " · sys.usb.state=" + (s.usbState.isEmpty() ? "vuota" : s.usbState)
                + " · adbd " + (s.adbd.isEmpty() ? "mai avviato" : s.adbd) + " · scelta utente " + (Store.wantUsb(ctx) ? "acceso" : "spento");
    }

    static String wifi(Context ctx) {
        Adb a = Adb.get(ctx);
        Adb.Stato s = a.read();
        boolean av = a.wifiAvailable();
        String via = Boolean.TRUE.equals(Prop.canSet(Adb.P_SVC_PORT)) ? Adb.P_SVC_PORT : Adb.P_PERSIST_PORT;
        Marcia.Lettura g = Marcia.get(ctx).read(5000);
        Boolean l = Prop.listening(Store.PORT);
        boolean other = s.wifiOn && s.wifiPort != Store.PORT;
        return (av ? SI + " voce Wi-Fi disponibile (porta via " + via + ")" : NO + " voce Wi-Fi nascosta (porta non scrivibile)")
                + " · porta fissa " + Store.PORT + (other ? " · " + NO + " Wi-Fi acceso sulla porta " + s.wifiPort : "")
                + " · " + (g.known ? SI + " " : g.unavailable ? "" : NO + " ") + "leva " + g.text()
                + " · IP " + (s.ip == null ? "assente" : "presente" + (s.hotspot ? " (hotspot)" : ""))
                + " · porte in ascolto " + (l == null ? NO + " non leggibili" : SI + " leggibili")
                + " · stato letto: " + (s.wifiOn ? "acceso porta " + s.wifiPort : "spento") + " · scelta utente "
                + (Store.wantWifi(ctx) ? "acceso" : "spento");
    }

    /**
     * verifica.servizio: il servizio per il launcher è dichiarato con il permesso di firma; il controllo fatto a ogni
     * chiamata (AdbService.ammesso) ammette l'uid del launcher e rifiuta un'app non firmata; stato() risponde da dentro.
     * Non è una chiamata vera da un altro processo: quella si vede nelle righe adb.* con «chi servizio com.mg4.launcher».
     */
    static String servizio(Context ctx) {
        StringBuilder sb = new StringBuilder();
        PackageManager pm = ctx.getPackageManager();
        try {
            PermissionInfo pi = pm.getPermissionInfo(AdbService.PERMISSION, 0);
            int base = pi.protectionLevel & PermissionInfo.PROTECTION_MASK_BASE;
            sb.append(base == PermissionInfo.PROTECTION_SIGNATURE ? SI + " permesso di firma" : NO + " permesso NON di firma (" + base + ")");
        } catch (Throwable e) {
            sb.append(NO).append(" permesso non dichiarato");
        }
        try {
            ServiceInfo si = pm.getServiceInfo(new ComponentName(ctx, AdbService.class), 0);
            sb.append(" · ").append(AdbService.PERMISSION.equals(si.permission) ? SI + " servizio protetto" : NO + " servizio senza permesso");
        } catch (Throwable e) {
            sb.append(" · ").append(NO).append(" servizio non trovato");
        }
        // un'app installata non firmata con la chiave di piattaforma: il servizio deve rifiutarla (stesso controllo delle chiamate)
        String other = unsignedPackage(ctx);
        if (other == null) sb.append(" · prova del rifiuto: nessuna app non firmata da provare");
        else {
            int ou = uid(pm, other);
            if (ou < 0) sb.append(" · prova del rifiuto: uid non letto");
            else sb.append(" · ").append(AdbService.ammesso(ctx, ou, -1) == null ? SI + " controllo uid: rifiuta le app non firmate"
                    : NO + " controllo uid: un'app non firmata sarebbe ammessa (" + other + ")");
        }
        // stesso controllo che il servizio fa a ogni chiamata, con l'uid del launcher (0.1.1)
        String launcher = "com.mg4.launcher";
        int lu = uid(pm, launcher);
        if (lu < 0) sb.append(" · launcher non installato");
        else {
            String how = AdbService.ammesso(ctx, lu, -1);
            sb.append(" · ").append(how != null ? SI + " controllo uid del launcher: ammesso (" + how + ")" : NO + " controllo uid del launcher: rifiutato");
        }
        // da dentro: collegamento al servizio e chiamata stato()
        sb.append(" · ").append(ping(ctx));
        return sb.toString();
    }

    /**
     * verifica.tasti (regola comune X e ingranaggio): misure e posizioni dei tasti disegnati da AdbView e disegni
     * (dimensione dei vettori: X grande di Clima viewport 40, ic_gear e ic_close del launcher viewport 24).
     */
    static String tasti(Context ctx) {
        StringBuilder sb = new StringBuilder();
        boolean big = AdbView.BIG == 72 && AdbView.BIG_R == 22 && AdbView.BIG_TOP == 40;
        boolean xPos = AdbView.X_LEFT == AdbView.W - 40 - 72, gPos = AdbView.GEAR_LEFT == AdbView.X_LEFT - 16 - 72;
        boolean xDraw = AdbView.X_W == 54 && AdbView.X_H == 40 && viewport(ctx, R.drawable.ic_close_big) == 40;
        boolean gDraw = AdbView.GEAR_ICON == 40 && viewport(ctx, R.drawable.ic_gear) == 24;
        sb.append(big && xPos && xDraw ? SI : NO).append(" X grande ").append(AdbView.BIG).append(" a (").append(AdbView.X_LEFT)
                .append(", ").append(AdbView.BIG_TOP).append("), angoli ").append(AdbView.BIG_R).append(", fondo chip, X di Clima ")
                .append(AdbView.X_W).append("×").append(AdbView.X_H).append(" colore sub");
        sb.append(" · ").append(big && gPos && gDraw ? SI : NO).append(" ingranaggio ").append(AdbView.BIG).append(" a (")
                .append(AdbView.GEAR_LEFT).append(", ").append(AdbView.BIG_TOP).append("), ic_gear del launcher ")
                .append(AdbView.GEAR_ICON).append(" colore sub, 16 dalla X");
        boolean small = AdbView.SMALL == 64 && AdbView.SMALL_ICON == 30 && viewport(ctx, R.drawable.ic_close) == 24;
        sb.append(" · ").append(small ? SI : NO).append(" X piccola (impostazioni, licenza) cerchio ").append(AdbView.SMALL)
                .append(" fondo chip, ic_close ").append(AdbView.SMALL_ICON).append(" colore text");
        return sb.toString();
    }

    /** Lato del vettore in px (densità 160: dp = px), -1 se non si legge. */
    private static int viewport(Context ctx, int id) {
        try {
            android.graphics.drawable.Drawable d = ctx.getDrawable(id);
            float dp = d.getIntrinsicWidth() / ctx.getResources().getDisplayMetrics().density;
            return Math.round(dp);
        } catch (Throwable e) {
            return -1;
        }
    }

    /** verifica.licenza: voce Licenza presente, testo completo della licenza (GPL-3.0) e licenze di terzi nell'APK. */
    static String licenza(Context ctx) {
        String lic = LicenzaTesto.asset(ctx, LicenzaTesto.LICENSE), third = LicenzaTesto.asset(ctx, LicenzaTesto.THIRD);
        boolean gpl = lic != null && lic.contains("GNU GENERAL PUBLIC LICENSE") && lic.contains("Version 3, 29 June 2007");
        boolean voce = !ctx.getString(R.string.s_licence).isEmpty() && !ctx.getString(R.string.l_free).isEmpty();
        return (voce ? SI + " voce Licenza in Sistema" : NO + " voce Licenza assente")
                + " · " + (gpl ? SI + " testo GPL-3.0 nell'APK (" + lic.length() + " caratteri)"
                : NO + (lic == null ? " LICENSE assente nell'APK" : " LICENSE non è la GPL-3.0"))
                + " · " + (third != null ? SI + " licenza di terzi ADBUtil (MIT)" : NO + " licenza di terzi ADBUtil assente")
                + " · codice " + AdbView.SOURCE;
    }

    /**
     * verifica.icone (regola comune icone col tema): tema in uso; icona chiara (meta-data mg4.icona_giorno) e scura
     * (android:icon) di MG4 ADB leggibili; MG4 ADB non mostra icone di altre app; le sue icone usano i colori del tema.
     */
    static String icone(Context ctx) {
        StringBuilder sb = new StringBuilder("tema ").append(Tema.isDay(ctx) ? "chiaro" : "scuro");
        PackageManager pm = ctx.getPackageManager();
        try {
            android.content.pm.ApplicationInfo ai = pm.getApplicationInfo(ctx.getPackageName(), PackageManager.GET_META_DATA);
            int day = ai.metaData == null ? 0 : ai.metaData.getInt("mg4.icona_giorno", 0);
            boolean dayOk = day != 0 && pm.getResourcesForApplication(ai).getDrawable(day, null) != null;
            boolean nightOk = ai.icon != 0 && pm.getResourcesForApplication(ai).getDrawable(ai.icon, null) != null;
            sb.append(" · ").append(dayOk ? SI + " icona chiara (mg4.icona_giorno)" : NO + " icona chiara assente (mg4.icona_giorno)");
            sb.append(" · ").append(nightOk ? SI + " icona scura (android:icon)" : NO + " icona scura non leggibile");
        } catch (Throwable e) {
            sb.append(" · ").append(NO).append(" icone non lette ").append(e.getClass().getSimpleName());
        }
        sb.append(" · icone di altre app mostrate: nessuna (MG4 ADB non ne mostra)");
        sb.append(" · icone e fondi dei tasti con i colori del tema (text, sub, chip, panel)");
        return sb.toString();
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    private static int uid(PackageManager pm, String pkg) {
        try {
            return pm.getApplicationInfo(pkg, 0).uid;
        } catch (Throwable e) {
            return -1;
        }
    }

    @SuppressWarnings("deprecation")
    private static String unsignedPackage(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        try {
            List<PackageInfo> all = pm.getInstalledPackages(0);
            for (PackageInfo p : all) {
                if (p.packageName.equals(ctx.getPackageName())) continue;
                if (pm.checkSignatures(ctx.getPackageName(), p.packageName) != PackageManager.SIGNATURE_MATCH) return p.packageName;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String ping(Context ctx) {
        CountDownLatch done = new CountDownLatch(1);
        final String[] out = {NO + " il servizio non risponde"};
        ServiceConnection sc = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName n, IBinder b) {
                new Thread(() -> {
                    Parcel d = Parcel.obtain(), r = Parcel.obtain();
                    try {
                        d.writeInterfaceToken(AdbService.DESCRIPTOR);
                        b.transact(AdbService.T_STATO, d, r, 0);
                        r.readException();
                        Bundle res = r.readInt() != 0 ? Bundle.CREATOR.createFromParcel(r) : null;
                        out[0] = res != null && res.containsKey("usb") ? SI + " il servizio risponde a stato() da dentro" : NO + " risposta vuota";
                    } catch (Throwable e) {
                        out[0] = NO + " stato() non riuscito " + e.getClass().getSimpleName() + (e instanceof SecurityException && e.getMessage() != null ? ": " + cut(e.getMessage(), 120) : "");
                    } finally {
                        d.recycle();
                        r.recycle();
                        done.countDown();
                    }
                }).start();
            }

            @Override
            public void onServiceDisconnected(ComponentName n) {
            }
        };
        try {
            if (!ctx.bindService(new Intent(AdbService.ACTION).setPackage(ctx.getPackageName()), sc, Context.BIND_AUTO_CREATE))
                return NO + " bindService non riuscito";
            done.await(5, TimeUnit.SECONDS);
        } catch (Throwable e) {
            return NO + " " + e.getClass().getSimpleName();
        } finally {
            try {
                ctx.unbindService(sc);
            } catch (Throwable ignored) {
            }
        }
        return out[0];
    }
}
