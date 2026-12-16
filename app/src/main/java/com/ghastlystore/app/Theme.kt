package com.ghastlystore.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/**
 * Скругление больших карточек. В «Материале Слопе» углы обнуляются:
 * карточка становится грубым прямоугольником.
 */
val CardShape: RoundedCornerShape
    @Composable get() = if (LocalSlopStyle.current) {
        RoundedCornerShape(0.dp)
    } else {
        RoundedCornerShape(28.dp)
    }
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

/** Кислотные цвета «слопа» — вырвиглазно и нарочито плохо. */
val SlopLime = Color(0xFFC6FF00)
val SlopOlive = Color(0xFF9E9D24)
val SlopMagenta = Color(0xFFFF00FF)
val SlopOrange = Color(0xFFFF6D00)
val SlopInk = Color(0xFF141400)

/**
 * Грязно-болотная схема: ядовито-жёлтая заливка, кислотная маджента
 * и оранжево-чёрные обводки. Светлая принудительно, чтобы «слоп» было
 * видно на любой системе.
 */
private val SlopScheme = lightColorScheme(
    primary = SlopOlive,
    onPrimary = Color(0xFF000000),
    primaryContainer = SlopLime,
    onPrimaryContainer = SlopInk,
    secondary = SlopMagenta,
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFFFF7AF0),
    onSecondaryContainer = SlopInk,
    tertiary = SlopOrange,
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFFFFB84D),
    onTertiaryContainer = SlopInk,
    background = Color(0xFFDDD97A),
    onBackground = SlopInk,
    surface = Color(0xFFE6E07A),
    onSurface = SlopInk,
    surfaceVariant = SlopLime,
    onSurfaceVariant = SlopInk,
    surfaceContainerLowest = Color(0xFFF2EC9A),
    surfaceContainerLow = Color(0xFFE9E38A),
    surfaceContainer = Color(0xFFDED86F),
    surfaceContainerHigh = Color(0xFFD3CC52),
    surfaceContainerHighest = SlopLime,
    surfaceDim = Color(0xFFB9B246),
    surfaceBright = Color(0xFFFFFF9E),
    outline = SlopOrange,
    outlineVariant = SlopInk,
    error = Color(0xFFE0003A),
    onError = Color(0xFFFFFF00),
    errorContainer = Color(0xFFFF00AA),
    onErrorContainer = Color(0xFF000000)
)

/** Углы нулевые: всё прямоугольное, острое и неудобное. */
private val SlopShapes = Shapes(
    extraSmall = RectangleShape,
    small = RectangleShape,
    medium = RectangleShape,
    large = RectangleShape,
    extraLarge = RectangleShape
)

/** Кривые шрифты: засечки в заголовках и моноширинный текст. */
private val SlopTypography = Typography(
    displayLarge = Typography().displayLarge.copy(fontFamily = FontFamily.Serif),
    displayMedium = Typography().displayMedium.copy(fontFamily = FontFamily.Serif),
    displaySmall = Typography().displaySmall.copy(fontFamily = FontFamily.Serif),
    headlineLarge = Typography().headlineLarge.copy(fontFamily = FontFamily.Serif),
    headlineMedium = Typography().headlineMedium.copy(fontFamily = FontFamily.Serif),
    headlineSmall = Typography().headlineSmall.copy(fontFamily = FontFamily.Serif),
    titleLarge = Typography().titleLarge.copy(fontFamily = FontFamily.Serif),
    titleMedium = Typography().titleMedium.copy(fontFamily = FontFamily.Monospace),
    titleSmall = Typography().titleSmall.copy(fontFamily = FontFamily.Monospace),
    bodyLarge = Typography().bodyLarge.copy(fontFamily = FontFamily.Monospace),
    bodyMedium = Typography().bodyMedium.copy(fontFamily = FontFamily.Monospace),
    bodySmall = Typography().bodySmall.copy(fontFamily = FontFamily.Monospace),
    labelLarge = Typography().labelLarge.copy(fontFamily = FontFamily.Monospace),
    labelMedium = Typography().labelMedium.copy(fontFamily = FontFamily.Monospace),
    labelSmall = Typography().labelSmall.copy(fontFamily = FontFamily.Monospace)
)

/** true, когда включён «Материал Слоп»: используется для перекоса и рамок. */
val LocalSlopStyle = compositionLocalOf { false }

/**
 * Перекос «слопа»: у каждой карточки свой угол, поэтому интерфейс
 * выглядит так, будто его собрали пьяными. Живёт в фазе отрисовки.
 */
fun Modifier.slopTilt(seed: Int = 0): Modifier = composed {
    val slop = LocalSlopStyle.current
    if (!slop) {
        this
    } else {
        val angle = if (seed % 2 == 0) -1.8f else 1.5f
        this.graphicsLayer { rotationZ = angle }
    }
}

/**
 * Двойная оранжево-чёрная рамка в 3.dp — главный признак «слопа».
 * Обычная тема не получает ни рамки, ни смещённой тени.
 */
fun Modifier.slopFrame(seed: Int = 0): Modifier = composed {
    val slop = LocalSlopStyle.current
    if (!slop) {
        this
    } else {
        this
            .border(3.dp, SlopOrange)
            .border(1.dp, SlopInk)
            .graphicsLayer {
                // Резкая смещённая тень без размытия.
                shadowElevation = 0f
                translationX = if (seed % 2 == 0) 3f else -3f
                translationY = 3f
            }
    }
}

@Composable
fun GhastlyTheme(
    theme: UiTheme = UiTheme.OCEAN,
    darkTheme: Boolean = isSystemInDarkTheme(),
    slop: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalSlopStyle provides slop) {
        MaterialTheme(
            colorScheme = if (slop) SlopScheme else schemeFor(theme, darkTheme),
            shapes = if (slop) SlopShapes else Shapes(),
            typography = if (slop) SlopTypography else Typography(),
            content = content
        )
    }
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
