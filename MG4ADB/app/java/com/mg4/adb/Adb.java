// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.Locale;

/**
 * Accende e spegne l'ADB dell'auto, via USB e via Wi-Fi. Un comando alla volta, su un solo thread: mentre uno è in
 * corso gli altri vengono rifiutati («occupato»), niente tentativi a raffica. Dopo ogni comando si rilegge lo stato
 * dopo 1,5 s (e una seconda lettura dopo altri 1,5 s se serve): si dice «fatto» solo se lo stato letto è cambiato.
 * <p>
 * Sequenza USB (idea da ADBUtil di lkernan, licenza MIT, riscritta da zero):
 * Settings.Global adb_enabled = 1 → persist.sys.service.otg_gadget = 1 → allgo.usb.interface = up →
 * sys.usb.config = none → sys.usb.config = mass_storage,adb → ctl.restart adbd.
 * Spento: tutto come prima (valori salvati prima della prima accensione).
 * <p>
 * Wi-Fi: porta in service.adb.tcp.port (se il sistema la lascia scrivere) oppure in persist.adb.tcp.port (sui
 * firmware MG4 studiati service.adb.tcp.port è shell_prop e un'app di sistema non la può scrivere), poi
 * ctl.restart adbd. Spento: service.adb.tcp.port -1 (o persist.adb.tcp.port com'era) e adbd riavviato o fermato.
 */
final class Adb {
    static final String K_ADB_ENABLED = "adb_enabled", P_USB_CONFIG = "sys.usb.config", P_USB_STATE = "sys.usb.state",
            P_OTG = "persist.sys.service.otg_gadget", P_ALLGO = "allgo.usb.interface", P_SVC_PORT = "service.adb.tcp.port",
            P_PERSIST_PORT = "persist.adb.tcp.port", P_ADBD = "init.svc.adbd";
    private static final String USB_ON = "mass_storage,adb";
    private static final long CHECK_MS = 1500;

    /** Esito di un comando: codice per il servizio, testo per lo schermo (risorsa) e motivo in italiano per il log. */
    static final class Esito {
        static final String OK = "ok", NON_CAMBIATO = "non_cambiato", RIFIUTATO = "rifiutato", OCCUPATO = "occupato",
                ERRORE = "errore", NON_DISPONIBILE = "non_disponibile";
        final String code;
        final int msg;
        final Object[] args;
        final String motivo;

        Esito(String code, int msg, String motivo, Object... args) {
            this.code = code;
            this.msg = msg;
            this.motivo = motivo;
            this.args = args;
        }

        boolean ok() {
            return OK.equals(code);
        }

        String screen() {
            return L.f(msg, args);
        }
    }

    /** Fotografia dello stato letto. */
    static final class Stato {
        String usbConfig, usbState, otg, allgo, adbd, svcPort, persistPort;
        int adbEnabled;
        boolean usbOn, adbdRunning, wifiOn;
        int wifiPort;
        String ip;
        boolean hotspot;

        String line() {
            return "usb " + (usbOn ? "acceso" : "spento") + " (sys.usb.state=" + usbState + ", sys.usb.config=" + usbConfig
                    + ", otg_gadget=" + otg + ", allgo=" + allgo + ", adb_enabled=" + adbEnabled + ") · adbd " + adbd
                    + " · wifi " + (wifiOn ? "acceso porta " + wifiPort : "spento") + " (service.adb.tcp.port="
                    + (svcPort.isEmpty() ? "vuota" : svcPort) + ", persist.adb.tcp.port=" + (persistPort.isEmpty() ? "vuota" : persistPort)
                    + ") · IP " + (ip == null ? "assente" : "presente" + (hotspot ? " (hotspot dell'auto)" : ""));
        }
    }

    interface Done {
        void on(Esito e);
    }

    private static Adb instance;
    private final Context ctx;
    private final Handler work, main = new Handler(Looper.getMainLooper());
    private volatile boolean busy;

    static synchronized Adb get(Context c) {
        if (instance == null) {
            instance = new Adb(c.getApplicationContext());
            Store.migratePort(instance.ctx);   // 0.1.3: porta fissa 5555 (una volta sola)
        }
        return instance;
    }

    private Adb(Context c) {
        ctx = c;
        HandlerThread t = new HandlerThread("mg4-adb-comandi");
        t.start();
        work = new Handler(t.getLooper());
    }

    boolean busy() {
        return busy;
    }

    // ---- lettura -------------------------------------------------------------------------------------------------

    Stato read() {
        Stato s = new Stato();
        s.usbConfig = Prop.get(P_USB_CONFIG);
        s.usbState = Prop.get(P_USB_STATE);
        s.otg = Prop.get(P_OTG);
        s.allgo = Prop.get(P_ALLGO);
        s.adbd = Prop.get(P_ADBD);
        s.svcPort = Prop.get(P_SVC_PORT);
        s.persistPort = Prop.get(P_PERSIST_PORT);
        s.adbEnabled = Prop.globalInt(ctx, K_ADB_ENABLED, -1);
        s.adbdRunning = "running".equals(s.adbd);
        s.usbOn = s.adbdRunning && s.usbState.contains("adb");
        int p = Store.PORT;
        int active = activePort(s);
        Boolean l = Prop.listening(active > 0 ? active : p);
        s.wifiPort = active > 0 ? active : p;
        s.wifiOn = s.adbdRunning && active > 0 && !Boolean.FALSE.equals(l);
        String[] ip = ip();
        s.ip = ip[0];
        s.hotspot = ip[1] != null;
        return s;
    }

    /** Porta che adbd usa davvero (come adbd: prima service.adb.tcp.port, poi persist.adb.tcp.port), 0 = nessuna. */
    static int activePort(Stato s) {
        int sp = num(s.svcPort);
        if (!s.svcPort.isEmpty()) return sp > 0 ? sp : 0;
        int pp = num(s.persistPort);
        return pp > 0 ? pp : 0;
    }

    private static int num(String v) {
        try {
            return Integer.parseInt(v.trim());
        } catch (Throwable e) {
            return -1;
        }
    }

    String stateLine() {
        try {
            return read().line();
        } catch (Throwable e) {
            return "non letto (" + e.getClass().getSimpleName() + ")";
        }
    }

    /** Indirizzo IPv4 dell'auto sulla rete Wi-Fi (o del suo hotspot): {ip, "hotspot" o null}. */
    static String[] ip() {
        String found = null, hs = null;
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                String n = ni.getName().toLowerCase(Locale.ROOT);
                boolean ap = n.startsWith("ap") || n.startsWith("swlan") || n.startsWith("softap");
                if (!(n.startsWith("wlan") || ap)) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        if (found == null || (hs != null && !ap)) {   // la rete del Wi-Fi vince sull'hotspot
                            found = a.getHostAddress();
                            hs = ap ? "hotspot" : null;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return new String[]{found, hs};
    }

    // ---- disponibilità (dalle regole SELinux, senza scrivere niente) ----------------------------------------------

    /** La voce USB si mostra solo se le proprietà esistono e il sistema le lascia scrivere (o non si sa). */
    boolean usbAvailable() {
        if (Prop.get(P_USB_CONFIG).isEmpty() && Prop.get(P_OTG).isEmpty()) return false;
        return !Boolean.FALSE.equals(Prop.canSet(P_USB_CONFIG)) && !Boolean.FALSE.equals(Prop.canSet(P_OTG))
                && !Boolean.FALSE.equals(Prop.canSet("ctl.adbd"));
    }

    boolean wifiAvailable() {
        boolean port = !Boolean.FALSE.equals(Prop.canSet(P_SVC_PORT)) || !Boolean.FALSE.equals(Prop.canSet(P_PERSIST_PORT));
        return port && !Boolean.FALSE.equals(Prop.canSet("ctl.adbd"));
    }

    // ---- comandi (asincroni per lo schermo, sincroni per il servizio) -----------------------------------------------

    void usbAsync(boolean on, String who, Done d) {
        run(() -> usb(on, who), d);
    }

    void wifiAsync(boolean on, int port, String who, Done d) {
        run(() -> wifi(on, port, who), d);
    }

    void allOffAsync(String who, Done d) {
        run(() -> allOff(who), d);
    }

    private interface Job {
        Esito go();
    }

    private void run(Job j, Done d) {
        if (busy) {
            if (d != null) d.on(busyEsito());
            return;
        }
        busy = true;
        work.post(() -> {
            Esito e;
            try {
                e = j.go();
            } catch (Throwable t) {
                e = new Esito(Esito.ERRORE, R.string.e_error, t.getClass().getSimpleName(), t.getClass().getSimpleName());
            } finally {
                busy = false;
            }
            Esito fin = e;
            if (d != null) main.post(() -> d.on(fin));
        });
    }

    private static Esito busyEsito() {
        return new Esito(Esito.OCCUPATO, R.string.e_busy, "un altro comando è in corso");
    }

    /** Comando sincrono (dal servizio per il launcher, su un thread del binder). */
    synchronized Esito usbSync(boolean on, String who) {
        if (busy) return busyEsito();
        busy = true;
        try {
            return usb(on, who);
        } finally {
            busy = false;
        }
    }

    synchronized Esito wifiSync(boolean on, int port, String who) {
        if (busy) return busyEsito();
        busy = true;
        try {
            return wifi(on, port, who);
        } finally {
            busy = false;
        }
    }

    synchronized Esito allOffSync(String who) {
        if (busy) return busyEsito();
        busy = true;
        try {
            return allOff(who);
        } finally {
            busy = false;
        }
    }

    // ---- USB -----------------------------------------------------------------------------------------------------

    private synchronized Esito usb(boolean on, String who) {
        Stato before = read();
        Esito e;
        if (on) e = usbOn(before);
        else e = usbOff(before, false);
        Stato after = read();
        if (e.ok()) Store.setWantUsb(ctx, on);
        else if (!on && !after.usbOn) Store.setWantUsb(ctx, false);
        if (on && e.ok()) Store.setOfficinaOff(ctx, false);   // 0.1.4: riacceso a mano dopo l'officina
        Store.event(ctx, "adb.usb: " + (on ? "acceso" : "spento") + " · esito " + e.code + " · motivo " + e.motivo
                + " · chi " + who + " · dopo: " + after.line());
        LogSend.soon(ctx, "comando");
        return e;
    }

    private Esito usbOn(Stato before) {
        if (!usbAvailable()) return new Esito(Esito.NON_DISPONIBILE, R.string.e_usb_unavailable, "proprietà non scrivibili su questo software");
        Marcia.Lettura g = Marcia.get(ctx).read(4000);
        if (g.notParkedForUsb()) return new Esito(Esito.RIFIUTATO, R.string.e_not_park, "leva non in P (" + g.text() + ")");
        if (before.usbOn) return new Esito(Esito.OK, R.string.e_usb_already_on, "era già acceso");
        saveOriginals(before);
        StringBuilder err = new StringBuilder();
        note(err, "adb_enabled", Prop.setGlobalInt(ctx, K_ADB_ENABLED, 1));
        note(err, P_OTG, Prop.set(P_OTG, "1"));
        if (!Prop.get(P_ALLGO).isEmpty() || Boolean.TRUE.equals(Prop.canSet(P_ALLGO))) note(err, P_ALLGO, Prop.set(P_ALLGO, "up"));
        String a = Prop.set(P_USB_CONFIG, "none");
        note(err, P_USB_CONFIG + "=none", a);
        SystemClock.sleep(400);
        String b = Prop.set(P_USB_CONFIG, USB_ON);
        note(err, P_USB_CONFIG + "=" + USB_ON, b);
        SystemClock.sleep(300);
        note(err, "ctl.restart adbd", Prop.set("ctl.restart", "adbd"));
        if (b != null) {   // la proprietà principale non è passata: rimetto com'era
            restoreUsb(read(), Store.wantWifi(ctx));
            return new Esito(Esito.ERRORE, R.string.e_refused, "sys.usb.config rifiutata: " + err, b);
        }
        Stato s = waitFor(true, -1);
        if (s.usbOn) return new Esito(Esito.OK, R.string.e_usb_on_ok, "ok" + (err.length() > 0 ? " (avvisi: " + err + ")" : "")
                + (g.known ? "" : " · leva non letta"));
        // non confermato: si rimette tutto com'era, così la porta USB non resta a metà (CarPlay/Android Auto)
        String back = restoreUsb(read(), Store.wantWifi(ctx) && before.wifiOn);
        Store.clearOrig(ctx, P_USB_CONFIG, P_OTG, P_ALLGO);
        if (!Store.wantWifi(ctx)) Store.clearOrig(ctx, K_ADB_ENABLED);
        return new Esito(Esito.NON_CAMBIATO, R.string.e_usb_not_changed, "stato non cambiato dopo 3 s: sys.usb.state="
                + s.usbState + ", adbd " + (s.adbd.isEmpty() ? "mai avviato" : s.adbd) + (err.length() > 0 ? " · " + err : "")
                + " · rimesso tutto com'era" + (back.isEmpty() ? "" : " (avvisi: " + back + ")"));
    }

    private Esito usbOff(Stato before, boolean silent) {
        if (!before.usbOn && !"1".equals(before.otg) && Store.orig(ctx, P_USB_CONFIG) == null)
            return new Esito(Esito.OK, R.string.e_usb_already_off, "era già spento");
        String err = restoreUsb(before, Store.wantWifi(ctx) && before.wifiOn);
        Stato s = waitFor(false, -1);
        if (!s.usbOn) {
            if (!Store.wantWifi(ctx)) Store.clearOrig(ctx, K_ADB_ENABLED);
            Store.clearOrig(ctx, P_USB_CONFIG, P_OTG, P_ALLGO);
            return new Esito(Esito.OK, R.string.e_usb_off_ok, "ok" + (err.isEmpty() ? "" : " (avvisi: " + err + ")"));
        }
        return new Esito(Esito.NON_CAMBIATO, R.string.e_usb_not_changed, "ancora acceso dopo 3 s: sys.usb.state=" + s.usbState
                + (err.isEmpty() ? "" : " · " + err));
    }

    /** Rimette USB, porta OTG e AllGo come prima. keepAdbd: il Wi-Fi resta acceso, adbd va solo riavviato. */
    private String restoreUsb(Stato now, boolean keepAdbd) {
        StringBuilder err = new StringBuilder();
        String cfg = Store.orig(ctx, P_USB_CONFIG);
        // se prima c'era CarPlay attivo (carplay_allgo) o una configurazione con adb, si torna a "host" come all'avvio
        if (cfg == null || cfg.isEmpty() || cfg.contains("adb") || "carplay_allgo".equals(cfg)) cfg = "host";
        if (!cfg.equals(now.usbConfig)) note(err, P_USB_CONFIG + "=" + cfg, Prop.set(P_USB_CONFIG, cfg));
        String otg = Store.orig(ctx, P_OTG);
        if (otg == null || otg.isEmpty()) otg = "0";
        if (!otg.equals(now.otg)) note(err, P_OTG + "=" + otg, Prop.set(P_OTG, otg));
        String allgo = Store.orig(ctx, P_ALLGO);
        if (allgo != null && !allgo.isEmpty() && !allgo.equals(now.allgo)) note(err, P_ALLGO + "=" + allgo, Prop.set(P_ALLGO, allgo));
        if (!keepAdbd) {
            String en = Store.orig(ctx, K_ADB_ENABLED);
            int v = en == null || en.isEmpty() ? 0 : Math.max(0, num(en));
            if (Prop.globalInt(ctx, K_ADB_ENABLED, -1) != v) note(err, "adb_enabled=" + v, Prop.setGlobalInt(ctx, K_ADB_ENABLED, v));
            note(err, "ctl.stop adbd", Prop.set("ctl.stop", "adbd"));
        } else {
            note(err, "ctl.restart adbd", Prop.set("ctl.restart", "adbd"));
        }
        return err.toString();
    }

    // ---- Wi-Fi ---------------------------------------------------------------------------------------------------

    private synchronized Esito wifi(boolean on, int port, String who) {
        Stato before = read();
        Esito e = on ? wifiOn(before, port) : wifiOff(before);
        Stato after = read();
        if (e.ok()) Store.setWantWifi(ctx, on);
        else if (!on && !after.wifiOn) Store.setWantWifi(ctx, false);
        if (on && e.ok()) Store.setOfficinaOff(ctx, false);   // 0.1.4: riacceso a mano dopo l'officina
        Store.event(ctx, "adb.wifi: " + (on ? "acceso" : "spento") + " · porta " + (on ? port : after.wifiPort) + " · esito "
                + e.code + " · motivo " + e.motivo + " · chi " + who + " · dopo: " + after.line());
        LogSend.soon(ctx, "comando");
        return e;
    }

    private Esito wifiOn(Stato before, int port) {
        if (!wifiAvailable()) return new Esito(Esito.NON_DISPONIBILE, R.string.e_wifi_unavailable, "porta non scrivibile su questo software");
        Marcia.Lettura g = Marcia.get(ctx).read(5000);
        if (!g.known) return new Esito(Esito.RIFIUTATO, R.string.e_gear_unknown, "leva " + g.text());
        if (!g.parked) return new Esito(Esito.RIFIUTATO, R.string.e_not_park, "leva non in P (" + g.text() + ")");
        if (before.wifiOn && before.wifiPort == port) return new Esito(Esito.OK, R.string.e_wifi_already_on, "era già acceso", port);
        saveOriginals(before);
        StringBuilder err = new StringBuilder();
        String cfgBefore = before.usbConfig;
        // adb_enabled serve al sistema per mostrare la conferma del computer (UsbDebuggingManager)
        if (before.adbEnabled != 1) note(err, "adb_enabled", Prop.setGlobalInt(ctx, K_ADB_ENABLED, 1));
        String used;
        String a = Prop.set(P_SVC_PORT, String.valueOf(port));
        if (a == null && String.valueOf(port).equals(Prop.get(P_SVC_PORT))) {
            used = P_SVC_PORT;
        } else {
            String b = Prop.set(P_PERSIST_PORT, String.valueOf(port));
            if (b != null) return new Esito(Esito.ERRORE, R.string.e_refused, "porta rifiutata: service " + a + ", persist " + b, b);
            used = P_PERSIST_PORT;
            String svc = Prop.get(P_SVC_PORT);
            if (!svc.isEmpty() && num(svc) != port) {   // adbd darebbe la precedenza a un'altra porta impostata da fuori
                note(err, "service.adb.tcp.port impostata da fuori a " + svc, "non modificabile da un'app");
            }
        }
        Store.setWifiProp(ctx, used);
        SystemClock.sleep(200);
        note(err, "ctl.restart adbd", Prop.set("ctl.restart", "adbd"));
        Stato s = waitFor(null, port);
        // adb_enabled può far cambiare la configurazione USB al sistema: con l'USB spenta la rimetto com'era
        if (!s.usbOn && !cfgBefore.equals(s.usbConfig) && !before.usbOn) {
            note(err, "sys.usb.config cambiata dal sistema da " + cfgBefore + " a " + s.usbConfig + ", rimessa", Prop.set(P_USB_CONFIG, cfgBefore));
            SystemClock.sleep(300);
            Prop.set("ctl.restart", "adbd");
            s = waitFor(null, port);
        }
        boolean listen = Boolean.TRUE.equals(Prop.listening(port));
        if (s.adbdRunning && listen) return new Esito(Esito.OK, R.string.e_wifi_on_ok, "ok via " + used
                + (err.length() > 0 ? " (avvisi: " + err + ")" : ""), port);
        // non confermato: porta e adb_enabled tornano com'erano (nessun ADB via Wi-Fi lasciato a metà)
        String why = "adbd " + (s.adbd.isEmpty() ? "mai avviato" : s.adbd) + ", in ascolto sulla porta " + port + ": "
                + (Prop.listening(port) == null ? "non si legge" : listen ? "sì" : "no") + " · via " + used + (err.length() > 0 ? " · " + err : "");
        Esito off = wifiOff(read());
        return new Esito(Esito.NON_CAMBIATO, R.string.e_wifi_not_changed, why + " · rimesso spento (" + off.code + ": " + off.motivo + ")");
    }

    private Esito wifiOff(Stato before) {
        int port = before.wifiPort;
        if (!before.wifiOn && Store.wifiProp(ctx).isEmpty() && Store.orig(ctx, P_PERSIST_PORT) == null)
            return new Esito(Esito.OK, R.string.e_wifi_already_off, "era già spento");
        StringBuilder err = new StringBuilder();
        String used = Store.wifiProp(ctx);
        // service.adb.tcp.port -1 (se il sistema la lascia scrivere); persist.adb.tcp.port com'era prima
        if (P_SVC_PORT.equals(used) || Boolean.TRUE.equals(Prop.canSet(P_SVC_PORT))) {
            String r = Prop.set(P_SVC_PORT, "-1");
            if (P_SVC_PORT.equals(used)) note(err, "service.adb.tcp.port=-1", r);
        }
        String op = Store.orig(ctx, P_PERSIST_PORT);
        String target = op == null ? "" : op;
        if (num(target) == port) target = "";   // la porta l'avevamo messa noi
        if (!target.equals(before.persistPort)) note(err, "persist.adb.tcp.port=" + (target.isEmpty() ? "vuota" : target), Prop.set(P_PERSIST_PORT, target));
        if (before.usbOn) {
            note(err, "ctl.restart adbd", Prop.set("ctl.restart", "adbd"));
        } else {
            String en = Store.orig(ctx, K_ADB_ENABLED);
            int v = en == null || en.isEmpty() ? 0 : Math.max(0, num(en));
            if (before.adbEnabled != v) note(err, "adb_enabled=" + v, Prop.setGlobalInt(ctx, K_ADB_ENABLED, v));
            note(err, "ctl.stop adbd", Prop.set("ctl.stop", "adbd"));
        }
        Stato s = waitFor(null, -1);
        boolean listen = Boolean.TRUE.equals(Prop.listening(port));
        if (!listen && !s.wifiOn) {
            Store.setWifiProp(ctx, "");
            Store.clearOrig(ctx, P_PERSIST_PORT, P_SVC_PORT);
            if (!before.usbOn) Store.clearOrig(ctx, K_ADB_ENABLED);
            return new Esito(Esito.OK, R.string.e_wifi_off_ok, "ok" + (err.length() > 0 ? " (avvisi: " + err + ")" : ""));
        }
        String ext = Prop.get(P_SVC_PORT);
        if (!ext.isEmpty() && num(ext) > 0 && !Boolean.TRUE.equals(Prop.canSet(P_SVC_PORT)))
            return new Esito(Esito.NON_CAMBIATO, R.string.e_wifi_external, "service.adb.tcp.port=" + ext + " impostata da fuori, l'app non la può cambiare", ext);
        return new Esito(Esito.NON_CAMBIATO, R.string.e_wifi_not_changed, "ancora in ascolto sulla porta " + port + (err.length() > 0 ? " · " + err : ""));
    }

    // ---- tutto spento --------------------------------------------------------------------------------------------

    /** Spegne Wi-Fi e USB e rimette tutto com'era (Disinstalla, servizio per il launcher e lo Store). */
    private synchronized Esito allOff(String who) {
        Stato before = read();
        Esito w = wifiOff(before);
        Esito u = usbOff(read(), true);
        Stato after = read();
        boolean ok = w.ok() && u.ok() && !after.usbOn && !after.wifiOn;
        if (ok) {
            Store.setWantUsb(ctx, false);
            Store.setWantWifi(ctx, false);
        }
        Esito e = ok ? new Esito(Esito.OK, R.string.e_all_off_ok, "ok")
                : new Esito(Esito.NON_CAMBIATO, R.string.e_all_off_partial, "wifi " + w.code + " (" + w.motivo + ") · usb " + u.code + " (" + u.motivo + ")");
        Store.event(ctx, "adb.tutto: spento · esito " + e.code + " · motivo " + e.motivo + " · chi " + who + " · dopo: " + after.line());
        return e;
    }

    // ---- dopo un aggiornamento o un riavvio ----------------------------------------------------------------------

    /**
     * Rimette lo stato scelto dall'utente. Da un thread di lavoro. Restituisce true se non c'è più niente da fare
     * (false = il Wi-Fi aspetta la leva in P: chi chiama riprova più tardi, senza raffiche).
     */
    synchronized boolean reconcile(String why) {
        if (busy) return false;
        busy = true;
        try {
            Stato s = read();
            boolean done = true;
            if (Store.wantUsb(ctx) && !s.usbOn) {
                Esito e = usbOn(s);
                Store.event(ctx, "adb.usb: ripristino (" + why + ") · esito " + e.code + " · motivo " + e.motivo);
                if (!e.ok()) done = !Esito.RIFIUTATO.equals(e.code);
            } else if (!Store.wantUsb(ctx) && "1".equals(s.otg) && !"1".equals(Store.orig(ctx, P_OTG)) && Store.orig(ctx, P_USB_CONFIG) != null) {
                // rimasto acceso per sbaglio (es. riavvio a metà): si rimette com'era
                Esito e = usbOff(s, true);
                Store.event(ctx, "adb.usb: rimesso spento (" + why + ", non scelto dall'utente) · esito " + e.code + " · motivo " + e.motivo);
            }
            s = read();
            if (Store.wantWifi(ctx) && !s.wifiOn) {
                Esito e = wifiOn(s, Store.PORT);
                Store.event(ctx, "adb.wifi: ripristino (" + why + ") · esito " + e.code + " · motivo " + e.motivo);
                if (!e.ok()) done = false;
            } else if (Store.wantWifi(ctx) && s.wifiPort != Store.PORT && !Store.wifiProp(ctx).isEmpty()) {
                // 0.1.3: acceso da noi su un'altra porta (scelta delle versioni prima): si rimette su 5555, solo in P
                Esito e = wifiOn(s, Store.PORT);
                Store.event(ctx, "adb.wifi: porta " + s.wifiPort + " → " + Store.PORT + " (" + why + ") · esito " + e.code + " · motivo " + e.motivo);
                if (!e.ok()) done = false;
            } else if (!Store.wantWifi(ctx) && s.wifiOn && !Store.wifiProp(ctx).isEmpty()) {
                Esito e = wifiOff(s);
                Store.event(ctx, "adb.wifi: rimesso spento (" + why + ", non scelto dall'utente) · esito " + e.code + " · motivo " + e.motivo);
            }
            return done;
        } finally {
            busy = false;
        }
    }

    // ---- utilità -------------------------------------------------------------------------------------------------

    /** Valori di prima della prima accensione (solo se non sono già salvati). */
    private void saveOriginals(Stato s) {
        if (Store.orig(ctx, K_ADB_ENABLED) == null) Store.setOrig(ctx, K_ADB_ENABLED, String.valueOf(Math.max(0, s.adbEnabled)));
        if (Store.orig(ctx, P_USB_CONFIG) == null && !s.usbOn) Store.setOrig(ctx, P_USB_CONFIG, s.usbConfig);
        if (Store.orig(ctx, P_OTG) == null && !"1".equals(s.otg)) Store.setOrig(ctx, P_OTG, s.otg);
        if (Store.orig(ctx, P_ALLGO) == null && !s.usbOn) Store.setOrig(ctx, P_ALLGO, s.allgo);
        if (Store.orig(ctx, P_PERSIST_PORT) == null && !s.wifiOn) Store.setOrig(ctx, P_PERSIST_PORT, s.persistPort);
        if (Store.orig(ctx, P_SVC_PORT) == null && !s.wifiOn) Store.setOrig(ctx, P_SVC_PORT, s.svcPort);
    }

    /** Rilegge lo stato dopo 1,5 s e, se non è ancora come atteso, una seconda volta dopo altri 1,5 s. */
    private Stato waitFor(Boolean usb, int port) {
        Stato s = null;
        for (int i = 0; i < 2; i++) {
            SystemClock.sleep(CHECK_MS);
            s = read();
            boolean good = usb != null ? s.usbOn == usb : port > 0 ? s.adbdRunning && Boolean.TRUE.equals(Prop.listening(port)) : !s.wifiOn;
            if (good) break;
        }
        return s;
    }

    private static void note(StringBuilder sb, String what, String err) {
        if (err == null) return;
        if (sb.length() > 0) sb.append("; ");
        sb.append(what).append(": ").append(err);
    }
}
