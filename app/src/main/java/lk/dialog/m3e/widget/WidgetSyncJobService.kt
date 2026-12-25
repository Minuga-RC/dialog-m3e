package lk.dialog.m3e.widget

import android.app.job.JobParameters
import android.app.job.JobService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import lk.dialog.m3e.tile.DataUsageTileService

/**
 * Ultra-lightweight hourly background sync for placed Dialog M3E widgets and the Quick Settings tile.
 * Only refreshes connections currently displayed on an active widget/tile, skips connections already
 * refreshed within the last 45 minutes, and limits API calls to the minimum required endpoints.
 */
class WidgetSyncJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val targets = WidgetSyncScheduler.collectSyncTargets(applicationContext)
        if (targets.isEmpty()) {
            WidgetSyncScheduler.syncSchedule(applicationContext)
            return false
        }

        runningJob = serviceScope.launch {
            try {
                var anyUpdated = false
                for (target in targets) {
                    val refreshed = WidgetDataHelper.refreshConnectionInBackground(
                        context = applicationContext,
                        connRefOverride = target.connRef,
                        includeOffers = target.includeOffers,
                        includeBill = target.includeBill,
                        includeConnDetails = false,
                        minAgeMs = WidgetSyncScheduler.MIN_FRESHNESS_AGE_MS
                    )
                    if (refreshed) anyUpdated = true
                }
                if (anyUpdated) {
                    DialogWidgetUpdater.updateAll(applicationContext)
                    DataUsageTileService.requestListeningState(applicationContext)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        runningJob?.cancel()
        runningJob = null
        return false
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
