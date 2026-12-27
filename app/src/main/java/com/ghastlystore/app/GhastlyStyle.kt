package com.ghastlystore.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Два полностью независимых стиля GhastlyStore:
 * MD3 — плотный Material 3 Expressive (по умолчанию),
 * LIQUID_GLASS — оптическая линза с преломлением и плавающей капсулой.
 */
enum class GhastlyUiStyle(val label: String, val id: String, val subtitle: String) {
    MD3("MD3", "gh_md3", "Material 3 Expressive · плотные тональные поверхности"),
    LIQUID_GLASS("Liquid Glass", "gh_liquid_glass", "Оптическая линза и плавающая капсула");

    companion object {
        fun from(raw: String?): GhastlyUiStyle {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return values().firstOrNull { it.id == clean || it.name.lowercase() == clean } ?: MD3
        }
    }
}

/** Показатель преломления оптической линзы для режима Liquid Glass. */
enum class GhastlyRefractionPreset(val n: Float, val label: String, val id: String) {
    WATER(1.33f, "Вода", "water"),
    GLASS(1.50f, "Стекло", "glass"),
    CRYSTAL(2.42f, "Кристалл", "crystal");

    companion object {
        fun from(raw: String?): GhastlyRefractionPreset {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return values().firstOrNull { it.id == clean || it.name.lowercase() == clean } ?: GLASS
        }
    }
}

/** Активный стиль интерфейса внутри композиции. */
val LocalGhastlyUiStyle = compositionLocalOf { GhastlyUiStyle.MD3 }

/** Активный пресет преломления Liquid Glass. */
val LocalGhastlyRefraction = compositionLocalOf { GhastlyRefractionPreset.GLASS }

/** true, когда приложение сейчас в тёмной палитре (для тональных расчётов). */
val LocalGhastlyDark = compositionLocalOf { false }

/**
 * Снимок содержимого под плавающей капсулой. Записывается в фазе отрисовки
 * экрана и перерисовывается внутри AGSL-линзы капсулы и активной капли.
 */
val LocalGhastlyBackdrop = compositionLocalOf<GraphicsLayer?> { null }

// ---------------------------------------------------------------- MD3 палитры

/** Светлая облачно-небесная палитра MD3. */
val GhastlyMd3Light: ColorScheme = lightColorScheme(
    primary = Color(0xFF0B67A3),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCBE6FF),
    onPrimaryContainer = Color(0xFF063B61),
    secondary = Color(0xFF486076),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6E8F8),
    onSecondaryContainer = Color(0xFF063B61),
    tertiary = Color(0xFF386A8E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9EAF8),
    onTertiaryContainer = Color(0xFF063B61),
    background = Color(0xFFEBF4FD),
    onBackground = Color(0xFF0E1C2A),
    surface = Color(0xFFEBF4FD),
    onSurface = Color(0xFF0E1C2A),
    surfaceVariant = Color(0xFFDCE9F5),
    onSurfaceVariant = Color(0xFF486076),
    outline = Color(0xFF8FA9BF),
    outlineVariant = Color(0xFFC9DCEC),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF2F8FE),
    surfaceContainerHigh = Color(0xFFE6F0F9),
    surfaceContainerHighest = Color(0xFFDCE9F5),
    surfaceDim = Color(0xFFD6E4F0),
    surfaceBright = Color(0xFFFFFFFF)
)

/** Тёмная лазурная палитра MD3. */
val GhastlyMd3Dark: ColorScheme = darkColorScheme(
    primary = Color(0xFF8CCBFF),
    onPrimary = Color(0xFF082740),
    primaryContainer = Color(0xFF1B3B5A),
    onPrimaryContainer = Color(0xFFD2E9FF),
    secondary = Color(0xFF8DA4BA),
    onSecondary = Color(0xFF0E2433),
    secondaryContainer = Color(0xFF24394C),
    onSecondaryContainer = Color(0xFFD2E9FF),
    tertiary = Color(0xFF6FB6E8),
    onTertiary = Color(0xFF062133),
    tertiaryContainer = Color(0xFF1B3B5A),
    onTertiaryContainer = Color(0xFFD2E9FF),
    background = Color(0xFF0D151E),
    onBackground = Color(0xFFE6F1FC),
    surface = Color(0xFF0D151E),
    onSurface = Color(0xFFE6F1FC),
    surfaceVariant = Color(0xFF22313F),
    onSurfaceVariant = Color(0xFF8DA4BA),
    outline = Color(0xFF5A7187),
    outlineVariant = Color(0xFF2A3B4C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF0D151E),
    surfaceContainerLow = Color(0xFF14202D),
    surfaceContainer = Color(0xFF192836),
    surfaceContainerHigh = Color(0xFF1F2F3F),
    surfaceContainerHighest = Color(0xFF263848),
    surfaceDim = Color(0xFF0D151E),
    surfaceBright = Color(0xFF2A3E52)
)

/** MD3: 22dp карточки, 8dp вложенные элементы. */
val GhastlyMd3Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

// ---------------------------------------------------------- Liquid Glass база

/** Полупрозрачная ледяная палитра Liquid Glass (светлая). */
val GhastlyGlassLight: ColorScheme = lightColorScheme(
    primary = Color(0xFF0B67A3),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCBE6FF),
    onPrimaryContainer = Color(0xFF063B61),
    secondary = Color(0xFF486076),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6E8F8),
    onSecondaryContainer = Color(0xFF063B61),
    tertiary = Color(0xFF2E7EAE),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9EAF8),
    onTertiaryContainer = Color(0xFF063B61),
    background = Color(0xFFDCEBF8),
    onBackground = Color(0xFF0A1A28),
    surface = Color(0xFFDCEBF8),
    onSurface = Color(0xFF0A1A28),
    surfaceVariant = Color(0xFFD2E4F3),
    onSurfaceVariant = Color(0xFF3C556B),
    outline = Color(0xFF7F9AB1),
    outlineVariant = Color(0xFFB9D0E3),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color(0xFFF4FAFF),
    surfaceContainerLow = Color(0xFFF0F8FF),
    surfaceContainer = Color(0xFFE7F2FC),
    surfaceContainerHigh = Color(0xFFDCEBF8),
    surfaceContainerHighest = Color(0xFFD0E3F4),
    surfaceDim = Color(0xFFC8DCEF),
    surfaceBright = Color(0xFFFFFFFF)
)

/** Полупрозрачная ледяная палитра Liquid Glass (тёмная). */
val GhastlyGlassDark: ColorScheme = darkColorScheme(
    primary = Color(0xFF8CCBFF),
    onPrimary = Color(0xFF082740),
    primaryContainer = Color(0xFF1B3B5A),
    onPrimaryContainer = Color(0xFFD2E9FF),
    secondary = Color(0xFF8DA4BA),
    onSecondary = Color(0xFF0E2433),
    secondaryContainer = Color(0xFF24394C),
    onSecondaryContainer = Color(0xFFD2E9FF),
    tertiary = Color(0xFF6FB6E8),
    onTertiary = Color(0xFF062133),
    tertiaryContainer = Color(0xFF1B3B5A),
    onTertiaryContainer = Color(0xFFD2E9FF),
    background = Color(0xFF07121D),
    onBackground = Color(0xFFE8F4FF),
    surface = Color(0xFF07121D),
    onSurface = Color(0xFFE8F4FF),
    surfaceVariant = Color(0xFF17293A),
    onSurfaceVariant = Color(0xFF9DB6CC),
    outline = Color(0xFF5C7A94),
    outlineVariant = Color(0xFF243A4F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF07121D),
    surfaceContainerLow = Color(0xFF0D1B2A),
    surfaceContainer = Color(0xFF122336),
    surfaceContainerHigh = Color(0xFF1A2E44),
    surfaceContainerHighest = Color(0xFF223A52),
    surfaceDim = Color(0xFF07121D),
    surfaceBright = Color(0xFF294864)
)

/** Liquid Glass: мягкие крупные капсулы и формы. */
val GhastlyGlassShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

/** Живой градиентный фон Liquid Glass, на котором видна работа линзы. */
fun ghastlyGlassBackdropBrush(dark: Boolean): Brush = if (dark) {
    Brush.verticalGradient(
        listOf(
            Color(0xFF0B2238),
            Color(0xFF0A3A55),
            Color(0xFF0D2032),
            Color(0xFF102C4A)
        )
    )
} else {
    Brush.verticalGradient(
        listOf(
            Color(0xFFCFE8FF),
            Color(0xFFE8F4FF),
            Color(0xFFD5EBFB),
            Color(0xFFBFE0F7)
        )
    )
}
