package lk.dialog.m3e.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import lk.dialog.m3e.data.DialogNotification
import lk.dialog.m3e.data.formatNumber
import lk.dialog.m3e.ui.DialogUiState
import lk.dialog.m3e.ui.theme.ExpressiveButtonGroupRow
import lk.dialog.m3e.ui.theme.privacyBlur
import lk.dialog.m3e.ui.theme.privacyName
import lk.dialog.m3e.ui.theme.privacyPhone
import lk.dialog.m3e.ui.theme.rememberDialogHaptics
import lk.dialog.m3e.ui.theme.segmentedCardShape

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun NotificationsScreen(
    state: DialogUiState,
    onRefresh: () -> Unit,
    onMarkRead: (List<String>) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotifications: (List<String>) -> Unit,
    onDeleteAll: () -> Unit
) {
    val pullState = rememberPullToRefreshState()
    val haptics = rememberDialogHaptics()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var unreadOnly by remember { mutableStateOf(false) }
    var selectedConnFilter by remember { mutableStateOf<String?>(null) }
    var openedNotif by remember { mutableStateOf<DialogNotification?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedIds = emptySet()
    }

    val filteredGroups = remember(state.notificationGroups, unreadOnly, selectedConnFilter) {
        state.notificationGroups.mapNotNull { group ->
            val items = group.notification.filter { n ->
                (!unreadOnly || !n.isRead) &&
                    (selectedConnFilter == null || n.number == selectedConnFilter)
            }
            if (items.isEmpty()) null else group.copy(notification = items)
        }
    }

    val allVisibleIds = remember(filteredGroups) {
        filteredGroups.flatMap { g -> g.notification.map { it.id } }.filter(String::isNotBlank)
    }
    val totalNotifCount = remember(state.notificationGroups) {
        state.notificationGroups.sumOf { it.notification.size }
    }

    PullToRefreshBox(
        isRefreshing = state.isLoadingNotifications && state.notificationGroups.isNotEmpty(),
        onRefresh = onRefresh,
        state = pullState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullState,
                isRefreshing = state.isLoadingNotifications && state.notificationGroups.isNotEmpty(),
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = navBottomPadding + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selectionMode) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        selectionMode = false
                                        selectedIds = emptySet()
                                    }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Cancel selection")
                                    }
                                    Text(
                                        text = "${selectedIds.size} selected",
                                        style = MaterialTheme.typography.titleMediumEmphasized
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        selectedIds = if (selectedIds.size >= allVisibleIds.size) {
                                            emptySet()
                                        } else {
                                            allVisibleIds.toSet()
                                        }
                                    }) {
                                        Icon(Icons.Rounded.SelectAll, contentDescription = "Select all")
                                    }
                                    IconButton(
                                        enabled = selectedIds.isNotEmpty(),
                                        onClick = {
                                            val ids = selectedIds.toList()
                                            selectionMode = false
                                            selectedIds = emptySet()
                                            onMarkRead(ids)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.DoneAll, contentDescription = "Mark selected read")
                                    }
                                    IconButton(
                                        enabled = selectedIds.isNotEmpty(),
                                        onClick = { confirmDeleteSelected = true }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete selected",
                                            tint = if (selectedIds.isNotEmpty()) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Notifications",
                                    style = MaterialTheme.typography.headlineLargeEmphasized,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.unreadCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${state.unreadCount} unread",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            Box {
                                FilledTonalIconButton(
                                    onClick = { showOverflowMenu = true },
                                    enabled = totalNotifCount > 0
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Notification actions")
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Mark all as read") },
                                        leadingIcon = { Icon(Icons.Rounded.DoneAll, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onMarkAllRead()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Select") },
                                        leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            selectionMode = true
                                            selectedIds = emptySet()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text("Delete all", color = MaterialTheme.colorScheme.error)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.DeleteSweep,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            confirmDeleteAll = true
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (state.isMutatingNotifications) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        val totalChips = 2 + state.connections.size
                        ExpressiveButtonGroupRow(
                            spacing = ButtonGroupDefaults.ConnectedSpaceBetween,
                            expandedRatio = 0.14f,
                            minExpandDp = 8.dp,
                            maxExpandDp = 14.dp,
                            minCompressedWidthDp = 44.dp
                        ) {
                            val allInteraction = remember { MutableInteractionSource() }
                            FilledTonalToggleButton(
                                checked = !unreadOnly && selectedConnFilter == null,
                                onCheckedChange = {
                                    haptics.tick()
                                    unreadOnly = false
                                    selectedConnFilter = null
                                },
                                interactionSource = allInteraction,
                                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                                modifier = Modifier.expressiveGroupItem(
                                    interactionSource = allInteraction,
                                    extraRestingWidth = 24.dp
                                )
                            ) {
                                Text("All", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1, softWrap = false)
                            }

                            val unreadInteraction = remember { MutableInteractionSource() }
                            FilledTonalToggleButton(
                                checked = unreadOnly,
                                onCheckedChange = {
                                    haptics.tick()
                                    unreadOnly = !unreadOnly
                                },
                                interactionSource = unreadInteraction,
                                shapes = if (totalChips == 2) ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else ButtonGroupDefaults.connectedMiddleButtonShapes(),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                                modifier = Modifier.expressiveGroupItem(
                                    interactionSource = unreadInteraction,
                                    extraRestingWidth = 24.dp
                                )
                            ) {
                                Text("Unread", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1, softWrap = false)
                            }

                            state.connections.forEachIndexed { idx, conn ->
                                val connInteraction = remember { MutableInteractionSource() }
                                val isLast = idx == state.connections.lastIndex
                                FilledTonalToggleButton(
                                    checked = selectedConnFilter == conn.connRef,
                                    onCheckedChange = {
                                        haptics.tick()
                                        selectedConnFilter = if (selectedConnFilter == conn.connRef) null else conn.connRef
                                    },
                                    interactionSource = connInteraction,
                                    shapes = if (isLast) ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else ButtonGroupDefaults.connectedMiddleButtonShapes(),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                                    modifier = Modifier.expressiveGroupItem(
                                        interactionSource = connInteraction,
                                        extraRestingWidth = 24.dp
                                    )
                                ) {
                                    Text(
                                        text = privacyName(conn.displayName),
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.privacyBlur()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.isLoadingNotifications && state.notificationGroups.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ContainedLoadingIndicator()
                    }
                }
            } else if (filteredGroups.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsNone,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (unreadOnly) "You're all caught up" else "No notifications",
                                style = MaterialTheme.typography.titleMediumEmphasized
                            )
                        }
                    }
                }
            } else {
                filteredGroups.forEach { group ->
                    item(key = "date_${group.date}") {
                        Text(
                            text = group.date.trim(),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 6.dp, top = 6.dp)
                        )
                    }
                    item(key = "group_${group.date}") {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            group.notification.forEachIndexed { idx, notif ->
                                val isChecked = notif.id in selectedIds
                                val cardBg = when {
                                    isChecked -> MaterialTheme.colorScheme.secondaryContainer
                                    !notif.isRead -> MaterialTheme.colorScheme.surfaceContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                                Surface(
                                    shape = segmentedCardShape(idx, group.notification.size),
                                    color = cardBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedIds = if (isChecked) selectedIds - notif.id else selectedIds + notif.id
                                                } else {
                                                    openedNotif = notif
                                                    if (!notif.isRead && notif.id.isNotBlank()) {
                                                        onMarkRead(listOf(notif.id))
                                                    }
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    selectionMode = true
                                                    selectedIds = setOf(notif.id)
                                                }
                                            }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        if (selectionMode) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { checked ->
                                                    selectedIds = if (checked) selectedIds + notif.id else selectedIds - notif.id
                                                },
                                                modifier = Modifier.size(24.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 6.dp)
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (!notif.isRead) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.outlineVariant
                                                    )
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = notif.title.trim(),
                                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.size(8.dp))
                                                Text(
                                                    text = notif.time,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = notif.text.trim(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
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
    }

    openedNotif?.let { n ->
        val sheetState = rememberBottomSheetState(
            SheetValue.Hidden,
            setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = { openedNotif = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (n.date.isNotBlank() || n.time.isNotBlank()) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = "${n.date} · ${n.time}".trim(' ', '·'),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    if (n.number.isNotBlank()) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Text(
                                text = privacyPhone(formatNumber(n.number)),
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .privacyBlur(),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                if (n.imageURL.isNotBlank()) {
                    AsyncImage(
                        model = n.imageURL,
                        contentDescription = n.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.75f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                }

                Text(n.title.trim(), style = MaterialTheme.typography.headlineSmallEmphasized)
                Text(
                    text = n.text.trim(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val id = n.id
                            openedNotif = null
                            if (id.isNotBlank()) onDeleteNotifications(listOf(id))
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete")
                    }
                    Button(
                        onClick = { openedNotif = null },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                    ) {
                        Text("Done", style = MaterialTheme.typography.titleSmallEmphasized)
                    }
                }
            }
        }
    }

    if (confirmDeleteSelected) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            title = { Text("Delete ${selectedIds.size} notification(s)?") },
            text = { Text("Selected notifications will be permanently removed from your Dialog account.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ids = selectedIds.toList()
                        confirmDeleteSelected = false
                        selectionMode = false
                        selectedIds = emptySet()
                        onDeleteNotifications(ids)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSelected = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("Delete all notifications?") },
            text = { Text("This will permanently delete all $totalNotifCount notifications from your Dialog account.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteAll = false
                        onDeleteAll()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete all")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
