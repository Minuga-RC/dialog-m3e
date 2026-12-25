package lk.dialog.m3e.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Multi-part Canvas Home nav icon:
 * pitched roof hops upward, house body does volume-preserving squash-and-stretch,
 * and door scales in cleanly. Replays on tab re-tap.
 */
@Composable
fun AnimatedHomeNavIcon(
    selected: Boolean,
    triggerCount: Int,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp)
) {
    val roofHop = remember { Animatable(0f) }
    val bodySquashY = remember { Animatable(1f) }
    val doorScale = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(selected, triggerCount) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (selected || triggerCount > 0) {
            launch {
                roofHop.animateTo(-2.3f, tween(95, easing = FastOutSlowInEasing))
                roofHop.animateTo(0f, spring(dampingRatio = 0.44f, stiffness = 460f))
            }
            launch {
                bodySquashY.animateTo(0.86f, tween(80))
                bodySquashY.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 480f))
            }
            launch {
                doorScale.snapTo(0.45f)
                doorScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 500f))
            }
        }
    }

    val semanticsMod = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else modifier

    Canvas(modifier = semanticsMod) {
        val u = size.minDimension / 24f
        val hopPx = roofHop.value * u

        withTransform({
            scale(
                scaleX = 2f - bodySquashY.value,
                scaleY = bodySquashY.value,
                pivot = Offset(12f * u, 20f * u)
            )
        }) {
            if (selected) {
                val house = Path().apply {
                    moveTo(12f * u, 3.6f * u + hopPx * 0.5f)
                    lineTo(4.0f * u, 10.4f * u)
                    lineTo(4.0f * u, 19.8f * u)
                    lineTo(9.7f * u, 19.8f * u)
                    lineTo(9.7f * u, 14.0f * u)
                    lineTo(14.3f * u, 14.0f * u)
                    lineTo(14.3f * u, 19.8f * u)
                    lineTo(20.0f * u, 19.8f * u)
                    lineTo(20.0f * u, 10.4f * u)
                    close()
                }
                drawPath(path = house, color = tint, style = Fill)
                drawPath(
                    path = house,
                    color = tint,
                    style = Stroke(1.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val roofCap = Path().apply {
                    moveTo(2.8f * u, 11.1f * u + hopPx)
                    lineTo(12f * u, 3.3f * u + hopPx)
                    lineTo(21.2f * u, 11.1f * u + hopPx)
                }
                drawPath(
                    path = roofCap,
                    color = tint,
                    style = Stroke(2.3f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                val roof = Path().apply {
                    moveTo(3.0f * u, 11.0f * u + hopPx)
                    lineTo(12f * u, 3.6f * u + hopPx)
                    lineTo(21.0f * u, 11.0f * u + hopPx)
                }
                drawPath(
                    path = roof,
                    color = tint,
                    style = Stroke(2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val walls = Path().apply {
                    moveTo(5.2f * u, 10.0f * u)
                    lineTo(5.2f * u, 19.8f * u)
                    lineTo(18.8f * u, 19.8f * u)
                    lineTo(18.8f * u, 10.0f * u)
                }
                drawPath(
                    path = walls,
                    color = tint,
                    style = Stroke(1.95f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val doorH = 5.6f * u * doorScale.value
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(9.8f * u, 19.8f * u - doorH),
                    size = Size(4.4f * u, doorH),
                    cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
                    style = Stroke(width = 1.8f * u)
                )
            }
        }
    }
}

/**
 * Multi-part Canvas Offers Tag nav icon:
 * tag swings physically from its eyelet hole while two 4-point deal sparkles pop in sequentially.
 */
@Composable
fun AnimatedOffersNavIcon(
    selected: Boolean,
    triggerCount: Int,
    tint: Color,
    holeColor: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp)
) {
    val tagSwing = remember { Animatable(0f) }
    val star1Scale = remember { Animatable(if (selected) 1f else 0f) }
    val star2Scale = remember { Animatable(if (selected) 1f else 0f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(selected, triggerCount) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (selected || triggerCount > 0) {
            launch {
                tagSwing.animateTo(-22f, tween(105, easing = FastOutSlowInEasing))
                tagSwing.animateTo(12f, tween(115, easing = FastOutSlowInEasing))
                tagSwing.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 430f))
            }
            launch {
                star1Scale.snapTo(0f)
                delay(45L)
                star1Scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 520f))
            }
            launch {
                star2Scale.snapTo(0f)
                delay(105L)
                star2Scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 520f))
            }
        } else {
            launch { star1Scale.animateTo(0f, tween(130)) }
            launch { star2Scale.animateTo(0f, tween(130)) }
        }
    }

    val semanticsMod = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else modifier

    Canvas(modifier = semanticsMod) {
        val u = size.minDimension / 24f

        // Pivot around the tag's eyelet hole at (7.5u, 7.5u)
        rotate(degrees = tagSwing.value, pivot = Offset(7.5f * u, 7.5f * u)) {
            val tagPath = Path().apply {
                moveTo(3.8f * u, 5.2f * u)
                quadraticTo(3.8f * u, 3.8f * u, 5.2f * u, 3.8f * u)
                lineTo(11.3f * u, 3.8f * u)
                quadraticTo(12.2f * u, 3.8f * u, 12.9f * u, 4.5f * u)
                lineTo(19.7f * u, 11.3f * u)
                quadraticTo(20.6f * u, 12.2f * u, 19.7f * u, 13.1f * u)
                lineTo(13.1f * u, 19.7f * u)
                quadraticTo(12.2f * u, 20.6f * u, 11.3f * u, 19.7f * u)
                lineTo(4.5f * u, 12.9f * u)
                quadraticTo(3.8f * u, 12.2f * u, 3.8f * u, 11.3f * u)
                close()
            }

            if (selected) {
                drawPath(path = tagPath, color = tint, style = Fill)
                drawPath(
                    path = tagPath,
                    color = tint,
                    style = Stroke(1.3f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawCircle(color = holeColor, radius = 1.6f * u, center = Offset(7.6f * u, 7.6f * u))
            } else {
                drawPath(
                    path = tagPath,
                    color = tint,
                    style = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawCircle(color = tint, radius = 1.35f * u, center = Offset(7.6f * u, 7.6f * u))
            }
        }

        fun drawFourPointStar(cx: Float, cy: Float, r: Float, s: Float) {
            if (s <= 0.04f) return
            val sr = r * s
            val inner = sr * 0.36f
            val star = Path().apply {
                moveTo(cx, cy - sr)
                lineTo(cx + inner, cy - inner)
                lineTo(cx + sr, cy)
                lineTo(cx + inner, cy + inner)
                lineTo(cx, cy + sr)
                lineTo(cx - inner, cy + inner)
                lineTo(cx - sr, cy)
                lineTo(cx - inner, cy - inner)
                close()
            }
            drawPath(path = star, color = tint, style = Fill)
        }

        drawFourPointStar(19.2f * u, 5.6f * u, 2.2f * u, star1Scale.value)
        drawFourPointStar(5.4f * u, 18.8f * u, 1.6f * u, star2Scale.value)
    }
}

/**
 * Multi-part Canvas Notifications Bell nav icon:
 * bell dome swings physically from its top crown while the clapper bead lags behind
 * and subtle ringing wave arcs pop on selection or re-tap.
 */
@Composable
fun AnimatedNotificationsNavIcon(
    selected: Boolean,
    triggerCount: Int,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp)
) {
    val bellSwing = remember { Animatable(0f) }
    val clapperShift = remember { Animatable(0f) }
    val waveAlpha = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(selected, triggerCount) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (selected || triggerCount > 0) {
            launch {
                bellSwing.animateTo(-20f, tween(90, easing = FastOutSlowInEasing))
                bellSwing.animateTo(16f, tween(105, easing = FastOutSlowInEasing))
                bellSwing.animateTo(-8f, tween(90, easing = FastOutSlowInEasing))
                bellSwing.animateTo(0f, spring(dampingRatio = 0.44f, stiffness = 460f))
            }
            launch {
                delay(30L)
                clapperShift.animateTo(2.4f, tween(95, easing = FastOutSlowInEasing))
                clapperShift.animateTo(-1.9f, tween(105, easing = FastOutSlowInEasing))
                clapperShift.animateTo(0f, spring(dampingRatio = 0.46f, stiffness = 420f))
            }
            launch {
                waveAlpha.snapTo(0f)
                waveAlpha.animateTo(1f, tween(110, easing = FastOutSlowInEasing))
                delay(180L)
                waveAlpha.animateTo(0f, tween(220))
            }
        } else {
            launch { waveAlpha.animateTo(0f, tween(120)) }
        }
    }

    val semanticsMod = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else modifier

    Canvas(modifier = semanticsMod) {
        val u = size.minDimension / 24f
        val pivotTop = Offset(12f * u, 3.6f * u)

        // Subtle ringing sound-wave arcs on either side of the bell crown
        val wAlpha = waveAlpha.value.coerceIn(0f, 1f)
        if (wAlpha > 0.03f) {
            val arcStroke = Stroke(1.65f * u, cap = StrokeCap.Round)
            drawArc(
                color = tint.copy(alpha = 0.85f * wAlpha),
                startAngle = 152f,
                sweepAngle = 54f,
                useCenter = false,
                topLeft = Offset(2.3f * u, 5.2f * u),
                size = Size(5.6f * u, 8.8f * u),
                style = arcStroke
            )
            drawArc(
                color = tint.copy(alpha = 0.85f * wAlpha),
                startAngle = -26f,
                sweepAngle = 54f,
                useCenter = false,
                topLeft = Offset(16.1f * u, 5.2f * u),
                size = Size(5.6f * u, 8.8f * u),
                style = arcStroke
            )
        }

        // Clapper bead at the bottom with slight lagging swing
        val clapperX = (12f + clapperShift.value) * u
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = selected,
            topLeft = Offset(clapperX - 2.1f * u, 17.6f * u),
            size = Size(4.2f * u, 3.4f * u),
            style = if (selected) Fill else Stroke(1.85f * u, cap = StrokeCap.Round)
        )

        // Bell dome & top crown rotating around top pivot
        rotate(degrees = bellSwing.value, pivot = pivotTop) {
            drawCircle(color = tint, radius = 1.25f * u, center = Offset(12f * u, 3.6f * u))

            val dome = Path().apply {
                moveTo(12f * u, 4.8f * u)
                cubicTo(8.3f * u, 4.8f * u, 6.2f * u, 7.6f * u, 6.2f * u, 11.4f * u)
                lineTo(6.2f * u, 14.5f * u)
                lineTo(4.4f * u, 16.7f * u)
                quadraticTo(4.0f * u, 17.3f * u, 4.7f * u, 17.3f * u)
                lineTo(19.3f * u, 17.3f * u)
                quadraticTo(20.0f * u, 17.3f * u, 19.6f * u, 16.7f * u)
                lineTo(17.8f * u, 14.5f * u)
                lineTo(17.8f * u, 11.4f * u)
                cubicTo(17.8f * u, 7.6f * u, 15.7f * u, 4.8f * u, 12f * u, 4.8f * u)
                close()
            }

            if (selected) {
                drawPath(path = dome, color = tint, style = Fill)
                drawPath(
                    path = dome,
                    color = tint,
                    style = Stroke(1.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawPath(
                    path = dome,
                    color = tint,
                    style = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
