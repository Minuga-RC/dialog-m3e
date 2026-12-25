package lk.dialog.m3e.widget

import android.content.Context

object WidgetPrefs {
    private const val PREFS_NAME = "dialog_m3e_widgets"
    private const val KEY_ACTIVE_CONN = "active_conn_ref"
    private const val KEY_WIDGET_PREFIX = "widget_conn_"
    private const val KEY_QS_TILE_ADDED = "qs_tile_added"
    private const val KEY_QS_TILE_CONN = "qs_tile_conn_ref"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPinnedConnRef(context: Context, appWidgetId: Int): String =
        prefs(context).getString("$KEY_WIDGET_PREFIX$appWidgetId", "") ?: ""

    fun setPinnedConnRef(context: Context, appWidgetId: Int, connRef: String) {
        prefs(context).edit()
            .putString("$KEY_WIDGET_PREFIX$appWidgetId", connRef.trim())
            .apply()
    }

    fun clearWidget(context: Context, appWidgetId: Int) {
        prefs(context).edit()
            .remove("$KEY_WIDGET_PREFIX$appWidgetId")
            .apply()
    }

    fun getActiveConnRef(context: Context): String =
        prefs(context).getString(KEY_ACTIVE_CONN, "") ?: ""

    fun setActiveConnRef(context: Context, connRef: String) {
        prefs(context).edit()
            .putString(KEY_ACTIVE_CONN, connRef.trim())
            .apply()
    }

    fun isQsTileAdded(context: Context): Boolean =
        prefs(context).getBoolean(KEY_QS_TILE_ADDED, false)

    fun setQsTileAdded(context: Context, added: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_QS_TILE_ADDED, added)
            .apply()
    }

    /** Blank means "follow active connection". */
    fun getQsTileConnRef(context: Context): String =
        prefs(context).getString(KEY_QS_TILE_CONN, "") ?: ""

    fun setQsTileConnRef(context: Context, connRef: String) {
        prefs(context).edit()
            .putString(KEY_QS_TILE_CONN, connRef.trim())
            .apply()
    }
}
