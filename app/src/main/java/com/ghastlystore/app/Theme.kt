package com.ghastlystore.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Пароль входа в Dev-режим (запасной путь, если тапы не сработали). */
const val SECRET_PIN = "Brbr2013201326"

val CardShape = RoundedCornerShape(28.dp)
val SmallShape = RoundedCornerShape(16.dp)
val PillShape = RoundedCornerShape(50)
val StarAmber = Color(0xFFFFB300)

/** Сине-зелёная эксклюзивная обводка создателя. */
val GhostBlue = Color(0xFF38D6FF)
val GhostGreen = Color(0xFF42F5C8)

// ---------------- Pixel Ocean (сине-мятная) ----------------

private val OceanLight = lightColorScheme(
    primary = Color(0xFF006A60),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9FF2E4),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF4A635F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E2),
    onSecondaryContainer = Color(0xFF06201B),
    tertiary = Color(0xFF3D6473),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC1E9FB),
    onTertiaryContainer = Color(0xFF001F29),
    background = Color(0xFFF5FBF9),
    onBackground = Color(0xFF171D1B),
    surface = Color(0xFFF5FBF9),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFDAE5E1),
    onSurfaceVariant = Color(0xFF3F4946),
    outline = Color(0xFF6F7976),
    outlineVariant = Color(0xFFBEC9C5),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6)
)

private val OceanDark = darkColorScheme(
    primary = Color(0xFF82D5C8),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFF9FF2E4),
    secondary = Color(0xFFB0CCC6),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF324B47),
    onSecondaryContainer = Color(0xFFCCE8E2),
    tertiary = Color(0xFFA5CDDF),
    onTertiary = Color(0xFF073543),
    tertiaryContainer = Color(0xFF244C5A),
    onTertiaryContainer = Color(0xFFC1E9FB),
    background = Color(0xFF0E1513),
    onBackground = Color(0xFFDDE4E1),
    surface = Color(0xFF0E1513),
    onSurface = Color(0xFFDDE4E1),
    surfaceVariant = Color(0xFF3F4946),
    onSurfaceVariant = Color(0xFFBEC9C5),
    outline = Color(0xFF899390),
    outlineVariant = Color(0xFF3F4946),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
)

// ---------------- Pixel Lavender (пастельная сирень) ----------------

private val LavenderLight = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8E4),
    onTertiaryContainer = Color(0xFF31111D),
    background = Color(0xFFFDF7FF),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFDF7FF),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE7E0EB),
    onSurfaceVariant = Color(0xFF49454E),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4CF),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6)
)

private val LavenderDark = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4),
    background = Color(0xFF141218),
    onBackground = Color(0xFFE6E1E9),
    surface = Color(0xFF141218),
    onSurface = Color(0xFFE6E1E9),
    surfaceVariant = Color(0xFF49454E),
    onSurfaceVariant = Color(0xFFCAC4CF),
    outline = Color(0xFF948F99),
    outlineVariant = Color(0xFF49454E),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
)

// ---------------- Pixel Matcha (оливково-персиковая) ----------------

private val MatchaLight = lightColorScheme(
    primary = Color(0xFF53622F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7E8AE),
    onPrimaryContainer = Color(0xFF181E00),
    secondary = Color(0xFF5C6147),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E5C7),
    onSecondaryContainer = Color(0xFF191E0C),
    tertiary = Color(0xFF7E5636),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDBC5),
    onTertiaryContainer = Color(0xFF2F1500),
    background = Color(0xFFFAFBEF),
    onBackground = Color(0xFF1A1C16),
    surface = Color(0xFFFAFBEF),
    onSurface = Color(0xFF1A1C16),
    surfaceVariant = Color(0xFFE2E4D0),
    onSurfaceVariant = Color(0xFF45483A),
    outline = Color(0xFF75786A),
    outlineVariant = Color(0xFFC6C8B4),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6)
)

private val MatchaDark = darkColorScheme(
    primary = Color(0xFFBBCB8D),
    onPrimary = Color(0xFF2B3400),
    primaryContainer = Color(0xFF404B16),
    onPrimaryContainer = Color(0xFFD7E8AE),
    secondary = Color(0xFFC5C9AC),
    onSecondary = Color(0xFF2E331D),
    secondaryContainer = Color(0xFF454A32),
    onSecondaryContainer = Color(0xFFE1E5C7),
    tertiary = Color(0xFFFFB68B),
    onTertiary = Color(0xFF482100),
    tertiaryContainer = Color(0xFF693C1E),
    onTertiaryContainer = Color(0xFFFFDBC5),
    background = Color(0xFF12140D),
    onBackground = Color(0xFFE3E4D5),
    surface = Color(0xFF12140D),
    onSurface = Color(0xFFE3E4D5),
    surfaceVariant = Color(0xFF45483A),
    onSurfaceVariant = Color(0xFFC6C8B4),
    outline = Color(0xFF8F9282),
    outlineVariant = Color(0xFF45483A),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
)

private fun schemeFor(theme: UiTheme, dark: Boolean): ColorScheme = when (theme) {
    UiTheme.OCEAN -> if (dark) OceanDark else OceanLight
    UiTheme.LAVENDER -> if (dark) LavenderDark else LavenderLight
    UiTheme.MATCHA -> if (dark) MatchaDark else MatchaLight
}

// ------------------------------------------------------ «Материал Слоп»

/**
 * Комично-уродливая схема: грязно-болотный, коричневый и ядовито-жёлтый.
 * Светлая принудительно, чтобы «слоп» было видно на любой системе.
 */
private val SlopScheme = lightColorScheme(
    primary = Color(0xFF7E8E12),
    onPrimary = Color(0xFF1F2400),
    primaryContainer = Color(0xFFD2DC4E),
    onPrimaryContainer = Color(0xFF272B00),
    secondary = Color(0xFF7A5A2C),
    onSecondary = Color(0xFFF6E6C4),
    secondaryContainer = Color(0xFFC9A469),
    onSecondaryContainer = Color(0xFF33240C),
    tertiary = Color(0xFFD8BA00),
    onTertiary = Color(0xFF2B2900),
    tertiaryContainer = Color(0xFFFFE93B),
    onTertiaryContainer = Color(0xFF2B2900),
    background = Color(0xFFEFE9C4),
    onBackground = Color(0xFF2B290F),
    surface = Color(0xFFF2ECCB),
    onSurface = Color(0xFF2B290F),
    surfaceVariant = Color(0xFFD6D09E),
    onSurfaceVariant = Color(0xFF4A4723),
    surfaceContainerLowest = Color(0xFFFAF5D8),
    surfaceContainerLow = Color(0xFFF2ECCB),
    surfaceContainer = Color(0xFFEBE4B9),
    surfaceContainerHigh = Color(0xFFE3DCA9),
    surfaceContainerHighest = Color(0xFFDCD49A),
    surfaceDim = Color(0xFFC9C08A),
    surfaceBright = Color(0xFFFFFBE4),
    outline = Color(0xFF7B7442),
    outlineVariant = Color(0xFFB8B183),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

/** Кривые скругления: нарочито неровные углы у всех поверхностей. */
private val SlopShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp, 13.dp, 3.dp, 11.dp),
    small = RoundedCornerShape(3.dp, 17.dp, 2.dp, 15.dp),
    medium = RoundedCornerShape(21.dp, 4.dp, 17.dp, 6.dp),
    large = RoundedCornerShape(6.dp, 27.dp, 3.dp, 25.dp),
    extraLarge = RoundedCornerShape(31.dp, 7.dp, 23.dp, 12.dp)
)

@Composable
fun GhastlyTheme(
    theme: UiTheme = UiTheme.OCEAN,
    darkTheme: Boolean = isSystemInDarkTheme(),
    slop: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (slop) SlopScheme else schemeFor(theme, darkTheme),
        shapes = if (slop) SlopShapes else Shapes(),
        typography = Typography(),
        content = content
    )
}

/** Мягкий градиент-акцент в стиле Pixel. */
@Composable
fun accentGradient(): Brush = Brush.linearGradient(
    colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary
    )
)

@Composable
fun softGradient(): Brush = Brush.linearGradient(
    colors = listOf(
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    )
)

/** Палитра для выбора цвета панельки за аватаркой. */
val bannerColorChoices: List<Long> = listOf(
    0L,
    0xFF006A60,
    0xFF6750A4,
    0xFF53622F,
    0xFF0B57D0,
    0xFFB03A48
)
