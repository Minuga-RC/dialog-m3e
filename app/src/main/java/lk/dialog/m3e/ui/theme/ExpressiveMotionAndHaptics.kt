package lk.dialog.m3e.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Material 3 Expressive spring physics presets tuned for crisp, controlled motion
 * without excessive overshoot.
 */
object DialogMotion {
    val spatialBouncyFloat = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 480f
    )

    val spatialBouncyDp = spring<Dp>(
        dampingRatio = 0.74f,
        stiffness = 460f
    )

    val slideIntOffsetSpec = spring<IntOffset>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )

    val expandSizeSpec = spring<IntSize>(
        dampingRatio = 0.80f,
        stiffness = 380f
    )

    val shrinkSizeSpec = spring<IntSize>(
        dampingRatio = 0.90f,
        stiffness = 460f
    )

    val fadeFastSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f
    )

    fun expressiveExpand(): EnterTransition =
        expandVertically(animationSpec = expandSizeSpec) + fadeIn(animationSpec = fadeFastSpec)

    fun expressiveShrink(): ExitTransition =
        shrinkVertically(animationSpec = shrinkSizeSpec) + fadeOut(animationSpec = fadeFastSpec)
}

/**
 * Differentiated Android native haptic feedback using modern API 30/34 constants
 * (SEGMENT_TICK, TOGGLE_ON/OFF, CONFIRM, REJECT) with clean fallbacks on API 28-33.
 */
@Stable
class DialogHaptics(private val view: View) {
    fun tick() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    fun toggle(checked: Boolean) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (checked) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    fun click() {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun confirm() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    fun reject() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberDialogHaptics(): DialogHaptics {
    val view = LocalView.current
    return remember(view) { DialogHaptics(view) }
}

/**
 * Crisp spring press-squish feedback driven by a component's [interactionSource].
 * Uses GPU-only graphicsLayer scaling with zero idle animations (0% CPU when untouched).
 */
fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.95f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 520f),
        label = "spring_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
