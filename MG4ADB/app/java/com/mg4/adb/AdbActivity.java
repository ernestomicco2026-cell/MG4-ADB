// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/**
 * Schermata di MG4 ADB. Si apre dall'elenco app (o dalla richiesta di un computer, solo con la leva in P). Non accende
 * niente da sola: ogni accensione parte da un tocco dell'utente, dopo l'avviso con «Accendi». Gli extra dell'intent non
 * comandano niente (EXTRA_KEY dice solo di mostrare la richiesta del computer già ricevuta dall'app stessa).
 */
public final class AdbActivity extends Activity implements AdbView.Host {
    static final String EXTRA_KEY = "chiave";
    private static final long REFRESH_MS = 2000;
    private static final int IMMERSIVE = View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;

    private AdbView view;
    private android.widget.FrameLayout root;
    /** Testo completo della licenza (sopra la schermata), null se chiuso. */
    private View licView;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Handler bg;
    private boolean resumed;

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            if (!resumed) return;
            bg.post(() -> {
                Adb a = Adb.get(AdbActivity.this);
                Adb.Stato s = a.read();
                Marcia.Lettura g = Marcia.get(AdbActivity.this).read(1500);
                boolean ua = a.usbAvailable(), wa = a.wifiAvailable();
                main.post(() -> {
                    view.st = s;
                    view.gear = g;
                    view.usbAvail = ua;
                    view.wifiAvail = wa;
                    view.invalidate();
                });
            });
            main.postDelayed(this, REFRESH_MS);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        L.init(this, Store.language(this));
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(IMMERSIVE);
        HandlerThread t = new HandlerThread("mg4-adb-schermata");
        t.start();
        bg = new Handler(t.getLooper());
        view = new AdbView(this, this);
        root = new android.widget.FrameLayout(this);
        root.addView(view);
        setContentView(root);
        Tema.start(this);
        Officina.start(this);
        Tema.listener = () -> {
            if (view != null) view.setDay(Tema.isDay(this));
            if (licView != null) {   // 0.1.4: anche il testo della licenza segue il tema, senza chiudersi
                root.removeView(licView);
                licView = LicenzaTesto.create(this, Tema.isDay(this), this::closeLicenceText);
                root.addView(licView);
            }
        };
        Marcia.get(this).start();
        BootReceiver.schedule(this);
        Store.event(this, "schermata aperta · " + Model.get(this) + (Model.software().isEmpty() ? "" : " · " + Model.software()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (L.init(this, Store.language(this))) view.invalidate();
        getWindow().getDecorView().setSystemUiVisibility(IMMERSIVE);
        view.setDay(Tema.isDay(this));
        Updater u = Updater.get(this);
        Updater.screenOpen = true;
        u.setListener((text, r, busy) -> {
            view.updText = text;
            view.invalidate();
        });
        u.checkIfOld();
        Rete.onAsk = view::invalidate;
        Chiavi.onRequest = view::invalidate;
        bg.post(() -> Chiavi.sync(this));
        main.removeCallbacks(refresh);
        main.post(refresh);
        // controllo funzioni: una volta per versione, da solo (solo letture)
        if (!BuildInfo.version(this).equals(Store.checkedVersion(this)) && !Verifiche.running())
            Verifiche.run(this, "prima apertura della versione", s -> view.invalidate());
    }

    @Override
    protected void onPause() {
        resumed = false;
        main.removeCallbacks(refresh);
        Updater.screenOpen = false;
        Updater.get(this).setListener(null);
        Rete.onAsk = null;
        Chiavi.onRequest = null;
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) getWindow().getDecorView().setSystemUiVisibility(IMMERSIVE);
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        Tema.onConfigurationChanged(this);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        view.invalidate();   // la richiesta del computer la legge la vista da Chiavi.pending()
    }

    @Override
    public void onBackPressed() {
        if (licView != null) {
            closeLicenceText();
            return;
        }
        if (view.back()) return;
        close();
    }

    @Override
    public void close() {
        finish();
    }

    // ---- licenza: testo completo (LICENSE e licenses/ copiati nell'APK da build.sh), scorrevole, X piccola ----------

    @Override
    public void licenceText() {
        if (licView != null) return;
        licView = LicenzaTesto.create(this, Tema.isDay(this), this::closeLicenceText);
        root.addView(licView);
        Store.event(this, "licenza: testo completo aperto");
    }

    private void closeLicenceText() {
        if (licView == null) return;
        root.removeView(licView);
        licView = null;
    }

    // ---- comandi (sempre da un tocco dell'utente) ---------------------------------------------------------------

    @Override
    public void usb(boolean on) {
        if (!on) {
            send(1, false);
            return;
        }
        view.dialog(L.s(R.string.d_usb_title), L.s(R.string.d_usb_text), L.s(R.string.d_cancel), L.s(R.string.d_turn_on), false,
                () -> send(1, true), () -> Store.event(this, "adb.usb: avviso annullato dall'utente"));
    }

    @Override
    public void wifi(boolean on) {
        if (!on) {
            send(2, false);
            return;
        }
        Marcia.Lettura g = view.gear;
        if (g != null && (!g.known || !g.parked)) {   // messaggio subito; il controllo vero lo rifà Adb
            view.banner(L.s(!g.known ? R.string.e_gear_unknown : R.string.e_not_park));
            Store.event(this, "adb.wifi: acceso · esito rifiutato · motivo leva " + g.text() + " · chi schermata");
            return;
        }
        view.dialog(L.s(R.string.d_wifi_title), L.s(R.string.d_wifi_text), L.s(R.string.d_cancel), L.s(R.string.d_turn_on), false,
                () -> send(2, true), () -> Store.event(this, "adb.wifi: avviso annullato dall'utente"));
    }

    private void send(int what, boolean on) {
        Adb a = Adb.get(this);
        if (a.busy()) {
            view.banner(L.s(R.string.e_busy));
            return;
        }
        view.pending = what;
        view.pendingOn = on;
        view.invalidate();
        Adb.Done done = e -> {
            view.pending = 0;
            String msg = e.screen();
            if (what == 1) view.usbLast = msg;
            else view.wifiLast = msg;
            view.banner(msg);
            main.post(refresh);
            bg.post(() -> Chiavi.sync(this));
        };
        if (what == 1) a.usbAsync(on, "schermata", done);
        else a.wifiAsync(on, Store.PORT, "schermata", done);
    }

    /** Disinstalla: prima tutto spento come in origine, poi la disinstallazione (solo se lo spegnimento è confermato). */
    @Override
    public void uninstall() {
        view.banner(L.s(R.string.u_turning_off));
        Store.event(this, "disinstalla: chiesta dall'utente, spengo tutto");
        Adb.get(this).allOffAsync("disinstalla", e -> {
            if (!e.ok()) {
                view.banner(L.f(R.string.u_not_uninstalled, e.screen()));
                Store.event(this, "disinstalla: annullata, spegnimento non confermato (" + e.motivo + ")");
                return;
            }
            bg.post(() -> {
                Chiavi.sync(this);
                String k = Chiavi.clearAll(this);   // anche i computer autorizzati da MG4 ADB: come in origine
                Store.event(this, "disinstalla: tutto spento" + (k == null ? ", computer dimenticati" : ", computer non dimenticati (" + k + ")"));
                LogSend.send(this, "disinstalla", r -> main.post(this::removeSelf));
            });
        });
    }

    private void removeSelf() {
        try {
            PackageInstaller pi = getPackageManager().getPackageInstaller();
            android.app.PendingIntent cb = android.app.PendingIntent.getBroadcast(this, 0,
                    new Intent("com.mg4.adb.DISINSTALLATA").setPackage(getPackageName()), 0);
            pi.uninstall(getPackageName(), cb.getIntentSender());
        } catch (Throwable t) {
            view.banner(L.f(R.string.u_not_uninstalled, t.getClass().getSimpleName()));
        }
    }
}
