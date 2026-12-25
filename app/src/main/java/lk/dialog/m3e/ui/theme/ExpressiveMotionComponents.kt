package lk.dialog.m3e.ui.theme

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Minimum-hold press impulse (130ms default) so quick taps always reach full visual
 * expansion before springing back with a lively underdamped settle.
 */
@Composable
fun rememberExpressivePressImpulse(
    interactionSource: InteractionSource,
    minHoldMillis: Long = 130L
): State<Float> {
    val anim = remember { Animatable(0f) }
    val state = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(interactionSource) {
        var pressStartedAt = 0L
        var releaseJob: Job? = null

        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    releaseJob?.cancel()
                    pressStartedAt = System.currentTimeMillis()
                    launch {
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = 0.50f,
                                stiffness = 580f
                            )
                        ) {
                            state.floatValue = value
                        }
                    }
                }
                is PressInteraction.Release,
                is PressInteraction.Cancel -> {
                    releaseJob?.cancel()
                    val capturedStart = pressStartedAt
                    releaseJob = launch {
                        val elapsed = System.currentTimeMillis() - capturedStart
                        val remaining = (minHoldMillis - elapsed).coerceAtLeast(0L)
                        if (remaining > 0L) {
                            delay(remaining)
                        }
                        anim.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.46f,
                                stiffness = 460f
                            )
                        ) {
                            state.floatValue = value
                        }
                    }
                }
            }
        }
    }

    return state
}

private data class ExpressiveGroupParentData(
    val weight: Float = 0f,
    val fixedWidth: Dp? = null,
    val fixedWidthState: State<Dp>? = null,
    val extraRestingWidth: Dp = 0.dp,
    val expansionProgressState: State<Float>? = null,
    val extraExpansionProgressState: State<Float>? = null,
    val expandable: Boolean = true,
    val compressible: Boolean = true
) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any = this@ExpressiveGroupParentData
}

@Stable
interface ExpressiveButtonGroupScope {
    @Composable
    fun Modifier.expressiveGroupItem(
        interactionSource: InteractionSource,
        weight: Float = 0f,
        fixedWidth: Dp? = null,
        fixedWidthState: State<Dp>? = null,
        extraRestingWidth: Dp = 0.dp,
        extraExpansionProgressState: State<Float>? = null,
        expandable: Boolean = true,
        compressible: Boolean = true
    ): Modifier

    fun Modifier.expressivePassiveItem(
        weight: Float = 0f,
        fixedWidth: Dp? = null,
        fixedWidthState: State<Dp>? = null,
        extraRestingWidth: Dp = 0.dp,
        compressible: Boolean = true
    ): Modifier
}

private object ExpressiveButtonGroupScopeInstance : ExpressiveButtonGroupScope {
    @Composable
    override fun Modifier.expressiveGroupItem(
        interactionSource: InteractionSource,
        weight: Float,
        fixedWidth: Dp?,
        fixedWidthState: State<Dp>?,
        extraRestingWidth: Dp,
        extraExpansionProgressState: State<Float>?,
        expandable: Boolean,
        compressible: Boolean
    ): Modifier {
        val impulse = rememberExpressivePressImpulse(interactionSource)
        return this.then(
            ExpressiveGroupParentData(
                weight = weight,
                fixedWidth = fixedWidth,
                fixedWidthState = fixedWidthState,
                extraRestingWidth = extraRestingWidth,
                expansionProgressState = impulse,
                extraExpansionProgressState = extraExpansionProgressState,
                expandable = expandable,
                compressible = compressible
            )
        )
    }

    override fun Modifier.expressivePassiveItem(
        weight: Float,
        fixedWidth: Dp?,
        fixedWidthState: State<Dp>?,
        extraRestingWidth: Dp,
        compressible: Boolean
    ): Modifier = this.then(
        ExpressiveGroupParentData(
            weight = weight,
            fixedWidth = fixedWidth,
            fixedWidthState = fixedWidthState,
            extraRestingWidth = extraRestingWidth,
            expansionProgressState = null,
            extraExpansionProgressState = null,
            expandable = false,
            compressible = compressible
        )
    )
}

/**
 * Phase-deferred Material 3 Expressive neighbor-pushing row layout.
 * Reads animated State<T> strictly inside the Measure block (Phase 2) so spring frames
 * never trigger child recomposition while symmetrically compressing immediate neighbors
 * and keeping total row width invariant.
 */
@Composable
fun ExpressiveButtonGroupRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    expandedRatio: Float = 0.18f,
    minExpandDp: Dp = 10.dp,
    maxExpandDp: Dp = 20.dp,
    minCompressedWidthDp: Dp = 32.dp,
    onSlotsLaidOut: ((leftsPx: FloatArray, widthsPx: FloatArray) -> Unit)? = null,
    content: @Composable ExpressiveButtonGroupScope.() -> Unit
) {
    Layout(
        content = { ExpressiveButtonGroupScopeInstance.content() },
        modifier = modifier
    ) { measurables, constraints ->
        if (measurables.isEmpty()) {
            onSlotsLaidOut?.invoke(FloatArray(0), FloatArray(0))
            return@Layout layout(constraints.minWidth, constraints.minHeight) {}
        }

        val count = measurables.size
        val spacingPx = spacing.roundToPx().coerceAtLeast(0)
        val totalSpacingPx = spacingPx * (count - 1)
        val minExpandPx = minExpandDp.toPx()
        val maxExpandPx = maxExpandDp.toPx().coerceAtLeast(minExpandPx)
        val minItemFloorPx = minCompressedWidthDp.toPx().coerceAtLeast(20f)

        val itemMeta = Array(count) { idx ->
            (measurables[idx].parentData as? ExpressiveGroupParentData) ?: ExpressiveGroupParentData()
        }

        val resolvedFixedWidths = Array(count) { idx ->
            itemMeta[idx].fixedWidthState?.value ?: itemMeta[idx].fixedWidth
        }
        val itemProgress = FloatArray(count) { idx ->
            val pressP = itemMeta[idx].expansionProgressState?.value ?: 0f
            val extraP = itemMeta[idx].extraExpansionProgressState?.value ?: 0f
            val posMax = max(pressP.coerceAtLeast(0f), extraP.coerceAtLeast(0f))
            val negMin = min(pressP.coerceAtMost(0f), extraP.coerceAtMost(0f))
            posMax + negMin * (1f - posMax.coerceIn(0f, 1f))
        }

        // 1. Baseline resting widths
        val baseWidths = FloatArray(count)
        if (constraints.hasBoundedWidth) {
            val availableContentPx = (constraints.maxWidth - totalSpacingPx).coerceAtLeast(0).toFloat()
            var fixedSum = 0f
            var totalWeight = 0f

            for (i in 0 until count) {
                val meta = itemMeta[i]
                if (meta.weight > 0f) {
                    totalWeight += meta.weight
                } else {
                    val w = resolvedFixedWidths[i]?.toPx()
                        ?: (measurables[i].maxIntrinsicWidth(constraints.maxHeight).toFloat() + meta.extraRestingWidth.toPx())
                    baseWidths[i] = w.coerceAtLeast(0f)
                    fixedSum += baseWidths[i]
                }
            }

            if (fixedSum > availableContentPx && fixedSum > 0f) {
                val scale = availableContentPx / fixedSum
                for (i in 0 until count) {
                    if (itemMeta[i].weight <= 0f) baseWidths[i] *= scale
                }
                fixedSum = availableContentPx
            }

            val remainingForWeighted = (availableContentPx - fixedSum).coerceAtLeast(0f)
            if (totalWeight > 0f) {
                for (i in 0 until count) {
                    val w = itemMeta[i].weight
                    if (w > 0f) baseWidths[i] = remainingForWeighted * (w / totalWeight)
                }
            }
        } else {
            for (i in 0 until count) {
                val meta = itemMeta[i]
                val w = resolvedFixedWidths[i]?.toPx()
                    ?: (measurables[i].maxIntrinsicWidth(constraints.maxHeight).toFloat() + meta.extraRestingWidth.toPx())
                baseWidths[i] = w.coerceAtLeast(0f)
            }
        }

        // 2. Symmetric neighbor compression & rebound
        val finalWidths = baseWidths.copyOf()
        if (count >= 2) {
            for (i in 0 until count) {
                val meta = itemMeta[i]
                if (!meta.expandable) continue
                val p = itemProgress[i].coerceIn(-0.22f, 1.35f)
                if (abs(p) < 0.002f) continue

                val rawTargetExpand = (baseWidths[i] * expandedRatio).coerceIn(minExpandPx, maxExpandPx)
                val signedDelta = rawTargetExpand * p

                val leftIdx = if (i - 1 >= 0 && itemMeta[i - 1].compressible) i - 1 else -1
                val rightIdx = if (i + 1 < count && itemMeta[i + 1].compressible) i + 1 else -1
                val neighborCount = (if (leftIdx >= 0) 1 else 0) + (if (rightIdx >= 0) 1 else 0)
                if (neighborCount == 0) continue

                if (signedDelta >= 0f) {
                    val shareEach = signedDelta / neighborCount.toFloat()
                    var actualTaken = 0f

                    if (leftIdx >= 0) {
                        val floorL = min(baseWidths[leftIdx], minItemFloorPx)
                        val giveL = min(shareEach, (finalWidths[leftIdx] - floorL).coerceAtLeast(0f))
                        finalWidths[leftIdx] -= giveL
                        actualTaken += giveL
                    }
                    if (rightIdx >= 0) {
                        val floorR = min(baseWidths[rightIdx], minItemFloorPx)
                        val giveR = min(shareEach, (finalWidths[rightIdx] - floorR).coerceAtLeast(0f))
                        finalWidths[rightIdx] -= giveR
                        actualTaken += giveR
                    }

                    val unfulfilled = (signedDelta - actualTaken).coerceAtLeast(0f)
                    if (unfulfilled > 0.5f) {
                        if (leftIdx >= 0) {
                            val floorL = min(baseWidths[leftIdx], minItemFloorPx)
                            val extraL = min(unfulfilled, (finalWidths[leftIdx] - floorL).coerceAtLeast(0f))
                            finalWidths[leftIdx] -= extraL
                            actualTaken += extraL
                        } else if (rightIdx >= 0) {
                            val floorR = min(baseWidths[rightIdx], minItemFloorPx)
                            val extraR = min(unfulfilled, (finalWidths[rightIdx] - floorR).coerceAtLeast(0f))
                            finalWidths[rightIdx] -= extraR
                            actualTaken += extraR
                        }
                    }

                    finalWidths[i] += actualTaken
                } else {
                    val shrinkMag = min(
                        -signedDelta,
                        (finalWidths[i] - min(baseWidths[i], minItemFloorPx)).coerceAtLeast(0f)
                    )
                    if (shrinkMag > 0f) {
                        finalWidths[i] -= shrinkMag
                        val giveBackEach = shrinkMag / neighborCount.toFloat()
                        if (leftIdx >= 0) finalWidths[leftIdx] += giveBackEach
                        if (rightIdx >= 0) finalWidths[rightIdx] += giveBackEach
                    }
                }
            }
        }

        // 3. Measure each child once with exact animated width
        val placeables = Array(count) { i ->
            val targetPx = finalWidths[i].roundToInt().coerceAtLeast(0)
            measurables[i].measure(
                Constraints(
                    minWidth = targetPx,
                    maxWidth = targetPx,
                    minHeight = 0,
                    maxHeight = constraints.maxHeight
                )
            )
        }

        val contentWidthPx = placeables.sumOf { it.width } + totalSpacingPx
        val layoutWidth = if (constraints.hasBoundedWidth) {
            max(constraints.minWidth, min(constraints.maxWidth, contentWidthPx))
        } else {
            max(constraints.minWidth, contentWidthPx)
        }
        val maxChildHeight = placeables.maxOfOrNull { it.height } ?: 0
        val layoutHeight = maxChildHeight.coerceIn(constraints.minHeight, constraints.maxHeight)

        val childX = IntArray(count)
        if (layoutDirection == LayoutDirection.Ltr) {
            var x = 0
            for (i in 0 until count) {
                childX[i] = x
                x += placeables[i].width + spacingPx
            }
        } else {
            var x = layoutWidth
            for (i in 0 until count) {
                x -= placeables[i].width
                childX[i] = x
                x -= spacingPx
            }
        }

        onSlotsLaidOut?.invoke(
            FloatArray(count) { i -> childX[i].toFloat() },
            FloatArray(count) { i -> placeables[i].width.toFloat() }
        )

        layout(layoutWidth, layoutHeight) {
            for (i in 0 until count) {
                val placeable = placeables[i]
                val y = ((layoutHeight - placeable.height) / 2).coerceAtLeast(0)
                placeable.place(x = childX[i], y = y)
            }
        }
    }
}

/**
 * Native Android 14+ Predictive Back container.
 * Detaches the foreground screen into a clearly framed, rounded floating card as the user
 * drags from the left/right screen edge—peeling inward away from the swiped edge with live
 * vertical thumb tracking, a subtle luminous outline border (so dark-on-dark surfaces stay
 * unmistakably separated), and optional [peekContent] revealed underneath.
 */
@Composable
fun PredictiveBackContainer(
    enabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showBackdropScrim: Boolean = true,
    resetOnBack: Boolean = false,
    onDragCommitBack: (() -> Unit)? = null,
    peekContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val backProgress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var isGestureActive by remember { mutableStateOf(false) }
    var startTouchY by remember { mutableFloatStateOf(Float.NaN) }
    var currentTouchY by remember { mutableFloatStateOf(Float.NaN) }
    val cardBorderColor = MaterialTheme.colorScheme.primary

    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        isGestureActive = true
        startTouchY = Float.NaN
        currentTouchY = Float.NaN
        var peakProgress = 0f
        exitAlpha.snapTo(1f)
        try {
            progressFlow.collect { event ->
                swipeEdge = event.swipeEdge
                if (startTouchY.isNaN()) {
                    startTouchY = event.touchY
                }
                currentTouchY = event.touchY
                val p = event.progress.coerceIn(0f, 1f)
                if (p > peakProgress) peakProgress = p
                backProgress.snapTo(p)
            }
            if (resetOnBack && peakProgress > 0.05f) {
                coroutineScope {
                    launch {
                        backProgress.animateTo(
                            targetValue = 1.25f,
                            animationSpec = tween(durationMillis = 160)
                        )
                    }
                    launch {
                        exitAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 150)
                        )
                    }
                }
                (onDragCommitBack ?: onBack).invoke()
                backProgress.snapTo(0f)
                exitAlpha.snapTo(1f)
                isGestureActive = false
            } else {
                onBack()
                if (resetOnBack) {
                    backProgress.snapTo(0f)
                    exitAlpha.snapTo(1f)
                    isGestureActive = false
                }
            }
        } catch (_: CancellationException) {
            backProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f)
            )
            exitAlpha.snapTo(1f)
            isGestureActive = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Optional underlying peek screen mounted ONLY while actively dragging back
        if (peekContent != null && (isGestureActive || backProgress.value > 0.001f)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = backProgress.value.coerceIn(0f, 1f)
                        val eased = 1f - (1f - p) * (1f - p)
                        val peekScale = 0.94f + 0.06f * eased
                        scaleX = peekScale
                        scaleY = peekScale
                    }
            ) {
                peekContent()
            }
        }

        // Dimming scrim over the underlying screen that brightens smoothly as the top card peels away
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val rawP = backProgress.value
                    if (showBackdropScrim && rawP > 0.001f) {
                        val p = rawP.coerceIn(0f, 1f)
                        val eased = 1f - (1f - p) * (1f - p)
                        drawRect(Color.Black.copy(alpha = 0.42f * (1f - 0.72f * eased) * exitAlpha.value))
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val rawP = backProgress.value
                        if (rawP > 0.001f) {
                            val clampedP = rawP.coerceIn(0f, 1f)
                            val extraP = (rawP - 1f).coerceAtLeast(0f)
                            val eased = 1f - (1f - clampedP) * (1f - clampedP)
                            val scale = 1f - 0.22f * eased - 0.06f * extraP
                            scaleX = scale
                            scaleY = scale
                            alpha = exitAlpha.value
                            val isLeftEdge = swipeEdge == BackEventCompat.EDGE_LEFT
                            transformOrigin = TransformOrigin(
                                pivotFractionX = if (isLeftEdge) 0.84f else 0.16f,
                                pivotFractionY = 0.5f
                            )
                            val dir = if (isLeftEdge) 1f else -1f
                            translationX = dir * (56.dp.toPx() * eased + 72.dp.toPx() * extraP)
                            if (!startTouchY.isNaN() && !currentTouchY.isNaN()) {
                                val maxVertPx = 30.dp.toPx()
                                translationY = ((currentTouchY - startTouchY) * 0.14f)
                                    .coerceIn(-maxVertPx, maxVertPx)
                            }
                            shadowElevation = 28.dp.toPx() * eased
                            clip = true
                            shape = RoundedCornerShape((32f + 14f * eased).dp)
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        val rawP = backProgress.value
                        if (rawP > 0.001f) {
                            val p = rawP.coerceIn(0f, 1f)
                            val eased = 1f - (1f - p) * (1f - p)
                            val cornerPx = (32f + 14f * eased).dp.toPx()
                            drawRoundRect(
                                color = cardBorderColor.copy(alpha = 0.60f * eased * exitAlpha.value),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
            ) {
                content()
            }
        }
    }
}
