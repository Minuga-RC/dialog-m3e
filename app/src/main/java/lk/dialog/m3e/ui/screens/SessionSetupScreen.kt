package lk.dialog.m3e.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lk.dialog.m3e.data.DialogSession
import lk.dialog.m3e.data.DidLoginConfig
import lk.dialog.m3e.data.SessionParser
import lk.dialog.m3e.data.formatNumber
import lk.dialog.m3e.ui.theme.ExpressiveButtonGroupRow
import lk.dialog.m3e.ui.theme.rememberDialogHaptics
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SetupAuthMode { REFRESH_TOKEN, MANUAL_JWT }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SessionSetupScreen(
    initialSession: DialogSession,
    canCancel: Boolean,
    onCancel: () -> Unit,
    onPrepareDidLogin: suspend () -> Result<DidLoginConfig>,
    onCompleteDidLogin: suspend (authCode: String, nonce: String) -> Result<DialogSession>,
    onExchangeRefreshToken: suspend (DialogSession) -> Result<DialogSession>,
    onSave: (DialogSession) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val haptics = rememberDialogHaptics()

    var activeDidLogin by remember { mutableStateOf<DidLoginConfig?>(null) }
    var isPreparingDid by remember { mutableStateOf(false) }
    var isCompletingDid by remember { mutableStateOf(false) }
    var didError by remember { mutableStateOf<String?>(null) }

    var showAdvancedManual by remember { mutableStateOf(false) }
    var authMode by remember(initialSession) {
        mutableStateOf(
            if (initialSession.jwt.isNotBlank() && initialSession.refreshToken.isBlank()) {
                SetupAuthMode.MANUAL_JWT
            } else {
                SetupAuthMode.REFRESH_TOKEN
            }
        )
    }

    var jwt by remember(initialSession) { mutableStateOf(initialSession.jwt) }
    var refreshToken by remember(initialSession) { mutableStateOf(initialSession.refreshToken) }
    var conn by remember(initialSession) { mutableStateOf(initialSession.conn) }
    var appId by remember(initialSession) { mutableStateOf(initialSession.effectiveAppId) }
    var nic by remember(initialSession) { mutableStateOf(initialSession.nic) }
    var imsi by remember(initialSession) { mutableStateOf(initialSession.imsi) }
    var walletId by remember(initialSession) { mutableStateOf(initialSession.walletId) }
    var deviceId by remember(initialSession) { mutableStateOf(initialSession.deviceId) }
    var lob by remember(initialSession) { mutableStateOf(initialSession.lob.ifBlank { "MOBILE" }) }
    var connType by remember(initialSession) { mutableStateOf(initialSession.connType.ifBlank { "PREPAID" }) }
    var isHybrid by remember(initialSession) { mutableStateOf(initialSession.isHybrid) }

    var showOptionalFields by remember { mutableStateOf(false) }
    var isExchanging by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf<String?>(null) }

    val activeLoginConfig = activeDidLogin
    if (activeLoginConfig != null) {
        DialogIdWebViewLogin(
            config = activeLoginConfig,
            isCompleting = isCompletingDid,
            onClose = {
                if (!isCompletingDid) {
                    activeDidLogin = null
                }
            },
            onAuthCodeReceived = { code ->
                if (isCompletingDid) return@DialogIdWebViewLogin
                isCompletingDid = true
                didError = null
                scope.launch {
                    val res = onCompleteDidLogin(code, activeLoginConfig.nonce)
                    isCompletingDid = false
                    res.onSuccess { session ->
                        activeDidLogin = null
                        onSave(session)
                    }.onFailure { err ->
                        activeDidLogin = null
                        didError = err.message ?: "Could not complete Dialog ID sign-in."
                    }
                }
            },
            onAuthError = { msg ->
                activeDidLogin = null
                didError = msg
            }
        )
        return
    }

    fun buildDraft() = currentDraft(
        jwt = jwt,
        refreshToken = refreshToken,
        lastTokenRefreshMs = initialSession.lastTokenRefreshMs,
        conn = conn,
        appId = appId,
        nic = nic,
        imsi = imsi,
        walletId = walletId,
        deviceId = deviceId,
        lob = lob,
        connType = connType,
        isHybrid = isHybrid
    )

    fun applyParsed(parsed: DialogSession, sourceLabel: String) {
        if (parsed.jwt.isNotBlank()) jwt = parsed.jwt
        if (parsed.refreshToken.isNotBlank()) refreshToken = parsed.refreshToken
        if (parsed.conn.isNotBlank()) conn = parsed.conn
        if (parsed.effectiveAppId.isNotBlank()) appId = parsed.effectiveAppId
        if (parsed.nic.isNotBlank()) nic = parsed.nic
        if (parsed.imsi.isNotBlank()) imsi = parsed.imsi
        if (parsed.walletId.isNotBlank()) walletId = parsed.walletId
        if (parsed.deviceId.isNotBlank()) deviceId = parsed.deviceId
        if (parsed.lob.isNotBlank()) lob = parsed.lob
        if (parsed.connType.isNotBlank()) connType = parsed.connType
        isHybrid = parsed.isHybrid
        if (parsed.refreshToken.isNotBlank()) {
            authMode = SetupAuthMode.REFRESH_TOKEN
        }
        statusError = null
        statusNote = when {
            parsed.refreshToken.isNotBlank() && parsed.jwt.isNotBlank() ->
                "Extracted JWT + Refresh Token (auto-renewal ready) from $sourceLabel"
            parsed.refreshToken.isNotBlank() ->
                "Extracted Refresh Token from $sourceLabel"
            else ->
                "Extracted JWT session from $sourceLabel"
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BufferedReader(InputStreamReader(stream)).readText()
                    } ?: error("Empty file")
                }
            }
            res.onSuccess { content ->
                val parsed = SessionParser.parseSmartInput(content, buildDraft())
                if (parsed.jwt.isNotBlank() || parsed.refreshToken.isNotBlank()) {
                    applyParsed(parsed, "JSONL file")
                } else {
                    statusError = "Couldn't find a JWT or Refresh Token in that file."
                }
            }.onFailure {
                statusError = it.message ?: "Failed to read file"
            }
        }
    }

    val jwtMeta = remember(jwt) { SessionParser.decodeJwt(jwt) }
    val effectiveAppId = appId.trim().ifBlank { jwtMeta?.subject.orEmpty() }
    val hasRefreshPair = refreshToken.trim().isNotBlank() && effectiveAppId.isNotBlank()
    val hasManualPair = jwt.trim().isNotBlank() && conn.filter(Char::isDigit).length >= 9
    val needsLiveExchange = authMode == SetupAuthMode.REFRESH_TOKEN && hasRefreshPair &&
        (jwt.isBlank() || conn.filter(Char::isDigit).length < 9 || jwtMeta?.isExpired == true)
    val canConnect = !isExchanging && when (authMode) {
        SetupAuthMode.REFRESH_TOKEN -> hasRefreshPair || hasManualPair
        SetupAuthMode.MANUAL_JWT -> hasManualPair || hasRefreshPair
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (canCancel) "Account & Session" else "Welcome to Dialog",
                        style = MaterialTheme.typography.headlineLargeEmphasized
                    )
                    Text(
                        text = if (canCancel) {
                            "Sign in with Dialog ID or manage your session credentials."
                        } else {
                            "Sign in directly with your Dialog number and SMS OTP."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canCancel) {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }

            // Primary Standalone Dialog ID Sign-In Hero Card
            Card(
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Security,
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sign in with Dialog ID",
                                style = MaterialTheme.typography.titleLargeEmphasized,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "No official MyDialog app required",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Verifies directly through Dialog Mobile Connect (SMS OTP), automatically fetches your connections, wallet & notifications ID, and keeps your session renewed in the background.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (canCancel && initialSession.isConfigured) {
                        val currentMeta = SessionParser.decodeJwt(initialSession.jwt)
                        val expLabel = currentMeta?.expiresAtEpochSec?.let { exp ->
                            val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(exp * 1000L))
                            if (currentMeta.isExpired) "Session expired ($fmt)" else "Active until $fmt"
                        } ?: "Session active"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = buildString {
                                        append(expLabel)
                                        if (initialSession.hasRefreshCredentials) append(" · Auto-Renew on")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    didError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (isPreparingDid) return@Button
                            isPreparingDid = true
                            didError = null
                            scope.launch {
                                val res = onPrepareDidLogin()
                                isPreparingDid = false
                                res.onSuccess { cfg ->
                                    activeDidLogin = cfg
                                }.onFailure { err ->
                                    didError = err.message ?: "Could not reach Dialog login servers."
                                }
                            }
                        },
                        enabled = !isPreparingDid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (isPreparingDid) {
                            LoadingIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Opening Dialog ID…", style = MaterialTheme.typography.titleMediumEmphasized)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Login, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (canCancel) "Sign in with Dialog ID" else "Continue with Dialog ID",
                                style = MaterialTheme.typography.titleMediumEmphasized
                            )
                        }
                    }
                }
            }

            // Collapsible Advanced & Manual Sign-In Disclosure
            Surface(
                onClick = { showAdvancedManual = !showAdvancedManual },
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Advanced & Manual Sign-In",
                                style = MaterialTheme.typography.titleSmallEmphasized
                            )
                            Text(
                                text = "Refresh Token, Manual JWT, or Smart Paste import",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        if (showAdvancedManual) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showAdvancedManual) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = showAdvancedManual) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Quick Import Card
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Quick Import",
                                style = MaterialTheme.typography.titleMediumEmphasized
                            )
                            Text(
                                text = "Supports a session JSON/JSONL export, URL-encoded form body, Refresh Token UUID, or bare JWT.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ExpressiveButtonGroupRow(
                                modifier = Modifier.fillMaxWidth(),
                                spacing = 10.dp
                            ) {
                                val pasteInteraction = remember { MutableInteractionSource() }
                                val pickInteraction = remember { MutableInteractionSource() }
                                FilledTonalButton(
                                    onClick = {
                                        haptics.click()
                                        scope.launch {
                                            val clipData = clipboard.getClipEntry()?.clipData
                                            val clipText = if (clipData != null && clipData.itemCount > 0) {
                                                clipData.getItemAt(0).coerceToText(context)?.toString().orEmpty()
                                            } else ""
                                            if (clipText.isBlank()) {
                                                statusError = "Clipboard is empty"
                                            } else {
                                                val parsed = SessionParser.parseSmartInput(clipText, buildDraft())
                                                if (parsed.jwt.isNotBlank() || parsed.refreshToken.isNotBlank() || parsed.conn.isNotBlank()) {
                                                    applyParsed(parsed, "clipboard")
                                                } else {
                                                    statusError = "Clipboard doesn't look like a Refresh Token, JWT, or session JSON"
                                                }
                                            }
                                        }
                                    },
                                    interactionSource = pasteInteraction,
                                    modifier = Modifier.expressiveGroupItem(
                                        interactionSource = pasteInteraction,
                                        weight = 1f
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Smart Paste")
                                }
                                FilledTonalButton(
                                    onClick = {
                                        haptics.click()
                                        filePicker.launch(arrayOf("*/*"))
                                    },
                                    interactionSource = pickInteraction,
                                    modifier = Modifier.expressiveGroupItem(
                                        interactionSource = pickInteraction,
                                        weight = 1f
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Pick File")
                                }
                            }

                            statusNote?.let { note ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }

                            statusError?.let { err ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Warning,
                                            null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Credentials Card
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Manual Credentials",
                                style = MaterialTheme.typography.titleMediumEmphasized
                            )

                            ExpressiveButtonGroupRow(
                                modifier = Modifier.fillMaxWidth(),
                                spacing = ButtonGroupDefaults.ConnectedSpaceBetween
                            ) {
                                val modes = listOf(
                                    SetupAuthMode.REFRESH_TOKEN to "Refresh Token",
                                    SetupAuthMode.MANUAL_JWT to "Manual JWT"
                                )
                                modes.forEachIndexed { idx, (mode, label) ->
                                    val modeInteraction = remember { MutableInteractionSource() }
                                    FilledTonalToggleButton(
                                        checked = authMode == mode,
                                        onCheckedChange = {
                                            if (it) {
                                                haptics.tick()
                                                authMode = mode
                                            }
                                        },
                                        interactionSource = modeInteraction,
                                        modifier = Modifier.expressiveGroupItem(
                                            interactionSource = modeInteraction,
                                            weight = 1f
                                        ),
                                        shapes = if (idx == 0) ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        else ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelLargeEmphasized)
                                    }
                                }
                            }

                            if (authMode == SetupAuthMode.REFRESH_TOKEN) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Refresh Token + App ID automatically fetches a 41-day JWT and detects your Primary account.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = refreshToken,
                                    onValueChange = { input ->
                                        if (input.contains("requestBody") || input.contains("refreshToken=")) {
                                            applyParsed(SessionParser.parseSmartInput(input, buildDraft()), "pasted payload")
                                        } else {
                                            refreshToken = input.trim()
                                        }
                                    },
                                    label = { Text("Refresh Token (UUID)") },
                                    placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx") },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                )

                                OutlinedTextField(
                                    value = appId,
                                    onValueChange = { appId = it.trim() },
                                    label = { Text("App ID (UUID)") },
                                    placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx") },
                                    leadingIcon = { Icon(Icons.Rounded.Fingerprint, null) },
                                    supportingText = {
                                        Text("Required alongside Refresh Token (also the JWT sub claim)")
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                )

                                jwtMeta?.let { meta ->
                                    val expText = meta.expiresAtEpochSec?.let { exp ->
                                        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(exp * 1000L))
                                        if (meta.isExpired) "Current JWT expired ($fmt) · will mint fresh on connect"
                                        else "JWT active until $fmt"
                                    } ?: "JWT ready"
                                    Surface(
                                        shape = CircleShape,
                                        color = if (meta.isExpired) MaterialTheme.colorScheme.tertiaryContainer
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = expText,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (meta.isExpired) MaterialTheme.colorScheme.onTertiaryContainer
                                            else MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = jwt,
                                    onValueChange = { input ->
                                        if (input.contains("requestBody") || input.contains("&token=")) {
                                            applyParsed(SessionParser.parseSmartInput(input, buildDraft()), "pasted payload")
                                        } else {
                                            jwt = input
                                            SessionParser.decodeJwt(input)?.subject?.let { sub ->
                                                if (appId.isBlank()) appId = sub
                                            }
                                        }
                                    },
                                    label = { Text("JWT Token") },
                                    placeholder = { Text("eyJhbGciOiJIUzUxMiJ9...") },
                                    leadingIcon = { Icon(Icons.Rounded.Key, null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    minLines = 2,
                                    maxLines = 4,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                )

                                jwtMeta?.let { meta ->
                                    val expText = meta.expiresAtEpochSec?.let { exp ->
                                        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(exp * 1000L))
                                        if (meta.isExpired) "Expired ($fmt)" else "Valid until $fmt"
                                    } ?: "JWT decoded"
                                    Surface(
                                        shape = CircleShape,
                                        color = if (meta.isExpired) MaterialTheme.colorScheme.errorContainer
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = buildString {
                                                append(expText)
                                                meta.subject?.let { append(" · appId ${it.take(8)}…") }
                                            },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (meta.isExpired) MaterialTheme.colorScheme.onErrorContainer
                                            else MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = conn,
                                    onValueChange = { conn = it },
                                    label = { Text("Any Linked Number") },
                                    placeholder = { Text("077 123 4567") },
                                    leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null) },
                                    supportingText = {
                                        Text(
                                            if (conn.filter(Char::isDigit).length >= 9) {
                                                "Using ${formatNumber(conn)} to look up your Primary account"
                                            } else {
                                                "Any linked number lets Dialog M3E look up your Primary account"
                                            }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = refreshToken,
                                    onValueChange = { refreshToken = it.trim() },
                                    label = { Text("Refresh Token (optional · enables auto-renewal)") },
                                    placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx") },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                )
                            }

                            TextButton(
                                onClick = { showOptionalFields = !showOptionalFields },
                                modifier = Modifier.align(Alignment.Start)
                            ) {
                                Text(if (showOptionalFields) "Hide optional fields" else "Optional fields (Device ID, NIC, IMSI)")
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    if (showOptionalFields) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            AnimatedVisibility(visible = showOptionalFields) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                                    ) {
                                        val types = listOf("PREPAID" to "Prepaid", "POSTPAID" to "Postpaid")
                                        types.forEachIndexed { idx, (key, label) ->
                                            FilledTonalToggleButton(
                                                checked = connType.equals(key, ignoreCase = true),
                                                onCheckedChange = { if (it) connType = key },
                                                modifier = Modifier.weight(1f),
                                                shapes = if (idx == 0) ButtonGroupDefaults.connectedLeadingButtonShapes()
                                                else ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            ) {
                                                Text(label, style = MaterialTheme.typography.labelLargeEmphasized)
                                            }
                                        }
                                    }
                                    if (authMode == SetupAuthMode.REFRESH_TOKEN) {
                                        OutlinedTextField(
                                            value = conn,
                                            onValueChange = { conn = it },
                                            label = { Text("Primary Number (auto-detected on refresh)") },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            singleLine = true
                                        )
                                    }
                                    OutlinedTextField(
                                        value = deviceId,
                                        onValueChange = { deviceId = it },
                                        label = { Text("Device ID (for Notifications)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = nic,
                                        onValueChange = { nic = it },
                                        label = { Text("NIC") },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        singleLine = true
                                    )
                                    if (authMode == SetupAuthMode.MANUAL_JWT) {
                                        OutlinedTextField(
                                            value = appId,
                                            onValueChange = { appId = it },
                                            label = { Text("App ID (auto-filled from JWT sub)") },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            singleLine = true
                                        )
                                    }
                                    OutlinedTextField(
                                        value = imsi,
                                        onValueChange = { imsi = it },
                                        label = { Text("IMSI / Device Fingerprint") },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = walletId,
                                        onValueChange = { walletId = it },
                                        label = { Text("Wallet ID") },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        singleLine = true
                                    )
                                    ExpressiveButtonGroupRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        spacing = ButtonGroupDefaults.ConnectedSpaceBetween
                                    ) {
                                        listOf("MOBILE" to "Mobile", "LTE" to "Home Wi-Fi (LTE)").forEachIndexed { idx, (key, label) ->
                                            val lobInteraction = remember { MutableInteractionSource() }
                                            FilledTonalToggleButton(
                                                checked = lob.equals(key, ignoreCase = true),
                                                onCheckedChange = {
                                                    if (it) {
                                                        haptics.tick()
                                                        lob = key
                                                    }
                                                },
                                                interactionSource = lobInteraction,
                                                modifier = Modifier.expressiveGroupItem(
                                                    interactionSource = lobInteraction,
                                                    weight = 1f
                                                ),
                                                shapes = if (idx == 0) ButtonGroupDefaults.connectedLeadingButtonShapes()
                                                else ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            ) {
                                                Text(label)
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val draft = buildDraft()
                                    if (needsLiveExchange || (draft.jwt.isBlank() && draft.hasRefreshCredentials)) {
                                        scope.launch {
                                            isExchanging = true
                                            statusError = null
                                            statusNote = null
                                            val res = onExchangeRefreshToken(draft)
                                            isExchanging = false
                                            res.onSuccess { refreshed ->
                                                onSave(refreshed)
                                            }.onFailure { err ->
                                                statusError = err.message ?: "Failed to exchange Refresh Token for JWT"
                                            }
                                        }
                                    } else {
                                        onSave(draft)
                                    }
                                },
                                enabled = canConnect,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            ) {
                                if (isExchanging) {
                                    LoadingIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onSecondary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Fetching JWT…", style = MaterialTheme.typography.titleSmallEmphasized)
                                } else {
                                    Text(
                                        text = if (needsLiveExchange) "Fetch Token & Connect" else "Save Manual Session",
                                        style = MaterialTheme.typography.titleSmallEmphasized
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DialogIdWebViewLogin(
    config: DidLoginConfig,
    isCompleting: Boolean,
    onClose: () -> Unit,
    onAuthCodeReceived: (String) -> Unit,
    onAuthError: (String) -> Unit
) {
    var loadProgress by remember { mutableIntStateOf(0) }
    var currentHost by remember { mutableStateOf("did.dialog.lk") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var codeHandled by remember(config.nonce) { mutableStateOf(false) }
    val isDarkUi = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val redirectScheme = remember(config.redirectUrl) {
        Uri.parse(config.redirectUrl).scheme.orEmpty()
    }

    fun tryInterceptRedirect(uri: Uri?): Boolean {
        if (uri == null) return false
        val raw = uri.toString()
        val matchesRedirect = raw.startsWith(config.redirectUrl, ignoreCase = true) ||
            (redirectScheme.isNotBlank() && uri.scheme.equals(redirectScheme, ignoreCase = true))
        if (!matchesRedirect) return false

        if (!codeHandled) {
            codeHandled = true
            val code = uri.getQueryParameter("code").orEmpty()
            val error = uri.getQueryParameter("error").orEmpty()
            val errorDesc = uri.getQueryParameter("error_description").orEmpty()
            when {
                code.isNotBlank() -> onAuthCodeReceived(code)
                error.isNotBlank() -> onAuthError(errorDesc.ifBlank { "Dialog ID returned: $error" })
                else -> onAuthError("Dialog ID sign-in did not return an authorization code.")
            }
        }
        return true
    }

    BackHandler(enabled = !isCompleting) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.webChromeClient = null
                    wv.webViewClient = WebViewClient()
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.loadUrl("about:blank")
                    wv.removeAllViews()
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Expressive Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose, enabled = !isCompleting) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel sign-in")
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "Dialog ID Sign In",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentHost,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { webViewRef?.reload() },
                    enabled = !isCompleting
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload page")
                }
            }

            if (loadProgress in 1..99 && !isCompleting) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val cm = CookieManager.getInstance()
                        cm.removeAllCookies(null)
                        cm.flush()

                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                settings.isAlgorithmicDarkeningAllowed = isDarkUi
                            }
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.userAgentString = settings.userAgentString
                                .replace("; wv)", ")")
                                .replace("Version/4.0 ", "")
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return false
                                    if (tryInterceptRedirect(uri)) return true
                                    val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
                                    return scheme != "http" && scheme != "https"
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    val parsed = url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                    if (tryInterceptRedirect(parsed)) {
                                        view?.stopLoading()
                                        return
                                    }
                                    parsed?.host?.takeIf(String::isNotBlank)?.let { currentHost = it }
                                }
                            }
                            webViewRef = this
                            loadUrl(config.authorizeUrl)
                        }
                    }
                )

                if (isCompleting) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LoadingIndicator(modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "Completing sign-in…",
                                style = MaterialTheme.typography.titleMediumEmphasized
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Fetching your Dialog session, accounts & notifications",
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

private fun currentDraft(
    jwt: String,
    refreshToken: String,
    lastTokenRefreshMs: Long,
    conn: String,
    appId: String,
    nic: String,
    imsi: String,
    walletId: String,
    deviceId: String,
    lob: String,
    connType: String,
    isHybrid: Boolean
) = DialogSession(
    jwt = jwt.trim(),
    refreshToken = refreshToken.trim(),
    lastTokenRefreshMs = lastTokenRefreshMs,
    conn = conn.trim(),
    appId = appId.trim(),
    nic = nic.trim(),
    imsi = imsi.trim(),
    walletId = walletId.trim(),
    deviceId = deviceId.trim(),
    lob = lob.trim().ifBlank { "MOBILE" },
    connType = connType.trim().ifBlank { "PREPAID" },
    isHybrid = isHybrid
)
