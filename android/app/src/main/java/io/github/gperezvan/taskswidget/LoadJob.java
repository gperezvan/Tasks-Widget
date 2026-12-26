package io.github.gperezvan.taskswidget;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/** Loads the numbers in the background and draws the widgets again. */
public final class LoadJob extends JobService {
    static void start(Context context, boolean now) {
        JobScheduler jobs = context.getSystemService(JobScheduler.class);
        JobInfo.Builder job = new JobInfo.Builder(1, new ComponentName(context, LoadJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        if (now && jobs.schedule(job.setExpedited(true).build()) == JobScheduler.RESULT_SUCCESS) return;
        jobs.schedule(job.setExpedited(false).build());
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            Store store = new Store(this);
            try {
                store.load(store.url());
            } catch (Exception e) {
                store.setFailed();
            }
            TasksWidget.drawAll(this, false);
            jobFinished(params, false);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
