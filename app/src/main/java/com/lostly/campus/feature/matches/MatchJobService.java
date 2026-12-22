package com.lostly.campus.feature.matches;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import androidx.annotation.NonNull;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Looks for new possible matches while the app is closed: about every 15 minutes (the shortest period Android
 * allows), only with a connection, and again after a restart of the phone. Android may delay it to save battery.
 */
public class MatchJobService extends JobService {
    private static final int JOB_ID = 1;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    /** Call when someone signs in. Does nothing when already scheduled, because scheduling again restarts the wait. */
    public static void schedule(@NonNull Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler.getPendingJob(JOB_ID) != null) return;
        scheduler.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(context, MatchJobService.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(TimeUnit.MINUTES.toMillis(15))
                .setPersisted(true)
                .build());
    }

    public static void cancel(@NonNull Context context) {
        context.getSystemService(JobScheduler.class).cancel(JOB_ID);
    }

    @Override
    public boolean onStartJob(JobParameters parameters) {
        EXECUTOR.execute(() -> {
            try {
                MatchAlerts.checkServer(getApplicationContext());
            } catch (Exception offlineOrRefused) {
                // The next run, in about 15 minutes, tries again.
            } finally {
                jobFinished(parameters, false);
            }
        });
        return true; // still working, on another thread
    }

    @Override
    public boolean onStopJob(JobParameters parameters) {
        return false; // it is periodic, so it runs again anyway
    }
}
