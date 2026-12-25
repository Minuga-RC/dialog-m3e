package lk.dialog.m3e.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import lk.dialog.m3e.data.DialogPackageItem
import lk.dialog.m3e.data.ManagedConnection
import lk.dialog.m3e.data.PackageCatalogKind
import lk.dialog.m3e.data.PackageQuotaBadge
import lk.dialog.m3e.data.PackageTabGroup
import lk.dialog.m3e.data.QuotaKind
import lk.dialog.m3e.data.formatNumber
import lk.dialog.m3e.ui.PackageBrowserState
import lk.dialog.m3e.ui.theme.ExpressiveButtonGroupRow
import lk.dialog.m3e.ui.theme.privacyBlur
import lk.dialog.m3e.ui.theme.privacyName
import lk.dialog.m3e.ui.theme.privacyPhone
import lk.dialog.m3e.ui.theme.rememberDialogHaptics

private enum class PackageSortMode(val label: String) {
    ALL("All"),
    PRICE_ASC("Price ↑"),
    PRICE_DESC("Price ↓")
}

private sealed interface PackageListRow {
    val key: String
    data class SectionHeader(val tabIndex: Int, val name: String, val count: Int) : PackageListRow {
        override val key: String = "header_$tabIndex"
    }
    data class PlanRow(val tabIndex: Int, val itemIndex: Int, val item: DialogPackageItem) : PackageListRow {
        override val key: String = "plan_${tabIndex}_${itemIndex}_${item.stableId}"
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun PackagesScreen(
    browser: PackageBrowserState,
    activeConnection: ManagedConnection?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onActivatePlan: (PackageCatalogKind, DialogPackageItem) -> Unit
) {
    val haptics = rememberDialogHaptics()
    var sortMode by remember(browser.kind) { mutableStateOf(PackageSortMode.ALL) }
    var openedPlan by remember { mutableStateOf<DialogPackageItem?>(null) }

    val listState = rememberLazyListState()
    val chipRowState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val sortedTabs: List<PackageTabGroup> = remember(browser.tabs, sortMode) {
        browser.tabs.map { tab ->
            val sorted = when (sortMode) {
                PackageSortMode.ALL -> tab.items
                PackageSortMode.PRICE_ASC -> tab.items.sortedBy { it.numericPrice }
                PackageSortMode.PRICE_DESC -> tab.items.sortedByDescending { it.numericPrice }
            }
            tab.copy(items = sorted)
        }
    }

    val totalCount = remember(sortedTabs) { sortedTabs.sumOf { it.items.size } }

    // Flatten into unified sectioned rows so ALL categories appear separated in one view,
    // and track the exact LazyColumn index of every category header for instant scroll-to-section.
    val (rows, sectionStartIndex) = remember(sortedTabs) {
        val list = mutableListOf<PackageListRow>()
        val headerPositions = mutableMapOf<Int, Int>()
        sortedTabs.forEachIndexed { tabIdx, tab ->
            headerPositions[tabIdx] = list.size
            if (sortedTabs.size > 1) {
                list.add(PackageListRow.SectionHeader(tabIdx, tab.name, tab.items.size))
            }
            tab.items.forEachIndexed { itemIdx, item ->
                list.add(PackageListRow.PlanRow(tabIdx, itemIdx, item))
            }
        }
        list to headerPositions
    }

    // Track which category section is currently at the top of the viewport (-1 = All/top)
    val activeSectionTab by remember(rows) {
        derivedStateOf {
            if (sortedTabs.size <= 1) return@derivedStateOf -1
            val firstIdx = listState.firstVisibleItemIndex
            if (firstIdx == 0 && listState.firstVisibleItemScrollOffset < 80) {
                -1
            } else {
                when (val row = rows.getOrNull(firstIdx)) {
                    is PackageListRow.SectionHeader -> row.tabIndex
                    is PackageListRow.PlanRow -> row.tabIndex
                    null -> -1
                }
            }
        }
    }

    // Keep the active category chip visible in the top chip bar as the user scrolls
    LaunchedEffect(activeSectionTab) {
        if (sortedTabs.size > 1) {
            val chipIdx = if (activeSectionTab < 0) 0 else activeSectionTab + 1
            chipRowState.animateScrollToItem(chipIdx.coerceAtLeast(0))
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
        ) {
            // Expressive Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = browser.title,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    activeConnection?.let { conn ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${privacyName(conn.displayName)} · ${privacyPhone(formatNumber(conn.connRef))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.privacyBlur()
                            )
                            Text(
                                text = "· ${conn.lob} ${conn.connType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                FilledTonalIconButton(onClick = onRetry) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload packages")
                }
            }

            if (browser.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ContainedLoadingIndicator()
                        Text(
                            text = "Loading ${browser.title.lowercase()}…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (browser.error != null && browser.tabs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, null, modifier = Modifier.size(32.dp))
                            Text(browser.error, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                // Pinned Category Jump Chips (clicking scrolls straight to that section!)
                if (sortedTabs.size > 1) {
                    LazyRow(
                        state = chipRowState,
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        item(key = "chip_all") {
                            FilterChip(
                                selected = activeSectionTab == -1,
                                onClick = {
                                    scope.launch { listState.animateScrollToItem(0) }
                                },
                                label = { Text("All ($totalCount)") },
                                shape = CircleShape
                            )
                        }
                        itemsIndexed(sortedTabs) { idx, tab ->
                            FilterChip(
                                selected = activeSectionTab == idx,
                                onClick = {
                                    val targetIdx = sectionStartIndex[idx] ?: 0
                                    scope.launch { listState.animateScrollToItem(targetIdx) }
                                },
                                label = { Text("${tab.name} (${tab.items.size})") },
                                shape = CircleShape
                            )
                        }
                    }
                }

                // Pinned Neighbor-Pushing Sort ToggleGroup (All | Price ↑ | Price ↓)
                if (totalCount > 1) {
                    ExpressiveButtonGroupRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 10.dp),
                        spacing = ButtonGroupDefaults.ConnectedSpaceBetween
                    ) {
                        PackageSortMode.entries.forEachIndexed { idx, mode ->
                            val interaction = remember { MutableInteractionSource() }
                            val shape = when (idx) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                PackageSortMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            FilledTonalToggleButton(
                                checked = sortMode == mode,
                                onCheckedChange = {
                                    if (it) {
                                        haptics.tick()
                                        sortMode = mode
                                    }
                                },
                                interactionSource = interaction,
                                modifier = Modifier.expressiveGroupItem(
                                    interactionSource = interaction,
                                    weight = 1f
                                ),
                                shapes = shape,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Unified All-Sections Scrollable List
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = rows,
                        key = { _, row -> row.key }
                    ) { _, row ->
                        when (row) {
                            is PackageListRow.SectionHeader -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = if (row.tabIndex == 0) 2.dp else 10.dp, bottom = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = row.name,
                                        style = MaterialTheme.typography.titleLargeEmphasized,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ) {
                                        Text(
                                            text = "${row.count} plans",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                            is PackageListRow.PlanRow -> {
                                PackagePlanCard(
                                    plan = row.item,
                                    onClick = { openedPlan = row.item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    openedPlan?.let { plan ->
        val sheetState = rememberBottomSheetState(
            SheetValue.Hidden,
            setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = { openedPlan = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            PackageDetailSheet(
                plan = plan,
                onDismiss = { openedPlan = null },
                onActivate = {
                    openedPlan = null
                    onActivatePlan(browser.kind, plan)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun PackagePlanCard(
    plan: DialogPackageItem,
    onClick: () -> Unit
) {
    val badges = remember(plan) {
        buildList<PackageQuotaBadge> {
            addAll(plan.volumeBadges)
            addAll(plan.voiceBadges)
            addAll(plan.extraDetailBadges)
            plan.bonusTexts.forEach { bonus ->
                add(PackageQuotaBadge("Bonus: $bonus", kind = QuotaKind.BONUS))
            }
        }
    }
    val packIcon = remember(plan) { plan.validPackIconUrl }
    val scopeHighlight = remember(plan) { plan.scopeHighlight }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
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
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Show real Dialog app icon / Netflix / YouTube / Social cluster icon right on the card!
                    if (packIcon != null) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = packIcon,
                                contentDescription = plan.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(36.dp)
                                    .padding(2.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = plan.name.ifBlank { "Dialog Plan" },
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (plan.activeStatus) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(13.dp))
                                        Text("Active", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        plan.validityText.takeIf(String::isNotBlank)?.let { validity ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = validity,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        text = plan.formattedPrice,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum")
                    )
                }
            }

            // Directly explain WHICH apps/services are included (e.g. "Unlimited for YouTube, Facebook, WhatsApp, Instagram")
            if (scopeHighlight != null) {
                Text(
                    text = scopeHighlight,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (badges.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    badges.forEach { badge ->
                        val (bg, fg) = when (badge.kind) {
                            QuotaKind.BONUS -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                            QuotaKind.APP -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
                            QuotaKind.VOICE, QuotaKind.SMS -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                            QuotaKind.DATA -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                        }
                        Surface(
                            shape = CircleShape,
                            color = bg,
                            contentColor = fg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (badge.kind == QuotaKind.APP && badge.iconUrl != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = badge.iconUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    val quotaIcon = when (badge.kind) {
                                        QuotaKind.BONUS -> Icons.Rounded.CardGiftcard
                                        QuotaKind.SMS -> Icons.Rounded.Sms
                                        QuotaKind.VOICE -> Icons.Rounded.Call
                                        else -> Icons.Rounded.DataUsage
                                    }
                                    Icon(
                                        imageVector = quotaIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = badge.text,
                                    style = MaterialTheme.typography.labelMedium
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
private fun PackageDetailSheet(
    plan: DialogPackageItem,
    onDismiss: () -> Unit,
    onActivate: () -> Unit
) {
    val packIcon = remember(plan) { plan.validPackIconUrl }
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
            Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (packIcon != null) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = packIcon,
                            contentDescription = plan.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                Column {
                    Text(plan.name, style = MaterialTheme.typography.headlineSmallEmphasized)
                    plan.validityText.takeIf(String::isNotBlank)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Text(
                    text = plan.formattedPrice,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        val details = plan.detailRows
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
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

        val notes = plan.noteTexts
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
                        Text("Plan Notes", style = MaterialTheme.typography.labelLargeEmphasized)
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
                enabled = !plan.activeStatus && plan.actions != null,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (plan.activeStatus) "Already Active" else "Activate",
                    style = MaterialTheme.typography.titleSmallEmphasized
                )
            }
        }
    }
}
