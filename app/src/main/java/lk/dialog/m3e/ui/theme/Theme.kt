package lk.dialog.m3e.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import lk.dialog.m3e.data.AppPreferences
import lk.dialog.m3e.data.ThemePreference

// Expressive Dialog Crimson Red & Warm Gold fallback palette (used when Material You Dynamic Color is OFF)
private val DialogLightColors = lightColorScheme(
    primary = Color(0xFFC4103B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF400010),
    secondary = Color(0xFF8C2D46),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9E1),
    onSecondaryContainer = Color(0xFF390717),
    tertiary = Color(0xFFB35F00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDB7),
    onTertiaryContainer = Color(0xFF3B1B00),
    background = Color(0xFFFFF8F8),
    onBackground = Color(0xFF23191B),
    surface = Color(0xFFFFF8F8),
    onSurface = Color(0xFF23191B),
    surfaceVariant = Color(0xFFF5DDE1),
    onSurfaceVariant = Color(0xFF534346),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDF0F1),
    surfaceContainer = Color(0xFFF8E9EB),
    surfaceContainerHigh = Color(0xFFF3E2E4),
    surfaceContainerHighest = Color(0xFFEDDCE0),
    outline = Color(0xFF867276),
    outlineVariant = Color(0xFFD9C0C5),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DialogDarkColors = darkColorScheme(
    primary = Color(0xFFFFB2BF),
    onPrimary = Color(0xFF66001E),
    primaryContainer = Color(0xFF9E0B32),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFE5B8C1),
    onSecondary = Color(0xFF4A252E),
    secondaryContainer = Color(0xFF662738),
    onSecondaryContainer = Color(0xFFFFD9E1),
    tertiary = Color(0xFFFFB861),
    onTertiary = Color(0xFF472500),
    tertiaryContainer = Color(0xFF683800),
    onTertiaryContainer = Color(0xFFFFDDB7),
    background = Color(0xFF181113),
    onBackground = Color(0xFFF0DFE2),
    surface = Color(0xFF181113),
    onSurface = Color(0xFFF0DFE2),
    surfaceVariant = Color(0xFF534346),
    onSurfaceVariant = Color(0xFFD9C0C5),
    surfaceContainerLowest = Color(0xFF120C0E),
    surfaceContainerLow = Color(0xFF22191B),
    surfaceContainer = Color(0xFF271D20),
    surfaceContainerHigh = Color(0xFF32272A),
    surfaceContainerHighest = Color(0xFF3D3135),
    outline = Color(0xFFA18B90),
    outlineVariant = Color(0xFF534346),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DialogM3ETheme(
    preferences: AppPreferences,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val localConfig = LocalConfiguration.current
    val appConfig = context.applicationContext.resources.configuration
    // Check both activity and application uiMode so Chromium WebView's resource-loading
    // bug (which resets Activity uiMode to NIGHT_NO) cannot flip the Compose theme to light.
    val systemDark = ((localConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES) ||
        ((appConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)

    val darkTheme = when (preferences.theme) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }
    val colorScheme = when {
        preferences.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DialogDarkColors
        else -> DialogLightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = ExpressiveShapes
    ) {
        CompositionLocalProvider(LocalPrivacyBlur provides preferences.blurPersonalInfo) {
            content()
        }
    }
}

val LocalPrivacyBlur = staticCompositionLocalOf { false }

private val phoneNumberLikeRegex = Regex("(?<!\\d)(?:\\+?94|0)?\\d{2,3}[\\s-]?\\d{3}[\\s-]?\\d{4}(?!\\d)")

fun looksLikePhoneNumber(text: String): Boolean = phoneNumberLikeRegex.containsMatchIn(text)

/**
 * Replaces personal info with fixed-length decoy strings BEFORE rendering so zero real
 * characters ever reach the GPU, screenshots, or screen recordings (defeating de-blur/Depix).
 */
fun redactPrivacyName(raw: String, active: Boolean): String {
    if (!active || raw.isBlank()) return raw
    val first = raw.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: 'D'
    return "${first}•nice69"
}

fun redactPrivacyPhone(raw: String, active: Boolean): String {
    if (!active || raw.isBlank()) return raw
    return "077 696 9420"
}

fun redactPrivacyDeviceId(raw: String, active: Boolean): String {
    if (!active || raw.isBlank()) return raw
    return "694206969"
}

fun redactPrivacyCardMask(raw: String, active: Boolean): String {
    if (!active || raw.isBlank()) return raw
    return "•••• 6969"
}

fun redactPrivacyCardExp(raw: String, active: Boolean): String {
    if (!active || raw.isBlank()) return raw
    return "04/20"
}

@Composable
fun privacyName(raw: String): String = redactPrivacyName(raw, LocalPrivacyBlur.current)

@Composable
fun privacyPhone(raw: String): String = redactPrivacyPhone(raw, LocalPrivacyBlur.current)

@Composable
fun privacyDeviceId(raw: String): String = redactPrivacyDeviceId(raw, LocalPrivacyBlur.current)

@Composable
fun privacyCardMask(raw: String): String = redactPrivacyCardMask(raw, LocalPrivacyBlur.current)

@Composable
fun privacyCardExp(raw: String): String = redactPrivacyCardExp(raw, LocalPrivacyBlur.current)

@Composable
fun privacyTxTitle(raw: String): String =
    if (LocalPrivacyBlur.current && looksLikePhoneNumber(raw)) "077 696 9420" else raw

/**
 * Applies a soft RenderEffect Gaussian blur (Android 12+) on top of redacted decoy strings
 * whenever the user has enabled Settings -> Blur Personal Info.
 */
fun Modifier.privacyBlur(
    radius: Dp = 8.dp,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled || !LocalPrivacyBlur.current) {
        this
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        this.alpha(0.35f)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Signature Material 3 Expressive segmented card list geometry:
 * outer edges are generously rounded (24dp) while adjacent inner corners tighten (6dp).
 */
fun segmentedCardShape(index: Int, totalCount: Int): Shape {
    if (totalCount <= 1) return RoundedCornerShape(24.dp)
    return when (index) {
        0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        totalCount - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(6.dp)
    }
}
