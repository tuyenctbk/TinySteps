package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class SanctuaryPalette(
    val displayName: String,
    val tagline: String,
    val requiredPebbles: Int,
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val swatchTertiary: Color
) {
    BOTANICAL_SAGE(
        displayName = "Botanical Sage",
        tagline = "Warm oat linen & calming eucalyptus",
        requiredPebbles = 0,
        swatchPrimary = BotanicalSage,
        swatchSecondary = TerracottaClay,
        swatchTertiary = HoneyAmber
    ),
    COASTAL_MIST(
        displayName = "Coastal Mist",
        tagline = "Driftwood cream & quiet seafoam tide",
        requiredPebbles = 3,
        swatchPrimary = Color(0xFF286675),
        swatchSecondary = Color(0xFFA65239),
        swatchTertiary = Color(0xFF94640F)
    ),
    LAVENDER_DUSK(
        displayName = "Lavender Dusk",
        tagline = "Soft chamomile light & twilight plum",
        requiredPebbles = 8,
        swatchPrimary = Color(0xFF5E4B7A),
        swatchSecondary = Color(0xFF984B59),
        swatchTertiary = Color(0xFF8F630D)
    ),
    GOLDEN_MEADOW(
        displayName = "Golden Meadow",
        tagline = "Sunlit parchment & olive ochre warmth",
        requiredPebbles = 15,
        swatchPrimary = Color(0xFF556B2F),
        swatchSecondary = Color(0xFF9D561C),
        swatchTertiary = Color(0xFF916009)
    );

    fun isUnlocked(totalPebbles: Int): Boolean = totalPebbles >= requiredPebbles
}

private fun lightSchemeFor(palette: SanctuaryPalette): ColorScheme = when (palette) {
    SanctuaryPalette.BOTANICAL_SAGE -> lightColorScheme(
        primary = BotanicalSage,
        onPrimary = Color.White,
        primaryContainer = SoftEucalyptus,
        onPrimaryContainer = OnSoftEucalyptus,
        secondary = TerracottaClay,
        onSecondary = Color.White,
        secondaryContainer = SoftPeachMist,
        onSecondaryContainer = OnSoftPeach,
        tertiary = HoneyAmber,
        onTertiary = Color.White,
        tertiaryContainer = WarmButtercream,
        onTertiaryContainer = OnButtercream,
        background = OatLinen,
        onBackground = EspressoInk,
        surface = SoftIvory,
        onSurface = EspressoInk,
        surfaceVariant = WarmSand,
        onSurfaceVariant = MutedTaupe,
        surfaceContainerLowest = SoftIvory,
        surfaceContainerLow = Color(0xFFF7F1E7),
        surfaceContainer = WarmSand,
        surfaceContainerHigh = WarmStone,
        surfaceContainerHighest = Color(0xFFE0D5C5),
        outline = HairlineWarm,
        outlineVariant = Color(0xFFEAE1D5),
        error = SoftClayError,
        onError = Color.White,
        errorContainer = SoftClayErrorContainer,
        onErrorContainer = Color(0xFF4F1710)
    )

    SanctuaryPalette.COASTAL_MIST -> lightColorScheme(
        primary = Color(0xFF286675),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD2EAF0),
        onPrimaryContainer = Color(0xFF0E343E),
        secondary = Color(0xFFA65239),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFCE5DC),
        onSecondaryContainer = Color(0xFF4C2214),
        tertiary = Color(0xFF94640F),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFCF2D6),
        onTertiaryContainer = Color(0xFF463106),
        background = Color(0xFFF5F8F9),
        onBackground = Color(0xFF1B2428),
        surface = Color(0xFFFCFEFE),
        onSurface = Color(0xFF1B2428),
        surfaceVariant = Color(0xFFE7EFF1),
        onSurfaceVariant = Color(0xFF57666C),
        surfaceContainerLowest = Color(0xFFFCFEFE),
        surfaceContainerLow = Color(0xFFEFF5F7),
        surfaceContainer = Color(0xFFE7EFF1),
        surfaceContainerHigh = Color(0xFFDCE6E9),
        surfaceContainerHighest = Color(0xFFD0DDE1),
        outline = Color(0xFFC2D1D6),
        outlineVariant = Color(0xFFDAE4E8),
        error = SoftClayError,
        onError = Color.White,
        errorContainer = SoftClayErrorContainer,
        onErrorContainer = Color(0xFF4F1710)
    )

    SanctuaryPalette.LAVENDER_DUSK -> lightColorScheme(
        primary = Color(0xFF5E4B7A),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE8DFF5),
        onPrimaryContainer = Color(0xFF281C3D),
        secondary = Color(0xFF984B59),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFBE1E5),
        onSecondaryContainer = Color(0xFF481B22),
        tertiary = Color(0xFF8F630D),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFBF1D6),
        onTertiaryContainer = Color(0xFF423007),
        background = Color(0xFFF9F6FB),
        onBackground = Color(0xFF231D29),
        surface = Color(0xFFFFFDFF),
        onSurface = Color(0xFF231D29),
        surfaceVariant = Color(0xFFEEE8F4),
        onSurfaceVariant = Color(0xFF63596E),
        surfaceContainerLowest = Color(0xFFFFFDFF),
        surfaceContainerLow = Color(0xFFF4EFF8),
        surfaceContainer = Color(0xFFEEE8F4),
        surfaceContainerHigh = Color(0xFFE4DCEC),
        surfaceContainerHighest = Color(0xFFD9CFE4),
        outline = Color(0xFFCEC3DA),
        outlineVariant = Color(0xFFE3DBEC),
        error = SoftClayError,
        onError = Color.White,
        errorContainer = SoftClayErrorContainer,
        onErrorContainer = Color(0xFF4F1710)
    )

    SanctuaryPalette.GOLDEN_MEADOW -> lightColorScheme(
        primary = Color(0xFF556B2F),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE2ECCC),
        onPrimaryContainer = Color(0xFF212D0C),
        secondary = Color(0xFF9D561C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFAE4CE),
        onSecondaryContainer = Color(0xFF472508),
        tertiary = Color(0xFF916009),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFDF0CE),
        onTertiaryContainer = Color(0xFF442F04),
        background = Color(0xFFFBF8EF),
        onBackground = Color(0xFF242119),
        surface = Color(0xFFFFFDF7),
        onSurface = Color(0xFF242119),
        surfaceVariant = Color(0xFFF1EBDA),
        onSurfaceVariant = Color(0xFF665F4D),
        surfaceContainerLowest = Color(0xFFFFFDF7),
        surfaceContainerLow = Color(0xFFF7F2E4),
        surfaceContainer = Color(0xFFF1EBDA),
        surfaceContainerHigh = Color(0xFFE8E0CB),
        surfaceContainerHighest = Color(0xFFDFD5BC),
        outline = Color(0xFFD4C9AE),
        outlineVariant = Color(0xFFE8E0CC),
        error = SoftClayError,
        onError = Color.White,
        errorContainer = SoftClayErrorContainer,
        onErrorContainer = Color(0xFF4F1710)
    )
}

private fun darkSchemeFor(palette: SanctuaryPalette): ColorScheme = when (palette) {
    SanctuaryPalette.BOTANICAL_SAGE -> darkColorScheme(
        primary = LuminousSage,
        onPrimary = Color(0xFF0A2E26),
        primaryContainer = DeepForestContainer,
        onPrimaryContainer = OnDeepForest,
        secondary = SunsetCoral,
        onSecondary = Color(0xFF3E1508),
        secondaryContainer = DeepTerracottaContainer,
        onSecondaryContainer = OnDeepTerracotta,
        tertiary = GoldenHoney,
        onTertiary = Color(0xFF3A2703),
        tertiaryContainer = DeepAmberContainer,
        onTertiaryContainer = OnDeepAmber,
        background = DeepCharcoal,
        onBackground = WarmCreamText,
        surface = EspressoSurface,
        onSurface = WarmCreamText,
        surfaceVariant = WarmSlateContainer,
        onSurfaceVariant = WarmMutedText,
        surfaceContainerLowest = Color(0xFF131110),
        surfaceContainerLow = EspressoSurface,
        surfaceContainer = WarmSlateContainer,
        surfaceContainerHigh = Color(0xFF36302B),
        surfaceContainerHighest = Color(0xFF413A34),
        outline = DarkOutline,
        outlineVariant = Color(0xFF352F2A),
        error = Color(0xFFF29B8E),
        onError = Color(0xFF4D130C),
        errorContainer = Color(0xFF5D211A),
        onErrorContainer = Color(0xFFFFDAD5)
    )

    SanctuaryPalette.COASTAL_MIST -> darkColorScheme(
        primary = Color(0xFF84C9D9),
        onPrimary = Color(0xFF072931),
        primaryContainer = Color(0xFF1A4652),
        onPrimaryContainer = Color(0xFFC9EEF7),
        secondary = Color(0xFFF0A68B),
        onSecondary = Color(0xFF40190C),
        secondaryContainer = Color(0xFF592D1D),
        onSecondaryContainer = Color(0xFFFFE1D6),
        tertiary = Color(0xFFF2C978),
        onTertiary = Color(0xFF3A2704),
        tertiaryContainer = Color(0xFF4F380B),
        onTertiaryContainer = Color(0xFFFFECBF),
        background = Color(0xFF12181B),
        onBackground = Color(0xFFEAF1F4),
        surface = Color(0xFF1A2226),
        onSurface = Color(0xFFEAF1F4),
        surfaceVariant = Color(0xFF242E33),
        onSurfaceVariant = Color(0xFFA8B7BE),
        surfaceContainerLowest = Color(0xFF0E1315),
        surfaceContainerLow = Color(0xFF1A2226),
        surfaceContainer = Color(0xFF242E33),
        surfaceContainerHigh = Color(0xFF2E3A40),
        surfaceContainerHighest = Color(0xFF38464D),
        outline = Color(0xFF425058),
        outlineVariant = Color(0xFF2E383E),
        error = Color(0xFFF29B8E),
        onError = Color(0xFF4D130C),
        errorContainer = Color(0xFF5D211A),
        onErrorContainer = Color(0xFFFFDAD5)
    )

    SanctuaryPalette.LAVENDER_DUSK -> darkColorScheme(
        primary = Color(0xFFCBB8EA),
        onPrimary = Color(0xFF281942),
        primaryContainer = Color(0xFF42325C),
        onPrimaryContainer = Color(0xFFEDE4FC),
        secondary = Color(0xFFE9A3AE),
        onSecondary = Color(0xFF42171F),
        secondaryContainer = Color(0xFF5A2B34),
        onSecondaryContainer = Color(0xFFFFDFE4),
        tertiary = Color(0xFFEFCA7B),
        onTertiary = Color(0xFF3A2804),
        tertiaryContainer = Color(0xFF4E390B),
        onTertiaryContainer = Color(0xFFFFECC2),
        background = Color(0xFF17141B),
        onBackground = Color(0xFFF1ECF6),
        surface = Color(0xFF211C27),
        onSurface = Color(0xFFF1ECF6),
        surfaceVariant = Color(0xFF2C2634),
        onSurfaceVariant = Color(0xFFB7AEC4),
        surfaceContainerLowest = Color(0xFF120F16),
        surfaceContainerLow = Color(0xFF211C27),
        surfaceContainer = Color(0xFF2C2634),
        surfaceContainerHigh = Color(0xFF362F40),
        surfaceContainerHighest = Color(0xFF423A4E),
        outline = Color(0xFF4C4359),
        outlineVariant = Color(0xFF342D3D),
        error = Color(0xFFF29B8E),
        onError = Color(0xFF4D130C),
        errorContainer = Color(0xFF5D211A),
        onErrorContainer = Color(0xFFFFDAD5)
    )

    SanctuaryPalette.GOLDEN_MEADOW -> darkColorScheme(
        primary = Color(0xFFB5CC88),
        onPrimary = Color(0xFF212D0B),
        primaryContainer = Color(0xFF3A491E),
        onPrimaryContainer = Color(0xFFE5F2CA),
        secondary = Color(0xFFEAA76B),
        onSecondary = Color(0xFF3D1F04),
        secondaryContainer = Color(0xFF573311),
        onSecondaryContainer = Color(0xFFFFE2C7),
        tertiary = Color(0xFFF2C974),
        onTertiary = Color(0xFF392603),
        tertiaryContainer = Color(0xFF4D370A),
        onTertiaryContainer = Color(0xFFFFEBBF),
        background = Color(0xFF171611),
        onBackground = Color(0xFFF3EFE2),
        surface = Color(0xFF211F18),
        onSurface = Color(0xFFF3EFE2),
        surfaceVariant = Color(0xFF2D2A21),
        onSurfaceVariant = Color(0xFFB9B29E),
        surfaceContainerLowest = Color(0xFF12110D),
        surfaceContainerLow = Color(0xFF211F18),
        surfaceContainer = Color(0xFF2D2A21),
        surfaceContainerHigh = Color(0xFF383429),
        surfaceContainerHighest = Color(0xFF443F32),
        outline = Color(0xFF4E483A),
        outlineVariant = Color(0xFF363228),
        error = Color(0xFFF29B8E),
        onError = Color(0xFF4D130C),
        errorContainer = Color(0xFF5D211A),
        onErrorContainer = Color(0xFFFFDAD5)
    )
}

val TinyStepsShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TinyStepsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: SanctuaryPalette = SanctuaryPalette.BOTANICAL_SAGE,
    calmLargeTextEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = if (darkTheme) darkSchemeFor(palette) else lightSchemeFor(palette),
        typography = if (calmLargeTextEnabled) CalmLargeTypography else TinyStepsTypography,
        shapes = TinyStepsShapes,
        content = content
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
