package com.personal.paylog.alerts

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.personal.paylog.PaylogApp
import java.time.ZonedDateTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val RECURRING_JOB_ID = 1001
private const val SIX_HOURS_MILLIS = 6 * 60 * 60 * 1000L

class RecurringChargesJob : JobService() {
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as PaylogApp
        work = app.applicationScope.launch {
            try {
                app.recurringCharges.registerDue(ZonedDateTime.now())
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return true
    }
}

fun scheduleRecurringCharges(context: Context) {
    val scheduler = checkNotNull(context.getSystemService(JobScheduler::class.java))
    if (scheduler.getPendingJob(RECURRING_JOB_ID) != null) return
    val job = JobInfo.Builder(RECURRING_JOB_ID, ComponentName(context, RecurringChargesJob::class.java))
        .setPeriodic(SIX_HOURS_MILLIS)
        .setPersisted(true)
        .build()
    scheduler.schedule(job)
}
