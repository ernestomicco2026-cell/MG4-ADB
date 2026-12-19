// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Schermata di MG4 ADB disegnata a mano su 1920×720 (scalata allo schermo), palette MG4 giorno/notte:
 * una pagina sola (stato USB e Wi-Fi, i due interruttori, indirizzo e porta, avviso) e le impostazioni sul modello del
 * launcher (menu a sinistra con le sezioni e la versione in fondo, voci in riquadri, interruttori a destra).
 * X e ingranaggio secondo la regola comune delle app MG4 (19/12): nella schermata principale TASTO GRANDE (riquadro 72,
 * angoli 22, fondo chip; X grande di MG4 Clima 54×40 e ic_gear del launcher 40×40, colore sub), X a 40 dal bordo alto
 * e destro e ingranaggio a sinistra con 16 di spazio; nelle impostazioni e nelle pagine sopra TASTO PICCOLO (cerchio 64,
 * fondo chip, ic_close del launcher 30, colore text).
 */
final class AdbView extends View {
    static final int W = 1920, H = 720;
    private static final float RL = 505, RR = 1856;
    /** Regola X e ingranaggio: tasto grande e tasto piccolo (misure in px su 1920×720), usate anche da verifica.tasti. */
    static final int BIG = 72, BIG_R = 22, BIG_TOP = 40, X_LEFT = W - 40 - BIG, GEAR_LEFT = X_LEFT - 16 - BIG,
            X_W = 54, X_H = 40, GEAR_ICON = 40, SMALL = 64, SMALL_ICON = 30;

    interface Host {
        void close();

        void usb(boolean on);

        void wifi(boolean on);

        void uninstall();

        /** Testo completo della licenza (schermata scorrevole). */
        void licenceText();
    }

    private static final class Zone {
        final RectF r;
        final Runnable run;

        Zone(float l, float t, float rt, float b, Runnable run) {
            r = new RectF(l, t, rt, b);
            this.run = run;
        }
    }

    private final Context ctx;
    private final Host host;
    private Ui ui;
    private final List<Zone> zones = new ArrayList<>();
    private Zone down;
    private float scale = 1, offX, offY;

    // stato mostrato (lo aggiorna la schermata ogni 2 s e dopo ogni comando)
    Adb.Stato st;
    Marcia.Lettura gear;
    boolean usbAvail = true, wifiAvail = true;
    String usbLast = "", wifiLast = "";
    /** Comando in corso: 1 = USB, 2 = Wi-Fi (l'interruttore mostra il valore chiesto finché non arriva l'esito). */
    int pending;
    boolean pendingOn;

    boolean settings;
    private int sec = 1;
    /** Pagina «Licenza» aperta sopra le impostazioni. */
    boolean licence;
    static final int SEC_LOOK = 0, SEC_SYSTEM = 1;

    // finestra (una alla volta)
    private String dlgTitle, dlgText, dlgNo, dlgYes;
    private boolean dlgDanger;
    private Runnable dlgOk, dlgCancel;
    private Rete.Ask dlgAsk;
    private Chiavi.Richiesta dlgKey;

    private String banner;
    private long bannerUntil;
    String checkText = "", updText;
    Updater.Release updRelease;

    AdbView(Context c, Host h) {
        super(c);
        ctx = c;
        host = h;
        Ui.res = c;
        ui = new Ui(Tema.isDay(c));
    }

    void setDay(boolean day) {
        if (ui.day != day) {
            ui = new Ui(day);
            invalidate();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        scale = Math.min(w / (float) W, h / (float) H);
        offX = (w - W * scale) / 2;
        offY = (h - H * scale) / 2;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        zones.clear();
        canvas.drawColor(ui.bg);
        canvas.save();
        canvas.translate(offX, offY);
        canvas.scale(scale, scale);
        ui.c = canvas;
        if (licence) licencePage();
        else if (settings) settingsPage();
        else mainPage();
        overlays();
        canvas.restore();
    }

    // ---- pagina principale ---------------------------------------------------------------------------------------

    private void mainPage() {
        ui.text(L.s(R.string.app_name), 56, 92, 40, ui.text, Ui.REG);
        String sw = Model.software();
        ui.textFit(Model.label(Model.get(ctx)) + (sw.isEmpty() ? "" : " · " + sw), 56, 130, 22, 1300, ui.sub, Ui.REG);
        bigButton("gear", GEAR_LEFT, () -> {
            settings = true;
            invalidate();
        });
        bigButton("close_big", X_LEFT, host::close);

        if (st == null) {
            ui.textC(L.s(R.string.m_reading), W / 2f, 360, 30, ui.sub, Ui.REG);
            return;
        }
        float top = 160, bottom = 548;
        if (usbAvail && wifiAvail) {
            usbCard(40, top, 950, bottom);
            wifiCard(970, top, 1880, bottom);
        } else if (wifiAvail) {
            wifiCard(40, top, 1880, bottom);
        } else if (usbAvail) {
            usbCard(40, top, 1880, bottom);
        } else {
            ui.panel(40, top, 1880, bottom);
            ui.icon("info", W / 2f, top + 130, 56, ui.sub);
            ui.textC(L.s(R.string.m_none_available), W / 2f, top + 220, 30, ui.text, Ui.REG);
            ui.textC(L.s(R.string.m_none_available_sub), W / 2f, top + 264, 22, ui.sub, Ui.REG);
        }
        // avviso sempre visibile
        ui.panel(40, 568, 1880, 688);
        ui.icon("warn", 104, 628, 44, ui.text);
        ui.wrap(L.s(R.string.m_warning), 150, 618, 25, 1690, 34, ui.text, Ui.REG);
    }

    private void cardHead(float l, float t, float r, String icon, int title, boolean on, boolean shownOn, Runnable toggle) {
        ui.panel(l, t, r, t + 388);
        ui.rect(l + 32, t + 32, l + 104, t + 104, 22, shownOn ? ui.text : ui.chip);
        ui.icon(icon, l + 68, t + 68, 40, shownOn ? ui.panel : ui.text);
        ui.text(L.s(title), l + 128, t + 64, 32, ui.text, Ui.REG);
        String state = L.s(on ? R.string.m_on : R.string.m_off);
        ui.circle(l + 136, t + 92, 8, on ? ui.battery : ui.sub);
        ui.text(state, l + 154, t + 100, 24, on ? ui.battery : ui.sub, Ui.MED);
        boolean busy = pending != 0;
        ui.toggle(r - 32 - 88, t + 44, shownOn, !busy);
        zones.add(new Zone(r - 220, t, r, t + 130, busy ? () -> banner(L.s(R.string.e_busy)) : toggle));
    }

    private void usbCard(float l, float t, float r, float b) {
        boolean on = st.usbOn;
        boolean shown = pending == 1 ? pendingOn : on;
        cardHead(l, t, r, "usb", R.string.m_usb_title, on, shown, () -> host.usb(!shown));
        float y = t + 168;
        y = ui.wrap(L.s(R.string.m_usb_how), l + 40, y, 24, r - l - 80, 34, ui.text, Ui.REG);
        y += 8;
        ui.icon("phone_warn", l + 56, y + 2, 32, ui.sub);
        y = ui.wrap(L.s(R.string.m_usb_carplay), l + 90, y + 10, 22, r - l - 130, 30, ui.sub, Ui.REG);
        lastLine(l, b, r, pending == 1 ? L.s(R.string.m_checking) : usbLast);
    }

    private void wifiCard(float l, float t, float r, float b) {
        boolean on = st.wifiOn;
        boolean shown = pending == 2 ? pendingOn : on;
        cardHead(l, t, r, "wifi", R.string.m_wifi_title, on, shown, () -> host.wifi(!shown));
        int port = on ? st.wifiPort : Store.PORT;   // 0.1.3: porta fissa, solo testo
        String addr = (st.ip == null ? "—" : st.ip) + ":" + port;
        float y = t + 180;
        ui.textFit(addr, l + 40, y, 50, r - l - 80, on ? ui.text : ui.sub, Ui.LIGHT);
        y += 40;
        String cmd = st.ip == null ? L.s(R.string.m_no_ip) : L.f(R.string.m_connect, "adb connect " + st.ip + ":" + port);
        ui.textFit(cmd + (st.ip != null && st.hotspot ? " · " + L.s(R.string.m_hotspot) : ""), l + 40, y, 24, r - l - 80, ui.text, Ui.MED);
        y += 34;
        String g = gear == null ? L.s(R.string.m_gear_reading) : !gear.known ? L.s(R.string.m_gear_unknown)
                : gear.parked ? L.s(R.string.m_gear_p) : L.s(R.string.m_gear_not_p);
        ui.textFit(L.s(R.string.m_wifi_rule) + " · " + g, l + 40, y, 21, r - l - 80, ui.sub, Ui.REG);
        lastLine(l, b, r, pending == 2 ? L.s(R.string.m_checking) : wifiLast);
    }

    private void lastLine(float l, float b, float r, String text) {
        if (text == null || text.isEmpty()) return;
        ui.textFit(text, l + 40, b - 26, 21, r - l - 80, ui.sub, Ui.REG);
    }

    // ---- tasti X e ingranaggio (regola comune delle app MG4) ----------------------------------------------------------

    /** TASTO PICCOLO: cerchio 64, fondo chip, ic_close del launcher 30 colore text (impostazioni, pagine sopra). */
    private void closeButton(float l, float t, Runnable r) {
        ui.circle(l + SMALL / 2f, t + SMALL / 2f, SMALL / 2f, ui.chip);
        ui.icon("close", l + SMALL / 2f, t + SMALL / 2f, SMALL_ICON, ui.text);
        zones.add(new Zone(l - 12, t - 12, l + SMALL + 12, t + SMALL + 12, r));
    }

    /** TASTO GRANDE: riquadro 72, angoli 22, fondo chip; X grande 54×40 o ingranaggio 40×40, colore sub. */
    private void bigButton(String icon, float l, Runnable r) {
        float t = BIG_TOP;
        ui.rect(l, t, l + BIG, t + BIG, BIG_R, ui.chip);
        if ("gear".equals(icon)) ui.icon(icon, l + BIG / 2f, t + BIG / 2f, GEAR_ICON, ui.sub);
        else ui.iconBox(icon, l + (BIG - X_W) / 2f, t + (BIG - X_H) / 2f, X_W, X_H, ui.sub);
        zones.add(new Zone(l - 8, t - 8, l + BIG + 8, t + BIG + 8, r));
    }

    // ---- impostazioni ----------------------------------------------------------------------------------------------

    private static final int[] SEC_NAMES = {R.string.s_sec_look, R.string.s_sec_system};
    private static final int[] SEC_SUBS = {R.string.s_sec_look_sub, R.string.s_sec_system_sub};
    private static final String[] SEC_ICONS = {"palette", "gear"};

    private void settingsPage() {
        ui.panel(20, 20, 1900, 700);
        ui.rect(460, 20, 462, 700, 0, ui.track);
        ui.text(L.s(R.string.s_title), 56, 86, 34, ui.text, Ui.REG);
        for (int i = 0; i < SEC_NAMES.length; i++) {
            float top = 116 + i * 96;
            boolean on = i == sec;
            if (on) {
                ui.rect(44, top, 436, top + 86, 20, ui.chip);
                ui.rect(40, top + 22, 44, top + 64, 2, ui.text);
            }
            ui.rect(64, top + 17, 116, top + 69, 14, on ? ui.text : ui.chip);
            ui.icon(SEC_ICONS[i], 90, top + 43, 30, on ? ui.panel : ui.text);
            ui.textFit(L.s(SEC_NAMES[i]), 134, top + 40, 26, 290, ui.text, Ui.REG);
            ui.textFit(L.s(SEC_SUBS[i]), 134, top + 68, 18, 290, ui.sub, Ui.REG);
            final int s = i;
            zones.add(new Zone(44, top, 436, top + 86, () -> {
                sec = s;
                invalidate();
            }));
        }
        // versione in fondo al menu
        ui.rect(44, 606, 436, 676, 20, ui.chip);
        Updater.Release r = Updater.get(ctx).last();
        boolean newer = r != null && r.newer;
        ui.icon(newer || r == null ? "info" : "check", 74, 641, 28, newer ? ui.text : r != null ? ui.battery : ui.sub);
        ui.textFit(L.f(R.string.s_version, BuildInfo.version(ctx)), 102, 636, 22, 320, ui.text, Ui.REG);
        ui.textFit(updateState(), 102, 662, 18, 320, ui.sub, Ui.REG);
        zones.add(new Zone(44, 606, 436, 676, () -> {
            sec = SEC_SYSTEM;
            invalidate();
        }));

        ui.text(L.s(SEC_NAMES[sec]), RL, 92, 38, ui.text, Ui.REG);
        closeButton(1824 - 32, 86 - 32, () -> {
            settings = false;
            invalidate();
        });
        if (sec == SEC_LOOK) secLook();
        else secSystem();
    }

    private String updateState() {
        Updater u = Updater.get(ctx);
        if (u.busy() && updText != null) return updText;
        Updater.Release r = u.last();
        if (r != null) return r.newer ? L.f(R.string.u_available, r.version) : L.s(R.string.s_up_to_date);
        return updText != null ? updText : L.s(R.string.s_never_checked);
    }

    private float group(float y, int title, int rows, float h) {
        ui.text(L.s(title).toUpperCase(L.locale()), RL, y + 22, 19, ui.sub, Ui.MED);
        float top = y + 36;
        ui.rect(RL, top, RR, top + rows * h, 22, ui.chip);
        for (int i = 1; i < rows; i++) ui.rect(RL + 28, top + i * h - 1, RR - 28, top + i * h + 1, 0, ui.bg);
        return top;
    }

    private void line2(float top, float h, String title, String sub, float maxW) {
        boolean two = sub != null && !sub.isEmpty();
        ui.textFit(title, RL + 28, top + (two ? h / 2 - 4 : h / 2 + 9), 26, maxW, ui.text, Ui.REG);
        if (two) ui.textFit(sub, RL + 28, top + h / 2 + 26, 20, maxW, ui.sub, Ui.REG);
    }

    private void toggleRow(float top, float h, String title, String sub, boolean on, Runnable r) {
        line2(top, h, title, sub, 1050);
        ui.toggle(RR - 28 - 88, top + h / 2 - 24, on, true);
        zones.add(new Zone(RR - 260, top, RR, top + h, r));
    }

    private float rowButton(float top, float h, String label, boolean enabled, boolean danger, Runnable r, float right) {
        float w = Math.max(170, ui.width(label, 24, Ui.REG) + 56), bh = Math.min(60, h - 8);
        ui.choice(label, right - w, top + (h - bh) / 2, w, bh, false, enabled, danger);
        if (enabled) zones.add(new Zone(right - w, top, right, top + h, r));
        return right - w;
    }

    private void secLook() {
        float top = group(112, R.string.g_theme, 1, 96);
        line2(top, 96, L.s(R.string.s_theme), L.s(R.string.s_theme_sub), 700);
        int tm = Store.themeMode(ctx);
        int[] names = {R.string.s_auto, R.string.s_light, R.string.s_dark};
        for (int i = 0; i < 3; i++) {
            float x = RR - 28 - (3 - i) * 182 + 12;
            ui.choice(L.s(names[i]), x, top + 18, 170, 60, tm == i, true, false);
            final int m = i;
            zones.add(new Zone(x, top, x + 170, top + 96, () -> {
                Store.setThemeMode(ctx, m);
                Tema.evaluate(ctx, true);
                setDay(Tema.isDay(ctx));
                invalidate();
            }));
        }
        float t2 = group(top + 96 + 20, R.string.g_lang, 1, 96);
        String lang = Store.language(ctx);
        line2(t2, 96, L.s(R.string.s_lang), L.AUTO.equals(lang) ? L.s(R.string.s_lang_auto) : L.nameOf(lang), 360);
        int n = L.CODES.length + 1;
        float w = 96, gap = 10, x0 = RR - 28 - n * w - (n - 1) * gap;
        for (int i = 0; i < n; i++) {
            String code = i == 0 ? L.AUTO : L.CODES[i - 1];
            String label = i == 0 ? L.s(R.string.s_auto) : code.toUpperCase(Locale.ROOT);
            float x = x0 + i * (w + gap);
            ui.choice(label, x, t2 + 18, w, 60, code.equals(lang), true, false);
            zones.add(new Zone(x, t2, x + w, t2 + 96, () -> {
                Store.setLanguage(ctx, code);
                L.init(ctx, code);
                Store.event(ctx, "lingua: " + code);
                invalidate();
            }));
        }
    }

    private void secSystem() {
        final float h = 62;   // 0.1.3: 62 invece di 72, per far stare la voce Licenza
        Updater u = Updater.get(ctx);
        float top = group(112, R.string.g_upd_log, 3, h);
        line2(top, h, L.f(R.string.s_version, BuildInfo.version(ctx)), updateState(), 980);
        Updater.Release r = u.last();
        boolean newer = r != null && r.newer;
        rowButton(top, h, L.s(newer ? R.string.s_install_btn : R.string.s_check_btn), !u.busy(), false, () -> {
            if (newer) u.install(r);
            else u.check();
        }, RR - 28);
        toggleRow(top + h, h, L.s(R.string.n_setting), L.s(R.string.n_setting_sub), Store.askOnData(ctx), () -> {
            Store.setAskOnData(ctx, !Store.askOnData(ctx));
            invalidate();
        });
        // invio log: interruttore e «Invia ora»
        float t3 = top + 2 * h;
        String ls = LogSend.last.isEmpty() ? L.s(R.string.s_log_sub) : L.f(R.string.s_log_last, LogSend.last);
        line2(t3, h, L.s(R.string.s_log), ls, 760);
        ui.toggle(RR - 28 - 88, t3 + h / 2 - 24, Store.logOn(ctx), true);
        zones.add(new Zone(RR - 150, t3, RR, t3 + h, () -> {
            Store.setLogOn(ctx, !Store.logOn(ctx));
            Store.event(ctx, "invio log: " + (Store.logOn(ctx) ? "acceso" : "spento"));
            invalidate();
        }));
        rowButton(t3, h, L.s(R.string.s_send_now), true, false, () -> {
            banner(L.s(R.string.s_sending));
            LogSend.send(ctx, "a-mano", res -> post(() -> {
                banner("ok".equals(res) ? L.s(R.string.s_sent) : L.f(R.string.s_not_sent, res));
                invalidate();
            }));
        }, RR - 28 - 88 - 24);

        float g2 = group(top + 3 * h + 14, R.string.g_checks, 2, h);
        String last = Store.lastCheck(ctx);
        line2(g2, h, L.s(R.string.s_check), Verifiche.running() ? L.s(R.string.s_check_running)
                : last.isEmpty() ? L.s(R.string.s_check_never) : L.f(R.string.s_check_last, last), 980);
        rowButton(g2, h, L.s(R.string.s_check_btn_run), !Verifiche.running(), false, () -> {
            Verifiche.run(ctx, "a mano", s -> {
                banner(L.f(R.string.s_check_done, s));
                invalidate();
            });
            invalidate();
        }, RR - 28);
        line2(g2 + h, h, L.s(R.string.s_keys), L.s(R.string.s_keys_sub), 980);
        rowButton(g2 + h, h, L.s(R.string.s_keys_btn), true, false, () -> dialog(L.s(R.string.d_keys_title),
                L.s(R.string.d_keys_text), L.s(R.string.d_cancel), L.s(R.string.s_keys_btn), false, () -> {
                    String e = Chiavi.clearAll(ctx);
                    banner(e == null ? L.s(R.string.s_keys_done) : L.f(R.string.s_keys_failed, e));
                }, null), RR - 28);

        float g3 = group(g2 + 2 * h + 14, R.string.g_app, 2, h);
        line2(g3, h, L.s(R.string.s_licence), L.s(R.string.s_licence_sub), 980);
        rowButton(g3, h, L.s(R.string.s_licence_btn), true, false, () -> {
            licence = true;
            invalidate();
        }, RR - 28);
        line2(g3 + h, h, L.s(R.string.s_uninstall), L.s(R.string.s_uninstall_sub), 980);
        rowButton(g3 + h, h, L.s(R.string.s_uninstall_btn), true, true, () -> dialog(L.s(R.string.d_uninstall_title),
                L.s(R.string.d_uninstall_text), L.s(R.string.d_cancel), L.s(R.string.s_uninstall_btn), true, host::uninstall, null), RR - 28);
    }

    // ---- licenza (Impostazioni → Sistema → Licenza) -----------------------------------------------------------------

    static final String SOURCE = "https://github.com/ernestomicco2026-cell/MG4-ADB";

    private void licencePage() {
        ui.panel(20, 20, 1900, 700);
        ui.text(L.s(R.string.l_title), 56, 92, 38, ui.text, Ui.REG);
        closeButton(1824 - 32, 86 - 32, () -> {
            licence = false;
            invalidate();
        });
        float x = 56, w = 1500, y = 160;
        y = ui.wrap(L.f(R.string.l_copyright, L.s(R.string.app_name)), x, y, 28, w, 38, ui.text, Ui.MED) + 8;
        y = ui.wrap(L.s(R.string.l_free), x, y, 24, w, 34, ui.text, Ui.REG);
        y = ui.wrap(L.s(R.string.l_warranty), x, y, 24, w, 34, ui.text, Ui.REG) + 8;
        y = ui.wrap(L.f(R.string.l_source, SOURCE), x, y, 22, w, 32, ui.sub, Ui.REG) + 16;
        String btn = L.s(R.string.l_read);
        float bw = ui.width(btn, 24, Ui.REG) + 64;
        ui.button(btn, x, y, bw, 64, false, true);
        zones.add(new Zone(x, y, x + bw, y + 64, host::licenceText));
        y += 64 + 44;
        ui.text(L.s(R.string.l_third).toUpperCase(L.locale()), x, y, 19, ui.sub, Ui.MED);
        y = ui.wrap(L.s(R.string.l_third_adbutil), x, y + 34, 22, w, 32, ui.text, Ui.REG);
        ui.wrap(L.s(R.string.l_marks), x, y, 22, w, 32, ui.sub, Ui.REG);
    }

    // ---- finestre --------------------------------------------------------------------------------------------------

    void dialog(String title, String text, String no, String yes, boolean danger, Runnable ok, Runnable cancel) {
        dlgTitle = title;
        dlgText = text;
        dlgNo = no;
        dlgYes = yes;
        dlgDanger = danger;
        dlgOk = ok;
        dlgCancel = cancel;
        invalidate();
    }

    private void closeDialog() {
        dlgTitle = null;
        dlgOk = null;
        dlgCancel = null;
        dlgAsk = null;
    }

    /** Tasto indietro: chiude la finestra o le impostazioni. true se ha chiuso qualcosa. */
    boolean back() {
        if (dlgKey != null) return true;   // la richiesta del computer si chiude solo rispondendo
        if (dlgTitle != null) {
            Runnable c = dlgCancel;
            closeDialog();
            if (c != null) c.run();
            invalidate();
            return true;
        }
        if (licence) {
            licence = false;
            invalidate();
            return true;
        }
        if (settings) {
            settings = false;
            invalidate();
            return true;
        }
        return false;
    }

    void banner(String text) {
        banner = text;
        bannerUntil = SystemClock.uptimeMillis() + 3500;
        invalidate();
        postDelayed(this::invalidate, 3600);
    }

    private void overlays() {
        // richiesta di un computer (solo con la leva in P: mai sopra la telecamera)
        Chiavi.Richiesta k = Chiavi.pending();
        if (k != null && dlgKey == null && gear != null && gear.known && gear.parked) dlgKey = k;
        if (dlgKey != null && Chiavi.pending() != dlgKey) dlgKey = null;
        Rete.Ask ask = Rete.pending();
        if (ask != null && dlgTitle == null && dlgKey == null) askData(ask);
        else if (ask == null && dlgAsk != null) closeDialog();
        if (dlgKey != null) {
            keyDialog(dlgKey);
        } else if (dlgTitle != null) {
            dim();
            ui.panel(470, 110, 1450, 620);
            float y = ui.wrap(dlgTitle, 520, 180, 34, 880, 44, ui.text, Ui.MED);
            if (dlgText != null) ui.wrap(dlgText, 520, y + 10, 24, 880, 34, ui.sub, Ui.REG);
            float by = 516;
            ui.button(dlgNo, 560, by, 380, 72, false, true);
            if (dlgDanger) ui.dangerButton(dlgYes, 980, by, 380, 72);
            else ui.button(dlgYes, 980, by, 380, 72, true, true);
            zones.add(new Zone(560, by, 940, by + 72, () -> {
                Runnable c = dlgCancel;
                closeDialog();
                if (c != null) c.run();
                invalidate();
            }));
            zones.add(new Zone(980, by, 1360, by + 72, () -> {
                Runnable o = dlgOk;
                closeDialog();
                if (o != null) o.run();
                invalidate();
            }));
        }
        if (banner != null && SystemClock.uptimeMillis() < bannerUntil) {
            float bw = Math.min(1500, ui.width(banner, 24, Ui.MED) + 64);
            ui.rect((W - bw) / 2, 28, (W + bw) / 2, 84, 28, ui.text);
            ui.textC(ellipsize(banner, 24, 1440), W / 2f, 65, 24, ui.panel, Ui.MED);
        } else {
            banner = null;
        }
    }

    private String ellipsize(String s, float size, float maxW) {
        String out = s;
        while (out.length() > 4 && ui.width(out, size, Ui.MED) > maxW) out = out.substring(0, out.length() - 2) + "…";
        return out;
    }

    private void dim() {
        zones.clear();
        ui.rect(0, 0, W, H, 0, ui.overlay);
        zones.add(new Zone(0, 0, W, H, () -> {
        }));
    }

    private void askData(Rete.Ask a) {
        dialog(L.f(R.string.n_title_app, a.what.replace("app ", "")),
                L.f(R.string.n_text, String.format(L.locale(), "%.1f", Math.max(0.1, a.bytes / 1048576.0))),
                L.s(R.string.n_later), L.s(R.string.n_download), false,
                () -> Rete.answer(ctx, a, true), () -> Rete.answer(ctx, a, false));
        dlgAsk = a;
    }

    /** Richiesta del computer: impronta, «Rifiuta», «Solo questa volta», «Consenti sempre». */
    private void keyDialog(Chiavi.Richiesta q) {
        dim();
        ui.panel(420, 100, 1500, 630);
        ui.icon("key", 490, 170, 48, ui.text);
        float y = ui.wrap(L.s(R.string.k_title), 540, 182, 34, 900, 44, ui.text, Ui.MED);
        y = ui.wrap(L.s(R.string.k_text), 470, y + 16, 24, 980, 34, ui.sub, Ui.REG);
        ui.text(L.s(R.string.k_fingerprint), 470, y + 28, 22, ui.sub, Ui.REG);
        ui.textFit(q.fingerprint, 470, y + 70, 30, 980, ui.text, Ui.MED);
        float by = 528;
        ui.button(L.s(R.string.k_deny), 470, by, 300, 72, false, true);
        ui.button(L.s(R.string.k_once), 790, by, 320, 72, false, true);
        ui.button(L.s(R.string.k_always), 1130, by, 320, 72, true, true);
        zones.add(new Zone(470, by, 770, by + 72, () -> answerKey(q, false, false)));
        zones.add(new Zone(790, by, 1110, by + 72, () -> answerKey(q, true, false)));
        zones.add(new Zone(1130, by, 1450, by + 72, () -> answerKey(q, true, true)));
    }

    private void answerKey(Chiavi.Richiesta q, boolean allow, boolean always) {
        dlgKey = null;
        new Thread(() -> Chiavi.answer(ctx, q, allow, always), "mg4-adb-risposta").start();
        banner(L.s(allow ? R.string.k_allowed : R.string.k_denied));
    }

    // ---- tocchi ----------------------------------------------------------------------------------------------------

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = (e.getX() - offX) / scale, y = (e.getY() - offY) / scale;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                down = find(x, y);
                return true;
            case MotionEvent.ACTION_UP:
                Zone z = find(x, y);
                if (z != null && down != null && z.r.equals(down.r)) z.run.run();
                down = null;
                return true;
            case MotionEvent.ACTION_CANCEL:
                down = null;
                return true;
            default:
                return true;
        }
    }

    private Zone find(float x, float y) {
        for (int i = zones.size() - 1; i >= 0; i--) if (zones.get(i).r.contains(x, y)) return zones.get(i);
        return null;
    }
}
