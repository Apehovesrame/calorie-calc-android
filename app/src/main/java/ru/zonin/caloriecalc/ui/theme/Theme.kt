package ru.zonin.caloriecalc.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ru.zonin.caloriecalc.domain.model.AppThemeMode

/**
 * Семантическая палитра нутриентов, воды и статусов ИМТ для светлой и тёмной тем.
 */
@Immutable
data class NutritionColors(
    val calories: Color,
    val protein: Color,
    val fat: Color,
    val carbs: Color,
    val water: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val cardBorder: Color
)

private val LightNutritionColors = NutritionColors(
    calories = Color(0xFF0D9488),
    protein = Color(0xFF0284C7),
    fat = Color(0xFFD97706),
    carbs = Color(0xFFE11D48),
    water = Color(0xFF0891B2),
    positive = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
    cardBorder = Color(0xFFD7E6E3)
)

private val DarkNutritionColors = NutritionColors(
    calories = Color(0xFF2DD4BF),
    protein = Color(0xFF38BDF8),
    fat = Color(0xFFFBBF24),
    carbs = Color(0xFFFB7185),
    water = Color(0xFF22D3EE),
    positive = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    cardBorder = Color(0xFF253741)
)

val LocalNutritionColors = staticCompositionLocalOf { LightNutritionColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF3F8F7),
    onBackground = Color(0xFF0F1D1C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1D1C),
    surfaceVariant = Color(0xFFE5F0EE),
    onSurfaceVariant = Color(0xFF435B58),
    surfaceContainerLow = Color(0xFFF8FBFB),
    surfaceContainer = Color(0xFFEEF5F4),
    surfaceContainerHigh = Color(0xFFE4EEEC),
    outline = Color(0xFF8AA39F),
    outlineVariant = Color(0xFFD0DFDC),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF075985),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B1215),
    onBackground = Color(0xFFE6F1F0),
    surface = Color(0xFF131E24),
    onSurface = Color(0xFFE6F1F0),
    surfaceVariant = Color(0xFF1B2B33),
    onSurfaceVariant = Color(0xFFA0B8B5),
    surfaceContainerLow = Color(0xFF10191E),
    surfaceContainer = Color(0xFF17242B),
    surfaceContainerHigh = Color(0xFF1E2F38),
    outline = Color(0xFF536E6B),
    outlineVariant = Color(0xFF263943),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    )
)

/**
 * Оригинальная тема Material 3 приложения CalorieCalc с поддержкой светлого и тёмного режимов.
 */
@Composable
fun CalorieCalcTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val nutritionColors = if (isDark) DarkNutritionColors else LightNutritionColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalNutritionColors provides nutritionColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
