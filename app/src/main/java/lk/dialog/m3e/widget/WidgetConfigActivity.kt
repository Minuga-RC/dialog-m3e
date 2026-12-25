package lk.dialog.m3e.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import lk.dialog.m3e.data.DialogCache
import lk.dialog.m3e.data.SessionStore
import lk.dialog.m3e.data.formatNumber
import lk.dialog.m3e.ui.theme.DialogM3ETheme
import lk.dialog.m3e.ui.theme.privacyBlur
import lk.dialog.m3e.ui.theme.privacyName
import lk.dialog.m3e.ui.theme.privacyPhone
import lk.dialog.m3e.ui.theme.segmentedCardShape

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setResult(RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val store = SessionStore(this)
        val cache = DialogCache(this)
        val prefs = store.loadPreferences()
        val connections = cache.loadGlobalMeta()?.connections.orEmpty()
        val currentPinned = WidgetPrefs.getPinnedConnRef(this, appWidgetId)

        val providerName = AppWidgetManager.getInstance(this)
            .getAppWidgetInfo(appWidgetId)?.provider?.className
        val widgetTitle = when (providerName) {
            DataWidgetProvider::class.java.name -> "Dialog Data Widget"
            BalanceWidgetProvider::class.java.name -> "Dialog Balance Widget"
            VoiceSmsWidgetProvider::class.java.name -> "Dialog Voice & SMS Widget"
            OverviewWidgetProvider::class.java.name -> "Dialog Overview Widget"
            OffersWidgetProvider::class.java.name -> "Dialog Offers Widget"
            else -> "Dialog Widget"
        }

        setContent {
            DialogM3ETheme(preferences = prefs) {
                var selectedConnRef by remember { mutableStateOf(currentPinned) }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = widgetTitle,
                                    style = MaterialTheme.typography.headlineSmallEmphasized
                                )
                                Text(
                                    text = "Choose which Dialog connection this widget tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalIconButton(onClick = { finish() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "follow_active") {
                                val selected = selectedConnRef.isBlank()
                                val bg = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow
                                val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface

                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = bg,
                                    contentColor = fg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedConnRef = "" }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) fg.copy(alpha = 0.16f)
                                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = if (selected) fg else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Follow Active Account",
                                                style = MaterialTheme.typography.titleMediumEmphasized
                                            )
                                            Text(
                                                text = "Automatically follows your active / primary connection",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = fg.copy(alpha = 0.78f)
                                            )
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Selected")
                                        }
                                    }
                                }
                            }

                            if (connections.isNotEmpty()) {
                                item(key = "pin_header") {
                                    Text(
                                        text = "Or pin to a specific connection",
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                                    )
                                }

                                itemsIndexed(connections, key = { _, c -> c.connRef }) { idx, conn ->
                                    val selected = selectedConnRef == conn.connRef
                                    val isLte = conn.lob.equals("LTE", ignoreCase = true)
                                    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface

                                    Surface(
                                        shape = segmentedCardShape(idx, connections.size),
                                        color = bg,
                                        contentColor = fg,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedConnRef = conn.connRef }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (selected) fg.copy(alpha = 0.16f)
                                                        else MaterialTheme.colorScheme.surfaceContainerHighest
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isLte) Icons.Rounded.Router else Icons.Rounded.SimCard,
                                                    contentDescription = null,
                                                    tint = if (selected) fg else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = privacyName(conn.displayName),
                                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                                    modifier = Modifier.privacyBlur()
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = privacyPhone(formatNumber(conn.connRef)),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = fg.copy(alpha = 0.78f),
                                                        modifier = Modifier.privacyBlur()
                                                    )
                                                    Text(
                                                        text = "· ${conn.lob} ${conn.connType}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = fg.copy(alpha = 0.78f)
                                                    )
                                                }
                                            }
                                            if (selected) {
                                                Icon(Icons.Rounded.Check, contentDescription = "Selected")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Button(
                                onClick = { confirmSelection(selectedConnRef) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Text(
                                    text = "Save Widget",
                                    style = MaterialTheme.typography.titleSmallEmphasized
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun confirmSelection(connRef: String) {
        val appCtx = applicationContext
        WidgetPrefs.setPinnedConnRef(appCtx, appWidgetId, connRef)
        DialogWidgetUpdater.updateSingle(appCtx, appWidgetId)
        WidgetSyncScheduler.syncSchedule(appCtx)

        // If pinned connection isn't cached yet, kick off an immediate minimal background sync
        val resolvedRef = WidgetDataHelper.resolveConnection(appCtx, appWidgetId).first
        if (resolvedRef.isNotBlank() && DialogCache(appCtx).loadDashboard(resolvedRef) == null) {
            WidgetSyncScheduler.bgScope.launch {
                if (WidgetDataHelper.refreshConnectionInBackground(appCtx, resolvedRef)) {
                    DialogWidgetUpdater.updateAll(appCtx)
                }
            }
        }

        val resultIntent = Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }
}
