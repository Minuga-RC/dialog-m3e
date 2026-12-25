package lk.dialog.m3e.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sd
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import lk.dialog.m3e.data.BannerItem
import lk.dialog.m3e.data.BillData
import lk.dialog.m3e.data.DataDetailGroup
import lk.dialog.m3e.data.DataPackItem
import lk.dialog.m3e.data.ManagedConnection
import lk.dialog.m3e.data.NboOffer
import lk.dialog.m3e.data.RecommendedPackageItem
import lk.dialog.m3e.data.ServiceTileItem
import lk.dialog.m3e.data.UsageCardItem
import lk.dialog.m3e.data.UsageTabView
import lk.dialog.m3e.data.formatNumber
import lk.dialog.m3e.ui.DialogUiState
import lk.dialog.m3e.ui.theme.DialogMotion
import lk.dialog.m3e.ui.theme.ExpressiveButtonGroupRow
import lk.dialog.m3e.ui.theme.privacyBlur
import lk.dialog.m3e.ui.theme.privacyName
import lk.dialog.m3e.ui.theme.privacyPhone
import lk.dialog.m3e.ui.theme.rememberDialogHaptics
import lk.dialog.m3e.ui.theme.segmentedCardShape
import lk.dialog.m3e.ui.theme.springPressScale
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    state: DialogUiState,
    selectedQuotaKey: String,
    onSelectQuotaKey: (String) -> Unit,
    pendingOpenDataDrawer: Boolean = false,
    onConsumePendingDataDrawer: () -> Unit = {},
    onRefresh: () -> Unit,
    onSelectConnection: (ManagedConnection) -> Unit,
    onOpenOffers: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenPackageTile: (ServiceTileItem, String) -> Unit,
    onOpenUsageReport: (String) -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenReload: () -> Unit,
    onActivateRecommended: (RecommendedPackageItem) -> Unit,
    onLoadOfferDetails: (String) -> Unit,
    onActivateOffer: (NboOffer) -> Unit,
    onToggleVideoQuality: (Boolean) -> Unit,
    onDismissVideoQualityError: () -> Unit
) {
    var showConnSheet by remember { mutableStateOf(false) }
    var showAllDataSheet by remember { mutableStateOf(false) }
    var openedBanner by remember { mutableStateOf<BannerItem?>(null) }
    var openedRecommendedPack by remember { mutableStateOf<RecommendedPackageItem?>(null) }
    var openedOffer by remember { mutableStateOf<NboOffer?>(null) }
    var pendingVideoQualityTargetSd by remember { mutableStateOf<Boolean?>(null) }
    val pullState = rememberPullToRefreshState()
    val haptics = rememberDialogHaptics()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(pendingOpenDataDrawer) {
        if (pendingOpenDataDrawer) {
            showAllDataSheet = true
            onConsumePendingDataDrawer()
        }
    }

    val activeConn = state.activeConnection

    val moneyTab = state.usageInfo?.tabViews?.find { it.key.equals("money", true) }
    val dataTab = state.usageInfo?.tabViews?.find { it.key.equals("data", true) }
    val voiceTab = state.usageInfo?.tabViews?.find { it.key.equals("voice", true) }
    val smsTab = state.usageInfo?.tabViews?.find { it.key.equals("sms", true) }
    val prepaidBalanceCard = moneyTab?.dataList?.firstOrNull()

    val dataSummary = remember(state.dataDetails, dataTab) {
        buildDataQuotaSummary(state.dataDetails, dataTab)
    }
    val voiceSummary = remember(voiceTab) {
        buildSimpleQuotaSummary(voiceTab, emptySub = "No pack")
    }
    val smsSummary = remember(smsTab) {
        buildSimpleQuotaSummary(smsTab, emptySub = "No pack")
    }
    val dataPackagesTile = remember(state.services) {
        state.services.firstOrNull { tile ->
            val label = cleanDialogLabel(tile.label)
            label.contains("data", ignoreCase = true) ||
                tile.label.contains("data", ignoreCase = true)
        }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = {
            haptics.click()
            onRefresh()
        },
        state = pullState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullState,
                isRefreshing = state.isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = navBottomPadding + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Expressive Top Bar: Connection Switcher Pill + Bell + Refresh
            item(key = "topbar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConnectionSwitcherPill(
                        connection = activeConn,
                        multiCount = state.connections.size,
                        onClick = {
                            haptics.click()
                            showConnSheet = true
                        },
                        modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(onClick = {
                            haptics.click()
                            onRefresh()
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                        }
                        FilledTonalIconButton(onClick = {
                            haptics.tick()
                            onOpenInbox()
                        }) {
                            BadgedBox(
                                badge = {
                                    if (state.unreadCount > 0) {
                                        Badge {
                                            Text(if (state.unreadCount > 99) "99+" else state.unreadCount.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                            }
                        }
                    }
                }
            }

            // Error Banner (if any)
            state.errorMessage?.let { err ->
                item(key = "error") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Initial Expressive Loader
            if (state.isLoadingDashboard && state.usageInfo == null) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ContainedLoadingIndicator()
                            Text(
                                "Loading your Dialog account…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // 2. Reimagined Compact Hero Balance / Bill Card with Integrated Reload / Pay Bill CTA
                item(key = "hero") {
                    HeroAccountCard(
                        connection = activeConn,
                        connStatus = state.connDetails?.connStatus ?: "Connected",
                        prepaidBalanceCard = prepaidBalanceCard,
                        billData = state.billData,
                        onOpenReload = onOpenReload
                    )
                }

                // 2b. Slim Expressive Utility Strip (Usage Report · Transactions)
                item(key = "utility_strip") {
                    ExpressiveButtonGroupRow(
                        modifier = Modifier.fillMaxWidth(),
                        spacing = 10.dp
                    ) {
                        val usageInteraction = remember { MutableInteractionSource() }
                        val txInteraction = remember { MutableInteractionSource() }
                        SlimActionPill(
                            icon = Icons.Rounded.BarChart,
                            label = "Usage Report",
                            onClick = { onOpenUsageReport(selectedQuotaKey) },
                            interactionSource = usageInteraction,
                            modifier = Modifier.expressiveGroupItem(
                                interactionSource = usageInteraction,
                                weight = 1f
                            )
                        )
                        SlimActionPill(
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            label = "Transactions",
                            onClick = onOpenTransactions,
                            interactionSource = txInteraction,
                            modifier = Modifier.expressiveGroupItem(
                                interactionSource = txInteraction,
                                weight = 1f
                            )
                        )
                    }
                }

                // 3. Glanceable 3-Tile Quota Bento (Data · Voice · SMS) with Expressive neighbor-pushing press
                item(key = "quota_bento") {
                    ExpressiveButtonGroupRow(
                        modifier = Modifier.fillMaxWidth(),
                        spacing = 10.dp,
                        expandedRatio = 0.14f,
                        minExpandDp = 8.dp,
                        maxExpandDp = 14.dp
                    ) {
                        val dataInteraction = remember { MutableInteractionSource() }
                        val voiceInteraction = remember { MutableInteractionSource() }
                        val smsInteraction = remember { MutableInteractionSource() }
                        QuotaBentoTile(
                            icon = Icons.Rounded.DataUsage,
                            label = "Data",
                            headline = dataSummary.headlineText,
                            subLabel = dataSummary.subLabelText,
                            hasActive = dataSummary.hasActiveData,
                            selected = selectedQuotaKey == "data",
                            interactionSource = dataInteraction,
                            onClick = {
                                haptics.tick()
                                onSelectQuotaKey("data")
                            },
                            modifier = Modifier.expressiveGroupItem(
                                interactionSource = dataInteraction,
                                weight = 1f
                            )
                        )
                        QuotaBentoTile(
                            icon = Icons.Rounded.Call,
                            label = "Voice",
                            headline = voiceSummary.headline,
                            subLabel = voiceSummary.subLabel,
                            hasActive = voiceSummary.activeItems.isNotEmpty(),
                            selected = selectedQuotaKey == "voice",
                            interactionSource = voiceInteraction,
                            onClick = {
                                haptics.tick()
                                onSelectQuotaKey("voice")
                            },
                            modifier = Modifier.expressiveGroupItem(
                                interactionSource = voiceInteraction,
                                weight = 1f
                            )
                        )
                        QuotaBentoTile(
                            icon = Icons.Rounded.Sms,
                            label = "SMS",
                            headline = smsSummary.headline,
                            subLabel = smsSummary.subLabel,
                            hasActive = smsSummary.activeItems.isNotEmpty(),
                            selected = selectedQuotaKey == "sms",
                            interactionSource = smsInteraction,
                            onClick = {
                                haptics.tick()
                                onSelectQuotaKey("sms")
                            },
                            modifier = Modifier.expressiveGroupItem(
                                interactionSource = smsInteraction,
                                weight = 1f
                            )
                        )
                    }
                }

                // 4. Compact Active Packs Shelf with directional spring slide + bouncy size transform
                item(key = "active_packs_shelf") {
                    fun quotaOrder(k: String) = when (k) {
                        "data" -> 0
                        "voice" -> 1
                        else -> 2
                    }
                    AnimatedContent(
                        targetState = selectedQuotaKey,
                        transitionSpec = {
                            val forward = quotaOrder(targetState) >= quotaOrder(initialState)
                            val slideIn = slideInHorizontally(DialogMotion.slideIntOffsetSpec) { w ->
                                if (forward) w / 4 else -w / 4
                            } + fadeIn(DialogMotion.fadeFastSpec)
                            val slideOut = slideOutHorizontally(DialogMotion.slideIntOffsetSpec) { w ->
                                if (forward) -w / 4 else w / 4
                            } + fadeOut(DialogMotion.fadeFastSpec)
                            (slideIn togetherWith slideOut)
                                .using(SizeTransform(clip = false, sizeAnimationSpec = { _, _ -> DialogMotion.expandSizeSpec }))
                        },
                        label = "quota_shelf"
                    ) { key ->
                        when (key) {
                            "data" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (dataTab?.is5GVisible == true) {
                                    VideoQualityControlCard(
                                        isSdActive = state.videoQualitySdActive,
                                        isToggling = state.isTogglingVideoQuality,
                                        errorMessage = state.videoQualityError,
                                        onRequestSwitch = { targetSd ->
                                            haptics.toggle(targetSd)
                                            pendingVideoQualityTargetSd = targetSd
                                        },
                                        onDismissError = onDismissVideoQualityError
                                    )
                                }
                                ActiveDataPacksShelf(
                                    summary = dataSummary,
                                    onOpenAllPacks = { showAllDataSheet = true },
                                    onBrowseData = dataPackagesTile?.let { tile ->
                                        { onOpenPackageTile(tile, cleanDialogLabel(tile.label)) }
                                    }
                                )
                            }
                            "voice" -> CompactQuotaCardShelf(
                                title = "Active Voice",
                                emptyLabel = "No active voice quotas on this connection.",
                                summary = voiceSummary,
                                onOpenUsage = { onOpenUsageReport("voice") }
                            )
                            else -> CompactQuotaCardShelf(
                                title = "Active SMS",
                                emptyLabel = "No active SMS quotas on this connection.",
                                summary = smsSummary,
                                onOpenUsage = { onOpenUsageReport("sms") }
                            )
                        }
                    }
                }

                // 5. Personalized My Offers Preview
                if (state.offers.isNotEmpty()) {
                    item(key = "offers_preview") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalOffer,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text("My Offers", style = MaterialTheme.typography.titleLargeEmphasized)
                                }
                                TextButton(onClick = onOpenOffers) {
                                    Text("See all (${state.offers.size})")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp))
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(state.offers.take(4), key = { it.offerId }) { offer ->
                                    OfferMiniCard(offer = offer, onClick = { openedOffer = offer })
                                }
                            }
                        }
                    }
                }

                // 5b. Quick Package & Services Strip (right below My Offers)
                if (state.services.isNotEmpty()) {
                    item(key = "services") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Packages & Services", style = MaterialTheme.typography.titleLargeEmphasized)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(state.services) { tile ->
                                    ServiceTileChip(
                                        tile = tile,
                                        onClick = { label -> onOpenPackageTile(tile, label) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Recommended Data Packages
                if (state.recommendedPackages.isNotEmpty()) {
                    item(key = "recommended_packages") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "Recommended Data Packages",
                                    style = MaterialTheme.typography.titleLargeEmphasized
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(state.recommendedPackages, key = { "${it.packCode}_${it.price}_${it.amount}" }) { pack ->
                                    RecommendedPackageCard(
                                        pack = pack,
                                        onClick = { openedRecommendedPack = pack }
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. Expressive Uncontained Carousel for Dialog Banners (respects Hide Ads setting)
                if (!state.preferences.hideAds && state.banners.isNotEmpty()) {
                    item(key = "banners_carousel") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Highlights", style = MaterialTheme.typography.titleLargeEmphasized)
                            BannerCarousel(
                                banners = state.banners.take(8),
                                onBannerClick = { openedBanner = it }
                            )
                        }
                    }
                }

                // 8. Footer timestamp & subtle background sync status
                if (state.lastUpdatedMs != null || state.isBackgroundSyncing) {
                    item(key = "footer") {
                        val fmt = remember(state.lastUpdatedMs) {
                            state.lastUpdatedMs?.let { SimpleDateFormat("h:mm:ss a", Locale.US).format(Date(it)) }
                        }
                        val avgMs = remember(state.metrics) {
                            val recent = state.metrics.take(6)
                            if (recent.isEmpty()) null else recent.map { it.durationMs }.average().toInt()
                        }
                        Text(
                            text = buildString {
                                if (state.isBackgroundSyncing) {
                                    append("Syncing latest data in background…")
                                    if (fmt != null) append(" (cached $fmt)")
                                } else {
                                    if (fmt != null) append("Updated at $fmt")
                                    if (avgMs != null) append(" · avg API ${avgMs}ms")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (showConnSheet) {
        val sheetState = rememberBottomSheetState(SheetValue.Hidden)
        ModalBottomSheet(
            onDismissRequest = { showConnSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            ConnectionPickerSheetContent(
                connections = state.connections,
                activeConnRef = activeConn?.connRef,
                onPick = { conn ->
                    showConnSheet = false
                    onSelectConnection(conn)
                }
            )
        }
    }

    if (showAllDataSheet) {
        val allDataSheetState = rememberBottomSheetState(
            SheetValue.Hidden,
            setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = { showAllDataSheet = false },
            sheetState = allDataSheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            AllDataPacksSheetContent(
                summary = dataSummary,
                onBrowseData = dataPackagesTile?.let { tile ->
                    {
                        showAllDataSheet = false
                        onOpenPackageTile(tile, cleanDialogLabel(tile.label))
                    }
                }
            )
        }
    }

    openedBanner?.let { banner ->
        HighlightLightboxDialog(
            imageUrl = banner.imgUrl,
            onDismiss = { openedBanner = null }
        )
    }

    openedRecommendedPack?.let { pack ->
        val recSheetState = rememberBottomSheetState(
            SheetValue.Hidden,
            setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = { openedRecommendedPack = null },
            sheetState = recSheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            RecommendedPackageDetailSheet(
                pack = pack,
                onDismiss = { openedRecommendedPack = null },
                onActivate = {
                    openedRecommendedPack = null
                    onActivateRecommended(pack)
                }
            )
        }
    }

    openedOffer?.let { offer ->
        LaunchedEffect(offer.offerId) {
            onLoadOfferDetails(offer.offerId)
        }
        val offerSheetState = rememberBottomSheetState(
            SheetValue.Hidden,
            setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = { openedOffer = null },
            sheetState = offerSheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            OfferDetailSheetContent(
                offer = offer,
                details = state.offerDetailsMap[offer.offerId],
                isLoadingDetails = state.loadingOfferDetailId == offer.offerId,
                onDismiss = { openedOffer = null },
                onActivate = {
                    openedOffer = null
                    onActivateOffer(offer)
                }
            )
        }
    }

    pendingVideoQualityTargetSd?.let { targetSd ->
        VideoQualityWarningDialog(
            targetSd = targetSd,
            onDismiss = {
                haptics.tick()
                pendingVideoQualityTargetSd = null
            },
            onConfirm = {
                haptics.confirm()
                pendingVideoQualityTargetSd = null
                onToggleVideoQuality(targetSd)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectionSwitcherPill(
    connection: ManagedConnection?,
    multiCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLte = connection?.lob.equals("LTE", ignoreCase = true)
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.springPressScale(interaction, pressedScale = 0.95f)
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLte) Icons.Rounded.Router else Icons.Rounded.SimCard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = connection?.displayName?.let { privacyName(it) } ?: "Dialog",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.privacyBlur(enabled = connection != null)
                    )
                    val loyalty = connection?.loyaltyLabel.orEmpty()
                    if (loyalty.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Star,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    loyalty,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Text(
                    text = connection?.connRef?.takeIf(String::isNotBlank)?.let { privacyPhone(formatNumber(it)) }.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.privacyBlur()
                )
            }
            if (multiCount > 1) {
                Icon(
                    Icons.Rounded.ExpandMore,
                    contentDescription = "Switch connection",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroAccountCard(
    connection: ManagedConnection?,
    connStatus: String,
    prepaidBalanceCard: UsageCardItem?,
    billData: BillData?,
    onOpenReload: () -> Unit
) {
    val isPostpaid = billData != null || connection?.connType.equals("POSTPAID", ignoreCase = true)
    val isHybrid = connection?.effectiveHybrid == true || (billData != null && prepaidBalanceCard != null)
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.Transparent,
                            contentColor.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2E9E5B))
                            )
                            Text(
                                connStatus.ifBlank { "Connected" },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = contentColor.copy(alpha = 0.14f),
                        contentColor = contentColor
                    ) {
                        val typeBadge = when {
                            isHybrid -> "${connection?.lob ?: "MOBILE"} · HYBRID"
                            else -> "${connection?.lob ?: "MOBILE"} · ${connection?.connType ?: "PREPAID"}"
                        }
                        Text(
                            text = typeBadge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                if (isPostpaid && billData != null) {
                    val payableStr = billData.payable?.let { String.format(Locale.US, "Rs. %.2f", it) } ?: "Rs. 0.00"
                    val usageStr = billData.currentUsage?.let { "Rs. $it" }
                        ?: billData.current?.let { String.format(Locale.US, "Rs. %.2f", it) }
                        ?: "—"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Total Payable",
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor.copy(alpha = 0.82f)
                            )
                            Text(
                                text = payableStr,
                                style = MaterialTheme.typography.displaySmallEmphasized.copy(fontFeatureSettings = "tnum"),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HeroPrimaryCta(label = "Pay Bill", onClick = onOpenReload)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroStatChip(
                            label = "Current Usage",
                            value = usageStr,
                            modifier = Modifier.weight(1f)
                        )
                        if (prepaidBalanceCard != null && prepaidBalanceCard.quota.isNotBlank()) {
                            HeroStatChip(
                                label = "Prepaid Balance",
                                value = prepaidBalanceCard.quota,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            HeroStatChip(
                                label = "Bill Period",
                                value = billData.billPeriod ?: "Active cycle",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = prepaidBalanceCard?.name ?: "Prepaid Balance",
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor.copy(alpha = 0.82f)
                            )
                            Text(
                                text = prepaidBalanceCard?.quota?.ifBlank { "Rs. —" } ?: "Rs. —",
                                style = MaterialTheme.typography.displaySmallEmphasized.copy(fontFeatureSettings = "tnum"),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            prepaidBalanceCard?.subText?.takeIf(String::isNotBlank)?.let { sub ->
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentColor.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HeroPrimaryCta(label = "Reload", onClick = onOpenReload)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroPrimaryCta(label: String, onClick: () -> Unit) {
    val haptics = rememberDialogHaptics()
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = {
            haptics.click()
            onClick()
        },
        interactionSource = interaction,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 2.dp,
        modifier = Modifier.springPressScale(interaction, pressedScale = 0.93f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SlimActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val haptics = rememberDialogHaptics()
    Surface(
        onClick = {
            haptics.click()
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuotaBentoTile(
    icon: ImageVector,
    label: String,
    headline: String,
    subLabel: String,
    hasActive: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val bg = if (selected) MaterialTheme.colorScheme.secondaryContainer
    else MaterialTheme.colorScheme.surfaceContainerLow
    val fg = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
    else MaterialTheme.colorScheme.onSurface
    val mutedFg = if (selected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
    else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = when {
        selected -> MaterialTheme.colorScheme.onSecondaryContainer
        hasActive -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 24.dp else 18.dp,
        animationSpec = DialogMotion.spatialBouncyDp,
        label = "bento_corner"
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = bg,
        contentColor = fg,
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        } else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = headline,
                style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                color = if (hasActive || selected) fg else mutedFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = mutedFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class ClassifiedDataPack(
    val groupTitle: String,
    val pack: DataPackItem,
    val remainingMb: Double?,
    val isUnlimited: Boolean,
    val isDepleted: Boolean
)

private data class DataQuotaSummary(
    val activePacks: List<ClassifiedDataPack>,
    val depletedPacks: List<ClassifiedDataPack>,
    val fallbackSummaryItems: List<UsageCardItem>,
    val totalMeteredMb: Double,
    val unlimitedCount: Int,
    val headlineText: String,
    val subLabelText: String
) {
    val totalPackCount: Int get() = activePacks.size + depletedPacks.size
    val hasActiveData: Boolean get() = activePacks.isNotEmpty() || fallbackSummaryItems.isNotEmpty()
}

private data class SimpleQuotaSummary(
    val activeItems: List<UsageCardItem>,
    val depletedItems: List<UsageCardItem>,
    val headline: String,
    val subLabel: String
)

private fun buildDataQuotaSummary(
    dataDetails: List<DataDetailGroup>,
    summaryTab: UsageTabView?
): DataQuotaSummary {
    val classified = dataDetails.flatMap { group ->
        group.packUsageData.map { pack ->
            val unlimited = pack.balance.contains("unlimited", ignoreCase = true)
            val mb = if (unlimited) null else parseDataSizeMb(pack.balance)
            val depleted = !unlimited && (mb != null && mb <= 0.001)
            ClassifiedDataPack(
                groupTitle = group.title.trim(),
                pack = pack,
                remainingMb = mb,
                isUnlimited = unlimited,
                isDepleted = depleted
            )
        }
    }

    val active = classified
        .filterNot { it.isDepleted }
        .sortedWith(
            compareBy<ClassifiedDataPack> { it.isUnlimited }
                .thenByDescending { it.remainingMb ?: 0.0 }
        )
    val depleted = classified.filter { it.isDepleted }

    val fallbackSummary = if (classified.isEmpty()) {
        summaryTab?.dataList.orEmpty().filterNot { isZeroQuotaText(it.quota) }
    } else emptyList()

    val totalMb = active.mapNotNull { it.remainingMb }.sum()
    val unlimitedCount = active.count { it.isUnlimited }

    val headline = when {
        totalMb > 0.001 -> formatDataMb(totalMb)
        unlimitedCount > 0 -> "Unlimited"
        fallbackSummary.isNotEmpty() -> fallbackSummary.first().quota.ifBlank { "—" }
        else -> "0 MB"
    }

    val subLabel = when {
        totalMb > 0.001 && unlimitedCount > 0 -> "+ Unlimited"
        active.size > 1 -> "${active.size} active"
        active.size == 1 -> active.first().pack.validity?.takeIf(String::isNotBlank)
            ?: active.first().pack.timeRange?.takeIf(String::isNotBlank)
            ?: "Active"
        fallbackSummary.isNotEmpty() -> cleanDialogLabel(fallbackSummary.first().subText).ifBlank { "Active" }
        depleted.isNotEmpty() -> "${depleted.size} used up"
        else -> "No packs"
    }

    return DataQuotaSummary(
        activePacks = active,
        depletedPacks = depleted,
        fallbackSummaryItems = fallbackSummary,
        totalMeteredMb = totalMb,
        unlimitedCount = unlimitedCount,
        headlineText = headline,
        subLabelText = subLabel
    )
}

private fun buildSimpleQuotaSummary(
    tabView: UsageTabView?,
    emptySub: String
): SimpleQuotaSummary {
    val all = tabView?.dataList.orEmpty()
    val active = all.filterNot { isZeroQuotaText(it.quota) }
    val depleted = all.filter { isZeroQuotaText(it.quota) }
    val first = active.firstOrNull()
    val headline = first?.quota?.ifBlank { "—" } ?: "—"
    val subLabel = when {
        active.size > 1 -> "${active.size} active"
        first != null -> first.name.ifBlank { cleanDialogLabel(first.subText).ifBlank { "Active" } }
        depleted.isNotEmpty() -> "Used up"
        else -> emptySub
    }
    return SimpleQuotaSummary(
        activeItems = active,
        depletedItems = depleted,
        headline = headline,
        subLabel = subLabel
    )
}

private fun isZeroQuotaText(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return true
    if (raw.contains("unlimited", ignoreCase = true)) return false
    val m = Regex("([\\d,.]+)").find(raw) ?: return false
    val num = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return false
    return num <= 0.0001
}

private fun formatDataMb(mb: Double): String {
    return when {
        mb >= 1024.0 -> {
            val gb = mb / 1024.0
            val rounded = gb.roundToInt()
            if (abs(gb - rounded) < 0.005) {
                "$rounded GB"
            } else {
                val str = String.format(Locale.US, "%.2f", gb).trimEnd('0').trimEnd('.')
                "$str GB"
            }
        }
        mb >= 1.0 -> {
            val rounded = mb.roundToInt()
            if (abs(mb - rounded) < 0.05) "$rounded MB"
            else String.format(Locale.US, "%.1f MB", mb)
        }
        mb > 0.0 -> "${(mb * 1024.0).roundToInt()} KB"
        else -> "0 MB"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VideoQualityControlCard(
    isSdActive: Boolean?,
    isToggling: Boolean,
    errorMessage: String?,
    onRequestSwitch: (Boolean) -> Unit,
    onDismissError: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.HighQuality,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Video Quality",
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isToggling -> "Updating video quality…"
                                isSdActive == true -> "SD (360p) · Unlimited on Blaster"
                                isSdActive == false -> "HD · Uses Anytime Data / PAYU"
                                else -> "Checking video quality…"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isToggling) {
                    LoadingIndicator(modifier = Modifier.size(32.dp))
                } else {
                    val vqHaptics = rememberDialogHaptics()
                    ExpressiveButtonGroupRow(
                        spacing = ButtonGroupDefaults.ConnectedSpaceBetween,
                        expandedRatio = 0.20f,
                        minExpandDp = 6.dp,
                        maxExpandDp = 12.dp,
                        minCompressedWidthDp = 42.dp
                    ) {
                        val sdInteraction = remember { MutableInteractionSource() }
                        val hdInteraction = remember { MutableInteractionSource() }
                        FilledTonalToggleButton(
                            checked = isSdActive == true,
                            onCheckedChange = { checked ->
                                if (checked && isSdActive != true) {
                                    vqHaptics.tick()
                                    onRequestSwitch(true)
                                }
                            },
                            enabled = isSdActive != null,
                            interactionSource = sdInteraction,
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            modifier = Modifier.expressiveGroupItem(
                                interactionSource = sdInteraction,
                                fixedWidth = 54.dp
                            )
                        ) {
                            Text(
                                text = "SD",
                                style = MaterialTheme.typography.labelLargeEmphasized
                            )
                        }
                        FilledTonalToggleButton(
                            checked = isSdActive == false,
                            onCheckedChange = { checked ->
                                if (checked && isSdActive != false) {
                                    vqHaptics.tick()
                                    onRequestSwitch(false)
                                }
                            },
                            enabled = isSdActive != null,
                            interactionSource = hdInteraction,
                            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            modifier = Modifier.expressiveGroupItem(
                                interactionSource = hdInteraction,
                                fixedWidth = 54.dp
                            )
                        ) {
                            Text(
                                text = "HD",
                                style = MaterialTheme.typography.labelLargeEmphasized
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !errorMessage.isNullOrBlank(),
                enter = DialogMotion.expressiveExpand(),
                exit = DialogMotion.expressiveShrink()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onDismissError,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VideoQualityWarningDialog(
    targetSd: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (targetSd) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = if (targetSd) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (targetSd) Icons.Rounded.Sd else Icons.Rounded.Hd,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Text(
                    text = if (targetSd) "Switch to SD Quality?" else "Switch to HD Quality?",
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (targetSd) {
                        "By switching to SD mode, videos will be set to 360p by default on YouTube, Facebook, & Instagram to reduce your data consumption."
                    } else {
                        "By switching to HD mode, you can enjoy high quality videos on YouTube, Facebook, & Instagram without interruptions."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (targetSd) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.errorContainer,
                    contentColor = if (targetSd) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (targetSd) Icons.Rounded.Info else Icons.Rounded.Warning,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = if (targetSd) {
                                "Social media allowed in Fun Blaster / Unlimited Blaster package(s) will be unlimited on SD quality (360p)."
                            } else {
                                "Data will be consumed from your Anytime Data Quota or Pay as You Use."
                            },
                            style = MaterialTheme.typography.labelLarge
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
                            .height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onConfirm,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (targetSd) "Switch to SD" else "Switch to HD",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActiveDataPacksShelf(
    summary: DataQuotaSummary,
    onOpenAllPacks: () -> Unit,
    onBrowseData: (() -> Unit)?
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Compact header with direct trigger to All Data Packs sheet when multiple or depleted packs exist
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (summary.activePacks.isNotEmpty()) "Active Data" else "Data Packs",
                style = MaterialTheme.typography.titleMediumEmphasized
            )

            if (summary.totalPackCount > 1 || summary.depletedPacks.isNotEmpty()) {
                Surface(
                    onClick = onOpenAllPacks,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val chipText = when {
                            summary.depletedPacks.isNotEmpty() && summary.activePacks.size <= 1 ->
                                "${summary.depletedPacks.size} used · All"
                            else -> "All (${summary.totalPackCount})"
                        }
                        Text(text = chipText, style = MaterialTheme.typography.labelMedium)
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "View all packs",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        when {
            summary.activePacks.size == 1 -> {
                CompactDataPackCard(
                    item = summary.activePacks.first(),
                    fullWidth = true,
                    onClick = onOpenAllPacks
                )
            }
            summary.activePacks.size > 1 -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        items = summary.activePacks,
                        key = { "${it.groupTitle}_${it.pack.packageName}_${it.pack.balance}_${it.pack.validity}" }
                    ) { item ->
                        CompactDataPackCard(
                            item = item,
                            fullWidth = false,
                            onClick = onOpenAllPacks
                        )
                    }
                }
            }
            summary.fallbackSummaryItems.isNotEmpty() -> {
                if (summary.fallbackSummaryItems.size == 1) {
                    UsageSummaryCard(card = summary.fallbackSummaryItems.first())
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(summary.fallbackSummaryItems) { card ->
                            CompactQuotaChipCard(card = card)
                        }
                    }
                }
            }
            else -> {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "No active data remaining",
                                style = MaterialTheme.typography.titleSmallEmphasized
                            )
                            Text(
                                text = if (summary.depletedPacks.isNotEmpty()) {
                                    "${summary.depletedPacks.size} pack(s) used up · tap All to inspect"
                                } else {
                                    "Activate a data pack or flash offer below."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (onBrowseData != null) {
                            Surface(
                                onClick = onBrowseData,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Text(
                                    text = "Get Data",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelLargeEmphasized
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompactDataPackCard(
    item: ClassifiedDataPack,
    fullWidth: Boolean,
    onClick: () -> Unit
) {
    val pack = item.pack
    val hasTotalAndProgress = pack.showProgress && !pack.packageTotal.isNullOrBlank()
    val targetFraction = remember(pack.progress, pack.balance, pack.packageTotal) {
        computeDataProgress(pack)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        label = "compact_pack_progress"
    )
    val title = pack.packageName.trim().ifBlank { pack.tabTitleName?.trim() ?: item.groupTitle.ifBlank { "Data Pack" } }
    val categoryLabel = pack.timeRange?.trim()
        ?.takeIf { it.isNotBlank() && !it.equals(title, ignoreCase = true) }
        ?: item.groupTitle.takeIf { it.isNotBlank() && !it.equals(title, ignoreCase = true) }

    Card(
        onClick = onClick,
        modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier.width(252.dp).height(136.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = if (fullWidth) Arrangement.spacedBy(10.dp) else Arrangement.Top
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (categoryLabel != null) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                pack.validity?.takeIf(String::isNotBlank)?.let { validity ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Text(
                            text = "$validity left",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }

            if (!fullWidth) {
                Spacer(Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.isUnlimited) {
                            Icon(
                                Icons.Rounded.AllInclusive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp).padding(bottom = 2.dp)
                            )
                        }
                        Text(
                            text = pack.balance.ifBlank { "0 MB" },
                            style = MaterialTheme.typography.headlineSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                        if (pack.showPackTotal && !pack.packageTotal.isNullOrBlank()) {
                            Text(
                                text = "of ${pack.packageTotal}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp),
                                maxLines = 1
                            )
                        }
                    }
                    if (hasTotalAndProgress) {
                        Text(
                            text = "${(targetFraction * 100f).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }

                if (hasTotalAndProgress) {
                    LinearWavyProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        waveSpeed = 0.dp
                    )
                } else if (!fullWidth) {
                    Text(
                        text = if (item.isUnlimited) "Unlimited access" else "Active quota",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AllDataPacksSheetContent(
    summary: DataQuotaSummary,
    onBrowseData: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Your Data Packs", style = MaterialTheme.typography.headlineSmallEmphasized)
                Text(
                    text = buildString {
                        append("${summary.activePacks.size} active")
                        if (summary.depletedPacks.isNotEmpty()) {
                            append(" · ${summary.depletedPacks.size} used up")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (summary.hasActiveData) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        text = summary.headlineText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
        }

        if (summary.activePacks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                summary.activePacks.forEach { item ->
                    DataPackDetailRowCard(item = item)
                }
            }
        } else {
            EmptyResourceCard("No active data packs remaining right now.")
        }

        if (summary.depletedPacks.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = "Used up (${summary.depletedPacks.size})",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                summary.depletedPacks.forEach { item ->
                    DepletedPackCompactRow(item = item)
                }
            }
        }

        if (onBrowseData != null) {
            Button(
                onClick = onBrowseData,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Browse Data Packages", style = MaterialTheme.typography.titleSmallEmphasized)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DataPackDetailRowCard(item: ClassifiedDataPack) {
    val pack = item.pack
    val hasTotalAndProgress = pack.showProgress && !pack.packageTotal.isNullOrBlank()
    val targetFraction = remember(pack.progress, pack.balance, pack.packageTotal) {
        computeDataProgress(pack)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        label = "sheet_pack_progress"
    )
    val title = pack.packageName.trim().ifBlank { pack.tabTitleName?.trim() ?: item.groupTitle.ifBlank { "Data Pack" } }
    val subtitle = pack.timeRange?.trim()
        ?.takeIf { it.isNotBlank() && !it.equals(title, ignoreCase = true) }
        ?: item.groupTitle.takeIf { it.isNotBlank() && !it.equals(title, ignoreCase = true) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(text = title, style = MaterialTheme.typography.titleMediumEmphasized)
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                pack.validity?.takeIf(String::isNotBlank)?.let { validity ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Text(
                            text = "$validity left",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = pack.balance.ifBlank { "0 MB" },
                        style = MaterialTheme.typography.headlineMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (pack.showPackTotal && !pack.packageTotal.isNullOrBlank()) {
                        Text(
                            text = "of ${pack.packageTotal}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
                if (hasTotalAndProgress) {
                    Text(
                        text = "${(targetFraction * 100f).toInt()}%",
                        style = MaterialTheme.typography.labelLargeEmphasized.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }

            if (hasTotalAndProgress) {
                LinearWavyProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    waveSpeed = 0.dp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DepletedPackCompactRow(item: ClassifiedDataPack) {
    val pack = item.pack
    val title = pack.packageName.trim().ifBlank { item.groupTitle.ifBlank { "Data Pack" } }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(0.72f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val meta = buildString {
                    append(pack.balance.ifBlank { "0 MB" })
                    if (!pack.packageTotal.isNullOrBlank()) append(" of ${pack.packageTotal}")
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            pack.validity?.takeIf(String::isNotBlank)?.let { validity ->
                Text(
                    text = "Expires in $validity",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun computeDataProgress(pack: DataPackItem): Float {
    if (pack.progress > 1f) return (pack.progress / 100f).coerceIn(0f, 1f)
    if (pack.progress > 0f) return pack.progress.coerceIn(0f, 1f)
    val balMb = parseDataSizeMb(pack.balance) ?: return 0f
    val totMb = parseDataSizeMb(pack.packageTotal) ?: return 0f
    if (totMb <= 0.0) return 0f
    return (balMb / totMb).toFloat().coerceIn(0f, 1f)
}

private fun parseDataSizeMb(raw: String?): Double? {
    if (raw.isNullOrBlank()) return null
    val m = Regex("([\\d,.]+)\\s*(TB|GB|MB|KB)", RegexOption.IGNORE_CASE).find(raw) ?: return null
    val num = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
    return when (m.groupValues[2].uppercase(Locale.US)) {
        "TB" -> num * 1024.0 * 1024.0
        "GB" -> num * 1024.0
        "MB" -> num
        "KB" -> num / 1024.0
        else -> num
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompactQuotaCardShelf(
    title: String,
    emptyLabel: String,
    summary: SimpleQuotaSummary,
    onOpenUsage: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMediumEmphasized)
            Surface(
                onClick = onOpenUsage,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("History", style = MaterialTheme.typography.labelMedium)
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        when {
            summary.activeItems.size == 1 -> {
                UsageSummaryCard(card = summary.activeItems.first())
            }
            summary.activeItems.size > 1 -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(summary.activeItems) { card ->
                        CompactQuotaChipCard(card = card)
                    }
                }
            }
            else -> {
                EmptyResourceCard(emptyLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompactQuotaChipCard(card: UsageCardItem) {
    val cleanSub = cleanDialogLabel(card.subText)
    Card(
        modifier = Modifier
            .width(220.dp)
            .height(104.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = card.name.ifBlank { card.type ?: "Quota" },
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = card.quota,
                    style = MaterialTheme.typography.headlineSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (cleanSub.isNotBlank()) {
                    Text(
                        text = cleanSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UsageSummaryCard(
    card: UsageCardItem,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(24.dp)
) {
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = card.name.ifBlank { card.type ?: "Balance" },
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
                val cleanSub = cleanDialogLabel(card.subText)
                if (cleanSub.isNotBlank()) {
                    Text(
                        text = cleanSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = card.quota,
                style = MaterialTheme.typography.headlineSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun EmptyResourceCard(message: String) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OfferMiniCard(offer: NboOffer, onClick: () -> Unit) {
    val saveTag = remember(offer.title) { extractSavingsTag(offer.title) }
    val priceTag = remember(offer.title) {
        Regex("Rs\\.?\\s*[\\d,.]+", RegexOption.IGNORE_CASE).findAll(offer.title)
            .lastOrNull()?.value
    }
    val daysTag = remember(offer.title) {
        Regex("\\d+\\s+days?", RegexOption.IGNORE_CASE).find(offer.title)?.value
    }
    Card(
        onClick = onClick,
        modifier = Modifier
            .width(236.dp)
            .height(142.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(15.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (saveTag != null) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = saveTag ?: "FLASH OFFER",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (saveTag != null) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (daysTag != null) {
                    Text(
                        text = daysTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = offer.title,
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = priceTag ?: "View offer",
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecommendedPackageCard(
    pack: RecommendedPackageItem,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .width(184.dp)
            .height(198.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = pack.displayName,
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (pack.validity.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = pack.validity,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = pack.amount.ifBlank { "—" },
                style = MaterialTheme.typography.headlineMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )

            Spacer(Modifier.height(6.dp))

            val bonus = pack.bonusBadge
            if (bonus != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ) {
                    Text(
                        text = bonus,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = "Anytime data",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Spacer(Modifier.weight(1f))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = pack.displayPrice,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecommendedPackageDetailSheet(
    pack: RecommendedPackageItem,
    onDismiss: () -> Unit,
    onActivate: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(pack.displayName, style = MaterialTheme.typography.headlineSmallEmphasized)
                if (pack.validity.isNotBlank()) {
                    Text(
                        "Valid for ${pack.validity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Text(
                    text = pack.displayPrice,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        val details = pack.detailRows
        if (details.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    details.forEachIndexed { idx, row ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = row.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = row.value,
                                style = MaterialTheme.typography.titleSmallEmphasized
                            )
                        }
                    }
                }
            }
        }

        val notes = pack.noteTexts
        if (notes.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Info, null, modifier = Modifier.size(16.dp))
                        Text("Notes", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                    notes.forEach { note ->
                        Text("• $note", style = MaterialTheme.typography.bodySmall)
                    }
                }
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
                    .height(52.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = onActivate,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Activate",
                    style = MaterialTheme.typography.titleSmallEmphasized
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BannerCarousel(
    banners: List<BannerItem>,
    onBannerClick: (BannerItem) -> Unit
) {
    val carouselState = rememberCarouselState { banners.size }
    HorizontalUncontainedCarousel(
        state = carouselState,
        itemWidth = 304.dp,
        itemSpacing = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(162.dp)
    ) { idx ->
        val item = banners[idx]
        Box(
            modifier = Modifier
                .fillMaxSize()
                .maskClip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { onBannerClick(item) }
        ) {
            AsyncImage(
                model = item.imgUrl,
                contentDescription = "Dialog banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun HighlightLightboxDialog(
    imageUrl: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.82f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 20.dp, vertical = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalIconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                }
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "Highlight image preview",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 560.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceTileChip(
    tile: ServiceTileItem,
    onClick: (String) -> Unit
) {
    val label = remember(tile.label) { cleanDialogLabel(tile.label) }
    Surface(
        onClick = { onClick(label) },
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tile.icoUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF5E6F6)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = tile.icoUrl,
                        contentDescription = label,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectionPickerSheetContent(
    connections: List<ManagedConnection>,
    activeConnRef: String?,
    onPick: (ManagedConnection) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Switch Connection",
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        connections.forEachIndexed { idx, conn ->
            val selected = conn.connRef == activeConnRef
            val isLte = conn.lob.equals("LTE", ignoreCase = true)
            val cardBg = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
            val cardFg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface
            val subFg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
            else MaterialTheme.colorScheme.onSurfaceVariant

            Surface(
                shape = segmentedCardShape(idx, connections.size),
                color = cardBg,
                contentColor = cardFg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(conn) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLte) Icons.Rounded.Router else Icons.Rounded.SimCard,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = privacyName(conn.displayName),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = cardFg,
                                modifier = Modifier.privacyBlur()
                            )
                            if (conn.primaryNumber) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onTertiaryContainer
                                ) {
                                    Text(
                                        "Primary",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = privacyPhone(formatNumber(conn.connRef)),
                                style = MaterialTheme.typography.bodySmall,
                                color = subFg,
                                modifier = Modifier.privacyBlur()
                            )
                            Text(
                                text = "· ${conn.lob} ${conn.connType}" +
                                    if (conn.loyaltyLabel.isNotBlank()) " · ${conn.loyaltyLabel}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = subFg
                            )
                        }
                    }
                    if (selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Active",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

internal fun cleanDialogLabel(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return when (raw) {
        "usageSummary.remaining" -> "Remaining"
        "dashboard_v2.allPackage.dataPackages" -> "Data Packages"
        "dashboard_v2.allPackage.voicePackages" -> "Voice Packages"
        "dashboard_v2.allPackage.comboPackages" -> "Combo Packages"
        "dashboard_v2.allPackage.workAndLearn" -> "Work & Learn"
        "dashboard_v2.allPackage.socialMedia" -> "Social & Video"
        else -> {
            if (raw.contains('.')) {
                raw.substringAfterLast('.')
                    .replace(Regex("([a-z])([A-Z])"), "$1 $2")
                    .replace('_', ' ')
                    .replaceFirstChar { it.uppercase() }
            } else raw
        }
    }
}

internal fun extractSavingsTag(title: String): String? {
    val match = Regex("SAVE\\s+Rs\\.?\\s*[\\d,.]+!?", RegexOption.IGNORE_CASE).find(title)
    return match?.value?.uppercase(Locale.US)
}
