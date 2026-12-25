package lk.dialog.m3e.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import lk.dialog.m3e.R

class DataPacksWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val wideValues = intent.getBooleanExtra(EXTRA_WIDE_VALUES, false)
        return DataPacksRemoteViewsFactory(applicationContext, appWidgetId, wideValues)
    }

    companion object {
        const val EXTRA_WIDE_VALUES = "lk.dialog.m3e.widget.EXTRA_WIDE_VALUES"
    }
}

private class DataPacksRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int,
    private val wideValues: Boolean
) : RemoteViewsService.RemoteViewsFactory {

    private var connRef: String = ""
    private var packs: List<WidgetDataPack> = emptyList()

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        val snap = WidgetDataHelper.loadSnapshot(context, appWidgetId)
        connRef = snap.connRef
        packs = snap.activePacks
    }

    override fun onDestroy() {
        packs = emptyList()
    }

    override fun getCount(): Int = packs.size

    override fun getViewAt(position: Int): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_data_pack_item)
        val pack = packs.getOrNull(position) ?: return rv

        rv.setTextViewText(R.id.tv_pack_name, pack.title)
        if (!pack.validity.isNullOrBlank()) {
            rv.setViewVisibility(R.id.tv_pack_validity, View.VISIBLE)
            rv.setTextViewText(R.id.tv_pack_validity, "${pack.validity} left")
        } else {
            rv.setViewVisibility(R.id.tv_pack_validity, View.GONE)
        }

        val valueText = if (wideValues && !pack.total.isNullOrBlank()) {
            "${pack.balance} / ${pack.total}"
        } else {
            pack.balance
        }
        rv.setTextViewText(R.id.tv_pack_val, valueText)

        if (pack.progressPercent != null) {
            rv.setViewVisibility(R.id.pb_pack, View.VISIBLE)
            rv.setProgressBar(R.id.pb_pack, 100, pack.progressPercent, false)
        } else {
            rv.setViewVisibility(R.id.pb_pack, View.GONE)
        }

        val fillIn = Intent().apply {
            putExtra(DialogWidgetActions.EXTRA_CONN_REF, connRef)
            putExtra(DialogWidgetActions.EXTRA_LAUNCH_ACTION, DialogWidgetActions.LAUNCH_DATA_DRAWER)
        }
        rv.setOnClickFillInIntent(R.id.data_pack_item_root, fillIn)
        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long {
        val p = packs.getOrNull(position) ?: return position.toLong()
        return "${p.title}_${p.balance}_${p.validity}_$position".hashCode().toLong()
    }
    override fun hasStableIds(): Boolean = true
}
