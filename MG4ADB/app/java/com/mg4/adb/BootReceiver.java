// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.adb;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/**
 * All'accensione e dopo un aggiornamento: rimette lo stato scelto dall'utente (AdbService, azione RIPRISTINA: il Wi-Fi
 * solo con la leva in P) e pianifica il lavoro dei controlli (aggiornamenti ogni 6 ore). Non accende niente che
 * l'utente non abbia scelto; se qualcosa è rimasto acceso per sbaglio (riavvio a metà comando) lo rimette spento.
 */
public final class BootReceiver extends BroadcastReceiver {
    /** Numero alto e insolito (uid di sistema condiviso con altri servizi). */
    static final int JOB_ID = 0x4D474142;

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i == null ? "?" : i.getAction();
        if (Officina.ACTION_SCADENZA.equals(a)) {   // 0.1.4: allarme alla fine dell'officina comune (solo dall'app stessa)
            PendingResult pr = goAsync();
            new Thread(() -> {
                try {
                    Officina.apply(c, "scadenza");
                } finally {
                    pr.finish();
                }
            }, "mg4-adb-officina-fine").start();
            return;
        }
        boolean update = Intent.ACTION_MY_PACKAGE_REPLACED.equals(a);
        Store.event(c, "avvio: " + (update ? "dopo l'aggiornamento alla " + BuildInfo.version(c) : a));
        schedule(c);
        try {
            c.startService(new Intent(c, AdbService.class).setAction(AdbService.ACTION_RIPRISTINA)
                    .putExtra("perche", update ? "aggiornamento" : "accensione"));
        } catch (Throwable e) {
            Store.event(c, "avvio: ripristino non avviato " + e.getClass().getSimpleName());
        }
    }

    /** Lavoro periodico (6 ore, con una rete): controllo degli aggiornamenti e controllo funzioni della versione. */
    static void schedule(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js.getPendingJob(JOB_ID) != null) return;
            js.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(c, Lavoro.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(6 * 3600_000L)
                    .setPersisted(false)
                    .build());
        } catch (Throwable e) {
            Store.event(c, "lavoro: non pianificato " + e.getClass().getSimpleName());
        }
    }
}
