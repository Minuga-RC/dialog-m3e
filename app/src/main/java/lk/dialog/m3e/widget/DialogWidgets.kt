package lk.dialog.m3e.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import lk.dialog.m3e.MainActivity
import lk.dialog.m3e.R
import lk.dialog.m3e.tile.DataUsageTileService

object DialogWidgetActions {
    const val ACTION_REFRESH = "lk.dialog.m3e.widget.ACTION_REFRESH"
    const val EXTRA_WIDGET_ID = "lk.dialog.m3e.widget.EXTRA_WIDGET_ID"
    const val EXTRA_CONN_REF = "lk.dialog.m3e.EXTRA_WIDGET_CONN_REF"
    const val EXTRA_LAUNCH_ACTION = "lk.dialog.m3e.EXTRA_WIDGET_LAUNCH_ACTION"
    const val EXTRA_OFFER_ID = "lk.dialog.m3e.EXTRA_WIDGET_OFFER_ID"
    const val LAUNCH_OPEN = "open"
    const val LAUNCH_DATA = "data"
    const val LAUNCH_DATA_DRAWER = "data_drawer"
    const val LAUNCH_VOICE = "voice"
    const val LAUNCH_SMS = "sms"
    const val LAUNCH_RELOAD = "reload"
    const val LAUNCH_OFFERS = "offers"
}

object DialogWidgetUpdater {
    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appContext)

        val dataIds = updateProvider(appContext, mgr, DataWidgetProvider::class.java) { id, opts ->
            DataWidgetProvider.buildResponsiveViews(appContext, id, opts, isSyncing = false)
        }
        if (dataIds.isNotEmpty()) {
            @Suppress("DEPRECATION")
            mgr.notifyAppWidgetViewDataChanged(dataIds, R.id.lv_data_packs)
        }

        updateProvider(appContext, mgr, BalanceWidgetProvider::class.java) { id, opts ->
            BalanceWidgetProvider.buildResponsiveViews(appContext, id, opts, isSyncing = false)
        }

        updateProvider(appContext, mgr, VoiceSmsWidgetProvider::class.java) { id, opts ->
            VoiceSmsWidgetProvider.buildResponsiveViews(appContext, id, opts, isSyncing = false)
        }

        val overviewIds = updateProvider(appContext, mgr, OverviewWidgetProvider::class.java) { id, opts ->
            OverviewWidgetProvider.buildResponsiveViews(appContext, id, opts, isSyncing = false)
        }
        if (overviewIds.isNotEmpty()) {
            @Suppress("DEPRECATION")
            mgr.notifyAppWidgetViewDataChanged(overviewIds, R.id.lv_data_packs)
        }

        val offerIds = updateProvider(appContext, mgr, OffersWidgetProvider::class.java) { id, opts ->
            OffersWidgetProvider.buildRemoteViews(appContext, id, opts, isSyncing = false)
        }
        if (offerIds.isNotEmpty()) {
            @Suppress("DEPRECATION")
            mgr.notifyAppWidgetViewDataChanged(offerIds, R.id.lv_offers)
        }

        DataUsageTileService.requestListeningState(appContext)
    }

    fun updateSingle(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appContext)
        val info = mgr.getAppWidgetInfo(appWidgetId) ?: return
        val opts = mgr.getAppWidgetOptions(appWidgetId)
        val cls = info.provider.className
        val views = when (cls) {
            DataWidgetProvider::class.java.name ->
                DataWidgetProvider.buildResponsiveViews(appContext, appWidgetId, opts, isSyncing = false)
            BalanceWidgetProvider::class.java.name ->
                BalanceWidgetProvider.buildResponsiveViews(appContext, appWidgetId, opts, isSyncing = false)
            VoiceSmsWidgetProvider::class.java.name ->
                VoiceSmsWidgetProvider.buildResponsiveViews(appContext, appWidgetId, opts, isSyncing = false)
            OverviewWidgetProvider::class.java.name ->
                OverviewWidgetProvider.buildResponsiveViews(appContext, appWidgetId, opts, isSyncing = false)
            OffersWidgetProvider::class.java.name ->
                OffersWidgetProvider.buildRemoteViews(appContext, appWidgetId, opts, isSyncing = false)
            else -> null
        } ?: return
        mgr.updateAppWidget(appWidgetId, views)
        when (cls) {
            DataWidgetProvider::class.java.name,
            OverviewWidgetProvider::class.java.name -> {
                @Suppress("DEPRECATION")
                mgr.notifyAppWidgetViewDataChanged(intArrayOf(appWidgetId), R.id.lv_data_packs)
            }
            OffersWidgetProvider::class.java.name -> {
                @Suppress("DEPRECATION")
                mgr.notifyAppWidgetViewDataChanged(intArrayOf(appWidgetId), R.id.lv_offers)
            }
        }
    }

    private fun updateProvider(
        context: Context,
        mgr: AppWidgetManager,
        providerClass: Class<out AppWidgetProvider>,
        builder: (Int, Bundle) -> RemoteViews
    ): IntArray {
        val ids = mgr.getAppWidgetIds(ComponentName(context, providerClass))
        ids.forEach { id ->
            runCatching {
                val opts = mgr.getAppWidgetOptions(id)
                mgr.updateAppWidget(id, builder(id, opts))
            }
        }
        return ids
    }
}

abstract class BaseDialogWidgetProvider : AppWidgetProvider() {

    protected abstract fun buildViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle,
        isSyncing: Boolean
    ): RemoteViews

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetSyncScheduler.syncSchedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetSyncScheduler.syncSchedule(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WidgetSyncScheduler.syncSchedule(context)
        appWidgetIds.forEach { id ->
            val opts = appWidgetManager.getAppWidgetOptions(id)
            appWidgetManager.updateAppWidget(id, buildViews(context, id, opts, isSyncing = false))
        }

        val appCtx = context.applicationContext
        val includeOffers = this is OffersWidgetProvider
        val includeBill = this is BalanceWidgetProvider || this is OverviewWidgetProvider
        val pending = goAsync()
        WidgetSyncScheduler.bgScope.launch {
            try {
                withTimeoutOrNull(20_000L) {
                    val distinctRefs = appWidgetIds
                        .map { WidgetDataHelper.resolveConnection(appCtx, it).first }
                        .filter(String::isNotBlank)
                        .distinct()
                    var anyUpdated = false
                    for (ref in distinctRefs) {
                        if (
                            WidgetDataHelper.refreshConnectionInBackground(
                                context = appCtx,
                                connRefOverride = ref,
                                includeOffers = includeOffers,
                                includeBill = includeBill,
                                includeConnDetails = false,
                                minAgeMs = 10L * 60L * 1000L
                            )
                        ) {
                            anyUpdated = true
                        }
                    }
                    if (anyUpdated) {
                        DialogWidgetUpdater.updateAll(appCtx)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        appWidgetManager.updateAppWidget(
            appWidgetId,
            buildViews(context, appWidgetId, newOptions, isSyncing = false)
        )
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetPrefs.clearWidget(context, it) }
        WidgetSyncScheduler.syncSchedule(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == DialogWidgetActions.ACTION_REFRESH) {
            val widgetId = intent.getIntExtra(
                DialogWidgetActions.EXTRA_WIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
            val mgr = AppWidgetManager.getInstance(context)
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val opts = mgr.getAppWidgetOptions(widgetId)
                mgr.updateAppWidget(widgetId, buildViews(context, widgetId, opts, isSyncing = true))
            }

            val appCtx = context.applicationContext
            val includeOffers = this is OffersWidgetProvider
            val includeBill = this is BalanceWidgetProvider || this is OverviewWidgetProvider
            val pending = goAsync()
            WidgetSyncScheduler.bgScope.launch {
                try {
                    withTimeoutOrNull(20_000L) {
                        val targetRef = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            WidgetDataHelper.resolveConnection(appCtx, widgetId).first
                        } else null
                        WidgetDataHelper.refreshConnectionInBackground(
                            context = appCtx,
                            connRefOverride = targetRef,
                            includeOffers = includeOffers,
                            includeBill = includeBill,
                            includeConnDetails = false,
                            minAgeMs = 10_000L
                        )
                        DialogWidgetUpdater.updateAll(appCtx)
                    }
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        internal fun createLaunchPendingIntent(
            context: Context,
            appWidgetId: Int,
            connRef: String,
            action: String,
            requestOffset: Int
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(DialogWidgetActions.EXTRA_CONN_REF, connRef)
                putExtra(DialogWidgetActions.EXTRA_LAUNCH_ACTION, action)
            }
            val requestCode = (appWidgetId * 31) + requestOffset
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        internal fun createTemplatePendingIntent(
            context: Context,
            appWidgetId: Int,
            requestOffset: Int = 19
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
            return PendingIntent.getActivity(
                context,
                (appWidgetId * 31) + requestOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
            )
        }

        internal fun createRefreshPendingIntent(
            context: Context,
            providerClass: Class<out AppWidgetProvider>,
            appWidgetId: Int
        ): PendingIntent {
            val intent = Intent(context, providerClass).apply {
                action = DialogWidgetActions.ACTION_REFRESH
                putExtra(DialogWidgetActions.EXTRA_WIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                (appWidgetId * 31) + 7,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        internal fun bindDataPacksList(
            context: Context,
            rv: RemoteViews,
            appWidgetId: Int,
            wideValues: Boolean,
            templateOffset: Int
        ) {
            val serviceIntent = Intent(context, DataPacksWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(DataPacksWidgetService.EXTRA_WIDE_VALUES, wideValues)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            rv.setRemoteAdapter(R.id.lv_data_packs, serviceIntent)
            rv.setEmptyView(R.id.lv_data_packs, R.id.empty_data_packs)
            rv.setPendingIntentTemplate(
                R.id.lv_data_packs,
                createTemplatePendingIntent(context, appWidgetId, templateOffset)
            )
        }
    }
}

class DataWidgetProvider : BaseDialogWidgetProvider() {
    override fun buildViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle,
        isSyncing: Boolean
    ): RemoteViews = buildResponsiveViews(context, appWidgetId, options, isSyncing)

    companion object {
        fun buildResponsiveViews(
            context: Context,
            appWidgetId: Int,
            options: Bundle,
            isSyncing: Boolean
        ): RemoteViews {
            val snap = WidgetDataHelper.loadSnapshot(context, appWidgetId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val map = mapOf(
                    SizeF(110f, 60f) to buildCompact(context, appWidgetId, snap, isSyncing),
                    SizeF(110f, 125f) to buildScrollable(context, appWidgetId, snap, R.layout.widget_data, wideValues = false, isSyncing = isSyncing),
                    SizeF(205f, 125f) to buildScrollable(context, appWidgetId, snap, R.layout.widget_data_wide, wideValues = true, isSyncing = isSyncing)
                )
                return RemoteViews(map)
            }
            val w = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160)
            val h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
            return when {
                h < 105 -> buildCompact(context, appWidgetId, snap, isSyncing)
                w >= 205 -> buildScrollable(context, appWidgetId, snap, R.layout.widget_data_wide, wideValues = true, isSyncing = isSyncing)
                else -> buildScrollable(context, appWidgetId, snap, R.layout.widget_data, wideValues = false, isSyncing = isSyncing)
            }
        }

        private fun buildCompact(
            context: Context,
            appWidgetId: Int,
            snap: WidgetSnapshot,
            isSyncing: Boolean
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_data_compact)
            rv.setTextViewText(R.id.tv_conn_name, snap.displayName)
            rv.setTextViewText(R.id.tv_data_total, snap.dataHeadline)
            rv.setTextViewText(
                R.id.tv_data_sub,
                if (isSyncing) "Syncing…" else "${snap.dataSub} · ${snap.updatedTime}"
            )
            rv.setOnClickPendingIntent(
                R.id.widget_root,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_DATA, 1)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_refresh,
                createRefreshPendingIntent(context, DataWidgetProvider::class.java, appWidgetId)
            )
            return rv
        }

        private fun buildScrollable(
            context: Context,
            appWidgetId: Int,
            snap: WidgetSnapshot,
            layoutRes: Int,
            wideValues: Boolean,
            isSyncing: Boolean
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, layoutRes)
            rv.setTextViewText(R.id.tv_conn_name, snap.displayName)
            rv.setTextViewText(R.id.tv_data_total, snap.dataHeadline)
            rv.setTextViewText(R.id.tv_data_sub, if (isSyncing) "Syncing…" else snap.dataSub)
            rv.setTextViewText(
                R.id.empty_data_packs,
                if (snap.depletedCount > 0) "${snap.depletedCount} pack(s) used up" else "No active data packs"
            )

            bindDataPacksList(
                context = context,
                rv = rv,
                appWidgetId = appWidgetId,
                wideValues = wideValues,
                templateOffset = if (wideValues) 21 else 22
            )

            val footerText = buildString {
                if (isSyncing) {
                    append("Refreshing…")
                } else {
                    append("Updated ${snap.updatedTime}")
                    if (snap.activePacks.size > 1) {
                        append(" · ${snap.activePacks.size} active")
                    } else if (snap.depletedCount > 0) {
                        append(" · ${snap.depletedCount} used")
                    }
                }
            }
            rv.setTextViewText(R.id.tv_footer, footerText)

            rv.setOnClickPendingIntent(
                R.id.widget_root,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_DATA, 1)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_refresh,
                createRefreshPendingIntent(context, DataWidgetProvider::class.java, appWidgetId)
            )
            return rv
        }
    }
}

class BalanceWidgetProvider : BaseDialogWidgetProvider() {
    override fun buildViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle,
        isSyncing: Boolean
    ): RemoteViews = buildResponsiveViews(context, appWidgetId, options, isSyncing)

    companion object {
        fun buildResponsiveViews(
            context: Context,
            appWidgetId: Int,
            options: Bundle,
            isSyncing: Boolean
        ): RemoteViews {
            val snap = WidgetDataHelper.loadSnapshot(context, appWidgetId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val map = mapOf(
                    SizeF(110f, 60f) to buildCompactNarrow(context, appWidgetId, snap, isSyncing),
                    SizeF(215f, 60f) to buildCompactWide(context, appWidgetId, snap, isSyncing),
                    SizeF(110f, 120f) to buildStandard(context, appWidgetId, snap, isSyncing)
                )
                return RemoteViews(map)
            }
            val w = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160)
            val h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 130)
            return when {
                h < 115 && w < 215 -> buildCompactNarrow(context, appWidgetId, snap, isSyncing)
                h < 115 -> buildCompactWide(context, appWidgetId, snap, isSyncing)
                else -> buildStandard(context, appWidgetId, snap, isSyncing)
            }
        }

        private fun buildCompactNarrow(
            context: Context,
            appWidgetId: Int,
            snap: WidgetSnapshot,
            isSyncing: Boolean
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_balance_compact_narrow)
            rv.setTextViewText(R.id.tv_conn_name, if (isSyncing) "Syncing…" else snap.displayName)
            rv.setTextViewText(R.id.tv_balance_value, snap.balanceValue)
            rv.setTextViewText(R.id.tv_balance_sub, snap.balanceSub)
            bindClicks(context, appWidgetId, snap, rv)
            return rv
        }

        private fun buildCompactWide(
            context: Context,
            appWidgetId: Int,
            snap: WidgetSnapshot,
            isSyncing: Boolean
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_balance_compact)
            rv.setTextViewText(
                R.id.tv_conn_name,
                if (isSyncing) "${snap.displayName} · Refreshing…" else "${snap.displayName} · ${snap.balanceLabel}"
            )
            rv.setTextViewText(R.id.tv_balance_value, snap.balanceValue)
            rv.setTextViewText(R.id.tv_balance_sub, snap.balanceSub)
            rv.setTextViewText(R.id.tv_reload_label, snap.ctaLabel)
            bindClicks(context, appWidgetId, snap, rv)
            return rv
        }

        private fun buildStandard(
            context: Context,
            appWidgetId: Int,
            snap: WidgetSnapshot,
            isSyncing: Boolean
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_balance)
            rv.setTextViewText(R.id.tv_conn_name, snap.displayName)
            rv.setTextViewText(R.id.tv_balance_label, if (isSyncing) "Refreshing…" else snap.balanceLabel)
            rv.setTextViewText(R.id.tv_balance_value, snap.balanceValue)
            rv.setTextViewText(R.id.tv_balance_sub, snap.balanceSub)
            rv.setTextViewText(R.id.tv_reload_label, snap.ctaLabel)
            bindClicks(context, appWidgetId, snap, rv)
            return rv
        }

        private fun bindClicks(
            context: Context,
            appWidgetId: Int,
            snap: WidgetSnapshot,
            rv: RemoteViews
        ) {
            rv.setOnClickPendingIntent(
                R.id.widget_root,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_OPEN, 2)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_reload,
                createLaunchPendingIntent(
                    context,
                    appWidgetId,
                    snap.connRef,
                    if (snap.isConfigured) DialogWidgetActions.LAUNCH_RELOAD else DialogWidgetActions.LAUNCH_OPEN,
                    3
                )
            )
            rv.setOnClickPendingIntent(
                R.id.btn_refresh,
                createRefreshPendingIntent(context, BalanceWidgetProvider::class.java, appWidgetId)
            )
        }
    }
}

class VoiceSmsWidgetProvider : BaseDialogWidgetProvider() {
    override fun buildViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle,
        isSyncing: Boolean
    ): RemoteViews = buildResponsiveViews(context, appWidgetId, options, isSyncing)

    companion object {
        fun buildResponsiveViews(
            context: Context,
            appWidgetId: Int,
            options: Bundle,
            isSyncing: Boolean
        ): RemoteViews {
            val snap = WidgetDataHelper.loadSnapshot(context, appWidgetId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val map = mapOf(
                    SizeF(110f, 60f) to buildCompact(context, appWidgetId, snap),
                    SizeF(110f, 120f) to buildStandard(context, appWidgetId, snap, isSyncing)
                )
                return RemoteViews(map)
            }
            val h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 130)
            return if (h < 115) buildCompact(context, appWidgetId, snap)
            else buildStandard(context, appWidgetId, snap, isSyncing)
        }

        private fun buildCompact(
            context: Context,
            appWidgetId: Int,
            snap: WidgetSnapshot
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_voice_sms_compact)
            rv.setTextViewText(R.id.tv_voice_val, snap.voiceSummary)
            rv.setTextViewText(R.id.tv_sms_val, snap.smsSummary)
            rv.setOnClickPendingIntent(
                R.id.widget_root,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_VOICE, 11)
            )
            rv.setOnClickPendingIntent(
                R.id.tile_voice,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_VOICE, 13)
            )
            rv.setOnClickPendingIntent(
                R.id.tile_sms,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_SMS, 14)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_refresh,
                createRefreshPendingIntent(context, VoiceSmsWidgetProvider::class.java, appWidgetId)
            )
            return rv
        }

        private fun buildStandard(
            context: Context,
            appWidgetId: Int,
            snap: WidgetSnapshot,
            isSyncing: Boolean
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_voice_sms)
            rv.setTextViewText(R.id.tv_conn_name, snap.displayName)
            rv.setTextViewText(R.id.tv_voice_val, snap.voiceSummary)
            rv.setTextViewText(R.id.tv_voice_sub, snap.voiceSub)
            rv.setTextViewText(R.id.tv_sms_val, snap.smsSummary)
            rv.setTextViewText(R.id.tv_sms_sub, snap.smsSub)
            rv.setTextViewText(R.id.tv_footer, if (isSyncing) "Refreshing…" else "Updated ${snap.updatedTime}")
            rv.setOnClickPendingIntent(
                R.id.widget_root,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_VOICE, 12)
            )
            rv.setOnClickPendingIntent(
                R.id.tile_voice,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_VOICE, 15)
            )
            rv.setOnClickPendingIntent(
                R.id.tile_sms,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_SMS, 16)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_refresh,
                createRefreshPendingIntent(context, VoiceSmsWidgetProvider::class.java, appWidgetId)
            )
            return rv
        }
    }
}

class OverviewWidgetProvider : BaseDialogWidgetProvider() {
    override fun buildViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle,
        isSyncing: Boolean
    ): RemoteViews = buildResponsiveViews(context, appWidgetId, options, isSyncing)

    companion object {
        fun buildResponsiveViews(
            context: Context,
            appWidgetId: Int,
            options: Bundle,
            isSyncing: Boolean
        ): RemoteViews {
            val snap = WidgetDataHelper.loadSnapshot(context, appWidgetId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val map = mapOf(
                    SizeF(200f, 110f) to buildOverview(context, appWidgetId, snap, R.layout.widget_overview, withPackList = false, isSyncing = isSyncing),
                    SizeF(200f, 240f) to buildOverview(context, appWidgetId, snap, R.layout.widget_overview_tall, withPackList = true, isSyncing = isSyncing)
                )
                return RemoteViews(map)
            }
            val h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
            val tall = h >= 240
            return buildOverview(
                context,
                appWidgetId,
                snap,
                if (tall) R.layout.widget_overview_tall else R.layout.widget_overview,
                withPackList = tall,
                isSyncing = isSyncing
            )
        }

        private fun buildOverview(
            context: Context,
            appWidgetId: Int,
            snap: WidgetSnapshot,
            layoutRes: Int,
            withPackList: Boolean,
            isSyncing: Boolean
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, layoutRes)

            rv.setTextViewText(R.id.tv_conn_name, snap.displayName)
            rv.setTextViewText(
                R.id.tv_conn_sub,
                if (isSyncing) "Syncing…" else "${snap.typeBadge} · ${snap.updatedTime}"
            )
            rv.setTextViewText(R.id.tv_balance_label, if (snap.isPostpaid) "Payable" else "Balance")
            rv.setTextViewText(R.id.tv_balance_value, snap.balanceValue)
            rv.setTextViewText(R.id.tv_balance_sub, snap.balanceSub)
            rv.setTextViewText(R.id.tv_reload_label, snap.ctaLabel)

            rv.setTextViewText(R.id.tv_data_total, snap.dataHeadline)
            rv.setTextViewText(R.id.tv_data_sub, snap.dataSub)

            val topPack = snap.activePacks.firstOrNull()
            if (snap.topProgressPercent != null) {
                rv.setViewVisibility(R.id.pb_data, View.VISIBLE)
                rv.setViewVisibility(R.id.tv_data_pack_note, View.GONE)
                rv.setProgressBar(R.id.pb_data, 100, snap.topProgressPercent, false)
            } else {
                rv.setViewVisibility(R.id.pb_data, View.GONE)
                rv.setViewVisibility(R.id.tv_data_pack_note, View.VISIBLE)
                val note = when {
                    topPack != null && snap.activePacks.size > 1 -> "${topPack.title} +${snap.activePacks.size - 1}"
                    topPack != null -> topPack.title
                    snap.depletedCount > 0 -> "${snap.depletedCount} used up"
                    else -> "No active packs"
                }
                rv.setTextViewText(R.id.tv_data_pack_note, note)
            }

            rv.setTextViewText(R.id.tv_voice_val, snap.voiceSummary)
            rv.setTextViewText(R.id.tv_voice_sub, snap.voiceSub)
            rv.setTextViewText(R.id.tv_sms_val, snap.smsSummary)
            rv.setTextViewText(R.id.tv_sms_sub, snap.smsSub)

            if (withPackList) {
                rv.setTextViewText(
                    R.id.empty_data_packs,
                    if (snap.depletedCount > 0) "${snap.depletedCount} pack(s) used up" else "No active data packs"
                )
                bindDataPacksList(
                    context = context,
                    rv = rv,
                    appWidgetId = appWidgetId,
                    wideValues = true,
                    templateOffset = 23
                )
            }

            rv.setOnClickPendingIntent(
                R.id.widget_root,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_OPEN, 4)
            )
            rv.setOnClickPendingIntent(
                R.id.tile_data,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_DATA, 24)
            )
            rv.setOnClickPendingIntent(
                R.id.tile_voice,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_VOICE, 25)
            )
            rv.setOnClickPendingIntent(
                R.id.tile_sms,
                createLaunchPendingIntent(context, appWidgetId, snap.connRef, DialogWidgetActions.LAUNCH_SMS, 26)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_reload,
                createLaunchPendingIntent(
                    context,
                    appWidgetId,
                    snap.connRef,
                    if (snap.isConfigured) DialogWidgetActions.LAUNCH_RELOAD else DialogWidgetActions.LAUNCH_OPEN,
                    5
                )
            )
            rv.setOnClickPendingIntent(
                R.id.btn_refresh,
                createRefreshPendingIntent(context, OverviewWidgetProvider::class.java, appWidgetId)
            )
            return rv
        }
    }
}

class OffersWidgetProvider : BaseDialogWidgetProvider() {
    override fun buildViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle,
        isSyncing: Boolean
    ): RemoteViews = buildRemoteViews(context, appWidgetId, options, isSyncing)

    companion object {
        fun buildRemoteViews(
            context: Context,
            appWidgetId: Int,
            @Suppress("UNUSED_PARAMETER") options: Bundle,
            isSyncing: Boolean
        ): RemoteViews {
            val snap = WidgetDataHelper.loadSnapshot(context, appWidgetId)
            val rv = RemoteViews(context.packageName, R.layout.widget_offers)

            rv.setTextViewText(R.id.tv_offers_title, "Offers")
            val countLabel = when {
                isSyncing -> "${snap.displayName} · Syncing…"
                !snap.isConfigured -> "Tap to sign in"
                snap.offers.isEmpty() -> snap.displayName
                else -> "${snap.displayName} (${snap.offers.size})"
            }
            rv.setTextViewText(R.id.tv_offers_sub, countLabel)
            rv.setTextViewText(
                R.id.tv_empty_offers,
                if (snap.isConfigured) "No offers available right now" else "Open app to sign in"
            )

            val serviceIntent = Intent(context, OffersWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            rv.setRemoteAdapter(R.id.lv_offers, serviceIntent)
            rv.setEmptyView(R.id.lv_offers, R.id.empty_offers_view)

            rv.setPendingIntentTemplate(
                R.id.lv_offers,
                createTemplatePendingIntent(context, appWidgetId, 19)
            )

            rv.setOnClickPendingIntent(
                R.id.widget_root,
                createLaunchPendingIntent(
                    context,
                    appWidgetId,
                    snap.connRef,
                    if (snap.isConfigured) DialogWidgetActions.LAUNCH_OFFERS else DialogWidgetActions.LAUNCH_OPEN,
                    8
                )
            )
            rv.setOnClickPendingIntent(
                R.id.btn_refresh,
                createRefreshPendingIntent(context, OffersWidgetProvider::class.java, appWidgetId)
            )
            return rv
        }
    }
}
