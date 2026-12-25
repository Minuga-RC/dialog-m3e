package lk.dialog.m3e.ui.screens

import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lk.dialog.m3e.BuildConfig
import lk.dialog.m3e.R
import lk.dialog.m3e.data.SessionParser
import lk.dialog.m3e.data.ThemePreference
import lk.dialog.m3e.data.formatNumber
import lk.dialog.m3e.tile.DataUsageTileService
import lk.dialog.m3e.ui.DialogUiState
import lk.dialog.m3e.ui.theme.DialogMotion
import lk.dialog.m3e.ui.theme.ExpressiveButtonGroupRow
import lk.dialog.m3e.ui.theme.privacyBlur
import lk.dialog.m3e.ui.theme.privacyDeviceId
import lk.dialog.m3e.ui.theme.privacyName
import lk.dialog.m3e.ui.theme.privacyPhone
import lk.dialog.m3e.ui.theme.redactPrivacyName
import lk.dialog.m3e.ui.theme.redactPrivacyPhone
import lk.dialog.m3e.ui.theme.rememberDialogHaptics
import lk.dialog.m3e.ui.theme.segmentedCardShape
import lk.dialog.m3e.ui.theme.springPressScale
import lk.dialog.m3e.util.DeviceAuthHelper
import lk.dialog.m3e.widget.BalanceWidgetProvider
import lk.dialog.m3e.widget.DataWidgetProvider
import lk.dialog.m3e.widget.OffersWidgetProvider
import lk.dialog.m3e.widget.OverviewWidgetProvider
import lk.dialog.m3e.widget.VoiceSmsWidgetProvider
import lk.dialog.m3e.widget.WidgetPrefs
import lk.dialog.m3e.widget.WidgetSyncScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class WidgetPinOption(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val providerClass: Class<out AppWidgetProvider>
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ConnectionsAndSettingsScreen(
    state: DialogUiState,
    onSetTheme: (ThemePreference) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetHideAds: (Boolean) -> Unit,
    onSetRequirePaymentAuth: (Boolean) -> Unit,
    onSetBlurPersonalInfo: (Boolean) -> Unit,
    onRefreshCacheSize: () -> Unit,
    onClearCache: () -> Unit,
    onRefreshTokenNow: () -> Unit,
    onEditSession: () -> Unit,
    onSignOut: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberDialogHaptics()
    val scope = rememberCoroutineScope()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LaunchedEffect(Unit) { onRefreshCacheSize() }
    var paymentAuthError by remember { mutableStateOf<String?>(null) }
    var showWidgetPickerSheet by remember { mutableStateOf(false) }
    var showQsConnPickerSheet by remember { mutableStateOf(false) }
    var qsTileConnRef by remember { mutableStateOf(WidgetPrefs.getQsTileConnRef(context)) }
    var shortcutFeedback by remember { mutableStateOf<String?>(null) }
    var sessionExportFeedback by remember { mutableStateOf<String?>(null) }

    val exportSessionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val payload = SessionParser.exportSessionJson(state.session)
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open file for writing")
                }
            }
            result.onSuccess {
                haptics.confirm()
                sessionExportFeedback = "Session exported to JSON. Keep this file private!"
            }.onFailure { err ->
                haptics.reject()
                sessionExportFeedback = "Export failed: ${err.message ?: "unknown error"}"
            }
        }
    }
    val placedWidgetsCount = remember(state.lastUpdatedMs, shortcutFeedback) {
        WidgetSyncScheduler.countPlacedWidgets(context)
    }
    val blurEnabled = state.preferences.blurPersonalInfo
    val qsTileConnLabel = remember(qsTileConnRef, state.connections, state.activeConnection, blurEnabled) {
        if (qsTileConnRef.isBlank()) {
            val activeName = state.activeConnection?.displayName
            if (!activeName.isNullOrBlank()) {
                "Follow active (${redactPrivacyName(activeName, blurEnabled)})"
            } else {
                "Follow active connection"
            }
        } else {
            val match = state.connections.find { it.connRef == qsTileConnRef }
            if (match != null) {
                "${redactPrivacyName(match.displayName, blurEnabled)} (${redactPrivacyPhone(formatNumber(match.connRef), blurEnabled)})"
            } else {
                redactPrivacyPhone(formatNumber(qsTileConnRef), blurEnabled)
            }
        }
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = navBottomPadding + 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            Text("Settings", style = MaterialTheme.typography.headlineLargeEmphasized)
        }

        // 0. Material You Brand Emblem & Unofficial Client Disclaimer
        item(key = "brand_header") {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Material You Themed App Emblem
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                                contentDescription = "Dialog M3E",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(106.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Dialog M3E",
                            style = MaterialTheme.typography.titleLargeEmphasized
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmallEmphasized
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = "Unofficial open-source client — not affiliated with, endorsed by, or connected to Dialog Axiata PLC or MyDialog. Use entirely at your own risk.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Start
                            )
                        }
                    }

                    val pendingUpdate = state.availableUpdate
                    if (pendingUpdate != null) {
                        FilledTonalButton(
                            onClick = {
                                haptics.click()
                                onOpenUpdateDialog()
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Update available: ${pendingUpdate.versionTag}",
                                style = MaterialTheme.typography.labelLargeEmphasized
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                haptics.click()
                                onCheckForUpdates()
                            },
                            enabled = !state.isCheckingUpdate,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.isCheckingUpdate) {
                                LoadingIndicator(modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Checking GitHub Releases…")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Check for Updates")
                            }
                        }
                    }

                    state.updateCheckStatus?.let { statusMsg ->
                        Text(
                            text = statusMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 1. Appearance & Display Card (Material 3 Expressive)
        item(key = "appearance") {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Appearance", style = MaterialTheme.typography.titleMediumEmphasized)
                    }

                    ExpressiveButtonGroupRow(
                        modifier = Modifier.fillMaxWidth(),
                        spacing = ButtonGroupDefaults.ConnectedSpaceBetween
                    ) {
                        val options = listOf(
                            ThemePreference.SYSTEM to "System",
                            ThemePreference.LIGHT to "Light",
                            ThemePreference.DARK to "Dark"
                        )
                        options.forEachIndexed { idx, (pref, label) ->
                            val isSelected = state.preferences.theme == pref
                            val segInteraction = remember { MutableInteractionSource() }
                            val shape = when (idx) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            FilledTonalToggleButton(
                                checked = isSelected,
                                onCheckedChange = {
                                    if (it) {
                                        haptics.tick()
                                        onSetTheme(pref)
                                    }
                                },
                                interactionSource = segInteraction,
                                modifier = Modifier.expressiveGroupItem(
                                    interactionSource = segInteraction,
                                    weight = 1f
                                ),
                                shapes = shape,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(label, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Follow system Material 3 Expressive wallpaper colors",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = state.preferences.useDynamicColor,
                                onCheckedChange = { enabled ->
                                    haptics.toggle(enabled)
                                    onSetDynamicColor(enabled)
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Ads & Highlights", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Hide promotional banner highlights on Home",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = state.preferences.hideAds,
                            onCheckedChange = { hidden ->
                                haptics.toggle(hidden)
                                onSetHideAds(hidden)
                            }
                        )
                    }
                }
            }
        }

        // 1b. Payment Security Card (Biometric / PIN lock for Quick Pay)
        item(key = "security") {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Fingerprint, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Security & Privacy", style = MaterialTheme.typography.titleMediumEmphasized)
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (state.preferences.requirePaymentAuth || state.preferences.blurPersonalInfo) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            val badgeLabel = when {
                                state.preferences.requirePaymentAuth && state.preferences.blurPersonalInfo -> "Locked · Blurred"
                                state.preferences.requirePaymentAuth -> "Protected"
                                state.preferences.blurPersonalInfo -> "Privacy On"
                                else -> "Off"
                            }
                            Text(
                                text = badgeLabel,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = if (state.preferences.requirePaymentAuth || state.preferences.blurPersonalInfo) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Blur Personal Info", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Blur phone numbers, connection nicknames, device IDs, and card digits across screens & widgets",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = state.preferences.blurPersonalInfo,
                            onCheckedChange = { enabled ->
                                haptics.toggle(enabled)
                                onSetBlurPersonalInfo(enabled)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric / PIN for Quick Pay", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Require fingerprint, face, or device PIN before payments (and to change this toggle)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = state.preferences.requirePaymentAuth,
                            onCheckedChange = { targetEnabled ->
                                haptics.click()
                                paymentAuthError = null
                                DeviceAuthHelper.authenticate(
                                    context = context,
                                    title = if (targetEnabled) "Enable payment lock" else "Disable payment lock",
                                    subtitle = if (targetEnabled) {
                                        "Verify your identity to require biometric or PIN before Quick Pay"
                                    } else {
                                        "Verify your identity to turn off Quick Pay protection"
                                    },
                                    onSuccess = {
                                        haptics.confirm()
                                        paymentAuthError = null
                                        onSetRequirePaymentAuth(targetEnabled)
                                    },
                                    onCancel = { /* Keep existing setting unchanged */ },
                                    onError = { err ->
                                        haptics.reject()
                                        paymentAuthError = err
                                    }
                                )
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = !paymentAuthError.isNullOrBlank(),
                        enter = DialogMotion.expressiveExpand(),
                        exit = DialogMotion.expressiveShrink()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = paymentAuthError.orEmpty(),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // 1c. Widgets & Quick Settings Card
        item(key = "widgets_qs") {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Widgets, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Widgets & Quick Settings", style = MaterialTheme.typography.titleMediumEmphasized)
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (placedWidgetsCount > 0) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = if (placedWidgetsCount > 0) "$placedWidgetsCount active · 1h sync" else "1h sync",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = if (placedWidgetsCount > 0) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Pin a live widget to your home screen or add the Data Usage tile to Android Quick Settings. Placed widgets refresh conservatively once per hour.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FilledTonalButton(
                        onClick = {
                            haptics.click()
                            shortcutFeedback = null
                            showWidgetPickerSheet = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add Widget to Home Screen")
                    }

                    FilledTonalButton(
                        onClick = {
                            haptics.click()
                            shortcutFeedback = null
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val sbm = context.getSystemService(StatusBarManager::class.java)
                                if (sbm != null) {
                                    sbm.requestAddTileService(
                                        ComponentName(context, DataUsageTileService::class.java),
                                        context.getString(R.string.qs_tile_data_label),
                                        Icon.createWithResource(context, R.drawable.ic_qs_data_usage),
                                        context.mainExecutor
                                    ) { resultCode ->
                                        shortcutFeedback = when (resultCode) {
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> {
                                                haptics.confirm()
                                                "Dialog Data tile added to Quick Settings!"
                                            }
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                                                "Dialog Data tile is already in Quick Settings."
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED ->
                                                null
                                            else ->
                                                "Swipe down Quick Settings, tap Edit, and drag Dialog Data into your tiles."
                                        }
                                    }
                                } else {
                                    shortcutFeedback = "Swipe down Quick Settings, tap Edit, and add the Dialog Data tile."
                                }
                            } else {
                                shortcutFeedback = "Swipe down Quick Settings, tap Edit, and drag the Dialog Data tile into your panel."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.DataUsage, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add to Quick Settings")
                    }

                    if (state.connections.isNotEmpty()) {
                        val qsConnInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                haptics.click()
                                showQsConnPickerSheet = true
                            },
                            interactionSource = qsConnInteraction,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .springPressScale(qsConnInteraction, pressedScale = 0.97f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Quick Settings Tile Connection",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = qsTileConnLabel,
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        modifier = Modifier.privacyBlur()
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Choose Quick Settings tile connection",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !shortcutFeedback.isNullOrBlank(),
                        enter = DialogMotion.expressiveExpand(),
                        exit = DialogMotion.expressiveShrink()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = shortcutFeedback.orEmpty(),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // 2. Session & JWT Card
        item(key = "session") {
            val meta = state.jwtMeta
            val hasAutoRenew = state.session.hasRefreshCredentials
            val expiryText = meta?.expiresAtEpochSec?.let { exp ->
                val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(exp * 1000L))
                val secsLeft = meta.secondsUntilExpiry ?: 0L
                val daysLeft = secsLeft / 86400L
                when {
                    meta.isExpired -> "Expired ($dateStr)"
                    daysLeft >= 1L -> "Valid until $dateStr (${daysLeft}d left)"
                    else -> "Valid until $dateStr (${(secsLeft / 3600L).coerceAtLeast(1L)}h left)"
                }
            } ?: if (hasAutoRenew) "Refresh Token configured" else "Token configured"

            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Key, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Session Token", style = MaterialTheme.typography.titleMediumEmphasized)
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (hasAutoRenew) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = if (hasAutoRenew) "Auto-Renew" else "Manual JWT",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = if (hasAutoRenew) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (meta?.isExpired == true && !hasAutoRenew) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val onContainer = if (meta?.isExpired == true && !hasAutoRenew) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                            Text(
                                expiryText,
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = onContainer
                            )
                            val primaryAccount = state.connections.find { it.primaryNumber }
                            val primaryLabel = primaryAccount?.let {
                                "${privacyName(it.displayName)} (${privacyPhone(formatNumber(it.connRef))})"
                            } ?: privacyPhone(formatNumber(state.session.conn))
                            Text(
                                "Primary: $primaryLabel" +
                                    if (state.session.deviceId.isNotBlank()) " · Device #${privacyDeviceId(state.session.deviceId)}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = onContainer.copy(alpha = 0.85f),
                                modifier = Modifier.privacyBlur()
                            )
                            Text(
                                text = if (hasAutoRenew) {
                                    val renewedAt = state.session.lastTokenRefreshMs.takeIf { it > 0L }?.let { ms ->
                                        " · Last renewed " + SimpleDateFormat("dd MMM, h:mm a", Locale.US).format(Date(ms))
                                    }.orEmpty()
                                    "Renews automatically on 401 or 48h before expiry$renewedAt"
                                } else {
                                    "Add your Refresh Token in Edit Session to enable automatic JWT renewal"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = onContainer.copy(alpha = 0.78f)
                            )
                        }
                    }
                    state.tokenRefreshStatus?.let { note ->
                        val isErr = note.contains("fail", ignoreCase = true) || note.contains("error", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isErr) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = note,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isErr) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    if (hasAutoRenew) {
                        FilledTonalButton(
                            onClick = onRefreshTokenNow,
                            enabled = !state.isRefreshingToken,
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            if (state.isRefreshingToken) {
                                LoadingIndicator(modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Renewing JWT…")
                            } else {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Refresh Token Now")
                            }
                        }
                    }
                    ExpressiveButtonGroupRow(
                        modifier = Modifier.fillMaxWidth(),
                        spacing = 10.dp
                    ) {
                        val copyInt = remember { MutableInteractionSource() }
                        val exportInt = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = {
                                val payload = SessionParser.exportSessionJson(state.session)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                if (cm != null) {
                                    val clip = ClipData.newPlainText("Dialog M3E Session", payload)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        clip.description.extras = PersistableBundle().apply {
                                            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                                        }
                                    }
                                    cm.setPrimaryClip(clip)
                                    haptics.confirm()
                                    sessionExportFeedback = "Copied sensitive session JSON (compatible with Smart Paste). Keep it private!"
                                } else {
                                    haptics.reject()
                                    sessionExportFeedback = "Clipboard unavailable"
                                }
                            },
                            interactionSource = copyInt,
                            modifier = Modifier.expressiveGroupItem(interactionSource = copyInt, weight = 1f),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Session", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                haptics.click()
                                exportSessionLauncher.launch("dialog-m3e-session.json")
                            },
                            interactionSource = exportInt,
                            modifier = Modifier.expressiveGroupItem(interactionSource = exportInt, weight = 1f),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export File", maxLines = 1)
                        }
                    }

                    AnimatedVisibility(
                        visible = !sessionExportFeedback.isNullOrBlank(),
                        enter = DialogMotion.expressiveExpand(),
                        exit = DialogMotion.expressiveShrink()
                    ) {
                        val isErr = sessionExportFeedback.orEmpty().contains("fail", ignoreCase = true) ||
                            sessionExportFeedback.orEmpty().contains("unavailable", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isErr) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sessionExportFeedback.orEmpty(),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isErr) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    ExpressiveButtonGroupRow(
                        modifier = Modifier.fillMaxWidth(),
                        spacing = 10.dp
                    ) {
                        val editInt = remember { MutableInteractionSource() }
                        val signOutInt = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = {
                                haptics.click()
                                onEditSession()
                            },
                            interactionSource = editInt,
                            modifier = Modifier.expressiveGroupItem(interactionSource = editInt, weight = 1f),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Session", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.click()
                                onSignOut()
                            },
                            interactionSource = signOutInt,
                            modifier = Modifier.expressiveGroupItem(interactionSource = signOutInt, weight = 1f),
                            shape = CircleShape
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. Instant Cache Card
        item(key = "cache") {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Cached, null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Instant Cache", style = MaterialTheme.typography.titleMediumEmphasized)
                            Text(
                                text = "Data & images cached locally (${formatCacheBytes(state.cacheSizeBytes)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onClearCache,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }
        }

        // 4. Native API Latency Monitor
        if (state.metrics.isNotEmpty()) {
            item(key = "metrics") {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Speed, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Recent API Latencies", style = MaterialTheme.typography.titleMediumEmphasized)
                        }
                        state.metrics.take(8).forEach { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = m.endpoint,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (m.success) MaterialTheme.colorScheme.surfaceContainerHighest
                                    else MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = "${m.statusCode} · ${m.durationMs}ms",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWidgetPickerSheet) {
        val sheetState = rememberBottomSheetState(SheetValue.Hidden)
        val widgetOptions = remember {
            listOf(
                WidgetPinOption(
                    title = "Dialog Data",
                    description = "Scrollable active data packs & remaining quota",
                    icon = Icons.Rounded.DataUsage,
                    providerClass = DataWidgetProvider::class.java
                ),
                WidgetPinOption(
                    title = "Dialog Balance",
                    description = "Prepaid balance or postpaid bill with quick Reload",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    providerClass = BalanceWidgetProvider::class.java
                ),
                WidgetPinOption(
                    title = "Dialog Voice & SMS",
                    description = "Active voice minutes and SMS quotas at a glance",
                    icon = Icons.Rounded.Call,
                    providerClass = VoiceSmsWidgetProvider::class.java
                ),
                WidgetPinOption(
                    title = "Dialog Overview",
                    description = "All-in-one 4-tile Bento dashboard",
                    icon = Icons.Rounded.Dashboard,
                    providerClass = OverviewWidgetProvider::class.java
                ),
                WidgetPinOption(
                    title = "Dialog Offers",
                    description = "Scrollable personalized My Offers list",
                    icon = Icons.Rounded.LocalOffer,
                    providerClass = OffersWidgetProvider::class.java
                )
            )
        }
        ModalBottomSheet(
            onDismissRequest = { showWidgetPickerSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Choose a widget to add",
                        style = MaterialTheme.typography.titleLargeEmphasized
                    )
                    Text(
                        text = "Pick a widget to pin directly to your home screen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    widgetOptions.forEachIndexed { idx, opt ->
                        Surface(
                            onClick = {
                                showWidgetPickerSheet = false
                                val mgr = AppWidgetManager.getInstance(context)
                                if (mgr.isRequestPinAppWidgetSupported) {
                                    val ok = mgr.requestPinAppWidget(
                                        ComponentName(context, opt.providerClass),
                                        null,
                                        null
                                    )
                                    if (!ok) {
                                        shortcutFeedback = "Long-press your home screen → Widgets → Dialog M3E to add ${opt.title}."
                                    }
                                } else {
                                    shortcutFeedback = "Your launcher doesn't support direct pinning. Long-press the home screen → Widgets → Dialog M3E."
                                }
                            },
                            shape = segmentedCardShape(idx, widgetOptions.size),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(opt.icon, contentDescription = null, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = opt.title,
                                        style = MaterialTheme.typography.titleSmallEmphasized
                                    )
                                    Text(
                                        text = opt.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQsConnPickerSheet) {
        val qsSheetState = rememberBottomSheetState(SheetValue.Hidden)
        val totalRows = state.connections.size + 1
        ModalBottomSheet(
            onDismissRequest = { showQsConnPickerSheet = false },
            sheetState = qsSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Quick Settings Tile Connection",
                        style = MaterialTheme.typography.titleLargeEmphasized
                    )
                    Text(
                        text = "Choose which connection's data usage appears in Quick Settings",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val isFollowActive = qsTileConnRef.isBlank()
                    Surface(
                        onClick = {
                            qsTileConnRef = ""
                            WidgetPrefs.setQsTileConnRef(context, "")
                            DataUsageTileService.requestListeningState(context)
                            WidgetSyncScheduler.syncSchedule(context)
                            shortcutFeedback = "Quick Settings tile now follows your active connection."
                            showQsConnPickerSheet = false
                        },
                        shape = segmentedCardShape(0, totalRows),
                        color = if (isFollowActive) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isFollowActive) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Follow active connection", style = MaterialTheme.typography.titleSmallEmphasized)
                                Text(
                                    "Automatically matches whichever connection you view in the app",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isFollowActive) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isFollowActive) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    state.connections.forEachIndexed { idx, conn ->
                        val selected = qsTileConnRef == conn.connRef
                        val isLte = conn.lob.equals("LTE", ignoreCase = true)
                        Surface(
                            onClick = {
                                qsTileConnRef = conn.connRef
                                WidgetPrefs.setQsTileConnRef(context, conn.connRef)
                                DataUsageTileService.requestListeningState(context)
                                WidgetSyncScheduler.syncSchedule(context)
                                shortcutFeedback = "Quick Settings tile pinned to ${redactPrivacyName(conn.displayName, blurEnabled)}."
                                showQsConnPickerSheet = false
                            },
                            shape = segmentedCardShape(idx + 1, totalRows),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLte) Icons.Rounded.Router else Icons.Rounded.SimCard,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = privacyName(conn.displayName),
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        modifier = Modifier.privacyBlur()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = privacyPhone(formatNumber(conn.connRef)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.privacyBlur()
                                        )
                                        Text(
                                            text = "· ${conn.lob} ${conn.connType}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatCacheBytes(bytes: Long): String = when {
    bytes <= 0L -> "Empty"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}
