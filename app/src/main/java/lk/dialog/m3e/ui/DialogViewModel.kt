package lk.dialog.m3e.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import lk.dialog.m3e.BuildConfig
import lk.dialog.m3e.data.AccountTransactionItem
import lk.dialog.m3e.data.ApiTimingMetric
import lk.dialog.m3e.data.AppPreferences
import lk.dialog.m3e.data.AppUpdateInfo
import lk.dialog.m3e.data.BannerItem
import lk.dialog.m3e.data.BillData
import lk.dialog.m3e.data.BulkPayItem
import lk.dialog.m3e.data.ConnDetailsData
import lk.dialog.m3e.data.ConnectionDashboardCache
import lk.dialog.m3e.data.DataDetailGroup
import lk.dialog.m3e.data.DialogApiClient
import lk.dialog.m3e.data.DialogCache
import lk.dialog.m3e.data.DialogPackageItem
import lk.dialog.m3e.data.DialogSession
import lk.dialog.m3e.data.DidLoginConfig
import lk.dialog.m3e.data.GlobalMetaCache
import lk.dialog.m3e.data.JwtMetadata
import lk.dialog.m3e.data.ManagedConnection
import lk.dialog.m3e.data.NboOffer
import lk.dialog.m3e.data.NboOfferDetailsData
import lk.dialog.m3e.data.NotificationDateGroup
import lk.dialog.m3e.data.PackageActivateResponse
import lk.dialog.m3e.data.PackageCatalogKind
import lk.dialog.m3e.data.PackageTabGroup
import lk.dialog.m3e.data.PaymentStatusEntry
import lk.dialog.m3e.data.RecommendedPackageItem
import lk.dialog.m3e.data.SavedPaymentCard
import lk.dialog.m3e.data.ServiceTileItem
import lk.dialog.m3e.data.SessionParser
import lk.dialog.m3e.data.SessionStore
import lk.dialog.m3e.data.ThemePreference
import lk.dialog.m3e.data.TransactionFilterType
import lk.dialog.m3e.data.UpdateCheckResult
import lk.dialog.m3e.data.UpdateChecker
import lk.dialog.m3e.data.UsageBarChartData
import lk.dialog.m3e.data.UsageInfoData
import lk.dialog.m3e.data.UsagePieChartData
import lk.dialog.m3e.data.enhanceOfferImageUrl
import lk.dialog.m3e.data.extractOfferPrice
import lk.dialog.m3e.data.normalizeApiConn
import lk.dialog.m3e.widget.DialogWidgetActions
import lk.dialog.m3e.widget.DialogWidgetUpdater
import lk.dialog.m3e.widget.WidgetPrefs
import lk.dialog.m3e.widget.WidgetSyncScheduler
import java.util.Locale

sealed interface ActivationResult {
    data class Success(
        val title: String,
        val message: String,
        val itemName: String
    ) : ActivationResult

    data class InsufficientBalance(
        val title: String,
        val message: String,
        val itemName: String,
        val requiredAmount: Double,
        val isCreditExceed: Boolean
    ) : ActivationResult

    data class Error(
        val title: String,
        val message: String
    ) : ActivationResult
}

data class ActivationUiState(
    val isActivating: Boolean = false,
    val activatingLabel: String = "",
    val result: ActivationResult? = null
)

const val MIN_PAYMENT_AMOUNT_LKR = 50.0

data class PaymentRowItem(
    val number: String,
    val displayName: String,
    val lob: String,
    val connType: String,
    val isHybrid: Boolean,
    val payFor: String = "monthly",
    val isOtherNumber: Boolean = false,
    val checked: Boolean = false,
    val amountText: String = ""
) {
    val numericAmount: Double
        get() = amountText.trim().toDoubleOrNull() ?: 0.0

    val isBelowMinimum: Boolean
        get() = checked && amountText.isNotBlank() && numericAmount > 0.0 && numericAmount < MIN_PAYMENT_AMOUNT_LKR

    val isValidForPayment: Boolean
        get() = checked && numericAmount >= MIN_PAYMENT_AMOUNT_LKR
}

sealed interface PaymentOutcome {
    data class Success(
        val amountDisplay: String,
        val paidMethod: String,
        val cardLabel: String,
        val transactionId: String,
        val entries: List<PaymentStatusEntry>
    ) : PaymentOutcome

    data class Requires3ds(
        val url: String,
        val trnId: String,
        val amountDisplay: String
    ) : PaymentOutcome

    data class Failure(
        val title: String,
        val message: String
    ) : PaymentOutcome
}

data class PaymentState(
    val rows: List<PaymentRowItem> = emptyList(),
    val cards: List<SavedPaymentCard> = emptyList(),
    val selectedCardInvId: String? = null,
    val isLoadingCards: Boolean = true,
    val cardsError: String? = null,
    val isValidatingNumber: Boolean = false,
    val addNumberError: String? = null,
    val isPaying: Boolean = false,
    val payingStage: String = "",
    val outcome: PaymentOutcome? = null
) {
    val selectedCard: SavedPaymentCard?
        get() = cards.find { it.invId == selectedCardInvId }
            ?: cards.firstOrNull { it.defaultCard && !it.isExpired }
            ?: cards.firstOrNull { !it.isExpired }
            ?: cards.firstOrNull()

    val checkedRows: List<PaymentRowItem>
        get() = rows.filter { it.checked }

    val totalAmount: Double
        get() = checkedRows.sumOf { it.numericAmount }

    val hasBelowMinRow: Boolean
        get() = checkedRows.any { it.numericAmount in 0.01..(MIN_PAYMENT_AMOUNT_LKR - 0.001) }

    val canQuickPay: Boolean
        get() {
            val card = selectedCard ?: return false
            if (card.isExpired || !card.isUsable) return false
            if (isPaying) return false
            val selected = checkedRows
            return selected.isNotEmpty() && selected.all { it.numericAmount >= MIN_PAYMENT_AMOUNT_LKR }
        }
}

data class PackageBrowserState(
    val title: String,
    val kind: PackageCatalogKind,
    val isLoading: Boolean = true,
    val tabs: List<PackageTabGroup> = emptyList(),
    val error: String? = null
)

data class UsageReportState(
    val usageType: String = "data",
    val rangeType: String = "daily",
    val isLoading: Boolean = true,
    val barChart: UsageBarChartData? = null,
    val selectedDayIndex: Int = -1,
    val isLoadingPie: Boolean = false,
    val pieChart: UsagePieChartData? = null,
    val error: String? = null
)

data class TransactionsState(
    val filterType: String = "credit",
    val isLoading: Boolean = true,
    val types: List<TransactionFilterType> = emptyList(),
    val items: List<AccountTransactionItem> = emptyList(),
    val error: String? = null
)

data class DialogUiState(
    val session: DialogSession = DialogSession(),
    val jwtMeta: JwtMetadata? = null,
    val preferences: AppPreferences = AppPreferences(),
    val showSessionSetup: Boolean = true,
    val connections: List<ManagedConnection> = emptyList(),
    val activeConnection: ManagedConnection? = null,
    val connDetails: ConnDetailsData? = null,
    val usageInfo: UsageInfoData? = null,
    val dataDetails: List<DataDetailGroup> = emptyList(),
    val billData: BillData? = null,
    val offers: List<NboOffer> = emptyList(),
    val offersCountdownMs: Long = 0L,
    val offerDetailsMap: Map<String, NboOfferDetailsData> = emptyMap(),
    val loadingOfferDetailId: String? = null,
    val notificationGroups: List<NotificationDateGroup> = emptyList(),
    val unreadCount: Int = 0,
    val banners: List<BannerItem> = emptyList(),
    val services: List<ServiceTileItem> = emptyList(),
    val recommendedPackages: List<RecommendedPackageItem> = emptyList(),
    val videoQualitySdActive: Boolean? = null,
    val isTogglingVideoQuality: Boolean = false,
    val videoQualityError: String? = null,
    val packageBrowser: PackageBrowserState? = null,
    val usageReport: UsageReportState? = null,
    val transactions: TransactionsState? = null,
    val payment: PaymentState? = null,
    val activation: ActivationUiState = ActivationUiState(),
    val isLoadingDashboard: Boolean = false,
    val isRefreshing: Boolean = false,
    val isBackgroundSyncing: Boolean = false,
    val isLoadingNotifications: Boolean = false,
    val isMutatingNotifications: Boolean = false,
    val isRefreshingToken: Boolean = false,
    val tokenRefreshStatus: String? = null,
    val errorMessage: String? = null,
    val lastUpdatedMs: Long? = null,
    val cacheSizeBytes: Long = 0L,
    val metrics: List<ApiTimingMetric> = emptyList(),
    val availableUpdate: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val updateCheckStatus: String? = null,
    val showUpdateDialog: Boolean = false
)

class DialogViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val store = SessionStore(application)
    private val cache = DialogCache(application)
    private val _uiState = MutableStateFlow(DialogUiState())
    val uiState: StateFlow<DialogUiState> = _uiState.asStateFlow()
    private var dashboardJob: Job? = null

    val api = DialogApiClient(
        sessionStore = store,
        onSessionRefreshed = ::onSessionAutoRefreshed
    )

    private fun onSessionAutoRefreshed(updated: DialogSession) {
        _uiState.update { cur ->
            cur.copy(
                session = updated,
                jwtMeta = SessionParser.decodeJwt(updated.jwt)
            )
        }
    }

    suspend fun exchangeRefreshToken(draft: DialogSession): Result<DialogSession> {
        return api.refreshAccessToken(draft)
    }

    suspend fun prepareDidLogin(): Result<DidLoginConfig> {
        return api.prepareDidLogin()
    }

    suspend fun completeDidLogin(authCode: String, nonce: String): Result<DialogSession> {
        return api.completeDidLogin(
            authCode = authCode,
            nonce = nonce,
            existingSession = _uiState.value.session
        )
    }

    fun refreshSessionTokenNow() {
        val current = _uiState.value.session
        if (!current.hasRefreshCredentials || _uiState.value.isRefreshingToken) return
        _uiState.update { it.copy(isRefreshingToken = true, tokenRefreshStatus = null) }
        viewModelScope.launch {
            val res = api.refreshAccessToken(current)
            res.onSuccess { updated ->
                val meta = SessionParser.decodeJwt(updated.jwt)
                val expLabel = meta?.expiresAtEpochSec?.let { exp ->
                    java.text.SimpleDateFormat("dd MMM yyyy", Locale.US).format(java.util.Date(exp * 1000L))
                }
                val note = if (expLabel != null) "Token renewed · valid until $expLabel" else "Token renewed"
                _uiState.update { cur ->
                    cur.copy(
                        session = updated,
                        jwtMeta = meta,
                        isRefreshingToken = false,
                        tokenRefreshStatus = note,
                        metrics = api.getRecentMetrics()
                    )
                }
                if (_uiState.value.errorMessage != null || _uiState.value.usageInfo == null) {
                    refreshAll(isUserRefresh = false)
                }
            }.onFailure { err ->
                _uiState.update { cur ->
                    cur.copy(
                        isRefreshingToken = false,
                        tokenRefreshStatus = err.message ?: "Failed to refresh token",
                        metrics = api.getRecentMetrics()
                    )
                }
            }
        }
    }

    init {
        val savedSession = store.loadSession()
        val savedPrefs = store.loadPreferences()
        val cachedMeta = if (savedSession.isConfigured) cache.loadGlobalMeta() else null
        val cachedConns = cachedMeta?.connections.orEmpty()
        val primaryConn = cachedConns.find { it.primaryNumber }
            ?: cachedConns.find { it.connRef == savedSession.conn }
            ?: cachedConns.firstOrNull()
        val targetConnRef = primaryConn?.connRef?.ifBlank { savedSession.conn } ?: savedSession.conn
        val cachedDash = if (savedSession.isConfigured && targetConnRef.isNotBlank()) {
            cache.loadDashboard(targetConnRef)
        } else {
            null
        }

        _uiState.value = DialogUiState(
            session = savedSession,
            jwtMeta = SessionParser.decodeJwt(savedSession.jwt),
            preferences = savedPrefs,
            showSessionSetup = !savedSession.isConfigured,
            connections = cachedConns,
            activeConnection = primaryConn,
            connDetails = cachedDash?.connDetails,
            usageInfo = cachedDash?.usageInfo,
            dataDetails = cachedDash?.dataDetails.orEmpty(),
            billData = cachedDash?.billData,
            offers = cachedDash?.offers.orEmpty(),
            offersCountdownMs = cachedDash?.offersCountdownMs ?: 0L,
            notificationGroups = cachedMeta?.notificationGroups.orEmpty(),
            unreadCount = cachedMeta?.unreadCount ?: 0,
            banners = cachedDash?.banners.orEmpty(),
            services = cachedDash?.services.orEmpty(),
            recommendedPackages = cachedDash?.recommendedPackages.orEmpty(),
            videoQualitySdActive = cachedDash?.videoQualitySdActive,
            lastUpdatedMs = cachedDash?.savedAtMs ?: cachedMeta?.savedAtMs
        )

        if (savedSession.isConfigured) {
            refreshAll(isUserRefresh = false)
        }
        if (!BuildConfig.DEBUG) {
            checkForUpdates(manual = false)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_uiState.value.isCheckingUpdate) return
        _uiState.update {
            it.copy(
                isCheckingUpdate = true,
                updateCheckStatus = if (manual) null else it.updateCheckStatus
            )
        }
        viewModelScope.launch {
            when (val res = UpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = res.info,
                            showUpdateDialog = true,
                            updateCheckStatus = "Update ${res.info.versionTag} available"
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = null,
                            updateCheckStatus = if (manual) "You're up to date (v${res.currentVersion})" else null
                        )
                    }
                }
                is UpdateCheckResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateCheckStatus = if (manual) "Update check failed: ${res.message}" else null
                        )
                    }
                }
            }
        }
    }

    fun openUpdateDialog() {
        if (_uiState.value.availableUpdate != null) {
            _uiState.update { it.copy(showUpdateDialog = true) }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun openSessionEditor() {
        _uiState.update { it.copy(showSessionSetup = true) }
    }

    fun cancelSessionEditor() {
        if (_uiState.value.session.isConfigured) {
            _uiState.update { it.copy(showSessionSetup = false) }
        }
    }

    fun saveSessionAndConnect(newSession: DialogSession) {
        store.saveSession(newSession)
        val reloaded = store.loadSession()
        _uiState.update {
            it.copy(
                session = reloaded,
                jwtMeta = SessionParser.decodeJwt(reloaded.jwt),
                showSessionSetup = false,
                errorMessage = null,
                connections = emptyList(),
                activeConnection = null
            )
        }
        refreshAll(isUserRefresh = false)
        WidgetSyncScheduler.syncSchedule(appContext)
    }

    fun signOut() {
        store.clearSession()
        viewModelScope.launch(Dispatchers.IO) {
            cache.clearAll()
            runCatching {
                val loader = SingletonImageLoader.get(appContext)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
        }
        val prefs = _uiState.value.preferences
        _uiState.value = DialogUiState(
            preferences = prefs,
            showSessionSetup = true,
            cacheSizeBytes = 0L
        )
        WidgetPrefs.setActiveConnRef(appContext, "")
        WidgetPrefs.setQsTileConnRef(appContext, "")
        DialogWidgetUpdater.updateAll(appContext)
        WidgetSyncScheduler.syncSchedule(appContext)
    }

    fun handleWidgetLaunch(connRef: String?, launchAction: String?) {
        val state = _uiState.value
        if (!state.session.isConfigured) return
        if (!connRef.isNullOrBlank() && state.activeConnection?.connRef != connRef) {
            state.connections.find { it.connRef == connRef }?.let { match ->
                selectConnection(match)
            }
        }
        when (launchAction) {
            DialogWidgetActions.LAUNCH_RELOAD -> openPayment()
            DialogWidgetActions.LAUNCH_OFFERS,
            DialogWidgetActions.LAUNCH_DATA,
            DialogWidgetActions.LAUNCH_DATA_DRAWER,
            DialogWidgetActions.LAUNCH_VOICE,
            DialogWidgetActions.LAUNCH_SMS,
            DialogWidgetActions.LAUNCH_OPEN -> {
                _uiState.update {
                    it.copy(
                        payment = null,
                        packageBrowser = null,
                        usageReport = null,
                        transactions = null
                    )
                }
            }
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { cache.computeTotalCacheBytes() }
            _uiState.update { it.copy(cacheSizeBytes = bytes) }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                cache.clearAll()
                runCatching {
                    val loader = SingletonImageLoader.get(appContext)
                    loader.memoryCache?.clear()
                    loader.diskCache?.clear()
                }
            }
            _uiState.update { it.copy(cacheSizeBytes = 0L) }
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        val updated = _uiState.value.preferences.copy(theme = theme)
        store.savePreferences(updated)
        _uiState.update { it.copy(preferences = updated) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        val updated = _uiState.value.preferences.copy(useDynamicColor = enabled)
        store.savePreferences(updated)
        _uiState.update { it.copy(preferences = updated) }
    }

    fun setHideAds(hidden: Boolean) {
        val updated = _uiState.value.preferences.copy(hideAds = hidden)
        store.savePreferences(updated)
        _uiState.update { it.copy(preferences = updated) }
    }

    fun setRequirePaymentAuth(enabled: Boolean) {
        val updated = _uiState.value.preferences.copy(requirePaymentAuth = enabled)
        store.savePreferences(updated)
        _uiState.update { it.copy(preferences = updated) }
    }

    fun setBlurPersonalInfo(enabled: Boolean) {
        val updated = _uiState.value.preferences.copy(blurPersonalInfo = enabled)
        store.savePreferences(updated)
        _uiState.update { it.copy(preferences = updated) }
        DialogWidgetUpdater.updateAll(appContext)
    }

    fun dismissVideoQualityError() {
        _uiState.update { it.copy(videoQualityError = null) }
    }

    fun toggleVideoQuality(switchToSd: Boolean) {
        val state = _uiState.value
        val session = state.session
        val conn = state.activeConnection
        if (!session.isConfigured || state.isTogglingVideoQuality) return

        _uiState.update { it.copy(isTogglingVideoQuality = true, videoQualityError = null) }
        viewModelScope.launch {
            val res = api.setFiveGStatus(session, conn, enableSdMode = switchToSd)
            val body = res.getOrNull()
            if (res.isFailure || body == null || !body.success) {
                val msg = listOfNotNull(body?.info, body?.message, res.exceptionOrNull()?.message)
                    .firstOrNull { it.isNotBlank() }
                    ?: "Could not switch video quality right now."
                _uiState.update { cur ->
                    cur.copy(
                        isTogglingVideoQuality = false,
                        videoQualityError = msg,
                        metrics = api.getRecentMetrics()
                    )
                }
                return@launch
            }

            // Re-query /scapp/FiveG/getStatus just like official MyDialog to confirm server state
            val refreshed = api.getFiveGStatus(session, conn).getOrNull()?.resolvedSdActive
            val finalSdState = refreshed ?: switchToSd

            val connRef = conn?.connRef.orEmpty()
            if (connRef.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    val existing = cache.loadDashboard(connRef)
                    if (existing != null) {
                        cache.saveDashboard(existing.copy(videoQualitySdActive = finalSdState))
                    }
                }
            }

            _uiState.update { cur ->
                if (cur.activeConnection?.connRef != conn?.connRef && conn != null) {
                    return@update cur.copy(isTogglingVideoQuality = false, metrics = api.getRecentMetrics())
                }
                cur.copy(
                    videoQualitySdActive = finalSdState,
                    isTogglingVideoQuality = false,
                    videoQualityError = null,
                    metrics = api.getRecentMetrics()
                )
            }
        }
    }

    fun openPackageCatalog(tile: ServiceTileItem, displayTitle: String) {
        val nav = tile.navigationData?.get("navigation")?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
        val label = tile.label.lowercase()
        val kind = when {
            nav.contains("power_plan") || label.contains("powerplan") || label.contains("power plan") ->
                PackageCatalogKind.POWER_PLAN
            nav.contains("combo") || label.contains("combo") ->
                PackageCatalogKind.COMBO
            nav.contains("voice") || label.contains("voice") ->
                PackageCatalogKind.VOICE
            else ->
                PackageCatalogKind.DATA
        }
        openPackageCatalog(kind, displayTitle.ifBlank { kind.defaultTitle })
    }

    fun openPackageCatalog(kind: PackageCatalogKind, title: String = kind.defaultTitle) {
        val state = _uiState.value
        val session = state.session
        val conn = state.activeConnection
        if (!session.isConfigured) return

        val connRef = conn?.connRef?.ifBlank { session.conn } ?: session.conn
        val cachedPkg = cache.loadPackages(connRef, kind)
        val hasCachedTabs = !cachedPkg?.tabs.isNullOrEmpty()

        // Show cached packages instantaneously (zero spinner) and refresh in the background!
        _uiState.update {
            it.copy(
                packageBrowser = PackageBrowserState(
                    title = title,
                    kind = kind,
                    isLoading = !hasCachedTabs,
                    tabs = cachedPkg?.tabs.orEmpty()
                )
            )
        }

        viewModelScope.launch {
            val result: Result<List<PackageTabGroup>> = when (kind) {
                PackageCatalogKind.DATA -> api.getDataPackages(session, conn).map { it.data }
                PackageCatalogKind.POWER_PLAN -> api.getPowerPlanPackages(session, conn).map { it.data }
                PackageCatalogKind.COMBO -> api.getComboPackages(session, conn).map { resp ->
                    if (resp.data.isEmpty()) emptyList()
                    else listOf(PackageTabGroup(name = "Combo Packages", tabId = "combo", items = resp.data))
                }
                PackageCatalogKind.VOICE -> api.getVoicePackages(session, conn).map { resp ->
                    if (resp.data.isEmpty()) emptyList()
                    else listOf(PackageTabGroup(name = "Voice Packages", tabId = "voice", items = resp.data))
                }
            }

            result.onSuccess { tabs ->
                val nonEmpty = tabs.filter { it.items.isNotEmpty() }
                if (nonEmpty.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        cache.savePackages(connRef, kind, nonEmpty)
                    }
                    prefetchUrls(
                        nonEmpty.flatMap { t ->
                            t.items.flatMap { p ->
                                buildList {
                                    p.validPackIconUrl?.let(::add)
                                    p.volumeBadges.mapNotNull { it.iconUrl }.forEach(::add)
                                    p.voiceBadges.mapNotNull { it.iconUrl }.forEach(::add)
                                }
                            }
                        }
                    )
                }
                _uiState.update { cur ->
                    val browser = cur.packageBrowser
                    if (browser == null || browser.kind != kind) {
                        cur.copy(metrics = api.getRecentMetrics())
                    } else {
                        cur.copy(
                            packageBrowser = browser.copy(
                                isLoading = false,
                                tabs = nonEmpty.ifEmpty { browser.tabs },
                                error = if (nonEmpty.isEmpty() && browser.tabs.isEmpty()) {
                                    "No packages available for this connection."
                                } else null
                            ),
                            metrics = api.getRecentMetrics()
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update { cur ->
                    val browser = cur.packageBrowser ?: return@update cur
                    cur.copy(
                        packageBrowser = browser.copy(
                            isLoading = false,
                            error = if (browser.tabs.isEmpty()) err.message ?: "Failed to load packages" else null
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
            }
        }
    }

    fun closePackageCatalog() {
        _uiState.update { it.copy(packageBrowser = null) }
    }

    // ==================== Usage Report ====================

    fun openUsageReport(usageType: String = "data", rangeType: String = "daily") {
        val state = _uiState.value
        val session = state.session
        val conn = state.activeConnection
        if (!session.isConfigured) return

        val normalizedType = usageType.lowercase().takeIf { it in setOf("data", "voice", "sms") } ?: "data"
        val connRef = conn?.connRef?.ifBlank { session.conn } ?: session.conn
        val cached = cache.loadUsageHistory(connRef, normalizedType, rangeType)?.barChart
        val defaultIdx = pickBestDefaultDay(cached)

        _uiState.update {
            it.copy(
                usageReport = UsageReportState(
                    usageType = normalizedType,
                    rangeType = rangeType,
                    isLoading = cached == null,
                    barChart = cached,
                    selectedDayIndex = defaultIdx
                )
            )
        }

        if (cached != null && normalizedType == "data") {
            val day = cached.chartData.getOrNull(defaultIdx)
            if (day != null && day.fullDate.isNotBlank()) {
                loadPieForDay(session, conn, rangeType, day.fullDate)
            }
        }

        viewModelScope.launch {
            val res = api.getUsageBarChart(session, conn, normalizedType, rangeType)
            res.onSuccess { resp ->
                val data = resp.parsedData
                if (data != null) {
                    withContext(Dispatchers.IO) {
                        cache.saveUsageHistory(connRef, normalizedType, rangeType, data)
                    }
                }
                val bestIdx = pickBestDefaultDay(data)
                _uiState.update { cur ->
                    val report = cur.usageReport ?: return@update cur.copy(metrics = api.getRecentMetrics())
                    if (report.usageType != normalizedType || report.rangeType != rangeType) {
                        return@update cur.copy(metrics = api.getRecentMetrics())
                    }
                    cur.copy(
                        usageReport = report.copy(
                            isLoading = false,
                            barChart = data ?: report.barChart,
                            selectedDayIndex = if (bestIdx >= 0) bestIdx else report.selectedDayIndex,
                            error = if (data == null && report.barChart == null) "No usage history available." else null
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
                if (normalizedType == "data" && data != null) {
                    val day = data.chartData.getOrNull(bestIdx)
                    if (day != null && day.fullDate.isNotBlank()) {
                        loadPieForDay(session, conn, rangeType, day.fullDate)
                    }
                }
            }.onFailure { err ->
                _uiState.update { cur ->
                    val report = cur.usageReport ?: return@update cur
                    cur.copy(
                        usageReport = report.copy(
                            isLoading = false,
                            error = if (report.barChart == null) err.message ?: "Failed to load usage report" else null
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
            }
        }
    }

    fun selectUsageReportDay(index: Int) {
        val state = _uiState.value
        val report = state.usageReport ?: return
        val day = report.barChart?.chartData?.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                usageReport = report.copy(
                    selectedDayIndex = index,
                    pieChart = if (report.usageType == "data") null else report.pieChart
                )
            )
        }
        if (report.usageType == "data" && day.fullDate.isNotBlank()) {
            loadPieForDay(state.session, state.activeConnection, report.rangeType, day.fullDate)
        }
    }

    private fun loadPieForDay(
        session: DialogSession,
        conn: ManagedConnection?,
        rangeType: String,
        dateLabel: String
    ) {
        viewModelScope.launch {
            _uiState.update { cur ->
                val report = cur.usageReport ?: return@update cur
                cur.copy(usageReport = report.copy(isLoadingPie = true))
            }
            val res = api.getUsagePieChart(session, conn, rangeType, dateLabel)
            _uiState.update { cur ->
                val report = cur.usageReport ?: return@update cur
                val curDay = report.barChart?.chartData?.getOrNull(report.selectedDayIndex)
                if (curDay?.fullDate != dateLabel) return@update cur
                cur.copy(
                    usageReport = report.copy(
                        isLoadingPie = false,
                        pieChart = res.getOrNull()?.data
                    ),
                    metrics = api.getRecentMetrics()
                )
            }
        }
    }

    private fun pickBestDefaultDay(data: UsageBarChartData?): Int {
        val list = data?.chartData.orEmpty()
        if (list.isEmpty()) return -1
        val lastNonZero = list.indexOfLast { day ->
            day.progressData.any { it.usageProgress > 0f } ||
                (day.parsedSummary?.itemCount ?: 0) > 0 ||
                (day.total != null && !day.total.equals("0 KB", true) && !day.total.equals("0 MB", true))
        }
        return if (lastNonZero >= 0) lastNonZero else list.lastIndex
    }

    fun closeUsageReport() {
        _uiState.update { it.copy(usageReport = null) }
    }

    // ==================== Account Transactions ====================

    fun openTransactions(filterType: String = "credit") {
        val state = _uiState.value
        val session = state.session
        val conn = state.activeConnection
        if (!session.isConfigured) return

        val connRef = conn?.connRef?.ifBlank { session.conn } ?: session.conn
        val cached = cache.loadTransactions(connRef, filterType)
        val prevTypes = state.transactions?.types.orEmpty()

        _uiState.update {
            it.copy(
                transactions = TransactionsState(
                    filterType = filterType,
                    isLoading = cached == null,
                    types = cached?.types?.ifEmpty { prevTypes } ?: prevTypes,
                    items = cached?.items.orEmpty()
                )
            )
        }

        viewModelScope.launch {
            val res = api.getAccountTransactions(session, conn, filterType)
            res.onSuccess { resp ->
                val effectiveTypes = resp.types.ifEmpty { _uiState.value.transactions?.types.orEmpty() }
                withContext(Dispatchers.IO) {
                    cache.saveTransactions(connRef, filterType, effectiveTypes, resp.data)
                }
                _uiState.update { cur ->
                    val tx = cur.transactions ?: return@update cur.copy(metrics = api.getRecentMetrics())
                    if (tx.filterType != filterType) {
                        return@update cur.copy(metrics = api.getRecentMetrics())
                    }
                    cur.copy(
                        transactions = tx.copy(
                            isLoading = false,
                            types = effectiveTypes,
                            items = resp.data,
                            error = null
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
            }.onFailure { err ->
                _uiState.update { cur ->
                    val tx = cur.transactions ?: return@update cur
                    cur.copy(
                        transactions = tx.copy(
                            isLoading = false,
                            error = if (tx.items.isEmpty()) err.message ?: "Failed to load transactions" else null
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
            }
        }
    }

    fun closeTransactions() {
        _uiState.update { it.copy(transactions = null) }
    }

    // ==================== Dialog Reload / Bill Payment (OCP Quick Pay) ====================

    fun openPayment(prefillAmount: Double? = null) {
        val state = _uiState.value
        val session = state.session
        if (!session.isConfigured) return

        val prefillText = prefillAmount
            ?.takeIf { it > 0.0 }
            ?.let { amt ->
                val clamped = maxOf(amt, MIN_PAYMENT_AMOUNT_LKR)
                if (clamped % 1.0 == 0.0) clamped.toLong().toString()
                else String.format(Locale.US, "%.2f", clamped).trimEnd('0').trimEnd('.')
            }
            .orEmpty()

        val activeRef = state.activeConnection?.connRef?.ifBlank { session.conn } ?: session.conn
        val dialogConnections = state.connections
            .filter { !it.lob.equals("NONDIALOG", ignoreCase = true) && it.connRef.isNotBlank() }
            .sortedByDescending { it.connRef == activeRef }

        val rows = if (dialogConnections.isNotEmpty()) {
            dialogConnections.map { conn ->
                val isSelected = conn.connRef == activeRef
                PaymentRowItem(
                    number = normalizeApiConn(conn.connRef),
                    displayName = conn.displayName,
                    lob = conn.lob.ifBlank { "MOBILE" },
                    connType = conn.connType.ifBlank { "PREPAID" },
                    isHybrid = conn.effectiveHybrid,
                    payFor = "monthly",
                    isOtherNumber = false,
                    checked = isSelected,
                    amountText = if (isSelected) prefillText else ""
                )
            }
        } else {
            listOf(
                PaymentRowItem(
                    number = normalizeApiConn(activeRef),
                    displayName = state.activeConnection?.displayName ?: "Primary",
                    lob = session.lob.ifBlank { "MOBILE" },
                    connType = session.connType.ifBlank { "PREPAID" },
                    isHybrid = session.isHybrid,
                    payFor = "monthly",
                    isOtherNumber = false,
                    checked = true,
                    amountText = prefillText
                )
            )
        }

        val cachedCards = cache.loadSavedCards()?.cards.orEmpty().filter { it.isUsable }
        val defaultInvId = cachedCards.firstOrNull { it.defaultCard && !it.isExpired }?.invId
            ?: cachedCards.firstOrNull { !it.isExpired }?.invId
            ?: cachedCards.firstOrNull()?.invId

        _uiState.update {
            it.copy(
                payment = PaymentState(
                    rows = rows,
                    cards = cachedCards,
                    selectedCardInvId = defaultInvId,
                    isLoadingCards = cachedCards.isEmpty()
                )
            )
        }

        refreshSavedCards()
    }

    // ==================== Package, Recommended Pack & Offer Activation ====================

    fun loadOfferDetails(offerId: String) {
        val state = _uiState.value
        if (!state.session.isConfigured || offerId.isBlank()) return
        if (state.offerDetailsMap.containsKey(offerId)) return

        _uiState.update { it.copy(loadingOfferDetailId = offerId) }
        viewModelScope.launch {
            val res = api.getNboOfferDetails(state.session, state.activeConnection, offerId)
            val details = res.getOrNull()?.data
            _uiState.update { cur ->
                cur.copy(
                    loadingOfferDetailId = if (cur.loadingOfferDetailId == offerId) null else cur.loadingOfferDetailId,
                    offerDetailsMap = if (details != null) cur.offerDetailsMap + (offerId to details) else cur.offerDetailsMap,
                    metrics = api.getRecentMetrics()
                )
            }
        }
    }

    fun activatePackagePlan(kind: PackageCatalogKind, plan: DialogPackageItem) {
        val state = _uiState.value
        if (!state.session.isConfigured || state.activation.isActivating) return
        val name = plan.name.ifBlank { "Dialog Plan" }
        _uiState.update {
            it.copy(activation = ActivationUiState(isActivating = true, activatingLabel = "Activating $name…"))
        }
        viewModelScope.launch {
            val res = api.activateCatalogPackage(state.session, state.activeConnection, kind, plan)
            handleActivationResult(
                itemName = name,
                fallbackPrice = plan.numericPrice,
                res = res,
                refreshCatalogKind = kind
            )
        }
    }

    fun activateRecommendedPack(pack: RecommendedPackageItem) {
        val state = _uiState.value
        if (!state.session.isConfigured || state.activation.isActivating) return
        val name = pack.displayName
        val price = pack.price.replace(",", "").toDoubleOrNull()
            ?: Regex("[\\d,.]+").find(pack.displayPrice)?.value?.replace(",", "")?.toDoubleOrNull()
            ?: 0.0
        _uiState.update {
            it.copy(activation = ActivationUiState(isActivating = true, activatingLabel = "Activating $name…"))
        }
        viewModelScope.launch {
            val res = api.activateRecommendedPackage(state.session, state.activeConnection, pack)
            handleActivationResult(
                itemName = name,
                fallbackPrice = price,
                res = res
            )
        }
    }

    fun activateOffer(offer: NboOffer) {
        val state = _uiState.value
        if (!state.session.isConfigured || state.activation.isActivating) return
        val cachedDetails = state.offerDetailsMap[offer.offerId]
        val name = cachedDetails?.title?.takeIf(String::isNotBlank) ?: offer.title
        _uiState.update {
            it.copy(activation = ActivationUiState(isActivating = true, activatingLabel = "Activating offer…"))
        }
        viewModelScope.launch {
            // Ensure we have exact offerValue from getNboDetails before calling activateNbo
            val details = cachedDetails
                ?: api.getNboOfferDetails(state.session, state.activeConnection, offer.offerId).getOrNull()?.data
            if (details != null) {
                _uiState.update { cur ->
                    cur.copy(offerDetailsMap = cur.offerDetailsMap + (offer.offerId to details))
                }
            }
            val fallbackPrice = details?.numericValue?.takeIf { it > 0.0 } ?: extractOfferPrice(offer)
            val res = api.activateNboOffer(state.session, state.activeConnection, offer, details)
            handleActivationResult(
                itemName = details?.title?.takeIf(String::isNotBlank) ?: name,
                fallbackPrice = fallbackPrice,
                res = res
            )
        }
    }

    private fun handleActivationResult(
        itemName: String,
        fallbackPrice: Double,
        res: Result<PackageActivateResponse>,
        refreshCatalogKind: PackageCatalogKind? = null
    ) {
        val resp = res.getOrNull()
        val outcome: ActivationResult = when {
            res.isFailure || resp == null -> ActivationResult.Error(
                title = "Activation failed",
                message = res.exceptionOrNull()?.message ?: "Could not reach Dialog to activate $itemName."
            )
            resp.success -> ActivationResult.Success(
                title = resp.cleanTitle,
                message = resp.cleanInfo.ifBlank { "$itemName has been activated on your account." },
                itemName = itemName
            )
            resp.insufficient || resp.creditExceed -> {
                val needed = resp.numericPackAmount.takeIf { it > 0.0 }
                    ?: fallbackPrice.takeIf { it > 0.0 }
                    ?: MIN_PAYMENT_AMOUNT_LKR
                val reloadAmount = maxOf(needed, MIN_PAYMENT_AMOUNT_LKR)
                ActivationResult.InsufficientBalance(
                    title = resp.cleanTitle,
                    message = resp.cleanInfo.ifBlank {
                        if (resp.creditExceed) "Your credit limit is insufficient to activate $itemName. Please make a bill payment and try again."
                        else "Insufficient balance to activate $itemName. Please reload and try again."
                    },
                    itemName = itemName,
                    requiredAmount = reloadAmount,
                    isCreditExceed = resp.creditExceed && !resp.insufficient
                )
            }
            else -> ActivationResult.Error(
                title = resp.cleanTitle,
                message = resp.cleanInfo.ifBlank { "Unable to activate $itemName right now." }
            )
        }

        _uiState.update { cur ->
            cur.copy(
                activation = ActivationUiState(isActivating = false, activatingLabel = "", result = outcome),
                metrics = api.getRecentMetrics()
            )
        }

        if (outcome is ActivationResult.Success) {
            refreshAll(isUserRefresh = false)
            val curBrowser = _uiState.value.packageBrowser
            if (refreshCatalogKind != null && curBrowser != null && curBrowser.kind == refreshCatalogKind) {
                openPackageCatalog(curBrowser.kind, curBrowser.title)
            }
        }
    }

    fun dismissActivationResult() {
        _uiState.update { it.copy(activation = ActivationUiState()) }
    }

    fun proceedToReloadFromInsufficient(amount: Double) {
        _uiState.update { it.copy(activation = ActivationUiState()) }
        openPayment(prefillAmount = amount)
    }

    fun closePayment() {
        _uiState.update { it.copy(payment = null) }
    }

    fun refreshSavedCards() {
        val state = _uiState.value
        if (!state.session.isConfigured) return
        _uiState.update { cur ->
            val p = cur.payment ?: return@update cur
            cur.copy(payment = p.copy(isLoadingCards = p.cards.isEmpty(), cardsError = null))
        }
        viewModelScope.launch {
            val res = api.listSavedCards(state.session, state.activeConnection)
            res.onSuccess { resp ->
                val list = resp.data?.cardList.orEmpty().filter { it.isUsable }
                withContext(Dispatchers.IO) {
                    cache.saveSavedCards(list)
                }
                _uiState.update { cur ->
                    val p = cur.payment ?: return@update cur.copy(metrics = api.getRecentMetrics())
                    val keepSelected = p.selectedCardInvId?.takeIf { id -> list.any { it.invId == id } }
                    val chosen = keepSelected
                        ?: list.firstOrNull { it.defaultCard && !it.isExpired }?.invId
                        ?: list.firstOrNull { !it.isExpired }?.invId
                        ?: list.firstOrNull()?.invId
                    cur.copy(
                        payment = p.copy(
                            cards = list,
                            selectedCardInvId = chosen,
                            isLoadingCards = false,
                            cardsError = null
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
            }.onFailure { err ->
                _uiState.update { cur ->
                    val p = cur.payment ?: return@update cur
                    cur.copy(
                        payment = p.copy(
                            isLoadingCards = false,
                            cardsError = if (p.cards.isEmpty()) err.message ?: "Failed to load saved cards" else null
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
            }
        }
    }

    fun togglePaymentRow(number: String) {
        _uiState.update { cur ->
            val p = cur.payment ?: return@update cur
            val updated = p.rows.map { row ->
                if (row.number == number) {
                    val nowChecked = !row.checked
                    row.copy(
                        checked = nowChecked,
                        amountText = if (!nowChecked) "" else row.amountText
                    )
                } else {
                    row
                }
            }
            cur.copy(payment = p.copy(rows = updated))
        }
    }

    fun updatePaymentRowAmount(number: String, rawInput: String) {
        val cleaned = buildString {
            var hasDot = false
            var decimals = 0
            for (ch in rawInput) {
                when {
                    ch.isDigit() -> {
                        if (!hasDot) {
                            if (length < 6) append(ch)
                        } else if (decimals < 2) {
                            append(ch)
                            decimals++
                        }
                    }
                    ch == '.' && !hasDot && isNotEmpty() -> {
                        hasDot = true
                        append(ch)
                    }
                }
            }
        }
        _uiState.update { cur ->
            val p = cur.payment ?: return@update cur
            val updated = p.rows.map { row ->
                if (row.number == number) {
                    row.copy(
                        amountText = cleaned,
                        checked = if (cleaned.isNotBlank()) true else row.checked
                    )
                } else {
                    row
                }
            }
            cur.copy(payment = p.copy(rows = updated))
        }
    }

    fun setPaymentRowPayFor(number: String, payFor: String) {
        _uiState.update { cur ->
            val p = cur.payment ?: return@update cur
            val updated = p.rows.map { row ->
                if (row.number == number) row.copy(payFor = payFor) else row
            }
            cur.copy(payment = p.copy(rows = updated))
        }
    }

    fun removeOtherPaymentRow(number: String) {
        _uiState.update { cur ->
            val p = cur.payment ?: return@update cur
            cur.copy(payment = p.copy(rows = p.rows.filterNot { it.number == number && it.isOtherNumber }))
        }
    }

    fun clearAddNumberError() {
        _uiState.update { cur ->
            val p = cur.payment ?: return@update cur
            cur.copy(payment = p.copy(addNumberError = null))
        }
    }

    fun addOtherPaymentNumber(rawInput: String, onAdded: () -> Unit) {
        val state = _uiState.value
        val p = state.payment ?: return
        val normalized = normalizeApiConn(rawInput)
        if (normalized.length < 8 || normalized.length > 10 || !normalized.all(Char::isDigit)) {
            _uiState.update { cur ->
                cur.copy(payment = cur.payment?.copy(addNumberError = "Enter a valid Dialog mobile, HBB, or TV number."))
            }
            return
        }
        if (p.rows.any { it.number == normalized }) {
            _uiState.update { cur ->
                val updatedRows = cur.payment?.rows?.map { r ->
                    if (r.number == normalized) r.copy(checked = true) else r
                }.orEmpty()
                cur.copy(
                    payment = cur.payment?.copy(
                        rows = updatedRows,
                        addNumberError = "This number is already in your list (selected it for you)."
                    )
                )
            }
            return
        }

        _uiState.update { cur ->
            cur.copy(payment = cur.payment?.copy(isValidatingNumber = true, addNumberError = null))
        }

        viewModelScope.launch {
            val res = api.getNumberDetails(state.session, state.activeConnection, normalized)
            res.onSuccess { resp ->
                val details = resp.data
                if (!resp.success || details == null) {
                    _uiState.update { cur ->
                        cur.copy(
                            payment = cur.payment?.copy(
                                isValidatingNumber = false,
                                addNumberError = resp.bestError ?: "Could not verify Dialog number."
                            ),
                            metrics = api.getRecentMetrics()
                        )
                    }
                    return@onSuccess
                }
                val newRow = PaymentRowItem(
                    number = normalized,
                    displayName = "Other Dialog ${details.lob.lowercase().replaceFirstChar(Char::titlecase)}",
                    lob = details.lob.ifBlank { "MOBILE" },
                    connType = details.connType.ifBlank { "PREPAID" },
                    isHybrid = details.hybrid,
                    payFor = if (details.hybrid || details.connType.equals("POSTPAID", ignoreCase = true)) "monthly" else "topup",
                    isOtherNumber = true,
                    checked = true,
                    amountText = ""
                )
                _uiState.update { cur ->
                    val pay = cur.payment ?: return@update cur
                    cur.copy(
                        payment = pay.copy(
                            rows = pay.rows + newRow,
                            isValidatingNumber = false,
                            addNumberError = null
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
                onAdded()
            }.onFailure { err ->
                _uiState.update { cur ->
                    cur.copy(
                        payment = cur.payment?.copy(
                            isValidatingNumber = false,
                            addNumberError = err.message ?: "Failed to verify number."
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
            }
        }
    }

    fun selectPaymentCard(invId: String) {
        _uiState.update { cur ->
            val p = cur.payment ?: return@update cur
            cur.copy(payment = p.copy(selectedCardInvId = invId))
        }
    }

    fun dismissPaymentOutcome() {
        _uiState.update { cur ->
            val p = cur.payment ?: return@update cur
            cur.copy(payment = p.copy(outcome = null))
        }
    }

    fun submitQuickPay() {
        val state = _uiState.value
        val pay = state.payment ?: return
        val card = pay.selectedCard ?: return
        val selectedRows = pay.checkedRows
        if (!pay.canQuickPay || selectedRows.isEmpty()) return

        val bulkItems = selectedRows.map { row ->
            BulkPayItem(
                accNo = row.number,
                lob = row.lob,
                amount = row.numericAmount,
                connTypeSnake = row.connType,
                connType = row.connType,
                payFor = row.payFor,
                otherNumber = if (row.isOtherNumber) "yes" else "no",
                hybrid = row.isHybrid,
                isHybrid = row.isHybrid
            )
        }
        val totalFormatted = String.format(Locale.US, "Rs. %,.2f", pay.totalAmount)
        val cardLabel = "${card.brandLabel} ${card.maskedShort}"

        _uiState.update { cur ->
            cur.copy(
                payment = cur.payment?.copy(
                    isPaying = true,
                    payingStage = "Preparing payment…",
                    outcome = null
                )
            )
        }

        viewModelScope.launch {
            // Step 1: Initiate OCP payment order (RSA-4096 encrypted request_count)
            val confRes = api.initiateOcpPayment(state.session, state.activeConnection, bulkItems)
            val payConf = confRes.getOrNull()
            if (confRes.isFailure || payConf == null || !payConf.success || payConf.trnId.isBlank()) {
                val msg = payConf?.bestError
                    ?: confRes.exceptionOrNull()?.message
                    ?: "Could not initialize payment session."
                _uiState.update { cur ->
                    cur.copy(
                        payment = cur.payment?.copy(
                            isPaying = false,
                            payingStage = "",
                            outcome = PaymentOutcome.Failure("Payment couldn't start", msg)
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
                return@launch
            }

            // Step 2: Execute tokenized saved-card charge via /scapp/ocp/doPay
            _uiState.update { cur ->
                cur.copy(payment = cur.payment?.copy(payingStage = "Authorizing $cardLabel…"))
            }
            val doPayRes = api.executeOcpDoPay(state.session, state.activeConnection, card.invId, payConf)
            val doPay = doPayRes.getOrNull()
            if (doPayRes.isFailure || doPay == null || !doPay.success) {
                val msg = doPay?.bestError
                    ?: doPayRes.exceptionOrNull()?.message
                    ?: "Your card was declined or could not be charged."
                _uiState.update { cur ->
                    cur.copy(
                        payment = cur.payment?.copy(
                            isPaying = false,
                            payingStage = "",
                            outcome = PaymentOutcome.Failure("Payment declined", msg)
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
                return@launch
            }

            // Optional 3DS challenge flow
            if (doPay.openValidatePage && !doPay.url.isNullOrBlank()) {
                _uiState.update { cur ->
                    cur.copy(
                        payment = cur.payment?.copy(
                            isPaying = false,
                            payingStage = "",
                            outcome = PaymentOutcome.Requires3ds(
                                url = doPay.url,
                                trnId = doPay.trnId?.takeIf(String::isNotBlank) ?: payConf.trnId,
                                amountDisplay = totalFormatted
                            )
                        ),
                        metrics = api.getRecentMetrics()
                    )
                }
                return@launch
            }

            // Step 3: Verify final card payment status
            verifyPaymentStatusInternal(state.session, state.activeConnection, payConf.trnId, totalFormatted, cardLabel)
        }
    }

    fun complete3dsVerification(trnId: String, amountDisplay: String) {
        val state = _uiState.value
        val pay = state.payment ?: return
        val card = pay.selectedCard
        val cardLabel = card?.let { "${it.brandLabel} ${it.maskedShort}" } ?: "Saved Card"
        val rowCount = pay.checkedRows.size
        _uiState.update { cur ->
            cur.copy(
                payment = cur.payment?.copy(
                    isPaying = true,
                    payingStage = "Verifying bank OTP status…",
                    outcome = null
                )
            )
        }
        viewModelScope.launch {
            // Matches MyDialog's _paymentTimeout before polling getCardPaymentStatus after mobile/close
            val waitMs = if (rowCount >= 5) rowCount * 1000L else 1000L
            delay(waitMs)
            verifyPaymentStatusInternal(state.session, state.activeConnection, trnId, amountDisplay, cardLabel)
        }
    }

    private suspend fun verifyPaymentStatusInternal(
        session: DialogSession,
        connection: ManagedConnection?,
        trnId: String,
        fallbackAmount: String,
        cardLabel: String
    ) {
        _uiState.update { cur ->
            cur.copy(payment = cur.payment?.copy(payingStage = "Confirming payment receipt…"))
        }
        val statusRes = api.getCardPaymentStatus(session, connection, trnId)
        val status = statusRes.getOrNull()
        val payStatusCode = status?.payStatus?.trim().orEmpty()
        val isApprovedStatus = payStatusCode.isBlank() ||
            payStatusCode == "0" ||
            payStatusCode == "00" ||
            payStatusCode == "10"
        if (statusRes.isFailure || status == null || !status.success || !isApprovedStatus) {
            val msg = status?.bestError
                ?: statusRes.exceptionOrNull()?.message
                ?: "Payment was not completed or failed bank verification."
            _uiState.update { cur ->
                cur.copy(
                    payment = cur.payment?.copy(
                        isPaying = false,
                        payingStage = "",
                        outcome = PaymentOutcome.Failure("Payment failed", msg)
                    ),
                    metrics = api.getRecentMetrics()
                )
            }
            return
        }

        _uiState.update { cur ->
            val p = cur.payment ?: return@update cur
            // Reset entered amounts after a successful payment so user won't accidentally pay twice
            val resetRows = p.rows.map { it.copy(amountText = "") }
            cur.copy(
                payment = p.copy(
                    rows = resetRows,
                    isPaying = false,
                    payingStage = "",
                    outcome = PaymentOutcome.Success(
                        amountDisplay = status.amount.ifBlank { fallbackAmount },
                        paidMethod = status.paidMethod.ifBlank { cardLabel },
                        cardLabel = cardLabel,
                        transactionId = status.trnIdText.ifBlank { trnId },
                        entries = status.stsdata
                    )
                ),
                metrics = api.getRecentMetrics()
            )
        }

        // Refresh Home balance in background so the updated balance reflects immediately
        refreshAll(isUserRefresh = false)
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun refreshAll(isUserRefresh: Boolean = true) {
        val session = _uiState.value.session
        if (!session.isConfigured) return

        viewModelScope.launch {
            val hasDataAlready = _uiState.value.usageInfo != null || _uiState.value.dataDetails.isNotEmpty()
            _uiState.update {
                it.copy(
                    isLoadingDashboard = !isUserRefresh && !hasDataAlready,
                    isRefreshing = isUserRefresh,
                    isBackgroundSyncing = !isUserRefresh && hasDataAlready,
                    errorMessage = null
                )
            }
            try {
                // 0. If session only has refresh credentials (or blank JWT/conn), mint a fresh JWT first
                var sessionToUse = session
                if ((sessionToUse.jwt.isBlank() || sessionToUse.conn.isBlank()) && sessionToUse.hasRefreshCredentials) {
                    val refreshed = api.refreshAccessToken(sessionToUse).getOrThrow()
                    sessionToUse = refreshed
                }

                // 1. Fetch connections list + unread count in parallel
                val (conns, unread) = coroutineScope {
                    val connsDef = async { api.getManageList(sessionToUse) }
                    val unreadDef = async { api.getUnreadCount(sessionToUse) }
                    val list = connsDef.await().getOrNull()?.data.orEmpty()
                    val count = unreadDef.await().getOrNull()?.data?.total ?: _uiState.value.unreadCount
                    list to count
                }

                // Re-read latest session in case an API call triggered automatic JWT renewal
                val latestSession = store.loadSession().takeIf { it.isConfigured } ?: sessionToUse

                val effectiveConns = conns.ifEmpty { _uiState.value.connections }
                val currentActive = _uiState.value.activeConnection
                val primaryConn = effectiveConns.find { it.primaryNumber }
                val chosenConn = when {
                    currentActive != null -> effectiveConns.find { it.connRef == currentActive.connRef } ?: currentActive
                    primaryConn != null -> primaryConn
                    effectiveConns.isNotEmpty() -> effectiveConns.find { it.connRef == latestSession.conn } ?: effectiveConns.first()
                    else -> ManagedConnection(
                        connRef = latestSession.conn,
                        connType = latestSession.connType,
                        lob = latestSession.lob,
                        nic = latestSession.nic,
                        nickName = "",
                        primaryNumber = true,
                        isHybrid = latestSession.isHybrid
                    )
                }

                // Persist detected primary connection into session store if it changed
                var activeSession = latestSession
                if (primaryConn != null && primaryConn.connRef.isNotBlank() && latestSession.conn != primaryConn.connRef) {
                    activeSession = latestSession.copy(
                        conn = primaryConn.connRef,
                        lob = primaryConn.lob.ifBlank { latestSession.lob },
                        connType = primaryConn.connType.ifBlank { latestSession.connType },
                        nic = primaryConn.nic.ifBlank { latestSession.nic },
                        isHybrid = primaryConn.effectiveHybrid
                    )
                    store.saveSession(activeSession)
                }

                val connListToStore = effectiveConns.ifEmpty { listOf(chosenConn) }
                if (chosenConn.connRef.isNotBlank()) {
                    WidgetPrefs.setActiveConnRef(appContext, chosenConn.connRef)
                }
                _uiState.update {
                    it.copy(
                        session = activeSession,
                        jwtMeta = SessionParser.decodeJwt(activeSession.jwt),
                        connections = connListToStore,
                        activeConnection = chosenConn,
                        unreadCount = unread
                    )
                }

                withContext(Dispatchers.IO) {
                    cache.saveGlobalMeta(
                        GlobalMetaCache(
                            connections = connListToStore,
                            unreadCount = unread,
                            notificationGroups = _uiState.value.notificationGroups,
                            savedAtMs = System.currentTimeMillis()
                        )
                    )
                }

                // 2. Fetch dashboard payloads for active connection in parallel
                loadConnectionDashboard(activeSession, chosenConn)

                // 3. Background prefetch notifications so Inbox tab opens instantaneously
                launch { loadNotificationsInternal(activeSession, connListToStore) }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoadingDashboard = false,
                        isRefreshing = false,
                        isBackgroundSyncing = false,
                        errorMessage = if (it.usageInfo == null) t.message ?: "Failed to load Dialog data" else null,
                        metrics = api.getRecentMetrics()
                    )
                }
            }
        }
    }

    fun selectConnection(connection: ManagedConnection) {
        val session = _uiState.value.session
        if (!session.isConfigured) return
        if (_uiState.value.activeConnection?.connRef == connection.connRef && _uiState.value.usageInfo != null) {
            return
        }

        // Stale-while-revalidate: hydrate cached snapshot for this connection instantaneously!
        val cachedDash = cache.loadDashboard(connection.connRef)
        val hasCache = cachedDash != null && (cachedDash.usageInfo != null || cachedDash.dataDetails.isNotEmpty() || cachedDash.billData != null)
        if (connection.connRef.isNotBlank()) {
            WidgetPrefs.setActiveConnRef(appContext, connection.connRef)
            DialogWidgetUpdater.updateAll(appContext)
        }

        dashboardJob?.cancel()
        dashboardJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeConnection = connection,
                    connDetails = cachedDash?.connDetails,
                    usageInfo = cachedDash?.usageInfo,
                    dataDetails = cachedDash?.dataDetails.orEmpty(),
                    billData = cachedDash?.billData,
                    offers = cachedDash?.offers.orEmpty(),
                    offersCountdownMs = cachedDash?.offersCountdownMs ?: 0L,
                    banners = cachedDash?.banners.orEmpty(),
                    services = cachedDash?.services.orEmpty(),
                    recommendedPackages = cachedDash?.recommendedPackages.orEmpty(),
                    videoQualitySdActive = cachedDash?.videoQualitySdActive,
                    isTogglingVideoQuality = false,
                    videoQualityError = null,
                    lastUpdatedMs = cachedDash?.savedAtMs ?: it.lastUpdatedMs,
                    isLoadingDashboard = !hasCache,
                    isBackgroundSyncing = hasCache,
                    errorMessage = null
                )
            }
            loadConnectionDashboard(session, connection)
        }
    }

    fun refreshNotifications() {
        val state = _uiState.value
        if (!state.session.isConfigured) return
        viewModelScope.launch {
            loadNotificationsInternal(state.session, state.connections)
        }
    }

    fun markNotificationsRead(ids: List<String>) {
        val state = _uiState.value
        if (!state.session.isConfigured) return
        val targetSet = ids.map { it.trim() }.filter(String::isNotBlank).toSet()
        if (targetSet.isEmpty()) return

        val updatedGroups = state.notificationGroups.map { g ->
            g.copy(
                notification = g.notification.map { n ->
                    if (n.id in targetSet) n.copy(isRead = true) else n
                }
            )
        }
        val localUnread = updatedGroups.sumOf { g -> g.notification.count { !it.isRead } }
        _uiState.update {
            it.copy(
                notificationGroups = updatedGroups,
                unreadCount = minOf(it.unreadCount, localUnread),
                isMutatingNotifications = true
            )
        }

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                cache.saveGlobalMeta(
                    GlobalMetaCache(
                        connections = state.connections,
                        unreadCount = _uiState.value.unreadCount,
                        notificationGroups = updatedGroups,
                        savedAtMs = System.currentTimeMillis()
                    )
                )
            }
            api.markNotificationsRead(state.session, targetSet.toList())
            val unreadRes = api.getUnreadCount(state.session)
            val serverUnread = unreadRes.getOrNull()?.data?.total
            val finalUnread = serverUnread ?: localUnread
            withContext(Dispatchers.IO) {
                cache.saveGlobalMeta(
                    GlobalMetaCache(
                        connections = _uiState.value.connections,
                        unreadCount = finalUnread,
                        notificationGroups = _uiState.value.notificationGroups,
                        savedAtMs = System.currentTimeMillis()
                    )
                )
            }
            _uiState.update {
                it.copy(
                    unreadCount = finalUnread,
                    isMutatingNotifications = false,
                    metrics = api.getRecentMetrics()
                )
            }
        }
    }

    fun markAllNotificationsRead() {
        val allIds = _uiState.value.notificationGroups
            .flatMap { it.notification }
            .map { it.id }
            .filter(String::isNotBlank)
            .distinct()
        if (allIds.isEmpty()) return
        markNotificationsRead(allIds)
    }

    fun deleteNotifications(ids: List<String>) {
        val state = _uiState.value
        if (!state.session.isConfigured) return
        val targetSet = ids.map { it.trim() }.filter(String::isNotBlank).toSet()
        if (targetSet.isEmpty()) return

        val updatedGroups = state.notificationGroups.mapNotNull { g ->
            val kept = g.notification.filterNot { it.id in targetSet }
            if (kept.isEmpty()) null else g.copy(notification = kept)
        }
        val localUnread = updatedGroups.sumOf { g -> g.notification.count { !it.isRead } }
        _uiState.update {
            it.copy(
                notificationGroups = updatedGroups,
                unreadCount = minOf(it.unreadCount, localUnread),
                isMutatingNotifications = true
            )
        }

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                cache.saveGlobalMeta(
                    GlobalMetaCache(
                        connections = state.connections,
                        unreadCount = _uiState.value.unreadCount,
                        notificationGroups = updatedGroups,
                        savedAtMs = System.currentTimeMillis()
                    )
                )
            }
            api.deleteNotifications(state.session, targetSet.toList())
            loadNotificationsInternal(state.session, _uiState.value.connections)
            _uiState.update {
                it.copy(
                    isMutatingNotifications = false,
                    metrics = api.getRecentMetrics()
                )
            }
        }
    }

    fun deleteAllNotifications() {
        val allIds = _uiState.value.notificationGroups
            .flatMap { it.notification }
            .map { it.id }
            .filter(String::isNotBlank)
            .distinct()
        if (allIds.isEmpty()) return
        deleteNotifications(allIds)
    }

    private suspend fun loadConnectionDashboard(session: DialogSession, conn: ManagedConnection) {
        coroutineScope {
            val usageDef = async { api.getUsageInfo(session, conn) }
            val dataDetailDef = async { api.getDataUsageInfo(session, conn) }
            val connDetailsDef = async { api.getConnDetails(session, conn) }
            val offersDef = async { api.getOffers(session, conn) }
            val bannersDef = async { api.getDashboardBanners(session, conn) }
            val servicesDef = async { api.getOtherServices(session, conn, "allPackage") }
            val recommendedDef = async { api.getRecommendedPackages(session, conn) }

            val usageRes = usageDef.await()
            val detailRes = dataDetailDef.await()
            val connDetRes = connDetailsDef.await()
            val offersRes = offersDef.await()
            val bannersRes = bannersDef.await()
            val servicesRes = servicesDef.await()
            val recommendedRes = recommendedDef.await()

            val connDet = connDetRes.getOrNull()?.data
            val usageData = usageRes.getOrNull()?.data
            val shouldFetchBill = conn.connType.equals("POSTPAID", ignoreCase = true) ||
                conn.effectiveHybrid ||
                connDet?.type.equals("POSTPAID", ignoreCase = true)
            val isVideoQualityVisible = usageData?.tabViews?.any {
                it.key.equals("data", ignoreCase = true) && it.is5GVisible
            } == true

            val billDef = if (shouldFetchBill) {
                async {
                    api.getBill(
                        session = session,
                        connection = conn,
                        subCat = connDet?.subCategory ?: "REGULAR",
                        brcode = connDet?.billRunCode ?: "BR01"
                    )
                }
            } else null

            val fiveGDef = if (isVideoQualityVisible) {
                async { api.getFiveGStatus(session, conn) }
            } else null

            val billData = billDef?.await()?.getOrNull()?.data
            val videoQualitySd = if (isVideoQualityVisible) {
                fiveGDef?.await()?.getOrNull()?.resolvedSdActive
            } else {
                null
            }

            val detailGroups = detailRes.getOrNull()?.data?.detailData.orEmpty()
            val offersData = offersRes.getOrNull()?.data
            val offerList = (offersData?.allOffers?.ifEmpty { offersData.latestOffers }).orEmpty()
            val bannerList = bannersRes.getOrNull()?.config?.dataList.orEmpty()
            val serviceList = servicesRes.getOrNull()?.config?.dataList.orEmpty()
            val recommendedList = recommendedRes.getOrNull()?.config?.dataList
                .orEmpty()
                .filter { it.amount.isNotBlank() || !it.packName.isNullOrBlank() }

            val anyFreshSuccess = usageData != null || detailGroups.isNotEmpty() || connDet != null || billData != null
            val nowMs = System.currentTimeMillis()

            if (anyFreshSuccess && conn.connRef.isNotBlank()) {
                val snapshot = ConnectionDashboardCache(
                    connRef = conn.connRef,
                    connDetails = connDet ?: _uiState.value.connDetails,
                    usageInfo = usageData ?: _uiState.value.usageInfo,
                    dataDetails = detailGroups.ifEmpty { if (detailRes.isSuccess) emptyList() else _uiState.value.dataDetails },
                    billData = billData ?: if (shouldFetchBill) _uiState.value.billData else null,
                    offers = offerList.ifEmpty { if (offersRes.isSuccess) emptyList() else _uiState.value.offers },
                    offersCountdownMs = offersData?.time ?: _uiState.value.offersCountdownMs,
                    banners = bannerList.ifEmpty { _uiState.value.banners },
                    services = serviceList.ifEmpty { _uiState.value.services },
                    recommendedPackages = recommendedList.ifEmpty { if (recommendedRes.isSuccess) emptyList() else _uiState.value.recommendedPackages },
                    videoQualitySdActive = if (isVideoQualityVisible) (videoQualitySd ?: _uiState.value.videoQualitySdActive) else null,
                    savedAtMs = nowMs
                )
                withContext(Dispatchers.IO) {
                    cache.saveDashboard(snapshot)
                }
                DialogWidgetUpdater.updateAll(appContext)

                // Warm Coil's persistent disk/memory cache for banners, offers, and service icons
                prefetchUrls(
                    buildList {
                        snapshot.offers.mapNotNull { it.image.takeIf(String::isNotBlank) }
                            .forEach { add(enhanceOfferImageUrl(it)) }
                        snapshot.banners.mapNotNull { it.imgUrl.takeIf(String::isNotBlank) }
                            .forEach(::add)
                        snapshot.services.mapNotNull { it.icoUrl.takeIf(String::isNotBlank) }
                            .forEach(::add)
                    }
                )
            }

            val err = if (!anyFreshSuccess && _uiState.value.usageInfo == null) {
                usageRes.exceptionOrNull()?.message
                    ?: "Could not fetch account data. Your JWT token may have expired."
            } else {
                null
            }

            _uiState.update { cur ->
                // Ignore stale responses if the user already switched to another connection
                if (cur.activeConnection?.connRef != conn.connRef && cur.activeConnection != null) {
                    return@update cur.copy(metrics = api.getRecentMetrics())
                }
                cur.copy(
                    connDetails = connDet ?: cur.connDetails,
                    usageInfo = usageData ?: cur.usageInfo,
                    dataDetails = if (detailRes.isSuccess) detailGroups else cur.dataDetails,
                    billData = if (shouldFetchBill) (billData ?: cur.billData) else null,
                    offers = if (offersRes.isSuccess) offerList else cur.offers,
                    offersCountdownMs = offersData?.time ?: cur.offersCountdownMs,
                    banners = bannerList.ifEmpty { cur.banners },
                    services = serviceList.ifEmpty { cur.services },
                    recommendedPackages = if (recommendedRes.isSuccess) recommendedList else cur.recommendedPackages,
                    videoQualitySdActive = if (isVideoQualityVisible) (videoQualitySd ?: cur.videoQualitySdActive) else null,
                    isLoadingDashboard = false,
                    isRefreshing = false,
                    isBackgroundSyncing = false,
                    errorMessage = err,
                    lastUpdatedMs = if (anyFreshSuccess) nowMs else cur.lastUpdatedMs,
                    metrics = api.getRecentMetrics()
                )
            }
        }
    }

    private suspend fun loadNotificationsInternal(
        session: DialogSession,
        connections: List<ManagedConnection>
    ) {
        val hadGroups = _uiState.value.notificationGroups.isNotEmpty()
        _uiState.update { it.copy(isLoadingNotifications = !hadGroups) }
        val res = api.getNotifications(session, connections)
        val unreadRes = api.getUnreadCount(session)
        val newGroups = res.getOrNull()?.data ?: _uiState.value.notificationGroups
        val localUnread = newGroups.sumOf { g -> g.notification.count { !it.isRead } }
        val apiUnread = unreadRes.getOrNull()?.data?.total
        val newUnread = when {
            apiUnread != null && apiUnread > 0 -> apiUnread
            localUnread > 0 -> localUnread
            else -> apiUnread ?: 0
        }
        withContext(Dispatchers.IO) {
            cache.saveGlobalMeta(
                GlobalMetaCache(
                    connections = connections,
                    unreadCount = newUnread,
                    notificationGroups = newGroups,
                    savedAtMs = System.currentTimeMillis()
                )
            )
        }
        _uiState.update {
            it.copy(
                notificationGroups = newGroups,
                unreadCount = newUnread,
                isLoadingNotifications = false,
                metrics = api.getRecentMetrics()
            )
        }
    }

    private fun prefetchUrls(urls: List<String>) {
        if (urls.isEmpty()) return
        runCatching {
            val loader = SingletonImageLoader.get(appContext)
            // Warm disk cache only so off-screen images don't inflate live RAM
            urls.distinct().take(10).forEach { url ->
                loader.enqueue(
                    ImageRequest.Builder(appContext)
                        .data(url)
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .build()
                )
            }
        }
    }
}
