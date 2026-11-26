package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppColorPalette(
    val displayName: String,
    val description: String,
    val swatchPrimary: Color,
    val swatchContainer: Color
) {
    CLINICAL_TEAL(
        displayName = "Clinical Teal",
        description = "Calm medical teal & slate",
        swatchPrimary = HealthTealPrimary,
        swatchContainer = HealthTealPrimaryContainer
    ),
    SYSTEM_DYNAMIC(
        displayName = "Wallpaper Dynamic",
        description = "Material You Android 12+ wallpaper colors",
        swatchPrimary = Color(0xFF3B82F6),
        swatchContainer = Color(0xFFDBEAFE)
    ),
    OCEAN_BLUE(
        displayName = "Ocean Blue",
        description = "Crisp hospital cobalt",
        swatchPrimary = OceanBluePrimary,
        swatchContainer = OceanBlueContainer
    ),
    EMERALD_CARE(
        displayName = "Emerald Care",
        description = "Restorative wellness green",
        swatchPrimary = EmeraldPrimary,
        swatchContainer = EmeraldContainer
    ),
    ROYAL_INDIGO(
        displayName = "Telehealth Indigo",
        description = "Modern violet-indigo accent",
        swatchPrimary = IndigoPrimary,
        swatchContainer = IndigoContainer
    ),
    CORAL_WARMTH(
        displayName = "Warm Coral",
        description = "High-contrast warm terracotta",
        swatchPrimary = CoralPrimary,
        swatchContainer = CoralContainer
    ),
    AMETHYST_PLUM(
        displayName = "Calm Plum",
        description = "Soothing lavender plum",
        swatchPrimary = PlumPrimary,
        swatchContainer = PlumContainer
    )
}

private val HealthDarkColorScheme = darkColorScheme(
    primary = HealthTealPrimaryDark,
    onPrimary = HealthTealOnPrimaryDark,
    primaryContainer = HealthTealPrimaryContainerDark,
    onPrimaryContainer = HealthTealOnPrimaryContainerDark,
    secondary = HealthSecondaryDark,
    onSecondary = HealthOnSecondaryDark,
    secondaryContainer = HealthSecondaryContainerDark,
    onSecondaryContainer = HealthOnSecondaryContainerDark,
    background = HealthBackgroundDark,
    onBackground = HealthOnBackgroundDark,
    surface = HealthSurfaceDark,
    onSurface = HealthOnSurfaceDark,
    surfaceVariant = HealthSurfaceVariantDark,
    onSurfaceVariant = HealthOnSurfaceVariantDark,
    outline = HealthOutlineDark,
    error = StatusAlert,
    errorContainer = StatusAlertContainer
)

private val HealthLightColorScheme = lightColorScheme(
    primary = HealthTealPrimary,
    onPrimary = HealthTealOnPrimary,
    primaryContainer = HealthTealPrimaryContainer,
    onPrimaryContainer = HealthTealOnPrimaryContainer,
    secondary = HealthSecondary,
    onSecondary = HealthOnSecondary,
    secondaryContainer = HealthSecondaryContainer,
    onSecondaryContainer = HealthOnSecondaryContainer,
    background = HealthBackground,
    onBackground = HealthOnBackground,
    surface = HealthSurface,
    onSurface = HealthOnSurface,
    surfaceVariant = HealthSurfaceVariant,
    onSurfaceVariant = HealthOnSurfaceVariant,
    outline = HealthOutline,
    error = StatusAlert,
    errorContainer = StatusAlertContainer
)

private fun paletteLightColorScheme(palette: AppColorPalette): ColorScheme = when (palette) {
    AppColorPalette.CLINICAL_TEAL, AppColorPalette.SYSTEM_DYNAMIC -> HealthLightColorScheme
    AppColorPalette.OCEAN_BLUE -> lightColorScheme(
        primary = OceanBluePrimary,
        onPrimary = Color.White,
        primaryContainer = OceanBlueContainer,
        onPrimaryContainer = Color(0xFF001A41),
        secondary = Color(0xFF565E71),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDAE2F9),
        onSecondaryContainer = Color(0xFF131C2B),
        background = Color(0xFFF6F9FF),
        onBackground = Color(0xFF1A1B1F),
        surface = Color.White,
        onSurface = Color(0xFF1A1B1F),
        surfaceVariant = Color(0xFFE1E2EC),
        onSurfaceVariant = Color(0xFF44474F),
        outline = Color(0xFF74777F),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
    AppColorPalette.EMERALD_CARE -> lightColorScheme(
        primary = EmeraldPrimary,
        onPrimary = Color.White,
        primaryContainer = EmeraldContainer,
        onPrimaryContainer = Color(0xFF00210E),
        secondary = Color(0xFF4F6353),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD2E8D4),
        onSecondaryContainer = Color(0xFF0D1F13),
        background = Color(0xFFF4FBF5),
        onBackground = Color(0xFF161D17),
        surface = Color.White,
        onSurface = Color(0xFF161D17),
        surfaceVariant = Color(0xFFDCE5DC),
        onSurfaceVariant = Color(0xFF404941),
        outline = Color(0xFF707971),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
    AppColorPalette.ROYAL_INDIGO -> lightColorScheme(
        primary = IndigoPrimary,
        onPrimary = Color.White,
        primaryContainer = IndigoContainer,
        onPrimaryContainer = Color(0xFF100563),
        secondary = Color(0xFF5B5D72),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0E0F9),
        onSecondaryContainer = Color(0xFF181A2C),
        background = Color(0xFFF7F7FF),
        onBackground = Color(0xFF1B1B21),
        surface = Color.White,
        onSurface = Color(0xFF1B1B21),
        surfaceVariant = Color(0xFFE3E1EC),
        onSurfaceVariant = Color(0xFF46464F),
        outline = Color(0xFF777680),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
    AppColorPalette.CORAL_WARMTH -> lightColorScheme(
        primary = CoralPrimary,
        onPrimary = Color.White,
        primaryContainer = CoralContainer,
        onPrimaryContainer = Color(0xFF3E0600),
        secondary = Color(0xFF775750),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDAD3),
        onSecondaryContainer = Color(0xFF2C1510),
        background = Color(0xFFFFF8F6),
        onBackground = Color(0xFF221A18),
        surface = Color.White,
        onSurface = Color(0xFF221A18),
        surfaceVariant = Color(0xFFF4DDD8),
        onSurfaceVariant = Color(0xFF534340),
        outline = Color(0xFF85736F),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
    AppColorPalette.AMETHYST_PLUM -> lightColorScheme(
        primary = PlumPrimary,
        onPrimary = Color.White,
        primaryContainer = PlumContainer,
        onPrimaryContainer = Color(0xFF300041),
        secondary = Color(0xFF69596D),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF1DCF4),
        onSecondaryContainer = Color(0xFF231727),
        background = Color(0xFFFDF7FF),
        onBackground = Color(0xFF1E1A20),
        surface = Color.White,
        onSurface = Color(0xFF1E1A20),
        surfaceVariant = Color(0xFFEBDFED),
        onSurfaceVariant = Color(0xFF4B444E),
        outline = Color(0xFF7D747F),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
}

private fun paletteDarkColorScheme(palette: AppColorPalette): ColorScheme = when (palette) {
    AppColorPalette.CLINICAL_TEAL, AppColorPalette.SYSTEM_DYNAMIC -> HealthDarkColorScheme
    AppColorPalette.OCEAN_BLUE -> darkColorScheme(
        primary = OceanBluePrimaryDark,
        onPrimary = Color(0xFF002E69),
        primaryContainer = OceanBlueContainerDark,
        onPrimaryContainer = OceanBlueContainer,
        secondary = Color(0xFFBEC6DC),
        onSecondary = Color(0xFF283041),
        secondaryContainer = Color(0xFF3E4759),
        onSecondaryContainer = Color(0xFFDAE2F9),
        background = Color(0xFF10131A),
        onBackground = Color(0xFFE2E2E9),
        surface = Color(0xFF181C24),
        onSurface = Color(0xFFE2E2E9),
        surfaceVariant = Color(0xFF2D313B),
        onSurfaceVariant = Color(0xFFC4C6D0),
        outline = Color(0xFF8E9099),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
    AppColorPalette.EMERALD_CARE -> darkColorScheme(
        primary = EmeraldPrimaryDark,
        onPrimary = Color(0xFF00391B),
        primaryContainer = EmeraldContainerDark,
        onPrimaryContainer = EmeraldContainer,
        secondary = Color(0xFFB6CCB8),
        onSecondary = Color(0xFF223526),
        secondaryContainer = Color(0xFF384B3B),
        onSecondaryContainer = Color(0xFFD2E8D4),
        background = Color(0xFF0E1510),
        onBackground = Color(0xFFDDE4DD),
        surface = Color(0xFF161D17),
        onSurface = Color(0xFFDDE4DD),
        surfaceVariant = Color(0xFF2A342B),
        onSurfaceVariant = Color(0xFFC0C9C0),
        outline = Color(0xFF8A938B),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
    AppColorPalette.ROYAL_INDIGO -> darkColorScheme(
        primary = IndigoPrimaryDark,
        onPrimary = Color(0xFF1E1395),
        primaryContainer = IndigoContainerDark,
        onPrimaryContainer = IndigoContainer,
        secondary = Color(0xFFC4C5DD),
        onSecondary = Color(0xFF2D2F42),
        secondaryContainer = Color(0xFF434559),
        onSecondaryContainer = Color(0xFFE0E0F9),
        background = Color(0xFF12121A),
        onBackground = Color(0xFFE4E1EB),
        surface = Color(0xFF1A1A24),
        onSurface = Color(0xFFE4E1EB),
        surfaceVariant = Color(0xFF30303D),
        onSurfaceVariant = Color(0xFFC7C5D0),
        outline = Color(0xFF908F9A),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
    AppColorPalette.CORAL_WARMTH -> darkColorScheme(
        primary = CoralPrimaryDark,
        onPrimary = Color(0xFF661202),
        primaryContainer = CoralContainerDark,
        onPrimaryContainer = CoralContainer,
        secondary = Color(0xFFE7BDB4),
        onSecondary = Color(0xFF442A24),
        secondaryContainer = Color(0xFF5D4039),
        onSecondaryContainer = Color(0xFFFFDAD3),
        background = Color(0xFF191210),
        onBackground = Color(0xFFF0DFDB),
        surface = Color(0xFF221A18),
        onSurface = Color(0xFFF0DFDB),
        surfaceVariant = Color(0xFF392E2B),
        onSurfaceVariant = Color(0xFFD7C2BD),
        outline = Color(0xFFA08C88),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
    AppColorPalette.AMETHYST_PLUM -> darkColorScheme(
        primary = PlumPrimaryDark,
        onPrimary = Color(0xFF4A0C60),
        primaryContainer = PlumContainerDark,
        onPrimaryContainer = PlumContainer,
        secondary = Color(0xFFD5C0D8),
        onSecondary = Color(0xFF392C3D),
        secondaryContainer = Color(0xFF504254),
        onSecondaryContainer = Color(0xFFF1DCF4),
        background = Color(0xFF161218),
        onBackground = Color(0xFFE8E0E9),
        surface = Color(0xFF1E1A20),
        onSurface = Color(0xFFE8E0E9),
        surfaceVariant = Color(0xFF352E38),
        onSurfaceVariant = Color(0xFFCEC3CF),
        outline = Color(0xFF978E99),
        error = StatusAlert,
        errorContainer = StatusAlertContainer
    )
}

@Composable
fun HealthCarePlusTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPalette: AppColorPalette = AppColorPalette.CLINICAL_TEAL,
    darkTheme: Boolean = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    },
    dynamicColor: Boolean = (colorPalette == AppColorPalette.SYSTEM_DYNAMIC),
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> paletteDarkColorScheme(colorPalette)
        else -> paletteLightColorScheme(colorPalette)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
