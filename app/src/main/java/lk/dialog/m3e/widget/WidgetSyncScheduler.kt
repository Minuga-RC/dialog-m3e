package lk.dialog.m3e.widget

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import lk.dialog.m3e.data.SessionStore

object WidgetSyncScheduler {
    /** Single shared background scope for widget receivers/config instead of allocating per event. */
    val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    const val JOB_ID = 4107
    private const val SYNC_INTERVAL_MS = 60L * 60L * 1000L // 1 hour
    private const val SYNC_FLEX_MS = 15L * 60L * 1000L     // 15-minute Doze-friendly flex window
    const val MIN_FRESHNESS_AGE_MS = 45L * 60L * 1000L     // Skip if refreshed within last 45m

    val ALL_WIDGET_PROVIDERS = listOf(
        DataWidgetProvider::class.java,
        BalanceWidgetProvider::class.java,
        VoiceSmsWidgetProvider::class.java,
        OverviewWidgetProvider::class.java,
        OffersWidgetProvider::class.java
    )

    fun countPlacedWidgets(context: Context): Int {
        val appContext = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appContext)
        return ALL_WIDGET_PROVIDERS.sumOf { cls ->
            runCatching { mgr.getAppWidgetIds(ComponentName(appContext, cls)).size }.getOrDefault(0)
        }
    }

    /**
     * Collects distinct connection refs currently displayed by placed widgets (or active connection
     * if the Quick Settings tile is active), along with flags for whether offers/bills are needed.
     */
    data class SyncTarget(
        val connRef: String,
        val includeOffers: Boolean,
        val includeBill: Boolean
    )

    fun collectSyncTargets(context: Context): List<SyncTarget> {
        val appContext = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appContext)
        val offersByConn = mutableMapOf<String, Boolean>()
        val billByConn = mutableMapOf<String, Boolean>()

        ALL_WIDGET_PROVIDERS.forEach { cls ->
            val ids = runCatching { mgr.getAppWidgetIds(ComponentName(appContext, cls)) }.getOrDefault(IntArray(0))
            val isOffers = cls == OffersWidgetProvider::class.java
            val isBill = cls == BalanceWidgetProvider::class.java || cls == OverviewWidgetProvider::class.java
            ids.forEach { id ->
                val ref = WidgetDataHelper.resolveConnection(appContext, id).first
                if (ref.isNotBlank()) {
                    offersByConn[ref] = (offersByConn[ref] ?: false) || isOffers
                    billByConn[ref] = (billByConn[ref] ?: false) || isBill
                }
            }
        }

        if (WidgetPrefs.isQsTileAdded(appContext)) {
            val qsRef = WidgetDataHelper.resolveQsTileConnection(appContext).first
            if (qsRef.isNotBlank() && !offersByConn.containsKey(qsRef)) {
                offersByConn[qsRef] = false
                billByConn[qsRef] = false
            }
        }

        return offersByConn.keys.map { ref ->
            SyncTarget(
                connRef = ref,
                includeOffers = offersByConn[ref] == true,
                includeBill = billByConn[ref] == true
            )
        }
    }

    /**
     * Ensures the hourly background sync job is scheduled ONLY when signed in and at least one
     * widget or the Quick Settings tile is active; cancels it immediately otherwise so zero
     * background API calls happen when unused.
     */
    fun syncSchedule(context: Context) {
        val appContext = context.applicationContext
        val scheduler = appContext.getSystemService(JobScheduler::class.java) ?: return
        val session = SessionStore(appContext).loadSession()
        val hasSurfaces = countPlacedWidgets(appContext) > 0 || WidgetPrefs.isQsTileAdded(appContext)

        if (!session.isConfigured || !hasSurfaces) {
            scheduler.cancel(JOB_ID)
            return
        }

        // Keep existing schedule intact so we never reset the hourly timer on app launches
        if (scheduler.getPendingJob(JOB_ID) != null) return

        val job = JobInfo.Builder(JOB_ID, ComponentName(appContext, WidgetSyncJobService::class.java))
            .setPeriodic(SYNC_INTERVAL_MS, SYNC_FLEX_MS)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setRequiresBatteryNotLow(true)
            .setPersisted(true)
            .build()

        runCatching { scheduler.schedule(job) }
    }
}
