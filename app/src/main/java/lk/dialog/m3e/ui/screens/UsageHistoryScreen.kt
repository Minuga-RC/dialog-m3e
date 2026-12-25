package lk.dialog.m3e.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lk.dialog.m3e.data.ManagedConnection
import lk.dialog.m3e.data.UsageBarDayItem
import lk.dialog.m3e.data.UsagePieChartData
import lk.dialog.m3e.data.formatNumber
import lk.dialog.m3e.ui.UsageReportState
import lk.dialog.m3e.ui.theme.ExpressiveButtonGroupRow
import lk.dialog.m3e.ui.theme.privacyBlur
import lk.dialog.m3e.ui.theme.privacyName
import lk.dialog.m3e.ui.theme.privacyPhone
import lk.dialog.m3e.ui.theme.rememberDialogHaptics
import lk.dialog.m3e.ui.theme.segmentedCardShape

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UsageHistoryScreen(
    report: UsageReportState,
    activeConnection: ManagedConnection?,
    onBack: () -> Unit,
    onChangeType: (String) -> Unit,
    onChangeRange: (String) -> Unit,
    onSelectDay: (Int) -> Unit,
    onRefresh: () -> Unit
) {
    val haptics = rememberDialogHaptics()

    val types = remember {
        listOf(
            Triple("data", "Data", Icons.Rounded.DataUsage),
            Triple("voice", "Voice", Icons.Rounded.Call),
            Triple("sms", "SMS", Icons.Rounded.Sms)
        )
    }

    val chartList = report.barChart?.chartData.orEmpty()
    val selectedDay = chartList.getOrNull(report.selectedDayIndex)
    val barRowState = rememberLazyListState()

    LaunchedEffect(report.selectedDayIndex, chartList.size) {
        if (report.selectedDayIndex in chartList.indices) {
            barRowState.animateScrollToItem((report.selectedDayIndex - 2).coerceAtLeast(0))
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
            // Top Bar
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
                        text = "Usage Report",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        maxLines = 1
                    )
                    activeConnection?.let { conn ->
                        Text(
                            text = "${privacyName(conn.displayName)} · ${privacyPhone(formatNumber(conn.connRef))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.privacyBlur()
                        )
                    }
                }
                FilledTonalIconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh usage report")
                }
            }

            // Data | Voice | SMS Neighbor-Pushing Connected ToggleButtons
            ExpressiveButtonGroupRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 8.dp),
                spacing = ButtonGroupDefaults.ConnectedSpaceBetween
            ) {
                types.forEachIndexed { idx, (key, label, icon) ->
                    val interaction = remember { MutableInteractionSource() }
                    val shape = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        types.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = report.usageType == key,
                        onCheckedChange = {
                            if (it) {
                                haptics.tick()
                                onChangeType(key)
                            }
                        },
                        interactionSource = interaction,
                        modifier = Modifier.expressiveGroupItem(
                            interactionSource = interaction,
                            weight = 1f
                        ),
                        shapes = shape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp)
                    ) {
                        Icon(icon, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(label, style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
                    }
                }
            }

            // Daily | Monthly Neighbor-Pushing Connected ToggleButtons
            val ranges = remember {
                listOf("daily" to "Daily (30 days)", "monthly" to "Monthly")
            }
            ExpressiveButtonGroupRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 10.dp),
                spacing = ButtonGroupDefaults.ConnectedSpaceBetween
            ) {
                ranges.forEachIndexed { idx, (key, label) ->
                    val interaction = remember { MutableInteractionSource() }
                    val shape = if (idx == 0) {
                        ButtonGroupDefaults.connectedLeadingButtonShapes()
                    } else {
                        ButtonGroupDefaults.connectedTrailingButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = report.rangeType == key,
                        onCheckedChange = {
                            if (it) {
                                haptics.tick()
                                onChangeRange(key)
                            }
                        },
                        interactionSource = interaction,
                        modifier = Modifier.expressiveGroupItem(
                            interactionSource = interaction,
                            weight = 1f
                        ),
                        shapes = shape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }

            if (report.isLoading && report.barChart == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ContainedLoadingIndicator()
                        Text(
                            "Loading usage report…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (report.error != null && report.barChart == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Warning, null)
                            Text(report.error, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Total Used Hero Card
                    item(key = "hero_total") {
                        val bg = MaterialTheme.colorScheme.primaryContainer
                        val fg = MaterialTheme.colorScheme.onPrimaryContainer
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = bg,
                            contentColor = fg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(Color.Transparent, fg.copy(alpha = 0.08f))))
                                    .padding(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (report.rangeType == "monthly") "Total Used (Monthly)" else "Total Used (Last 30 Days)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = fg.copy(alpha = 0.8f)
                                        )
                                        Text(
                                            text = report.barChart?.totalUsed?.trim()?.ifBlank { "0" } ?: "0",
                                            style = MaterialTheme.typography.displaySmallEmphasized.copy(fontFeatureSettings = "tnum"),
                                            color = fg
                                        )
                                    }
                                    selectedDay?.fullDate?.takeIf(String::isNotBlank)?.let { d ->
                                        Surface(
                                            shape = CircleShape,
                                            color = fg.copy(alpha = 0.14f),
                                            contentColor = fg
                                        ) {
                                            Text(
                                                text = d,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Bar Chart Card
                    if (chartList.isNotEmpty()) {
                        item(key = "bar_chart") {
                            Card(
                                shape = RoundedCornerShape(26.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.BarChart, null, tint = MaterialTheme.colorScheme.primary)
                                            Text("Tap a bar for breakdown", style = MaterialTheme.typography.titleSmallEmphasized)
                                        }
                                        selectedDay?.total?.takeIf(String::isNotBlank)?.let { t ->
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ) {
                                                Text(
                                                    text = t,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                                                )
                                            }
                                        }
                                    }

                                    LazyRow(
                                        state = barRowState,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(horizontal = 2.dp)
                                    ) {
                                        itemsIndexed(chartList) { idx, day ->
                                            UsageBarColumn(
                                                day = day,
                                                selected = idx == report.selectedDayIndex,
                                                onClick = { onSelectDay(idx) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Selected Day Breakdown
                    if (selectedDay != null) {
                        if (report.usageType == "data") {
                            val breakdown = selectedDay.parsedBreakdown
                            if (breakdown != null) {
                                item(key = "data_breakdown") {
                                    DataDayBreakdownCard(
                                        dateLabel = selectedDay.fullDate,
                                        dayTotal = selectedDay.total,
                                        packagesTotal = breakdown.packagesTotal,
                                        packageItems = breakdown.packageDetails,
                                        otherItems = breakdown.otherCategories
                                    )
                                }
                            }

                            // Per-App Breakdown (getPieChartInfo)
                            item(key = "app_breakdown") {
                                AppUsageBreakdownCard(
                                    isLoading = report.isLoadingPie,
                                    pieChart = report.pieChart
                                )
                            }
                        } else {
                            // Voice / SMS itemized call/SMS log
                            val summary = selectedDay.parsedSummary
                            if (summary != null && summary.list.isNotEmpty()) {
                                item(key = "call_sms_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = summary.title.ifBlank { selectedDay.fullDate },
                                            style = MaterialTheme.typography.titleMediumEmphasized
                                        )
                                        if (summary.subTitle.isNotBlank()) {
                                            Text(
                                                text = summary.subTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                item(key = "call_sms_list") {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        summary.list.forEachIndexed { idx, entry ->
                                            Surface(
                                                shape = segmentedCardShape(idx, summary.list.size),
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = privacyPhone(formatNumber(entry.number)),
                                                            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                                                            modifier = Modifier.privacyBlur()
                                                        )
                                                        Text(
                                                            text = listOfNotNull(
                                                                entry.time.takeIf(String::isNotBlank),
                                                                entry.duration.takeIf(String::isNotBlank)
                                                            ).joinToString(" · "),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (entry.amount.isNotBlank()) {
                                                        Text(
                                                            text = entry.amount,
                                                            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                item(key = "no_calls") {
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "No ${report.usageType} activity recorded on ${selectedDay.fullDate.ifBlank { "this period" }}.",
                                            modifier = Modifier.padding(20.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else if (chartList.isEmpty()) {
                        item(key = "empty_chart") {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No ${report.usageType} usage history recorded for this period.",
                                    modifier = Modifier.padding(24.dp),
                                    style = MaterialTheme.typography.bodyMedium,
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

@Composable
private fun UsageBarColumn(
    day: UsageBarDayItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val totalProgress = day.progressData.sumOf { it.usageProgress.toDouble() }.toFloat().coerceIn(0f, 1f)
    val barFraction = if (totalProgress > 0f) totalProgress.coerceAtLeast(0.08f) else 0.03f
    val label = day.date.ifBlank { day.fullDate.take(3) }

    Column(
        modifier = Modifier
            .width(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                else Color.Transparent
            )
            .then(
                if (selected) Modifier.border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(16.dp)
                ) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(118.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (day.progressData.isNotEmpty() && totalProgress > 0f) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(barFraction)
                        .clip(CircleShape),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    day.progressData.filter { it.usageProgress > 0f }.forEach { seg ->
                        val weight = (seg.usageProgress / totalProgress).coerceAtLeast(0.1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(weight)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else parseHexColor(seg.packColorCode) ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                )
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                fontFeatureSettings = "tnum"
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DataDayBreakdownCard(
    dateLabel: String,
    dayTotal: String?,
    packagesTotal: String,
    packageItems: List<lk.dialog.m3e.data.UsageBreakdownEntry>,
    otherItems: List<lk.dialog.m3e.data.UsageBreakdownEntry>
) {
    Card(
        shape = RoundedCornerShape(26.dp),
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateLabel.ifBlank { "Breakdown" },
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
                if (!dayTotal.isNullOrBlank()) {
                    Text(
                        text = dayTotal,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (packagesTotal.isNotBlank()) {
                BreakdownRow("Data Packages", packagesTotal, "#880066", emphasized = true)
            }
            packageItems.filter { !it.value.equals("0 KB", true) && !it.value.equals("0 MB", true) }.forEach { entry ->
                BreakdownRow("  ${entry.name}", entry.value, entry.colorHex, emphasized = false)
            }

            if (otherItems.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                otherItems.forEach { entry ->
                    BreakdownRow(entry.name, entry.value, entry.colorHex, emphasized = false)
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String, colorHex: String?, emphasized: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(colorHex) ?: MaterialTheme.colorScheme.primary)
            )
            Text(
                text = label.trim(),
                style = if (emphasized) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                else MaterialTheme.typography.bodyMedium,
                color = if (emphasized) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppUsageBreakdownCard(
    isLoading: Boolean,
    pieChart: UsagePieChartData?
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Apps, null, tint = MaterialTheme.colorScheme.primary)
                Text("Top Apps", style = MaterialTheme.typography.titleMediumEmphasized)
            }

            if (isLoading && pieChart == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ContainedLoadingIndicator()
                }
            } else if (pieChart == null || pieChart.listData.isEmpty()) {
                Text(
                    text = "No per-app breakdown available for this date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                pieChart.listData.forEachIndexed { catIdx, cat ->
                    if (catIdx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = cat.categoryName,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = cat.categoryValue,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    cat.categoryItems.forEach { app ->
                        val pct = app.percentage.toFloatOrNull()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(app.color) ?: MaterialTheme.colorScheme.secondary)
                                )
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = buildString {
                                    append(app.data)
                                    if (pct != null) append(" (${String.format("%.0f", pct)}%)")
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseHexColor(hex: String?): Color? {
    val clean = hex?.trim()?.removePrefix("#") ?: return null
    if (clean.length != 6 && clean.length != 8) return null
    return runCatching {
        val value = clean.toLong(16)
        if (clean.length == 6) Color(0xFF000000L or value) else Color(value)
    }.getOrNull()
}
