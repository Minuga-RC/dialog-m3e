package lk.dialog.m3e.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CreditCardOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import lk.dialog.m3e.data.SavedPaymentCard
import lk.dialog.m3e.data.formatNumber
import lk.dialog.m3e.ui.MIN_PAYMENT_AMOUNT_LKR
import lk.dialog.m3e.ui.PaymentOutcome
import lk.dialog.m3e.ui.PaymentRowItem
import lk.dialog.m3e.ui.PaymentState
import lk.dialog.m3e.ui.theme.DialogMotion
import lk.dialog.m3e.ui.theme.ExpressiveButtonGroupRow
import lk.dialog.m3e.ui.theme.privacyBlur
import lk.dialog.m3e.ui.theme.privacyCardExp
import lk.dialog.m3e.ui.theme.privacyCardMask
import lk.dialog.m3e.ui.theme.privacyName
import lk.dialog.m3e.ui.theme.privacyPhone
import lk.dialog.m3e.ui.theme.rememberDialogHaptics
import lk.dialog.m3e.ui.theme.segmentedCardShape
import lk.dialog.m3e.util.DeviceAuthHelper
import java.util.Locale

private val QUICK_AMOUNTS = listOf("50", "100", "200", "500", "1000")

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    state: PaymentState,
    requirePaymentAuth: Boolean = false,
    onBack: () -> Unit,
    onRefreshCards: () -> Unit,
    onToggleRow: (String) -> Unit,
    onAmountChange: (String, String) -> Unit,
    onPayForChange: (String, String) -> Unit,
    onRemoveOtherRow: (String) -> Unit,
    onAddOtherNumber: (String, () -> Unit) -> Unit,
    onClearAddNumberError: () -> Unit,
    onSelectCard: (String) -> Unit,
    onSubmitQuickPay: () -> Unit,
    onComplete3ds: (String, String) -> Unit,
    onDismissOutcome: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberDialogHaptics()
    var showCardSheet by remember { mutableStateOf(false) }
    var showAddOtherSheet by remember { mutableStateOf(false) }
    var showConfirmSheet by remember { mutableStateOf(false) }
    var paymentAuthError by remember { mutableStateOf<String?>(null) }

    val totalText = remember(state.totalAmount) {
        String.format(Locale.US, "Rs. %,.2f", state.totalAmount)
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
                .imePadding()
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onBack,
                    enabled = !state.isPaying
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reload & Pay",
                        style = MaterialTheme.typography.titleLargeEmphasized
                    )
                    Text(
                        text = "Dialog accounts · Minimum Rs. ${MIN_PAYMENT_AMOUNT_LKR.toInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalIconButton(
                    onClick = onRefreshCards,
                    enabled = !state.isPaying
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh saved cards")
                }
            }

            // Main scrollable connection rows + Add Other Number action
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Select accounts to pay",
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val selectedCount = state.checkedRows.size
                        if (selectedCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Text(
                                    text = "$selectedCount selected",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = state.rows,
                    key = { _, item -> item.number }
                ) { idx, row ->
                    PaymentConnectionRowCard(
                        row = row,
                        shape = segmentedCardShape(idx, state.rows.size),
                        enabled = !state.isPaying,
                        onToggle = { onToggleRow(row.number) },
                        onAmountChange = { onAmountChange(row.number, it) },
                        onPayForChange = { onPayForChange(row.number, it) },
                        onRemove = if (row.isOtherNumber) {
                            { onRemoveOtherRow(row.number) }
                        } else {
                            null
                        }
                    )
                }

                item(key = "add_other_spacer") {
                    Spacer(Modifier.height(10.dp))
                }

                item(key = "add_other_btn") {
                    Surface(
                        onClick = {
                            onClearAddNumberError()
                            showAddOtherSheet = true
                        },
                        enabled = !state.isPaying,
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pay or reload for others",
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Add any Dialog Mobile, HBB, or TV number",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (!state.isLoadingCards && state.cards.isEmpty() && state.cardsError == null) {
                    item(key = "no_cards_notice") {
                        Spacer(Modifier.height(10.dp))
                        val officialLaunchIntent = remember(context) {
                            context.packageManager.getLaunchIntentForPackage("net.omobio.dialogsc")
                        }
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CreditCardOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "No saved cards found",
                                        style = MaterialTheme.typography.titleSmallEmphasized
                                    )
                                }
                                Text(
                                    text = "Add a debit or credit card in the official MyDialog app first, then come back here and tap Refresh to pay with Quick Pay.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalButton(
                                        onClick = onRefreshCards,
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Refresh Cards", style = MaterialTheme.typography.labelLarge)
                                    }
                                    if (officialLaunchIntent != null) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching { context.startActivity(officialLaunchIntent) }
                                            },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open MyDialog", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.cardsError != null && state.cards.isEmpty()) {
                    item(key = "cards_err") {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                                Text(
                                    text = state.cardsError,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Pinned Expressive Bottom Checkout Dock
            PaymentBottomDock(
                state = state,
                totalText = totalText,
                requirePaymentAuth = requirePaymentAuth,
                onOpenCardPicker = { showCardSheet = true },
                onTapQuickPay = {
                    paymentAuthError = null
                    showConfirmSheet = true
                }
            )
        }
    }

    // Saved Payment Methods Bottom Sheet
    if (showCardSheet) {
        val sheetState = rememberBottomSheetState(SheetValue.Hidden)
        ModalBottomSheet(
            onDismissRequest = { showCardSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            SavedCardsPickerSheet(
                cards = state.cards,
                selectedInvId = state.selectedCard?.invId,
                isLoading = state.isLoadingCards,
                onSelect = { invId ->
                    onSelectCard(invId)
                    showCardSheet = false
                },
                onRefresh = onRefreshCards
            )
        }
    }

    // Add Other Dialog Connection Bottom Sheet
    if (showAddOtherSheet) {
        val sheetState = rememberBottomSheetState(SheetValue.Hidden)
        ModalBottomSheet(
            onDismissRequest = {
                if (!state.isValidatingNumber) showAddOtherSheet = false
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            AddOtherNumberSheet(
                isValidating = state.isValidatingNumber,
                errorMessage = state.addNumberError,
                onCancel = { showAddOtherSheet = false },
                onSubmit = { raw ->
                    onAddOtherNumber(raw) {
                        showAddOtherSheet = false
                    }
                }
            )
        }
    }

    // Quick Pay Safety Confirmation Bottom Sheet
    if (showConfirmSheet) {
        val card = state.selectedCard
        val rowsToPay = state.checkedRows.filter { it.numericAmount >= MIN_PAYMENT_AMOUNT_LKR }
        if (card != null && rowsToPay.isNotEmpty()) {
            val sheetState = rememberBottomSheetState(SheetValue.Hidden)
            ModalBottomSheet(
                onDismissRequest = { showConfirmSheet = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                ConfirmPaymentSheet(
                    rows = rowsToPay,
                    card = card,
                    totalText = totalText,
                    requirePaymentAuth = requirePaymentAuth,
                    authErrorMessage = paymentAuthError,
                    onCancel = {
                        paymentAuthError = null
                        showConfirmSheet = false
                    },
                    onConfirm = {
                        if (requirePaymentAuth) {
                            haptics.click()
                            paymentAuthError = null
                            DeviceAuthHelper.authenticate(
                                context = context,
                                title = "Authorize Quick Pay",
                                subtitle = "Pay $totalText using ${card.brandLabel} ${card.maskedShort}",
                                onSuccess = {
                                    haptics.confirm()
                                    paymentAuthError = null
                                    showConfirmSheet = false
                                    onSubmitQuickPay()
                                },
                                onCancel = { /* Stay on confirmation sheet without charging */ },
                                onError = { err ->
                                    haptics.reject()
                                    paymentAuthError = err
                                }
                            )
                        } else {
                            haptics.confirm()
                            showConfirmSheet = false
                            onSubmitQuickPay()
                        }
                    }
                )
            }
        } else {
            showConfirmSheet = false
        }
    }

    // In-Progress Payment Authorization Dialog
    if (state.isPaying) {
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
                    LoadingIndicator(modifier = Modifier.size(56.dp))
                    Text(
                        text = state.payingStage.ifBlank { "Processing payment…" },
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Please don't close the app while Dialog verifies your card transaction.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    // Outcome Handling: Success Receipt / Failure / 3DS WebView
    when (val outcome = state.outcome) {
        is PaymentOutcome.Success -> {
            PaymentSuccessDialog(
                outcome = outcome,
                onDone = {
                    onDismissOutcome()
                    onBack()
                },
                onPayAgain = onDismissOutcome
            )
        }
        is PaymentOutcome.Failure -> {
            PaymentFailureDialog(
                outcome = outcome,
                onDismiss = onDismissOutcome
            )
        }
        is PaymentOutcome.Requires3ds -> {
            ThreeDsWebViewDialog(
                url = outcome.url,
                amountDisplay = outcome.amountDisplay,
                onFinishAndVerify = {
                    onComplete3ds(outcome.trnId, outcome.amountDisplay)
                },
                onCancel = onDismissOutcome
            )
        }
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PaymentConnectionRowCard(
    row: PaymentRowItem,
    shape: Shape,
    enabled: Boolean,
    onToggle: () -> Unit,
    onAmountChange: (String) -> Unit,
    onPayForChange: (String) -> Unit,
    onRemove: (() -> Unit)?
) {
    val isLte = row.lob.equals("LTE", ignoreCase = true) || row.lob.equals("MBB", ignoreCase = true)
    val containerColor = if (row.checked) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        shape = shape,
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (row.checked) {
            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = row.checked,
                    onCheckedChange = { onToggle() },
                    enabled = enabled
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled, onClick = onToggle)
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                row.isOtherNumber -> Icons.Rounded.PersonAdd
                                isLte -> Icons.Rounded.Router
                                else -> Icons.Rounded.SimCard
                            },
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = privacyPhone(formatNumber(row.number)),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.privacyBlur()
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = privacyName(row.displayName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.privacyBlur()
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                text = if (row.isHybrid) "Hybrid"
                                else row.connType.lowercase().replaceFirstChar(Char::titlecase),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // Inline Rs. Amount Field
                OutlinedTextField(
                    value = row.amountText,
                    onValueChange = onAmountChange,
                    enabled = enabled,
                    prefix = {
                        Text(
                            text = "Rs ",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    placeholder = {
                        Text(
                            text = "50+",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    },
                    isError = row.isBelowMinimum,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.titleSmallEmphasized,
                    modifier = Modifier.width(126.dp)
                )

                if (onRemove != null) {
                    IconButton(
                        onClick = onRemove,
                        enabled = enabled,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Remove number",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Validation message if below minimum Rs. 50
            AnimatedVisibility(visible = row.isBelowMinimum) {
                Text(
                    text = "Minimum reload / payment amount is Rs. ${MIN_PAYMENT_AMOUNT_LKR.toInt()}.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }

            // Hybrid Bill vs Prepaid Toggle + 1-Tap Quick Amount Chips when row is checked
            val rowHaptics = rememberDialogHaptics()
            AnimatedVisibility(
                visible = row.checked,
                enter = DialogMotion.expressiveExpand(),
                exit = DialogMotion.expressiveShrink()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (row.isHybrid) {
                        ExpressiveButtonGroupRow(
                            modifier = Modifier.fillMaxWidth(),
                            spacing = ButtonGroupDefaults.ConnectedSpaceBetween
                        ) {
                            val billInteraction = remember { MutableInteractionSource() }
                            val topupInteraction = remember { MutableInteractionSource() }
                            FilledTonalToggleButton(
                                checked = row.payFor == "monthly",
                                onCheckedChange = {
                                    if (it) {
                                        rowHaptics.tick()
                                        onPayForChange("monthly")
                                    }
                                },
                                enabled = enabled,
                                interactionSource = billInteraction,
                                modifier = Modifier.expressiveGroupItem(
                                    interactionSource = billInteraction,
                                    weight = 1f
                                ),
                                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                                contentPadding = PaddingValues(vertical = 6.dp)
                            ) {
                                Text("Pay Bill", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            FilledTonalToggleButton(
                                checked = row.payFor == "topup",
                                onCheckedChange = {
                                    if (it) {
                                        rowHaptics.tick()
                                        onPayForChange("topup")
                                    }
                                },
                                enabled = enabled,
                                interactionSource = topupInteraction,
                                modifier = Modifier.expressiveGroupItem(
                                    interactionSource = topupInteraction,
                                    weight = 1f
                                ),
                                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                                contentPadding = PaddingValues(vertical = 6.dp)
                            ) {
                                Text("Prepaid Top-up", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QUICK_AMOUNTS.forEach { preset ->
                            val isChosen = row.amountText == preset
                            if (isChosen) {
                                Surface(
                                    onClick = {
                                        rowHaptics.tick()
                                        onAmountChange(preset)
                                    },
                                    enabled = enabled,
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ) {
                                    Text(
                                        text = "Rs. $preset",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            } else {
                                SuggestionChip(
                                    onClick = {
                                        rowHaptics.tick()
                                        onAmountChange(preset)
                                    },
                                    enabled = enabled,
                                    label = {
                                        Text(
                                            text = "Rs. $preset",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp)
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
private fun PaymentBottomDock(
    state: PaymentState,
    totalText: String,
    requirePaymentAuth: Boolean,
    onOpenCardPicker: () -> Unit,
    onTapQuickPay: () -> Unit
) {
    val selectedCard = state.selectedCard

    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Total Amount Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total amount",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.hasBelowMinRow) {
                        Text(
                            text = "Each selected number must be at least Rs. ${MIN_PAYMENT_AMOUNT_LKR.toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (state.checkedRows.isEmpty()) {
                        Text(
                            text = "Select at least one connection",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = totalText,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Pay Using Card Picker + Quick Pay Primary Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenCardPicker,
                    enabled = !state.isPaying,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (state.isLoadingCards && selectedCard == null) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.CreditCard,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pay using",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when {
                                    selectedCard != null -> "${selectedCard.brandLabel} ${privacyCardMask(selectedCard.maskedShort)}"
                                    state.isLoadingCards -> "Loading cards…"
                                    else -> "No saved cards"
                                },
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.privacyBlur(enabled = selectedCard != null)
                            )
                        }

                        Icon(
                            Icons.Rounded.ExpandLess,
                            contentDescription = "Choose saved card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Button(
                    onClick = onTapQuickPay,
                    enabled = state.canQuickPay,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 15.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(
                        imageVector = if (requirePaymentAuth) Icons.Rounded.Fingerprint else Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Quick Pay",
                        style = MaterialTheme.typography.titleSmallEmphasized
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SavedCardsPickerSheet(
    cards: List<SavedPaymentCard>,
    selectedInvId: String?,
    isLoading: Boolean,
    onSelect: (String) -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Saved payment cards",
                    style = MaterialTheme.typography.titleLargeEmphasized
                )
                Text(
                    text = "Select a card from your Dialog wallet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalIconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh cards")
            }
        }

        if (isLoading && cards.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator()
            }
        } else if (cards.isEmpty()) {
            val ctx = LocalContext.current
            val officialLaunchIntent = remember(ctx) {
                ctx.packageManager.getLaunchIntentForPackage("net.omobio.dialogsc")
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "No saved cards found in your Dialog wallet. Please add a card using the official MyDialog app first, then come back here and tap Refresh.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (officialLaunchIntent != null) {
                        OutlinedButton(
                            onClick = { runCatching { ctx.startActivity(officialLaunchIntent) } },
                            shape = CircleShape
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open MyDialog")
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cards.forEachIndexed { idx, card ->
                    val isSelected = card.invId == selectedInvId
                    val container = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val content = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    Surface(
                        onClick = { if (!card.isExpired) onSelect(card.invId) },
                        enabled = !card.isExpired,
                        shape = segmentedCardShape(idx, cards.size),
                        color = container,
                        contentColor = content,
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
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                contentColor = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            ) {
                                Text(
                                    text = card.cardType.ifBlank { "CARD" }.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = privacyCardMask(card.cardNumberMask.ifBlank { card.maskedShort }),
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    modifier = Modifier.privacyBlur()
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (card.expDate.isNotBlank()) {
                                        Text(
                                            text = "EXP ${privacyCardExp(card.expDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = content.copy(alpha = 0.78f),
                                            modifier = Modifier.privacyBlur()
                                        )
                                    }
                                    if (card.defaultCard) {
                                        Text(
                                            text = "• Default",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = content.copy(alpha = 0.9f)
                                        )
                                    }
                                    if (card.isExpired) {
                                        Text(
                                            text = "• Expired",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = content,
                                    modifier = Modifier.size(22.dp)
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
private fun AddOtherNumberSheet(
    isValidating: Boolean,
    errorMessage: String?,
    onCancel: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var inputNumber by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Pay or reload for others",
            style = MaterialTheme.typography.titleLargeEmphasized
        )
        Text(
            text = "Enter any Dialog Mobile, Home Broadband, or TV connection number. We'll verify the connection type before adding it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = inputNumber,
            onValueChange = { inputNumber = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(14) },
            enabled = !isValidating,
            label = { Text("Dialog connection number") },
            placeholder = { Text("e.g. 077 123 4567") },
            isError = errorMessage != null,
            supportingText = if (errorMessage != null) {
                { Text(errorMessage, color = MaterialTheme.colorScheme.error) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !isValidating,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = { onSubmit(inputNumber) },
                enabled = !isValidating && inputNumber.count(Char::isDigit) >= 8,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1.3f)
                    .height(50.dp)
            ) {
                if (isValidating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Verifying…")
                } else {
                    Text("Verify & Add")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConfirmPaymentSheet(
    rows: List<PaymentRowItem>,
    card: SavedPaymentCard,
    totalText: String,
    requirePaymentAuth: Boolean,
    authErrorMessage: String?,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Confirm Quick Pay",
                style = MaterialTheme.typography.titleLargeEmphasized
            )
            if (requirePaymentAuth) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Auth required",
                            style = MaterialTheme.typography.labelSmallEmphasized
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${privacyName(row.displayName)} · ${privacyPhone(formatNumber(row.number))}",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                modifier = Modifier.privacyBlur()
                            )
                            Text(
                                text = "${row.lob} ${row.connType}" + if (row.isHybrid) {
                                    " (${if (row.payFor == "monthly") "Bill" else "Prepaid"})"
                                } else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "Rs. %,.2f", row.numericAmount),
                            style = MaterialTheme.typography.titleSmallEmphasized
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Card",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${card.brandLabel} ${privacyCardMask(card.cardNumberMask.ifBlank { card.maskedShort })}",
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        modifier = Modifier.privacyBlur()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total charge",
                        style = MaterialTheme.typography.titleSmallEmphasized
                    )
                    Text(
                        text = totalText,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (!authErrorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = authErrorMessage,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = if (requirePaymentAuth) Icons.Rounded.Fingerprint else Icons.Rounded.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (requirePaymentAuth) "Verify & Pay $totalText" else "Pay $totalText",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PaymentSuccessDialog(
    outcome: PaymentOutcome.Success,
    onDone: () -> Unit,
    onPayAgain: () -> Unit
) {
    Dialog(onDismissRequest = onPayAgain) {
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
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Text(
                    text = "Payment successful",
                    style = MaterialTheme.typography.titleLargeEmphasized
                )
                Text(
                    text = outcome.amountDisplay,
                    style = MaterialTheme.typography.displaySmallEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Paid using ${outcome.cardLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (outcome.transactionId.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Transaction ID",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = outcome.transactionId,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        outcome.entries.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = privacyPhone(formatNumber(entry.accNo)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.privacyBlur()
                                )
                                Text(
                                    text = entry.amount,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onPayAgain,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pay another")
                    }
                    Button(
                        onClick = onDone,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PaymentFailureDialog(
    outcome: PaymentOutcome.Failure,
    onDismiss: () -> Unit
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Text(
                    text = outcome.title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = outcome.message,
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

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThreeDsWebViewDialog(
    url: String,
    amountDisplay: String,
    onFinishAndVerify: () -> Unit,
    onCancel: () -> Unit
) {
    var pageLoading by remember { mutableStateOf(true) }
    var hasClosed by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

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

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalIconButton(onClick = onCancel) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel bank verification")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bank OTP Verification",
                            style = MaterialTheme.typography.titleMediumEmphasized
                        )
                        Text(
                            text = "$amountDisplay · 3D Secure",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (!hasClosed) {
                                hasClosed = true
                                onFinishAndVerify()
                            }
                        },
                        shape = CircleShape
                    ) {
                        Text("Verify")
                    }
                }

                if (pageLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.setSupportMultipleWindows(false)
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(
                                    view: WebView?,
                                    startedUrl: String?,
                                    favicon: Bitmap?
                                ) {
                                    pageLoading = true
                                }

                                override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                                    pageLoading = false
                                    // Matches MyDialog's PaymentWebView._navEventHandler:
                                    // wait until mobile/close finishes loading, then poll getCardPaymentStatus.
                                    if (!hasClosed && finishedUrl?.contains("mobile/close", ignoreCase = true) == true) {
                                        hasClosed = true
                                        onFinishAndVerify()
                                    }
                                }
                            }
                            webViewRef = this
                            loadUrl(url)
                        }
                    }
                )
            }
        }
    }
}
