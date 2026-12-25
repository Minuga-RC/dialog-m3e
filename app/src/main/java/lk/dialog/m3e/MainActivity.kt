package lk.dialog.m3e

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import lk.dialog.m3e.data.AppUpdateInfo
import lk.dialog.m3e.ui.ActivationResult
import lk.dialog.m3e.ui.ActivationUiState
import lk.dialog.m3e.ui.DialogViewModel
import lk.dialog.m3e.ui.screens.ConnectionsAndSettingsScreen
import lk.dialog.m3e.ui.screens.HomeScreen
import lk.dialog.m3e.ui.screens.NotificationsScreen
import lk.dialog.m3e.ui.screens.OffersScreen
import lk.dialog.m3e.ui.screens.PackagesScreen
import lk.dialog.m3e.ui.screens.PaymentScreen
import lk.dialog.m3e.ui.screens.SessionSetupScreen
import lk.dialog.m3e.ui.screens.TransactionsScreen
import lk.dialog.m3e.ui.screens.UsageHistoryScreen
import lk.dialog.m3e.ui.theme.AnimatedHomeNavIcon
import lk.dialog.m3e.ui.theme.AnimatedNotificationsNavIcon
import lk.dialog.m3e.ui.theme.AnimatedOffersNavIcon
import lk.dialog.m3e.ui.theme.DialogM3ETheme
import lk.dialog.m3e.ui.theme.ExpressiveButtonGroupRow
import lk.dialog.m3e.ui.theme.PredictiveBackContainer
import lk.dialog.m3e.ui.theme.rememberDialogHaptics
import lk.dialog.m3e.widget.DialogWidgetActions
import lk.dialog.m3e.widget.WidgetDataHelper
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

private data class WidgetLaunchRequest(
    val id: Long,
    val connRef: String?,
    val action: String?,
    val offerId: String? = null
)

class MainActivity : ComponentActivity() {
    private val pendingWidgetLaunch = mutableStateOf<WidgetLaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureWidgetIntent(intent)
        setContent {
            DialogM3EApp(
                widgetLaunch = pendingWidgetLaunch.value,
                onConsumeWidgetLaunch = { pendingWidgetLaunch.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureWidgetIntent(intent)
    }

    private fun captureWidgetIntent(intent: Intent?) {
        val isQsTilePrefs = intent?.action == android.service.quicksettings.TileService.ACTION_QS_TILE_PREFERENCES
        val connRef = intent?.getStringExtra(DialogWidgetActions.EXTRA_CONN_REF)
            ?: if (isQsTilePrefs) WidgetDataHelper.resolveQsTileConnection(applicationContext).first.takeIf(String::isNotBlank) else null
        val action = intent?.getStringExtra(DialogWidgetActions.EXTRA_LAUNCH_ACTION)
            ?: if (isQsTilePrefs) DialogWidgetActions.LAUNCH_DATA_DRAWER else null
        val offerId = intent?.getStringExtra(DialogWidgetActions.EXTRA_OFFER_ID)
        if (!connRef.isNullOrBlank() || !action.isNullOrBlank() || !offerId.isNullOrBlank()) {
            pendingWidgetLaunch.value = WidgetLaunchRequest(
                id = System.nanoTime(),
                connRef = connRef,
                action = action,
                offerId = offerId
            )
            intent?.removeExtra(DialogWidgetActions.EXTRA_CONN_REF)
            intent?.removeExtra(DialogWidgetActions.EXTRA_LAUNCH_ACTION)
            intent?.removeExtra(DialogWidgetActions.EXTRA_OFFER_ID)
        }
    }
}

private enum class MainNavTab(val index: Int, val label: String) {
    HOME(0, "Home"),
    OFFERS(1, "Offers"),
    NOTIFICATIONS(2, "Notifications")
}

private val MAIN_TABS = MainNavTab.entries

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DialogM3EApp(
    widgetLaunch: WidgetLaunchRequest?,
    onConsumeWidgetLaunch: () -> Unit,
    vm: DialogViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val haptics = rememberDialogHaptics()
    var currentTab by rememberSaveable { mutableIntStateOf(0) }
    val tabBackStack = remember { mutableStateListOf<Int>() }
    var skipNextTabTransition by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var selectedHomeQuotaKey by rememberSaveable { mutableStateOf("data") }
    var pendingOpenDataDrawer by rememberSaveable { mutableStateOf(false) }
    var pendingOfferIdToOpen by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(currentTab) {
        skipNextTabTransition = false
    }

    fun switchTab(target: Int, recordHistory: Boolean = true) {
        val clamped = target.coerceIn(0, MAIN_TABS.lastIndex)
        skipNextTabTransition = false
        if (clamped == MainNavTab.HOME.index) {
            // Returning to Home resets the tab stack so Back on Home smoothly exits to launcher
            tabBackStack.clear()
            currentTab = MainNavTab.HOME.index
        } else if (clamped != currentTab) {
            if (recordHistory) {
                if (tabBackStack.lastOrNull() != currentTab) {
                    tabBackStack.add(currentTab)
                    while (tabBackStack.size > 12) {
                        tabBackStack.removeAt(0)
                    }
                }
            }
            currentTab = clamped
        }
        showSettings = false
    }

    fun popTabBack(fromDragCommit: Boolean = false) {
        val prev = if (tabBackStack.isNotEmpty()) {
            tabBackStack.removeAt(tabBackStack.lastIndex)
        } else {
            MainNavTab.HOME.index
        }
        val target = prev.coerceIn(0, MAIN_TABS.lastIndex)
        if (target == MainNavTab.HOME.index) {
            tabBackStack.clear()
        }
        skipNextTabTransition = fromDragCommit
        currentTab = target
    }

    LaunchedEffect(widgetLaunch?.id) {
        if (widgetLaunch != null) {
            vm.handleWidgetLaunch(widgetLaunch.connRef, widgetLaunch.action)
            when (widgetLaunch.action) {
                DialogWidgetActions.LAUNCH_OFFERS -> {
                    pendingOfferIdToOpen = widgetLaunch.offerId
                    switchTab(MainNavTab.OFFERS.index)
                }
                DialogWidgetActions.LAUNCH_DATA -> {
                    selectedHomeQuotaKey = "data"
                    switchTab(MainNavTab.HOME.index)
                }
                DialogWidgetActions.LAUNCH_DATA_DRAWER -> {
                    selectedHomeQuotaKey = "data"
                    pendingOpenDataDrawer = true
                    switchTab(MainNavTab.HOME.index)
                }
                DialogWidgetActions.LAUNCH_VOICE -> {
                    selectedHomeQuotaKey = "voice"
                    switchTab(MainNavTab.HOME.index)
                }
                DialogWidgetActions.LAUNCH_SMS -> {
                    selectedHomeQuotaKey = "sms"
                    switchTab(MainNavTab.HOME.index)
                }
                DialogWidgetActions.LAUNCH_OPEN -> {
                    switchTab(MainNavTab.HOME.index)
                }
            }
            onConsumeWidgetLaunch()
        }
    }

    DialogM3ETheme(preferences = state.preferences) {
        val activePackageBrowser = state.packageBrowser
        val activeUsageReport = state.usageReport
        val activeTransactions = state.transactions
        val activePayment = state.payment
        val hasOverlayScreen = activePayment != null ||
            activePackageBrowser != null ||
            activeUsageReport != null ||
            activeTransactions != null

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // 1. Base Main Tabs Layer (kept mounted beneath overlays so Predictive Back reveals it cleanly!)
                if (state.session.isConfigured) {
                    // Only intercept Back on non-Home tabs; on Home, let Android run native Predictive Back-to-Home!
                    val canPopTab = !state.showSessionSetup && !showSettings && !hasOverlayScreen &&
                        currentTab != MainNavTab.HOME.index

                    val renderTabScreen: @Composable (Int) -> Unit = { tab ->
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                            contentColor = MaterialTheme.colorScheme.onBackground
                        ) {
                            when (tab) {
                                MainNavTab.HOME.index -> HomeScreen(
                                    state = state,
                                    selectedQuotaKey = selectedHomeQuotaKey,
                                    onSelectQuotaKey = { selectedHomeQuotaKey = it },
                                    pendingOpenDataDrawer = pendingOpenDataDrawer,
                                    onConsumePendingDataDrawer = { pendingOpenDataDrawer = false },
                                    onRefresh = { vm.refreshAll(isUserRefresh = true) },
                                    onSelectConnection = { conn ->
                                        selectedHomeQuotaKey = "data"
                                        vm.selectConnection(conn)
                                    },
                                    onOpenOffers = { switchTab(MainNavTab.OFFERS.index) },
                                    onOpenInbox = { switchTab(MainNavTab.NOTIFICATIONS.index) },
                                    onOpenPackageTile = vm::openPackageCatalog,
                                    onOpenUsageReport = { t -> vm.openUsageReport(t, "daily") },
                                    onOpenTransactions = { vm.openTransactions("credit") },
                                    onOpenReload = { vm.openPayment() },
                                    onActivateRecommended = vm::activateRecommendedPack,
                                    onLoadOfferDetails = vm::loadOfferDetails,
                                    onActivateOffer = vm::activateOffer,
                                    onToggleVideoQuality = vm::toggleVideoQuality,
                                    onDismissVideoQualityError = vm::dismissVideoQualityError
                                )
                                MainNavTab.OFFERS.index -> OffersScreen(
                                    state = state,
                                    onRefresh = { vm.refreshAll(isUserRefresh = true) },
                                    onLoadOfferDetails = vm::loadOfferDetails,
                                    onActivateOffer = vm::activateOffer,
                                    pendingOfferIdToOpen = pendingOfferIdToOpen,
                                    onConsumePendingOffer = { pendingOfferIdToOpen = null }
                                )
                                else -> NotificationsScreen(
                                    state = state,
                                    onRefresh = vm::refreshNotifications,
                                    onMarkRead = vm::markNotificationsRead,
                                    onMarkAllRead = vm::markAllNotificationsRead,
                                    onDeleteNotifications = vm::deleteNotifications,
                                    onDeleteAll = vm::deleteAllNotifications
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        PredictiveBackContainer(
                            enabled = canPopTab,
                            showBackdropScrim = true,
                            resetOnBack = true,
                            peekContent = {
                                val prevTab = tabBackStack.lastOrNull() ?: MainNavTab.HOME.index
                                renderTabScreen(prevTab)
                            },
                            onDragCommitBack = {
                                haptics.tick()
                                popTabBack(fromDragCommit = true)
                            },
                            onBack = {
                                haptics.tick()
                                popTabBack(fromDragCommit = false)
                            }
                        ) {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    if (skipNextTabTransition) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        val forward = targetState >= initialState
                                        val slideSpec = spring<androidx.compose.ui.unit.IntOffset>(
                                            dampingRatio = 0.82f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                        val enter = slideInHorizontally(slideSpec) { w ->
                                            if (forward) (w * 0.18f).toInt() else -(w * 0.18f).toInt()
                                        } + fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))
                                        val exit = slideOutHorizontally(slideSpec) { w ->
                                            if (forward) -(w * 0.14f).toInt() else (w * 0.14f).toInt()
                                        } + fadeOut(tween(170)) + scaleOut(targetScale = 0.96f, animationSpec = tween(220))
                                        enter togetherWith exit
                                    }
                                },
                                label = "main_tab_content",
                                modifier = Modifier.fillMaxSize()
                            ) { tab ->
                                renderTabScreen(tab)
                            }
                        }

                        // 2. Settings Screen Layer underneath the persistent Floating Dock (with Predictive Back!)
                        AnimatedVisibility(
                            visible = showSettings && !hasOverlayScreen,
                            enter = fadeIn(tween(240)) +
                                scaleIn(
                                    initialScale = 0.94f,
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f)
                                ) +
                                slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                                    initialOffsetY = { (it * 0.05f).toInt() }
                                ),
                            exit = fadeOut(tween(190)) +
                                scaleOut(targetScale = 0.94f, animationSpec = tween(210)) +
                                slideOutVertically(
                                    animationSpec = tween(210),
                                    targetOffsetY = { (it * 0.05f).toInt() }
                                ),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            PredictiveBackContainer(
                                enabled = !state.showSessionSetup && !hasOverlayScreen,
                                onBack = {
                                    haptics.tick()
                                    showSettings = false
                                }
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.background,
                                    contentColor = MaterialTheme.colorScheme.onBackground
                                ) {
                                    ConnectionsAndSettingsScreen(
                                        state = state,
                                        onSetTheme = vm::setThemePreference,
                                        onSetDynamicColor = vm::setUseDynamicColor,
                                        onSetHideAds = vm::setHideAds,
                                        onSetRequirePaymentAuth = vm::setRequirePaymentAuth,
                                        onSetBlurPersonalInfo = vm::setBlurPersonalInfo,
                                        onRefreshCacheSize = vm::refreshCacheSize,
                                        onClearCache = vm::clearCache,
                                        onRefreshTokenNow = vm::refreshSessionTokenNow,
                                        onEditSession = vm::openSessionEditor,
                                        onSignOut = {
                                            showSettings = false
                                            tabBackStack.clear()
                                            currentTab = MainNavTab.HOME.index
                                            vm.signOut()
                                        },
                                        onCheckForUpdates = { vm.checkForUpdates(manual = true) },
                                        onOpenUpdateDialog = vm::openUpdateDialog
                                    )
                                }
                            }
                        }

                        // Persistent Floating HorizontalFloatingToolbar + Morphing Spinning Settings Button (stays on top of Settings!)
                        FloatingExpressiveBottomDock(
                            currentTab = currentTab,
                            inSettings = showSettings,
                            unreadCount = state.unreadCount,
                            onSelectTab = { idx ->
                                haptics.tick()
                                switchTab(idx)
                            },
                            onRetapTab = { haptics.tick() },
                            onToggleSettings = {
                                haptics.click()
                                showSettings = !showSettings
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }

                // 3. Full-Screen Sub-Page Overlays with Smooth Enter/Exit Transitions & Live Predictive Back
                ExpressiveOverlayPage(
                    value = activeTransactions,
                    backEnabled = !state.showSessionSetup && activeUsageReport == null && activePackageBrowser == null && activePayment == null,
                    onBack = {
                        haptics.tick()
                        vm.closeTransactions()
                    }
                ) { txState ->
                    TransactionsScreen(
                        txState = txState,
                        activeConnection = state.activeConnection,
                        onBack = {
                            haptics.tick()
                            vm.closeTransactions()
                        },
                        onSelectFilter = { f -> vm.openTransactions(f) },
                        onRefresh = { vm.openTransactions(txState.filterType) }
                    )
                }

                ExpressiveOverlayPage(
                    value = activeUsageReport,
                    backEnabled = !state.showSessionSetup && activePackageBrowser == null && activePayment == null,
                    onBack = {
                        haptics.tick()
                        vm.closeUsageReport()
                    }
                ) { report ->
                    UsageHistoryScreen(
                        report = report,
                        activeConnection = state.activeConnection,
                        onBack = {
                            haptics.tick()
                            vm.closeUsageReport()
                        },
                        onChangeType = { t -> vm.openUsageReport(t, report.rangeType) },
                        onChangeRange = { r -> vm.openUsageReport(report.usageType, r) },
                        onSelectDay = vm::selectUsageReportDay,
                        onRefresh = { vm.openUsageReport(report.usageType, report.rangeType) }
                    )
                }

                ExpressiveOverlayPage(
                    value = activePackageBrowser,
                    backEnabled = !state.showSessionSetup && activePayment == null,
                    onBack = {
                        haptics.tick()
                        vm.closePackageCatalog()
                    }
                ) { browser ->
                    PackagesScreen(
                        browser = browser,
                        activeConnection = state.activeConnection,
                        onBack = {
                            haptics.tick()
                            vm.closePackageCatalog()
                        },
                        onRetry = { vm.openPackageCatalog(browser.kind, browser.title) },
                        onActivatePlan = vm::activatePackagePlan
                    )
                }

                ExpressiveOverlayPage(
                    value = activePayment,
                    backEnabled = !state.showSessionSetup && activePayment?.isPaying != true,
                    onBack = {
                        haptics.tick()
                        vm.closePayment()
                    }
                ) { paymentState ->
                    PaymentScreen(
                        state = paymentState,
                        requirePaymentAuth = state.preferences.requirePaymentAuth,
                        onBack = {
                            haptics.tick()
                            vm.closePayment()
                        },
                        onRefreshCards = vm::refreshSavedCards,
                        onToggleRow = vm::togglePaymentRow,
                        onAmountChange = vm::updatePaymentRowAmount,
                        onPayForChange = vm::setPaymentRowPayFor,
                        onRemoveOtherRow = vm::removeOtherPaymentRow,
                        onAddOtherNumber = vm::addOtherPaymentNumber,
                        onClearAddNumberError = vm::clearAddNumberError,
                        onSelectCard = vm::selectPaymentCard,
                        onSubmitQuickPay = vm::submitQuickPay,
                        onComplete3ds = vm::complete3dsVerification,
                        onDismissOutcome = vm::dismissPaymentOutcome
                    )
                }

                // 4. Session Setup / Login Layer with smooth transition when editing an active session
                ExpressiveOverlayPage(
                    value = if (state.showSessionSetup) Unit else null,
                    backEnabled = state.session.isConfigured,
                    onBack = {
                        haptics.tick()
                        vm.cancelSessionEditor()
                    }
                ) {
                    SessionSetupScreen(
                        initialSession = state.session,
                        canCancel = state.session.isConfigured,
                        onCancel = vm::cancelSessionEditor,
                        onPrepareDidLogin = vm::prepareDidLogin,
                        onCompleteDidLogin = vm::completeDidLogin,
                        onExchangeRefreshToken = vm::exchangeRefreshToken,
                        onSave = vm::saveSessionAndConnect
                    )
                }
            }
        }

        // Global Activation Progress / Insufficient Balance -> Auto-Fill Reload / Result Dialogs
        ActivationDialogsHost(
            activation = state.activation,
            onDismiss = vm::dismissActivationResult,
            onReloadNow = vm::proceedToReloadFromInsufficient
        )

        // GitHub Releases Update Dialog (auto-checked on startup in release builds & on demand in Settings)
        val updateInfo = state.availableUpdate
        if (state.showUpdateDialog && updateInfo != null) {
            UpdateAvailableDialog(
                info = updateInfo,
                onDismiss = vm::dismissUpdateDialog
            )
        }
    }
}

/**
 * Reusable M3E overlay page host that preserves the last non-null screen snapshot during
 * exit animations so sub-pages (Usage Report, Transactions, Packages, Payment, Session Setup)
 * glide smoothly both in and out, and seamlessly hand off from Predictive Back edge drags.
 */
@Composable
private fun <T : Any> ExpressiveOverlayPage(
    value: T?,
    backEnabled: Boolean,
    onBack: () -> Unit,
    content: @Composable (T) -> Unit
) {
    var lastValue by remember { mutableStateOf(value) }
    if (value != null) {
        lastValue = value
    }

    val visibleState = remember { MutableTransitionState(value != null) }
    visibleState.targetState = value != null
    if (value == null && !visibleState.currentState && !visibleState.targetState) {
        lastValue = null
    }

    val slideSpec = spring<androidx.compose.ui.unit.IntOffset>(
        dampingRatio = 0.86f,
        stiffness = 380f
    )
    val scaleSpec = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 400f
    )

    AnimatedVisibility(
        visibleState = visibleState,
        enter = slideInHorizontally(slideSpec) { w -> (w * 0.14f).toInt() } +
            scaleIn(initialScale = 0.94f, animationSpec = scaleSpec) +
            fadeIn(tween(230)),
        exit = slideOutHorizontally(slideSpec) { w -> (w * 0.16f).toInt() } +
            scaleOut(targetScale = 0.93f, animationSpec = tween(210)) +
            fadeOut(tween(190)),
        modifier = Modifier.fillMaxSize()
    ) {
        val current = value ?: lastValue
        if (current != null) {
            PredictiveBackContainer(
                enabled = backEnabled && value != null,
                onBack = onBack
            ) {
                content(current)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingExpressiveBottomDock(
    currentTab: Int,
    inSettings: Boolean,
    unreadCount: Int,
    onSelectTab: (Int) -> Unit,
    onRetapTab: () -> Unit,
    onToggleSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slotLeftsPx = remember { FloatArray(MAIN_TABS.size) }
    val slotWidthsPx = remember { FloatArray(MAIN_TABS.size) }
    val slotLayoutStamp = remember { mutableIntStateOf(0) }

    var stretchInitialized by remember { mutableStateOf(false) }
    val activeTabArrivalImpulse = remember { Animatable(0f) }
    val activeTabArrivalState = activeTabArrivalImpulse.asState()

    val slidePosState = animateFloatAsState(
        targetValue = currentTab.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "navSlidePos"
    )
    val indicatorAlphaState = animateFloatAsState(
        targetValue = if (inSettings) 0f else 1f,
        animationSpec = tween(170),
        label = "navPillAlpha"
    )
    val indicatorScaleState = animateFloatAsState(
        targetValue = if (inSettings) 0.50f else 1f,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 460f),
        label = "navPillScale"
    )

    LaunchedEffect(currentTab, inSettings) {
        if (!stretchInitialized) {
            stretchInitialized = true
            return@LaunchedEffect
        }
        if (inSettings) {
            activeTabArrivalImpulse.snapTo(0f)
            return@LaunchedEffect
        }
        activeTabArrivalImpulse.snapTo(0f)
        delay(25L)
        activeTabArrivalImpulse.animateTo(
            targetValue = 1.08f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 780f)
        )
        delay(45L)
        activeTabArrivalImpulse.animateTo(
            targetValue = 0f,
            animationSpec = spring(dampingRatio = 0.38f, stiffness = 370f)
        )
    }

    val activePillColor = MaterialTheme.colorScheme.primary

    // Detached Settings squircle morphs into a circle + deliberately turns 240deg, overturns, and springs back slightly
    val settingsInteraction = remember { MutableInteractionSource() }
    val isSettingsPressed by settingsInteraction.collectIsPressedAsState()

    val settingsCorner by animateDpAsState(
        targetValue = if (inSettings) 31.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 260f),
        label = "settingsCorner"
    )
    val settingsFabScale by animateFloatAsState(
        targetValue = when {
            isSettingsPressed -> 0.86f
            inSettings -> 1.07f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 360f),
        label = "settingsFabScale"
    )
    val settingsGearRotation by animateFloatAsState(
        targetValue = (if (inSettings) 240f else 0f) + (if (isSettingsPressed) 28f else 0f),
        animationSpec = spring(dampingRatio = 0.43f, stiffness = 95f),
        label = "settingsGearSpin"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
        ) {
            ExpressiveButtonGroupRow(
                spacing = 4.dp,
                expandedRatio = 0.28f,
                minExpandDp = 12.dp,
                maxExpandDp = 18.dp,
                minCompressedWidthDp = 28.dp,
                onSlotsLaidOut = { lefts, widths ->
                    var changed = false
                    val limit = minOf(lefts.size, widths.size, MAIN_TABS.size)
                    for (i in 0 until limit) {
                        if (abs(slotLeftsPx[i] - lefts[i]) > 0.05f ||
                            abs(slotWidthsPx[i] - widths[i]) > 0.05f
                        ) {
                            slotLeftsPx[i] = lefts[i]
                            slotWidthsPx[i] = widths[i]
                            changed = true
                        }
                    }
                    if (changed) slotLayoutStamp.intValue++
                },
                modifier = Modifier.drawBehind {
                    @Suppress("UNUSED_VARIABLE")
                    val layoutTick = slotLayoutStamp.intValue

                    val pillAlpha = indicatorAlphaState.value
                    if (pillAlpha <= 0.01f) return@drawBehind
                    val pillScale = indicatorScaleState.value

                    val lastIdx = MAIN_TABS.lastIndex
                    val safeTarget = currentTab.coerceIn(0, lastIdx)
                    if (slotWidthsPx[safeTarget] <= 0f) return@drawBehind

                    val pos = slidePosState.value
                    val clampedPos = pos.coerceIn(0f, lastIdx.toFloat())
                    val lowIdx = floor(clampedPos).toInt().coerceIn(0, lastIdx)
                    val highIdx = ceil(clampedPos).toInt().coerceIn(0, lastIdx)
                    val segFrac = clampedPos - lowIdx.toFloat()

                    val lowCenter = slotLeftsPx[lowIdx] + slotWidthsPx[lowIdx] * 0.5f
                    val highCenter = slotLeftsPx[highIdx] + slotWidthsPx[highIdx] * 0.5f
                    val edgeStepPx = 50.dp.toPx()
                    val flightCenterX = lowCenter + (highCenter - lowCenter) * segFrac +
                        (pos - clampedPos) * edgeStepPx * 0.30f

                    val distFromTarget = abs(pos - safeTarget.toFloat())
                    val flightBlend = (distFromTarget / 0.60f).coerceIn(0f, 1f)

                    val midFlightArc = sin((1f - distFromTarget.coerceIn(0f, 1f)) * Math.PI).toFloat()
                    val baseFlightW = max(64.dp.toPx(), slotWidthsPx[safeTarget])
                    val flightWidthPx = baseFlightW + (10.dp.toPx() * midFlightArc * flightBlend)
                    val flightLeft = flightCenterX - flightWidthPx * 0.5f
                    val flightRight = flightCenterX + flightWidthPx * 0.5f

                    val targetSlotLeft = slotLeftsPx[safeTarget]
                    val targetSlotRight = targetSlotLeft + slotWidthsPx[safeTarget]

                    var drawLeft = targetSlotLeft + (flightLeft - targetSlotLeft) * flightBlend
                    var drawRight = targetSlotRight + (flightRight - targetSlotRight) * flightBlend

                    if (drawLeft < 0f) {
                        drawRight = (drawRight - drawLeft).coerceAtMost(size.width)
                        drawLeft = 0f
                    }
                    if (drawRight > size.width) {
                        val overflow = drawRight - size.width
                        drawLeft = (drawLeft - overflow).coerceAtLeast(0f)
                        drawRight = size.width
                    }

                    val pillW = (drawRight - drawLeft).coerceAtLeast(0f)
                    if (pillW > 1f) {
                        val slotExtraPx = pillW - 64.dp.toPx()
                        val stretchRatio = (slotExtraPx / 18.dp.toPx()).coerceIn(-0.35f, 1f)
                        val morphProgress = max(stretchRatio.coerceAtLeast(0f), flightBlend)

                        val dynamicCornerPx = (
                            16.dp +
                                (7.dp * morphProgress) +
                                (2.dp * stretchRatio.coerceAtMost(0f))
                            ).coerceIn(13.dp, 24.dp).toPx()

                        val squashPx = (2.0f * morphProgress).dp.toPx()
                        val pillH = (48.dp.toPx() - squashPx).coerceIn(40.dp.toPx(), size.height)
                        val scaledW = pillW * pillScale
                        val scaledH = pillH * pillScale
                        val centerX = drawLeft + pillW * 0.5f
                        val topY = (size.height - scaledH) * 0.5f

                        drawRoundRect(
                            color = activePillColor.copy(alpha = activePillColor.alpha * pillAlpha),
                            topLeft = Offset(centerX - scaledW * 0.5f, topY),
                            size = Size(scaledW, scaledH),
                            cornerRadius = CornerRadius(dynamicCornerPx * pillScale, dynamicCornerPx * pillScale)
                        )
                    }
                }
            ) {
                MAIN_TABS.forEach { item ->
                    val selected = !inSettings && currentTab == item.index
                    val tabInteraction = remember { MutableInteractionSource() }
                    var retapCount by remember { mutableIntStateOf(0) }
                    val pillWidthState = animateDpAsState(
                        targetValue = if (selected) 64.dp else 46.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 560f),
                        label = "navPillWidth_${item.index}"
                    )

                    ExpressiveNavTabButton(
                        item = item,
                        selected = selected,
                        unreadCount = if (item == MainNavTab.NOTIFICATIONS) unreadCount else 0,
                        interactionSource = tabInteraction,
                        triggerCount = retapCount,
                        onClick = {
                            if (inSettings || currentTab != item.index) {
                                onSelectTab(item.index)
                            } else {
                                retapCount++
                                onRetapTab()
                            }
                        },
                        modifier = Modifier.expressiveGroupItem(
                            interactionSource = tabInteraction,
                            fixedWidthState = pillWidthState,
                            extraExpansionProgressState = if (selected) activeTabArrivalState else null
                        )
                    )
                }
            }
        }

        // Detached Morphing + Spinning Settings Button (squircle <-> circle, 180deg spin)
        Surface(
            onClick = onToggleSettings,
            interactionSource = settingsInteraction,
            shape = RoundedCornerShape(settingsCorner),
            color = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
            shadowElevation = 10.dp,
            tonalElevation = 3.dp,
            modifier = Modifier
                .size(62.dp)
                .graphicsLayer {
                    scaleX = settingsFabScale
                    scaleY = settingsFabScale
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer { rotationZ = settingsGearRotation }
                )
            }
        }
    }
}

@Composable
private fun ExpressiveNavTabButton(
    item: MainNavTab,
    selected: Boolean,
    unreadCount: Int,
    interactionSource: MutableInteractionSource,
    triggerCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPressed by interactionSource.collectIsPressedAsState()

    val iconColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
        animationSpec = tween(170),
        label = "navPillContent"
    )
    val pressAndSelectScaleState = animateFloatAsState(
        targetValue = when {
            isPressed -> 0.88f
            selected -> 1.10f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 500f),
        label = "navIconScale"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        val iconModifier = Modifier
            .size(24.dp)
            .graphicsLayer {
                val s = pressAndSelectScaleState.value
                scaleX = s
                scaleY = s
            }
        val primaryPillColor = MaterialTheme.colorScheme.primary
        val drawIcon: @Composable () -> Unit = {
            when (item) {
                MainNavTab.HOME -> AnimatedHomeNavIcon(
                    selected = selected,
                    triggerCount = triggerCount,
                    tint = iconColor,
                    contentDescription = item.label,
                    modifier = iconModifier
                )
                MainNavTab.OFFERS -> AnimatedOffersNavIcon(
                    selected = selected,
                    triggerCount = triggerCount,
                    tint = iconColor,
                    holeColor = primaryPillColor,
                    contentDescription = item.label,
                    modifier = iconModifier
                )
                MainNavTab.NOTIFICATIONS -> AnimatedNotificationsNavIcon(
                    selected = selected,
                    triggerCount = triggerCount,
                    tint = iconColor,
                    contentDescription = item.label,
                    modifier = iconModifier
                )
            }
        }

        if (unreadCount > 0) {
            BadgedBox(
                badge = {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ) {
                        Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                    }
                }
            ) {
                drawIcon()
            }
        } else {
            drawIcon()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActivationDialogsHost(
    activation: ActivationUiState,
    onDismiss: () -> Unit,
    onReloadNow: (Double) -> Unit
) {
    if (activation.isActivating) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LoadingIndicator(modifier = Modifier.size(54.dp))
                    Text(
                        text = activation.activatingLabel.ifBlank { "Activating…" },
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    when (val res = activation.result) {
        is ActivationResult.InsufficientBalance -> {
            val formattedAmt = if (res.requiredAmount % 1.0 == 0.0) {
                String.format(Locale.US, "Rs. %,d", res.requiredAmount.toLong())
            } else {
                String.format(Locale.US, "Rs. %,.2f", res.requiredAmount)
            }
            Dialog(onDismissRequest = onDismiss) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Text(
                            text = res.title,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = res.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (res.isCreditExceed) "Suggested payment" else "Reload amount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formattedAmt,
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Text("Later")
                            }
                            Button(
                                onClick = { onReloadNow(res.requiredAmount) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (res.isCreditExceed) "Pay Bill" else "Reload",
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
        is ActivationResult.Success -> {
            Dialog(onDismissRequest = onDismiss) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(34.dp))
                            }
                        }
                        Text(
                            text = res.title,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = res.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Done")
                        }
                    }
                }
            }
        }
        is ActivationResult.Error -> {
            Dialog(onDismissRequest = onDismiss) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(34.dp))
                            }
                        }
                        Text(
                            text = res.title,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = res.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdateAvailableDialog(
    info: AppUpdateInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberDialogHaptics()
    val apkSizeLabel = info.apkSizeBytes?.let { bytes ->
        String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(62.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Text(
                    text = "Update Available",
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    val badgeText = buildString {
                        append("v${BuildConfig.VERSION_NAME} → ${info.versionTag}")
                        if (apkSizeLabel != null) append(" · $apkSizeLabel")
                    }
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMediumEmphasized
                    )
                }

                if (info.notes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        Text(
                            text = info.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Later")
                    }
                    Button(
                        onClick = {
                            haptics.confirm()
                            openExternalUrl(info.preferredDownloadUrl)
                            onDismiss()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.45f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (info.apkDownloadUrl != null) "Download APK" else "View Release",
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            maxLines = 1
                        )
                    }
                }

                if (info.apkDownloadUrl != null && info.htmlUrl.isNotBlank()) {
                    TextButton(
                        onClick = {
                            haptics.tick()
                            openExternalUrl(info.htmlUrl)
                        }
                    ) {
                        Text("View release notes on GitHub")
                    }
                }
            }
        }
    }
}
