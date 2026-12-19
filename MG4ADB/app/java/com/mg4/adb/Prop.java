// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.content.Context;
import android.provider.Settings;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Proprietà di sistema e impostazioni che MG4 ADB tocca. Tutto per riflessione (android.os.SystemProperties e
 * android.os.SELinux sono API nascoste, permesse alle app firmate con la chiave di piattaforma).
 * <p>
 * Dallo studio dei firmware (SWI68 R67/R69, SWI69 R45, SWI132 R43, SWI133 R36), tipo SELinux di ogni proprietà e chi
 * la può scrivere quando l'app gira come utente di sistema (dominio system_app):
 * <ul>
 *   <li>sys.usb.config → system_radio_prop: sì;</li>
 *   <li>persist.sys.service.otg_gadget → system_prop: sì (init.mt2712.rc: 1 = porta 112c1000 in "device", 0 = "host");</li>
 *   <li>allgo.usb.interface → usb_ctrl_prop (vendor): sì;</li>
 *   <li>ctl.restart / ctl.start / ctl.stop con valore adbd → si controlla "ctl.adbd" = ctl_default_prop: sì;</li>
 *   <li>service.adb.tcp.port → shell_prop: NO (solo shell e adbd), a meno che SELinux non sia permissivo;</li>
 *   <li>persist.adb.tcp.port → default_prop: sì (adbd la legge se service.adb.tcp.port è vuota).</li>
 * </ul>
 */
final class Prop {
    private Prop() {
    }

    static String get(String key) {
        try {
            Object v = Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, key);
            return v == null ? "" : v.toString();
        } catch (Throwable e) {
            return "";
        }
    }

    /** Scrive una proprietà. null se riuscita, altrimenti il motivo (es. «rifiutata dal sistema»). */
    static String set(String key, String value) {
        try {
            Class.forName("android.os.SystemProperties").getMethod("set", String.class, String.class).invoke(null, key, value);
            return null;
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable c = e.getCause();
            return "rifiutata dal sistema (" + (c == null ? "?" : c.getClass().getSimpleName()) + ")";
        } catch (Throwable e) {
            return "non disponibile (" + e.getClass().getSimpleName() + ")";
        }
    }

    static int globalInt(Context c, String key, int def) {
        try {
            return Settings.Global.getInt(c.getContentResolver(), key, def);
        } catch (Throwable e) {
            return def;
        }
    }

    /** null se riuscita, altrimenti il motivo. */
    static String setGlobalInt(Context c, String key, int v) {
        try {
            return Settings.Global.putInt(c.getContentResolver(), key, v) ? null : "non scritta";
        } catch (Throwable e) {
            return e.getClass().getSimpleName();
        }
    }

    // ---- SELinux: si può scrivere senza provare? -------------------------------------------------------------------

    private static List<String[]> contexts;

    /** SELinux attivo (enforcing). null se non si sa. */
    static Boolean enforcing() {
        try {
            Object v = Class.forName("android.os.SELinux").getMethod("isSELinuxEnforced").invoke(null);
            return v instanceof Boolean ? (Boolean) v : null;
        } catch (Throwable e) {
            return null;
        }
    }

    static String myContext() {
        try {
            Object v = Class.forName("android.os.SELinux").getMethod("getContext").invoke(null);
            return v == null ? "" : v.toString();
        } catch (Throwable e) {
            return "";
        }
    }

    /** Tipo SELinux della proprietà (dai file property_contexts del sistema), "" se non si legge. */
    static synchronized String contextOf(String key) {
        if (contexts == null) {
            contexts = new ArrayList<>();
            for (String f : new String[]{"/system/etc/selinux/plat_property_contexts", "/vendor/etc/selinux/vendor_property_contexts",
                    "/vendor/etc/selinux/nonplat_property_contexts", "/plat_property_contexts", "/property_contexts"}) {
                read(f);
            }
        }
        String best = null, ctx = "";
        for (String[] r : contexts) {
            String pre = r[0];
            boolean exact = pre.endsWith("$");
            if (exact ? key.equals(pre.substring(0, pre.length() - 1)) : ("*".equals(pre) || key.startsWith(pre))) {
                int len = "*".equals(pre) ? 0 : pre.length();
                if (best == null || len > ("*".equals(best) ? 0 : best.length())) {
                    best = pre;
                    ctx = r[1];
                }
            }
        }
        return ctx;
    }

    private static void read(String path) {
        File f = new File(path);
        if (!f.canRead()) return;
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split("\\s+");
                if (p.length >= 2) contexts.add(new String[]{p[0], p[1]});
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Questa app può scrivere la proprietà? true/false dalla politica SELinux (senza scrivere niente), null se non si
     * riesce a saperlo. Per ctl.* si controlla anche il nome legacy ("ctl." + servizio), come fa init su Android 9.
     */
    static Boolean canSet(String key) {
        String tcon = contextOf(key);
        String scon = myContext();
        if (tcon.isEmpty() || scon.isEmpty()) return null;
        try {
            Object v = Class.forName("android.os.SELinux").getMethod("checkSELinuxAccess", String.class, String.class,
                    String.class, String.class).invoke(null, scon, tcon, "property_service", "set");
            if (!(v instanceof Boolean)) return null;
            if (Boolean.FALSE.equals(enforcing())) return true;   // SELinux permissivo: nessun blocco
            return (Boolean) v;
        } catch (Throwable e) {
            return null;
        }
    }

    /** Testo breve per la verifica: "sì (tipo)", "no (tipo)", "non si sa". */
    static String canSetText(String key) {
        Boolean b = canSet(key);
        String t = contextOf(key);
        String tipo = t.isEmpty() ? "" : " (" + shortType(t) + ")";
        return b == null ? "non si sa" + tipo : (b ? "sì" : "no") + tipo;
    }

    private static String shortType(String ctx) {
        String[] p = ctx.split(":");
        return p.length >= 3 ? p[2] : ctx;
    }

    /**
     * adbd ascolta davvero su questa porta TCP? (righe LISTEN di /proc/net/tcp e tcp6). null se non si legge.
     */
    static Boolean listening(int port) {
        if (port <= 0) return false;
        String hex = String.format(Locale.ROOT, "%04X", port);
        boolean read = false;
        for (String f : new String[]{"/proc/net/tcp6", "/proc/net/tcp"}) {
            File file = new File(f);
            if (!file.canRead()) continue;
            try (BufferedReader r = new BufferedReader(new FileReader(file))) {
                read = true;
                String line;
                while ((line = r.readLine()) != null) {
                    String[] p = line.trim().split("\\s+");
                    if (p.length < 4) continue;
                    String local = p[1];
                    int colon = local.lastIndexOf(':');
                    if (colon < 0) continue;
                    if (local.substring(colon + 1).equalsIgnoreCase(hex) && "0A".equals(p[3])) return true;
                }
            } catch (Throwable ignored) {
            }
        }
        return read ? false : null;
    }
}
