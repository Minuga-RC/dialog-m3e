package lk.dialog.m3e.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lk.dialog.m3e.data.AccountTransactionItem
import lk.dialog.m3e.data.ManagedConnection
import lk.dialog.m3e.data.TransactionFilterType
import lk.dialog.m3e.data.formatNumber
import lk.dialog.m3e.ui.TransactionsState
import lk.dialog.m3e.ui.theme.ExpressiveButtonGroupRow
import lk.dialog.m3e.ui.theme.looksLikePhoneNumber
import lk.dialog.m3e.ui.theme.privacyBlur
import lk.dialog.m3e.ui.theme.privacyName
import lk.dialog.m3e.ui.theme.privacyPhone
import lk.dialog.m3e.ui.theme.privacyTxTitle
import lk.dialog.m3e.ui.theme.rememberDialogHaptics
import lk.dialog.m3e.ui.theme.segmentedCardShape
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TransactionsScreen(
    txState: TransactionsState,
    activeConnection: ManagedConnection?,
    onBack: () -> Unit,
    onSelectFilter: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val haptics = rememberDialogHaptics()

    val defaultTypes = remember {
        listOf(
            TransactionFilterType("All", "credit"),
            TransactionFilterType("Recharge", "recharge"),
            TransactionFilterType("Reload loan", "reload"),
            TransactionFilterType("Data loan", "data"),
            TransactionFilterType("Misc charges", "adjustment"),
            TransactionFilterType("Autopay", "autopay")
        )
    }
    val filterTypes = txState.types.ifEmpty { defaultTypes }

    val groupedByDate = remember(txState.items) {
        txState.items.groupBy { it.dateSingle.ifBlank { it.date.substringBefore(' ') } }
            .entries.toList()
    }

    val (totalCredit, totalDebit) = remember(txState.items) {
        var c = 0.0
        var d = 0.0
        txState.items.forEach { item ->
            if (item.isCredit) c += item.numericAmount else d += item.numericAmount
        }
        c to d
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
                    Text("Transactions", style = MaterialTheme.typography.titleLargeEmphasized)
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
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh transactions")
                }
            }

            // Expressive Connected Filter Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 2.dp)
                    .padding(bottom = 10.dp)
            ) {
                ExpressiveButtonGroupRow(
                    spacing = ButtonGroupDefaults.ConnectedSpaceBetween,
                    expandedRatio = 0.14f,
                    minExpandDp = 8.dp,
                    maxExpandDp = 14.dp,
                    minCompressedWidthDp = 44.dp
                ) {
                    filterTypes.forEachIndexed { idx, f ->
                        val interaction = remember { MutableInteractionSource() }
                        val shapes = when {
                            filterTypes.size == 1 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            idx == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            idx == filterTypes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        FilledTonalToggleButton(
                            checked = txState.filterType == f.value,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    haptics.tick()
                                    onSelectFilter(f.value)
                                }
                            },
                            interactionSource = interaction,
                            shapes = shapes,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                            modifier = Modifier.expressiveGroupItem(
                                interactionSource = interaction,
                                extraRestingWidth = 24.dp
                            )
                        ) {
                            Text(
                                text = f.text,
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (txState.isLoading && txState.items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ContainedLoadingIndicator()
                        Text(
                            "Loading transactions…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (txState.error != null && txState.items.isEmpty()) {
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
                            Text(txState.error, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else if (txState.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ReceiptLong,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text("No transactions found", style = MaterialTheme.typography.titleMediumEmphasized)
                            Text(
                                "Try selecting a different category above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Totals Summary Row
                    item(key = "summary") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "Recharges & Credits",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "+ Rs. %,.2f", totalCredit),
                                        style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                                        color = Color(0xFF2E9E5B)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "Charges & Deductions",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "- Rs. %,.2f", totalDebit),
                                        style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    // Date-Grouped Segmented Cards
                    groupedByDate.forEach { (dateLabel, itemsForDay) ->
                        item(key = "date_$dateLabel") {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                            )
                        }
                        item(key = "group_$dateLabel") {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                itemsForDay.forEachIndexed { idx, tx ->
                                    TransactionRowCard(
                                        tx = tx,
                                        shape = segmentedCardShape(idx, itemsForDay.size)
                                    )
                                }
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
private fun TransactionRowCard(
    tx: AccountTransactionItem,
    shape: androidx.compose.ui.graphics.Shape
) {
    val creditColor = Color(0xFF2E9E5B)
    val debitColor = MaterialTheme.colorScheme.error
    val accent = if (tx.isCredit) creditColor else debitColor

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (tx.isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = privacyTxTitle(tx.displayTitle),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.privacyBlur(enabled = looksLikePhoneNumber(tx.displayTitle))
                )
                Text(
                    text = listOfNotNull(
                        tx.timeSingle.takeIf(String::isNotBlank),
                        tx.type.takeIf(String::isNotBlank)
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = tx.displayAmount,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                color = accent
            )
        }
    }
}
