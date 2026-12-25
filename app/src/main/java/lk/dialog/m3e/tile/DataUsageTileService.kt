package lk.dialog.m3e.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lk.dialog.m3e.MainActivity
import lk.dialog.m3e.R
import lk.dialog.m3e.widget.DialogWidgetActions
import lk.dialog.m3e.widget.DialogWidgetUpdater
import lk.dialog.m3e.widget.WidgetDataHelper
import lk.dialog.m3e.widget.WidgetPrefs
import lk.dialog.m3e.widget.WidgetSnapshot
import lk.dialog.m3e.widget.WidgetSyncScheduler

/**
 * Android Quick Settings Tile displaying active Dialog data usage at a glance.
 * - Shows cached remaining data immediately on swipe-down (zero API spam).
 * - Silently refreshes in the background only if data is > 45 minutes stale.
 * - Tap refreshes live (with a 15-second cooldown); tapping again while fresh opens Active Data.
 */
class DataUsageTileService : TileService() {

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var refreshJob: Job? = null

    override fun onTileAdded() {
        super.onTileAdded()
        WidgetPrefs.setQsTileAdded(applicationContext, true)
        WidgetSyncScheduler.syncSchedule(applicationContext)
        updateTileFromCache()
    }

    override fun onTileRemoved() {
        super.onTileRemoved()
        WidgetPrefs.setQsTileAdded(applicationContext, false)
        WidgetSyncScheduler.syncSchedule(applicationContext)
    }

    override fun onStartListening() {
        super.onStartListening()
        // If user added tile via system editor or before prefs tracked it, mark active
        if (!WidgetPrefs.isQsTileAdded(applicationContext)) {
            WidgetPrefs.setQsTileAdded(applicationContext, true)
            WidgetSyncScheduler.syncSchedule(applicationContext)
        }
        val (snap, savedAtMs) = WidgetDataHelper.loadQsTileSnapshot(applicationContext)
        applySnapshotToTile(snap, isSyncing = false)

        // Silently refresh if never cached yet or older than 45 minutes
        if (snap.isConfigured && refreshJob?.isActive != true) {
            val ageMs = if (savedAtMs > 0L) System.currentTimeMillis() - savedAtMs else Long.MAX_VALUE
            if (ageMs >= WidgetSyncScheduler.MIN_FRESHNESS_AGE_MS) {
                triggerRefresh(snap, minAgeMs = WidgetSyncScheduler.MIN_FRESHNESS_AGE_MS, showSyncLabel = savedAtMs == 0L)
            }
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        refreshJob?.cancel()
    }

    override fun onDestroy() {
        super.onDestroy()
        tileScope.cancel()
    }

    override fun onClick() {
        super.onClick()
        val (snap, savedAtMs) = WidgetDataHelper.loadQsTileSnapshot(applicationContext)
        if (!snap.isConfigured) {
            openApp(snap.connRef, DialogWidgetActions.LAUNCH_OPEN)
            return
        }

        // If already refreshed within the last 15 seconds, tapping opens the Active Data drawer directly
        val ageMs = System.currentTimeMillis() - savedAtMs
        if (savedAtMs > 0L && ageMs in 0 until TAP_OPEN_WINDOW_MS) {
            openApp(snap.connRef, DialogWidgetActions.LAUNCH_DATA_DRAWER)
            return
        }

        if (refreshJob?.isActive == true) return
        triggerRefresh(snap, minAgeMs = TAP_OPEN_WINDOW_MS, showSyncLabel = true)
    }

    private fun triggerRefresh(snap: WidgetSnapshot, minAgeMs: Long, showSyncLabel: Boolean) {
        if (showSyncLabel) {
            applySnapshotToTile(snap, isSyncing = true)
        }
        refreshJob = tileScope.launch {
            val updated = WidgetDataHelper.refreshConnectionInBackground(
                context = applicationContext,
                connRefOverride = snap.connRef,
                includeOffers = false,
                includeBill = false,
                includeConnDetails = false,
                minAgeMs = minAgeMs
            )
            if (updated) {
                DialogWidgetUpdater.updateAll(applicationContext)
            }
            val (freshSnap, _) = WidgetDataHelper.loadQsTileSnapshot(applicationContext)
            withContext(Dispatchers.Main) {
                applySnapshotToTile(freshSnap, isSyncing = false)
            }
        }
    }

    private fun updateTileFromCache() {
        val (snap, _) = WidgetDataHelper.loadQsTileSnapshot(applicationContext)
        applySnapshotToTile(snap, isSyncing = false)
    }

    private fun applySnapshotToTile(snap: WidgetSnapshot, isSyncing: Boolean) {
        val tile = qsTile ?: return
        tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_data_usage)

        if (!snap.isConfigured) {
            tile.label = getString(R.string.qs_tile_data_label)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "Tap to sign in"
            }
            tile.state = Tile.STATE_INACTIVE
            tile.contentDescription = "Dialog Data, tap to sign in"
            tile.updateTile()
            return
        }

        val hasData = snap.dataHeadline != "0 MB" &&
            snap.dataHeadline != "—" &&
            snap.dataHeadline != "Tap refresh"

        tile.label = if (snap.dataHeadline == "Tap refresh") {
            getString(R.string.qs_tile_data_label)
        } else {
            snap.dataHeadline
        }

        val subText = if (isSyncing) {
            "Refreshing…"
        } else {
            "${snap.displayName} · ${snap.dataSub}"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subText
        }
        tile.state = if (hasData || isSyncing) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.contentDescription = "Dialog Data for ${snap.displayName}: ${snap.dataHeadline}, ${snap.dataSub}"
        tile.updateTile()
    }

    private fun openApp(connRef: String, action: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DialogWidgetActions.EXTRA_CONN_REF, connRef)
            putExtra(DialogWidgetActions.EXTRA_LAUNCH_ACTION, action)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                QS_LAUNCH_REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        private const val TAP_OPEN_WINDOW_MS = 15_000L
        private const val QS_LAUNCH_REQ_CODE = 4208

        fun requestListeningState(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                requestListeningState(
                    appContext,
                    ComponentName(appContext, DataUsageTileService::class.java)
                )
            }
        }
    }
}
