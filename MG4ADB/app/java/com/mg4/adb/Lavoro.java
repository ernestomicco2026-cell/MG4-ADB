package com.mg4.adb;

import android.app.job.JobParameters;
import android.app.job.JobService;

/** Ogni 6 ore (con una rete): controllo degli aggiornamenti; controllo funzioni se questa versione non l'ha ancora fatto. */
public final class Lavoro extends JobService {
    @Override
    public boolean onStartJob(JobParameters params) {
        L.init(this, Store.language(this));
        Updater.get(this).checkNow();
        if (!BuildInfo.version(this).equals(Store.checkedVersion(this))) Verifiche.run(this, "nuova versione", null);
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
