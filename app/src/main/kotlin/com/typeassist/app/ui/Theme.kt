package com.typeassist.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.typeassist.app.R

/**
 * ============================== THEME ==============================
 *
 * One identity, three appearances: Light, Dark and AMOLED black. Everything the UI draws comes from
 * here - the palettes in `ThemePalettes`, the type scale below, the shape ladder and the spacing
 * tokens. Screens are expected to use the tokens; raw `Color(0x...)`, raw `fontSize = ...sp` and
 * ad-hoc corner radii are what made the old UI feel assembled rather than designed, and they are
 * deliberately not part of this file's vocabulary.
 *
 * The accent is a single lime hue (see `LimeScale`). Dark themes draw it at the luminous end, the
 * light theme draws it at the deep end, so the product reads the same in both.
 */

/** Extra roles Material 3 has no slot for. Reached through [AppTheme.extra]. */
data class AppExtraColors(
    /** Positive confirmations: service active, provider connected, permissions granted. */
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    /** Attention without failure: recommended-but-optional items, skipped stability settings. */
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    /** A soft lime wash for a selected row or an accent-tinted panel. */
    val accentSoft: Color,
    /** Text/icon colour that sits on [accentSoft]. */
    val onAccentSoft: Color,
    /** Hairline used for the 1dp borders that separate grouped rows. */
    val hairline: Color
)

private fun lightExtras(ramp: AccentRamp) = AppExtraColors(
    success = Color(0xFF2E6A1F),
    successContainer = Color(0xFFE2F4DC),
    onSuccessContainer = Color(0xFF16330D),
    warning = Color(0xFF7A5A12),
    warningContainer = Color(0xFFF7EBCB),
    onWarningContainer = Color(0xFF2A1F04),
    accentSoft = Color(ramp.c100),
    onAccentSoft = Color(ramp.c900),
    hairline = Color(0xFFDDE0DA)
)

private fun darkExtras(ramp: AccentRamp) = AppExtraColors(
    success = Color(0xFF8FE07A),
    successContainer = Color(0xFF162B14),
    onSuccessContainer = Color(0xFFB7F0A6),
    warning = Color(0xFFE8C67A),
    warningContainer = Color(0xFF33280F),
    onWarningContainer = Color(0xFFF6E5BE),
    accentSoft = Color(ramp.c900),
    onAccentSoft = Color(ramp.c200),
    hairline = Color(0xFF31353D)
)

private val LocalAppExtraColors = staticCompositionLocalOf {
    darkExtras(AccentPresets.forId(null).ramp)
}

private val LocalVisualStyle = staticCompositionLocalOf { VisualStyle.Graphite }

val MaterialTheme.visualStyle: VisualStyle
    @Composable @ReadOnlyComposable get() = LocalVisualStyle.current

private fun lightScheme(surfaces: SurfacePalette, ramp: AccentRamp): ColorScheme = lightColorScheme(
    primary = Color(ramp.c700),
    onPrimary = Color.White,
    primaryContainer = Color(ramp.c100),
    onPrimaryContainer = Color(ramp.c900),
    inversePrimary = Color(ramp.c300),
    secondary = Color(0xFF4A5058),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7EAE4),
    onSecondaryContainer = Color(0xFF1B1E22),
    tertiary = Color(0xFF7A5A12),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF7EBCB),
    onTertiaryContainer = Color(0xFF2A1F04),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(surfaces.background),
    onBackground = Color(surfaces.onBackground),
    surface = Color(surfaces.surface),
    onSurface = Color(surfaces.onSurface),
    surfaceVariant = Color(surfaces.surfaceVariant),
    onSurfaceVariant = Color(surfaces.onSurfaceVariant),
    outline = Color(surfaces.outline),
    outlineVariant = Color(surfaces.outlineVariant),
    scrim = Color(0xFF15171A),
    inverseSurface = Color(0xFF2B2E33),
    inverseOnSurface = Color(0xFFF2F3F6),
    surfaceDim = Color(surfaces.surfaceDim),
    surfaceBright = Color(surfaces.surfaceBright),
    surfaceContainerLowest = Color(surfaces.surfaceContainerLowest),
    surfaceContainerLow = Color(surfaces.surfaceContainerLow),
    surfaceContainer = Color(surfaces.surfaceContainer),
    surfaceContainerHigh = Color(surfaces.surfaceContainerHigh),
    surfaceContainerHighest = Color(surfaces.surfaceContainerHighest)
)

private fun darkScheme(surfaces: SurfacePalette, ramp: AccentRamp): ColorScheme = darkColorScheme(
    primary = Color(ramp.c300),
    onPrimary = Color(ramp.c950),
    primaryContainer = Color(ramp.c900),
    onPrimaryContainer = Color(ramp.c200),
    inversePrimary = Color(ramp.c700),
    secondary = Color(0xFFAEB6C2),
    onSecondary = Color(0xFF1B1E22),
    secondaryContainer = Color(0xFF24272D),
    onSecondaryContainer = Color(0xFFDDE1E8),
    tertiary = Color(0xFFE8C67A),
    onTertiary = Color(0xFF3A2C0B),
    tertiaryContainer = Color(0xFF33280F),
    onTertiaryContainer = Color(0xFFF6E5BE),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3A0F0C),
    errorContainer = Color(0xFF471210),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(surfaces.background),
    onBackground = Color(surfaces.onBackground),
    surface = Color(surfaces.surface),
    onSurface = Color(surfaces.onSurface),
    surfaceVariant = Color(surfaces.surfaceVariant),
    onSurfaceVariant = Color(surfaces.onSurfaceVariant),
    outline = Color(surfaces.outline),
    outlineVariant = Color(surfaces.outlineVariant),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFECEEF2),
    inverseOnSurface = Color(0xFF15171A),
    surfaceDim = Color(surfaces.surfaceDim),
    surfaceBright = Color(surfaces.surfaceBright),
    surfaceContainerLowest = Color(surfaces.surfaceContainerLowest),
    surfaceContainerLow = Color(surfaces.surfaceContainerLow),
    surfaceContainer = Color(surfaces.surfaceContainer),
    surfaceContainerHigh = Color(surfaces.surfaceContainerHigh),
    surfaceContainerHighest = Color(surfaces.surfaceContainerHighest)
)

/** AMOLED keeps the Dark accents and swaps in the true-black surfaces. */

/** The colour scheme for a stored Appearance value, with System resolved against the device. */
private fun appColorScheme(resolvedMode: String, ramp: AccentRamp): ColorScheme =
    when (resolvedMode) {
        AppThemeMode.DARK -> darkScheme(ThemePalettes.DARK, ramp)
        AppThemeMode.AMOLED -> darkScheme(ThemePalettes.AMOLED, ramp)
        else -> lightScheme(ThemePalettes.LIGHT, ramp)
    }

/** Matching extras for a resolved mode. */
private fun appExtraColors(resolvedMode: String, ramp: AccentRamp): AppExtraColors =
    when (resolvedMode) {
        AppThemeMode.DARK -> darkExtras(ramp)
        // AMOLED keeps the dark accents but sinks the soft accent almost to black.
        AppThemeMode.AMOLED -> darkExtras(ramp).copy(
            accentSoft = Color(ramp.c950),
            hairline = Color(0xFF282C33)
        )
        else -> lightExtras(ramp)
    }

/**
 * The app's own typeface: Nunito, bundled as four static instances (4/5/6/700) so it renders
 * identically on every Android version the app supports - a variable font would need API 26+.
 * Nunito is SIL Open Font License 1.1; the licence ships in assets/licenses/Nunito-OFL.txt.
 *
 * Weight is what carries hierarchy here, so the family has to provide each weight rather than
 * relying on a synthetic bold.
 */
val AppFontFamily: FontFamily = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold)
)

/**
 * ============================== TYPE ==============================
 *
 * The default Material type scale is tuned for large marketing surfaces: it is loose at the top and
 * vague in the middle. This scale tightens tracking as size grows, sets a firm three-step title
 * ramp for headers, and keeps body text at 14-15sp with generous line height for comfortable
 * reading on a phone. Weight does the hierarchy work, not size.
 */
val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)

/**
 * Identifiers (triggers, model ids, URLs) once had a monospace voice; on several devices
 * `FontFamily.Monospace` renders as a decorative font, so identifiers now set in Nunito like
 * everything else and are distinguished by their chip container instead. The name is kept so
 * existing call sites keep compiling.
 */
val MonoFamily: FontFamily = AppFontFamily

private val SoftTypography = AppTypography.copy(
    headlineSmall = AppTypography.headlineLarge.copy(fontWeight = FontWeight.Bold),
    titleLarge = AppTypography.headlineSmall,
    titleSmall = AppTypography.titleMedium.copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = AppTypography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodySmall = AppTypography.bodyMedium.copy(lineHeight = 22.sp)
)

private val SharpTypography = AppTypography.copy(
    headlineSmall = AppTypography.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
    titleLarge = AppTypography.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleSmall = AppTypography.titleSmall.copy(fontWeight = FontWeight.Bold),
    bodySmall = AppTypography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = AppTypography.labelMedium.copy(fontWeight = FontWeight.Bold)
)

/**
 * ============================== SHAPE ==============================
 *
 * A three-step ladder, used without exception: the control radius for buttons, fields and small
 * tiles, the card radius for cards and grouped lists, and the hero radius for hero surfaces - the
 * home hero, dialogs, bottom sheets and the bottom bar. The actual values come from the chosen
 * [VisualStyle], so Soft rounds everything off and Sharp tightens it, while the default keeps the
 * shipped 14/20/28dp ladder. Pills (chips, status pills, the floating overlay) build their own
 * full-round shape on top of this ladder.
 */
private fun appShapes(style: VisualStyle) = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape((style.chip * 2 / 3).coerceAtLeast(4).dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(style.chip.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(style.control.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(style.card.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(style.hero.dp)
)

/**
 * ============================== LAYOUT TOKENS ==============================
 *
 * One spacing scale, one set of control heights. Every screen lays out on a 4dp grid using these,
 * so padding is consistent across the app instead of being re-guessed per screen.
 */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp

    /** Horizontal screen padding. */
    val screen: Dp @Composable @ReadOnlyComposable get() = LocalVisualStyle.current.screenInset.dp

    val listGap: Dp @Composable @ReadOnlyComposable get() = LocalVisualStyle.current.listGap.dp

    /** Vertical gap between two distinct groups of content. */
    val groupGap = 20.dp

    /** Inner padding of a card or panel. */
    val card: Dp @Composable @ReadOnlyComposable get() = LocalVisualStyle.current.cardInset.dp

    /** Left inset for a grouped row. */
    val rowStart: Dp @Composable @ReadOnlyComposable get() = card
    val rowEnd: Dp @Composable @ReadOnlyComposable get() = card
    val rowVertical: Dp @Composable @ReadOnlyComposable get() = LocalVisualStyle.current.rowPadding.dp
}

object Sizes {
    /** Minimum touch target, per the platform accessibility guidance. */
    val touchTarget = 48.dp
    val topBar = 56.dp
    val button = 48.dp
    val buttonSmall = 36.dp
    val switchRowMin = 56.dp
    val hairline = 1.dp
    val iconSm = 16.dp
    val icon = 20.dp
    val iconLg = 24.dp
    val statusDot = 7.dp
}

@Composable
fun AppTheme(
    themeMode: String = AppThemeMode.SYSTEM,
    visualStyle: String = "default",
    accentPreset: String = "lime",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val resolvedMode = ThemePalettes.resolveMode(themeMode, systemDark)
    val darkTheme = resolvedMode != AppThemeMode.LIGHT
    val ramp = AccentPresets.forId(accentPreset).ramp
    val colorScheme = remember(resolvedMode, ramp) { appColorScheme(resolvedMode, ramp) }
    val extras = remember(resolvedMode, ramp) { appExtraColors(resolvedMode, ramp) }
    val style = VisualStyles.forId(visualStyle)
    val typography = when (style) {
        VisualStyle.Graphite -> AppTypography
        VisualStyle.Soft -> SoftTypography
        VisualStyle.Sharp -> SharpTypography
    }
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
        }
    }

    CompositionLocalProvider(LocalAppExtraColors provides extras, LocalVisualStyle provides style) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = remember(style) { appShapes(style) },
            content = content
        )
    }
}

/**
 * Reaches the roles Material 3 does not define, without a second theme object:
 * `MaterialTheme.extra.success`, `MaterialTheme.extra.hairline`. Import it alongside MaterialTheme.
 */
val MaterialTheme.extra: AppExtraColors
    @Composable
    @androidx.compose.runtime.ReadOnlyComposable
    get() = LocalAppExtraColors.current
