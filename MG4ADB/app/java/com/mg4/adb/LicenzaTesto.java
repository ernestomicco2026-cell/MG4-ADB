// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Testo completo della licenza (Impostazioni → Sistema → Licenza → «Leggi la licenza completa»): il file LICENSE e i
 * file di licenses/, copiati nell'APK da build.sh (assets), in inglese come l'originale. Schermata scorrevole con la
 * X piccola della regola comune (cerchio 64, fondo chip, ic_close 30, colore text). Funziona senza internet.
 */
final class LicenzaTesto {
    static final String LICENSE = "LICENSE", THIRD = "licenses/ADBUtil-MIT.txt";

    private LicenzaTesto() {
    }

    static View create(Activity a, boolean day, Runnable close) {
        Ui ui = new Ui(day);
        FrameLayout box = new FrameLayout(a);
        box.setBackgroundColor(ui.bg);
        box.setClickable(true);   // i tocchi non passano alla schermata sotto

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(56, 30, 56, 20);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(a);
        title.setText(L.s(R.string.l_full_title));
        title.setTextColor(ui.text);
        title.setTypeface(Ui.REG);
        title.setTextSize(TypedValue.COMPLEX_UNIT_PX, 34);
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        View x = new SmallX(a, ui);
        x.setContentDescription(L.s(R.string.d_close));
        x.setOnClickListener(v -> close.run());
        head.addView(x, new LinearLayout.LayoutParams(AdbView.SMALL, AdbView.SMALL));
        col.addView(head, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 84));

        ScrollView sv = new ScrollView(a);
        TextView body = new TextView(a);
        String t = text(a);
        body.setText(t != null ? t : L.s(R.string.l_missing));
        body.setTextColor(ui.text);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextSize(TypedValue.COMPLEX_UNIT_PX, 20);
        body.setLineSpacing(4, 1);
        body.setPadding(0, 12, 0, 24);
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        box.addView(col);
        return box;
    }

    /** LICENSE e licenze di terzi dall'APK; null se il file LICENSE non c'è. */
    static String text(Context c) {
        String main = asset(c, LICENSE);
        if (main == null) return null;
        String third = asset(c, THIRD);
        return main + (third == null ? "" : "\n\n------------------------------------------------------------\nADBUtil (lkernan) · MIT\n\n" + third);
    }

    static String asset(Context c, String name) {
        try (InputStream in = c.getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable e) {
            return null;
        }
    }

    /** TASTO PICCOLO della regola comune, come vista Android. */
    private static final class SmallX extends View {
        private final Ui ui;

        SmallX(Context c, Ui ui) {
            super(c);
            this.ui = ui;
            setClickable(true);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            ui.c = canvas;
            float r = AdbView.SMALL / 2f;
            ui.circle(r, r, r, ui.chip);
            ui.icon("close", r, r, AdbView.SMALL_ICON, ui.text);
        }
    }
}
